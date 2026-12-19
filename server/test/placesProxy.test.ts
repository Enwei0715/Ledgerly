import { beforeEach, describe, expect, it } from "vitest";
import type { AskCounter } from "../src/ask";
import type { Env } from "../src/index";
import { clearPlacesCache, handlePlaces, type PlacesDeps } from "../src/placesProxy";
import { T } from "./helpers";

class MemCounter implements AskCounter {
  rows = new Map<string, number>();
  async take(h: string, day: string, limit: number) {
    const k = `${h}|${day}`;
    const n = this.rows.get(k) ?? 0;
    if (n >= limit) return false;
    this.rows.set(k, n + 1);
    return true;
  }
  async giveBack(h: string, day: string) {
    const k = `${h}|${day}`;
    this.rows.set(k, Math.max(0, (this.rows.get(k) ?? 1) - 1));
  }
}

function makeEnv(over: Partial<Env> = {}): Env {
  return {
    GOOGLE_PLACES_API_KEY: "AIzaServerSecretKey",
    PLACES_DAILY_LIMIT: "5",
    PLACES_MONTHLY_LIMIT: "4000",
    ...over,
  } as unknown as Env;
}

class MemR2 {
  objects = new Map<string, string>();
  failReads = false;
  failWrites = false;
  async get(key: string): Promise<{ json: () => Promise<unknown> } | null> {
    if (this.failReads) throw new Error("r2 read error");
    const raw = this.objects.get(key);
    if (raw === undefined) return null;
    return { json: async () => JSON.parse(raw) };
  }
  async put(key: string, value: string): Promise<void> {
    if (this.failWrites) throw new Error("r2 write error");
    this.objects.set(key, value);
  }
}

function makeDeps(o: {
  counter?: MemCounter;
  uid?: string | null;
  response?: () => Response;
  throws?: boolean;
  r2?: MemR2;
  now?: number;
} = {}): PlacesDeps & { counter: MemCounter; googleCalls: number } {
  const counter = o.counter ?? new MemCounter();
  const state = {
    fetch: (async () => {
      state.googleCalls++;
      if (o.throws) throw new Error("network");
      if (o.response) return o.response();
      return Response.json({
        places: [{
          displayName: { text: "八方雲集 永和店" },
          formattedAddress: "234台灣新北市永和區中正路100號",
          location: { latitude: 25.0081, longitude: 121.5152 },
        }],
      });
    }) as typeof fetch,
    counter,
    now: o.now ?? T * 1000,
    verify: async (t: string) => (t === "good" ? (o.uid === undefined ? "user-1" : o.uid) : null),
    r2: o.r2 as unknown as R2Bucket | undefined,
    googleCalls: 0,
  };
  return state;
}

const req = (body: unknown, token = "good") => new Request("https://api.enwei.org/v1/places", {
  method: "POST",
  headers: { authorization: `Bearer ${token}`, "content-type": "application/json" },
  body: typeof body === "string" ? body : JSON.stringify(body),
});

describe("handlePlaces", () => {
  beforeEach(() => clearPlacesCache());

  it("requires Google sign-in", async () => {
    const d = makeDeps();
    expect((await handlePlaces(req({ query: "八方雲集" }, "bad"), makeEnv(), d)).status).toBe(401);
    expect(d.googleCalls).toBe(0);
    expect(d.counter.rows.size).toBe(0);
  });

  it("returns 503 when server API key is missing", async () => {
    const d = makeDeps();
    expect((await handlePlaces(req({ query: "八方雲集" }), makeEnv({ GOOGLE_PLACES_API_KEY: "" }), d)).status).toBe(503);
    expect(d.googleCalls).toBe(0);
  });

  it("rejects malformed bodies", async () => {
    const d = makeDeps();
    for (const b of ["not json", {}, { query: "a" }, { mode: "nearby", lat: 25.0 }, { mode: "invalid" }]) {
      expect((await handlePlaces(req(b), makeEnv(), d)).status).toBe(400);
    }
    expect(d.googleCalls).toBe(0);
  });

  it("returns formatted places and caches duplicate queries without burning extra quota", async () => {
    const d = makeDeps();
    const r1 = await handlePlaces(req({ query: "八方雲集", lat: 25.008, lon: 121.515 }), makeEnv(), d);
    expect(r1.status).toBe(200);
    expect(await r1.json()).toEqual({
      places: [{ name: "八方雲集 永和店", address: "新北市永和區中正路100號", lat: 25.0081, lon: 121.5152 }],
      cached: false,
    });
    expect(d.googleCalls).toBe(1);

    const r2 = await handlePlaces(req({ query: "八方雲集", lat: 25.008, lon: 121.515 }), makeEnv(), d);
    expect(r2.status).toBe(200);
    expect(((await r2.json()) as { cached: boolean }).cached).toBe(true);
    expect(d.googleCalls).toBe(1);
    expect([...d.counter.rows.values()]).toEqual([1, 1]);
  });

  it("enforces per-user daily cap", async () => {
    const d = makeDeps();
    for (let i = 0; i < 5; i++) {
      expect((await handlePlaces(req({ query: `店家-${i}` }), makeEnv(), d)).status).toBe(200);
    }
    const r = await handlePlaces(req({ query: "店家-overflow" }), makeEnv(), d);
    expect(r.status).toBe(429);
    expect(d.googleCalls).toBe(5);
  });

  it("enforces global monthly cap and refunds user counter", async () => {
    const d = makeDeps();
    const env = makeEnv({ PLACES_MONTHLY_LIMIT: "2" });
    expect((await handlePlaces(req({ query: "店一" }), env, d)).status).toBe(200);
    expect((await handlePlaces(req({ query: "店二" }), env, d)).status).toBe(200);
    const r = await handlePlaces(req({ query: "店三" }), env, d);
    expect(r.status).toBe(429);
    expect(d.googleCalls).toBe(2);
    const userCount = [...d.counter.rows.entries()].find(([k]) => k.startsWith("places:u:"))?.[1];
    expect(userCount).toBe(2);
  });

  it("refunds both counters when Google Places upstream fails", async () => {
    const d = makeDeps({ response: () => new Response("err", { status: 500 }) });
    const r = await handlePlaces(req({ query: "八方雲集" }), makeEnv(), d);
    expect(r.status).toBe(502);
    expect([...d.counter.rows.values()]).toEqual([0, 0]);
  });

  it("persists to R2 and serves exact query cache across cold starts without burning quota", async () => {
    const r2 = new MemR2();
    const d1 = makeDeps({ r2 });
    const res1 = await handlePlaces(req({ query: "八方雲集", lat: 25.008, lon: 121.515 }), makeEnv(), d1);
    expect(res1.status).toBe(200);
    expect(d1.googleCalls).toBe(1);
    expect([...r2.objects.keys()].some(k => k.startsWith("places/cache/q/"))).toBe(true);
    expect([...r2.objects.keys()].some(k => k.startsWith("places/cache/tiles/"))).toBe(true);

    // Simulate Worker cold start (RAM cache wiped)
    clearPlacesCache();
    const d2 = makeDeps({ r2 });
    const res2 = await handlePlaces(req({ query: "八方雲集", lat: 25.008, lon: 121.515 }), makeEnv(), d2);
    expect(res2.status).toBe(200);
    const body2 = await res2.json() as { places: Array<{ name: string }>; cached: boolean; source: string };
    expect(body2.cached).toBe(true);
    expect(body2.source).toBe("r2_query");
    expect(body2.places[0].name).toBe("八方雲集 永和店");
    expect(d2.googleCalls).toBe(0);
    expect(d2.counter.rows.size).toBe(0);
  });

  it("hits R2 spatial tile cache for a shorter query nearby without calling Google", async () => {
    const r2 = new MemR2();
    const d1 = makeDeps({ r2 });
    await handlePlaces(req({ query: "八方雲集", lat: 25.008, lon: 121.515 }), makeEnv(), d1);
    expect(d1.googleCalls).toBe(1);

    clearPlacesCache();
    const d2 = makeDeps({ r2 });
    const res2 = await handlePlaces(req({ query: "八方", lat: 25.009, lon: 121.516 }), makeEnv(), d2);
    expect(res2.status).toBe(200);
    const body2 = await res2.json() as { places: Array<{ name: string }>; cached: boolean; source: string };
    expect(body2.cached).toBe(true);
    expect(body2.source).toBe("r2_tile");
    expect(body2.places[0].name).toBe("八方雲集 永和店");
    expect(d2.googleCalls).toBe(0);
    expect(d2.counter.rows.size).toBe(0);
  });

  it("refreshes expired R2 entries older than 30 days", async () => {
    const r2 = new MemR2();
    const t0 = T * 1000;
    await handlePlaces(req({ query: "八方雲集", lat: 25.008, lon: 121.515 }), makeEnv(), makeDeps({ r2, now: t0 }));

    clearPlacesCache();
    const dLater = makeDeps({ r2, now: t0 + 31 * 24 * 3600_000 });
    const res = await handlePlaces(req({ query: "八方雲集", lat: 25.008, lon: 121.515 }), makeEnv(), dLater);
    expect(res.status).toBe(200);
    const body = await res.json() as { cached: boolean };
    expect(body.cached).toBe(false);
    expect(dLater.googleCalls).toBe(1);
  });

  it("does not cache empty upstream Google results to R2", async () => {
    const r2 = new MemR2();
    const d = makeDeps({ r2, response: () => Response.json({ places: [] }) });
    const res = await handlePlaces(req({ query: "不存在的店", lat: 25.008, lon: 121.515 }), makeEnv(), d);
    expect(res.status).toBe(200);
    expect(r2.objects.size).toBe(0);
  });

  it("degrades gracefully when R2 reads or writes throw", async () => {
    const r2 = new MemR2();
    r2.failReads = true;
    r2.failWrites = true;
    const d = makeDeps({ r2 });
    const res = await handlePlaces(req({ query: "八方雲集", lat: 25.008, lon: 121.515 }), makeEnv(), d);
    expect(res.status).toBe(200);
    expect(d.googleCalls).toBe(1);
  });
});
