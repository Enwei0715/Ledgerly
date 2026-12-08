# Store Map, Built-in Map Keys and Local-First Personal AI Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** New users get store names and place suggestions without any key: a free OpenStreetMap store map looked up on the phone, a capped built-in Google key only when the map has nothing nearby, and "sort unknown spending" working from local rules instead of AI.

**Architecture:** A monthly GitHub Actions job turns Taiwan's OSM extract into one compressed store file on R2. The phone downloads it whole on Wi‑Fi and answers "what store is near here" / "where is this store" offline through a pure `core` index. `PlaceSearch` becomes one ordered chain (user key → store map → built-in Google → current Overpass path). Sorting unknown spending uses `CategorySuggester` (history, server dictionary, built-in keywords) when AI is off.

**Tech Stack:** Kotlin (core JVM + Android app), GitHub Actions with `osmium-tool`, Node/TypeScript script, Cloudflare R2 via `wrangler`.

**Spec:** `docs/superpowers/specs/2026-12-08-shared-backend-design.md` — §2 G3, G5; §7.5 (revised 2026-12-08); §8 stage 3.

## Global Constraints

- Lookup order: user's own key (Google／Mapbox) → local store map → built-in Google key (only when the map finds no store nearby) → current OpenStreetMap online lookup (only while the map is not downloaded) (§7.5).
- Store map: `places/tw.tsv.gz` plus `places/index.json` on R2 (`data.enwei.org`), rebuilt monthly by GitHub Actions from Geofabrik's Taiwan extract; downloaded whole, on Wi‑Fi only; **the phone's location is never sent to the Ledgerly server** (§7.5).
- OSM data is ODbL: show 「© OpenStreetMap 貢獻者」 wherever map results are shown and in the about/licences text (§7.5).
- Built-in Google key: restricted in Google Cloud to the Android app (package + signing SHA‑1) and Places API (New) only, with a daily quota; written into `BuildConfig` by CI from a Secret; a per-device daily cap applies; never committed (§7.5, CLAUDE.md Security).
- Mapbox public token (`pk.`) built in the same way, used for map tiles (§7.5).
- The user's own keys always win (§7.5). Users with their own AI key keep today's behaviour (G7).
- Personal AI uses (notification reading, merchant naming, duplicate judging, sorting unknown spending, wallet screens) work by local rules by default without a key (G3).
- Server data is optional: no store map → behave exactly as today. Bookkeeping never depends on it.
- Free plans: R2 writes ≤ 2 per month for this feature; Google Places within the free monthly usage via the console quota.
- Release steps from CLAUDE.md (RELEASE_NOTES, WhatsNew, Coach/PageTour check, `i18n_en.tsv`). UI text formal, concise Traditional Chinese.
- Local builds: `export JAVA_HOME="C:/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot"`.

## Review Focus

1. **Standing inside a mall with 40 shops within 80 m** → the nearest store of the expected type wins, brand matches first (as `typedNearby` does today). Test in Task 1 (`typedPrefersBrandThenDistance`).
2. **A store name written differently in the notification and OSM** (「全家便利商店 信義店」 vs 「全家」, full-width letters) → name search still finds it. Test in Task 1 (`searchNormalizesNames`).
3. **Store map half-downloaded or corrupt** (app killed mid-download, sha mismatch) → old map kept, or no map; never a crash. Test in Task 3 step 1 (`partialDownloadKeepsOldMap`) via core helper.
4. **Built-in Google key reached its limit or Google returns 403/429** → no further Google calls that day, lookup falls through silently. Test in Task 4 (`builtInCapStopsCalls`).
5. **User with their own AI key** → "整理不明花費" still asks AI exactly as today; local sorting only when AI is off. Test in Task 5 (`aiUsersKeepAiSorting`, logic in core).

---

## File Structure

| File | Responsibility |
|---|---|
| `core/.../core/places/StoreMap.kt` (create) | parse the TSV, grid index, `nearest`, `typed`, `search` |
| `server/scripts/places.ts` (create), `.github/workflows/places.yml` (create) | build `tw.tsv.gz` + `index.json` from OSM, upload to R2 |
| `app/.../net/StoreMapClient.kt` (create), `app/.../work/PlacesWorker.kt` (create) | download/verify/cache the map, weekly check |
| `app/.../net/GooglePlaces.kt`, `app/.../net/Mapbox.kt`, `app/.../data/PlaceHints.kt` (modify) | ordered lookup chain, built-in keys, Android key headers |
| `app/build.gradle.kts`, `.github/workflows/android.yml` (modify) | `PLACES_KEY`, `MAPBOX_TOKEN` BuildConfig from Secrets |
| `core/.../core/LocalSort.kt` (create), `app/.../data/Repository.kt` (modify) | sort unknown spending without AI |

(`core/...` = `core/src/main/kotlin/com/enwei/moneymanager`, `app/...` = `app/src/main/java/com/enwei/moneymanager`.)

---

### Task 1: Store map index (core)

**Files:**
- Create: `core/src/main/kotlin/com/enwei/moneymanager/core/places/StoreMap.kt`
- Test: `core/src/test/kotlin/com/enwei/moneymanager/core/StoreMapTest.kt`

**Interfaces:**
- Produces:
  ```kotlin
  // One line per store: latE6 \t lonE6 \t kind \t name \t branch   (kind = OSM shop/amenity value, e.g. "convenience", "restaurant", "fuel")
  class StoreMap private constructor(/* parallel arrays + 0.01° grid */) {
      data class Store(val name: String, val branch: String?, val kind: String, val lat: Double, val lon: Double, val meters: Float)
      val size: Int
      fun nearest(lat: Double, lon: Double, radiusM: Int, limit: Int = 10): List<Store>
      fun typed(lat: Double, lon: Double, radiusM: Int, kinds: Set<String>, brands: List<String>): Store?
      fun search(name: String, lat: Double, lon: Double, radiusM: Int, limit: Int = 8): List<Store>
      companion object { fun parse(lines: Sequence<String>): StoreMap }   // skips malformed lines
  }
  ```
- Distances: haversine in metres (pure Kotlin, no Android). Memory: parallel `IntArray`/`Array<String>`, no per-store objects until returned.
- `typed` = stores of a kind in `kinds` within `radiusM`, brand-name matches first, then nearest (same ordering as `PlaceHints.typedNearby`).
- `search` matches with the same normalisation as `PlaceHints.normName`/`Mapbox.relevant` (strip spaces, brackets, 「股份有限公司」 etc., NFKC, lowercase); results sorted by distance.

- [ ] **Step 1: Write the failing tests** (`StoreMapTest`):
  - `parsesAndSkipsBadLines`: 3 valid lines + 1 with 3 columns + 1 with non-numeric lat → `size == 3`.
  - `nearestSortsByDistance`: stores at 30 m, 10 m, 200 m; `nearest(radiusM = 100)` → the 10 m then 30 m store.
  - `typedPrefersBrandThenDistance`: a `supermarket` 「頂好」 at 50 m and 「全聯 信義店」 at 120 m, brands `["全聯"]`, radius 150 → 「全聯」; brands empty → 「頂好」.
  - `searchNormalizesNames`: store 「全家便利商店」 branch 「信義店」; `search("全家", …)` and `search("ＦａｍｉｌｙＭａｒｔ", …)` against a store named 「FamilyMart」 both find it.
  - `gridEdgeIsCovered`: store just across a 0.01° cell boundary from the query point at 40 m → found by `nearest(radiusM = 60)`.
- [ ] **Step 2: Run** `./gradlew :core:test --tests "*StoreMapTest*"` — expected FAIL (unresolved).
- [ ] **Step 3: Implement** `StoreMap`.
- [ ] **Step 4: Run** `./gradlew :core:test` — expected PASS.
- [ ] **Step 5: Commit** `core: 本機商店地圖索引`.

---

### Task 2: Build and publish the store map (server, Actions)

**Files:**
- Create: `server/scripts/places.ts`, `server/test/places.test.ts`, `.github/workflows/places.yml`

**Interfaces:**
- Produces on R2 (bucket `ledgerly-public`): `places/tw.tsv.gz` (Task 1 line format, gzip) and `places/index.json` = `{ "schema": 1, "updatedAt": ISO, "sha256": hex of the .gz, "bytes": n, "count": n }`, both `cache-control: public, max-age=86400`.
- `places.ts` exports `toLine(feature): string | null` and `buildLines(geojsonseq: AsyncIterable<string>): AsyncIterable<string>`; run as `npx vite-node scripts/places.ts -- <in.geojsonseq> <out-dir>`.

- [ ] **Step 1: Write the failing tests** (`places.test.ts`) for `toLine`: point feature with `name:zh` preferred over `name`, `branch` kept; polygon → centroid of its bbox; tags kept only when `shop=*` or `amenity ∈ {restaurant, fast_food, cafe, food_court, bar, pub, fuel, pharmacy, cinema, parking, charging_station}`; unnamed → null; tabs/newlines in names replaced by spaces; coordinates rounded to 1e-6.
- [ ] **Step 2: Run** `cd server && npx vitest run test/places.test.ts` — expected FAIL.
- [ ] **Step 3: Implement** `places.ts` (streaming; sorts output by 0.01° cell so the file compresses well; writes `tw.tsv.gz` and `index.json`; exits non-zero if the gzip exceeds 25 MB or `count` < 50 000 — guards against a broken extract replacing a good map).
- [ ] **Step 4: Write `places.yml`**: `schedule: cron "23 3 2 * *"` + `workflow_dispatch`; `ubuntu-latest`; `sudo apt-get install -y osmium-tool`; download `https://download.geofabrik.de/asia/taiwan-latest.osm.pbf` to `$RUNNER_TEMP`; `osmium tags-filter … nwr/shop nwr/amenity -o filtered.pbf`; `osmium export filtered.pbf -f geojsonseq -o places.geojsonseq`; run the script; upload both files with `npx wrangler r2 object put ledgerly-public/places/<file> --remote --file … --cache-control "public, max-age=86400" --content-type …` (gz first, index last). Secrets `CLOUDFLARE_API_TOKEN`, `CLOUDFLARE_ACCOUNT_ID` as in `news.yml`; skip with a notice when the token is missing (same pattern as `news.yml`).
- [ ] **Step 5: Run** `cd server && npx vitest run && npm run typecheck` — expected PASS. Record in the commit message that the first real run is a manual `workflow_dispatch` after merge (and that the Cloudflare token needs R2 write permission).
- [ ] **Step 6: Commit** `server: 每月由 OpenStreetMap 產生商店地圖`.

---

### Task 3: Download and use the store map (app)

**Files:**
- Create: `app/src/main/java/com/enwei/moneymanager/net/StoreMapClient.kt`, `app/src/main/java/com/enwei/moneymanager/work/PlacesWorker.kt`
- Create: `core/src/main/kotlin/com/enwei/moneymanager/core/places/StoreMapFile.kt` (pure verify helper) + test in `StoreMapTest.kt`
- Modify: `app/src/main/java/com/enwei/moneymanager/MoneyApp.kt` (scheduling next to `RulesWorker.schedule`)

**Interfaces:**
- Consumes: `StoreMap.parse` (Task 1); `places/index.json` (Task 2).
- Produces:
  ```kotlin
  object StoreMapFile { fun accept(index: StoreMapIndex, bytes: ByteArray): Boolean }  // schema == 1 && sha256 matches
  @Serializable data class StoreMapIndex(val schema: Int = 0, val updatedAt: String = "", val sha256: String = "", val bytes: Long = 0, val count: Int = 0)
  object StoreMapClient {
      val map: StoreMap?                         // lazily parsed from filesDir/places/tw.tsv.gz; null when absent
      suspend fun sync(ctx: Context): String?    // error text or null; unmetered network only
      fun release()                              // drop the parsed map (called from onTrimMemory)
  }
  ```
- Download to a temp file, verify with `StoreMapFile.accept`, then atomically rename; a failed or partial download leaves the previous file untouched.

- [ ] **Step 1: Write the failing core test** `partialDownloadKeepsOldMap`: `accept` is false for truncated bytes, wrong sha, and `schema = 2`; true for the matching file.
- [ ] **Step 2: Run** `./gradlew :core:test --tests "*StoreMapTest*"` — expected FAIL; implement `StoreMapFile`; run again — PASS.
- [ ] **Step 3: Implement** `StoreMapClient` and `PlacesWorker` (weekly, `NetworkType.UNMETERED`, unique work `KEEP`, pattern of `RulesWorker`); call `release()` from `MoneyApp.onTrimMemory` at `TRIM_MEMORY_RUNNING_LOW` or above.
- [ ] **Step 4: Build** `./gradlew :core:test :app:assembleGithubDebug` — expected PASS / BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `App：下載商店地圖`.

---

### Task 4: One lookup chain with built-in keys (app + CI)

**Files:**
- Modify: `app/src/main/java/com/enwei/moneymanager/net/GooglePlaces.kt` (`PlaceSearch` ≈ 126–147, key/enabled ≈ 23–27, `post` ≈ 47), `app/src/main/java/com/enwei/moneymanager/net/Mapbox.kt` (token ≈ 19–24), `app/src/main/java/com/enwei/moneymanager/data/PlaceHints.kt` (`typedNearby` ≈ 518, `nearbyPlace` ≈ 556, `overpassSearch` ≈ 609, `snapToStore` ≈ 633, `nearbyStores` ≈ 183, `geocodeMerchants` ≈ 147), `app/build.gradle.kts`, `.github/workflows/android.yml`
- Modify: `core/src/main/kotlin/com/enwei/moneymanager/core/places/ApiBudget.kt` + `core/src/test/kotlin/com/enwei/moneymanager/core/ApiBudgetTest.kt` (from plan A Task 6b)

**Interfaces:**
- Consumes: `StoreMapClient.map` (Task 3), `StoreMap.nearest/typed/search` (Task 1), `PaidApi`, `ApiBudget`, `ApiMeter.tryUse` (plan A Task 6b — every paid request already goes through it).
- Produces: `BuildConfig.PLACES_KEY`, `BuildConfig.MAPBOX_TOKEN` (empty string when the Secret is unset); `GooglePlaces.userKey` / `GooglePlaces.builtIn: Boolean`; new `PaidApi.GOOGLE_BUILTIN(20, 300, "Google 內建查詢")` counted **in addition to** the `GOOGLE_TEXT`/`GOOGLE_NEARBY` entry of the same request; `ApiBudget.blocked(blockedUntilMs: Long, nowMs: Long): Boolean`; `PlaceSearch.source` adds 「商店地圖」.
- Values: built-in Google key **20 calls/day, 300/month per installation** on top of the Task 6b limits; after HTTP 403 or 429 on the built-in key, block it until the next local midnight. Built-in key requests send `X-Android-Package: <applicationId>` and `X-Android-Cert: <signing SHA-1, uppercase hex without colons>` (required by Android-restricted keys on REST), read from `PackageManager` at runtime.

- [ ] **Step 1: Write the failing test** `builtInCapStopsCalls` (`ApiBudgetTest`): `allow(GOOGLE_BUILTIN, 19, 0)` true; `allow(GOOGLE_BUILTIN, 20, 0)` false; `allow(GOOGLE_BUILTIN, 0, 300)` false; `blocked(now + 1, now)` true; `blocked(now - 1, now)` false.
- [ ] **Step 2: Run** `./gradlew :core:test --tests "*ApiBudgetTest*"` — FAIL; implement; run — PASS.
- [ ] **Step 3: Rewire lookups** in this order everywhere `PlaceSearch`/Overpass is used: user Google/Mapbox key → `StoreMapClient.map` (`typed` for `typedNearby`, `nearest` within the same radii for `nearbyPlace`/`nearbyStores`, `search` for `overpassSearch`/`snapToStore`/`geocodeMerchants`) → built-in Google key, only when the map returned nothing, not `blocked`, and `ApiMeter.tryUse(GOOGLE_BUILTIN)` → existing Overpass/Nominatim code only when `map == null`. Mapbox tiles use the user token, else `BuildConfig.MAPBOX_TOKEN`.
- [ ] **Step 4: CI and build config**: `buildConfigField` for `PLACES_KEY` / `MAPBOX_TOKEN` read from env `PLACES_API_KEY` / `MAPBOX_TOKEN` (empty when unset); `android.yml` build step passes `${{ secrets.PLACES_API_KEY }}` and `${{ secrets.MAPBOX_TOKEN }}` as env. No key value appears in the repo.
- [ ] **Step 5: Attribution**: wherever store-map results are listed (`MerchantPlacesScreen`, the place suggestion text written by `PlaceHints.note`) and in the about/licences text, show 「© OpenStreetMap 貢獻者」 when the result came from the store map.
- [ ] **Step 6: Build** `./gradlew :core:test :app:assembleGithubDebug` — expected PASS / BUILD SUCCESSFUL; `git grep -n "AIza\|pk\.ey"` — expected no matches.
- [ ] **Step 7: Commit** `App：地點查詢改為自己的金鑰→商店地圖→內建 Google`.

---

### Task 5: Sort unknown spending without AI

**Files:**
- Create: `core/src/main/kotlin/com/enwei/moneymanager/core/LocalSort.kt`, `core/src/test/kotlin/com/enwei/moneymanager/core/LocalSortTest.kt`
- Modify: `app/src/main/java/com/enwei/moneymanager/data/Repository.kt` (`aiSortUnknown` ≈ 509), the screens that hide the 「整理不明花費」 action when `!GroqAi.enabled` (`MoreScreens.kt` ≈ 754, `ReviewScreen.kt` ≈ 268–282, `AiBackgroundWork.kt` ≈ 67)

**Interfaces:**
- Consumes: `CategorySuggester.suggest(..., dict = ServerRules.merchants)` (plan A Task 2/5).
- Produces: `object LocalSort { fun useAi(aiEnabled: Boolean, hasKey: Boolean): Boolean }` and `Repository.sortUnknown(onProgress): Int`, which calls `aiSortUnknown` when `LocalSort.useAi(...)`, otherwise suggests through `CategorySuggester` and stores the same `AiSuggestion(txnId, categoryId, reason)` entries (reason = the suggester's reason, e.g. 「依商家字典」) — so the existing pending UI shows them unchanged; transactions the suggester cannot place are recorded as skipped like today.

- [ ] **Step 1: Write the failing test** `aiUsersKeepAiSorting` (`LocalSortTest`): `useAi(true, true)` true; `useAi(true, false)`, `useAi(false, true)`, `useAi(false, false)` false.
- [ ] **Step 2: Run** — FAIL; implement; run — PASS.
- [ ] **Step 3: Implement** `sortUnknown`; switch callers from `aiSortUnknown` to `sortUnknown`; show the action without a key, with the label 「整理不明花費」 (no "AI" wording when local).
- [ ] **Step 4: Check** the other G3 uses work without a key and change nothing for them: notification reading (plan A), merchant naming (plan A), duplicates (plan B), wallet screens (`ingestScreenRecords` already falls back to `suggestCategory`). Note any remaining "需要 AI" prompts for these in the report and remove them.
- [ ] **Step 5: Build** `./gradlew :core:test :app:assembleGithubDebug` — expected PASS / BUILD SUCCESSFUL.
- [ ] **Step 6: Commit** `App：沒有 AI 也能整理不明花費`.

---

### Task 6: Release notes, privacy policy, tours, translations

**Files:**
- Modify: `RELEASE_NOTES.md`, `app/src/main/java/com/enwei/moneymanager/ui/components/WhatsNew.kt`, `app/src/main/assets/legal/privacy_zh.txt`, `app/src/main/assets/legal/privacy_en.txt`, `PRIVACY_POLICY.md`, `app/src/main/assets/i18n_en.tsv`, `app/src/main/java/com/enwei/moneymanager/ui/components/Coach.kt` (and PageTours mentioning keys for maps or AI-only sorting)

- [ ] **Step 1:** WhatsNew first item, id `store-map-1`, route to the merchant places screen, text 「不用金鑰也能依位置推測店家：內建商店地圖（OpenStreetMap）」; second item id `local-sort-1`, text 「不用 AI 也能整理不明花費」.
- [ ] **Step 2:** RELEASE_NOTES: both points under the current version heading (≤ 20 lines total).
- [ ] **Step 3:** Privacy policy (zh/en, `PRIVACY_POLICY.md`): the store map is downloaded whole and looked up on the phone, location is not sent to the Ledgerly server; when the map finds nothing, the app may ask Google Places with the current location (as with a user's own key); OSM attribution and ODbL.
- [ ] **Step 4:** Update Coach/PageTour text that says a key is needed for place suggestions or AI is needed to sort unknown spending; append all new strings to `i18n_en.tsv`.
- [ ] **Step 5: Build** `./gradlew :app:assembleGithubDebug` — BUILD SUCCESSFUL.
- [ ] **Step 6: Commit** `商店地圖與本機整理：更新說明、隱私權政策與英文翻譯`.

---

## Your actions outside the code (after merge)

1. Google Cloud: create the key, restrict to Android app `com.enwei.moneymanager` + release SHA‑1, API restriction Places API (New), set Quotas → per-day request limits; save as GitHub Secret `PLACES_API_KEY`.
2. Mapbox: create a public token; save as `MAPBOX_TOKEN`.
3. Cloudflare: confirm the API token has R2 write; run `places.yml` once from the Actions tab.
