import type { NewsItem } from "./types";
import { fingerprint } from "./dedupe";

/** 第一級官方來源：上市與上櫃公司每日重大訊息（2026-12-08 實測欄位）。 */
export const OFFICIAL_URLS = {
  twse: "https://openapi.twse.com.tw/v1/opendata/t187ap04_L",
  tpex: "https://www.tpex.org.tw/openapi/v1/mopsfin_t187ap04_O",
} as const;
export type Market = keyof typeof OFFICIAL_URLS;

const MOPS_URL = "https://mops.twse.com.tw/mops/#/web/t05st01";

/** 民國日期 YYYMMDD＋時間 HMMSS／HHMMSS（台北時間）→ epoch 秒；格式不對回 null。 */
function rocToEpoch(date: string, time: string): number | null {
  const d = /^(\d{3})(\d{2})(\d{2})$/.exec(date.trim());
  const t = /^(\d{1,2})(\d{2})(\d{2})$/.exec(time.trim().padStart(6, "0"));
  if (!d || !t) return null;
  const ms = Date.UTC(Number(d[1]) + 1911, Number(d[2]) - 1, Number(d[3]), Number(t[1]) - 8, Number(t[2]), Number(t[3]));
  return Number.isFinite(ms) ? ms / 1000 : null;
}

const oneLine = (s: string) => s.replace(/\s+/g, " ").trim();

/** 重大訊息 → 新聞（第一級、官方證實）。鍵名先 trim（證交所「主旨 」尾端有空白）。 */
export async function officialItems(json: unknown[], market: Market): Promise<NewsItem[]> {
  const out: NewsItem[] = [];
  for (const raw of json) {
    if (!raw || typeof raw !== "object") continue;
    const r: Record<string, string> = {};
    for (const [k, v] of Object.entries(raw)) r[k.trim()] = String(v ?? "");
    const code = (market === "twse" ? r["公司代號"] : r["SecuritiesCompanyCode"])?.trim();
    const name = oneLine((market === "twse" ? r["公司名稱"] : r["CompanyName"]) ?? "");
    const subject = oneLine(r["主旨"] ?? "");
    const epochSec = rocToEpoch(r["發言日期"] ?? "", r["發言時間"] ?? "");
    if (!code || !subject || epochSec == null) continue;
    const id = (await fingerprint(`official|${code}|${epochSec}|${subject}`, "")).slice(0, 16);
    out.push({
      id, title: `${name}：${subject}`, content: (r["說明"] ?? "").trim().slice(0, 400), contentLevel: "正文",
      source: "公開資訊觀測站", domain: "mops.twse.com.tw", url: MOPS_URL, lang: "zh", tier: 1, epochSec,
      query: `official:${market}`, duplicateCount: 1, tagged: false, local: false, tries: 0, symbols: [code],
      theme: "", dims: [], sentiment: 0, importance: 1, note: "", official: true, singleSource: false,
    });
  }
  return out;
}

/** 第二級新聞的代號與某則官方訊息相同、時間相差在 windowSec 內 → 官方證實。 */
export function markOfficial(items: NewsItem[], officials: NewsItem[], windowSec = 86400): NewsItem[] {
  const bySym = new Map<string, number[]>();
  for (const o of officials) for (const s of o.symbols) (bySym.get(s) ?? bySym.set(s, []).get(s)!).push(o.epochSec);
  return items.map(i => i.tier !== 2 ? i : {
    ...i,
    official: i.symbols.some(s => (bySym.get(s) ?? []).some(t => Math.abs(t - i.epochSec) <= windowSec)),
  });
}
