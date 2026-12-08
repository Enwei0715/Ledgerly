# Duplicate Detection: "Each Source Counts Once" Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace time-window and AI duplicate judging with one deterministic rule, "each notification source reports a purchase once", used when recording notifications and wallet-screen reads and when listing possible duplicates.

**Architecture:** A pure `core` object `DupRule` decides, for an incoming observation, whether it is the same purchase as an existing transaction, a possible duplicate, or new; and lists candidate pairs from history. The app feeds it each transaction's observed sources (notification packages from the notification log, `SCREEN`, `MANUAL`). Existing enrichment on a match (better merchant name, the card that really paid, pending when the card is unknown) is kept; only the choice of *which* transaction matches changes. AI duplicate judging and automatic merging are removed.

**Tech Stack:** Kotlin (core JVM module with JUnit, Android app with Room and Compose).

**Spec:** `docs/superpowers/specs/2026-12-08-shared-backend-design.md` — §7.4 "重複判斷：每個來源各數一次", §8 stage 2.

## Global Constraints

- The same purchase is notified at most once per source. Two same-amount notifications from the same source are two purchases (§7.4).
- Same day, same direction (income/expense), same amount, from different sources: pair in time order. Merged count = the largest count among the sources (§7.4).
- When both sides carry card last-4 or an in-notification transaction time, they must agree to pair (§7.4). Ruling for this plan: times "agree" when they are at most 2 minutes apart (apps report to the minute and clocks differ slightly).
- Window: the same calendar day, by the in-notification transaction time, else the received time (§7.4).
- Source = each notification app (package name); wallet-screen reading is one source and pairs only by day; manual entries never auto-pair: same day and amount as a notification → "可能重複" only (§7.4).
- When the rule cannot decide, record both and mark "可能重複"; the user picks "合併" or "不是重複". Never delete or merge existing transactions automatically (§7.4).
- "合併" applies only at record time: the later notification creates no transaction, only adds its extra information to the recorded one and is logged as `DUPLICATE` (tappable "不是重複？點選記帳" as today) (§7.4).
- History: the "可能重複" list uses the new rule, list-only. `dupDismissed` stays in effect; `dupVerdicts` is kept but no longer written; `aiAutoTidy` no longer merges duplicates (its other features unchanged); `aiJudgeDuplicates` is removed, also for users with their own key (§7.4).
- "可能重複" and "無法辨識" counts are recorded in `AutoAccuracy` (§7.4).
- Release steps from CLAUDE.md; UI text formal, concise Traditional Chinese, appended to `i18n_en.tsv`. Existing users' data must not be changed or duplicated by the upgrade.
- Local builds: `export JAVA_HOME="C:/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot"`.

## Review Focus

1. **Bank says 12:30, wallet app says 12:31 for the same purchase** → one transaction. Test in Task 1 (`timesWithinTwoMinutesPair`).
2. **Two identical coffees bought the same day with the same card** → two transactions, not a duplicate. Test in Task 1 (`sameSourceTwiceIsTwoPurchases`).
3. **A 23:59 purchase whose notification arrives at 00:01** → day comes from the in-notification time, so it pairs with the other source's 23:59 record. Test in Task 1 (`dayUsesTransactionTime`).
4. **Refund of the same amount on the same day as the purchase** → never paired (different direction). Test in Task 1 (`refundNeverPairs`).
5. **A pair the user dismissed before upgrading** → still hidden from the new list. Test in Task 1 (`dismissedPairsStayHidden`).

---

## File Structure

| File | Responsibility |
|---|---|
| `core/.../core/DupRule.kt` (create) | observation model, `match`, `candidates` |
| `app/.../data/Repository.kt` (modify) | build observations; use `DupRule` in `ingestNotification`, `findSameTxn` (screen), `findDuplicatesImpl`; remove AI duplicate judging |
| `app/.../data/AutoAccuracy.kt` (modify) | monthly counts of possible duplicates and unrecognized notifications |
| `app/.../ui/screens/TxnScreens.kt`, `AiScreens.kt`, `MoreScreens.kt`, `work/AiBackgroundWork.kt` (modify) | drop AI verdict UI and job; show new counts |

(`core/...` = `core/src/main/kotlin/com/enwei/moneymanager`, `app/...` = `app/src/main/java/com/enwei/moneymanager`.)

---

### Task 1: The rule (core)

**Files:**
- Create: `core/src/main/kotlin/com/enwei/moneymanager/core/DupRule.kt`
- Test: `core/src/test/kotlin/com/enwei/moneymanager/core/DupRuleTest.kt`

**Interfaces:**
- Produces:
  ```kotlin
  object DupRule {
      const val SCREEN = "SCREEN"; const val MANUAL = "MANUAL"
      /** A recorded transaction and every source that has reported it. */
      data class Seen(val txnId: Long, val sources: Set<String>, val income: Boolean, val amountMinor: Long,
                      val day: LocalDate, val at: LocalDateTime?, val last4: String?)
      /** A new report from one source. */
      data class Incoming(val source: String, val income: Boolean, val amountMinor: Long,
                          val day: LocalDate, val at: LocalDateTime?, val last4: String?)
      sealed interface Verdict { data class Same(val txnId: Long) : Verdict; data class Possible(val txnId: Long) : Verdict; data object New : Verdict }
      fun match(incoming: Incoming, existing: List<Seen>, exclude: Set<Long> = emptySet()): Verdict
      /** Possible-duplicate pairs (lower id first) in history, excluding dismissed keys "a-b". */
      fun candidates(seen: List<Seen>, dismissed: Set<String>): List<Pair<Long, Long>>
  }
  ```
- Rules `match` implements: consider `existing` with the same `income`, `amountMinor` and `day`, not in `exclude`. A transaction is *pairable* when it has no `MANUAL` source, does not already contain `incoming.source`, its `last4` agrees (either null or equal) and its `at` agrees (either null or ≤ 2 minutes apart). Return `Same` for the pairable one with the earliest `at` (null `at` sorts last, ties by lower `txnId`). Else, if any same-day/amount/direction transaction has a `MANUAL` source (or `incoming.source == MANUAL` and any match exists), return `Possible` for the earliest. Else `New`.
- Rules `candidates` implements: group by direction, amount and day; walk pairs in time order with each transaction used at most once; a pair is a candidate when either side is `MANUAL`, or both are automatic with disjoint source sets whose `last4`/`at` agree; skip keys in `dismissed` (key format `"${min}-${max}"`, same as `DupPair.key`).

- [ ] **Step 1: Write the failing tests** (`DupRuleTest`), one per line:
  - `bankThenWalletIsSame`: existing `Seen(1, {"com.bank"}, false, 15000, D, 12:30, "1234")`, incoming `com.linepay` 12:30 last4 null → `Same(1)`.
  - `timesWithinTwoMinutesPair`: 12:30 vs 12:31 → `Same`; 12:30 vs 12:35 → `New`.
  - `sameSourceTwiceIsTwoPurchases`: existing `{"com.bank"}`, incoming `com.bank` same amount/day → `New`.
  - `lastFourMustAgree`: `"1234"` vs `"5678"` → `New`.
  - `countEqualsLargestSource`: existing A1 `{bank}` 12:00, A2 `{bank}` 15:00; incoming wallet 12:00 → `Same(A1)`; then with A1 now `{bank, wallet}`, incoming wallet 15:00 → `Same(A2)`; a third wallet report the same day → `New`.
  - `screenPairsByDayOnly`: existing `{bank}` at 12:30, incoming `SCREEN` with `at = null` → `Same`.
  - `manualIsOnlyPossible`: existing `{MANUAL}` same day/amount, incoming bank → `Possible`.
  - `dayUsesTransactionTime`: existing `{bank}` day D 23:59, incoming wallet with `day = D`, `at = D 23:59` (received next day) → `Same`.
  - `refundNeverPairs`: existing expense, incoming income same amount/day → `New`.
  - `excludeIsRespected`: the only pairable id in `exclude` → `New`.
  - `candidatesListsManualAndUnmergedAuto`: history with (manual, bank) and (bank, wallet) and (bank, bank) same day/amount → the first two pairs only.
  - `dismissedPairsStayHidden`: the manual pair's key in `dismissed` → not listed.
- [ ] **Step 2: Run** `./gradlew :core:test --tests "*DupRuleTest*"` — expected FAIL (unresolved `DupRule`).
- [ ] **Step 3: Implement** `DupRule` in `DupRule.kt`.
- [ ] **Step 4: Run** `./gradlew :core:test` — expected PASS.
- [ ] **Step 5: Commit** `core: 重複判斷規則（每個來源各數一次）`.

---

### Task 2: Use the rule when recording notifications and wallet screens (app)

**Files:**
- Modify: `app/src/main/java/com/enwei/moneymanager/data/Repository.kt` — `ingestNotification` (the screen/manual merge block "錢包畫面先讀到、或自己先手動記了同一筆" ≈ line 1742 and the cross-app block "多個 App 同時通知同一筆消費" ≈ line 1758, `nearby` ≈ line 1538), `ingestScreenRecords` / `findSameTxn` (≈ line 2043).

**Interfaces:**
- Consumes: `DupRule.match`, `Seen`, `Incoming`, `SCREEN`, `MANUAL` (Task 1).
- Produces: `private suspend fun seenOn(day: LocalDate): List<DupRule.Seen>` — non-transfer transactions whose date falls on `day`; `sources` = distinct `packageName` of notification-log rows with that `txnId` (any status, including `DUPLICATE`), plus `SCREEN` when `source == SCREEN`, plus `MANUAL` when `source == MANUAL`; `at` = the transaction time unless it is exactly midnight from a screen read (then null); `last4` parsed from an `N:` external key's last segment when it is 4 digits.

- [ ] **Step 1: Notifications.** Build `Incoming(pkg, income, amount, occurred day, p.occurredAt, p.cardLast4)` and call `DupRule.match` on `seenOn(day)` (plus the previous day's list when `occurredAt` is within the first 2 minutes of the day). `Same(id)` → run the existing enrichment branch unchanged with `other = id's transaction` (screen merge text for `SCREEN` transactions; card-funding, better-name and "實際由…扣款，請選擇帳戶" for notification transactions; otherwise log `DUPLICATE` linked to `id`). `Possible` and `New` → record as a new transaction. Remove the 3-minute and 15-minute windows, `distinct()` and `secondSame` (same source twice is now simply two purchases).
- [ ] **Step 2: Wallet screens.** `findSameTxn` returns the transaction for `DupRule.match(Incoming(SCREEN, …, at = null, last4 = null), seenOn(day), exclude = claimed)` when the verdict is `Same`; `Possible` and `New` create a new transaction as today.
- [ ] **Step 3: Build** `./gradlew :core:test :app:assembleGithubDebug` — expected PASS / BUILD SUCCESSFUL.
- [ ] **Step 4: Manual check** (emulator or device, notification test screen in 設定 → 通知記帳): bank notice then LINE Pay notice for the same amount a minute apart → one transaction with the bank's card; the same bank notice twice with different content → two transactions; a manual entry then a bank notice same amount and day → two transactions, listed under 可能重複.
- [ ] **Step 5: Commit** `App：記帳時依「每個來源各數一次」判斷重複`.

---

### Task 3: Possible-duplicate list without AI (app)

**Files:**
- Modify: `app/src/main/java/com/enwei/moneymanager/data/Repository.kt` (`findDuplicatesImpl` ≈ 573, `aiJudgeDuplicates` ≈ 623, `scheduleAutoTidy` ≈ 653, `aiAutoTidy` ≈ 662), `app/src/main/java/com/enwei/moneymanager/ui/screens/TxnScreens.kt` (≈ 338, 436–480), `app/src/main/java/com/enwei/moneymanager/work/AiBackgroundWork.kt` (≈ 125–152), `app/src/main/java/com/enwei/moneymanager/ui/screens/AiScreens.kt` (≈ 68).

**Interfaces:**
- Consumes: `DupRule.candidates` (Task 1), `seenOn`-style source lookup (Task 2; generalize it to a date range: `private suspend fun seenBetween(from: Long, to: Long): List<DupRule.Seen>`).
- Produces: `findDuplicates(days)` keeps its signature and `DupPair(keep, drop)` shape (keep = notification > manual > screen, as `rank` does today).

- [ ] **Step 1:** `findDuplicatesImpl` builds `seenBetween` for the period and maps `DupRule.candidates(seen, settings.value.dupDismissed)` to `DupPair`s.
- [ ] **Step 2:** Delete `aiJudgeDuplicates` and its callers; `aiAutoTidy` keeps everything except the duplicate merge (it returns 0 merges); stop writing `dupVerdicts` (field and stored value stay for compatibility). Remove the AI duplicate job in `AiBackgroundWork` and the verdict display/"AI 判斷" action in the pending section of `TxnScreens`; the per-pair "合併" and "不是重複" buttons stay. Update the `AiScreens` switch subtitle so it no longer mentions merging duplicates.
- [ ] **Step 3: Build** `./gradlew :app:assembleGithubDebug` — expected BUILD SUCCESSFUL; `grep -rn "aiJudgeDuplicates\|judgeDuplicates" app/src/main/java` — expected no matches outside `GroqAi.kt` (delete it there too if unused).
- [ ] **Step 4: Commit** `App：可能重複清單改用規則，移除 AI 判斷重複`.

---

### Task 4: Accuracy counts and release notes

**Files:**
- Modify: `app/src/main/java/com/enwei/moneymanager/data/AutoAccuracy.kt`, `app/src/main/java/com/enwei/moneymanager/ui/screens/MoreScreens.kt` (`AutoAccuracyCard` ≈ 1438), `app/src/main/java/com/enwei/moneymanager/data/Repository.kt` (where `UNPARSED` is logged ≈ 1460 and where a `Possible` verdict is recorded in Task 2), `RELEASE_NOTES.md`, `app/src/main/java/com/enwei/moneymanager/ui/components/WhatsNew.kt`, `app/src/main/assets/i18n_en.tsv`; check `Coach.kt` PageTours that mention AI duplicate merging.

**Interfaces:**
- Produces: `AutoAccuracy.onPossibleDuplicate(txnId: Long, atMs: Long)`, `AutoAccuracy.onUnrecognized(atMs: Long)`, `AutoAccuracy.possibleDuplicates(ym: YearMonth): Int`, `AutoAccuracy.unrecognized(ym: YearMonth): Int` — stored in the same `auto_accuracy` preferences, per month; possible duplicates counted once per transaction id.

- [ ] **Step 1:** Implement the four functions; call `onPossibleDuplicate` for a `Possible` verdict and `onUnrecognized` where `UNPARSED` is logged.
- [ ] **Step 2:** `AutoAccuracyCard` shows a line `可能重複 N 筆｜無法辨識 N 則` for the month (hidden when both are 0).
- [ ] **Step 3:** WhatsNew: new first item, id `dup-rule-1`, route to the pending screen used by existing pending-related items, text `重複記帳改依「每個來源各數一次」判斷，不再使用 AI`. RELEASE_NOTES.md: same point under the current version heading. Append new strings to `i18n_en.tsv`. Update any Coach/PageTour text that says AI merges duplicates.
- [ ] **Step 4: Build** `./gradlew :core:test :app:assembleGithubDebug` — expected PASS / BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `重複判斷：準確度統計、更新說明與英文翻譯`.
