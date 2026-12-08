import type { ContentLevel, Headline } from "./types";
import type { Query } from "./config/queries";

const itemRe = /<item>([\s\S]*?)<\/item>/g;
const tagRe = (name: string) => new RegExp(`<${name}\\b([^>]*)>([\\s\\S]*?)</${name}\\s*>`);

function unescape(s: string): string {
  return s.replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&quot;/g, "\"").replace(/&apos;|&#39;/g, "'")
    .replace(/&nbsp;/g, " ")
    .replace(/&#(x[0-9a-fA-F]+|[0-9]+);/g, (m, g: string) => {
      const n = g.startsWith("x") ? parseInt(g.slice(1), 16) : parseInt(g, 10);
      return Number.isFinite(n) ? String.fromCodePoint(n) : m;
    })
    .replace(/&amp;/g, "&");
}

/** CDATA、HTML 實體與標籤都去掉，空白壓成一格（等同 App 的 plainText）。 */
function plainText(raw: string): string {
  const cdata = raw.replace(/<!\[CDATA\[/g, "").replace(/\]\]>/g, "");
  return unescape(cdata).replace(/<[^>]*>/g, " ").replace(/\s+/g, " ").trim();
}

/**
 * Google 新聞的 description 只是「標題連結＋來源名稱」，不是摘要：這種情況回空字串，
 * 避免同樣的文字存兩次，也避免 AI 以為讀到了摘要。
 */
function realSummary(summary: string, raw: string, title: string, source: string): string {
  for (const head of [raw, title]) {
    if (head && summary.startsWith(head)) {
      const rest = summary.slice(head.length).replace(/^(?:[\s\-–—|:：]|&nbsp;)+/, "").trim();
      if (!rest || rest === source || (source && source.startsWith(rest))) return "";
    }
  }
  return summary;
}

/** 移植自 App InvestData.parseRss：只讀 RSS 提供的欄位，不抓文章頁。 */
export function parseRss(xml: string): Headline[] {
  const out: Headline[] = [];
  for (const m of xml.matchAll(itemRe)) {
    const body = m[1];
    const get = (name: string) => tagRe(name).exec(body);
    const raw = plainText(get("title")?.[2] ?? "");
    if (!raw) continue;
    const src = get("source");
    const source = src ? plainText(src[2]) : "";
    const sourceUrl = src ? (/url="([^"]*)"/.exec(src[1])?.[1] ?? "") : "";
    const title = source && raw.endsWith(` - ${source}`) ? raw.slice(0, -(source.length + 3)).trim()
      : source ? raw.trim() : (raw.lastIndexOf(" - ") > 0 ? raw.slice(0, raw.lastIndexOf(" - ")).trim() : raw);
    const pub = get("pubDate");
    const ms = pub ? Date.parse(plainText(pub[2])) : NaN;
    const encoded = plainText(get("content:encoded")?.[2] ?? "");
    const summary = realSummary(plainText(get("description")?.[2] ?? ""), raw, title, source);
    const level: ContentLevel = encoded ? "正文" : summary ? "摘要" : "title";
    out.push({
      title, source, sourceUrl, url: plainText(get("link")?.[2] ?? ""),
      epochSec: Number.isFinite(ms) ? Math.floor(ms / 1000) : 0,
      content: encoded || summary, contentLevel: level,
    });
  }
  return out.sort((a, b) => b.epochSec - a.epochSec);
}

/** Google 新聞 RSS 搜尋網址（限近 2 天）。 */
export function googleNewsUrl(q: Query): string {
  const region = q.lang === "zh" ? "hl=zh-TW&gl=TW&ceid=TW:zh-Hant" : "hl=en-US&gl=US&ceid=US:en";
  return `https://news.google.com/rss/search?q=${encodeURIComponent(`${q.q} when:2d`)}&${region}`;
}
