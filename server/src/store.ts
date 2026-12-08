import type { NewsItem } from "./types";
import type { Usage, UsageStore } from "./ai";
import type { Digest, PublicReport } from "./digest";

/** 伺服器的資料存取（正式用 D1，測試用記憶體）。 */
export interface Store extends UsageStore {
  /** 蒐集到的新聞：新的直接加入；已存在的只更新篇數與較長的內容，保留標註。 */
  addItems(items: NewsItem[]): Promise<void>;
  /** 整筆覆寫（標註、標記更新後）。 */
  putItems(items: NewsItem[]): Promise<void>;
  /** 待標註（tagged = false），最新的先。 */
  untagged(limit: number): Promise<NewsItem[]>;
  /** 本機關鍵字標註過、等 AI 重新標註的。 */
  localTagged(limit: number): Promise<NewsItem[]>;
  recent(sinceSec: number): Promise<NewsItem[]>;
  digests(): Promise<Map<string, Digest>>;
  putDigest(d: Digest): Promise<void>;
  report(day: string): Promise<PublicReport | null>;
  putReport(r: PublicReport): Promise<void>;
  get(k: string): Promise<string | null>;
  set(k: string, v: string): Promise<void>;
  /** 刪除早於 beforeSec 的新聞與 beforeDay 之前的重點、報告。 */
  prune(beforeSec: number, beforeDay: string): Promise<void>;
  /** GitHub Actions 寫入的收件匣，最舊的先；body 是 NewsItem 的 JSON 陣列。 */
  takeInbox(limit: number): Promise<{ id: number; body: string }[]>;
  dropInbox(ids: number[]): Promise<void>;
}

/**
 * 收進的新聞中真正要寫入的：新的，或合併後有變動的（重複收到、內容沒變的不寫，
 * 免費方案每天最多寫入 100,000 列；每小時重複收到的新聞佔大多數）。
 */
export function toWrite(old: Map<string, NewsItem>, items: NewsItem[]): NewsItem[] {
  const out: NewsItem[] = [];
  for (const i of items) {
    const o = old.get(i.id);
    if (!o) { out.push(i); continue; }
    const m = mergeCollected(o, i);
    if (m.duplicateCount !== o.duplicateCount || m.epochSec !== o.epochSec || m.content !== o.content || m.contentLevel !== o.contentLevel) out.push(m);
  }
  return out;
}

/** 合併規則：保留既有標註，篇數取大，內容取長。 */
export function mergeCollected(old: NewsItem, add: NewsItem): NewsItem {
  const longer = add.content.length > old.content.length;
  return { ...old, duplicateCount: Math.max(old.duplicateCount, add.duplicateCount), epochSec: Math.max(old.epochSec, add.epochSec),
    ...(longer ? { content: add.content, contentLevel: add.contentLevel } : {}) };
}

export class MemoryStore implements Store {
  items = new Map<string, NewsItem>();
  digestMap = new Map<string, Digest>();
  reports = new Map<string, PublicReport>();
  kv = new Map<string, string>();
  usage = new Map<string, Usage>();
  inbox: { id: number; body: string }[] = [];
  private nextInbox = 1;

  /** 測試用：模擬 GitHub Actions 寫入收件匣。 */
  addInbox(items: NewsItem[]) { this.inbox.push({ id: this.nextInbox++, body: JSON.stringify(items) }); }
  async takeInbox(limit: number) { return this.inbox.slice(0, limit); }
  async dropInbox(ids: number[]) { const s = new Set(ids); this.inbox = this.inbox.filter(r => !s.has(r.id)); }

  async addItems(items: NewsItem[]) { for (const i of items) { const o = this.items.get(i.id); this.items.set(i.id, o ? mergeCollected(o, i) : i); } }
  async putItems(items: NewsItem[]) { for (const i of items) this.items.set(i.id, i); }
  async untagged(limit: number) { return [...this.items.values()].filter(i => !i.tagged).sort((a, b) => b.epochSec - a.epochSec).slice(0, limit); }
  async localTagged(limit: number) { return [...this.items.values()].filter(i => i.tagged && i.local).sort((a, b) => b.epochSec - a.epochSec).slice(0, limit); }
  async recent(sinceSec: number) { return [...this.items.values()].filter(i => i.epochSec >= sinceSec); }
  async digests() { return new Map(this.digestMap); }
  async putDigest(d: Digest) { this.digestMap.set(d.key, d); }
  async report(day: string) { return this.reports.get(day) ?? null; }
  async putReport(r: PublicReport) { this.reports.set(r.day, r); }
  async get(k: string) { return this.kv.get(k) ?? null; }
  async set(k: string, v: string) { this.kv.set(k, v); }
  async prune(beforeSec: number, beforeDay: string) {
    for (const [k, i] of this.items) if (i.epochSec < beforeSec) this.items.delete(k);
    for (const [k, d] of this.digestMap) if (d.day < beforeDay) this.digestMap.delete(k);
    for (const [k] of this.reports) if (k < beforeDay) this.reports.delete(k);
  }
  private u(day: string, model: string) { return this.usage.get(`${day}|${model}`) ?? { tokens: 0, calls: 0, coolingUntil: 0 }; }
  async usageOf(day: string, model: string) { return this.u(day, model); }
  async addUsage(day: string, model: string, tokens: number) { const u = this.u(day, model); this.usage.set(`${day}|${model}`, { ...u, tokens: u.tokens + tokens, calls: u.calls + 1 }); }
  async cool(day: string, model: string, until: number) { this.usage.set(`${day}|${model}`, { ...this.u(day, model), coolingUntil: until }); }
}
