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
  r2?: R2Bucket;
  waitUntil?: (p: Promise<unknown>) => void;
}

export interface PlaceDto {
  name: string;
  address: string;
  lat: number;
  lon: number;
}

interface StoredQueryCache {
  at: number;
  places: PlaceDto[];
}

interface StoredTileEntry extends PlaceDto {
  at: number;
  hits: number;
}

interface StoredTile {
  updatedAt: number;
  places: StoredTileEntry[];
}

const FIELDS = "places.displayName,places.formattedAddress,places.location";
const CACHE_TTL_MS = 30 * 60_000;
const CACHE_MAX = 200;
const R2_TTL_MS = 30 * 24 * 3600_000;
const TILE_DEG = 0.05;
const TILE_BORDER_DEG = 0.012;
const TILE_MAX_PLACES = 500;
const R2_QUERY_PREFIX = "places/cache/q/";
const R2_TILE_PREFIX = "places/cache/tiles/";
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

const normText = (s: string): string => s.trim().toLowerCase().replace(/\s+/g, " ");
const placeDedupKey = (p: PlaceDto): string => `${normText(p.name)}|${p.lat.toFixed(4)},${p.lon.toFixed(4)}`;

function haversineM(aLat: number, aLon: number, bLat: number, bLon: number): number {
  const R = 6_371_000;
  const toRad = (d: number) => (d * Math.PI) / 180;
  const dLat = toRad(bLat - aLat);
  const dLon = toRad(bLon - aLon);
  const sa = Math.sin(dLat / 2);
  const sb = Math.sin(dLon / 2);
  const h = sa * sa + Math.cos(toRad(aLat)) * Math.cos(toRad(bLat)) * sb * sb;
  return 2 * R * Math.asin(Math.min(1, Math.sqrt(h)));
}

function tileCoords(lat: number, lon: number): [number, number] {
  return [Math.floor(lat / TILE_DEG), Math.floor(lon / TILE_DEG)];
}

function tileKey(tLat: number, tLon: number): string {
  return `${R2_TILE_PREFIX}${tLat}_${tLon}.json`;
}

function queryTilesFor(lat: number, lon: number): string[] {
  const [baseLat, baseLon] = tileCoords(lat, lon);
  const latOff = lat - baseLat * TILE_DEG;
  const lonOff = lon - baseLon * TILE_DEG;
  const latSteps = [0];
  if (latOff < TILE_BORDER_DEG) latSteps.push(-1);
  else if (latOff > TILE_DEG - TILE_BORDER_DEG) latSteps.push(1);
  const lonSteps = [0];
  if (lonOff < TILE_BORDER_DEG) lonSteps.push(-1);
  else if (lonOff > TILE_DEG - TILE_BORDER_DEG) lonSteps.push(1);

  const keys: string[] = [];
  for (const dl of latSteps) {
    for (const dn of lonSteps) {
      keys.push(tileKey(baseLat + dl, baseLon + dn));
    }
  }
  return keys;
}

async function r2QueryKey(req: ParsedReq): Promise<string> {
  const raw = req.mode === "search"
    ? `search|${normText(req.query)}|${req.lat !== undefined ? req.lat.toFixed(2) : ""}|${req.lon !== undefined ? req.lon.toFixed(2) : ""}|${req.lang}`
    : `nearby|${req.lat.toFixed(3)}|${req.lon.toFixed(3)}|${req.radius}|${req.lang}`;
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(raw));
  const hex = [...new Uint8Array(digest)].map(b => b.toString(16).padStart(2, "0")).join("").slice(0, 24);
  return `${R2_QUERY_PREFIX}${hex}.json`;
}

async function readR2Json<T>(r2: R2Bucket, key: string): Promise<T | null> {
  try {
    const obj = await r2.get(key);
    if (!obj) return null;
    return (await obj.json()) as T;
  } catch {
    return null;
  }
}

async function searchR2Tiles(r2: R2Bucket, req: ParsedReq, now: number): Promise<PlaceDto[] | null> {
  if (req.lat === undefined || req.lon === undefined) return null;
  const keys = queryTilesFor(req.lat, req.lon);
  const tiles = await Promise.all(keys.map(k => readR2Json<StoredTile>(r2, k)));
  const seen = new Set<string>();
  const fresh: StoredTileEntry[] = [];
  for (const tile of tiles) {
    if (!tile || !Array.isArray(tile.places)) continue;
    for (const entry of tile.places) {
      if (!entry || typeof entry.name !== "string" || typeof entry.lat !== "number" || typeof entry.lon !== "number") continue;
      if (now - entry.at >= R2_TTL_MS) continue;
      const dk = placeDedupKey(entry);
      if (seen.has(dk)) continue;
      seen.add(dk);
      fresh.push(entry);
    }
  }
  if (fresh.length === 0) return null;

  if (req.mode === "nearby") {
    const matches = fresh
      .map(p => ({ p, distM: haversineM(req.lat!, req.lon!, p.lat, p.lon) }))
      .filter(x => x.distM <= req.radius)
      .sort((a, b) => a.distM - b.distM);
    if (matches.length < Math.min(3, req.limit)) return null;
    return matches.slice(0, req.limit).map(({ p }) => ({ name: p.name, address: p.address, lat: p.lat, lon: p.lon }));
  }

  const normQ = normText(req.query);
  const tokens = normQ.split(" ").filter(Boolean);
  if (tokens.length === 0) return null;
  const maxDist = Math.max(req.radius, 5000);

  const matches = fresh
    .map(p => {
      const nName = normText(p.name);
      const matched = nName.includes(normQ) || tokens.every(tok => nName.includes(tok));
      if (!matched) return null;
      const distM = haversineM(req.lat!, req.lon!, p.lat, p.lon);
      if (distM > maxDist) return null;
      const exact = nName === normQ;
      const prefix = nName.startsWith(normQ);
      return { p, distM, exact, prefix, hits: entryHits(p) };
    })
    .filter((x): x is NonNullable<typeof x> => x !== null)
    .sort((a, b) => {
      const aRank = a.exact ? 2 : (a.prefix ? 1 : 0);
      const bRank = b.exact ? 2 : (b.prefix ? 1 : 0);
      if (aRank !== bRank) return bRank - aRank;
      if (a.distM !== b.distM) return a.distM - b.distM;
      return b.hits - a.hits;
    });

  const hit = matches.length >= 2 || (matches.length >= 1 && (matches[0].distM <= Math.min(req.radius, 2500) || matches[0].exact));
  if (!hit) return null;
  return matches.slice(0, req.limit).map(({ p }) => ({ name: p.name, address: p.address, lat: p.lat, lon: p.lon }));
}

function entryHits(p: StoredTileEntry): number {
  return typeof p.hits === "number" && Number.isFinite(p.hits) ? p.hits : 1;
}

async function persistPlacesToR2(r2: R2Bucket, qKey: string, places: PlaceDto[], now: number): Promise<void> {
  if (places.length === 0) return;
  const meta = { httpMetadata: { contentType: "application/json; charset=utf-8" } };
  try {
    const payload: StoredQueryCache = { at: now, places };
    await r2.put(qKey, JSON.stringify(payload), meta);
  } catch {
    // R2 write failures must never break user-facing Places responses
  }

  const byTile = new Map<string, PlaceDto[]>();
  for (const p of places) {
    const [tLat, tLon] = tileCoords(p.lat, p.lon);
    const tKey = tileKey(tLat, tLon);
    const list = byTile.get(tKey);
    if (list) list.push(p);
    else byTile.set(tKey, [p]);
  }

  await Promise.all([...byTile.entries()].map(async ([tKey, incoming]) => {
    try {
      const existing = await readR2Json<StoredTile>(r2, tKey);
      const map = new Map<string, StoredTileEntry>();
      if (existing && Array.isArray(existing.places)) {
        for (const e of existing.places) {
          if (!e || typeof e.name !== "string" || typeof e.lat !== "number" || typeof e.lon !== "number") continue;
          if (now - e.at >= R2_TTL_MS) continue;
          map.set(placeDedupKey(e), {
            name: e.name,
            address: e.address ?? "",
            lat: e.lat,
            lon: e.lon,
            at: e.at,
            hits: entryHits(e),
          });
        }
      }
      for (const p of incoming) {
        const dk = placeDedupKey(p);
        const prev = map.get(dk);
        if (prev) {
          map.set(dk, {
            name: p.name,
            address: p.address || prev.address,
            lat: p.lat,
            lon: p.lon,
            at: now,
            hits: prev.hits + 1,
          });
        } else {
          map.set(dk, { name: p.name, address: p.address, lat: p.lat, lon: p.lon, at: now, hits: 1 });
        }
      }
      const merged = [...map.values()]
        .sort((a, b) => (b.hits - a.hits) || (b.at - a.at))
        .slice(0, TILE_MAX_PLACES);
      const tileDoc: StoredTile = { updatedAt: now, places: merged };
      await r2.put(tKey, JSON.stringify(tileDoc), meta);
    } catch {
      // Ignore per-tile write errors gracefully
    }
  }));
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
  if (cached) return json(200, { places: cached, cached: true, source: "memory" });

  let qKey: string | null = null;
  if (d.r2) {
    qKey = await r2QueryKey(body);
    const r2Hit = await readR2Json<StoredQueryCache>(d.r2, qKey);
    if (r2Hit && nowValidQueryCache(r2Hit, d.now)) {
      const sliced = r2Hit.places.slice(0, body.limit);
      putCached(key, sliced, d.now);
      return json(200, { places: sliced, cached: true, source: "r2_query" });
    }
    if (body.lat !== undefined && body.lon !== undefined) {
      const tileHit = await searchR2Tiles(d.r2, body, d.now);
      if (tileHit && tileHit.length > 0) {
        putCached(key, tileHit, d.now);
        return json(200, { places: tileHit, cached: true, source: "r2_tile" });
      }
    }
  }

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
  if (d.r2 && places.length > 0) {
    const writeKey = qKey ?? await r2QueryKey(body);
    const job = persistPlacesToR2(d.r2, writeKey, places, d.now);
    if (d.waitUntil) d.waitUntil(job);
    else await job;
  }
  return json(200, { places, cached: false });
}

function nowValidQueryCache(doc: StoredQueryCache, now: number): boolean {
  return typeof doc.at === "number" && (now - doc.at < R2_TTL_MS) && Array.isArray(doc.places) && doc.places.length > 0;
}
