# Ask-AI Proxy, Format Reports and Privacy Policy Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Users without their own AI key can ask the stock assistant through the Ledgerly server, users can optionally report a de-identified notification format for the developer to review, and the privacy policy says exactly what is sent.

**Architecture:** The existing Worker `ledgerly-api` gets three HTTP routes on `api.enwei.org`: `POST /v1/chat`, `POST /v1/report` and an admin API. Both user routes require a Firebase ID token (the app's existing Google sign-in); the Worker verifies it with Google's public keys and stores only a SHA-256 of the uid with daily counts. The app builds the payloads in `core` (pure, tested): only the question and the stock codes it mentions (plus holding codes when asking about "my holdings"), and a notification template with amounts, digits and merchant/person text replaced by placeholders. Each send is shown to the user in full before it leaves the phone.

**Tech Stack:** Cloudflare Workers + D1 (TypeScript, vitest), Kotlin core (JUnit), Android app (Compose).

**Spec:** `docs/superpowers/specs/2026-12-08-shared-backend-design.md` — §2 G6, G7; §4; §7.1; §7.4 「通知格式回報」「問 AI（股票）」; §7.6; §8 stage 4; §9.

## Global Constraints

- Personal financial data never reaches the server: no transactions, balances, accounts, raw notification text, holding quantities or cost (§4).
- 問 AI sends only the question and the stock codes mentioned in it; holding codes (no quantity or cost) only when the question is about "my holdings". The confirmation lists every code actually sent (§7.4).
- Confirmation text: 「將送出股票代號與問題至帳理伺服器，不含持股數量與帳務資料。」 (§7.6).
- The server forwards and does not store questions or answers; it stores only counts. Daily limit per person: 20, in server config (§7.4, §9).
- Format reports only after the user chooses to send, with the full content shown first; the server stores them as 「待審」; rules are written by hand by the developer — nothing auto-generates rules (§7.4).
- Users with their own AI key keep today's behaviour exactly (G7).
- If the server is down, nothing else breaks: chat shows an error, reports are dropped silently after the user is told (§4).
- Secrets via `wrangler secret`: `FIREBASE_PROJECT_ID`, `ADMIN_TOKEN` (plus existing AI keys). Never in the repo.
- UI text formal Traditional Chinese; English in `i18n_en.tsv`; release rules in CLAUDE.md (RELEASE_NOTES ≤ 20 lines, WhatsNew new id, tours, i18n).

## Review Focus

1. **Expired, forged or wrong-project ID token** → 401, no AI call, no count. Test in Task 1 (`rejectsBadTokens`).
2. **A user sends 21 questions in one day, or two at once** → the 21st gets 429 with a Chinese message; counts never exceed the limit. Test in Task 2 (`dailyLimitStopsAt20`).
3. **A question that mentions an amount or account (「我花了 3,000 元」)** → it is the user's own text and is sent as typed, but the app adds nothing else: no holdings unless asked, never quantities. Test in Task 4 (`onlyMentionedSymbolsAreSent`, `holdingsOnlyWhenAskedAboutMine`).
4. **A notification template that still contains a name, card number or amount** → redaction removes digits of any length ≥ 2, currency amounts, the parsed merchant and text after person/merchant labels. Test in Task 4 (`templateKeepsNoPersonalText`).
5. **Malformed body (huge question, 500 symbols, extra fields)** → 400, nothing stored. Test in Task 2 (`rejectsMalformedBodies`) and Task 3 (`reportRejectsMalformed`).

---

### Task 1: Server — Firebase ID token verification and routing

**Files:**
- Create: `server/src/auth.ts`, `server/test/auth.test.ts`
- Modify: `server/src/index.ts` (Env gets `FIREBASE_PROJECT_ID?`, `ADMIN_TOKEN?`, `ASK_DAILY_LIMIT?`; `fetch` becomes async and routes `/v1/*`), `server/wrangler.toml` (`routes = [{ pattern = "api.enwei.org", custom_domain = true }]`), `server/test/health.test.ts` (async `handleFetch`)

**Interfaces:**
- Produces: `verifyIdToken(token: string, projectId: string, now: number, keys: () => Promise<JsonWebKey[]>): Promise<string | null>` (returns `sub` or null); `googleKeys(fetchFn): () => Promise<JsonWebKey[]>` (fetches `https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com`, caches by `max-age`); `uidHash(uid: string): Promise<string>` (hex SHA-256); `bearer(req: Request): string | null`; `handleFetch(req, env, deps?): Promise<Response>`.

- [ ] **Step 1: Write the failing test** `rejectsBadTokens` + `acceptsValidToken`: generate an RS256 key pair with WebCrypto in the test, sign tokens; valid token (kid matches, `aud`=`iss` suffix = project `p1`, `iss`=`https://securetoken.google.com/p1`, `exp` > now, `iat` ≤ now, non-empty `sub`) → returns `sub`; each of expired, wrong `aud`, wrong `iss`, unknown `kid`, tampered payload, `alg` ≠ RS256 → `null`.
- [ ] **Step 2: Run** `cd server && npx vitest run test/auth.test.ts` — Expected: FAIL (module not found).
- [ ] **Step 3: Implement** `auth.ts` with `crypto.subtle.importKey("jwk", …, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" })` and `verify`; base64url decode by hand. Route `/v1/chat` and `/v1/report` to 501 for now; `/health` unchanged.
- [ ] **Step 4: Run** `npx vitest run` — Expected: all pass.
- [ ] **Step 5: Commit** `server: 驗證 Google 登入並開放 api.enwei.org`.

### Task 2: Server — 問 AI proxy `POST /v1/chat`

**Files:**
- Create: `server/src/ask.ts`, `server/migrations/0003_ask.sql`, `server/test/ask.test.ts`

**Interfaces:**
- Consumes: Task 1 `verifyIdToken`, `uidHash`, `bearer`; existing `chatJson(env, deps, system, user, maxOut)`, `Store.recent(sinceSec)`.
- Produces: request `{ question: string; symbols: string[]; holdings?: string[] }` → response `200 { text: string; points: string[]; newsIds: string[] }`, `400 { error }`, `401`, `429 { error: "今日的提問次數已用完，明天再試。" }`, `503 { error: "AI 暫時無法使用，請稍後再試。" }`. Table `ask_usage(uid_hash TEXT, day TEXT, count INTEGER, PRIMARY KEY(uid_hash, day))`. `ASK_DAILY_LIMIT` default 20.

- [ ] **Step 1: Write failing tests:** `rejectsMalformedBodies` (question empty or > 500 chars; `symbols` > 10 or any not matching `^[0-9]{4,6}[A-Z]?$|^[A-Z][A-Z.]{0,9}$`; `holdings` > 30; non-JSON → 400, no count); `dailyLimitStopsAt20` (20 calls 200, 21st 429; count incremented atomically with `INSERT … ON CONFLICT DO UPDATE SET count = count + 1 WHERE count < ?` and checked via `changes`); `answersWithServerNews` (fake AI receives a prompt containing titles of recent items whose `symbols` intersect the request, and never the raw uid; response has `text`, `points`, `newsIds` limited to ids that exist); `noContentStored` (after a call, D1 contains only the `ask_usage` row).
- [ ] **Step 2: Run** `npx vitest run test/ask.test.ts` — Expected: FAIL.
- [ ] **Step 3: Implement** `handleChat(req, env, deps)`; system prompt in Traditional Chinese: answer only from the given news and general knowledge, no buy/sell orders, ≤ 6 points, JSON `{text, points, newsIds}`; at most 20 news items from the last 72 h, matched by symbol, then by importance. A failed AI call (null) → 503 and the count is rolled back.
- [ ] **Step 4: Run** `npx vitest run` — Expected: all pass.
- [ ] **Step 5: Commit** `server: 問 AI 代為呼叫（只收問題與股票代號，不保存內容）`.

### Task 3: Server — format reports and admin API

**Files:**
- Create: `server/src/reports.ts`, `server/migrations/0004_reports.sql`, `server/test/reports.test.ts`

**Interfaces:**
- Consumes: Task 1 auth helpers.
- Produces: `POST /v1/report` body `{ pkg: string; title: string; text: string; direction: "expense"|"income"|"transfer_out"|"transfer_in" }` → `202`; table `reports(id INTEGER PK, pkg, title, text, direction, count INTEGER, status TEXT DEFAULT 'pending', created INTEGER, UNIQUE(pkg, title, text, direction))` — a repeat report increments `count`. Admin: `GET /v1/admin/reports?status=pending` → `{ reports: [...] }`; `POST /v1/admin/reports/{id}` `{ status: "approved"|"rejected" }` → 200; both need `Authorization: Bearer <ADMIN_TOKEN>` compared in constant time, else 401. No uid is stored with a report.

- [ ] **Step 1: Write failing tests:** `reportStoredAsPending`, `repeatReportCounts`, `reportRejectsMalformed` (pkg not matching `^[a-zA-Z0-9_.]{3,100}$`; title > 100 or text > 400 chars; text containing any run of ≥ 2 digits or a currency amount → 400 — the server re-checks the app's redaction), `adminNeedsToken`, `adminApproves`.
- [ ] **Step 2: Run** — Expected: FAIL.
- [ ] **Step 3: Implement.** Reports require a valid ID token (spam control) but store no uid.
- [ ] **Step 4: Run** `npx vitest run` — Expected: all pass.
- [ ] **Step 5: Commit** `server: 通知格式回報與審核 API`.

### Task 4: Core — ask payload and notification template

**Files:**
- Create: `core/src/main/kotlin/com/enwei/moneymanager/core/AskPayload.kt`, `core/src/main/kotlin/com/enwei/moneymanager/core/NotifyTemplate.kt`, tests `AskPayloadTest.kt`, `NotifyTemplateTest.kt`

**Interfaces:**
- Produces: `data class AskPayload(val question: String, val symbols: List<String>, val holdings: List<String>)`; `AskPayload.build(question: String, stocks: List<Pair<String, String>> /* code to name */, holdingCodes: List<String>): AskPayload`; `AskPayload.aboutMyHoldings(question): Boolean` (the existing keyword list from `Advisor.kt` `holdQ`: 持股、怎麼處理、要不要賣、該賣、停損、停利、加碼、續抱、減碼、出場、還能抱、怎麼辦、紀律, plus 「我的」+「股」). `NotifyTemplate.redact(title: String?, text: String?, merchant: String?): Pair<String, String>`.

- [ ] **Step 1: Write failing tests:** `onlyMentionedSymbolsAreSent` (「台積電和 2317 還能買嗎」 with stocks `2330 台積電`, `2317 鴻海`, holdings `[2454]` → symbols `[2330, 2317]`, holdings empty); `holdingsOnlyWhenAskedAboutMine` (「我的持股要不要賣」 → holdings `[2454]`); `symbolsCappedAt10`; `templateKeepsNoPersonalText` (「國泰世華信用卡末四碼1234於12/09 12:05消費新臺幣750元，商店：台灣高鐵」 with merchant 台灣高鐵 → 「國泰世華信用卡末四碼{digits}於{digits}/{digits} {digits}:{digits}消費新臺幣{amount}，商店：{text}」; 「王小明 轉帳 NT$1,000 給 陳大文」 → no 王小明 or 陳大文 remain (text after/around 轉帳給、收款人、付款人、戶名、對象 and 2–4 CJK names next to 轉帳 → `{text}`); result never matches `\d{2,}`).
- [ ] **Step 2: Run** `./gradlew :core:test` — Expected: FAIL (unresolved).
- [ ] **Step 3: Implement.** Amount pattern: currency word or symbol (NT$, NTD, TWD, 新臺幣, 新台幣, $, 元) adjacent to a number with commas/decimals → `{amount}`; then any remaining digit run → `{digits}`.
- [ ] **Step 4: Run** `./gradlew :core:test` — Expected: PASS.
- [ ] **Step 5: Commit** `core: 問 AI 送出內容與通知格式去識別化`.

### Task 5: App — ask through the server without a key

**Files:**
- Create: `app/src/main/java/com/enwei/moneymanager/net/LedgerlyApi.kt`
- Modify: `net/Cloud.kt` (`internal suspend fun idToken(): String?` — null when not signed in), `data/Advisor.kt` (`askAdvisor` → when `!GroqAi.enabled` call `askServer`), `work/ChatWorker.kt` (pass the confirmed payload), `ui/screens/AdvisorScreen.kt` (show 「問 AI」 tab when `aiOn || featureStocks`; confirm dialog before sending without a key; sign-in prompt when not signed in), `app/build.gradle.kts` (`buildConfigField API_BASE = "https://api.enwei.org/"`)

**Interfaces:**
- Consumes: Task 4 `AskPayload`; Task 2 response shape.
- Produces: `LedgerlyApi.chat(p: AskPayload): Result<ServerAnswer>` (`ServerAnswer(text, points, newsIds)`; HTTP errors map to the server's `error` text, offline → 「無法連線至帳理伺服器」); `Repository.askServer(ds, payload, onStep): ChatMsg?` adds the user message and the reply to `ds.chat` like `askAdvisor`, `basis = "帳理伺服器（新聞）"`.

- [ ] **Step 1:** Users with their own key: `askAdvisor` path unchanged (check by reading the diff: the server branch is taken only when `!GroqAi.enabled`).
- [ ] **Step 2:** Confirm dialog: title 「送出問題」; body 「將送出股票代號與問題至帳理伺服器，不含持股數量與帳務資料。」; then 「問題：…」 and 「股票代號：2330、2317」 (or 「股票代號：無」), and 「持股代號：…」 only when present; buttons 「送出」「取消」. Not signed in → 「需要登入 Google 帳號」 with 「登入」 → `account`.
- [ ] **Step 3: Build** `./gradlew :core:test :app:assembleGithubDebug` — Expected: BUILD SUCCESSFUL.
- [ ] **Step 4: Commit** `App：沒有金鑰也能問 AI（經帳理伺服器，送出前確認）`.

### Task 6: App — report a taught notification format

**Files:**
- Modify: `ui/screens/MoreScreens.kt` (teach dialog 「儲存」), `net/LedgerlyApi.kt` (`report(pkg, title, text, direction): Result<Unit>`)

**Interfaces:**
- Consumes: Task 4 `NotifyTemplate.redact`; Task 3 request shape.

- [ ] **Step 1:** After 「儲存」, when signed in and the notification was not recognised, show 「回報通知格式」: 「協助改善辨識：送出去除金額、卡號、商家與人名後的通知格式，由開發者審核後加入格式庫。」 then the exact title and text to be sent, 「送出」「不用了」. Direction from the chosen mode (0 expense, 1 income, 2 transfer_out, 3 transfer_in). Not signed in → skip the prompt.
- [ ] **Step 2:** Success → 「已送出，謝謝」; failure → 「暫時無法送出」 (no retry queue).
- [ ] **Step 3: Build** `./gradlew :app:assembleGithubDebug` — Expected: BUILD SUCCESSFUL.
- [ ] **Step 4: Commit** `App：教會通知後可回報去識別化的格式`.

### Task 7: Privacy policy, release notes, tours, translations

**Files:**
- Modify: `app/src/main/assets/legal/privacy_zh.txt`, `privacy_en.txt`, `PRIVACY_POLICY.md`, `RELEASE_NOTES.md`, `ui/components/WhatsNew.kt`, `ui/components/Coach.kt` and the advisor PageTour if it says 問 AI needs a key, `app/src/main/assets/i18n_en.tsv`

- [ ] **Step 1:** Privacy policy (§7.6): bookkeeping data stays on the phone; the server provides public news, rules and the store map; 問 AI sends the question and stock codes (holding codes only when asking about holdings, never quantities or cost), signed-in Google account used only to count daily uses, nothing stored; format reports only with consent, de-identified, reviewed by the developer.
- [ ] **Step 2:** WhatsNew `ask-server-1` (route `advisor:1`, `need = { it.featureStocks }`): 「沒有金鑰也能問 AI：送出前確認內容，只送出股票代號與問題。」; `format-report-1` (route `notif`, `need = { it.featureNotif }`): 「教會通知後，可選擇回報去識別化的格式，協助改善辨識。」 RELEASE_NOTES: both lines under 「帳理 Ledgerly 2.3 更新」, ≤ 20 lines total.
- [ ] **Step 3:** i18n for every new string; check Coach/PageTour.
- [ ] **Step 4: Build** `./gradlew :core:test :app:assembleGithubDebug` and `cd server && npx vitest run` — Expected: all pass.
- [ ] **Step 5: Commit** `問 AI 與格式回報：更新隱私權政策、說明與英文翻譯`.

---

## Your actions outside the code (after merge)

1. `cd server && npx wrangler secret put FIREBASE_PROJECT_ID` (your Firebase project id) and `npx wrangler secret put ADMIN_TOKEN` (a long random string you keep).
2. Cloudflare API token used by CI: add **Zone → Workers Routes → Edit** for enwei.org so the deploy can attach `api.enwei.org`.
3. Review reports: `curl -H "Authorization: Bearer <ADMIN_TOKEN>" https://api.enwei.org/v1/admin/reports?status=pending`.
