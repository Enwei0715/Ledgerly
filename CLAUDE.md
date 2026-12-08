# Ledgerly (帳理) Development Guide

## Conversation language
- Talk with the user in English: replies, questions, plans, reviews and progress updates.
- The product language does not change. In-app text stays formal Traditional Chinese, with English entries in `app/src/main/assets/i18n_en.tsv`.

## Product direction
- Ledgerly is an Android bookkeeping app with existing users. It is heading to the Play Store: a one-month free test, then paid plans (monthly, lifetime, donation).
- The biggest obstacles to adoption are setup effort (API keys, Shizuku) and fear of data leaks. New features should reduce both.
- Check every feature against the three kinds of users:
  1. Manual entry only
  2. Notification-based bookkeeping
  3. Stock holders
- Redesign program (agreed 2026-12-08), done in this order:
  1. Shared backend (project 3): spec `docs/superpowers/specs/2026-12-08-shared-backend-design.md`
  2. UI and flow redesign (project 1)
  3. Wording and tone (project 2)
  4. First-run setup and permission guidance (project 4)
  5. AI analysis logic, including the "transmission chain" knowledge base (project 5)

## Privacy and backend
- Personal financial data never leaves the phone by default. This covers transactions, balances, accounts, raw notification text, and holdings with their cost. The server handles only public data that is the same for everyone: news, the notification-format library and the merchant dictionary.
- Backend: Cloudflare free plan with Workers, R2 and D1. Public files are served from `data.enwei.org` and the Worker runs at `api.enwei.org`. The `enwei.org` registration runs until 2027-11-09 and must be renewed every year.
- Server data is optional. If the server is down, the app uses its last cache or the built-in rules, and bookkeeping must keep working.
- Data reported by users reaches the published library only after the developer approves it.
- News sources come from tiered whitelists: official sources, then wire services and financial media, covering Taiwan and international sources. Each news item shows whether it is officially confirmed (官方證實) or has a single source (單一來源), and is grouped under the eight world-driver dimensions.

## Competitor analysis (four required points)
Before redesign work on screens, flows or wording (projects 1, 2 and 4), analyze the relevant competitors on these four points:
1. **Basic information:** company name, product types, business size, target users, and unique business value.
2. **Visual analysis:** how the competitor presents itself visually, its strengths, and what could be improved.
3. **Interaction experience:** functionality, usability, user flows and overall experience, each rated on a scale from average to outstanding.
4. **Content analysis:** how content is presented, the copywriting, and how the text makes users feel.

Save each analysis under `research_notes/`, then use the findings to make Ledgerly's design and wording decisions.

## Updates and releases (the app has active users)
- Assume every update reaches existing users. Data must upgrade smoothly from older versions and must never become invalid or duplicated.
- For a new feature or a noticeable change in how something works, the same commit must also:
  1. Update `RELEASE_NOTES.md` with only this version's highlights, in at most 20 lines. Use the heading 「帳理 Ledgerly 主.次 更新」. CI generates the version number (`version.properties`: patch = build number − patchBase), so never write the patch number by hand.
  2. Add an entry to the front of `items` in `ui/components/WhatsNew.kt`. Use a new id and never change an old one. Set `route` when a matching screen exists, and use `need` when the feature has a toggle. The entry appears automatically the first time the updated app is opened, and the user can skip it. New installs see the onboarding tour instead.
  3. Check that the overall tour in `Coach.kt` and each screen's `PageTour` still match the app. If a screen changes a lot, give its PageTour a new id (for example `loancard2`) so existing users see it again.
  4. Append new or changed UI text to `app/src/main/assets/i18n_en.tsv`. It is a TSV file, and a later entry overrides an earlier one with the same key.
- After pushing, wait for the CI build and report the Release name. If the build fails, find the lines starting with `e: ` in the job log.

## UI and wording
- UI text is formal, concise Traditional Chinese, without extra explanation. Put tutorials in PageTour or Coach.
- Avoid text wrapping and large empty areas.
- Use these terms for money between people:
  - 收款／付款: receive / pay
  - 應收／應付: receivable / payable
  - 收回欠款: collect a debt
  - 償還欠款: repay a debt
  - 借出: lend
  - 借入: borrow
  - 代墊: pay on someone's behalf

## Bookkeeping rules
- Lending, borrowing and repayments count as neither expense nor income.
- In a split bill, my expense = total − other people's shares.
- Paying a credit card bill is a transfer, not an expense.

## Security
- Never commit `google-services.json`, keys, user backups or personal data. CI writes config files from Secrets and deletes them after use.
- API keys stay on the phone and are never included in backups.
- The user never pastes API keys into chat. Server keys are set with `wrangler secret` or GitHub Secrets.
