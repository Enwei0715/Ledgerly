import { parseRss, googleNewsUrl } from "../src/rss";
import { sourceOf } from "../src/config/sources";
import { DIMENSIONS, DIMENSION_KEYWORDS } from "../src/config/dimensions";
import { QUERIES } from "../src/config/queries";

const xml = `<rss><channel><item><title>台積電法說會釋利多 - 經濟日報</title><link>https://news.google.com/x</link>
<pubDate>Mon, 07 Dec 2026 02:00:00 GMT</pubDate><description>&lt;a href="u"&gt;台積電&lt;/a&gt; 今日&amp;明日</description>
<source url="https://money.udn.com">經濟日報</source></item></channel></rss>`;

it("解析標題並去掉來源字尾", () => {
  const [h] = parseRss(xml);
  expect(h.title).toBe("台積電法說會釋利多");
  expect(h.source).toBe("經濟日報");
  expect(h.sourceUrl).toBe("https://money.udn.com");
  expect(h.url).toBe("https://news.google.com/x");
  expect(h.epochSec).toBe(Date.UTC(2026, 11, 7, 2) / 1000);
  expect(h.contentLevel).toBe("摘要");
  expect(h.content).toBe("台積電 今日&明日");
});

it("沒有內容時內容範圍是 title", () => {
  const [h] = parseRss("<item><title>只有標題</title></item>");
  expect(h.contentLevel).toBe("title");
});

it("沒有 title 的 item 略過", () => expect(parseRss("<item><link>x</link></item>")).toEqual([]));

it("sourceOf 比對子網域，不比對相似網域", () => {
  expect(sourceOf("https://www.cna.com.tw/news/1")?.name).toBe("中央社");
  expect(sourceOf("https://evil-cna.com.tw/")).toBeUndefined();
  expect(sourceOf("not a url")).toBeUndefined();
});

it("八大面向都有中英文關鍵字", () => {
  expect(DIMENSIONS).toHaveLength(8);
  DIMENSIONS.forEach(d => expect(DIMENSION_KEYWORDS[d].length).toBeGreaterThanOrEqual(10));
});

it("Google 新聞網址依語言設定地區並限 2 天", () => {
  expect(googleNewsUrl({ q: "央行 利率", lang: "zh" })).toBe(
    "https://news.google.com/rss/search?q=%E5%A4%AE%E8%A1%8C%20%E5%88%A9%E7%8E%87%20when%3A2d&hl=zh-TW&gl=TW&ceid=TW:zh-Hant");
  expect(googleNewsUrl({ q: "Federal Reserve", lang: "en" })).toContain("&hl=en-US&gl=US&ceid=US:en");
});

it("查詢清單涵蓋中英文與每個白名單網域", () => {
  expect(QUERIES.some(q => q.lang === "en")).toBe(true);
  expect(QUERIES.some(q => q.q.startsWith("site:reuters.com"))).toBe(true);
});

it("Google 新聞的 description 只是標題加來源時不當成摘要", () => {
  const g = (title: string, desc: string) => parseRss(`<item><title>${title} - AP News</title>` +
    `<description>${desc}</description><source url="https://apnews.com">AP News</source></item>`)[0];
  const h = g("Fed holds rates", `&lt;a href="u"&gt;Fed holds rates&lt;/a&gt;&amp;nbsp;&amp;nbsp;&lt;font color="#6f6f6f"&gt;AP News&lt;/font&gt;`);
  expect(h.content).toBe("");
  expect(h.contentLevel).toBe("title");
  // 標題後面還有真正的內容時保留
  const k = g("Fed holds rates", `Fed holds rates as inflation cools, officials say more data needed`);
  expect(k.contentLevel).toBe("摘要");
});
