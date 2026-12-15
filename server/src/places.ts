/**
 * The store map built monthly from OpenStreetMap (Geofabrik's Taiwan extract): one line per store,
 * `latE6 \t lonE6 \t kind \t name \t branch` — the format the app's core `StoreMap` parses.
 * Public map data only; the phone downloads the whole file and looks stores up locally.
 */

/** Amenities kept besides every `shop=*`. */
export const AMENITIES = new Set([
  // parking 不收：多半是沒有店名意義的停車格，台灣就有近萬筆雜訊
  "restaurant", "fast_food", "cafe", "food_court", "bar", "pub", "fuel", "pharmacy", "cinema", "charging_station",
]);

type Geometry = { type: string; coordinates: unknown };
type Feature = { geometry?: Geometry | null; properties?: Record<string, unknown> | null };

const clean = (v: unknown) => (typeof v === "string" ? v.replace(/[\t\r\n]+/g, " ").trim() : "");

/** Every [lon, lat] pair inside a GeoJSON coordinates array, at any depth. */
function* points(c: unknown): Generator<[number, number]> {
  if (!Array.isArray(c)) return;
  if (c.length >= 2 && typeof c[0] === "number" && typeof c[1] === "number") { yield [c[0], c[1]]; return; }
  for (const x of c) yield* points(x);
}

/** A point: the point itself, or the centre of the geometry's bounding box. */
function centre(g: Geometry | null | undefined): [number, number] | null {
  let minX = Infinity, minY = Infinity, maxX = -Infinity, maxY = -Infinity;
  for (const [x, y] of points(g?.coordinates)) {
    minX = Math.min(minX, x); maxX = Math.max(maxX, x); minY = Math.min(minY, y); maxY = Math.max(maxY, y);
  }
  return Number.isFinite(minX) ? [(minX + maxX) / 2, (minY + maxY) / 2] : null;
}

/** One store line, or null when the feature is not a named shop or listed amenity. */
export function toLine(f: Feature): string | null {
  const p = f.properties ?? {};
  const shop = clean(p.shop);
  const amenity = clean(p.amenity);
  const kind = shop || (AMENITIES.has(amenity) ? amenity : "");
  if (!kind) return null;
  // 繁中優先（台灣、港澳），其次當地名稱
  const name = clean(p["name:zh-Hant"]) || clean(p["name:zh"]) || clean(p.name);
  if (!name) return null;
  const c = centre(f.geometry);
  if (!c) return null;
  const [lon, lat] = c;
  return `${Math.round(lat * 1e6)}\t${Math.round(lon * 1e6)}\t${kind}\t${name}\t${clean(p.branch)}`;
}

/** Store lines from `osmium export -f geojsonseq` records; unreadable records are skipped. */
export async function* buildLines(records: AsyncIterable<string>): AsyncIterable<string> {
  for await (const raw of records) {
    const s = raw.replace(/^\x1e/, "").trim();
    if (!s) continue;
    let f: Feature;
    try { f = JSON.parse(s) as Feature; } catch { continue; }
    const line = toLine(f);
    if (line) yield line;
  }
}

/** Sort key: the 0.01° grid cell, so nearby stores sit together and the file compresses well. */
export function cellKey(line: string): number {
  const [lat, lon] = line.split("\t", 2).map(Number);
  return Math.floor(lat / 1e4) * 100_000 + Math.floor(lon / 1e4);
}

/** Limits that stop a broken extract from replacing a good map. */
export const MAX_GZ_BYTES = 60 * 1024 * 1024;
export const MIN_COUNT = 50_000;

export function checkBuild(gzBytes: number, count: number, minCount = MIN_COUNT): string | null {
  if (gzBytes > MAX_GZ_BYTES) return `store map too large: ${gzBytes} bytes`;
  if (count < minCount) return `too few stores: ${count}`;
  return null;
}

/** Bounding box [minLat, minLon, maxLat, maxLon] (degrees) of the stores: the app uses it to pick the country it is in. */
export function bbox(lines: string[]): [number, number, number, number] {
  let a = Infinity, b = Infinity, c = -Infinity, d = -Infinity;
  for (const l of lines) {
    const [lat, lon] = l.split("\t", 2).map(Number);
    a = Math.min(a, lat); b = Math.min(b, lon); c = Math.max(c, lat); d = Math.max(d, lon);
  }
  const r = (v: number) => Math.round(v / 1e4) / 100;
  return [r(a), r(b), r(c), r(d)];
}
