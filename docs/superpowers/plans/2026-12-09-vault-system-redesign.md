# Vault: Whole-System Redesign Plan

**Why this plan exists:** The Vault branch changed surfaces one at a time and left the system inconsistent.
- It added duplicates, such as daily bars on 帳本 that repeat 統計.
- It left old shells in place: 設定, single-toggle feature pages, and the stock screens with their own colours.
- It never addressed input on 記一筆.

This plan designs the system first, then rebuilds every screen with it. Nothing merges until every phase has been checked on the emulator.

## Visual direction (from the user's references)
- The references are the welcome screen (black, one gold coin, a clean centred title, nothing extra) and the Android notification stack (rounded dark cards with a soft frosted surface).
- **Surfaces:**
  - Background #0E0F11.
  - Cards #1A1B1F with a 1px hairline #26272C and 20dp radius.
  - No full-width grey bars.
  - Gold is used only for the primary action and the selected state.
- **Type:** one sans family with tabular numerals.
  - Numbers on the same line share one size. A summary is never one big number beside two small ones.
  - Four roles only: title 22, body 17, secondary 14, caption 13.
- **Rhythm:** spacing on 4/8/12/16/24. Every screen uses the same top bar, the same card, the same row and the same section header.

## Consolidation rules (CLAUDE.md: no duplicate features)
- One place per job:
  - Charts live in 統計 only.
  - 設定 has one entry, the first row of 更多. The extra gear is removed.
  - Stock settings live inside the stock area, not in a separate page.
- A feature toggle is a row with a switch. Turning it on expands its options in place. There are no pages that hold one switch.
- The server is the default for everything: AI, the stock assistant, news and 地點 work with no setup. No screen may say a key is needed. Bring-your-own key (Groq, Gemini, Google Places, Mapbox) lives in one collapsed 設定 › 進階 › 自備金鑰（選用） row.
- An update is explained once, on the shared update screen. This is already built on the branch and not yet committed.

## Phases
| # | Phase | Output | Check |
|---|---|---|---|
| 0 | Design mockups | HTML mockups of 帳本, 記一筆, 統計, 資產/股票 and 設定 in the new system, for your approval **before any code** | You approve or correct |
| 1 | Design tokens + component kit | `Theme.kt` tokens; components: `SummaryStrip` (收入/支出/結餘 on one line, equal weight), `GroupCard`, `ListRow`, `ToggleRow` (expands in place), `SectionLabel`, `BottomSheet` | Build + core tests |
| 2 | 帳本 | Remove the daily bars and the big-number hero; use SummaryStrip; group each day's rows in a GroupCard | Emulator screenshots |
| 3 | 記一筆 | A bottom sheet with a fixed financial keypad. The system keyboard never opens for the amount. Tapping 備註 or 店家 swaps the keypad for the keyboard, with no overlap | Emulator: type an amount, a note, then save |
| 4 | 資產 + 股票 | Rebuild the stock list, StockDetail and Advisor with the shared tokens and cards (remove the 24 hard-coded colours); same top bar and rows as the rest of the app | Emulator screenshots |
| 5 | 設定 | One page in sections using ListRow and ToggleRow. AI, 投資 and 自動記帳 become ToggleRows that expand in place. Remove the card grid and the single-toggle pages; keep search | Emulator: toggle AI and 投資 |
| 6 | Consolidation sweep | Remove the remaining duplicates (gear, 店家位置 row, overlapping entries) and check Coach and PageTour targets | Grep + emulator |
| 7 | Release | RELEASE_NOTES, WhatsNew, i18n; full test and build; self-review; merge to main and push; report the CI Release name | CI green |

Each phase ends with a short "done" line and emulator screenshots before the next phase starts.

## Interface audit (2026-12-09)
I screenshotted all 36 routes on the emulator (`scratchpad/audit`). The verdicts below are folded into the phases.

| Interface | Verdict | Action | Phase |
|---|---|---|---|
| accountgroups / accountorder / accountsettings | 3 routes, 1 screen | Keep `accountsettings`; the other two redirect | 6 |
| advisor / assistant | Same screen twice | One route | 6 |
| report / stats | Same screen twice | `report` redirects to stats | 6 |
| ai-hub (AI 中心) | Duplicates 更多 › 問 AI and 設定 › AI | Remove; 問 AI opens the assistant | 5 |
| settings (App 更新) | A page with one switch | Becomes rows in 設定 › 關於 | 5 |
| passcode | A page with one row | ToggleRow in 設定 › 安全 | 5 |
| setup (功能設定檢查) | Duplicates the banner and 設定 | Becomes the 權限 section in 設定 | 5 |
| account / friends / review | Empty ("此版本尚未設定雲端服務") | Hide their entries when cloud is not configured | 6 |
| stockfees | Separate page | Options inside 投資 (ToggleRow) | 4 |
| 更多 gear | Duplicates the 設定 row | Remove | 6 |
| merchants: Mapbox / Google rows | Key prompts | Move to 進階 › 自備金鑰 | 5 |
| ai (AI 智慧辨識) key fields, "需要至少一個金鑰" | Key prompt | Move to 進階; the server is the default | 5 |
| 統計 › AI 建議 "需要 AI 金鑰", 股票助理 "設定 AI 金鑰後即可產生報告" | Key prompts | Use the server; never ask for a key | 4/5 |
| config card grid | Old shell | One sectioned list (mockup) | 5 |
| notices | ⋮ menu on every row | ToggleRow that expands | 5 |
| budget | Full-bleed rows and chip cloud | Cards, category list with progress bars | 4 |
| backup | Dim full-bleed rows | ListRows in cards | 5 |
| fx, pending, unhide, macros, recurring, debts | Needed | Restyle to cards; recurring's extra FAB → ＋ in the top bar | 6 |
| totalstats | Needed (asset history) | Chart colours from tokens; open from the 資產 summary | 4 |
| Stock list, stock detail, K-line chart | Needed; 24 hard-coded colours | Tokens for up/down/MA lines; same cards and top bar | 4 |
| 記一筆 (TxnEditor) | Keypad and system keyboard overlap | Bottom sheet with fixed keypad | 3 |
| PageTour bubbles | Pop up on nearly every screen and cover content | Keep tours on 4 core screens only (帳本, 記一筆, 資產, 設定) | 6 |
| UndoBar, AiStatusBar, secondary FABs | Mixed styles | One card-style toast; remove the extra FABs | 6 |
| 收支顏色 | — | Done: income gold, expense red, transfer slate blue (`9abf443`) | — |
