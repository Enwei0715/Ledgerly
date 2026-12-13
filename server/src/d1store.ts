import type { NewsItem } from "./types";
import type { Usage } from "./ai";
import type { Digest, PublicReport } from "./digest";
import { toWrite, type Store } from "./store";

const COLS = "id,title,content,content_level,source,domain,url,lang,tier,epoch_sec,query,duplicate_count,tagged,local,tries,symbols,theme,dims,sentiment,importance,note,official,single_source";

function toRow(i: NewsItem): unknown[] {
  return [i.id, i.title, i.content, i.contentLevel, i.source, i.domain, i.url, i.lang, i.tier, i.epochSec, i.query, i.duplicateCount,
    i.tagged ? 1 : 0, i.local ? 1 : 0, i.tries, JSON.stringify(i.symbols), i.theme, JSON.stringify(i.dims), i.sentiment, i.importance, i.note,
    i.official ? 1 : 0, i.singleSource ? 1 : 0];
}

/** 一次寫入多列：整批放進一個 JSON 參數，用 json_each 展開（免費方案每次執行最多 50 個查詢）。 */
const BULK_UPSERT = `INSERT OR REPLACE INTO items (${COLS}) SELECT ${COLS.split(",").map((_, k) => `json_extract(value, '$[${k}]')`).join(",")} FROM json_each(?)`;
/** 每個參數約 1.5MB 以內（D1 單一值上限 2MB；中文一字 3 位元組）。 */
const BULK_CHARS = 500_000;

function fromRow(r: any): NewsItem {
  return { id: r.id, title: r.title, content: r.content, contentLevel: r.content_level, source: r.source, domain: r.domain, url: r.url,
    lang: r.lang, tier: r.tier, epochSec: r.epoch_sec, query: r.query, duplicateCount: r.duplicate_count, tagged: !!r.tagged, local: !!r.local,
    tries: r.tries, symbols: JSON.parse(r.symbols), theme: r.theme, dims: JSON.parse(r.dims), sentiment: r.sentiment, importance: r.importance,
    note: r.note, official: !!r.official, singleSource: !!r.single_source };
}


/** D1 實作；寫入一律用 batch，一次執行只算少量請求。 */
export class D1Store implements Store {
  constructor(private db: D1Database) {}

  private async byIds(ids: string[]): Promise<Map<string, NewsItem>> {
    const out = new Map<string, NewsItem>();
    if (!ids.length) return out;
    const { results } = await this.db.prepare("SELECT * FROM items WHERE id IN (SELECT value FROM json_each(?))").bind(JSON.stringify(ids)).all();
    for (const r of results) out.set((r as any).id, fromRow(r));
    return out;
  }

  async addItems(items: NewsItem[]) {
    if (!items.length) return;
    const old = await this.byIds(items.map(i => i.id));
    await this.putItems(toWrite(old, items));
  }
  async putItems(items: NewsItem[]) {
    const parts: string[] = [];
    let rows: string[] = [], size = 0;
    for (const i of items) {
      const r = JSON.stringify(toRow(i));
      if (rows.length && size + r.length > BULK_CHARS) { parts.push(`[${rows.join(",")}]`); rows = []; size = 0; }
      rows.push(r); size += r.length;
    }
    if (rows.length) parts.push(`[${rows.join(",")}]`);
    if (parts.length) await this.db.batch(parts.map(p => this.db.prepare(BULK_UPSERT).bind(p)));
  }
  async untagged(limit: number) {
    const { results } = await this.db.prepare("SELECT * FROM items WHERE tagged = 0 ORDER BY epoch_sec DESC LIMIT ?").bind(limit).all();
    return results.map(fromRow);
  }
  async localTagged(limit: number) {
    const { results } = await this.db.prepare("SELECT * FROM items WHERE tagged = 1 AND local = 1 ORDER BY epoch_sec DESC LIMIT ?").bind(limit).all();
    return results.map(fromRow);
  }
  async recent(sinceSec: number) {
    const { results } = await this.db.prepare("SELECT * FROM items WHERE epoch_sec >= ?").bind(sinceSec).all();
    return results.map(fromRow);
  }
  async digests() {
    const { results } = await this.db.prepare("SELECT * FROM digests").all();
    return new Map(results.map((r: any) => [r.key, { key: r.key, day: r.day, theme: r.theme, points: JSON.parse(r.points), count: r.count,
      contentHash: r.content_hash, updatedAt: r.updated_at } as Digest]));
  }
  async putDigest(d: Digest) {
    await this.db.prepare("INSERT OR REPLACE INTO digests (key, day, theme, points, count, content_hash, updated_at) VALUES (?,?,?,?,?,?,?)")
      .bind(d.key, d.day, d.theme, JSON.stringify(d.points), d.count, d.contentHash, d.updatedAt).run();
  }
  async report(day: string) {
    const r = await this.db.prepare("SELECT body FROM reports WHERE day = ?").bind(day).first<{ body: string }>();
    return r ? (JSON.parse(r.body) as PublicReport) : null;
  }
  async putReport(r: PublicReport) {
    await this.db.prepare("INSERT OR REPLACE INTO reports (day, body, created_at) VALUES (?,?,?)").bind(r.day, JSON.stringify(r), r.createdAt).run();
  }
  async get(k: string) {
    return (await this.db.prepare("SELECT v FROM kv WHERE k = ?").bind(k).first<{ v: string }>())?.v ?? null;
  }
  async set(k: string, v: string) {
    await this.db.prepare("INSERT OR REPLACE INTO kv (k, v) VALUES (?, ?)").bind(k, v).run();
  }
  async prune(beforeSec: number, beforeDay: string) {
    await this.db.batch([
      this.db.prepare("DELETE FROM items WHERE epoch_sec < ?").bind(beforeSec),
      this.db.prepare("DELETE FROM digests WHERE day < ?").bind(beforeDay),
      this.db.prepare("DELETE FROM reports WHERE day < ?").bind(beforeDay),
      this.db.prepare("DELETE FROM ai_usage WHERE day < ?").bind(beforeDay),
      this.db.prepare("DELETE FROM ask_usage WHERE day < ?").bind(beforeDay),
    ]);
  }
  async takeInbox(limit: number) {
    const { results } = await this.db.prepare("SELECT id, body FROM inbox ORDER BY id LIMIT ?").bind(limit).all();
    return results.map((r: any) => ({ id: r.id as number, body: r.body as string }));
  }
  async dropInbox(ids: number[]) {
    if (ids.length) await this.db.prepare("DELETE FROM inbox WHERE id IN (SELECT value FROM json_each(?))").bind(JSON.stringify(ids)).run();
  }
  async usageOf(day: string, model: string): Promise<Usage> {
    const r = await this.db.prepare("SELECT tokens, calls, cooling_until FROM ai_usage WHERE day = ? AND model = ?").bind(day, model)
      .first<{ tokens: number; calls: number; cooling_until: number }>();
    return { tokens: r?.tokens ?? 0, calls: r?.calls ?? 0, coolingUntil: r?.cooling_until ?? 0 };
  }
  async addUsage(day: string, model: string, tokens: number) {
    await this.db.prepare("INSERT INTO ai_usage (day, model, tokens, calls) VALUES (?, ?, ?, 1) ON CONFLICT(day, model) DO UPDATE SET tokens = tokens + excluded.tokens, calls = calls + 1")
      .bind(day, model, tokens).run();
  }
  async cool(day: string, model: string, until: number) {
    await this.db.prepare("INSERT INTO ai_usage (day, model, cooling_until) VALUES (?, ?, ?) ON CONFLICT(day, model) DO UPDATE SET cooling_until = excluded.cooling_until")
      .bind(day, model, until).run();
  }
}
