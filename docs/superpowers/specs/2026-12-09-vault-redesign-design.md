# Ledgerly whole-app redesign ("Vault"): design

Project 1 of the redesign program (UI and flow). Agreed with the user on 2026-12-09.

## 1. Goal
Make the whole app feel like the welcome screen: calm, physical, confident. Every screen should be understood in one glance, and every feature should have exactly one home.

## 2. Decisions (agreed 2026-12-09)
| # | Decision |
|---|---|
| D1 | Visual direction **Vault**: dark charcoal, one gold accent, large white sans-serif numbers, little text. Dark is the default. A matching light version (warm off-white, darker gold) exists for users who choose light. |
| D2 | Bottom navigation becomes **4 tabs: 帳本 · 統計 · 資產 · 更多**, with a centre gold ＋ that opens the entry editor. Stock holdings live inside 資產; the 投資 tab is removed. |
| D3 | The resizable, rearrangeable Tools grid is replaced by a **short grouped list** in 更多. |
| D4 | Ship **in phases**. Each phase is a normal update with release notes and a What's New entry. |

## 3. Visual system
### 3.1 Colour (Vault)
| Role | Dark | Light |
|---|---|---|
| background | `#121214` | `#F6F4EF` |
| surface (cards, sheets) | `#1C1C1F` | `#FFFFFF` |
| surfaceVariant / hairline | `#2A2A2E` | `#E6E2D9` |
| onSurface (numbers, titles) | `#F2F2F2` | `#1A1A1C` |
| onSurfaceVariant (labels) | `#8A8A8E` | `#6E6A63` |
| primary (gold) | `#E8B23A` | `#9A6B00` |
| onPrimary | `#121214` | `#FFFFFF` |
| error / overspend | `#E5484D` | `#C62A2F` |

- Gold is used only for: the ＋ button, the selected tab, money the user should notice (income, budget left, gains), and the one primary action per screen.
- Expenses are shown in onSurface, not red. Red is only for overspend, errors and destructive actions.
- Stock gains and losses follow the Taiwan convention when the market is TW (gain red, loss green) and the US convention otherwise; this is unchanged.
- Text contrast ≥ 4.5:1 against its background for body text, ≥ 3:1 for numbers ≥ 24sp. Dynamic colour is not used: Vault is the brand (deviation from M3 R1.11, accepted).

### 3.2 Type
- One sans-serif family everywhere (system sans; Noto Sans TC when the device lacks a TC sans). The serif and kai options are removed.
- Tabular figures for all amounts.
- Scale (sp): hero 34 / title 20 / section 16 semibold / body 15 / secondary 13 / caption 12. Hero numbers appear once per screen.
- Font size and UI scale settings remain (accessibility); system font scale up to 200% still applies.

### 3.3 Shape and motion
- Cards 16dp radius, buttons pill-shaped, hairline dividers (0.5dp) instead of boxes in lists.
- Haptic tick on ＋, on confirming an entry, and on swipe actions. No ripple (existing preference).

### 3.4 Appearance settings after the change
Kept: 深淺色 (system / light / dark), 字體大小, 介面大小, 交易列圖示.
Removed: colour presets (珊瑚, 墨, 苔綠, 深海, 暖砂, 薰紫), font choice, corner style, card/line style. Existing users' values are ignored, not deleted (backups stay compatible).

## 4. Information architecture
### 4.1 Tabs
| Tab | Contains |
|---|---|
| 帳本 | Month total, budget bar, 待確認 chip, daily list; calendar as a header toggle; search |
| 統計 | Category breakdown, trends, 收支分析 (was in three places), 地點 (merged 店家位置 + 支出地圖) |
| 資產 | Net worth, accounts, 往來 summary, 投資 section (holdings; hidden when stocks are off); stock tools open from a holding |
| 更多 | Grouped list: 記帳 (待確認, 週期交易, 巨集, 預算), 自動化 (通知記帳, 解除通知隱藏), 問 AI, 資料 (備份, 匯率), 設定 |

### 4.2 Merges (no feature is deleted except the grid editor)
| From | To |
|---|---|
| 交易›分析, tool 收支分析, route `report` | 統計 › 分析 |
| tab 投資, tool 股票助理, tool 找股票, route `invest` | 資產 › 投資 |
| AI 中心, `ai`, `assistant`, `advisor` entry points | One 問 AI entry in 更多 (and from a holding) |
| `accountorder`, `accountgroups`, `accountsettings`, tool 帳戶設定 | One 帳戶管理 screen |
| 店家位置, 支出地圖 | 統計 › 地點 |
| 往來, 好友 | One 往來 screen |
| tool App 更新, tool 手續費與月退 | 設定 |
| Tools grid editor (sizes, positions, hidden tools) | Removed |

### 4.3 Old routes keep working
Notifications, widgets, shortcuts and What's New entries already on users' phones use old routes. Every old route must open the new home of that feature; none may crash or open a blank screen.

### 4.4 Tutorials
Keep the short 5-step Coach tour and What's New. PageTours only on 統計, 資產 › 投資 and 通知記帳. Each redesigned screen gets a new PageTour id so existing users see it once.

## 5. Phases
1. **Theme and type**: Vault palette, type scale, appearance settings trimmed.
2. **Navigation and merges**: 4 tabs, centre ＋, 更多 list, route redirects, merged screens reachable from their new homes.
3. **帳本** screen redesign.
4. **統計** screen redesign (including 分析 and 地點).
5. **資產** screen redesign (including 投資 and 帳戶管理).
6. **更多 and settings** clean-up, wording pass hand-off to project 2.

Before phases 3–6, a competitor analysis on the four required points is saved under `research_notes/` for that screen.

## 6. Out of scope
Wording and tone (project 2), AI analysis logic (project 5), paid plans.
