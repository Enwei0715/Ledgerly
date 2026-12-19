#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Builds ml/edge-notif/Ledgerly_Edge_Notif_Colab.ipynb embedding generate_dataset.py."""

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent
GEN_SRC = (ROOT / "generate_dataset.py").read_text(encoding="utf-8")


def md_cell(text: str) -> dict:
    return {
        "cell_type": "markdown",
        "metadata": {},
        "source": text.splitlines(keepends=True),
    }


def code_cell(text: str) -> dict:
    return {
        "cell_type": "code",
        "execution_count": None,
        "metadata": {},
        "outputs": [],
        "source": text.splitlines(keepends=True),
    }


CELL_1_INSTALL = """# 檢查 GPU 並安裝相容套件
import torch
print("PyTorch:", torch.__version__, "| CUDA available:", torch.cuda.is_available())
if torch.cuda.is_available():
    print("GPU:", torch.cuda.get_device_name(0))
else:
    print("提醒：目前未開啟 GPU！建議點上方選單「執行階段 → 變更執行階段類型 → T4 GPU」。")

!pip -q install "transformers>=4.44.0" "sentencepiece>=0.2.0" "onnx>=1.16.0" "onnxscript>=0.1.0" "onnxruntime>=1.18.0" "scikit-learn>=1.4.0"
print("套件安裝完成。")
"""

CELL_2_CONFIG_DATA = f"""# @title 訓練參數設定（可依需求調整）
BASE_MODEL = "intfloat/multilingual-e5-small"
KEEP_LAYERS = 6      # 6 = 輕量高速版 (~18-22 MB INT8, 手機推論 ~10ms)；12 = 完整容量版 (~30-35 MB INT8)
N_TRAIN = 28000
N_VAL = 3500
EPOCHS = 5
BATCH_SIZE = 64
LR = 4e-5
MAX_LEN = 128
IGNORE_LOSS_WEIGHT = 1.6   # 提高 IGNORE 類別權重，嚴防廣告/帳單/OTP 誤記進帳本
SEED = 42

import os, random, subprocess
import numpy as np
import torch

random.seed(SEED)
np.random.seed(SEED)
torch.manual_seed(SEED)
if torch.cuda.is_available():
    torch.cuda.manual_seed_all(SEED)

# 寫入內嵌資料集產生器（無需另外上傳檔案）
GEN_SCRIPT = r'''{GEN_SRC}'''

with open("generate_dataset.py", "w", encoding="utf-8") as f:
    f.write(GEN_SCRIPT)

subprocess.run(
    ["python", "generate_dataset.py", "--out", "data", "--n-train", str(N_TRAIN), "--n-val", str(N_VAL), "--seed", str(SEED)],
    check=True,
)
"""

CELL_3_TOKENIZER = """import json, math, unicodedata
from collections import Counter
from pathlib import Path
from transformers import AutoTokenizer

def load_jsonl(path):
    rows = []
    with open(path, "r", encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if line:
                rows.append(json.loads(line))
    return rows

train_rows = load_jsonl("data/train.jsonl")
val_rows = load_jsonl("data/val.jsonl")
gold_rows = load_jsonl("data/gold_eval.jsonl")

print(f"Loaded: train={len(train_rows)}, val={len(val_rows)}, gold_eval={len(gold_rows)}")

# 載入基底模型 tokenizer（intfloat/multilingual-e5-small 為 XLM-R Unigram）
hf_tok = AutoTokenizer.from_pretrained(BASE_MODEL, use_fast=True)
backend = json.loads(hf_tok.backend_tokenizer.to_str())
raw_vocab = backend["model"]["vocab"]  # List[[piece, score], ...]
unk_id_orig = int(backend["model"].get("unk_id", 3))
bos_piece = hf_tok.bos_token or "<s>"
pad_piece = hf_tok.pad_token or "<pad>"
eos_piece = hf_tok.eos_token or "</s>"
unk_piece = hf_tok.unk_token or "<unk>"
print(f"Original vocab size: {len(raw_vocab)} | specials: bos={bos_piece}, pad={pad_piece}, eos={eos_piece}, unk={unk_piece}")

# 統計資料集中出現的所有 subword token IDs（與 NFKC 規範化後的單字元）
used_ids = Counter()
used_chars = set()
for r in train_rows + val_rows + gold_rows:
    for tid in hf_tok.encode(r["input"], add_special_tokens=False):
        used_ids[tid] += 1
    for ch in r["input"]:
        if not ch.isspace():
            for c in unicodedata.normalize("NFKC", ch):
                used_chars.add(c)

# 強制保留：前 4 個 special tokens、所有出現過的 token、以及單字元 ASCII/數字/幣別/常用中英日韓標點
keep_set = {0, 1, 2, 3}
if getattr(hf_tok, "mask_token_id", None) is not None:
    keep_set.add(int(hf_tok.mask_token_id))
keep_set.update(used_ids.keys())

for tid, (piece, _score) in enumerate(raw_vocab):
    if len(piece) == 1:
        cp = ord(piece)
        if piece in used_chars:
            keep_set.add(tid)
        elif 0x20 <= cp <= 0x7E or cp in (0x00A3, 0x00A5, 0x20AC, 0x20A9, 0x0E3F, 0xFFE5, 0x2581):
            keep_set.add(tid)
        elif 0x3000 <= cp <= 0x30FF or 0xFF00 <= cp <= 0xFFEF:
            keep_set.add(tid)
        elif 0x4E00 <= cp <= 0x9FFF and tid < 60000:
            keep_set.add(tid)
    elif len(piece) == 2 and piece[0] == "▁":
        cp = ord(piece[1])
        if piece[1] in used_chars:
            keep_set.add(tid)
        elif 0x20 <= cp <= 0x7E or cp in (0x00A3, 0x00A5, 0x20AC, 0x20A9, 0x0E3F, 0xFFE5):
            keep_set.add(tid)

# 補足到至少 20,000（若還有空間，依原本 Unigram 機率補入高頻通用詞以強化零樣本泛化）
if len(keep_set) < 20000:
    for tid in range(len(raw_vocab)):
        keep_set.add(tid)
        if len(keep_set) >= 20000:
            break

# 保證 0,1,2,3 固定在原位，其餘依 ID 排序
kept_old_ids = sorted(keep_set)
for sp_id in (0, 1, 2, 3):
    assert kept_old_ids[sp_id] == sp_id, f"Special token {sp_id} misaligned!"

old_to_new = {old_i: new_i for new_i, old_i in enumerate(kept_old_ids)}
pruned_pieces = [[raw_vocab[i][0], float(raw_vocab[i][1])] for i in kept_old_ids]
print(f"Pruned vocab size: {len(pruned_pieces)} ({len(pruned_pieces)/len(raw_vocab)*100:.1f}% of original)")


class PrunedUnigramTokenizer:
    \"\"\"Pure-Python SentencePiece Unigram Viterbi tokenizer (1:1 portable to Kotlin).\"\"\"

    SPIECE = "▁"

    def __init__(self, pieces, bos_id=0, pad_id=1, eos_id=2, unk_id=3):
        self.pieces = pieces
        self.bos_id = bos_id
        self.pad_id = pad_id
        self.eos_id = eos_id
        self.unk_id = unk_id
        self.trie = {}  # char -> child dict; key None stores token id (cannot collide with '$'!)
        self.scores = {}
        min_score = min((sc for _, sc in pieces if sc < 0.0), default=-10.0)
        for idx, (p, sc) in enumerate(pieces):
            if idx in (bos_id, pad_id, eos_id, unk_id) or (p.startswith("<") and p.endswith(">")):
                continue
            safe_sc = sc if sc < 0.0 else (min_score - 1.0)
            self.scores[p] = safe_sc
            node = self.trie
            for ch in p:
                node = node.setdefault(ch, {})
            node[None] = idx
        self.unk_score = min_score - 10.0

    def _normalize_with_map(self, text):
        # 對應 XLM-R SentencePiece：NFKC 正規化（全形標點/數字轉半形）+ 空白壓成單一 ▁，保留原始 (start, end)
        out_chars = []
        char_map = []
        n = len(text)
        i = 0
        out_chars.append(self.SPIECE)
        char_map.append((0, 0))
        while i < n:
            ch = text[i]
            if ch.isspace():
                j = i
                while j < n and text[j].isspace():
                    j += 1
                if out_chars and out_chars[-1] != self.SPIECE:
                    out_chars.append(self.SPIECE)
                    char_map.append((i, j))
                i = j
            else:
                nf = unicodedata.normalize("NFKC", ch)
                if not nf:
                    i += 1
                    continue
                for c in nf:
                    if c.isspace():
                        if out_chars and out_chars[-1] != self.SPIECE:
                            out_chars.append(self.SPIECE)
                            char_map.append((i, i + 1))
                    else:
                        out_chars.append(c)
                        char_map.append((i, i + 1))
                i += 1
        return "".join(out_chars), char_map

    def tokenize_with_offsets(self, text, max_len=128):
        norm, cmap = self._normalize_with_map(text)
        m = len(norm)
        neg_inf = -1e18
        dp = [neg_inf] * (m + 1)
        prev = [(0, self.unk_id)] * (m + 1)
        dp[0] = 0.0

        for i in range(m):
            if dp[i] <= neg_inf / 2:
                continue
            # 1) Trie match for known pieces
            node = self.trie
            j = i
            matched_len_1 = False
            while j < m and norm[j] in node:
                node = node[norm[j]]
                j += 1
                if None in node:
                    tid = node[None]
                    sc = self.scores[norm[i:j]]
                    cand = dp[i] + sc
                    if cand > dp[j]:
                        dp[j] = cand
                        prev[j] = (i, tid)
                    if j - i == 1:
                        matched_len_1 = True
            # 2) Fallback single char as UNK
            if not matched_len_1:
                cand = dp[i] + self.unk_score
                if cand > dp[i + 1]:
                    dp[i + 1] = cand
                    prev[i + 1] = (i, self.unk_id)

        # Backtrack
        pieces_rev = []
        pos = m
        while pos > 0:
            p_start, tid = prev[pos]
            # 計算在原始 text 中的字元區間（跳過純虛擬句首 ▁）
            raw_s = None
            raw_e = None
            for k in range(p_start, pos):
                cs, ce = cmap[k]
                if ce > cs and norm[k] != self.SPIECE:
                    if raw_s is None:
                        raw_s = cs
                    raw_e = ce
            if raw_s is None:
                raw_s, raw_e = 0, 0
            pieces_rev.append((tid, raw_s, raw_e))
            pos = p_start
        pieces_rev.reverse()

        # Trim & wrap with <s> ... </s>
        max_body = max_len - 2
        pieces_rev = pieces_rev[:max_body]
        ids = [self.bos_id] + [t for t, _, _ in pieces_rev] + [self.eos_id]
        offsets = [(0, 0)] + [(s, e) for _, s, e in pieces_rev] + [(0, 0)]
        return ids, offsets


tok = PrunedUnigramTokenizer(pruned_pieces, bos_id=0, pad_id=1, eos_id=2, unk_id=3)

# 自我驗證：檢查全部 gold_eval 樣本的 span 覆蓋與 UNK 狀況
total_unks = 0
unk_chars = Counter()
for g_idx, sample_chk in enumerate(gold_rows):
    chk_ids, chk_offs = tok.tokenize_with_offsets(sample_chk["input"], max_len=MAX_LEN)
    for tid, (os_, oe_) in zip(chk_ids, chk_offs):
        if tid == tok.unk_id:
            total_unks += 1
            if oe_ > os_:
                unk_chars[sample_chk["input"][os_:oe_]] += 1
    for sp in sample_chk["spans"]:
        matched = [i for i, (os_, oe_) in enumerate(chk_offs) if oe_ > os_ and max(os_, sp["start"]) < min(oe_, sp["end"])]
        assert matched, f"Gold #{g_idx} span not covered by any token: {sp}"
print(f"Gold eval tokenized ({len(gold_rows)} samples) | total UNKs={total_unks} | unk_chars={dict(unk_chars.most_common(10))}")
print("Tokenizer & span-alignment self-test PASSED!")
"""

CELL_4_TRAIN = """import torch
import torch.nn as nn
from torch.utils.data import Dataset, DataLoader
from transformers import AutoConfig, AutoModel, get_cosine_schedule_with_warmup
from sklearn.metrics import f1_score

INTENT_LABELS = [
    "IGNORE", "EXPENSE", "INCOME", "TRANSFER_OUT", "TRANSFER_IN",
    "WITHDRAWAL", "TOPUP_OUT", "TOPUP_IN", "CARD_PAYMENT", "STOCK_BUY", "STOCK_SELL",
]
SLOT_TYPES = [
    "AMOUNT", "CURRENCY", "MERCHANT", "CARD4", "WALLET",
    "STOCK_SYM", "STOCK_SHARES", "STOCK_PRICE", "TIME",
]
SLOT_LABELS = ["O"] + [f"{bio}-{st}" for st in SLOT_TYPES for bio in ("B", "I")]

intent2id = {k: i for i, k in enumerate(INTENT_LABELS)}
slot2id = {k: i for i, k in enumerate(SLOT_LABELS)}


def align_bio_tags(offsets, spans):
    tags = [0] * len(offsets)  # 0 = O
    for i, (os_, oe_) in enumerate(offsets):
        if oe_ <= os_:
            tags[i] = -100  # special token
    for sp in spans:
        st, ed, lbl = sp["start"], sp["end"], sp["label"]
        first = True
        for i, (os_, oe_) in enumerate(offsets):
            if oe_ <= os_:
                continue
            if max(os_, st) < min(oe_, ed):
                tags[i] = slot2id[("B-" if first else "I-") + lbl]
                first = False
    return tags


class NotifDataset(Dataset):
    def __init__(self, rows, tokenizer, max_len=128):
        self.items = []
        for r in rows:
            ids, offs = tokenizer.tokenize_with_offsets(r["input"], max_len=max_len)
            tags = align_bio_tags(offs, r["spans"])
            self.items.append((ids, intent2id[r["intent"]], tags))

    def __len__(self):
        return len(self.items)

    def __getitem__(self, idx):
        return self.items[idx]


def collate_fn(batch, pad_id=1):
    max_l = max(len(x[0]) for x in batch)
    input_ids = []
    attn_mask = []
    intent_ids = []
    slot_ids = []
    for ids, iid, tags in batch:
        pad_n = max_l - len(ids)
        input_ids.append(ids + [pad_id] * pad_n)
        attn_mask.append([1] * len(ids) + [0] * pad_n)
        intent_ids.append(iid)
        slot_ids.append(tags + [-100] * pad_n)
    return (
        torch.tensor(input_ids, dtype=torch.long),
        torch.tensor(attn_mask, dtype=torch.long),
        torch.tensor(intent_ids, dtype=torch.long),
        torch.tensor(slot_ids, dtype=torch.long),
    )


train_ds = NotifDataset(train_rows, tok, MAX_LEN)
val_ds = NotifDataset(val_rows, tok, MAX_LEN)
train_loader = DataLoader(train_ds, batch_size=BATCH_SIZE, shuffle=True, collate_fn=collate_fn, num_workers=2, pin_memory=True)
val_loader = DataLoader(val_ds, batch_size=BATCH_SIZE * 2, shuffle=False, collate_fn=collate_fn, num_workers=2, pin_memory=True)


class JointNotifModel(nn.Module):
    def __init__(self, encoder, num_intents, num_slots, dropout=0.12):
        super().__init__()
        self.encoder = encoder
        h = encoder.config.hidden_size
        self.dropout = nn.Dropout(dropout)
        self.intent_head = nn.Linear(h, num_intents)
        self.slot_head = nn.Linear(h, num_slots)

    def forward(self, input_ids, attention_mask):
        out = self.encoder(input_ids=input_ids, attention_mask=attention_mask)
        seq = self.dropout(out.last_hidden_state)
        cls_vec = seq[:, 0, :]
        intent_logits = self.intent_head(cls_vec)
        slot_logits = self.slot_head(seq)
        return intent_logits, slot_logits


# 載入預訓練模型並進行 Layer 切片 + Embedding 詞表切片
print(f"Loading {BASE_MODEL} (keeping first {KEEP_LAYERS} layers)...")
base_model = AutoModel.from_pretrained(BASE_MODEL)
orig_layers = len(base_model.encoder.layer)
assert 1 <= KEEP_LAYERS <= orig_layers
base_model.encoder.layer = nn.ModuleList(list(base_model.encoder.layer)[:KEEP_LAYERS])
base_model.config.num_hidden_layers = KEEP_LAYERS

old_emb = base_model.embeddings.word_embeddings.weight.data
new_vocab_size = len(pruned_pieces)
new_emb = nn.Embedding(new_vocab_size, old_emb.size(1), padding_idx=1)
with torch.no_grad():
    idx_tensor = torch.tensor(kept_old_ids, dtype=torch.long)
    new_emb.weight.copy_(old_emb.index_select(0, idx_tensor))
base_model.embeddings.word_embeddings = new_emb
base_model.config.vocab_size = new_vocab_size

device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
model = JointNotifModel(base_model, len(INTENT_LABELS), len(SLOT_LABELS)).to(device)
n_params = sum(p.numel() for p in model.parameters())
print(f"JointNotifModel ready on {device}: {n_params/1e6:.2f}M params")

# 損失函數（IGNORE 加權降低誤報率）
intent_weights = torch.ones(len(INTENT_LABELS), device=device)
intent_weights[intent2id["IGNORE"]] = IGNORE_LOSS_WEIGHT
intent_crit = nn.CrossEntropyLoss(weight=intent_weights)
slot_crit = nn.CrossEntropyLoss(ignore_index=-100)

optimizer = torch.optim.AdamW(model.parameters(), lr=LR, weight_decay=0.01)
total_steps = len(train_loader) * EPOCHS
scheduler = get_cosine_schedule_with_warmup(optimizer, int(total_steps * 0.08), total_steps)
use_amp = torch.cuda.is_available()
scaler = torch.amp.GradScaler("cuda", enabled=use_amp)


@torch.no_grad()
def evaluate(m, loader):
    m.eval()
    y_i_true, y_i_pred = [], []
    y_s_true, y_s_pred = [], []
    for input_ids, attn_mask, intent_ids, slot_ids in loader:
        input_ids, attn_mask = input_ids.to(device), attn_mask.to(device)
        il, sl = m(input_ids, attn_mask)
        ip = il.argmax(-1).cpu().tolist()
        sp = sl.argmax(-1).cpu().tolist()
        y_i_true.extend(intent_ids.tolist())
        y_i_pred.extend(ip)
        for t_row, p_row in zip(slot_ids.tolist(), sp):
            for t, p in zip(t_row, p_row):
                if t != -100:
                    y_s_true.append(t)
                    y_s_pred.append(p)
    intent_acc = sum(1 for a, b in zip(y_i_true, y_i_pred) if a == b) / len(y_i_true)
    ign_id = intent2id["IGNORE"]
    ign_total = sum(1 for a in y_i_true if a == ign_id)
    ign_fp = sum(1 for a, b in zip(y_i_true, y_i_pred) if a == ign_id and b != ign_id)
    hn_fpr = ign_fp / max(ign_total, 1)
    non_o_labels = list(range(1, len(SLOT_LABELS)))
    slot_f1 = f1_score(y_s_true, y_s_pred, labels=non_o_labels, average="micro", zero_division=0)
    return intent_acc, hn_fpr, slot_f1


best_score = -1e9
best_state = None
for ep in range(1, EPOCHS + 1):
    model.train()
    running_loss = 0.0
    for input_ids, attn_mask, intent_ids, slot_ids in train_loader:
        input_ids = input_ids.to(device)
        attn_mask = attn_mask.to(device)
        intent_ids = intent_ids.to(device)
        slot_ids = slot_ids.to(device)

        optimizer.zero_grad(set_to_none=True)
        with torch.amp.autocast("cuda", dtype=torch.float16, enabled=use_amp):
            il, sl = model(input_ids, attn_mask)
            loss_i = intent_crit(il, intent_ids)
            loss_s = slot_crit(sl.view(-1, len(SLOT_LABELS)), slot_ids.view(-1))
            loss = loss_i + 1.2 * loss_s
        scaler.scale(loss).backward()
        scaler.unscale_(optimizer)
        torch.nn.utils.clip_grad_norm_(model.parameters(), 1.0)
        scaler.step(optimizer)
        scaler.update()
        scheduler.step()
        running_loss += float(loss.item())

    acc, fpr, sf1 = evaluate(model, val_loader)
    score = sf1 + acc - 0.5 * fpr
    print(f"Epoch {ep}/{EPOCHS} | loss={running_loss/len(train_loader):.4f} | intent_acc={acc*100:.2f}% | ignore_FPR={fpr*100:.3f}% | slot_F1={sf1*100:.2f}%")
    if score > best_score:
        best_score = score
        best_state = {k: v.detach().cpu().clone() for k, v in model.state_dict().items()}

model.load_state_dict(best_state)
model.to(device).eval()
torch.save(best_state, "best_model.pt")
print("Saved best checkpoint.")
"""

CELL_5_CALIBRATE_EVAL = """import torch
import torch.nn.functional as F
import numpy as np

# 1) 在驗證集上收集 logits 並做 Temperature Scaling 校準
@torch.no_grad()
def collect_logits(m, loader):
    m.eval()
    all_il, all_iy = [], []
    all_sl, all_sy = [], []
    for input_ids, attn_mask, intent_ids, slot_ids in loader:
        il, sl = m(input_ids.to(device), attn_mask.to(device))
        all_il.append(il.cpu())
        all_iy.append(intent_ids)
        mask = slot_ids != -100
        all_sl.append(sl.cpu()[mask])
        all_sy.append(slot_ids[mask])
    return torch.cat(all_il), torch.cat(all_iy), torch.cat(all_sl), torch.cat(all_sy)

def fit_temperature(logits, labels):
    best_t, best_nll = 1.0, float("inf")
    for t in np.linspace(0.5, 2.5, 41):
        nll = float(F.cross_entropy(logits / float(t), labels).item())
        if nll < best_nll:
            best_nll = nll
            best_t = float(t)
    return best_t

def compute_ece(logits, labels, temp=1.0, bins=15):
    probs = F.softmax(logits / temp, dim=-1)
    confs, preds = probs.max(dim=-1)
    accs = (preds == labels).float()
    ece = 0.0
    for i in range(bins):
        lo, hi = i / bins, (i + 1) / bins
        mask = (confs > lo) & (confs <= hi)
        if mask.any():
            ece += float(mask.float().mean().item()) * abs(float(accs[mask].mean().item()) - float(confs[mask].mean().item()))
    return ece

val_il, val_iy, val_sl, val_sy = collect_logits(model, val_loader)
T_INTENT = fit_temperature(val_il, val_iy)
T_SLOT = fit_temperature(val_sl, val_sy)
ece_before = compute_ece(val_il, val_iy, 1.0)
ece_after = compute_ece(val_il, val_iy, T_INTENT)
print(f"Temperature Scaling: T_intent={T_INTENT:.3f}, T_slot={T_SLOT:.3f}")
print(f"Intent ECE: before={ece_before*100:.2f}% -> after={ece_after*100:.2f}%")

# 2) 後處理器：將 BIO token 預測還原回結構化欄位（與未來 Kotlin 邏輯一致）
def decode_prediction(text, intent_logits, slot_logits, offsets):
    ip = F.softmax(torch.tensor(intent_logits) / T_INTENT, dim=-1).numpy()
    sp = F.softmax(torch.tensor(slot_logits) / T_SLOT, dim=-1).numpy()
    best_i = int(np.argmax(ip))
    intent = INTENT_LABELS[best_i]
    intent_conf = float(ip[best_i])

    slots = {}
    cur_label, cur_s, cur_e, cur_confs = None, None, None, []

    def flush():
        if cur_label is not None and cur_e > cur_s:
            val = text[cur_s:cur_e].strip()
            if val:
                slots.setdefault(cur_label, []).append((val, float(np.mean(cur_confs))))

    for t_idx in range(min(len(offsets), len(sp))):
        os_, oe_ = offsets[t_idx]
        if oe_ <= os_:
            continue
        sid = int(np.argmax(sp[t_idx]))
        s_conf = float(sp[t_idx][sid])
        sname = SLOT_LABELS[sid]
        if sname == "O":
            flush()
            cur_label, cur_s, cur_e, cur_confs = None, None, None, []
        elif sname.startswith("B-"):
            flush()
            cur_label = sname[2:]
            cur_s, cur_e, cur_confs = os_, oe_, [s_conf]
        elif sname.startswith("I-"):
            lbl = sname[2:]
            if cur_label == lbl:
                cur_e = max(cur_e, oe_)
                cur_confs.append(s_conf)
            else:
                flush()
                cur_label = lbl
                cur_s, cur_e, cur_confs = os_, oe_, [s_conf]
    flush()
    return intent, intent_conf, slots

# 3) 在 Gold Holdout 集（RealNotificationTest + NotificationParserTest + 國外未見銀行）逐筆驗收
print("\\n=== GOLD HOLDOUT EVAL ===")
intent_ok = 0
amt_ok = 0
amt_total = 0
gold_results = []
for idx, r in enumerate(gold_rows):
    ids, offs = tok.tokenize_with_offsets(r["input"], max_len=MAX_LEN)
    inp_t = torch.tensor([ids], dtype=torch.long, device=device)
    msk_t = torch.ones_like(inp_t)
    with torch.no_grad():
        il, sl = model(inp_t, msk_t)
    pred_i, conf_i, pred_slots = decode_prediction(r["input"], il[0].cpu().numpy(), sl[0].cpu().numpy(), offs)
    ok_i = pred_i == r["intent"]
    if ok_i:
        intent_ok += 1
    gold_amts = [s["value"] for s in r["spans"] if s["label"] == "AMOUNT"]
    pred_amts = [v for v, _ in pred_slots.get("AMOUNT", [])]
    ok_a = True
    if gold_amts:
        amt_total += 1
        ok_a = bool(pred_amts and pred_amts[0].replace(",", "") == gold_amts[0].replace(",", ""))
        if ok_a:
            amt_ok += 1
    mark = "PASS" if (ok_i and ok_a) else "FAIL"
    print(f"[{mark}] #{idx:02d} exp={r['intent']:<12} pred={pred_i:<12} ({conf_i*100:5.1f}%) | amt={pred_amts} merch={[v for v,_ in pred_slots.get('MERCHANT',[])]}")
    gold_results.append({"ok": bool(ok_i and ok_a), "exp": r["intent"], "pred": pred_i, "conf": conf_i, "pred_amts": pred_amts, "gold_amts": gold_amts})

print(f"\\nGold Intent Accuracy: {intent_ok}/{len(gold_rows)} ({intent_ok/len(gold_rows)*100:.1f}%)")
print(f"Gold Amount Exact Match: {amt_ok}/{amt_total} ({amt_ok/max(amt_total,1)*100:.1f}%)")
"""

CELL_6_EXPORT = """import hashlib, json, os, time, zipfile
from pathlib import Path
import numpy as np
import onnx
import onnxruntime as ort
from onnxruntime.quantization import QuantType, quantize_dynamic
import torch

OUT_DIR = Path("export")
OUT_DIR.mkdir(parents=True, exist_ok=True)
FP32_PATH = OUT_DIR / "ledgerly_notif_fp32.onnx"
INT8_PATH = OUT_DIR / "ledgerly_notif_int8.onnx"

# 1) 匯出 FP32 ONNX (opset 17)
model_cpu = model.to("cpu").eval()
dummy_ids = torch.randint(4, 100, (1, 32), dtype=torch.long)
dummy_mask = torch.ones((1, 32), dtype=torch.long)

torch.onnx.export(
    model_cpu,
    (dummy_ids, dummy_mask),
    str(FP32_PATH),
    input_names=["input_ids", "attention_mask"],
    output_names=["intent_logits", "slot_logits"],
    dynamic_axes={
        "input_ids": {0: "batch", 1: "seq_len"},
        "attention_mask": {0: "batch", 1: "seq_len"},
        "intent_logits": {0: "batch"},
        "slot_logits": {0: "batch", 1: "seq_len"},
    },
    opset_version=17,
    do_constant_folding=True,
    dynamo=False,
)
onnx.checker.check_model(onnx.load(str(FP32_PATH)))
print(f"Exported FP32 ONNX: {FP32_PATH.stat().st_size / 1024 / 1024:.2f} MB")

# 2) INT8 動態量化
quantize_dynamic(
    model_input=str(FP32_PATH),
    model_output=str(INT8_PATH),
    weight_type=QuantType.QUInt8,
)
int8_bytes = INT8_PATH.stat().st_size
int8_sha256 = hashlib.sha256(INT8_PATH.read_bytes()).hexdigest()
print(f"Exported INT8 ONNX: {int8_bytes / 1024 / 1024:.2f} MB | sha256={int8_sha256[:16]}...")

# 3) PyTorch vs ONNX INT8 一致性與 CPU 推論延遲測試
sess = ort.InferenceSession(str(INT8_PATH), providers=["CPUExecutionProvider"])
sample_slice = val_rows[:200]
agree = 0
max_diff = 0.0
lat_ms = []
for r in sample_slice:
    ids, _ = tok.tokenize_with_offsets(r["input"], max_len=MAX_LEN)
    np_ids = np.array([ids], dtype=np.int64)
    np_msk = np.ones_like(np_ids, dtype=np.int64)
    with torch.no_grad():
        pt_il, _ = model_cpu(torch.from_numpy(np_ids), torch.from_numpy(np_msk))
        pt_il = pt_il.numpy()
    t0 = time.perf_counter()
    ort_il, _ = sess.run(None, {"input_ids": np_ids, "attention_mask": np_msk})
    lat_ms.append((time.perf_counter() - t0) * 1000.0)
    if int(np.argmax(pt_il[0])) == int(np.argmax(ort_il[0])):
        agree += 1
    max_diff = max(max_diff, float(np.max(np.abs(pt_il[0] - ort_il[0]))))

agree_pct = agree / len(sample_slice) * 100.0
p50_ms = float(np.median(lat_ms))
p95_ms = float(np.percentile(lat_ms, 95))
print(f"PT vs INT8 Agreement: {agree}/{len(sample_slice)} ({agree_pct:.2f}%) | max_logit_diff={max_diff:.4f}")
print(f"CPU Latency (1 sample): p50={p50_ms:.2f} ms, p95={p95_ms:.2f} ms")

# 4) 寫入 vocab.json、labels.json、model.json（相容 StoreMapClient R2 下載驗簽格式）、eval_report.json
(OUT_DIR / "vocab.json").write_text(
    json.dumps({"type": "unigram", "bos_id": 0, "pad_id": 1, "eos_id": 2, "unk_id": 3, "pieces": pruned_pieces}, ensure_ascii=False),
    encoding="utf-8",
)
(OUT_DIR / "labels.json").write_text(
    json.dumps({"intents": INTENT_LABELS, "slots": SLOT_LABELS}, ensure_ascii=False, indent=2),
    encoding="utf-8",
)

val_acc, val_fpr, val_sf1 = evaluate(model.to(device), val_loader)
model_meta = {
    "schema": 1,
    "model_id": f"ledgerly-notif-e5s-l{KEEP_LAYERS}-v1",
    "base_model": BASE_MODEL,
    "keep_layers": KEEP_LAYERS,
    "vocab_size": len(pruned_pieces),
    "max_len": MAX_LEN,
    "file": INT8_PATH.name,
    "bytes": int8_bytes,
    "sha256": int8_sha256,
    "temp_intent": round(T_INTENT, 4),
    "temp_slot": round(T_SLOT, 4),
    "recommended_auto_threshold": 0.90,
    "recommended_pending_threshold": 0.55,
    "metrics": {
        "val_intent_acc": round(val_acc, 5),
        "val_ignore_fpr": round(val_fpr, 5),
        "val_slot_f1": round(val_sf1, 5),
        "ece_before": round(ece_before, 5),
        "ece_after": round(ece_after, 5),
        "gold_intent_acc": round(intent_ok / len(gold_rows), 5),
        "gold_amount_em": round(amt_ok / max(amt_total, 1), 5),
        "pt_int8_agreement": round(agree / len(sample_slice), 5),
        "cpu_p50_ms": round(p50_ms, 2),
        "cpu_p95_ms": round(p95_ms, 2),
    },
}
(OUT_DIR / "model.json").write_text(json.dumps(model_meta, ensure_ascii=False, indent=2), encoding="utf-8")
(OUT_DIR / "eval_report.json").write_text(json.dumps({"meta": model_meta, "gold_results": gold_results}, ensure_ascii=False, indent=2), encoding="utf-8")

# 5) 打包成單一 zip 供下載（不含 fp32 節省體積）
ZIP_PATH = Path("ledgerly_edge_notif_bundle.zip")
with zipfile.ZipFile(ZIP_PATH, "w", compression=zipfile.ZIP_DEFLATED) as zf:
    for name in ("ledgerly_notif_int8.onnx", "vocab.json", "labels.json", "model.json", "eval_report.json"):
        zf.write(OUT_DIR / name, arcname=name)

print(f"\\nDONE! Bundle ready: {ZIP_PATH.resolve()} ({ZIP_PATH.stat().st_size / 1024 / 1024:.2f} MB)")
try:
    from google.colab import files
    files.download(str(ZIP_PATH))
except ImportError:
    print("Not running in Colab — zip saved locally.")
"""

notebook = {
    "nbformat": 4,
    "nbformat_minor": 5,
    "metadata": {
        "kernelspec": {
            "display_name": "Python 3",
            "language": "python",
            "name": "python3",
        },
        "language_info": {
            "name": "python",
            "version": "3.11",
        },
        "accelerator": "GPU",
    },
    "cells": [
        md_cell(
            "# Ledgerly 本地 Edge 通知辨識模型訓練（Colab 方案 2）\n\n"
            "- **骨幹模型**：`intfloat/multilingual-e5-small`（多語 `XLMRobertaModel`）＋ **詞表瘦身（250k → ~20k）** ＋ **Layer 切片（預設 6 層）**\n"
            "- **雙任務頭**：11 類意圖分類（含嚴格 `IGNORE` 防誤記）＋ 19 類 BIO 欄位標註（金額／幣別／商家／末四碼／電支／股票代號張數價格／時間）\n"
            "- **產出物**：`ledgerly_edge_notif_bundle.zip`（含 INT8 `.onnx`、精簡 `vocab.json`、`labels.json`、`model.json` 與驗收報告）\n\n"
            "> **使用步驟**：上方選單 → **執行階段 → 變更執行階段類型 → T4 GPU** → **執行階段 → 全部執行**。"
        ),
        md_cell("## Step 1：環境檢查與安裝套件"),
        code_cell(CELL_1_INSTALL),
        md_cell("## Step 2：參數設定與產生訓練／驗證／Gold 測試資料集"),
        code_cell(CELL_2_CONFIG_DATA),
        md_cell("## Step 3：詞表瘦身（Vocabulary Pruning）與 Pure-Python Unigram Tokenizer"),
        code_cell(CELL_3_TOKENIZER),
        md_cell("## Step 4：訓練雙頭模型（Joint Intent + BIO Slot Tagging）"),
        code_cell(CELL_4_TRAIN),
        md_cell("## Step 5：溫度縮放校準（Temperature Scaling）與 Gold Holdout 驗收"),
        code_cell(CELL_5_CALIBRATE_EVAL),
        md_cell("## Step 6：匯出 ONNX INT8、一致性／延遲驗證與打包下載"),
        code_cell(CELL_6_EXPORT),
    ],
}

out_nb = ROOT / "Ledgerly_Edge_Notif_Colab.ipynb"
out_nb.write_text(json.dumps(notebook, ensure_ascii=False, indent=2), encoding="utf-8")
print(f"Wrote {out_nb} ({out_nb.stat().st_size / 1024:.1f} KB)")
