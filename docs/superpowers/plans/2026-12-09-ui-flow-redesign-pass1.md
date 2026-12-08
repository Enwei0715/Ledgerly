# UI and Flow Redesign — Pass 1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Start redesign project 1 on evidence. First the required competitor analysis and a written spec. Then fix the five UI problems the 2026-12-09 emulator test of stages 1–3 exposed.

**Architecture:** Three phases.
- **Phase A** produces research and a spec. These are documents only, and the user approves them before any screen changes.
- **Phase B** makes small, low-risk fixes on existing screens. Any logic goes into `core` as pure functions so it can be unit-tested.
- **Phase C**, the full redesign of navigation, onboarding and screen layout, gets its own plan written from the approved spec. This plan only lists what feeds into it.

**Tech Stack:** Kotlin, Jetpack Compose (app), JVM `core` module with JUnit, Room (`transactions.status`), emulator AVD `Medium_Phone_API_37.0`.

**Spec:** No spec exists yet for project 1. Task 2 writes it: `docs/superpowers/specs/2026-12-10-ui-flow-redesign.md`. Phase B rests on the emulator findings below and on `CLAUDE.md` (UI and wording rules). Rulings made in Phase B are provisional until the spec is approved.

## Evidence from the emulator test (2026-12-09)

| # | Screen | Finding | Fix |
|---|---|---|---|
| E1 | 通知自動記帳 → 紀錄 | Header says 「本月自動記帳 14 筆，14 筆不用修改（100%）」 while 9 of them are still 待確認, so the accuracy figure is wrong | Task 3 |
| E2 | 待確認 list | No reason is shown for why an item needs checking (store guessed from location, card not matched, AI read, possible duplicate) | Task 4 |
| E3 | 待確認 / 紀錄 | Store names guessed from location (麥當勞 near Taipei 101) look the same as names written in the notice, so users can't tell a guess from a fact | Task 4 |
| E4 | 來源 App | Enabling a newly found source app leaves its earlier notices 「未啟用來源」, and nothing offers to record them | Task 5 |
| E5 | 店家位置 | 「Mapbox 未設定 / Google Places 未設定」 rows sit at the top of a user screen; this is configuration, and in CI builds the built-in keys make it noise | Task 6 |
| E6 | 投資 → 新聞 | The line under each title wraps to 2–3 lines: 單一來源 · 經濟日報 · 只有標題 · 大盤 · time · summary. 單一來源 and 官方證實 look the same, which breaks the "avoid wrapping" rule and hides the confirmation status | Task 7 |
| E7 | Onboarding | 9 setup steps, then a 20-step tour, then a PageTour on every screen; heavy for a manual-entry-only user | Phase C (spec) |
| E8 | 投資 tab | The tab is called 投資 but the screen title is 股票助理 | Phase C (spec) |
| E9 | Notices without a store label | LINE Pay or 街口 text that names a store (「全家便利商店」, 「星巴克」) without a 「商店：」 label gets the location guess instead, so a cross-source duplicate is missed | Phase C, with project 5 (parsing); not a UI fix |

## Global Constraints

- UI text is formal, concise Traditional Chinese without extra explanation. Tutorials go in PageTour or Coach (`CLAUDE.md`).
- Avoid text wrapping and large empty areas (`CLAUDE.md`).
- Each new or changed UI string gets a row appended to `app/src/main/assets/i18n_en.tsv`.
- Existing users' data must upgrade smoothly: there is no Room migration in this plan; any new information is derived from existing columns (`status`, `note`, `accountId`).
- A user-visible change updates `RELEASE_NOTES.md` (≤20 lines, heading 「帳理 Ledgerly 主.次 更新」), adds a `WhatsNew.kt` item with a new id, and bumps the PageTour id of any screen that changes a lot.
- Commit messages are in English with a conventional prefix (`feat:`, `fix:`, `docs:`, `test:`…), ending with the `Co-Authored-By` trailer.
- Build with `JAVA_HOME="C:/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot"`.

## Review Focus

1. A user on 特大 font size: the news meta line (Task 7) and the pending reason chips (Task 4) must still fit on one line or end in an ellipsis, never wrap into 3 lines.
2. Existing users' pending transactions created by older versions, whose `note` has no markers: Task 4 must show no chip, not a wrong one. Covered by `noMarkersNoReasons`.
3. A month where every notice is still pending: the Task 3 card must not divide by zero and must say how many are pending. Covered by `allPendingShowsNoPercent`.
4. Enabling a source with 0 earlier notices (Task 5) must not show a dialog.
5. English UI (i18n): chip labels and the news badge must not be truncated beyond recognition. Check this on the emulator with English selected.

---

## Phase A — Research and spec (no code)

### Task 1: Competitor analysis (four required points)

**Files:**
- Create one file per competitor:
  - `research_notes/競品分析/麻布記帳Moneybook.md`
  - `research_notes/競品分析/CWMoney.md`
  - `research_notes/競品分析/記帳城市.md`
  - `research_notes/競品分析/MoneyManager_Realbyte.md`
  - `research_notes/競品分析/Yahoo股市.md`
- Create: `research_notes/競品分析/總結與帳理決策.md`

The five are chosen to cover the three user types: manual entry (記帳城市, Money Manager), notification or bank-linked entry (麻布記帳, CWMoney), and stock holders (Yahoo 股市, which also covers news).

- [ ] **Step 1:** For each competitor, write the four `CLAUDE.md` sections with exactly these headings:
  - `## 1. 基本資訊`: company, product types, business size, target users, unique business value.
  - `## 2. 視覺分析`: presentation, strengths, what could improve.
  - `## 3. 互動體驗`: rate 功能／易用性／使用流程／整體體驗 each on the scale 普通／良好／優秀／傑出.
  - `## 4. 內容分析`: presentation, copywriting, and how the text makes users feel.

  Sources are public store listings, official sites and reviews. Note each source's URL at the bottom.
- [ ] **Step 2:** In `總結與帳理決策.md`, compare all five against the findings E1–E9 and decide one direction each for onboarding length (E7), navigation naming (E8) and the transaction-list density.
- [ ] **Step 3: Verify.** Run `grep -c "^## [1-4]\." research_notes/競品分析/*.md`. Expected: 4 for each competitor file.
- [ ] **Step 4: Commit** with `docs: add competitor analysis for UI redesign`.

### Task 2: Project 1 spec

**Files:** Create `docs/superpowers/specs/2026-12-10-ui-flow-redesign.md`

- [ ] **Step 1:** Write the spec from Task 1's decisions. It must cover:
  - navigation and tab naming (E8);
  - onboarding and tour length for each user type (E7);
  - the transaction-list and pending-list layout;
  - the news-list layout;
  - which existing PageTour ids get bumped.
- [ ] **Step 2: Stop for user approval.** Phase C's plan is written only after approval. Phase B can run in parallel because it does not depend on the spec.
- [ ] **Step 3: Commit** with `docs: add UI and flow redesign spec`.

## Phase B — Fixes from the emulator test

### Task 3: Accuracy card counts only confirmed transactions (E1)

**Files:**
- Create: `core/src/main/kotlin/com/enwei/moneymanager/core/AccuracySummary.kt`
- Test: `core/src/test/kotlin/com/enwei/moneymanager/core/AccuracySummaryTest.kt`
- Modify: `app/src/main/java/com/enwei/moneymanager/ui/screens/MoreScreens.kt:1474-1494` (`AutoAccuracyCard`)

**Interfaces:**
- Produces:
  - `data class AccuracySummary(val confirmed: Int, val unchanged: Int, val pending: Int)` with `val percent: Int?`, which is null when `confirmed == 0`.
  - `AccuracySummary.of(autoConfirmed: Int, deleted: Int, touched: Int, pending: Int): AccuracySummary`, where `confirmed = autoConfirmed + deleted` and `unchanged = (confirmed - touched).coerceAtLeast(0)`.

- [ ] **Step 1: Write the failing tests.**

```kotlin
@Test fun pendingIsNotCountedAsUnchanged() {
    val s = AccuracySummary.of(autoConfirmed = 5, deleted = 0, touched = 1, pending = 9)
    assertEquals(5, s.confirmed); assertEquals(4, s.unchanged); assertEquals(9, s.pending); assertEquals(80, s.percent)
}
@Test fun allPendingShowsNoPercent() {
    val s = AccuracySummary.of(autoConfirmed = 0, deleted = 0, touched = 0, pending = 3)
    assertNull(s.percent); assertEquals(3, s.pending)
}
```

- [ ] **Step 2: Run them and watch them fail.** Run `./gradlew :core:test --tests '*AccuracySummaryTest*'`. Expected: compilation failure, because `AccuracySummary` does not exist yet.
- [ ] **Step 3: Implement `AccuracySummary.of`.** In `AutoAccuracyCard`, split `auto` into `status != "PENDING"` and `status == "PENDING"`, and pass both. The copy is:
  - 「本月自動記帳 {confirmed} 筆，{unchanged} 筆不用修改（{percent}%）」
  - Append 「・{pending} 筆待確認」 when pending > 0.
  - When `percent == null`, show only 「本月 {pending} 筆待確認」.
- [ ] **Step 4: Run the tests and confirm they pass.** Run `./gradlew :core:test :app:assembleGithubDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** with `fix(app): exclude pending items from auto-entry accuracy`.

### Task 4: Pending reasons and guessed store names (E2, E3)

**Files:**
- Create: `core/src/main/kotlin/com/enwei/moneymanager/core/PendingReasons.kt`
- Test: `core/src/test/kotlin/com/enwei/moneymanager/core/PendingReasonsTest.kt`
- Modify: the pending list in `app/src/main/java/com/enwei/moneymanager/ui/screens/TxnScreens.kt` (the composable titled 「待確認（N）」)

**Interfaces:**
- Produces:
  - `enum class PendingReason(val label: String) { LOCATION_GUESS("店名依位置推測"), ACCOUNT_UNMATCHED("帳戶未對應"), AI_READ("AI 判讀"), POSSIBLE_DUPLICATE("可能重複") }`
  - `PendingReasons.of(note: String?, accountId: Long?): List<PendingReason>`, returned in enum order without duplicates.

The markers come from the notes `Repository.kt` already writes. Before coding, confirm each marker with `grep -n "依位置\|AI 判讀\|AI 推測\|同一筆\|可能重複" app/src/main/java/com/enwei/moneymanager/data/Repository.kt`.
- 「（依位置」 maps to LOCATION_GUESS.
- 「AI 判讀」 or 「由 AI 推測」 maps to AI_READ.
- `accountId == null` maps to ACCOUNT_UNMATCHED.
- The duplicate marker the grep finds maps to POSSIBLE_DUPLICATE.

- [ ] **Step 1: Write the failing tests.**

```kotlin
@Test fun locationGuessAndNoAccount() =
    assertEquals(listOf(PendingReason.LOCATION_GUESS, PendingReason.ACCOUNT_UNMATCHED),
        PendingReasons.of("（依位置：附近記過「麥當勞」）", null))
@Test fun aiRead() = assertEquals(listOf(PendingReason.AI_READ), PendingReasons.of("（AI 判讀，請確認）", 3L))
@Test fun noMarkersNoReasons() = assertEquals(emptyList<PendingReason>(), PendingReasons.of("午餐", 3L))
```

- [ ] **Step 2: Run them and watch them fail.** Run `./gradlew :core:test --tests '*PendingReasonsTest*'`. Expected: compilation failure.
- [ ] **Step 3: Implement it and use it in the pending list.**
  - Each reason becomes a one-line chip (caption size, single line, ellipsis) placed after the date.
  - When LOCATION_GUESS is present, the store name is shown in `onSurfaceVariant` colour with a trailing 「？」.
  - Append the four labels to `i18n_en.tsv`: Store guessed from location / Account not matched / Read by AI / Possible duplicate.
- [ ] **Step 4: Run the tests, then check on the emulator.**
  - Run `./gradlew :core:test :app:assembleGithubDebug`. Expected: BUILD SUCCESSFUL.
  - Post the stage 2 sample notices from the 2026-12-09 test, open 待確認, and confirm that the 麥當勞 guesses show 「店名依位置推測」.
- [ ] **Step 5: Commit** with `feat(app): show why a transaction is pending`.

### Task 5: Record earlier notices when a source is enabled (E4)

**Files:**
- Modify: the 「可能的交易通知來源」 row in `app/src/main/java/com/enwei/moneymanager/ui/screens/MoreScreens.kt` (the 啟用 button).
- Modify: `app/src/main/java/com/enwei/moneymanager/data/Repository.kt`, near line 1102 (the logged-notice re-parse).

**Interfaces:**
- Produces: `suspend fun Repository.reprocessSkipped(pkg: String): Int`. It re-ingests this month's log entries for `pkg` whose result is 「未啟用來源」 and returns how many became transactions. Re-ingesting goes through the normal duplicate check, so running it twice adds nothing.

- [ ] **Step 1:** After 啟用, when that source has N ≥ 1 skipped notices this month, show the dialog 「記錄先前的 N 則通知？」 with the buttons 「記錄」 and 「不用了」. When N = 0, show no dialog.
- [ ] **Step 2: Verify on the emulator.**
  - Post 3 notices from shell while shell is not enabled, then enable it. Expected: the dialog says 3, and 記錄 produces 3 entries.
  - Press 記錄 a second time by enabling again after disabling. Expected: 0 new entries (the duplicate check holds).
- [ ] **Step 3:** Run `./gradlew :core:test :app:assembleGithubDebug`, then commit with `feat(app): offer to record notices from a newly enabled source`.

### Task 6: Move map-service status out of the store screen (E5)

**Files:**
- Modify: `app/src/main/java/com/enwei/moneymanager/ui/screens/MerchantPlacesScreen.kt:190-210`

- [ ] **Step 1:** Remove the Mapbox and Google Places rows from the top of 店家位置. When `BuildConfig.PLACES_KEY` or `BuildConfig.MAPBOX_TOKEN` is empty and the user has no key of their own, show a single caption row at the bottom: 「地圖服務：使用 OpenStreetMap」, linking to the existing key-setup screen. When both built-in keys are present, show nothing.
- [ ] **Step 2: Verify.**
  - The local build (no keys) shows the bottom row.
  - A build with `PLACES_API_KEY=x MAPBOX_TOKEN=y` in the environment shows no row.
  - The 全家 branch search still lists results with distances.
- [ ] **Step 3: Commit** with `fix(app): move map service status off the store screen`.

### Task 7: One-line news meta with a clear confirmation badge (E6)

**Files:**
- Modify: the news item composable in `app/src/main/java/com/enwei/moneymanager/ui/screens/AdvisorScreen.kt` (the row that renders 單一來源 · source · 只有標題 · topic · time).

- [ ] **Step 1:** Lay out each news item like this:
  - **Line 1:** the title, at most 2 lines with ellipsis.
  - **Line 2:** a single line, ellipsis allowed, with:
    - the badge: 「官方證實」 in a primary-tinted chip, or 「單一來源」 in a neutral outline chip;
    - then source · time.
    - Drop 「只有標題」 and the topic. The topic is already the group header.
  - **Line 3:** the AI summary, at most 2 lines.
  - Add English rows for both badges if they are missing.
- [ ] **Step 2: Verify on the emulator** at 標準 and 特大 font sizes. Expected: line 2 never wraps, and both badge types are distinguishable in the 重點 list.
- [ ] **Step 3: Commit** with `feat(app): compact news meta line with confirmation badge`.

### Task 8: Release bookkeeping for Phase B

**Files:** `RELEASE_NOTES.md`, `app/src/main/java/com/enwei/moneymanager/ui/components/WhatsNew.kt`, `app/src/main/assets/i18n_en.tsv`, and the PageTour id for the notification screen.

- [ ] **Step 1:** Make these edits:
  - Add at most 4 lines to RELEASE_NOTES: pending reasons, the accuracy figure, recording earlier notices, and the news layout.
  - Add a WhatsNew item with the id `pending-reasons-1`, `route` set to the 待確認 screen.
  - Keep the notification-screen PageTour id unchanged unless Task 5 adds a new step to it.
- [ ] **Step 2: Release smoke test.** Run `BUILD_NUMBER=599 ./gradlew :app:assembleGithubRelease`, install it, then launch it with monkey. Expected: no output in `logcat -b crash`.
- [ ] **Step 3: Commit** with `docs: release notes and what's new for UI pass 1`.

## Phase C — Full redesign (separate plan)

Written after Task 2's spec is approved. It takes E7, E8 and E9 and the spec's navigation, onboarding and list designs. E9 belongs with project 5 (parsing) and goes in that plan, not here.

## Pre-execution steps

1. Decide stage 4 first: merge `feat/ask-ai-proxy` (it holds the stage 1–3 emulator fixes af1980e, 9f6e0b1 and e102ed4), or branch from it.
2. Create the branch `feat/ui-pass-1` from the result.
3. Start the emulator AVD `Medium_Phone_API_37.0` and grant the notification listener with `adb shell cmd notification allow_listener com.enwei.moneymanager/.notify.TxnNotificationListener`.
4. Task 1 needs web research. Tasks 3–7 are independent of each other and of Task 1, and can run in any order.
