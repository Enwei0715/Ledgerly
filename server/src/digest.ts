import type { Env } from "./index";
import type { NewsItem } from "./types";
import { REPORT_SHARE, chatJson, type AiDeps } from "./ai";
import { taipeiDay } from "./holidays";

export interface DigestPoint { text: string; symbols: string[]; sentiment: number; count: number; sourceIds: string[] }
/** 「日期|題材」的重點；contentHash 為組內新聞 id 的雜湊，用來判斷要不要重新整理。 */
export interface Digest { key: string; day: string; theme: string; points: DigestPoint[]; count: number; contentHash: string; updatedAt: number }
export interface PublicReport {
  day: string; summary: string; outlook: "偏多" | "盤整" | "偏空"; themes: string[];
  keyNews: { id: string; why: string }[]; overview: string[]; createdAt: number;
}

/** id 排序後的 FNV-1a 雜湊（同步、便宜）。 */
export function contentHash(ids: string[]): string {
  let h = 0x811c9dc5;
  for (const ch of [...ids].sort().join(",")) { h ^= ch.charCodeAt(0); h = Math.imul(h, 0x01000193) >>> 0; }
  return h.toString(16);
}

/** 已標註新聞依「台北日期|題材」分組；只回內容有變的組，最多 3 組，新聞多的先。 */
export function blocksNeedingDigest(items: NewsItem[], digests: Map<string, Digest>): { key: string; items: NewsItem[] }[] {
  const groups = new Map<string, NewsItem[]>();
  for (const i of items) {
    if (!i.tagged || !i.theme) continue;
    const key = `${taipeiDay(i.epochSec)}|${i.theme}`;
    (groups.get(key) ?? groups.set(key, []).get(key)!).push(i);
  }
  return [...groups.entries()]
    .filter(([k, list]) => digests.get(k)?.contentHash !== contentHash(list.map(i => i.id)))
    .sort((a, b) => b[1].length - a[1].length)
    .slice(0, 3)
    .map(([key, list]) => ({ key, items: list }));
}

const CODE = /^[0-9]{4,6}[A-Z]?$/;
const DIGEST_SYSTEM = (day: string, theme: string) =>
  `你是台股新聞編輯。以下是 ${day}「${theme}」題材的既有重點（P 編號）與新進新聞（數字編號）。` +
  "把新進新聞併入既有重點或成為新的重點；同一事件只寫一次。每筆新聞的編號必須且只能歸入一個重點，不能漏掉。" +
  "每點 40 字內、具體（公司、數字、事件），標出相關台股代號（確定的才填）、對相關個股的多空（-2～2）。內容只有標題時不可假設讀到正文。" +
  "o 是被這個重點取代的既有重點編號陣列（數字，不含 P），i 是歸入的新進新聞編號陣列。" +
  "只回 JSON：{\"p\": [{\"t\": 重點, \"s\": [代號], \"m\": 數字, \"o\": [既有編號], \"i\": [新聞編號]}]}";

const titlePoint = (n: NewsItem): DigestPoint =>
  ({ text: n.title.slice(0, 80), symbols: n.symbols, sentiment: n.sentiment, count: Math.max(1, n.duplicateCount), sourceIds: [n.id] });

/**
 * 增量整理：只送「不在舊重點來源裡」的新聞，加上舊重點文字，請 AI 合併。
 * 沒被合併的舊重點原樣保留；AI 漏掉或失敗時，新聞標題直接成為重點（不遺漏）。
 */
export async function digestBlock(env: Env, deps: AiDeps, key: string, items: NewsItem[], old: Digest | undefined): Promise<Digest> {
  // 日期不含「|」：只切第一個，題材本身含「|」也不會被截斷
  const cut = key.indexOf("|");
  const day = cut < 0 ? key : key.slice(0, cut), theme = cut < 0 ? "" : key.slice(cut + 1);
  const oldPoints = old?.points ?? [];
  const seen = new Set(oldPoints.flatMap(p => p.sourceIds));
  const fresh = items.filter(i => !seen.has(i.id));
  let points: DigestPoint[] = [...oldPoints];
  if (fresh.length) {
    const user = [
      ...oldPoints.map((p, k) => `P${k}. ${p.text}`),
      ...fresh.map((n, k) => `${k}. [${n.contentLevel}] ${n.title}` + (n.content ? `\n來源內容：${n.content.slice(0, 300)}` : "")),
    ].join("\n\n");
    const r: any = await chatJson(env, deps, DIGEST_SYSTEM(day, theme), user, 60 * (fresh.length + oldPoints.length) + 300);
    const replaced = new Set<number>(), used = new Set<number>();
    const made: DigestPoint[] = [];
    for (const p of Array.isArray(r?.p) ? r.p : []) {
      const o = (Array.isArray(p?.o) ? p.o : []).map(Number).filter((k: number) => Number.isInteger(k) && k >= 0 && k < oldPoints.length && !replaced.has(k));
      const i = (Array.isArray(p?.i) ? p.i : []).map(Number).filter((k: number) => Number.isInteger(k) && k >= 0 && k < fresh.length && !used.has(k));
      if (!String(p?.t ?? "").trim() || (o.length === 0 && i.length === 0)) continue;
      o.forEach((k: number) => replaced.add(k)); i.forEach((k: number) => used.add(k));
      const src = [...o.flatMap((k: number) => oldPoints[k].sourceIds), ...i.map((k: number) => fresh[k].id)];
      made.push({
        text: String(p.t).slice(0, 80),
        symbols: [...new Set((Array.isArray(p.s) ? p.s : []).map((s: unknown) => String(s).trim()).filter((s: string) => CODE.test(s)))].slice(0, 5) as string[],
        sentiment: Math.max(-2, Math.min(2, Math.round(Number(p.m)) || 0)),
        count: o.reduce((a: number, k: number) => a + oldPoints[k].count, 0) + i.reduce((a: number, k: number) => a + Math.max(1, fresh[k].duplicateCount), 0),
        sourceIds: src,
      });
    }
    points = [...oldPoints.filter((_, k) => !replaced.has(k)), ...made, ...fresh.filter((_, k) => !used.has(k)).map(titlePoint)];
  }
  return { key, day, theme, points, count: items.length, contentHash: contentHash(items.map(i => i.id)), updatedAt: deps.now };
}

const REPORT_SYSTEM =
  "你是台灣股市的市場評論編輯。根據各題材重點與重要新聞，寫今天的公共市場摘要（不針對任何個人持股，不推薦個股、不給資金配置）。" +
  "summary：120 字內的市場大局；outlook：大盤短期展望，只能是「偏多」「盤整」「偏空」；themes：最值得關注的 3～6 個題材；" +
  "key：最重要的 3～8 則新聞（i 為新聞編號，why 為 30 字內原因）；overview：4～8 條市場大局條列（每條 40 字內）。只依輸入內容判斷。" +
  "只回 JSON：{\"summary\": 字串, \"outlook\": 字串, \"themes\": [字串], \"key\": [{\"i\": 編號, \"why\": 字串}], \"overview\": [字串]}";

/** 公共市場報告：只用公共資料，不含個股推薦與資金配置（屬個人，留到第 5 項）。 */
export async function buildReport(env: Env, deps: AiDeps, day: string, digests: Digest[], important: NewsItem[]): Promise<PublicReport | null> {
  const user = [
    "【題材重點】", ...digests.flatMap(d => d.points.slice(0, 6).map(p => `${d.theme}：${p.text}`)),
    "【重要新聞】", ...important.map((n, k) => `${k}. ${n.title}${n.note ? `（${n.note}）` : ""}`),
  ].join("\n");
  const r: any = await chatJson(env, deps, REPORT_SYSTEM, user, 1500, REPORT_SHARE);
  if (!r || typeof r !== "object") return null;
  const strs = (v: unknown, n: number, len: number) => (Array.isArray(v) ? v : []).map(x => String(x).slice(0, len)).filter(Boolean).slice(0, n);
  const outlook = (["偏多", "盤整", "偏空"] as const).find(o => o === r.outlook) ?? "盤整";
  return {
    day, summary: String(r.summary ?? "").slice(0, 300), outlook, themes: strs(r.themes, 6, 20),
    keyNews: (Array.isArray(r.key) ? r.key : []).flatMap((k: any) => {
      const n = important[Math.round(Number(k?.i))];
      return n ? [{ id: n.id, why: String(k.why ?? "").slice(0, 60) }] : [];
    }).slice(0, 8),
    overview: strs(r.overview, 8, 80), createdAt: deps.now,
  };
}

/**
 * AI 不能用時的保底報告：直接用題材重點與重要新聞組成，不推論、不給展望（固定「盤整」）。
 * 確保交易日一定有報告，App 不會整天空白。
 */
export function fallbackReport(day: string, digests: Digest[], important: NewsItem[], now: number): PublicReport {
  const byCount = [...digests].sort((a, b) => b.count - a.count);
  const themes = [...new Set(byCount.map(d => d.theme).filter(Boolean))].slice(0, 6);
  const points = byCount.flatMap(d => [...d.points].sort((a, b) => b.count - a.count).slice(0, 2).map(p => p.text))
    .filter(Boolean).slice(0, 8);
  const key = important.slice(0, 5).map(n => ({ id: n.id, why: (n.note ?? "").slice(0, 60) }));
  const lead = themes.length ? `今日焦點題材：${themes.slice(0, 3).join("、")}。` : "今日新聞量較少。";
  const summary = (lead + (points[0] ?? important[0]?.title ?? "")).slice(0, 300);
  const overview = points.length ? points.map(t => t.slice(0, 80)) : important.slice(0, 6).map(n => n.title.slice(0, 80));
  return { day, summary, outlook: "盤整", themes: themes.map(t => t.slice(0, 20)), keyNews: key, overview, createdAt: now };
}
