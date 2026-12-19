# Ledgerly 本地 Edge 通知辨識模型（Colab 方案 2）

本資料夾提供 **單檔即可在 Google Colab 免費 T4 GPU 執行的完整訓練＋量化＋驗收套件**，產出可直接交給 Ledgerly Android 端離線推論的 INT8 ONNX 模型包。

## 檔案說明
- [`Ledgerly_Edge_Notif_Colab.ipynb`](Ledgerly_Edge_Notif_Colab.ipynb)：**唯一需要上傳到 Google Colab 的檔案**（已內嵌資料產生器、詞表瘦身、Pure-Python Unigram Tokenizer、訓練迴圈、溫度縮放校準、Holdout 驗收、ONNX INT8 量化與自動打包下載）。
- [`generate_dataset.py`](generate_dataset.py)：本地獨立可執行的資料產生器（與 Notebook 內嵌版本同步），涵蓋台灣主流銀行／信用卡／電子支付／券商成交、多幣別國際通知、以及約 28–30% 的 Hard Negatives（OTP、帳單應繳總額、可用餘額干擾、失敗／未成交、廣告滿額送、LINE 聊天談錢）。
- `_build_notebook.py`：重新打包 `.ipynb` 的輔助腳本（當你修改 `generate_dataset.py` 後可重跑）。

## Google Colab 執行步驟
1. 前往 [Google Colab](https://colab.research.google.com/)，選擇 **上傳** → 選取 `ml/edge-notif/Ledgerly_Edge_Notif_Colab.ipynb`。
2. 點選上方選單：**執行階段 → 變更執行階段類型 → 硬體加速器選 `T4 GPU`** → 儲存。
3. 在 **Step 2** 可依需求調整 `KEEP_LAYERS`：
   - `KEEP_LAYERS = 6`（**預設推薦**）：INT8 約 **18–22 MB**，手機純 CPU 推論約 **10 ms**，背景監聽省電又快。
   - `KEEP_LAYERS = 12`：完整 12 層容量，INT8 約 **30–35 MB**，未見過的外國銀行／極端句型泛化略強。
4. 點選 **執行階段 → 全部執行**（T4 GPU 上約 **6–10 分鐘** 完成）。
5. 結束後會自動下載 `ledgerly_edge_notif_bundle.zip`，內含：
   - `ledgerly_notif_int8.onnx`：量化後的模型（輸入 `input_ids`, `attention_mask`；輸出 `intent_logits[B, 11]`, `slot_logits[B, L, 19]`）。
   - `vocab.json`：精簡後的 Unigram 詞表（`pieces: [[piece, score], ...]`，可在 Kotlin 端以 ~150 行實作相同 Viterbi tokenizer）。
   - `labels.json`：11 類意圖與 19 類 BIO 欄位標籤表。
   - `model.json`：版本、檔案大小、SHA-256、溫度縮放係數 `temp_intent` / `temp_slot` 與建議信心門檻（可直接沿用 `StoreMapClient` 的 Cloudflare R2 下載驗簽機制）。
   - `eval_report.json`：完整驗收數據與 `gold_eval` 逐筆結果。

## 驗收門檻參考
- `val_ignore_fpr`（廣告／帳單／OTP 誤記率）：目標 **`< 0.5%`**
- `val_intent_acc`（意圖分類準確率）：目標 **`> 98%`**
- `val_slot_f1`（BIO 欄位抽取微平均 F1）：目標 **`> 95%`**
- `gold_amount_em`（Holdout 金額完全一致率）：目標 **`> 98%`**
- `pt_int8_agreement`（PyTorch ↔ ONNX INT8 一致率）：目標 **`≥ 99%`**

## 後續整合
將下載的 `ledgerly_edge_notif_bundle.zip` 交回後，即可：
1. 上傳至 Cloudflare R2（搭配 `model.json` SHA-256 驗簽，APK 體積零膨脹）。
2. 在 Android 端以 Kotlin 實作同規 `PrunedUnigramTokenizer` ＋ `onnxruntime-android` 推論，串入 `RepositoryNotifications.kt` 作為 Tier 2 離線辨識（並將真實校準信心度顯示在待審核頁面）。
