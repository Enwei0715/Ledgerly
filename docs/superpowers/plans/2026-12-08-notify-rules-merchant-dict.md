# Notification-Format Library and Merchant Dictionary Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The server publishes a notification-format library (`rules/notify.json`) and a merchant dictionary (`dict/merchants.json`); the app downloads them and uses them, without AI, between the user's own rules and the built-in rules.

**Architecture:** Both files are hand-written JSON kept in the repository (`server/data/`). The Worker bundles them and publishes them to R2 next to the news files, dropping the test samples. A new `core` parser applies template rules (one regex with named groups per rule); a new `core` dictionary maps merchant keywords to a display name and a category *type code*. `CategorySuggester` is refactored so its built-in keyword groups use the same type codes. The app downloads only the rules files for users without the stock feature, keeps them in a cache, and falls back to the built-in rules when there is no cache.

**Tech Stack:** Kotlin (core JVM module + Android app, kotlinx.serialization, WorkManager), TypeScript Cloudflare Worker (vitest), GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-08-shared-backend-design.md` — §7.2 (`rules/notify.json`, `dict/merchants.json`), §7.4 "通知與商家", "資料同步", §7.6, §8 stage 2. Duplicate detection (also stage 2) is a separate plan.

## Global Constraints

- Parse order (§7.4): user's learned rule → server library → built-in `NotificationParser.parse` → user's own AI key (if any) → "無法辨識".
- Merchant naming and category order (§7.4): user-confirmed (alias / category rule) → past records → server dictionary → built-in keywords.
- Dictionary entries use type codes (e.g. `food`), never user category names; the phone maps codes to the user's categories the way `CategorySuggester.findCat` does today.
- Built-in rules stay in the app as the fallback (§7.2). No server file, no cache, or an unknown `schema` → behave exactly as today.
- Every public file has top-level `schema` (integer, currently `1`) and `updatedAt` (ISO time); the app only accepts `FeedSync.SCHEMA`.
- Rules are written by the developer by hand. Neither server nor app generates rules automatically (§7.4).
- The app only downloads; it sends nothing (privacy policy §7.6). The "只用 Wi‑Fi" setting (`aiWifiOnly`) still applies.
- Sync: every 3 hours in the background plus when the app opens (§7.4 "資料同步").
- Existing users upgrade without losing learned rules, aliases or category rules (CLAUDE.md).
- UI text: formal, concise Traditional Chinese; every new or changed string appended to `app/src/main/assets/i18n_en.tsv`.
- Release steps from CLAUDE.md: `RELEASE_NOTES.md`, a new first item in `WhatsNew.kt`, Coach/PageTour check.
- Local builds: `export JAVA_HOME="C:/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot"` before `./gradlew`.

## Review Focus

1. **A server rule whose regex does not compile on Java** (JS accepted it) → that rule is skipped, every other rule and the built-in parser still work, ingestion never throws. Test in Task 1.
2. **A slow regex on a long notification** → rule matching only sees the first 600 characters of the cleaned text, and the server test rejects patterns with nested quantifiers like `(a+)+`. Tests in Task 1 and Task 4.
3. **OTP, password or promotional notifications that a template happens to match** → `shouldIgnore` and `isPromo` run before any template, as in `parse`. Test in Task 1.
4. **Amounts with thousands separators, decimals or a foreign currency** (`1,234`, `NT$1,234.50`, `USD 12.30`) → same minor units and currency as `NotificationParser.findAmount`. Test in Task 1.
5. **A user without the stock feature** → only `manifest.json` and the two rules files are downloaded, never the news files, and news cache entries stay untouched in the saved manifest. Test in Task 3.

---

## File Structure

| File | Responsibility |
|---|---|
| `core/.../core/NotifyRules.kt` (create) | `NotifyRule` model and `NotifyRules.parse` (template matching) |
| `core/.../core/MerchantDict.kt` (create) | `MerchantEntry` model, `MerchantDict.lookup`, `CategoryTypes` code → target names |
| `core/.../core/CategorySuggester.kt` (modify) | built-in groups use type codes; new `dict` parameter for step 3 |
| `core/.../core/feed/Feed.kt`, `FeedSync.kt` (modify) | rules file models; selective-download manifest merge |
| `server/data/notify.json`, `server/data/merchants.json` (create) | the hand-written library and dictionary (with samples) |
| `server/src/rules.ts` (create) | validate and strip the data files for publishing |
| `server/src/publish.ts` (modify) | publish `rules/notify.json` and `dict/merchants.json` |
| `app/.../net/FeedClient.kt` (modify) | download rules paths; `syncRules` for everyone |
| `app/.../data/ServerRules.kt` (create) | in-memory copy of the cached rules and dictionary |
| `app/.../work/RulesWorker.kt` (create) | 3-hourly background sync |
| `app/.../data/Repository.kt` (modify) | parse order helper at the four call sites; naming and category order |

(`core/...` = `core/src/main/kotlin/com/enwei/moneymanager`, `app/...` = `app/src/main/java/com/enwei/moneymanager`.)

---

### Task 1: Template rule format and parser (core)

**Files:**
- Create: `core/src/main/kotlin/com/enwei/moneymanager/core/NotifyRules.kt`
- Test: `core/src/test/kotlin/com/enwei/moneymanager/core/NotifyRulesTest.kt`

**Interfaces:**
- Produces:
  ```kotlin
  @Serializable data class NotifyRule(
      val id: String,
      val pkgs: List<String> = emptyList(),   // empty = any app
      val pattern: String,                    // named groups: amount (required), currency, merchant, last4
      val type: String,                       // "EXPENSE" | "INCOME"
      val kind: String = "NORMAL",            // ParsedKind name
      val samples: List<NotifySample> = emptyList(),
  )
  @Serializable data class NotifySample(val title: String? = null, val text: String, val amountMinor: Long, val currency: String = "TWD",
      val merchant: String? = null, val last4: String? = null)
  object NotifyRules {
      const val MAX_CHARS = 600
      fun parse(rules: List<NotifyRule>, pkg: String, title: String?, text: String?, now: LocalDateTime = LocalDateTime.now()): ParsedTransaction?
  }
  ```

- [ ] **Step 1: Write the failing tests** in `NotifyRulesTest`, using the Cathay sample from `RealNotificationTest.cathayCardSpend`:
  - `matchesTemplateAndExtractsGroups`: rule `pattern = "金額NT\\$(?<amount>[\\d,]+)元 卡號末四碼(?<last4>\\d{4})於 .*? 在(?<merchant>.+?) 刷卡"`, `pkgs = listOf("com.cathaybk.mymobibank.android")`, type `EXPENSE` → `amountMinor 22900`, `currency "TWD"`, `cardLast4 "1234"`, `merchant "合成商店"`, `occurredAt 2026-01-26T16:22`, `kind NORMAL`.
  - `otherPackageIsIgnored`: same rule, `pkg = "com.other"` → `null`.
  - `badRegexIsSkipped`: rules `[ {pattern = "(?<amount"}, goodRule ]` → result from `goodRule`, no exception.
  - `otpAndPromoAreIgnored`: a text containing `驗證碼` and one for which `NotificationParser.isPromo` is true → `null` even though the pattern matches.
  - `amountFormats`: `NT$1,234.50` → `123450`/`TWD`; pattern with `(?<currency>USD) (?<amount>[\\d.]+)` on `USD 12.30` → `1230`/`USD`.
  - `onlyFirst600CharsAreSearched`: amount placed after 600 characters → `null`.
- [ ] **Step 2: Run** `./gradlew :core:test --tests "*NotifyRulesTest*"` — expected FAIL (unresolved `NotifyRules`).
- [ ] **Step 3: Implement `NotifyRules.parse`.** Clean the text the way `parse` does (`NotificationParser.clean`, join title and text with a space, newlines to spaces); return `null` when blank, `shouldIgnore` or `isPromo`; take the first `MAX_CHARS` characters. For each rule whose `pkgs` is empty or contains `pkg`, compile its pattern (cache compiled patterns by `id + pattern`; a `PatternSyntaxException` marks that rule skipped), `find`, then read the amount with `NotificationParser.findAmount((currency group ?: "NT$") + amount group)` and stop at the first rule that yields an amount > 0. `occurredAt = NotificationParser.findDateTime(full, now)`; `merchant` and `last4` from their groups (blank → `null`); `type`/`kind` via `valueOf`, invalid names skip the rule.
- [ ] **Step 4: Run** the same command — expected PASS.
- [ ] **Step 5: Commit** `core: 通知樣板規則格式與解析`.

---

### Task 2: Merchant dictionary and category type codes (core)

**Files:**
- Create: `core/src/main/kotlin/com/enwei/moneymanager/core/MerchantDict.kt`
- Modify: `core/src/main/kotlin/com/enwei/moneymanager/core/CategorySuggester.kt` (groups at lines 130–168, `suggest` at line 22)
- Test: `core/src/test/kotlin/com/enwei/moneymanager/core/MerchantDictTest.kt`

**Interfaces:**
- Produces:
  ```kotlin
  @Serializable data class MerchantEntry(val keys: List<String>, val name: String? = null, val type: String)
  object CategoryTypes { val targets: Map<String, List<String>>; val meal: Set<String> }  // code → target names
  object MerchantDict {
      /** Longest matching key wins; matching uses CategorySuggester.canonical and the same word rules as built-in keywords. */
      fun lookup(entries: List<MerchantEntry>, merchant: String): MerchantEntry?
  }
  // CategorySuggester.suggest gains: dict: List<MerchantEntry> = emptyList()  (checked after history, before built-in groups)
  ```
- Type codes (one per current group, same order): `subscription, drink, lodging, snack, convenience, meal, grocery, drugstore, metro, rail, bus, taxi, bike, fuel, parking, transit_card, clothing, online_shop, department, game, movie, ktv, telecom, electricity, water, gas, rent, medical, insurance, education, pet`. `CategoryTypes.targets` holds each group's current target list verbatim; `meal = setOf("convenience", "meal")`.

- [ ] **Step 1: Write the failing tests:**
  - `builtInSuggestionsUnchanged`: for `麥當勞`, `全聯`, `中華電信`, `Netflix` with a category list containing `餐飲>午餐`, `超市`, `電信`, `訂閱`, `suggest` returns the same category as before the refactor (capture expected IDs from the current code before changing it).
  - `dictionaryBeatsBuiltIn`: `dict = listOf(MerchantEntry(listOf("全聯"), "全聯福利中心", "drugstore"))` → the drugstore category, reason `依商家字典`.
  - `historyBeatsDictionary`: past record `全聯 → 超市` → `超市` even with the dictionary entry above.
  - `lookupLongestKeyAndName`: entries `["星巴克"]→"星巴克"`, `["星巴克 信義"]→"星巴克信義店"` → merchant `星巴克 信義A11` gives `星巴克信義店`.
  - `unknownTypeIsIgnored`: entry with type `"nope"` → `suggest` falls through to built-in.
- [ ] **Step 2: Run** `./gradlew :core:test --tests "*MerchantDictTest*"` — expected FAIL.
- [ ] **Step 3: Implement.** Move the target lists into `CategoryTypes`; turn each `Group` into `Group(keywords, type)`; resolve targets via `CategoryTypes.targets[type]`. In `suggest`, after step 2 (history) and before step 3, run `MerchantDict.lookup(dict, m)` and, when its type is known, `findCat(CategoryTypes.targets[type])` with the meal rule for `meal` codes; reason text `依商家字典`.
- [ ] **Step 4: Run** `./gradlew :core:test` — expected PASS (all existing core tests too).
- [ ] **Step 5: Commit** `core: 商家字典與分類類型代碼`.

---

### Task 3: Rules file models and selective download (core)

**Files:**
- Modify: `core/src/main/kotlin/com/enwei/moneymanager/core/feed/Feed.kt`, `core/src/main/kotlin/com/enwei/moneymanager/core/feed/FeedSync.kt`
- Test: `core/src/test/kotlin/com/enwei/moneymanager/core/FeedTest.kt` (add cases)

**Interfaces:**
- Consumes: `NotifyRule` (Task 1), `MerchantEntry` (Task 2).
- Produces:
  ```kotlin
  @Serializable data class FeedNotifyFile(val schema: Int = 0, val updatedAt: String = "", val rules: List<NotifyRule> = emptyList())
  @Serializable data class FeedMerchantsFile(val schema: Int = 0, val updatedAt: String = "", val merchants: List<MerchantEntry> = emptyList())
  object FeedSync {
      const val NOTIFY_PATH = "rules/notify.json"; const val MERCHANTS_PATH = "dict/merchants.json"
      fun isRulesPath(path: String): Boolean
      /** Manifest to save: wanted+fetched paths take the remote entry; everything else keeps the local entry (or is dropped if local had none). */
      fun nextManifest(local: FeedManifest?, remote: FeedManifest, wanted: (String) -> Boolean, fetched: Set<String>): FeedManifest
  }
  ```

- [ ] **Step 1: Write the failing tests:**
  - `rulesOnlySyncKeepsNewsEntries`: local has `news/latest.json` sha `a`; remote has it with sha `b` plus `rules/notify.json`; `wanted = ::isRulesPath`, `fetched = {rules/notify.json}` → saved manifest has `news/latest.json` with sha `a` and `rules/notify.json` from remote.
  - `failedDownloadKeepsOldEntry`: wanted and changed but not in `fetched` → local entry kept.
  - `rulesFilesDecode`: JSON with an unknown extra field and `samples` decodes with `FeedSync.json` into `FeedNotifyFile`.
- [ ] **Step 2: Run** `./gradlew :core:test --tests "*FeedTest*"` — expected FAIL.
- [ ] **Step 3: Implement** the models and `nextManifest`, `isRulesPath` (exactly the two constants).
- [ ] **Step 4: Run** `./gradlew :core:test` — expected PASS.
- [ ] **Step 5: Commit** `core: 格式庫與商家字典檔案、只下載部分檔案時的 manifest`.

---

### Task 4: Data files and publishing (server)

**Files:**
- Create: `server/data/notify.json`, `server/data/merchants.json`, `server/src/rules.ts`, `server/test/rules.test.ts`
- Create: `core/src/test/kotlin/com/enwei/moneymanager/core/ServerRulesDataTest.kt`
- Modify: `server/src/publish.ts` (inside `publish`, before the manifest write), `server/tsconfig.json` (`"resolveJsonModule": true`)

**Interfaces:**
- Consumes: the JSON shapes of Task 1–3 (`rules`, `merchants` arrays; data files use `{ "rules": [...] }` and `{ "merchants": [...] }` without `schema`/`updatedAt`, which `publish` adds).
- Produces: `export function publicNotify(): { rules: object[] }` (samples removed) and `export function publicMerchants(): { merchants: object[] }` in `server/src/rules.ts`; `publish` writes them to `rules/notify.json` and `dict/merchants.json` with `cacheControl: "public, max-age=3600"`, only when the sha changes (the existing `write` helper).

- [ ] **Step 1: Write the seed data.**
  - `notify.json`: one template per bank sample in `RealNotificationTest` (Cathay card spend, Sinopac LINE Pay, and the others in that file), each with its sample(s) copied from the test and the expected values from the test's assertions; `pkgs` filled with the bank's package name as used in `BankDirectory`/`TaiwanBanks` (empty if the test gives none).
  - `merchants.json`: one entry per keyword of every built-in group in `CategorySuggester` with that group's type code; `name` only for chain brands whose display name differs from the keyword (e.g. `"711"` → `"7-ELEVEN"`).
- [ ] **Step 2: Write the failing server tests** (`rules.test.ts`): ids unique; every pattern compiles with `new RegExp` and has a group named `amount`; no pattern contains a nested quantifier (`/\([^)]*[+*]\)[+*{]/`); `type` in `EXPENSE|INCOME`; `kind` in the seven `ParsedKind` names; every merchant `type` in the Task 2 code list; `publicNotify()` contains no `samples`; `publish` with a `MemoryBucket` writes both paths and lists them in `manifest.json`, and a second `publish` with no changes writes nothing.
- [ ] **Step 3: Write the failing core test** `ServerRulesDataTest`: read `File("../server/data/notify.json")` with `FeedSync.json`; for every rule and every sample, `NotifyRules.parse(listOf(rule), rule.pkgs.firstOrNull() ?: "", sample.title, sample.text)` returns the sample's `amountMinor`, `currency`, `merchant`, `last4`. (Java's regex engine is the one that runs on phones.)
- [ ] **Step 4: Run** `cd server && npx vitest run` and `./gradlew :core:test --tests "*ServerRulesDataTest*"` — expected FAIL.
- [ ] **Step 5: Implement** `rules.ts` and the two `write` calls in `publish`. `publish` only runs when news changed, so updated rules go out with the next news publish (within about an hour of deploying); that delay is acceptable.
- [ ] **Step 6: Run** `cd server && npx vitest run && npm run typecheck` and `./gradlew :core:test` — expected PASS.
- [ ] **Step 7: Commit** `server: 發布通知格式庫與商家字典`.

---

### Task 5: Download and cache in the app

**Files:**
- Modify: `app/src/main/java/com/enwei/moneymanager/net/FeedClient.kt` (`download`, path regex at the `Regex("""news/...""")` line)
- Create: `app/src/main/java/com/enwei/moneymanager/data/ServerRules.kt`, `app/src/main/java/com/enwei/moneymanager/work/RulesWorker.kt`
- Modify: `app/src/main/java/com/enwei/moneymanager/MoneyApp.kt` (next to `NewsWorker.schedule(this)` at line 77)

**Interfaces:**
- Consumes: `FeedSync.nextManifest`, `isRulesPath`, `FeedNotifyFile`, `FeedMerchantsFile` (Task 3).
- Produces:
  ```kotlin
  object ServerRules {
      val rules: List<NotifyRule>          // empty when no cache
      val merchants: List<MerchantEntry>
      fun load(ctx: Context)               // read cache; called at app start and after each sync
  }
  // FeedClient
  suspend fun syncRules(ctx: Context, wifiOnly: Boolean): String?   // error text or null
  // RulesWorker
  companion object { fun schedule(context: Context) }               // unique periodic work, 3 hours, CONNECTED
  ```

- [ ] **Step 1: Change `download`** to take `wanted: (String) -> Boolean` (news sync passes `{ true }`, `syncRules` passes `FeedSync::isRulesPath`); accept rules paths in the allowed-path check; save with `FeedSync.nextManifest`; delete only files that are wanted and no longer listed. Both syncs share one lock so they never write the manifest at the same time.
- [ ] **Step 2: Implement `ServerRules`** (reads `rules/notify.json` and `dict/merchants.json` from the feed cache; an unreadable file or unknown `schema` leaves that list empty) and `RulesWorker` (calls `syncRules(ctx, settings.aiWifiOnly)` then `ServerRules.load`).
- [ ] **Step 3: Wire start-up** in `MoneyApp`: `ServerRules.load(this)`, `RulesWorker.schedule(this)`, and one immediate `syncRules` in the background (same pattern as other start-up work there).
- [ ] **Step 4: Build** `./gradlew :app:assembleGithubDebug` — expected BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `App：下載通知格式庫與商家字典`.

---

### Task 6: Use the library and dictionary in ingestion

**Files:**
- Modify: `app/src/main/java/com/enwei/moneymanager/data/Repository.kt` — the four parse sites (lines ~1057, ~1145, ~1343, ~1446), naming at ~1807, `suggestCategory` at ~476.

**Interfaces:**
- Consumes: `NotifyRules.parse` (Task 1), `MerchantDict.lookup`, `CategorySuggester.suggest(dict = …)` (Task 2), `ServerRules` (Task 5).
- Produces: `private fun parseNotice(learned: LearnedSource?, pkg: String, title: String?, text: String?): ParsedTransaction?` = `learned?.parse(title, text) ?: NotifyRules.parse(ServerRules.rules, pkg, title, text) ?: NotificationParser.parse(title, text)`.

- [ ] **Step 1: Replace** the `learned?.parse(...) ?: NotificationParser.parse(...)` chain at all four sites with `parseNotice`. The AI fallback and `aiOverride` stay exactly where they are.
- [ ] **Step 2: Naming:** at the alias line (~1807), when there is no alias and `MerchantDict.lookup(ServerRules.merchants, raw)` has a `name`, use that name; skip the AI naming call (`aiNameAndCategory`) for the name in that case.
- [ ] **Step 3: Category:** pass `dict = ServerRules.merchants` in `suggestCategory`.
- [ ] **Step 4: Build and test** `./gradlew :core:test :app:assembleGithubDebug` — expected PASS / BUILD SUCCESSFUL. Manual check on a device or emulator: with an empty feed cache, a Cathay notification still parses (built-in path).
- [ ] **Step 5: Commit** `App：通知解析與商家命名改用伺服器格式庫與字典`.

---

### Task 7: Release notes, in-app notes, privacy policy

**Files:**
- Modify: `RELEASE_NOTES.md`, `app/src/main/java/com/enwei/moneymanager/ui/components/WhatsNew.kt`, `app/src/main/assets/i18n_en.tsv`, `app/src/main/assets/legal/privacy_*.txt`, `PRIVACY_POLICY.md`; check `Coach.kt` PageTours that mention AI keys for notification parsing.

- [ ] **Step 1: WhatsNew:** new first item, new id `notify-rules-1`, route to the notification settings screen (the existing route used by notification-related items), text `通知辨識與商家分類由帳理伺服器定期更新，無須設定 AI 金鑰`.
- [ ] **Step 2: RELEASE_NOTES.md:** add the same point under the current version heading (≤ 20 lines total).
- [ ] **Step 3: Privacy policy (zh/en):** the app also downloads the public notification-format library and merchant dictionary from `data.enwei.org`; nothing is sent.
- [ ] **Step 4: i18n_en.tsv:** append every new string (WhatsNew text, any new status text from Task 5).
- [ ] **Step 5: Build** `./gradlew :app:assembleGithubDebug` — expected BUILD SUCCESSFUL.
- [ ] **Step 6: Commit** `通知格式庫與商家字典：更新說明、隱私權政策與英文翻譯`.

---

## Follow-ups left after the final review (can wait)

- News sync shows 「無法連線」 when only a rules file failed; pass the failing file to the message and surface the schema error text.
- `ServerRules.load` runs on the main thread at start-up (two ~20 KB files); move it to the background scope.
- Tiles served from the OkHttp disk cache still count against `MAPBOX_TILES`.
- Dictionary: add key `"uber eats"`; `previewNotification` does not show the dictionary name; `learnMerchantAlias` gates block aliases for dictionary names such as 全家; `branchNear` now receives the dictionary name.
- Rules: merchant groups stop at a space; nested-quantifier check is a heuristic; `ServerRulesDataTest` compares kind/type with the rule's own values (add expected kind/type to `NotifySample`).
- Sinopac (永豐) server rules were removed for lack of a package name; add them back with the real package.
- `server.yml` does not re-run the Java sample check on `core/**` changes.
