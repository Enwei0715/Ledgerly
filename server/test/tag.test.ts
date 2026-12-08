import { localTag } from "../src/localTag";
import { chatJson, pickTagBatch, MODELS } from "../src/ai";
import { item } from "./helpers";
import { env, fakeDeps, res429, resJson } from "./fakes";

it("地緣政治新聞標到對應面向", () => {
  const t = localTag(item({ title: "美中關稅戰升溫 台廠供應鏈調整" }));
  expect(t.dims).toContain("地緣政治");
  expect(t.tagged && t.local).toBe(true);
});

it("沒有命中任何面向時歸到金融市場", () => {
  expect(localTag(item({ title: "某某公司今日公告" })).dims).toEqual(["金融市場"]);
});

it("本機題材與多空沿用 App 規則", () => {
  const t = localTag(item({ title: "台積電大漲創新高" }));
  expect(t.theme).toBe("半導體");
  expect(t.sentiment).toBe(1);
});

it("英文新聞也能標面向", () => {
  expect(localTag(item({ title: "Oil prices jump as OPEC cuts output", lang: "en" })).dims).toContain("能源與氣候");
});

it("額度全用完時改用關鍵字標註", async () => {
  const deps = fakeDeps({ exhausted: true });
  const out = await pickTagBatch(env, deps, [item({ id: "a" }), item({ id: "b" })], []);
  expect(out).toHaveLength(2);
  expect(out.every(i => i.tagged && i.local)).toBe(true);
  expect(deps.calls).toHaveLength(0);
});

it("429 會設定冷卻並改用下一個模型", async () => {
  const deps = fakeDeps({ responses: [res429(30), resJson({ r: [] })] });
  await chatJson(env, deps, "s", "u", 100);
  expect(deps.cooled).toEqual([[MODELS[0].model, deps.now + 30_000]]);
  expect(deps.calls.map(c => c.model)).toEqual([MODELS[0].model, MODELS[1].model]);
});

it("沒有金鑰的供應者不呼叫", async () => {
  const deps = fakeDeps({ responses: [resJson({ ok: 1 })] });
  const r = await chatJson({ GEMINI_API_KEY: "m" } as never, deps, "s", "u", 100);
  expect(r).toEqual({ ok: 1 });
  expect(deps.calls.map(c => c.model)).toEqual([MODELS[1].model]);
});

it("AI 標註：面向只保留清單內的值，代號格式不對的丟掉", async () => {
  const deps = fakeDeps({ responses: [resJson({ r: [{ i: 0, s: ["2330", "abc"], t: "AI伺服器", m: 1, p: 4, n: "重點", d: ["外太空", "產業與科技"] }] })] });
  const [x] = await pickTagBatch(env, deps, [item({})], []);
  expect(x.dims).toEqual(["產業與科技"]);
  expect(x.symbols).toEqual(["2330"]);
  expect(x).toMatchObject({ tagged: true, local: false, theme: "AI伺服器", sentiment: 1, importance: 4, note: "重點" });
});

it("AI 漏回的那則 tries+1，滿 3 次改用關鍵字", async () => {
  const deps = fakeDeps({ responses: [resJson({ r: [{ i: 0, s: [], t: "總經", m: 0, p: 2, n: "", d: ["總體經濟"] }] })] });
  const out = await pickTagBatch(env, deps, [item({ id: "a" }), item({ id: "b", tries: 0 }), item({ id: "c", tries: 2 })], []);
  const by = Object.fromEntries(out.map(i => [i.id, i]));
  expect(by.a.local).toBe(false);
  expect(by.b).toMatchObject({ tagged: false, tries: 1 });
  expect(by.c).toMatchObject({ tagged: true, local: true });
});

it("每批最多 20 則", async () => {
  const deps = fakeDeps({ responses: [resJson({ r: [] })] });
  const many = Array.from({ length: 30 }, (_, k) => item({ id: String(k) }));
  const out = await pickTagBatch(env, deps, many, []);
  expect(out).toHaveLength(20);
});

it("AI 標註保留原有代號（官方訊息的公司代號）", async () => {
  const deps = fakeDeps({ responses: [resJson({ r: [{ i: 0, s: ["2317"], t: "x", m: 0, p: 2, n: "", d: [] }] })] });
  const [x] = await pickTagBatch(env, deps, [item({ symbols: ["2330"], tier: 1 })], []);
  expect(x.symbols).toEqual(["2330", "2317"]);
});
