import type { Env } from "./index";
import type { NewsItem } from "./types";
import { mergeCollected, type Store } from "./store";
import { D1Store } from "./d1store";
import { MODELS, pickTagBatch, usageDay, type AiDeps } from "./ai";
import { localTag } from "./localTag";
import { QUERIES } from "./config/queries";
import { googleNewsUrl, parseRss } from "./rss";
import { toItems, markSingleSource } from "./dedupe";
import { OFFICIAL_URLS, officialItems, markOfficial } from "./official";
import { blocksNeedingDigest, digestBlock, buildReport } from "./digest";
import { isTradingDay, taipeiDay } from "./holidays";
import { publish, r2Bucket, type Bucket } from "./publish";

export type Step = "collect" | "official" | "tag" | "digest" | "report" | "publish" | "idle";

const MIN = 60_000, HOUR = 60 * MIN, DAY_SEC = 86400;
const COLLECT_EVERY = 3 * HOUR, OFFICIAL_EVERY = HOUR, RETAG_EVERY = 30 * MIN, REPORT_RETRY = 30 * MIN;
const QUERIES_PER_TICK = 25, TAG_BATCHES = 2, KEEP_DAYS = 14, LOCAL_TAG_MAX = 400, PUBLISH_EVERY = 15 * MIN;

export interface TickDeps extends Partial<AiDeps> { bucket?: Bucket }

/**
 * 每次 Cron 只推進一步（免費方案：每次連外 ≤ 50、CPU 10ms）。
 * 順序：蒐集 → 官方 → 標註 → 整理重點 → 重新標註本機標過的 → 報告 → 發布。
 */
export async function tick(env: Env, now: number, store: Store = new D1Store(env.DB), d: TickDeps = {}): Promise<Step> {
  // Workers 的 fetch 必須以全域方式呼叫，不能當成物件方法（否則 Illegal invocation）
  const deps: AiDeps = { fetch: d.fetch ?? ((input, init) => fetch(input, init)), now, usage: d.usage ?? store };
  const bucket = d.bucket ?? r2Bucket(env.PUBLIC);
  const nowSec = Math.floor(now / 1000);
  const num = async (k: string) => Number((await store.get(k)) ?? 0);
  const dirty = () => store.set("dirty", "1");
  /** 新聞有變動，題材重點要重新檢查（沒變動時不必每次讀整批新聞） */
  const touch = () => store.set("digest.dirty", "1");

  const today = taipeiDay(nowSec);
  if ((await store.get("prune.day")) !== today) {
    await store.prune(nowSec - KEEP_DAYS * DAY_SEC, taipeiDay(nowSec - KEEP_DAYS * DAY_SEC));
    await store.set("prune.day", today);
  }

  // 1. 蒐集（分批走完查詢清單）
  const cursor = await num("collect.cursor");
  if (cursor > 0 || now - (await num("collect.doneAt")) >= COLLECT_EVERY) {
    // 先在記憶體合併，再一次寫入（D1 免費方案每次執行最多 50 個查詢）
    const got = new Map<string, NewsItem>();
    for (const q of QUERIES.slice(cursor, cursor + QUERIES_PER_TICK)) {
      try {
        const r = await deps.fetch(googleNewsUrl(q), { headers: { "User-Agent": "LedgerlyNews/1.0 (+https://enwei.org)", "Accept": "application/rss+xml, application/xml" } });
        if (!r.ok) { console.warn("collect status", r.status, q.q); continue; }
        for (const i of await toItems(parseRss(await r.text()), q.q, q.lang)) {
          const o = got.get(i.id);
          got.set(i.id, o ? mergeCollected(o, i) : i);
        }
      } catch (e) { console.error("collect failed", q.q, String(e)); /* 單一查詢失敗不影響其他查詢 */ }
    }
    await store.addItems([...got.values()]);
    const next = cursor + QUERIES_PER_TICK >= QUERIES.length ? 0 : cursor + QUERIES_PER_TICK;
    await store.set("collect.cursor", String(next));
    if (next === 0) {
      await store.set("collect.doneAt", String(now));
      await relabel(store, nowSec);
    }
    await touch();
    await dirty();
    return "collect";
  }

  // 2. 官方重大訊息
  if (now - (await num("official.at")) >= OFFICIAL_EVERY) {
    const got: NewsItem[] = [];
    for (const [market, url] of Object.entries(OFFICIAL_URLS) as [keyof typeof OFFICIAL_URLS, string][]) {
      try {
        const r = await deps.fetch(url);
        if (r.ok) got.push(...await officialItems(await r.json(), market));
      } catch (e) { console.error("official failed", market, String(e)); /* 稍後重試 */ }
    }
    await store.addItems(got);
    await relabel(store, nowSec);
    await store.set("official.at", String(now));
    await touch();
    await dirty();
    return "official";
  }

  // 有新資料時每 15 分鐘至少發布一次：App 先拿到關鍵字標註的版本，不必等 AI 全部標完
  if ((await store.get("dirty")) === "1" && now - (await num("publish.at")) >= PUBLISH_EVERY) return doPublish(store, bucket, now);

  // 3. 標註（未標註的一定要標，最新的先；AI 不能用時一次用關鍵字標完）
  if (!(await aiAvailable(env, deps))) {
    const all = await store.untagged(LOCAL_TAG_MAX);
    if (all.length) {
      await store.putItems(all.map(localTag));
      await relabel(store, nowSec, false);
      await touch();
      await dirty();
      return "tag";
    }
  }
  let pending = await store.untagged(40);
  if (pending.length) {
    const known = await knownThemes(store, nowSec);
    for (let b = 0; b < TAG_BATCHES && pending.length; b++) {
      const done = await pickTagBatch(env, deps, pending, known);
      await store.putItems(done);
      const ids = new Set(done.map(i => i.id));
      pending = pending.filter(i => !ids.has(i.id));
    }
    // 新標上的代號立即比對官方訊息（不用等下一次官方步驟）
    await relabel(store, nowSec, false);
    await touch();
    await dirty();
    return "tag";
  }

  // 4. 題材重點（最近 3 天；新聞有變動才檢查）
  if ((await store.get("digest.dirty")) !== "0") {
    const recent3 = await store.recent(nowSec - 3 * DAY_SEC);
    const digests = await store.digests();
    const blocks = blocksNeedingDigest(recent3, digests);
    if (blocks.length) {
      for (const blk of blocks) await store.putDigest(await digestBlock(env, deps, blk.key, blk.items, digests.get(blk.key)));
      await dirty();
      return "digest";
    }
    await store.set("digest.dirty", "0");
  }

  // 5. 本機標過的，AI 有額度時重新標註（每 30 分鐘最多一次，避免 AI 不能用時一直重試）
  if (now - (await num("retag.at")) >= RETAG_EVERY && (await aiAvailable(env, deps))) {
    const locals = await store.localTagged(40);
    if (locals.length) {
      await store.set("retag.at", String(now));
      const known = await knownThemes(store, nowSec);
      let todo = locals;
      for (let b = 0; b < TAG_BATCHES && todo.length; b++) {
        const done = await pickTagBatch(env, deps, todo, known);
        await store.putItems(done);
        const ids = new Set(done.map(i => i.id));
        todo = todo.filter(i => !ids.has(i.id));
      }
      await touch();
      await dirty();
      return "tag";
    }
  }

  // 6. 公共市場報告（交易日台北 07:30 後；失敗每 30 分鐘重試）
  const minutes = ((nowSec + 8 * 3600) % DAY_SEC) / 60;
  if (minutes >= 7 * 60 + 30 && isTradingDay(today) && !(await store.report(today))
      && now - (await num("report.triedAt")) >= REPORT_RETRY) {
    await store.set("report.triedAt", String(now));
    const recent2 = await store.recent(nowSec - 2 * DAY_SEC);
    const digests = await store.digests();
    const days = new Set([today, taipeiDay(nowSec - DAY_SEC)]);
    const important = recent2.filter(i => i.tier === 2).sort((a, b) => b.importance - a.importance || b.epochSec - a.epochSec).slice(0, 30);
    const r = await buildReport(env, deps, today, [...digests.values()].filter(x => days.has(x.day)), important);
    if (r) { await store.putReport(r); await dirty(); }
    return "report";
  }

  // 7. 發布
  if ((await store.get("dirty")) === "1") return doPublish(store, bucket, now);
  return "idle";
}

async function doPublish(store: Store, bucket: Bucket, now: number): Promise<Step> {
  // 寫入成功才清除（失敗時下次重試）
  await publish(store, bucket, now);
  await store.set("dirty", "0");
  await store.set("publish.at", String(now));
  return "publish";
}

/** 最近 48 小時重新計算「官方證實」；新蒐集後（single = true）也重算「單一來源」（較耗 CPU）。 */
async function relabel(store: Store, nowSec: number, single = true): Promise<void> {
  const recent = await store.recent(nowSec - 2 * DAY_SEC);
  const officials = recent.filter(i => i.tier === 1);
  const official = markOfficial(recent, officials);
  const marked = single ? markSingleSource(official) : official;
  const changed = marked.filter((m, k) => m.official !== recent[k].official || m.singleSource !== recent[k].singleSource);
  if (changed.length) await store.putItems(changed);
}

async function knownThemes(store: Store, nowSec: number): Promise<string[]> {
  const count = new Map<string, number>();
  for (const i of await store.recent(nowSec - 3 * DAY_SEC)) if (i.tagged && !i.local && i.theme) count.set(i.theme, (count.get(i.theme) ?? 0) + 1);
  return [...count.entries()].sort((a, b) => b[1] - a[1]).slice(0, 80).map(([t]) => t);
}

async function aiAvailable(env: Env, deps: AiDeps): Promise<boolean> {
  const day = usageDay(deps.now);
  for (const m of MODELS) {
    if (!(m.provider === "groq" ? env.GROQ_API_KEY : env.GEMINI_API_KEY)) continue;
    const u = await deps.usage.usageOf(day, m.model);
    if (u.coolingUntil <= deps.now && u.tokens < m.dailyTokens * 0.95) return true;
  }
  return false;
}

export type { NewsItem };
