import type { Headline, NewsItem } from "./types";
import type { Lang } from "./config/sources";
import { sourceOf } from "./config/sources";
import { isNoise } from "./filter";

/** 內容指紋：與 App InvestData.fingerprint 相同（內容空白用標題；小寫、空白壓成一格）。 */
export async function fingerprint(title: string, content: string): Promise<string> {
  const normalized = (content.trim() ? content : title).toLowerCase().replace(/\s+/g, " ").trim();
  const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(normalized));
  return [...new Uint8Array(buf)].map(b => b.toString(16).padStart(2, "0")).join("");
}

/** 標題兩字組（移植 NewsFilter.grams）。 */
export function grams(title: string): Set<string> {
  const i = title.lastIndexOf(" - ");
  const base = i > 0 ? title.slice(0, i) : title;
  const t = base.replace(/[\s\p{P}\p{S}]/gu, "").toLowerCase();
  if (t.length < 2) return new Set([t]);
  const out = new Set<string>();
  for (let k = 0; k < t.length - 1; k++) out.add(t.slice(k, k + 2));
  return out;
}

/** 兩字組重疊比例 ≥ 0.55 視為同一事件（移植 NewsFilter.similar）。 */
export function similar(a: Set<string>, b: Set<string>): boolean {
  if (a.size < 6 || b.size < 6) return false;
  let inter = 0;
  for (const g of a) if (b.has(g)) inter++;
  return inter / (a.size + b.size - inter) >= 0.55;
}

/** RSS 標題 → 新聞：只留白名單來源、去掉雜訊、同指紋合併。 */
export async function toItems(heads: Headline[], query: string, lang: Lang): Promise<NewsItem[]> {
  const byId = new Map<string, NewsItem>();
  for (const head of heads) {
    const src = sourceOf(head.sourceUrl);
    if (!src || isNoise(head.title)) continue;
    const id = (await fingerprint(head.title, head.content)).slice(0, 16);
    const prev = byId.get(id);
    if (prev) {
      const longer = head.content.length > prev.content.length;
      byId.set(id, { ...prev, duplicateCount: prev.duplicateCount + 1, epochSec: Math.max(prev.epochSec, head.epochSec),
        ...(longer ? { content: head.content, contentLevel: head.contentLevel } : {}) });
      continue;
    }
    byId.set(id, {
      id, title: head.title, content: head.content, contentLevel: head.contentLevel, source: src.name, domain: src.domain,
      url: head.url, lang: src.lang ?? lang, tier: 2, epochSec: head.epochSec, query, duplicateCount: 1,
      tagged: false, local: false, tries: 0, symbols: [], theme: "", dims: [], sentiment: 0, importance: 1, note: "",
      official: false, singleSource: false,
    });
  }
  return [...byId.values()];
}

/** 相似標題分群；第二級新聞所在的群只有一個網域時標「單一來源」。 */
export function markSingleSource(items: NewsItem[]): NewsItem[] {
  const g = items.map(i => grams(i.title));
  const parent = items.map((_, k) => k);
  const find = (k: number): number => (parent[k] === k ? k : (parent[k] = find(parent[k])));
  // 候選配對：每則只用自己「最少見」的 floor(0.45×n)+1 個兩字組去找。
  // 相似（重疊比例 ≥ 0.55）時，a 不在 b 裡的兩字組最多 0.45×|a| 個，所以這幾個裡至少一個是共同的，不會漏掉；
  // 比對次數卻遠少於兩兩比較（免費方案 CPU 10ms）。
  const index = new Map<string, number[]>();
  g.forEach((set, k) => set.forEach(x => { const l = index.get(x); if (l) l.push(k); else index.set(x, [k]); }));
  const tried = new Set<number>();
  g.forEach((set, a) => {
    if (set.size < 6) return;
    const rare = [...set].sort((x, y) => index.get(x)!.length - index.get(y)!.length).slice(0, Math.floor(set.size * 0.45) + 1);
    for (const x of rare) for (const b of index.get(x)!) {
      if (b === a) continue;
      const key = a < b ? a * 100_000 + b : b * 100_000 + a;
      if (tried.has(key)) continue;
      tried.add(key);
      if (find(a) !== find(b) && similar(set, g[b])) parent[find(a)] = find(b);
    }
  });
  const domains = new Map<number, Set<string>>();
  items.forEach((i, k) => {
    const r = find(k);
    if (!domains.has(r)) domains.set(r, new Set());
    domains.get(r)!.add(i.domain);
  });
  return items.map((i, k) => ({ ...i, singleSource: i.tier === 2 && domains.get(find(k))!.size === 1 }));
}
