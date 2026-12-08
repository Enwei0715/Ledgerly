# 帳理 Ledgerly 開發守則

## Conversation language
- Converse with the user in English (replies, questions, plans, reviews and progress updates). This reduces token usage and keeps development discussions consistent.
- This does not change the product: in-app text stays formal Traditional Chinese with English entries in `i18n_en.tsv`, and the rules below still apply.

## 更新與發佈（App 已有使用者在用）
- 每次更新都假設已有使用者：資料要能從舊版平順升級，不可讓舊資料失效或重複。
- 有新功能或明顯的操作改變時，同一次提交要一起做：
  1. `RELEASE_NOTES.md`：只寫這一版的重點，最多 20 行，標題寫「帳理 Ledgerly 主.次 更新」。版本號由 CI 產生（`version.properties`：修訂號＝建置編號－patchBase），不要在說明裡寫死修訂號。
  2. App 內「更新內容」：在 `ui/components/WhatsNew.kt` 的 `items` 最前面加一項。id 必須是新的，不能改舊 id；有對應頁面就填 `route`，讓使用者可以直接前往；功能有開關時用 `need` 判斷。更新後第一次開啟 App 時會自動顯示，可以略過；剛安裝的人走新手導覽，不會看到。
  3. 新手導覽：檢查 `Coach.kt` 的整體導覽與各頁的 `PageTour` 是否還符合現況。頁面內容大改時，把 PageTour 的 id 換新（例如 `loancard2`），舊使用者才會再看到一次。
  4. 英文翻譯：新增或修改的介面文字都要附加到 `app/src/main/assets/i18n_en.tsv`（TSV 格式，後面的同名項會覆蓋前面的）。
- 推送後等 CI 建置完成，回報 Release 名稱；建置失敗時，抓 job log 找 `e: ` 開頭的錯誤。

## 介面與用詞
- 介面文字使用正式、精簡的繁體中文，不放多餘說明。教學內容放在 PageTour 或 Coach 裡。
- 避免文字換行，也避免大片空白。
- 往來用詞：收款／付款、應收／應付、收回欠款、償還欠款、借出、借入、代墊。

## 記帳規則
- 借出、借入與還款都不算支出或收入。
- 分帳時，我的支出＝總額－其他人的部分。
- 繳卡費是轉帳，不是支出。

## 安全
- 不提交 `google-services.json`、金鑰、使用者備份或個人資料。CI 會從 Secrets 寫入設定檔，用完即刪除。
- API 金鑰只存在手機上，不放進備份。
