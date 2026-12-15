import { isTradingDay, taipeiDay } from "../src/holidays";
import { blocksNeedingDigest, digestBlock, contentHash, buildReport, fallbackReport, type Digest } from "../src/digest";
import { item, T } from "./helpers";
import { env, fakeDeps, resJson } from "./fakes";

const digestOf = (key: string, ids: string[]): Digest => ({
  key, day: key.split("|")[0], theme: key.split("|")[1] ?? "", count: ids.length, contentHash: contentHash(ids), updatedAt: 0,
  points: [{ text: "舊重點", symbols: [], sentiment: 0, count: ids.length, sourceIds: ids }],
});

it("週六、休市日不是交易日，補班日是", () => {
  expect(isTradingDay("2026-12-05")).toBe(false);
  expect(isTradingDay("2026-12-07")).toBe(true);
  expect(isTradingDay("2026-10-09")).toBe(false);
  expect(isTradingDay("2025-02-08")).toBe(true);
});

it("台北日期以 UTC+8 計算", () => expect(taipeiDay(Date.UTC(2026, 11, 6, 17) / 1000)).toBe("2026-12-07"));

it("依台北日期與題材分組，內容沒變的組不重新整理", () => {
  const items = [item({ id: "a", theme: "半導體", tagged: true, epochSec: T })];
  expect(blocksNeedingDigest(items, new Map()).map(b => b.key)).toEqual(["2026-12-07|半導體"]);
  const d = digestOf("2026-12-07|半導體", ["a"]);
  expect(blocksNeedingDigest(items, new Map([[d.key, d]]))).toEqual([]);
});

it("未標註的新聞不進重點；一次最多 3 組、新聞多的先", () => {
  const items = ["A", "B", "C", "D"].flatMap((th, k) => Array.from({ length: k + 1 }, (_, j) => item({ id: th + j, theme: th, tagged: true })));
  items.push(item({ id: "x", theme: "E", tagged: false }));
  expect(blocksNeedingDigest(items, new Map()).map(b => b.key.split("|")[1])).toEqual(["D", "C", "B"]);
});

it("增量整理只送新的新聞，並保留舊重點來源", async () => {
  const deps = fakeDeps({ responses: [resJson({ p: [{ t: "合併後重點", s: [], m: 0, o: [0], i: [0] }] })] });
  const old = digestOf("2026-12-07|半導體", ["a"]);
  const d = await digestBlock(env, deps, old.key, [item({ id: "a" }), item({ id: "b", title: "新的一則" })], old);
  expect(deps.calls[0].user).toContain("新的一則");
  expect(deps.calls[0].user).not.toContain(item({ id: "a" }).title);
  expect(d.points).toHaveLength(1);
  expect(d.points[0].sourceIds.sort()).toEqual(["a", "b"]);
  expect(d.contentHash).toBe(contentHash(["a", "b"]));
});

it("AI 漏掉的新聞與沒被合併的舊重點都保留", async () => {
  const deps = fakeDeps({ responses: [resJson({ p: [{ t: "新重點", s: [], m: 1, o: [], i: [0] }] })] });
  const old = digestOf("k|t", ["a"]);
  const d = await digestBlock(env, deps, "k|t", [item({ id: "a" }), item({ id: "b" }), item({ id: "c", title: "漏掉的" })], old);
  expect(d.points.flatMap(p => p.sourceIds).sort()).toEqual(["a", "b", "c"]);
  expect(d.points.map(p => p.text)).toEqual(expect.arrayContaining(["舊重點", "新重點", "漏掉的"]));
});

it("AI 失敗時新聞標題直接成為重點", async () => {
  const deps = fakeDeps({ exhausted: true });
  const d = await digestBlock(env, deps, "k|t", [item({ id: "b", title: "新的一則" })], undefined);
  expect(d.points).toEqual([expect.objectContaining({ text: "新的一則", sourceIds: ["b"] })]);
});

it("公共報告只含公共欄位；AI 失敗回 null", async () => {
  const deps = fakeDeps({ responses: [resJson({ summary: "市場整理", outlook: "盤整", themes: ["半導體"], key: [{ i: 0, why: "重要" }], overview: ["一", "二"] })] });
  const r = await buildReport(env, deps, "2026-12-07", [digestOf("2026-12-07|半導體", ["a"])], [item({ id: "a" })]);
  expect(r).toMatchObject({ day: "2026-12-07", summary: "市場整理", outlook: "盤整", themes: ["半導體"], keyNews: [{ id: "a", why: "重要" }], overview: ["一", "二"] });
  expect(Object.keys(r!).sort()).toEqual(["createdAt", "day", "keyNews", "outlook", "overview", "summary", "themes"]);
  expect(await buildReport(env, fakeDeps({ exhausted: true }), "d", [], [])).toBeNull();
});

it("報告展望只接受三種值", async () => {
  const deps = fakeDeps({ responses: [resJson({ summary: "s", outlook: "大漲", themes: [], key: [], overview: [] })] });
  expect((await buildReport(env, deps, "d", [], []))!.outlook).toBe("盤整");
});

it("題材含「|」時日期與題材仍正確", async () => {
  const deps = fakeDeps({ exhausted: true });
  const d = await digestBlock(env, deps, "2026-12-07|A|B", [item({ id: "x", tagged: true, theme: "A|B" })], undefined);
  expect(d.day).toBe("2026-12-07");
  expect(d.theme).toBe("A|B");
});

it("保底報告只用既有重點與新聞，欄位與正式報告相同", () => {
  const d1 = { ...digestOf("2026-12-07|半導體", ["a", "b"]), points: [{ text: "台積電擴產", symbols: [], sentiment: 0, count: 2, sourceIds: ["a", "b"] }] };
  const d2 = { ...digestOf("2026-12-07|總經", ["c"]), points: [{ text: "央行利率不變", symbols: [], sentiment: 0, count: 1, sourceIds: ["c"] }] };
  const r = fallbackReport("2026-12-07", [d2, d1], [item({ id: "a", note: "法說會" })], 5);
  expect(r.outlook).toBe("盤整");
  expect(r.themes).toEqual(["半導體", "總經"]);
  expect(r.overview).toEqual(["台積電擴產", "央行利率不變"]);
  expect(r.keyNews).toEqual([{ id: "a", why: "法說會" }]);
  expect(r.summary).toContain("半導體");
  expect(Object.keys(r).sort()).toEqual(["createdAt", "day", "keyNews", "outlook", "overview", "summary", "themes"]);
});

it("沒有任何資料時保底報告仍可產生", () => {
  const r = fallbackReport("2026-12-07", [], [], 0);
  expect(r.summary).toBe("今日新聞量較少。");
  expect(r.overview).toEqual([]);
});
