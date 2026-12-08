import { localTag } from "./localTag";
import type { Store } from "./store";
import type { NewsItem } from "./types";
import { taipeiDay } from "./holidays";
import { publicNotify, publicMerchants } from "./rules";

export const SCHEMA = 1;
const LATEST_MAX = 400;
const KEEP_DAYS = 14;

export interface Bucket {
  put(key: string, body: string, meta: { contentType: string; cacheControl: string }): Promise<void>;
  get(key: string): Promise<string | null>;
}

export class MemoryBucket implements Bucket {
  files = new Map<string, string>();
  meta = new Map<string, { contentType: string; cacheControl: string }>();
  async put(key: string, body: string, meta: { contentType: string; cacheControl: string }) { this.files.set(key, body); this.meta.set(key, meta); }
  async get(key: string) { return this.files.get(key) ?? null; }
}

/** R2 包裝。 */
export function r2Bucket(r2: R2Bucket): Bucket {
  return {
    async put(key, body, meta) { await r2.put(key, body, { httpMetadata: { contentType: meta.contentType, cacheControl: meta.cacheControl } }); },
    async get(key) { const o = await r2.get(key); return o ? o.text() : null; },
  };
}

interface ManifestFile { path: string; updatedAt: string; sha256: string }

async function sha256(s: string): Promise<string> {
  const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(s));
  return [...new Uint8Array(buf)].map(b => b.toString(16).padStart(2, "0")).join("");
}

/** 最近 48 小時：官方訊息全部，一般新聞依重要性取前 400；整體依時間新到舊。 */
export function latestItems(all: NewsItem[]): NewsItem[] {
  // 還沒標註的先用關鍵字標註，App 收到的新聞一定有題材與重要性；AI 標完後下次發布會更新
  const items = all.map(i => (i.tagged ? i : localTag(i)));
  const official = items.filter(i => i.tier === 1);
  const general = items.filter(i => i.tier === 2)
    .sort((a, b) => b.importance - a.importance || b.epochSec - a.epochSec).slice(0, LATEST_MAX);
  return [...official, ...general].sort((a, b) => b.epochSec - a.epochSec);
}

/**
 * 產生公開檔案；內容（不含 updatedAt）的 sha256 與 manifest 相同就不重寫。
 * 有任何檔案變動才重寫 manifest。回傳這次寫入的路徑。
 */
export async function publish(store: Store, bucket: Bucket, now: number): Promise<string[]> {
  const iso = new Date(now).toISOString();
  const nowSec = Math.floor(now / 1000);
  const prevRaw = await bucket.get("manifest.json");
  const prev: ManifestFile[] = prevRaw ? (JSON.parse(prevRaw).files ?? []) : [];
  const files = new Map(prev.map(f => [f.path, f]));
  const written: string[] = [];

  const write = async (path: string, data: Record<string, unknown>, cacheControl = "public, max-age=300") => {
    const sha = await sha256(JSON.stringify(data));
    if (files.get(path)?.sha256 === sha) return;
    await bucket.put(path, JSON.stringify({ schema: SCHEMA, updatedAt: iso, ...data }),
      { contentType: "application/json; charset=utf-8", cacheControl });
    files.set(path, { path, updatedAt: iso, sha256: sha });
    written.push(path);
  };

  const recent = await store.recent(nowSec - 3 * 86400);
  await write("news/latest.json", { items: latestItems(recent.filter(i => i.epochSec >= nowSec - 48 * 3600)) });

  const days = [0, 1, 2].map(k => taipeiDay(nowSec - k * 86400));
  // 只發布還有新聞的題材重點（新聞改了題材後，舊題材的重點不再發布）
  const live = new Set(recent.filter(i => i.tagged).map(i => `${taipeiDay(i.epochSec)}|${i.theme}`));
  const digests = [...(await store.digests()).values()].filter(d => live.has(d.key));
  for (const day of days) {
    const list = digests.filter(d => d.day === day).sort((a, b) => b.count - a.count);
    if (list.length) await write(`news/digest/${day}.json`, { day, digests: list });
    const r = await store.report(day);
    if (r) await write(`news/report/${day}.json`, { report: r });
  }

  // 格式庫與商家字典：隨新聞發布一起檢查，內容沒變就不重寫（sha 不含 updatedAt）
  await write("rules/notify.json", publicNotify(), "public, max-age=3600");
  await write("dict/merchants.json", publicMerchants(), "public, max-age=3600");

  const oldest = taipeiDay(nowSec - KEEP_DAYS * 86400);
  for (const [p] of files) {
    const day = /(\d{4}-\d{2}-\d{2})\.json$/.exec(p)?.[1];
    if (day && day < oldest) { files.delete(p); if (!written.includes("manifest.json")) written.push("manifest.json"); }
  }
  if (written.length) {
    await bucket.put("manifest.json", JSON.stringify({ schema: SCHEMA, updatedAt: iso, files: [...files.values()] }),
      { contentType: "application/json; charset=utf-8", cacheControl: "public, max-age=60" });
    if (!written.includes("manifest.json")) written.push("manifest.json");
  }
  return written;
}
