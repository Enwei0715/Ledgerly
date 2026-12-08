/** 來源白名單（規格 §7.3.1 第二級）。第一級官方來源由 official.ts 直接抓取，不在這裡。 */
export type Tier = 1 | 2;
export type Lang = "zh" | "en";
export interface Source { domain: string; name: string; tier: Tier; lang: Lang }

export const SOURCES: Source[] = [
  { domain: "cna.com.tw", name: "中央社", tier: 2, lang: "zh" },
  { domain: "money.udn.com", name: "經濟日報", tier: 2, lang: "zh" },
  { domain: "ctee.com.tw", name: "工商時報", tier: 2, lang: "zh" },
  { domain: "cnyes.com", name: "鉅亨網", tier: 2, lang: "zh" },
  { domain: "moneydj.com", name: "MoneyDJ", tier: 2, lang: "zh" },
  { domain: "news.pts.org.tw", name: "公視", tier: 2, lang: "zh" },
  { domain: "cw.com.tw", name: "天下", tier: 2, lang: "zh" },
  { domain: "businessweekly.com.tw", name: "商業周刊", tier: 2, lang: "zh" },
  { domain: "cn.nikkei.com", name: "日經中文網", tier: 2, lang: "zh" },
  { domain: "reuters.com", name: "Reuters", tier: 2, lang: "en" },
  { domain: "apnews.com", name: "AP", tier: 2, lang: "en" },
  { domain: "bloomberg.com", name: "Bloomberg", tier: 2, lang: "en" },
  { domain: "cnbc.com", name: "CNBC", tier: 2, lang: "en" },
  { domain: "asia.nikkei.com", name: "Nikkei Asia", tier: 2, lang: "en" },
  { domain: "bbc.com", name: "BBC", tier: 2, lang: "en" },
  { domain: "wsj.com", name: "WSJ", tier: 2, lang: "en" },
  { domain: "ft.com", name: "Financial Times", tier: 2, lang: "en" },
  { domain: "focustaiwan.tw", name: "Focus Taiwan", tier: 2, lang: "en" },
];

/** 以主網域比對：完全相同或是其子網域（前面接「.」）。 */
export function sourceOf(url: string): Source | undefined {
  let host: string;
  try { host = new URL(url).hostname.toLowerCase(); } catch { return undefined; }
  return SOURCES.find(s => host === s.domain || host.endsWith("." + s.domain));
}
