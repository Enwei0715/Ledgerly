import type { NewsItem } from "./types";
import { googleNewsUrl, parseRss } from "./rss";
import { toItems } from "./dedupe";
import { mergeCollected } from "./store";
import type { Query } from "./config/queries";
import { OFFICIAL_URLS, officialItems, type Market } from "./official";

/** Google 新聞查詢要帶 User-Agent，否則常回 503。 */
export const COLLECT_HEADERS = { "User-Agent": "LedgerlyNews/1.0 (+https://enwei.org)", Accept: "application/rss+xml, application/xml" };

export interface Collected { items: NewsItem[]; ok: number; failed: string[] }

/** 走完查詢清單並在記憶體合併（GitHub Actions 執行；單一查詢失敗不影響其他查詢）。 */
export async function collectAll(fetchFn: typeof fetch, queries: Query[]): Promise<Collected> {
  const got = new Map<string, NewsItem>();
  const failed: string[] = [];
  let ok = 0;
  for (const q of queries) {
    try {
      const r = await fetchFn(googleNewsUrl(q), { headers: COLLECT_HEADERS });
      if (!r.ok) { failed.push(`${q.q} (${r.status})`); continue; }
      for (const i of await toItems(parseRss(await r.text()), q.q, q.lang)) {
        const o = got.get(i.id);
        got.set(i.id, o ? mergeCollected(o, i) : i);
      }
      ok++;
    } catch (e) { failed.push(`${q.q} (${String(e)})`); }
  }
  return { items: [...got.values()], ok, failed };
}

/** 證交所與櫃買中心重大訊息（櫃買中心對 Cloudflare 一直轉址，改由 Actions 抓）。 */
export async function collectOfficial(fetchFn: typeof fetch): Promise<Collected> {
  const items: NewsItem[] = [], failed: string[] = [];
  let ok = 0;
  for (const [market, url] of Object.entries(OFFICIAL_URLS) as [Market, string][]) {
    try {
      const r = await fetchFn(url, { headers: { "User-Agent": COLLECT_HEADERS["User-Agent"], Accept: "application/json" } });
      if (!r.ok) { failed.push(`${market} (${r.status})`); continue; }
      items.push(...await officialItems(await r.json(), market));
      ok++;
    } catch (e) { failed.push(`${market} (${String(e)})`); }
  }
  return { items, ok, failed };
}

/** 一次蒐集：Google 新聞＋官方重大訊息。 */
export async function collectNews(fetchFn: typeof fetch, queries: Query[]): Promise<Collected & { official: number }> {
  const news = await collectAll(fetchFn, queries);
  const off = await collectOfficial(fetchFn);
  const got = new Map(news.items.map(i => [i.id, i]));
  for (const i of off.items) { const o = got.get(i.id); got.set(i.id, o ? mergeCollected(o, i) : i); }
  return { items: [...got.values()], ok: news.ok + off.ok, failed: [...news.failed, ...off.failed], official: off.items.length };
}

/** 切成多段 JSON 陣列，每段不超過 maxBytes（D1 單一 SQL 敘述上限 100KB；中文一字 3 位元組）。 */
export function inboxChunks(items: NewsItem[], maxBytes = 80_000): string[] {
  const enc = new TextEncoder();
  const out: string[] = [];
  let rows: string[] = [], size = 2;
  for (const i of items) {
    const r = JSON.stringify(i);
    const n = enc.encode(r).length + 1;
    if (n + 2 > maxBytes) continue; // 單則過大（不應發生），略過
    if (rows.length && size + n > maxBytes) { out.push(`[${rows.join(",")}]`); rows = []; size = 2; }
    rows.push(r); size += n;
  }
  if (rows.length) out.push(`[${rows.join(",")}]`);
  return out;
}

/** 寫入收件匣的 SQL（交給 `wrangler d1 execute --file`）。 */
export function inboxSql(chunks: string[], nowMs: number): string {
  return chunks.map(c => `INSERT INTO inbox (created_at, body) VALUES (${Math.floor(nowMs)}, '${c.replace(/'/g, "''")}');`).join("\n") + "\n";
}

/** 收件匣內容 → 新聞；格式不對的段落回空陣列（之後一樣刪除，不會卡住）。 */
export function parseInbox(body: string): NewsItem[] {
  try {
    const v = JSON.parse(body);
    return Array.isArray(v) ? v.filter(i => i && typeof i.id === "string" && typeof i.title === "string") : [];
  } catch { return []; }
}
