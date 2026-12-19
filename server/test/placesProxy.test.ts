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

function makeDeps(o: {
  counter?: MemCounter;
  uid?: string | null;
  response?: () => Response;
  throws?: boolean;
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
    now: T * 1000,
    verify: async (t: string) => (t === "good" ? (o.uid === undefined ? "user-1" : o.uid) : null),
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
});
