import { tick, type Step } from "../src/pipeline";
import { MemoryStore } from "../src/store";
import { MemoryBucket } from "../src/publish";
import { env, fakeDeps, resJson } from "./fakes";
import { collectNews } from "../src/collect";
import { QUERIES } from "../src/config/queries";

// 2026-12-07（週一）台北 08:00 = UTC 00:00
const MON_0800 = Date.UTC(2026, 11, 7, 0);
const SAT_0800 = Date.UTC(2026, 11, 5, 0);

/** 每個查詢回兩則白名單新聞（標題依查詢不同）；官方 API 回一筆重大訊息。 */
function world(now: number, aiDown = false) {
  const rss = (url: string) => {
    const q = decodeURIComponent(/q=([^&]*)/.exec(url)![1]);
    const pub = new Date(now - 3600_000).toUTCString();
    const one = (n: number) => `<item><title>${q} 第${n}則消息 - 中央社</title><link>https://x/${n}</link><pubDate>${pub}</pubDate>` +
      `<description>${q} 內容${n}</description><source url="https://www.cna.com.tw">中央社</source></item>`;
    return new Response(`<rss>${one(1)}${one(2)}</rss>`);
  };
  const other = (url: string) => {
    if (url.includes("news.google.com")) return rss(url);
    if (url.includes("t187ap04_L")) return Response.json([{ "發言日期": "1151207", "發言時間": "73000", "公司代號": "2330", "公司名稱": "台積電", "主旨 ": "重大訊息", "說明": "" }]);
    if (url.includes("t187ap04_O")) return Response.json([]);
    return new Response("", { status: 404 });
  };
  const ai = (url: string, user: string, system: string) => {
    if (system.includes("市場評論")) return resJson({ summary: "大局", outlook: "盤整", themes: ["總經"], key: [], overview: ["一"] })(url);
    const n = (user.match(/^\d+\. /gm) ?? []).length;
    if (system.includes("標註員")) return resJson({ r: Array.from({ length: n }, (_, i) => ({ i, s: i === 0 ? ["2330"] : [], t: "總經", m: 0, p: 3, n: "", d: ["總體經濟"] })) })(url);
    return resJson({ p: [{ t: "整理後重點", s: [], m: 0, o: [], i: Array.from({ length: n }, (_, i) => i) }] })(url);
  };
  const deps = fakeDeps({ now, other, ai: aiDown ? undefined : ai, exhausted: aiDown });
  return deps;
}

/** 模擬 GitHub Actions：把各查詢的新聞與官方重大訊息寫進收件匣。 */
async function seeded(now: number, store = new MemoryStore()): Promise<MemoryStore> {
  store.addInbox((await collectNews(world(now).fetch, QUERIES)).items);
  return store;
}

async function run(start: number, ticks: number, store?: MemoryStore, bucket = new MemoryBucket(), aiDown = false) {
  store ??= await seeded(start);
  const steps: Step[] = [];
  const perTick: number[] = [];
  for (let k = 0; k < ticks; k++) {
    const now = start + k * 300_000;
    const deps = world(now, aiDown);
    steps.push(await tick(env, now, store, { ...deps, bucket }));
    perTick.push(deps.fetched.length);
  }
  return { steps, perTick, store, bucket };
}

it("收件匣有新聞時，第一步收進並清空收件匣，不連外", async () => {
  const { steps, perTick, store } = await run(MON_0800, 1);
  expect(steps).toEqual(["collect"]);
  expect(perTick[0]).toBe(0);
  expect(store.inbox).toEqual([]);
  expect(store.items.size).toBeGreaterThan(0);
});

it("收件匣是空的時不蒐集，也不連 Google 新聞或官方網站", async () => {
  const deps = world(MON_0800);
  expect(await tick(env, MON_0800, new MemoryStore(), { ...deps, bucket: new MemoryBucket() })).not.toBe("collect");
  expect(deps.fetched.filter(u => /news.google|twse|tpex/.test(u))).toEqual([]);
});

it("收件匣格式不對的段落照樣刪除，不會卡住", async () => {
  const store = new MemoryStore();
  store.inbox.push({ id: 99, body: "broken" });
  const warn = console.warn; console.warn = () => {};
  try { expect(await tick(env, MON_0800, store, { ...world(MON_0800), bucket: new MemoryBucket() })).toBe("collect"); }
  finally { console.warn = warn; }
  expect(store.inbox).toEqual([]);
});

it("一次執行的連外請求不超過 40", async () => {
  const { perTick } = await run(MON_0800, 40);
  expect(Math.max(...perTick)).toBeLessThanOrEqual(40);
});

it("依序收進、標註、整理、報告、發布，之後進入 idle", async () => {
  const { steps, bucket, store } = await run(MON_0800, 40);
  const first = (s: Step) => steps.indexOf(s);
  expect(first("collect")).toBe(0);
  expect(first("tag")).toBeGreaterThan(first("collect"));
  expect(first("digest")).toBeGreaterThan(first("tag"));
  expect(first("report")).toBeGreaterThan(first("digest"));
  const afterReport = steps.slice(first("report"));
  expect(afterReport).toContain("publish");
  expect(afterReport.indexOf("idle")).toBeGreaterThan(afterReport.indexOf("publish"));
  expect(await bucket.get("manifest.json")).not.toBeNull();
  expect(await store.report("2026-12-07")).not.toBeNull();
  expect([...store.items.values()].every(i => i.tagged)).toBe(true);
});

it("官方訊息保留公司代號，標註後同代號的新聞立即標官方證實", async () => {
  const { store, steps } = await run(MON_0800, 6);
  const all = [...store.items.values()];
  expect(all.some(i => i.tier === 1 && i.symbols.includes("2330"))).toBe(true);
  const firstTag = steps.indexOf("tag");
  expect(firstTag).toBeGreaterThan(-1);
  expect(all.some(i => i.tier === 2 && i.symbols.includes("2330") && i.official)).toBe(true);
});

it("週末不產生報告", async () => {
  const { steps } = await run(SAT_0800, 40);
  expect(steps).not.toContain("report");
});

it("AI 完全不能用時仍全部標註（關鍵字）並發布", async () => {
  const { steps, store } = await run(MON_0800, 40, await seeded(MON_0800), new MemoryBucket(), true);
  expect([...store.items.values()].every(i => i.tagged && i.local)).toBe(true);
  expect(steps.indexOf("idle")).toBeGreaterThan(steps.indexOf("publish"));
});

it("收件匣有新資料時下一次執行就收進，保留已有的標註", async () => {
  const store = await seeded(MON_0800);
  const first = await run(MON_0800, 30, store);
  expect(first.steps).toContain("idle");
  await seeded(MON_0800 + 3600_000, store);
  const later = await run(MON_0800 + 3600_000, 1, store, first.bucket);
  expect(later.steps).toEqual(["collect"]);
  expect([...store.items.values()].filter(i => i.tier === 2).every(i => i.tagged)).toBe(true);
});

it("預設的 fetch 以全域方式呼叫（Workers 不允許改變 this）", async () => {
  const real = globalThis.fetch;
  const strict = function (this: unknown, _input: RequestInfo | URL) {
    if (this !== undefined && this !== globalThis) throw new TypeError("Illegal invocation");
    return Promise.resolve(Response.json([]));
  };
  globalThis.fetch = strict as typeof fetch;
  const errors: unknown[] = [];
  const orig = console.error;
  console.error = (...a: unknown[]) => { errors.push(a); };
  try {
    // 有待標註的新聞，會呼叫 AI（連外）
    await tick(env, MON_0800, busyStore(1, MON_0800 / 1000), { bucket: new MemoryBucket() });
  } finally {
    globalThis.fetch = real;
    console.error = orig;
  }
  expect(errors).toEqual([]);
});

function busyStore(n: number, nowSec: number): MemoryStore {
  const s = new MemoryStore();
  for (let k = 0; k < n; k++) s.items.set("u" + k, baseItem("u" + k, nowSec - k * 30));
  s.kv.set("prune.day", "2026-12-07");
  s.kv.set("dirty", "1"); s.kv.set("publish.at", String(nowSec * 1000));
  return s;
}
function baseItem(id: string, epochSec: number) {
  return { id, title: "央行理監事會決議利率不變" + id, content: "", contentLevel: "title" as const, source: "中央社", domain: "cna.com.tw", url: "",
    lang: "zh" as const, tier: 2 as const, epochSec, query: "q", duplicateCount: 1, tagged: false, local: false, tries: 0, symbols: [], theme: "",
    dims: [], sentiment: 0, importance: 1, note: "", official: false, singleSource: false };
}

it("AI 不能用時一次用關鍵字標完全部待標註", async () => {
  const store = busyStore(300, MON_0800 / 1000);
  const deps = world(MON_0800, true);
  expect(await tick(env, MON_0800, store, { ...deps, bucket: new MemoryBucket() })).toBe("tag");
  expect([...store.items.values()].every(i => i.tagged && i.local)).toBe(true);
  expect(deps.fetched).toEqual([]);
});

it("待標註很多時，每 15 分鐘仍會發布一次", async () => {
  const store = busyStore(1000, MON_0800 / 1000);
  const { steps } = await run(MON_0800, 6, store);
  expect(steps.slice(0, 4)).toContain("publish");
  expect([...store.items.values()].some(i => !i.tagged)).toBe(true);
});

it("AI 先標最新的新聞", async () => {
  const store = busyStore(100, MON_0800 / 1000);
  await tick(env, MON_0800, store, { ...world(MON_0800), bucket: new MemoryBucket() });
  expect(store.items.get("u0")!.tagged).toBe(true);
  expect(store.items.get("u99")!.tagged).toBe(false);
});

/** 計算每次執行對儲存層的呼叫次數（D1 每次執行最多 50 個查詢）。 */
function counting(store: MemoryStore) {
  const calls: string[] = [];
  const proxy = new Proxy(store, {
    get(t, k, r) {
      const v = Reflect.get(t, k, r);
      return typeof v === "function" ? (...a: unknown[]) => { calls.push(String(k)); return v.apply(t, a); } : v;
    },
  });
  return { store: proxy as MemoryStore, calls };
}

it("每次執行對儲存層的呼叫不超過 30 次，蒐集時只寫入一次", async () => {
  const base = await seeded(MON_0800);
  const { store, calls } = counting(base);
  const bucket = new MemoryBucket();
  for (let k = 0; k < 40; k++) {
    calls.length = 0;
    const now = MON_0800 + k * 300_000;
    const step = await tick(env, now, store, { ...world(now), bucket });
    expect(calls.length).toBeLessThanOrEqual(30);
    if (step === "collect") expect(calls.filter(c => c === "addItems").length).toBe(1);
  }
});

it("沒事可做時不讀取整批新聞", async () => {
  const { store, calls } = counting(new MemoryStore());
  const bucket = new MemoryBucket();
  // 變動後第一次 idle 會檢查一次題材重點；之後連續的 idle 不再讀取
  let idles = 0, prev = "";
  for (let k = 0; k < 40; k++) {
    calls.length = 0;
    const now = MON_0800 + k * 300_000;
    const step = await tick(env, now, store, { ...world(now), bucket });
    if (step === "idle" && prev === "idle") { idles++; expect(calls).not.toContain("recent"); }
    prev = step;
  }
  expect(idles).toBeGreaterThan(0);
});

it("發布失敗時下次重試", async () => {
  const store = new MemoryStore();
  store.kv.set("prune.day", "2026-12-07");
  store.kv.set("dirty", "1"); store.kv.set("digest.dirty", "0");
  const broken = { get: async () => null, put: async () => { throw new Error("R2 down"); } } as unknown as MemoryBucket;
  await expect(tick(env, MON_0800, store, { ...world(MON_0800), bucket: broken })).rejects.toThrow();
  expect(store.kv.get("dirty")).toBe("1");
});

// 2026-12-07（週一）台北 08:35 = UTC 00:35
const MON_0835 = Date.UTC(2026, 11, 7, 0, 35);

it("08:30 後還沒有報告時，報告排在標註之前（不會被擠掉）", async () => {
  const store = busyStore(500, MON_0835 / 1000);
  store.kv.set("publish.at", String(MON_0835));
  expect(await tick(env, MON_0835, store, { ...world(MON_0835), bucket: new MemoryBucket() })).toBe("report");
  expect(await store.report("2026-12-07")).not.toBeNull();
  // 已有報告後回到一般順序
  expect(await tick(env, MON_0835 + 300_000, store, { ...world(MON_0835 + 300_000), bucket: new MemoryBucket() })).toBe("tag");
});

it("08:30 前仍先完成標註，報告排在後面", async () => {
  const store = busyStore(10, MON_0800 / 1000);
  expect(await tick(env, MON_0800, store, { ...world(MON_0800), bucket: new MemoryBucket() })).toBe("tag");
});

it("AI 完全不能用時，交易日仍發布保底報告", async () => {
  const { store, bucket } = await run(MON_0800, 40, await seeded(MON_0800), new MemoryBucket(), true);
  const r = await store.report("2026-12-07");
  expect(r).not.toBeNull();
  expect(r!.outlook).toBe("盤整");
  expect(await bucket.get("news/report/2026-12-07.json")).not.toBeNull();
});

it("題材重點只整理今天與昨天，不再重算更早的日期", async () => {
  const store = new MemoryStore();
  store.kv.set("prune.day", "2026-12-07");
  store.kv.set("report.triedAt", String(MON_0800));
  const old = { ...baseItem("old", MON_0800 / 1000 - 2 * 86400), tagged: true, theme: "總經" };
  const fresh = { ...baseItem("new", MON_0800 / 1000 - 60), tagged: true, theme: "總經" };
  store.items.set(old.id, old); store.items.set(fresh.id, fresh);
  expect(await tick(env, MON_0800, store, { ...world(MON_0800), bucket: new MemoryBucket() })).toBe("digest");
  expect([...store.digestMap.keys()]).toEqual(["2026-12-07|總經"]);
});
