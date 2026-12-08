import { collectAll, inboxChunks, inboxSql, parseInbox, COLLECT_HEADERS } from "../src/collect";
import { item } from "./helpers";

const rss = (title: string, n: number) => new Response(`<rss><item><title>${title} - 中央社</title><link>https://x/${n}</link>` +
  `<pubDate>${new Date(Date.UTC(2026, 11, 7)).toUTCString()}</pubDate><description>${title}</description>` +
  `<source url="https://www.cna.com.tw">中央社</source></item></rss>`);

it("合併各查詢的重複新聞，失敗的查詢另外列出，並帶 User-Agent", async () => {
  const seen: (HeadersInit | undefined)[] = [];
  const fetchFn = (async (input: RequestInfo | URL, init?: RequestInit) => {
    seen.push(init?.headers);
    const q = decodeURIComponent(/q=([^&]*)/.exec(String(input))![1]);
    if (q.startsWith("壞")) return new Response("", { status: 503 });
    return rss("央行理監事會決議利率不變", 1);
  }) as typeof fetch;
  const r = await collectAll(fetchFn, [{ q: "甲", lang: "zh" }, { q: "乙", lang: "zh" }, { q: "壞", lang: "zh" }]);
  expect(r.items).toHaveLength(1);
  expect(r.ok).toBe(2);
  expect(r.failed).toEqual(["壞 (503)"]);
  expect(seen.every(h => h === COLLECT_HEADERS)).toBe(true);
});

it("切段後每段不超過上限，內容可完整還原", () => {
  const items = Array.from({ length: 300 }, (_, k) => item({ id: "id" + k, title: "標題" + k, content: "內容".repeat(200) }));
  const chunks = inboxChunks(items, 20_000);
  expect(chunks.length).toBeGreaterThan(1);
  for (const c of chunks) expect(new TextEncoder().encode(c).length).toBeLessThanOrEqual(20_000);
  expect(chunks.flatMap(parseInbox).map(i => i.id)).toEqual(items.map(i => i.id));
});

it("SQL 跳脫單引號，一段一個 INSERT", () => {
  const sql = inboxSql(inboxChunks([item({ id: "a", title: "It's 台積電" })]), 1000);
  expect(sql.trim().split("\n")).toHaveLength(1);
  expect(sql).toContain("It''s 台積電");
  expect(sql).toMatch(/^INSERT INTO inbox \(created_at, body\) VALUES \(1000, '/);
});

it("收件匣格式不對時回空陣列", () => {
  expect(parseInbox("not json")).toEqual([]);
  expect(parseInbox("{}")).toEqual([]);
  expect(parseInbox('[{"x":1}]')).toEqual([]);
});
