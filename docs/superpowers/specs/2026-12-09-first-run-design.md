# First run: welcome, beginner setup and hidden bank notifications (project 4)

Date: 2026-12-09 · Status: draft for review

## Goal
A new user understands what Ledgerly is, trusts it with their data, and records a first
transaction within about one minute. Android 15+ hiding bank notifications must never be a
reason to give up: bookkeeping keeps working without any setup, and the one-time unlock is
offered only to users who actually hit the problem, and is as short as Android allows.

## 1. Welcome screen (built: `WelcomeCoin.kt`)
| Element | Rule |
|---|---|
| Language | First launch of a new install sets `language` from the phone: `zh*` → 1 (Traditional Chinese), anything else → 2 (English). Existing users keep their setting. |
| Language switch | 「中 / EN」 text button, top end, 48 dp target. Switching re-renders the screen at once, without replaying the coin. |
| Title | 歡迎使用 / 帳理 Ledgerly (done). |
| Coin | Done: e 0.4, gravity 3000, drop 30%; tap skips; no motion if system animations are off. |
| Promise line | Fades in with the glow: 「帳務資料只存在你的手機」 / "Your records stay on your phone." |
| Main action | 開始使用 (done). |
| Secondary | Text button 「從備份還原」 → `backup` route; onboarding is marked done when a restore succeeds. |
| Not shown | Feature lists, sign-in, permissions, pricing. |

## 2. Beginner setup (replaces the 9-page pager for new installs)
Three steps at most, a progress line at the top, 「略過」 on every step.

1. **你想怎麼記帳？** Three cards, multi-select:
   - 手動記帳: always on, shown selected and not toggleable.
   - 通知自動記帳: `featureNotif`.
   - 股票與投資: `featureStocks`.

   Footer, one line: 「往來分帳、支出地圖、AI 助理可稍後於設定開啟」. For new installs `featureSplit`, `locationHints` and `aiEnabled` start off.
2. **開啟通知存取** (only if 通知自動記帳 was picked):
   - three lines: 讀取銀行與支付 App 的付款通知 / 只在手機上辨識，不會上傳 / 可指定要讀取哪些 App;
   - buttons 「開啟通知存取」 (system listener settings) and 「稍後」;
   - when the user returns with access granted, request `POST_NOTIFICATIONS` (needed for 補記, §3.1) and continue.
3. **Home**, with the empty state 「記第一筆」 instead of a row of zeros. No currency or opening-balance questions: TWD and a cash account are the defaults, editable later in 資產. Saving it plays the coin drop. The short Coach tour starts with the picked features.

Removed from first run:
- the repeated 「歡迎使用帳理」 page;
- 選擇外觀 (the theme follows the system and stays in Settings);
- the 4–5 tutorial pages;
- the 完成功能設定 checklist (it stays in 設定 → 功能設定檢查).

Re-opening the tour from Settings shows these steps without the welcome screen.

## 3. Hidden bank notifications (Android 15+)
**Facts:**
- Android 15 hands an "untrusted" notification listener a placeholder for any notification its on-device classifier judges sensitive (OTP-like).
- `RECEIVE_SENSITIVE_NOTIFICATIONS` is `signature|role`: watch or glasses companion apps, the default launcher, and vendor apps.
- A normal app can only get it through `appops set <pkg> RECEIVE_SENSITIVE_NOTIFICATIONS allow`, run as shell (adb).
- Ledgerly already detects the placeholder (`Repository.isRedacted`) and already offers Shizuku or a PC adb command.

**Rejected:**
- Accessibility service and SMS reading: Play policy.
- Launcher or companion role: requires being a launcher or pairing a real watch.
- Asking every new user for developer setup: most may never hit the problem.

**Chosen, in three layers:**

### 3.1 補記: works with zero setup
When a redacted notification arrives from an enabled payment source:
- Record a **pending** transaction:
  - amount 0, merchant = the source app's label, note 「通知內容被系統隱藏」, date = posted time;
  - account = that source's mapped account if any;
  - `externalKey = "hidden:<pkg>:<postedAt>"`, so it is never duplicated.
- Post a Ledgerly notification 「{App} 有一筆消費，金額被系統隱藏」 with an inline reply 「輸入金額」:
  - a valid amount confirms the pending item with that amount;
  - tapping the notification opens 待確認.
- In 待確認, a hidden item shows an amount field; 確認 stays disabled until the amount is > 0.

### 3.2 Offer the fix only to affected users
After the first redacted notification, 交易 shows the banner 「部分付款通知被 Android 隱藏 · 一次設定即可自動記帳」 with the actions 設定 and ✕.
- ✕ hides it for 30 days.
- The banner never shows when access is already granted.

### 3.3 One-time unlock, inside Ledgerly
No PC and no second app. A guided screen, 「解除通知隱藏」, has four checked steps, each detected automatically:
1. **開發人員選項**: deep link to 關於手機, with the instruction 「連點『版本號碼』7 次」. Detected via `Settings.Global.DEVELOPMENT_SETTINGS_ENABLED`.
2. **無線偵錯**:
   - Wi-Fi is required; without it, show 「請先連上 Wi-Fi」.
   - Deep link to developer settings.
   - Detected via `Settings.Global` `adb_wifi_enabled`.
3. **配對**: the user taps 「使用配對碼配對裝置」 in system settings.
   - Ledgerly finds the pairing port over mDNS (`_adb-tls-pairing._tcp`).
   - It shows a notification with an inline reply 「輸入 6 位數配對碼」, so the user never leaves the settings screen.
4. **完成**:
   - Ledgerly connects (`_adb-tls-connect._tcp`) and runs the appops command.
   - It verifies the result by reading the op back.
   - It then says 「已完成，可關閉無線偵錯與開發人員選項」.

Implementation: the open-source adb client `libadb-android` (Apache-2.0), plus Conscrypt if needed for TLS. The existing Shizuku path and the PC command stay under 「其他方式」.

**Feasibility gate:** a spike must prove, on an Android 15 or 16 emulator, that:
- pairing and appops work from inside the app;
- the grant survives turning wireless debugging and developer options off;
- the grant survives a reboot.

If it fails, ship 3.1 and 3.2 with the existing Shizuku guide.

## 4. Copy (Traditional Chinese / English)
| zh | en |
|---|---|
| 帳務資料只存在你的手機 | Your records stay on your phone. |
| 從備份還原 | Restore from backup |
| 你想怎麼記帳？ | How do you want to keep records? |
| 手動記帳 | Manual entry |
| 通知自動記帳 | Record from notifications |
| 股票與投資 | Stocks and investments |
| 往來分帳、支出地圖、AI 助理可稍後於設定開啟 | Splitting, spending map and AI can be turned on later in Settings. |
| 開啟通知存取 | Allow notification access |
| 讀取銀行與支付 App 的付款通知 | Reads payment notifications from bank and payment apps |
| 只在手機上辨識，不會上傳 | Read on this phone only. Nothing is uploaded. |
| 可指定要讀取哪些 App | You choose which apps are read. |
| 稍後 | Later |
| 記第一筆 | Add your first record |
| 通知內容被系統隱藏 | Notification content hidden by Android |
| {App} 有一筆消費，金額被系統隱藏 | {App} reported a payment, but Android hid the amount |
| 輸入金額 | Enter amount |
| 部分付款通知被 Android 隱藏 · 一次設定即可自動記帳 | Android hides some payment notifications · A one-time setup fixes it |
| 解除通知隱藏 | Unhide notifications |
| 連點「版本號碼」7 次 | Tap "Build number" 7 times |
| 請先連上 Wi-Fi | Connect to Wi-Fi first |
| 輸入 6 位數配對碼 | Enter the 6-digit pairing code |
| 已完成，可關閉無線偵錯與開發人員選項 | Done. You can turn off wireless debugging and developer options. |
| 其他方式 | Other ways |

## 5. Before UI work
Write the four-point competitor analysis of first-run flows (Moze, CWMoney, Money Lover, Spendee) to
`research_notes/帳理首次使用流程競品分析`, and adjust the copy above if the analysis shows a better pattern.
