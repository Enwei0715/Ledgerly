# 共用新聞後端（第一階段）實作計畫

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 Cloudflare 建立共用新聞伺服器（蒐集、標註、整理、發布），並讓 App 改成下載伺服器的新聞，不再在手機上用 AI 整理一般新聞。

**Architecture:** `server/` 是一個 TypeScript Cloudflare Worker：一個每 5 分鐘的 Cron 依狀態推進一小步（蒐集 → 標註 → 整理 → 報告 → 發布），進度存在 D1，結果寫進 R2，經 `https://data.enwei.org` 提供下載。邏輯都寫成不依賴 Cloudflare 的純函式，用 vitest 在本機測試；D1／R2 只在薄薄一層轉接程式裡使用。App 端把伺服器檔案的格式與同步判斷放在 `core`（純 Kotlin，CI 跑單元測試），下載與匯入放在 `app`，並沿用現有的 `NewsDataset` 儲存與畫面。

**Tech Stack:** TypeScript 5、Cloudflare Workers（wrangler 4）、D1、R2、vitest 3；Kotlin、kotlinx.serialization、OkHttp、WorkManager。

**Spec:** `docs/superpowers/specs/2026-12-08-shared-backend-design.md`

**範圍：** 規格 §8 第 1 階段，加上 §7.3.1（來源分級與標記）與 §7.3.2 第二層（八大面向）。**不含**：§7.3.2 第一層總經指標（需要 FRED 金鑰與各官方資料端點驗證，另立第 1b 階段計畫）、格式庫、商家字典、重複判斷、地圖金鑰、問 AI、格式回報（第 2～4 階段）。

## Global Constraints

- 個人帳務資料不得送往伺服器。App 對 `data.enwei.org` 只發出 GET，不帶任何使用者資料或識別碼。
- 金鑰不得進版本庫、APK 或備份。伺服器金鑰只用 `wrangler secret`；GitHub Actions 只用 Secrets。
- 公開檔案網址固定為 `https://data.enwei.org/`；不使用 r2.dev。
- 每個公開 JSON 第一層都有 `schema`（整數，本階段＝1）與 `updatedAt`（ISO 8601 UTC）。App 遇到不認得的 `schema` 時沿用快取。
- 每次 Cron 執行：連外請求 ≤ 40 次（免費方案上限 50），避免大量 JSON 解析或序列化；Cron 只有一個：`*/5 * * * *`。
- 只讀 RSS 提供的欄位，不抓文章頁。
- 舊版升級：`NewsItem` 新欄位一律有預設值；既有新聞、報告、對話、公司說明不得被清除。
- 伺服器抓不到時，App 用上次快取；從未成功下載過時，退回本機關鍵字整理（不用 AI）。
- 依 CLAUDE.md：同一次提交更新 `RELEASE_NOTES.md`（標題「帳理 Ledgerly 主.次 更新」，≤ 20 行，不寫修訂號）、`WhatsNew.kt`（`items` 最前面加新 id）、檢查 `Coach.kt` 與 PageTour、新介面文字加入 `app/src/main/assets/i18n_en.tsv`。
- 用詞：正式、精簡的繁體中文。
- 本機沒有 JDK 與 Android SDK：Kotlin 程式的驗證以推送功能分支後的 CI（`:core:test`、`:app:assembleRelease`）為準；伺服器程式在本機用 `npm test`。

## Review Focus

1. 從未下載過伺服器資料、又沒有網路的新安裝 App：新聞頁應顯示「目前沒有新聞」，不能當機或永遠轉圈。→ Task 9 測試 `importFeed` 對空 feed 回傳不變的 store。
2. 伺服器在同一則新聞的標註更新後重新發布：App 應更新該則（以 id 覆蓋），不能出現兩則。→ Task 9 測試 `mergeFeedItems` 以 id 覆蓋。
3. 使用者自己持股的新聞（伺服器沒涵蓋）：舊版本機抓的持股新聞在匯入伺服器資料後仍要保留。→ Task 9 測試 `mergeFeedItems` 保留 `origin = "local"` 的項目。
4. AI 額度用完：新聞仍要有標註（關鍵字標註，`local = true`），之後額度恢復要重新標註。→ Task 5 測試 `pickTagBatch` 在 AI 回傳 null 時改用 `localTag`。
5. 同一事件不同來源的多篇報導：「單一來源」只在只有一個網域報導時才標。→ Task 3 測試 `markSingleSource`。

---

## 檔案結構

```
server/
  package.json, tsconfig.json, wrangler.toml, vitest.config.ts
  migrations/0001_init.sql          D1 資料表
  src/index.ts                      Worker 進入點（scheduled + fetch /health）
  src/types.ts                      NewsItem、Digest、Report 等共用型別
  src/config/sources.ts             來源白名單（網域、名稱、等級、語言）
  src/config/queries.ts             一般市場查詢（中文、英文）
  src/config/dimensions.ts          八大面向與本機關鍵字
  src/rss.ts                        RSS 解析
  src/dedupe.ts                     指紋、兩字組相似、單一來源標記
  src/filter.ts                     白名單過濾、雜訊排除、相關度分數
  src/official.ts                   證交所／櫃買重大訊息 → 新聞、官方證實標記
  src/localTag.ts                   關鍵字標註（題材、面向、多空）
  src/ai.ts                         Groq／Gemini 呼叫、額度與退避、提示詞
  src/holidays.ts                   台股休市日（自 core/TaiwanHolidays.kt 移植）
  src/store.ts                      Store 介面＋記憶體實作（測試用）
  src/d1store.ts                    Store 的 D1 實作
  src/pipeline.ts                   tick()：每次 Cron 推進一步
  src/publish.ts                    產生公開檔案與 manifest
  test/*.test.ts
.github/workflows/server.yml        server/ 測試與部署
core/src/main/kotlin/com/enwei/moneymanager/core/feed/Feed.kt        公開檔案格式（@Serializable）
core/src/main/kotlin/com/enwei/moneymanager/core/feed/FeedSync.kt    manifest 比對、schema 判斷、合併
core/src/test/kotlin/com/enwei/moneymanager/core/FeedTest.kt
app/src/main/java/com/enwei/moneymanager/net/FeedClient.kt           下載與快取
app/src/main/java/com/enwei/moneymanager/data/NewsDataset.kt         importFeed()、NewsItem 新欄位
app/src/main/java/com/enwei/moneymanager/data/Advisor.kt             refreshNews() 改用伺服器
```

---

### Task 1: 伺服器專案骨架與 CI

**Files:**
- Create: `server/package.json`、`server/tsconfig.json`、`server/wrangler.toml`、`server/vitest.config.ts`、`server/src/index.ts`、`server/test/health.test.ts`、`server/migrations/0001_init.sql`、`server/.gitignore`（`node_modules/`、`.wrangler/`、`.dev.vars`）
- Create: `.github/workflows/server.yml`

**Interfaces:**
- Produces: `export interface Env { DB: D1Database; PUBLIC: R2Bucket; GROQ_API_KEY?: string; GEMINI_API_KEY?: string }`（`src/index.ts`）；`export function handleFetch(req: Request): Response`。

- [ ] **Step 1: 建立 package.json 與安裝依賴**

`devDependencies`：`wrangler@^4`、`typescript@^5`、`vitest@^3`、`@cloudflare/workers-types@^4`。`scripts`：`"test": "vitest run"`、`"typecheck": "tsc --noEmit"`、`"deploy": "wrangler deploy"`。
Run: `cd server && npm install`
Expected: 產生 `package-lock.json`，無錯誤。

- [ ] **Step 2: 寫 wrangler.toml**

`name = "ledgerly-api"`、`main = "src/index.ts"`、`compatibility_date = "2026-12-01"`、`workers_dev = false`、`[triggers] crons = ["*/5 * * * *"]`、`[[d1_databases]] binding = "DB", database_name = "ledgerly", database_id = "<由使用者建立後填入>"`、`[[r2_buckets]] binding = "PUBLIC", bucket_name = "ledgerly-public"`。database_id 不是秘密，可以提交。

- [ ] **Step 3: 寫失敗的測試**

```ts
// test/health.test.ts
import { handleFetch } from "../src/index";
it("health 回 200 與 ok", async () => {
  const r = handleFetch(new Request("https://x/health"));
  expect(r.status).toBe(200);
  expect(await r.text()).toBe("ok");
});
it("其他路徑回 404", () => {
  expect(handleFetch(new Request("https://x/other")).status).toBe(404);
});
```

- [ ] **Step 4: 執行，確認失敗**

Run: `cd server && npx vitest run test/health.test.ts`
Expected: FAIL（找不到 `handleFetch`）。

- [ ] **Step 5: 實作 `src/index.ts`**

`export default { fetch(req, env) { return handleFetch(req) }, async scheduled(_e, env, ctx) { ctx.waitUntil(tick(env, Date.now())) } }`。`tick` 在 Task 7 才存在：先放一個 `async function tick(){}` 佔位，Task 7 換成 `import { tick } from "./pipeline"`。

- [ ] **Step 6: D1 結構 `migrations/0001_init.sql`**

```sql
CREATE TABLE items (
  id TEXT PRIMARY KEY, title TEXT NOT NULL, content TEXT NOT NULL DEFAULT '', content_level TEXT NOT NULL DEFAULT 'title',
  source TEXT NOT NULL DEFAULT '', domain TEXT NOT NULL DEFAULT '', url TEXT NOT NULL DEFAULT '', lang TEXT NOT NULL DEFAULT 'zh',
  tier INTEGER NOT NULL DEFAULT 2, epoch_sec INTEGER NOT NULL, query TEXT NOT NULL DEFAULT '', duplicate_count INTEGER NOT NULL DEFAULT 1,
  tagged INTEGER NOT NULL DEFAULT 0, local INTEGER NOT NULL DEFAULT 0, tries INTEGER NOT NULL DEFAULT 0,
  symbols TEXT NOT NULL DEFAULT '[]', theme TEXT NOT NULL DEFAULT '', dims TEXT NOT NULL DEFAULT '[]',
  sentiment INTEGER NOT NULL DEFAULT 0, importance INTEGER NOT NULL DEFAULT 1, note TEXT NOT NULL DEFAULT '',
  official INTEGER NOT NULL DEFAULT 0, single_source INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX items_pending ON items(tagged, local);
CREATE INDEX items_time ON items(epoch_sec);
CREATE TABLE digests (key TEXT PRIMARY KEY, day TEXT NOT NULL, theme TEXT NOT NULL, points TEXT NOT NULL, count INTEGER NOT NULL, content_hash TEXT NOT NULL, updated_at INTEGER NOT NULL);
CREATE TABLE reports (day TEXT PRIMARY KEY, body TEXT NOT NULL, created_at INTEGER NOT NULL);
CREATE TABLE kv (k TEXT PRIMARY KEY, v TEXT NOT NULL);
CREATE TABLE ai_usage (day TEXT NOT NULL, model TEXT NOT NULL, tokens INTEGER NOT NULL DEFAULT 0, calls INTEGER NOT NULL DEFAULT 0, cooling_until INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(day, model));
```

- [ ] **Step 7: GitHub Actions `server.yml`**

觸發：`push` 與 `pull_request`，`paths: ["server/**", ".github/workflows/server.yml"]`。工作：`setup-node@v4`（node 22）→ `npm ci` → `npm run typecheck` → `npm test`。只有預設分支的 push 且 `secrets.CLOUDFLARE_API_TOKEN != ''` 時，才執行 `npx wrangler d1 migrations apply ledgerly --remote` 與 `npx wrangler deploy`（env：`CLOUDFLARE_API_TOKEN`、`CLOUDFLARE_ACCOUNT_ID`）。

- [ ] **Step 8: 測試通過並提交**

Run: `cd server && npm run typecheck && npm test`
Expected: 2 passed。
```bash
git add server .github/workflows/server.yml
git commit -m "server: Cloudflare Worker 骨架、D1 結構與 CI"
```

---

### Task 2: 設定檔、型別與 RSS 解析

**Files:**
- Create: `server/src/types.ts`、`server/src/config/sources.ts`、`server/src/config/queries.ts`、`server/src/config/dimensions.ts`、`server/src/rss.ts`、`server/test/rss.test.ts`

**Interfaces:**
- Produces:
  - `type Tier = 1 | 2`；`interface Source { domain: string; name: string; tier: Tier; lang: "zh" | "en" }`；`export const SOURCES: Source[]`；`export function sourceOf(url: string): Source | undefined`（以主網域比對，`www.` 與子網域都算）。
  - `interface Query { q: string; lang: "zh" | "en" }`；`export const QUERIES: Query[]`。
  - `export const DIMENSIONS = ["地緣政治","政策法規","總體經濟","產業與科技","能源與氣候","社會與人口","消費與勞動","金融市場"] as const`；`type Dimension = typeof DIMENSIONS[number]`；`export const DIMENSION_KEYWORDS: Record<Dimension, string[]>`。
  - `interface Headline { title: string; content: string; contentLevel: "正文" | "摘要" | "標題"; source: string; sourceUrl: string; url: string; epochSec: number }`；`export function parseRss(xml: string): Headline[]`；`export function googleNewsUrl(q: Query): string`。
  - `interface NewsItem`（欄位對應 D1 `items`，用 camelCase：`id, title, content, contentLevel, source, domain, url, lang, tier, epochSec, query, duplicateCount, tagged, local, tries, symbols: string[], theme, dims: Dimension[], sentiment, importance, note, official, singleSource`）。

- [ ] **Step 1: 寫 sources.ts（規格 §7.3.1 白名單）**

第二級，台灣：cna.com.tw（中央社）、money.udn.com（經濟日報）、ctee.com.tw（工商時報）、cnyes.com（鉅亨網）、moneydj.com（MoneyDJ）、news.pts.org.tw（公視）、cw.com.tw（天下）、businessweekly.com.tw（商業周刊）。國際：reuters.com、apnews.com、bloomberg.com、cnbc.com、asia.nikkei.com、bbc.com、wsj.com、ft.com、focustaiwan.tw（中央社英文）、cn.nikkei.com（日經中文）、bbc.com/zhongwen 與 bbc.com 同網域，以 `lang` 區分不需要。第一級（官方）由 official.ts 直接產生，不經 RSS，不列在 SOURCES。

- [ ] **Step 2: 寫 queries.ts**

中文：「台灣 股市」「台灣 財經」「全球 市場 經濟」，加上每個面向各一個查詢（例如「地緣政治 台灣 經濟」「央行 利率」「供應鏈 科技 產業」「能源 氣候 電價」「人口 社會 勞動」「消費 零售 景氣」）。英文：「global markets」「Federal Reserve」「Taiwan economy」「semiconductor supply chain」「oil prices OPEC」「China economy」「geopolitics trade tariffs」。白名單來源沒有被一般查詢抓到時，另外加 `site:` 查詢：每個第二級網域一個「`site:<domain> 財經`」或「`site:<domain> markets`」。`googleNewsUrl`：中文 `hl=zh-TW&gl=TW&ceid=TW:zh-Hant`，英文 `hl=en-US&gl=US&ceid=US:en`，查詢字串加 ` when:2d`。

- [ ] **Step 3: 寫失敗的測試 `test/rss.test.ts`**

```ts
const xml = `<rss><channel><item><title>台積電法說會釋利多 - 經濟日報</title><link>https://news.google.com/x</link>
<pubDate>Mon, 07 Dec 2026 02:00:00 GMT</pubDate><description>&lt;a&gt;台積電&lt;/a&gt; 今日…</description>
<source url="https://money.udn.com">經濟日報</source></item></channel></rss>`;
it("解析標題並去掉來源字尾", () => {
  const [h] = parseRss(xml);
  expect(h.title).toBe("台積電法說會釋利多");
  expect(h.source).toBe("經濟日報");
  expect(h.sourceUrl).toBe("https://money.udn.com");
  expect(h.epochSec).toBe(Date.UTC(2026, 11, 7, 2) / 1000);
  expect(h.contentLevel).toBe("摘要");
  expect(h.content).not.toContain("<a>");
});
it("沒有 title 的 item 略過", () => expect(parseRss("<item><link>x</link></item>")).toEqual([]));
it("sourceOf 比對子網域", () => {
  expect(sourceOf("https://www.cna.com.tw/news/1")?.name).toBe("中央社");
  expect(sourceOf("https://evil-cna.com.tw/")).toBeUndefined();
});
it("八大面向都有關鍵字", () => DIMENSIONS.forEach(d => expect(DIMENSION_KEYWORDS[d].length).toBeGreaterThan(3)));
```

- [ ] **Step 4: 執行確認失敗** — Run: `cd server && npx vitest run test/rss.test.ts`；Expected: FAIL。

- [ ] **Step 5: 實作 rss.ts、types.ts、dimensions.ts**

`parseRss` 用正規表示式（移植 `InvestData.parseRss`：item、title、source、pubDate、content:encoded、description；HTML 實體解碼與標籤去除），不引入 XML 套件（CPU 時間）。`DIMENSION_KEYWORDS` 每個面向至少 6 個中文詞與 4 個英文詞（例如 地緣政治：戰爭、衝突、制裁、台海、選舉、外交、war、sanction、election、tariff）。

- [ ] **Step 6: 測試通過並提交**

Run: `cd server && npm test` → Expected: 全部 PASS。
`git commit -m "server: 來源白名單、查詢、八大面向與 RSS 解析"`

---

### Task 3: 去重、過濾與單一來源標記

**Files:**
- Create: `server/src/dedupe.ts`、`server/src/filter.ts`、`server/test/dedupe.test.ts`

**Interfaces:**
- Consumes: Task 2 的 `Headline`、`NewsItem`、`sourceOf`。
- Produces:
  - `export async function fingerprint(title: string, content: string): Promise<string>`（SHA-256 hex，內容空白時用標題；與 App `InvestData.fingerprint` 相同規則：小寫、空白壓成一格、trim）。
  - `export function grams(title: string): Set<string>`、`export function similar(a: Set<string>, b: Set<string>): boolean`（移植 `NewsFilter.grams/similar`，門檻 0.55、兩邊至少 6 組）。
  - `export function isNoise(title: string): boolean`（娛樂、體育、星座、八卦、食譜、寵物；**不含**地震、天氣、選情——這些屬於驅動力）。
  - `export function toItems(heads: Headline[], query: string, lang: "zh"|"en"): Promise<NewsItem[]>`：只留 `sourceOf(sourceUrl)` 有結果的；排除 `isNoise`；同指紋合併，`duplicateCount` 累加，保留內容較長的一則；`id` = 指紋前 16 碼。
  - `export function markSingleSource(items: NewsItem[]): NewsItem[]`：把相似標題分群；群內不同 `domain` 只有一個、且 `tier === 2` 時 `singleSource = true`，其餘 false。

- [ ] **Step 1: 寫失敗的測試**

```ts
it("非白名單來源被濾掉", async () => {
  const items = await toItems([h({ sourceUrl: "https://contentfarm.example" })], "q", "zh");
  expect(items).toEqual([]);
});
it("相同內容合併並累加篇數", async () => {
  const items = await toItems([h({}), h({})], "q", "zh");
  expect(items).toHaveLength(1);
  expect(items[0].duplicateCount).toBe(2);
});
it("地震新聞不被當雜訊", () => expect(isNoise("強震衝擊半導體供應鏈")).toBe(false));
it("藝人新聞是雜訊", () => expect(isNoise("藝人演唱會門票秒殺")).toBe(true));
it("兩家媒體報導同一事件不算單一來源", () => {
  const out = markSingleSource([item({ title: "央行宣布升息半碼 房貸族壓力增", domain: "cna.com.tw" }),
                                item({ title: "央行宣布升息半碼 房貸族壓力大增", domain: "money.udn.com" })]);
  expect(out.every(i => !i.singleSource)).toBe(true);
});
it("只有一家報導時標單一來源", () => {
  expect(markSingleSource([item({ title: "某公司傳將併購海外大廠消息", domain: "cnyes.com" })])[0].singleSource).toBe(true);
});
```
（`h()`、`item()` 是測試檔內的小工廠函式，預設白名單來源 `https://money.udn.com`。）

- [ ] **Step 2: 執行確認失敗** — `npx vitest run test/dedupe.test.ts` → FAIL。
- [ ] **Step 3: 實作 dedupe.ts、filter.ts**（`fingerprint` 用 `crypto.subtle.digest`）。
- [ ] **Step 4: 測試通過** — `npm test` → PASS。
- [ ] **Step 5: 提交** — `git commit -m "server: 去重、白名單過濾與單一來源標記"`

---

### Task 4: 官方重大訊息與「官方證實」

**Files:**
- Create: `server/src/official.ts`、`server/test/official.test.ts`、`server/test/fixtures/twse_t187ap04_L.json`（3 筆，取自下方實際格式）

**Interfaces:**
- Produces:
  - `export const OFFICIAL_URLS = { twse: "https://openapi.twse.com.tw/v1/opendata/t187ap04_L", tpex: "https://www.tpex.org.tw/openapi/v1/mopsfin_t187ap04_O" }`
  - `export async function officialItems(json: unknown[], market: "twse"|"tpex"): Promise<NewsItem[]>`：每筆變成 `tier = 1`、`source = "公開資訊觀測站"`、`domain = "mops.twse.com.tw"`、`symbols = [公司代號]`、`title = "<公司名稱>：<主旨>"`、`content = 說明前 400 字`、`contentLevel = "正文"`、`url = "https://mops.twse.com.tw/mops/#/web/t05st01"`、`epochSec` = 發言日期＋發言時間（民國年，台北時間）、`official = true`、`tagged = false`。
  - `export function markOfficial(items: NewsItem[], officials: NewsItem[], windowSec = 86400): NewsItem[]`：第二級新聞的 `symbols` 與某則官方訊息相同、時間相差在 windowSec 內 → `official = true`。

欄位名稱實況（2026-12-08 實測）：證交所為 `出表日期, 發言日期, 發言時間, 公司代號, 公司名稱, "主旨 "（鍵名尾端有空白）, 符合條款, 事實發生日, 說明`；櫃買為 `Date, 發言日期, 發言時間, SecuritiesCompanyCode, CompanyName, 主旨, 符合條款, 事實發生日, 說明`。鍵名一律先 `trim()` 再讀。發言時間為 `HMMSS` 或 `HHMMSS`（例如 `83010` = 08:30:10）。

- [ ] **Step 1: 寫失敗的測試**

```ts
it("民國日期與時間轉成台北時間", async () => {
  const [i] = await officialItems([{ "發言日期": "1151207", "發言時間": "83010", "公司代號": "1909", "公司名稱": "榮成", "主旨 ": "公告11月自結損益", "說明": "1.事實發生日…" }], "twse");
  expect(i.epochSec).toBe(Date.UTC(2026, 11, 7, 0, 30, 10) / 1000);
  expect(i.symbols).toEqual(["1909"]);
  expect(i.title).toBe("榮成：公告11月自結損益");
  expect(i.tier).toBe(1);
});
it("櫃買欄位名稱也能讀", async () => {
  const [i] = await officialItems([{ "發言日期": "1151206", "發言時間": "70003", "SecuritiesCompanyCode": "3489", "CompanyName": "長耀地產", "主旨": "更名公告", "說明": "" }], "tpex");
  expect(i.symbols).toEqual(["3489"]);
});
it("同代號一天內的新聞標官方證實", () => {
  const out = markOfficial([item({ symbols: ["1909"], epochSec: T })], [item({ symbols: ["1909"], epochSec: T + 3600, tier: 1 })]);
  expect(out[0].official).toBe(true);
});
it("超過一天不標", () => {
  const out = markOfficial([item({ symbols: ["1909"], epochSec: T })], [item({ symbols: ["1909"], epochSec: T + 200000, tier: 1 })]);
  expect(out[0].official).toBe(false);
});
```

- [ ] **Step 2: 執行確認失敗** → FAIL。
- [ ] **Step 3: 實作 official.ts。**
- [ ] **Step 4: 測試通過** → PASS。
- [ ] **Step 5: 提交** — `git commit -m "server: 證交所與櫃買重大訊息、官方證實標記"`

---

### Task 5: 本機關鍵字標註與 AI 呼叫

**Files:**
- Create: `server/src/localTag.ts`、`server/src/ai.ts`、`server/test/tag.test.ts`

**Interfaces:**
- Consumes: `NewsItem`、`DIMENSIONS`、`DIMENSION_KEYWORDS`。
- Produces:
  - `export function localTag(i: NewsItem): NewsItem`：移植 `NewsFilter.localTheme/localSentiment`（題材清單與多空詞照搬），`dims` = 標題＋內容前 200 字命中的面向（至少一個；都沒命中時 `["金融市場"]`），`importance = 2`、`tagged = true`、`local = true`。英文新聞同樣適用（英文關鍵字）。
  - `interface AiDeps { fetch: typeof fetch; now: number; usage: UsageStore }`；`interface UsageStore { get(day: string, model: string): Promise<{tokens:number; calls:number; coolingUntil:number}>; add(day: string, model: string, tokens: number): Promise<void>; cool(day: string, model: string, until: number): Promise<void> }`
  - `export const MODELS: { provider: "groq"|"gemini"; model: string; dailyTokens: number }[]` = `[{groq, "openai/gpt-oss-20b", 200000}, {gemini, "gemini-2.5-flash", 1000000}]`（數值放在這裡方便調整）。
  - `export async function chatJson(env: Env, deps: AiDeps, system: string, user: string, maxOut: number): Promise<unknown | null>`：依序試 MODELS；跳過當日已用到 95% 或冷卻中的模型；429 時依 `Retry-After`（沒有就 60 秒）設冷卻；回覆不是 JSON 時回 null。
  - `export async function tagBatch(env, deps, items: NewsItem[], knownThemes: string[]): Promise<Map<string, Partial<NewsItem>> | null>`：提示詞移植 `GroqAi.tagNews`，**多兩個要求**：`d`＝面向陣列（只能從 DIMENSIONS 選）；英文新聞的 `n` 與 `t` 以繁體中文輸出。回覆欄位 `{i, s, t, m, p, n, d}`。
  - `export async function pickTagBatch(env, deps, pending: NewsItem[], known: string[]): Promise<NewsItem[]>`：一次最多 20 則；AI 回 null 時對這批全部 `localTag`；AI 有回但缺某幾則，缺的 `tries + 1`，`tries >= 3` 時改 `localTag`。

- [ ] **Step 1: 寫失敗的測試**

```ts
it("地緣政治新聞標到對應面向", () => {
  expect(localTag(item({ title: "美中關稅戰升溫 台廠供應鏈調整" })).dims).toContain("地緣政治");
});
it("額度全用完時改用關鍵字標註", async () => {
  const deps = fakeDeps({ exhausted: true });
  const out = await pickTagBatch(env, deps, [item({}), item({ id: "b" })], []);
  expect(out.every(i => i.tagged && i.local)).toBe(true);
});
it("429 會設定冷卻並改用下一個模型", async () => {
  const deps = fakeDeps({ responses: [res429(30), resJson({ r: [] })] });
  await chatJson(env, deps, "s", "u", 100);
  expect(deps.cooled).toEqual([["openai/gpt-oss-20b", deps.now + 30_000]]);
  expect(deps.calls.map(c => c.model)).toEqual(["openai/gpt-oss-20b", "gemini-2.5-flash"]);
});
it("AI 給了不在清單的面向會被丟掉", async () => {
  const deps = fakeDeps({ responses: [resJson({ r: [{ i: 0, s: [], t: "AI伺服器", m: 1, p: 3, n: "", d: ["外太空", "產業與科技"] }] })] });
  const [x] = await pickTagBatch(env, deps, [item({})], []);
  expect(x.dims).toEqual(["產業與科技"]);
  expect(x.local).toBe(false);
});
```

- [ ] **Step 2: 執行確認失敗** → FAIL。
- [ ] **Step 3: 實作 localTag.ts、ai.ts**（Groq：`POST https://api.groq.com/openai/v1/chat/completions`，`response_format: {type: "json_object"}`；Gemini：`POST https://generativelanguage.googleapis.com/v1beta/models/<model>:generateContent?key=…`，`responseMimeType: "application/json"`。token 用量取回覆的 usage 欄位，沒有就以字數估算）。
- [ ] **Step 4: 測試通過** → PASS。
- [ ] **Step 5: 提交** — `git commit -m "server: 關鍵字標註、AI 呼叫與額度控管"`

---

### Task 6: 題材重點與公共市場報告

**Files:**
- Create: `server/src/holidays.ts`、`server/test/digest.test.ts`；Modify: `server/src/ai.ts`

**Interfaces:**
- Produces:
  - `export function isTradingDay(day: string): boolean`（`YYYY-MM-DD`；週末與 `core/.../TaiwanHolidays.kt` 列出的休市日為 false；移植該檔資料）。
  - `interface DigestPoint { text: string; symbols: string[]; sentiment: number; count: number; sourceIds: string[] }`；`interface Digest { key: string; day: string; theme: string; points: DigestPoint[]; count: number; contentHash: string; updatedAt: number }`。
  - `export function blocksNeedingDigest(items: NewsItem[], digests: Map<string, Digest>): { key: string; items: NewsItem[] }[]`：依「台北日期|題材」分組；只回內容雜湊（組內 id 排序後串接再雜湊）和既有 digest 不同的組；最多回 3 組，新聞多的先。
  - `export async function digestBlock(env, deps, key, items, old: Digest | undefined): Promise<Digest>`：**增量**：只送「不在 old 任何 sourceIds 裡」的新聞，加上 old 的重點文字，請 AI 合併；AI 失敗時把新聞標題直接當新重點附加（不遺漏）。提示詞移植 `GroqAi.digestTheme`。
  - `interface PublicReport { day: string; summary: string; outlook: "偏多"|"盤整"|"偏空"; themes: string[]; keyNews: { id: string; why: string }[]; overview: string[]; createdAt: number }`
  - `export async function buildReport(env, deps, day: string, digests: Digest[], important: NewsItem[]): Promise<PublicReport | null>`：只用公共資料；不含個股推薦與資金配置（屬個人，第 5 項）。

- [ ] **Step 1: 寫失敗的測試**

```ts
it("週六不是交易日", () => expect(isTradingDay("2026-12-05")).toBe(false));
it("內容沒變的組不重新整理", () => {
  const items = [item({ id: "a", theme: "半導體", epochSec: T })];
  const d = digestOf("2026-12-07|半導體", items);
  expect(blocksNeedingDigest(items, new Map([[d.key, d]]))).toEqual([]);
});
it("增量整理只送新的新聞", async () => {
  const deps = fakeDeps({ responses: [resJson({ points: [{ text: "合併後重點", s: [], m: 0, ids: [0, 1] }] })] });
  const old = digestOf("k", [item({ id: "a" })]);
  await digestBlock(env, deps, "k", [item({ id: "a" }), item({ id: "b", title: "新的一則" })], old);
  expect(deps.calls[0].user).toContain("新的一則");
  expect(deps.calls[0].user).not.toContain(item({ id: "a" }).title);
});
it("AI 失敗時新聞仍進入重點", async () => {
  const deps = fakeDeps({ exhausted: true });
  const d = await digestBlock(env, deps, "k", [item({ id: "b", title: "新的一則" })], undefined);
  expect(d.points.flatMap(p => p.sourceIds)).toContain("b");
});
```

- [ ] **Step 2: 執行確認失敗** → FAIL。
- [ ] **Step 3: 實作。**
- [ ] **Step 4: 測試通過** → PASS。
- [ ] **Step 5: 提交** — `git commit -m "server: 增量題材重點、休市日與公共市場報告"`

---

### Task 7: Store 與每次 Cron 的推進流程

**Files:**
- Create: `server/src/store.ts`、`server/src/d1store.ts`、`server/src/pipeline.ts`、`server/test/pipeline.test.ts`；Modify: `server/src/index.ts`（改用真的 `tick`）

**Interfaces:**
- Consumes: Task 2～6 全部。
- Produces:
  - `interface Store extends UsageStore { upsertItems(i: NewsItem[]): Promise<void>; pending(limit: number): Promise<NewsItem[]>; recent(sinceSec: number): Promise<NewsItem[]>; digests(): Promise<Map<string, Digest>>; putDigest(d: Digest): Promise<void>; report(day: string): Promise<PublicReport | null>; putReport(r: PublicReport): Promise<void>; get(k: string): Promise<string | null>; set(k: string, v: string): Promise<void>; prune(beforeSec: number): Promise<void> }`；`export class MemoryStore implements Store`；`export class D1Store implements Store`。
  - `export type Step = "collect" | "official" | "tag" | "digest" | "report" | "publish" | "idle"`
  - `export async function tick(env: Env, now: number, store?: Store, deps?: Partial<AiDeps>): Promise<Step>`：每次只做一步，優先順序：
    1. `collect`：距上次完整蒐集 ≥ 3 小時，或蒐集游標未走完 → 處理接下來 25 個查詢（游標存 kv `collect.cursor`，走完時記 `collect.doneAt`）。
    2. `official`：距上次 ≥ 1 小時 → 抓兩個官方網址並 `markOfficial` 最近 48 小時的新聞。
    3. `tag`：有待標註（`tagged = 0` 或 `local = 1` 且 AI 今日仍有額度）→ 最多兩批 `pickTagBatch`。
    4. `digest`：`blocksNeedingDigest` 有結果 → 整理（最多 3 組）。
    5. `report`：台北時間 07:30 之後、`isTradingDay(today)`、今天還沒有報告，且最近 48 小時的待標註為 0 → `buildReport`。
    6. `publish`：kv `dirty = 1` → 呼叫 Task 8 的 `publish`，清除 dirty。
    7. 否則 `idle`。
    任何寫入資料的步驟都設 `dirty = 1`。每天第一次執行時 `prune` 14 天前的新聞（與 App `KEEP_DAYS` 一致）。
  - `markSingleSource` 在 `collect` 與 `official` 之後對最近 48 小時重算。

- [ ] **Step 1: 寫失敗的測試**（用 `MemoryStore` 與假的 fetch：RSS 查詢回 fixture、AI 回固定 JSON）

```ts
it("第一次執行是蒐集", async () => expect(await tick(env, NOW, store, deps)).toBe("collect"));
it("蒐集分批：每次最多 25 個查詢", async () => {
  await tick(env, NOW, store, deps);
  expect(deps.fetched.filter(u => u.includes("news.google.com")).length).toBeLessThanOrEqual(25);
});
it("一次執行的連外請求不超過 40", async () => {
  for (let k = 0; k < 30; k++) { deps.fetched.length = 0; await tick(env, NOW + k * 300_000, store, deps); expect(deps.fetched.length).toBeLessThanOrEqual(40); }
});
it("全部做完後會發布並進入 idle", async () => {
  const steps = []; for (let k = 0; k < 40; k++) steps.push(await tick(env, NOW + k * 300_000, store, deps));
  expect(steps).toContain("publish");
  expect(steps.at(-1)).toBe("idle");
});
it("週末不產生報告", async () => {
  const steps = []; for (let k = 0; k < 40; k++) steps.push(await tick(env, SATURDAY_0800 + k * 300_000, store, deps));
  expect(steps).not.toContain("report");
});
```

- [ ] **Step 2: 執行確認失敗** → FAIL。
- [ ] **Step 3: 實作 store.ts、pipeline.ts、d1store.ts**（D1 用 prepared statements 與 `batch`；JSON 欄位以字串存取）。
- [ ] **Step 4: 測試通過** → `npm test` 全部 PASS，`npm run typecheck` 無錯。
- [ ] **Step 5: 提交** — `git commit -m "server: Cron 分步推進流程與 D1 儲存"`

---

### Task 8: 發布公開檔案

**Files:**
- Create: `server/src/publish.ts`、`server/test/publish.test.ts`

**Interfaces:**
- Produces:
  - `interface Bucket { put(key: string, body: string, meta: { contentType: string; cacheControl: string }): Promise<void>; get(key: string): Promise<string | null> }`（測試用記憶體實作；正式包 `env.PUBLIC`）。
  - `export async function publish(store: Store, bucket: Bucket, now: number): Promise<string[]>`：回傳這次寫入的路徑。產生：
    - `news/latest.json`：`{ schema: 1, updatedAt, items: NewsItem[] }`，最近 48 小時、依重要性與時間排序，最多 400 則（官方訊息全部保留，不計入 400）。
    - `news/digest/<day>.json`：`{ schema: 1, updatedAt, day, digests: Digest[] }`，最近 3 天各一檔，只寫內容有變的。
    - `news/report/<day>.json`：`{ schema: 1, updatedAt, report: PublicReport }`，只寫今天新產生的。
    - `manifest.json`：`{ schema: 1, updatedAt, files: { path: string; updatedAt: string; sha256: string }[] }`，列出目前所有檔案（含沒變動的）。
  - Cache-Control：`manifest.json` 為 `public, max-age=60`；其他為 `public, max-age=300`。
  - 內容沒變（sha256 相同）的檔案不重寫。

- [ ] **Step 1: 寫失敗的測試**

```ts
it("manifest 列出所有檔案與雜湊", async () => {
  const paths = await publish(seededStore(), bucket, NOW);
  const m = JSON.parse((await bucket.get("manifest.json"))!);
  expect(m.schema).toBe(1);
  expect(m.files.map((f: any) => f.path)).toEqual(expect.arrayContaining(["news/latest.json"]));
  expect(paths).toContain("manifest.json");
});
it("內容沒變時第二次不重寫", async () => {
  await publish(seededStore(), bucket, NOW);
  const again = await publish(seededStore(), bucket, NOW + 60_000);
  expect(again).not.toContain("news/latest.json");
});
it("latest 最多 400 則一般新聞，官方訊息另計", async () => {
  await publish(storeWith(450, 30), bucket, NOW);
  const l = JSON.parse((await bucket.get("news/latest.json"))!);
  expect(l.items.filter((i: any) => i.tier === 2)).toHaveLength(400);
  expect(l.items.filter((i: any) => i.tier === 1)).toHaveLength(30);
});
```

- [ ] **Step 2: 執行確認失敗** → FAIL。
- [ ] **Step 3: 實作 publish.ts，並在 pipeline 的 publish 步驟呼叫（R2 包裝：`httpMetadata: { contentType, cacheControl }`）。**
- [ ] **Step 4: 測試通過** → PASS。
- [ ] **Step 5: 提交** — `git commit -m "server: 發布新聞、重點、報告與 manifest 至 R2"`

---

### Task 9: core 的公開檔案格式與合併規則（Kotlin）

**Files:**
- Modify: `core/build.gradle.kts`（加 `alias(libs.plugins.kotlin.serialization)` 與 `implementation(libs.kotlinx.serialization.json)`；名稱依 `gradle/libs.versions.toml` 中 app 已使用的別名）
- Create: `core/src/main/kotlin/com/enwei/moneymanager/core/feed/Feed.kt`、`core/src/main/kotlin/com/enwei/moneymanager/core/feed/FeedSync.kt`、`core/src/test/kotlin/com/enwei/moneymanager/core/FeedTest.kt`

**Interfaces:**
- Produces:
  - `@Serializable data class FeedManifest(val schema: Int, val updatedAt: String, val files: List<FeedFile>)`；`@Serializable data class FeedFile(val path: String, val updatedAt: String, val sha256: String)`
  - `@Serializable data class FeedNews(val schema: Int, val updatedAt: String, val items: List<FeedItem>)`；`FeedItem` 欄位與伺服器 `NewsItem` 相同（camelCase），全部有預設值。
  - `@Serializable data class FeedDigestFile(...)`、`FeedDigest`、`FeedPoint`、`FeedReportFile`、`FeedReport`，對應 Task 6／8 的伺服器型別。
  - `object FeedSync { const val SCHEMA = 1; val json: Json /* ignoreUnknownKeys = true */; fun accepts(schema: Int): Boolean; fun changed(local: FeedManifest?, remote: FeedManifest): List<FeedFile>; fun <T> mergeById(local: List<T>, incoming: List<T>, id: (T) -> String, keepLocal: (T) -> Boolean): List<T> }`
    - `changed`：remote 中 sha256 與 local 不同、或 local 沒有的檔案。
    - `mergeById`：incoming 依 id 覆蓋 local；local 中 `keepLocal` 為 true 且 incoming 沒有的保留；其他 local 項目丟棄（伺服器已不發布＝過期）。

- [ ] **Step 1: 寫失敗的測試 `FeedTest.kt`**

```kotlin
@Test fun unknownSchemaRejected() { assertFalse(FeedSync.accepts(2)); assertTrue(FeedSync.accepts(1)) }
@Test fun changedListsOnlyDifferentFiles() {
    val a = FeedManifest(1, "t", listOf(FeedFile("news/latest.json", "t", "x"), FeedFile("m", "t", "y")))
    val b = a.copy(files = listOf(FeedFile("news/latest.json", "t2", "x2"), FeedFile("m", "t", "y")))
    assertEquals(listOf("news/latest.json"), FeedSync.changed(a, b).map { it.path })
    assertEquals(2, FeedSync.changed(null, b).size)
}
@Test fun mergeOverridesByIdAndKeepsLocalOnly() {
    data class N(val id: String, val v: Int, val local: Boolean)
    val out = FeedSync.mergeById(listOf(N("a", 1, false), N("h", 1, true), N("old", 1, false)), listOf(N("a", 2, false)), { it.id }, { it.local })
    assertEquals(listOf(N("a", 2, false), N("h", 1, true)), out.sortedBy { it.id })
}
@Test fun parsesServerJsonIgnoringUnknownFields() {
    val s = """{"schema":1,"updatedAt":"t","items":[{"id":"a","title":"T","dims":["總體經濟"],"official":true,"extra":1}]}"""
    val f = FeedSync.json.decodeFromString(FeedNews.serializer(), s)
    assertEquals(listOf("總體經濟"), f.items[0].dims); assertTrue(f.items[0].official)
}
```

- [ ] **Step 2: 推送功能分支確認 CI 的 `:core:test` 失敗**（本機沒有 JDK）。
Run: `git push -u origin feat/shared-news-backend` 後 `gh run watch`
Expected: `:core:test` 編譯失敗（找不到 `FeedSync`）。
- [ ] **Step 3: 實作 Feed.kt、FeedSync.kt。**
- [ ] **Step 4: 推送，CI 的 `:core:test` 通過**（`gh run watch` → success）。
- [ ] **Step 5: 提交** — `git commit -m "core: 伺服器公開檔案格式與合併規則"`

---

### Task 10: App 下載伺服器新聞並取代手機上的 AI 整理

**Files:**
- Modify: `app/build.gradle.kts`（`buildConfigField("String", "FEED_BASE", "\"https://data.enwei.org/\"")`）
- Create: `app/src/main/java/com/enwei/moneymanager/net/FeedClient.kt`
- Modify: `app/src/main/java/com/enwei/moneymanager/data/NewsDataset.kt`（`NewsItem` 新欄位、`importFeed`、移除 `tag`／`digest`／`consolidateThemes`／`overview` 的 AI 路徑）
- Modify: `app/src/main/java/com/enwei/moneymanager/data/Advisor.kt:540-595`（`refreshNews`）
- Modify: `app/src/main/java/com/enwei/moneymanager/net/GroqAi.kt`（移除 `tagNews`、新聞整理相關函式與 `AiTask.NEWS_TAG`、`AiTask.DIGEST`；設定畫面若列出這兩項，一併移除）
- Modify: `app/src/main/java/com/enwei/moneymanager/work/NewsWorker.kt`（`if (!s.featureStocks || !s.advisorDaily)` 條件保留；移除以 AI 健康狀態暫停新聞下載的判斷，因為下載不用 AI）

**Interfaces:**
- Consumes: Task 9 的 `FeedSync`、`FeedNews`、`FeedDigestFile`、`FeedReportFile`、`FeedManifest`。
- Produces:
  - `NewsItem` 新欄位（全部有預設值，舊資料可讀）：`val dims: List<String> = emptyList()`、`val tier: Int = 2`、`val official: Boolean = false`、`val singleSource: Boolean = false`、`val origin: String = "local"`（伺服器來的為 `"server"`）。
  - `object FeedClient { suspend fun sync(ctx: Context, wifiOnly: Boolean): SyncResult }`；`data class SyncResult(val news: FeedNews?, val digests: List<FeedDigestFile>, val report: FeedReportFile?, val error: String?)`。快取放 `filesDir/feed/`（manifest 與各檔案）；只下載 `FeedSync.changed` 列出的檔案；`schema` 不認得或下載失敗就讀快取；錯誤訊息用中文（沿用 `ui/Errors.kt` 的網路錯誤說法）。
  - `suspend fun NewsDataset.importFeed(r: SyncResult)`：
    - items：`FeedSync.mergeById(現有, 伺服器項目→NewsItem(origin = "server", tagged = true), { it.id }, { it.origin == "local" })`；`local` 依伺服器值。
    - digests：伺服器的每個 digest 轉成 `ThemeDigest(v = 2)` 寫入對應的「日期|題材」區塊（沿用現有 block 寫入函式）。
    - report：有伺服器報告時寫入 `overview`（市場大局）、`overviewAt`；**不覆蓋** `NewsStore.report`（個人化 AI 報告）。
    - `r.news == null` 且沒有任何快取時不做事（Review Focus 1）。
  - `refreshNews` 新流程：
    1. `FeedClient.sync` → `ds.importFeed`。
    2. 持股與觀察清單：`ds.collect(extra)` 改成**只查這些代號**（不再查三個一般市場詞），結果 `origin = "local"`，再 `ds.tagLocal()`、`ds.digestLocal()` 只處理 `origin = "local"` 的項目。
    3. 從未同步成功（沒有快取）且 sync 失敗 → 退回舊的本機流程：一般市場詞也查，全部 `tagLocal` / `digestLocal` / `overviewLocal`。
    4. `onStep` 文字：「下載新聞…」「整理持股新聞…」「無法連線至新聞伺服器，已改用手機整理」。

- [ ] **Step 1: 實作 FeedClient 與 NewsItem 新欄位。**
- [ ] **Step 2: 實作 importFeed，並改寫 refreshNews。**
- [ ] **Step 3: 移除手機上的 AI 新聞標註與整理（含呼叫端與 `AiTask` 列舉；搜尋 `NEWS_TAG`、`DIGEST`、`tagNews`、`digestTheme`、`consolidateThemes`、`ds.overview(` 確認沒有殘留呼叫）。**
Run: `grep -rn -E "NEWS_TAG|AiTask.DIGEST|tagNews|digestTheme|consolidateThemes|\.overview\(" app/src/main/java`
Expected: 沒有輸出。
- [ ] **Step 4: 推送，CI 的 `:app:assembleRelease` 成功。**
Run: `git push && gh run watch`
Expected: success（失敗時抓 job log 中 `e: ` 開頭的錯誤修正）。
- [ ] **Step 5: 提交** — `git commit -m "App：新聞改為下載共用伺服器資料，移除手機上的 AI 新聞整理"`

---

### Task 11: 新聞標記顯示、更新說明與文件

**Files:**
- Modify: `app/src/main/java/com/enwei/moneymanager/ui/screens/AdvisorScreen.kt`（新聞列）
- Modify: `app/src/main/java/com/enwei/moneymanager/ui/components/WhatsNew.kt`、`RELEASE_NOTES.md`、`app/src/main/assets/i18n_en.tsv`、`app/src/main/assets/legal/privacy_zh.txt`、`app/src/main/assets/legal/privacy_en.txt`、`PRIVACY_POLICY.md`、`README.md`
- Check: `app/src/main/java/com/enwei/moneymanager/ui/components/Coach.kt` 與投資頁 PageTour

**Interfaces:**
- Consumes: `NewsItem.official`、`singleSource`、`tier`、`dims`。

- [ ] **Step 1: 新聞列標記**：在現有新聞列的來源文字旁加小標籤：`tier == 1` 顯示「官方公告」，`official` 顯示「官方證實」，`singleSource` 顯示「單一來源」。樣式沿用現有標籤元件，不新增大面積元素，不換行。
- [ ] **Step 2: WhatsNew**：`items` 最前面加一項，id `news-server-1`，`route` 指向投資頁新聞分頁（沿用現有新聞相關項目的 route），`need` 為股票功能開啟。文字：「新聞改由帳理伺服器統一整理，無須設定 AI 金鑰」「新聞標示官方公告、官方證實與單一來源」「新增國際財經新聞」。
- [ ] **Step 3: RELEASE_NOTES.md**：標題「帳理 Ledgerly 2.3 更新」，列出上述三點與「持股新聞仍在手機上整理」。（主.次版本依 `version.properties`；若 versionMajorMinor 仍是 2.2，同步改成 2.3。）
- [ ] **Step 4: i18n_en.tsv**：附加所有新增文字（官方公告／Official filing、官方證實／Confirmed by filing、單一來源／Single source、下載新聞…／Downloading news…、整理持股新聞…／Organizing holdings news…、無法連線至新聞伺服器，已改用手機整理／Unable to reach the news server; organized on this device instead，以及 WhatsNew 三行）。
- [ ] **Step 5: 隱私權政策與 README**：加一段「App 會從 data.enwei.org 下載公開的新聞資料；下載時不傳送任何帳務資料或個人識別資訊」（中英文）。README 的「新聞與投資分析」列改寫為伺服器整理。
- [ ] **Step 6: Coach／PageTour 檢查**：若導覽提到「設定 AI 金鑰才能整理新聞」，改成不需要金鑰；投資頁新聞內容有新標記，PageTour id 若存在則換新（例如 `news` → `news2`）。
- [ ] **Step 7: 推送並等 CI**：`git push && gh run watch` → success。
- [ ] **Step 8: 提交** — `git commit -m "新聞來源標記、更新說明、隱私權政策與英文翻譯"`

---

### Task 12: 使用者在 Cloudflare 的一次性設定與首次部署（需要使用者操作）

這一步涉及帳號與金鑰，由使用者執行，執行者只提供指令並等待回覆。

- [ ] **Step 1（使用者）**：`cd server && npx wrangler login`
- [ ] **Step 2（使用者）**：`npx wrangler d1 create ledgerly`，把輸出的 `database_id` 告訴執行者，填入 `wrangler.toml` 後提交。
- [ ] **Step 3（使用者）**：`npx wrangler r2 bucket create ledgerly-public`；在 Cloudflare 後台 R2 → ledgerly-public → Settings → Custom Domains 連接 `data.enwei.org`。
- [ ] **Step 4（使用者）**：`npx wrangler secret put GROQ_API_KEY`、`npx wrangler secret put GEMINI_API_KEY`（金鑰只輸入在自己的終端機，不貼進對話）。
- [ ] **Step 5（使用者）**：在 Cloudflare 建立 API Token（範本「Edit Cloudflare Workers」，加上 D1 Edit），在 GitHub 儲存庫 Secrets 新增 `CLOUDFLARE_API_TOKEN` 與 `CLOUDFLARE_ACCOUNT_ID`。
- [ ] **Step 6（執行者）**：合併後 `server.yml` 自動部署；`npx wrangler tail` 觀察 30 分鐘內 Cron 依序回報 collect → official → tag → digest → publish。
- [ ] **Step 7（執行者）**：`curl -sI https://data.enwei.org/manifest.json` → `HTTP/2 200`、`cache-control: public, max-age=60`；`curl -s https://data.enwei.org/news/latest.json | head -c 300` 看到 `"schema":1`。
