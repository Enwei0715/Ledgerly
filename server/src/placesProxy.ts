/**
 * 帳理 Google 地點查詢代理：App 不含任何 Google Places API 金鑰，由 Cloudflare Worker 代為呼叫，
 * 必須登入 Google（Firebase ID Token），並以 D1 嚴格控制每人每日與全站每月上限，避免產生費用。
 */
import type { AskCounter } from "./ask";
import { bearer, uidHash } from "./auth";
import type { Env } from "./index";

export interface PlacesDeps {
  fetch: typeof fetch;
  counter: AskCounter;
  now: number;
  verify: (token: string) => Promise<string | null>;
}

export interface PlaceDto {
  name: string;
  address: string;
  lat: number;
  lon: number;
}

const FIELDS = "places.displayName,places.formattedAddress,places.location";
const CACHE_TTL_MS = 30 * 60_000;
const CACHE_MAX = 200;
const cache = new Map<string, { at: number; places: PlaceDto[] }>();

export function clearPlacesCache(): void {
  cache.clear();
}

const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { "content-type": "application/json; charset=utf-8" } });

/** 台北時間（YYYY-MM-DD 與 YYYY-MM） */
const taipeiDay = (ms: number) => new Date(ms + 8 * 3600_000).toISOString().slice(0, 10);
const taipeiMonth = (ms: number) => taipeiDay(ms).slice(0, 7);

type ParsedReq =
  | { mode: "search"; query: string; lat?: number; lon?: number; limit: number; radius: number; lang: string }
  | { mode: "nearby"; lat: number; lon: number; limit: number; radius: number; lang: string };

const LANG_RE = /^[a-zA-Z-]{2,10}$/;
const clampInt = (v: unknown, lo: number, hi: number, fallback: number): number =>
  typeof v === "number" && Number.isFinite(v) ? Math.min(hi, Math.max(lo, Math.round(v))) : fallback;
const finiteCoord = (v: unknown, min: number, max: number): number | undefined =>
  typeof v === "number" && Number.isFinite(v) && v >= min && v <= max ? v : undefined;

function parseBody(raw: unknown): ParsedReq | null {
  if (!raw || typeof raw !== "object") return null;
  const o = raw as Record<string, unknown>;
  const mode = o.mode === undefined ? "search" : o.mode;
  if (mode !== "search" && mode !== "nearby") return null;
  const lang = typeof o.lang === "string" && LANG_RE.test(o.lang.trim()) ? o.lang.trim() : "zh-TW";
  const limit = clampInt(o.limit, 1, 8, 6);
  const lat = finiteCoord(o.lat, -85, 85);
  const lon = finiteCoord(o.lon, -180, 180);
  if ((o.lat !== undefined || o.lon !== undefined) && (lat === undefined || lon === undefined)) return null;

  if (mode === "nearby") {
    if (lat === undefined || lon === undefined) return null;
    return { mode, lat, lon, limit, radius: clampInt(o.radius, 50, 500, 120), lang };
  }
  const query = typeof o.query === "string" ? o.query.trim() : "";
  if (query.length < 2 || query.length > 80) return null;
  return { mode, query, lat, lon, limit, radius: clampInt(o.radius, 100, 5000, 5000), lang };
}

function cacheKey(req: ParsedReq): string {
  const latK = req.lat !== undefined ? req.lat.toFixed(3) : "";
  const lonK = req.lon !== undefined ? req.lon.toFixed(3) : "";
  const qK = req.mode === "search" ? req.query.toLowerCase() : "";
  return `${req.mode}|${qK}|${latK},${lonK}|${req.limit}|${req.radius}|${req.lang}`;
}

function getCached(k: string, now: number): PlaceDto[] | null {
  const hit = cache.get(k);
  if (!hit) return null;
  if (now - hit.at >= CACHE_TTL_MS) {
    cache.delete(k);
    return null;
  }
  return hit.places;
}

function putCached(k: string, places: PlaceDto[], now: number): void {
  if (cache.size >= CACHE_MAX) {
    const first = cache.keys().next().value;
    if (first !== undefined) cache.delete(first);
  }
  cache.set(k, { at: now, places });
}

interface GooglePlacesResponse {
  places?: Array<{
    displayName?: { text?: string };
    formattedAddress?: string;
    location?: { latitude?: number; longitude?: number };
  }>;
}

export async function handlePlaces(req: Request, env: Env, d: PlacesDeps): Promise<Response> {
  if (req.method !== "POST") return json(405, { error: "method not allowed" });
  const token = bearer(req);
  const uid = token ? await d.verify(token) : null;
  if (!uid) return json(401, { error: "需要登入 Google 帳號" });

  const apiKey = env.GOOGLE_PLACES_API_KEY?.trim();
  if (!apiKey) return json(503, { error: "伺服器尚未設定 Google 地點服務" });

  let raw: unknown;
  try { raw = await req.json(); } catch { return json(400, { error: "格式不正確" }); }
  const body = parseBody(raw);
  if (!body) return json(400, { error: "格式不正確" });

  const key = cacheKey(body);
  const cached = getCached(key, d.now);
  if (cached) return json(200, { places: cached, cached: true });

  const day = taipeiDay(d.now);
  const month = taipeiMonth(d.now);
  const userKey = "places:u:" + (await uidHash(uid));
  const globalKey = "places:global";
  const dailyLimit = Number(env.PLACES_DAILY_LIMIT) > 0 ? Number(env.PLACES_DAILY_LIMIT) : 5;
  const monthlyLimit = Number(env.PLACES_MONTHLY_LIMIT) > 0 ? Number(env.PLACES_MONTHLY_LIMIT) : 4000;

  if (!(await d.counter.take(userKey, day, dailyLimit))) {
    return json(429, { error: "今日 Google 地點查詢額度已用完，請使用離線商店地圖或明天再試。" });
  }
  if (!(await d.counter.take(globalKey, month, monthlyLimit))) {
    await d.counter.giveBack(userKey, day);
    return json(429, { error: "本月免費 Google 地點查詢額度已達上限，請使用離線商店地圖。" });
  }

  const endpoint = body.mode === "nearby" ? "places:searchNearby" : "places:searchText";
  const upstreamBody = body.mode === "nearby"
    ? {
      languageCode: body.lang,
      maxResultCount: body.limit,
      rankPreference: "DISTANCE",
      locationRestriction: {
        circle: { center: { latitude: body.lat, longitude: body.lon }, radius: body.radius },
      },
    }
    : {
      textQuery: body.query,
      languageCode: body.lang,
      pageSize: body.limit,
      ...(body.lat !== undefined && body.lon !== undefined ? {
        locationBias: {
          circle: { center: { latitude: body.lat, longitude: body.lon }, radius: body.radius },
        },
      } : {}),
    };

  let resp: Response;
  try {
    resp = await d.fetch(`https://places.googleapis.com/v1/${endpoint}`, {
      method: "POST",
      headers: {
        "content-type": "application/json",
        "X-Goog-Api-Key": apiKey,
        "X-Goog-FieldMask": FIELDS,
      },
      body: JSON.stringify(upstreamBody),
    });
  } catch {
    await d.counter.giveBack(globalKey, month);
    await d.counter.giveBack(userKey, day);
    return json(502, { error: "Google 地點服務暫時無法連線" });
  }

  if (!resp.ok) {
    await d.counter.giveBack(globalKey, month);
    await d.counter.giveBack(userKey, day);
    if (resp.status === 403 || resp.status === 429) {
      return json(429, { error: "Google 地點服務目前繁忙或額度受限，請改用離線商店地圖。" });
    }
    return json(502, { error: `Google 地點查詢失敗（${resp.status}）` });
  }

  let data: GooglePlacesResponse = {};
  try { data = await resp.json() as GooglePlacesResponse; } catch { data = {}; }
  const places: PlaceDto[] = (data.places ?? []).flatMap(p => {
    const name = p.displayName?.text?.trim();
    const lat = p.location?.latitude;
    const lon = p.location?.longitude;
    if (!name || typeof lat !== "number" || typeof lon !== "number") return [];
    const address = (p.formattedAddress ?? "").replace(/^\d{3,6}/, "").replace(/^台灣/, "").trim();
    return [{ name, address, lat, lon }];
  });

  putCached(key, places, d.now);
  return json(200, { places, cached: false });
}
