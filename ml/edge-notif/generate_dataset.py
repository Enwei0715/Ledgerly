#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Ledgerly Edge Notification Dataset Generator
Generates strictly span-aligned train.jsonl, val.jsonl, and gold_eval.jsonl
for joint Intent Classification (11 classes) + BIO Slot Tagging (19 classes).

Input format:
    "{pkg} | {title} | {text}"

Every span is verified with:
    assert sample["input"][s["start"]:s["end"]] == s["value"]
and non-overlapping invariants.
"""

from __future__ import annotations

import argparse
import json
import os
import random
import re
from collections import Counter
from pathlib import Path
from typing import Callable, List, Optional, Sequence, Tuple

INTENT_LABELS: List[str] = [
    "IGNORE",
    "EXPENSE",
    "INCOME",
    "TRANSFER_OUT",
    "TRANSFER_IN",
    "WITHDRAWAL",
    "TOPUP_OUT",
    "TOPUP_IN",
    "CARD_PAYMENT",
    "STOCK_BUY",
    "STOCK_SELL",
]

SLOT_TYPES: List[str] = [
    "AMOUNT",
    "CURRENCY",
    "MERCHANT",
    "CARD4",
    "WALLET",
    "STOCK_SYM",
    "STOCK_SHARES",
    "STOCK_PRICE",
    "TIME",
]

SLOT_LABELS: List[str] = ["O"] + [
    f"{bio}-{st}" for st in SLOT_TYPES for bio in ("B", "I")
]

# ---------- Seed Lexicons (grounded in BankDirectory.kt & TaiwanBanks.kt) ----------

TW_BANKS: List[Tuple[str, str, str]] = [
    # (short_name, pkg_hint, full_name)
    ("國泰", "com.cathaybk.cube", "國泰世華"),
    ("中信", "com.ctbc.homebank", "中國信託"),
    ("玉山", "com.esunbank.wallet", "玉山銀行"),
    ("台新", "com.taishinbank.richart", "台新銀行"),
    ("富邦", "com.fubon.mapp", "台北富邦"),
    ("永豐", "com.sinopac.dawho", "永豐銀行"),
    ("星展", "com.dbs.tw.digibank", "星展銀行"),
    ("滙豐", "com.hsbc.taiwan", "滙豐銀行"),
    ("聯邦", "com.ubot.mobilebank", "聯邦銀行"),
    ("第一", "com.firstbank.ileo", "第一銀行"),
    ("華南", "com.hncb.mobile", "華南銀行"),
    ("彰銀", "com.chb.mobile", "彰化銀行"),
    ("兆豐", "com.megabank.mobile", "兆豐銀行"),
    ("合庫", "com.tcb.mobile", "合作金庫"),
    ("土銀", "com.landbank.mobile", "土地銀行"),
    ("臺銀", "com.bot.mobile", "臺灣銀行"),
    ("新光", "com.skbank.mobile", "新光銀行"),
    ("凱基", "com.kgibank.mobile", "凱基銀行"),
    ("渣打", "com.scb.tw", "渣打銀行"),
    ("遠東", "com.feib.bankee", "遠東商銀"),
    ("元大", "com.yuanta.bank", "元大銀行"),
    ("王道", "com.obank.mobile", "王道銀行"),
    ("將來", "com.nextbank.app", "將來銀行"),
    ("連線", "com.linebank.tw", "LINE Bank"),
    ("樂天", "com.rakutenbank.tw", "樂天銀行"),
    ("郵局", "com.post.epay", "中華郵政"),
    ("上海", "com.scsb.mobile", "上海商銀"),
    ("臺企", "com.tbb.mobile", "臺灣企銀"),
]

TW_WALLETS: List[Tuple[str, str]] = [
    ("LINE Pay", "jp.naver.line.android"),
    ("街口", "com.jkos.app"),
    ("悠遊付", "com.easycard.wallet"),
    ("一卡通", "com.ipass.wallet"),
    ("全支付", "com.pxmart.pxpayplus"),
    ("全盈", "com.pluspay.app"),
    ("台灣Pay", "com.fisc.twpay"),
    ("Apple Pay", "com.google.android.gms"),
    ("Google Wallet", "com.google.android.apps.walletnfcrel"),
]

TW_BROKERS: List[Tuple[str, str]] = [
    ("元大投資先生", "com.yuanta.trader"),
    ("永豐大戶投", "com.sinopac.dawhotou"),
    ("國泰證券", "com.cathaysec.app"),
    ("富邦e點通", "com.fubon.etrade"),
    ("凱基隨身e策略", "com.kgi.mobiletrade"),
    ("群益行動贏家", "com.capital.etrade"),
    ("玉山富果", "com.fugle.trade"),
]

INTL_BANKS: List[Tuple[str, str, str, str]] = [
    # (name, pkg_hint, default_currency, lang)
    ("Chase", "com.chase.sig.android", "USD", "en"),
    ("Amex", "com.americanexpress.android", "USD", "en"),
    ("Revolut", "com.revolut.revolut", "EUR", "en"),
    ("Wise", "com.transferwise.android", "GBP", "en"),
    ("Citi", "com.citi.citimobile", "USD", "en"),
    ("DBS", "com.dbs.sg.digibank", "SGD", "en"),
    ("HSBC", "uk.co.hsbc.hsbcukmobilebanking", "GBP", "en"),
    ("Capital One", "com.konylabs.capitalone", "USD", "en"),
    ("CommBank", "com.commbank.netbank", "AUD", "en"),
    ("楽天カード", "jp.co.rakuten.card", "JPY", "ja"),
    ("三井住友カード", "jp.co.smbc.vpass", "JPY", "ja"),
    ("PayPay", "jp.ne.paypay.android.app", "JPY", "ja"),
    ("モバイルSuica", "com.mobilesuica.msb.android", "JPY", "ja"),
    ("三菱UFJ", "jp.co.bk.mufg", "JPY", "ja"),
    ("카카오페이", "com.kakaopay.app", "KRW", "ko"),
    ("토스", "viva.republica.toss", "KRW", "ko"),
    ("신한카드", "com.shinhancard.smartshinhan", "KRW", "ko"),
    ("招商银行", "cmb.pb", "CNY", "zh_cn"),
    ("支付宝", "com.eg.android.AlipayGphone", "CNY", "zh_cn"),
    ("微信支付", "com.tencent.mm", "CNY", "zh_cn"),
]

TW_MERCHANTS: List[str] = [
    "7-ELEVEN", "統一超商", "全家便利商店", "萊爾富", "OK超商",
    "全聯福利中心", "家樂福", "好市多", "大潤發", "寶雅", "屈臣氏", "康是美",
    "星巴克", "路易莎咖啡", "cama cafe", "五十嵐", "清心福全", "可不可熟成紅茶",
    "麥當勞", "肯德基", "摩斯漢堡", "八方雲集", "鼎泰豐", "藏壽司", "壽司郎",
    "石二鍋", "無印良品", "優衣庫", "NET", "迪卡儂", "誠品書店", "墊腳石",
    "蝦皮購物", "momo購物網", "PChome 24h", "博客來", "Coupang酷澎",
    "Uber Eats", "foodpanda", "UBER *TRIP", "台灣大車隊", "yoxi",
    "中油加油站", "台塑石油", "高鐵", "台鐵", "悠遊卡自動加值", "停車大聲公",
    "ECPAY*合成書店", "SP*GOGORO NETWORK", "PAYUNi*餐飲", "LINE*貼圖小舖",
    "NETFLIX.COM", "SPOTIFY", "GOOGLE*CLOUD", "APPLE.COM/BILL", "STEAM",
    "微風南山", "新光三越", "遠東SOGO", "台北101", "漢神巨蛋", "小北百貨",
    "天佑傳統美食赤肉羹", "阿財鍋貼", "梁社漢排骨", "春水堂", "珍煮丹",
    "特力屋", "IKEA宜家家居", "燦坤3C", "順發3C", "PCHOME*STORE",
]

INTL_MERCHANTS: List[str] = [
    "AMAZON.COM", "STARBUCKS", "UBER *EATS", "WHOLE FOODS", "TARGET",
    "APPLE STORE", "NETFLIX.COM", "OPENAI *CHATGPT", "SPOTIFY", "DOORDASH",
    "TRADER JOE'S", "WALMART", "COSTCO WHOLESALE", "DELTA AIR LINES",
    "BOOKING.COM", "AIRBNB", "STEAM GAMES", "GITHUB", "GOOGLE*PLAY",
    "セブン-イレブン", "ファミリーマート", "ローソン", "マツモトキヨシ",
    "ドン・キホーテ", "ユニクロ", "スターバックス", "一蘭", "イオン", "SUICA",
    "スターバックス 渋谷店", "ヨドバシカメラ", "ビックカメラ", "無印良品",
    "스타벅스", "올리브영", "CU", "GS25", "배달의민족", "쿠팡", "다이소",
    "美团外卖", "瑞幸咖啡", "淘宝", "京东商城", "滴滴出行", "盒马鲜生", "麦当劳",
]

TW_STOCKS: List[Tuple[str, str, float, float]] = [
    ("2330", "台積電", 820.0, 1250.0),
    ("2317", "鴻海", 150.0, 260.0),
    ("2454", "聯發科", 1100.0, 1650.0),
    ("2308", "台達電", 320.0, 480.0),
    ("2881", "富邦金", 75.0, 105.0),
    ("2882", "國泰金", 58.0, 82.0),
    ("2891", "中信金", 32.0, 46.0),
    ("0050", "元大台灣50", 160.0, 230.0),
    ("0056", "元大高股息", 34.0, 44.0),
    ("00878", "國泰永續高股息", 20.0, 26.0),
    ("00919", "群益台灣精選高息", 21.0, 28.0),
    ("006208", "富邦台50", 95.0, 135.0),
    ("2603", "長榮", 170.0, 260.0),
    ("3231", "緯創", 95.0, 145.0),
    ("3661", "世芯-KY", 2200.0, 3800.0),
    ("2382", "廣達", 240.0, 350.0),
    ("6669", "緯穎", 1800.0, 2900.0),
    ("2412", "中華電", 120.0, 135.0),
    ("00929", "復華台灣科技優息", 17.0, 22.0),
]

US_STOCKS: List[Tuple[str, str, float, float]] = [
    ("NVDA", "NVIDIA", 95.0, 165.0),
    ("AAPL", "Apple", 190.0, 260.0),
    ("MSFT", "Microsoft", 380.0, 480.0),
    ("TSLA", "Tesla", 180.0, 420.0),
    ("AMZN", "Amazon", 170.0, 240.0),
    ("GOOGL", "Alphabet", 150.0, 210.0),
    ("META", "Meta", 480.0, 680.0),
    ("VOO", "Vanguard S&P 500", 470.0, 580.0),
    ("QQQ", "Invesco QQQ", 440.0, 540.0),
    ("TSM", "TSMC ADR", 150.0, 240.0),
]

JP_STOCKS: List[Tuple[str, str, float, float]] = [
    ("7203", "トヨタ自動車", 2400.0, 3600.0),
    ("6758", "ソニーG", 2800.0, 3900.0),
    ("9984", "ソフトバンクG", 7200.0, 10800.0),
    ("7974", "任天堂", 7800.0, 11500.0),
]

CURRENCY_PREFIX_MAP: dict[str, List[str]] = {
    "TWD": ["NT$", "NT$ ", "TWD ", "NTD ", "新台幣", "新臺幣", "台幣", "臺幣", "$"],
    "USD": ["US$", "USD ", "美金", "美元", "$"],
    "JPY": ["JPY ", "JP¥", "¥", "日圓", "日幣", "￥"],
    "KRW": ["KRW ", "₩", "韓元"],
    "EUR": ["EUR ", "€", "歐元"],
    "HKD": ["HK$", "HKD ", "港幣"],
    "CNY": ["CNY ", "RMB ", "¥", "人民幣"],
    "GBP": ["GBP ", "£", "英鎊"],
    "SGD": ["SGD ", "S$"],
    "AUD": ["AUD ", "A$"],
    "THB": ["THB ", "฿"],
}

# ---------- Text & Span Builder ----------

class SegBuilder:
    """Builds text with exact character-offset spans guaranteed by construction."""

    def __init__(self) -> None:
        self.parts: List[str] = []
        self.spans: List[Tuple[str, int, int, str]] = []
        self.pos: int = 0

    def txt(self, s: str) -> "SegBuilder":
        if s:
            self.parts.append(s)
            self.pos += len(s)
        return self

    def slot(self, label: str, s: str) -> "SegBuilder":
        if s:
            start = self.pos
            self.parts.append(s)
            self.pos += len(s)
            self.spans.append((label, start, self.pos, s))
        return self

    def build(self) -> Tuple[str, List[Tuple[str, int, int, str]]]:
        return "".join(self.parts), self.spans


def normalize_ws(s: str) -> str:
    return re.sub(r"[ \t\r\n]+", " ", s).strip()


def make_sample(
    pkg: str,
    title_builder: Optional[SegBuilder],
    text_builder: SegBuilder,
    intent: str,
) -> dict:
    assert intent in INTENT_LABELS, f"Unknown intent: {intent}"
    pkg_s = pkg.strip()
    title_str, title_spans = title_builder.build() if title_builder else ("", [])
    text_str, text_spans = text_builder.build()

    sep = " | "
    inp_parts: List[str] = [pkg_s, sep, title_str, sep, text_str]
    inp = "".join(inp_parts)

    title_offset = len(pkg_s) + len(sep)
    text_offset = title_offset + len(title_str) + len(sep)

    spans: List[dict] = []
    for lbl, st, ed, val in title_spans:
        assert lbl in SLOT_TYPES, f"Unknown slot: {lbl}"
        spans.append({"label": lbl, "start": st + title_offset, "end": ed + title_offset, "value": val})
    for lbl, st, ed, val in text_spans:
        assert lbl in SLOT_TYPES, f"Unknown slot: {lbl}"
        spans.append({"label": lbl, "start": st + text_offset, "end": ed + text_offset, "value": val})

    spans.sort(key=lambda x: (x["start"], x["end"]))

    # Strict invariants: exact slice match + zero overlap
    prev_end = -1
    for sp in spans:
        assert 0 <= sp["start"] < sp["end"] <= len(inp), f"Out of range span {sp} in {inp!r}"
        assert inp[sp["start"]:sp["end"]] == sp["value"], (
            f"Span mismatch: expected {sp['value']!r}, got {inp[sp['start']:sp['end']]!r} in {inp!r}"
        )
        assert sp["start"] >= prev_end, f"Overlapping span {sp} in {inp!r}"
        prev_end = sp["end"]

    if intent == "IGNORE":
        assert len(spans) == 0, f"IGNORE sample should have empty spans: {inp!r}"

    return {
        "pkg": pkg_s,
        "title": title_str,
        "text": text_str,
        "input": inp,
        "intent": intent,
        "spans": spans,
    }


def fmt_amt(rng: random.Random, cur: str, lo: Optional[int] = None, hi: Optional[int] = None) -> str:
    if cur in ("USD", "EUR", "GBP", "AUD", "SGD", "CNY", "HKD"):
        if rng.random() < 0.72:
            v = round(rng.uniform(lo or 2, hi or 650), 2)
            s = f"{v:,.2f}"
        else:
            v = rng.randint(lo or 5, hi or 1200)
            s = f"{v:,}"
        return s if rng.random() < 0.75 else s.replace(",", "")
    if cur == "KRW":
        v = rng.randint(lo or 1500, hi or 350000)
        v = (v // 100) * 100
        return f"{v:,}" if rng.random() < 0.8 else str(v)
    if cur == "JPY":
        v = rng.randint(lo or 110, hi or 45000)
        return f"{v:,}" if rng.random() < 0.8 else str(v)
    # TWD / THB
    bucket = rng.random()
    if bucket < 0.45:
        v = rng.randint(lo or 15, hi or 350)
    elif bucket < 0.82:
        v = rng.randint(lo or 350, hi or 3500)
    else:
        v = rng.randint(lo or 3500, hi or 65000)
    return f"{v:,}" if rng.random() < 0.75 else str(v)


def fmt_time(rng: random.Random, style: Optional[str] = None) -> str:
    y = rng.choice([2025, 2026])
    roc = y - 1911
    mo = rng.randint(1, 12)
    da = rng.randint(1, 28)
    hh = rng.randint(0, 23)
    mm = rng.randint(0, 59)
    ss = rng.randint(0, 59)
    st = style or rng.choice(["ymd_hms", "ymd_hm", "md_hm", "roc", "ymd_dash"])
    if st == "ymd_hms":
        return f"{y}/{mo:02d}/{da:02d} {hh:02d}:{mm:02d}:{ss:02d}"
    if st == "ymd_hm":
        return f"{y}/{mo:02d}/{da:02d} {hh:02d}:{mm:02d}"
    if st == "md_hm":
        return f"{mo:02d}/{da:02d} {hh:02d}:{mm:02d}"
    if st == "roc":
        return f"{roc}{mo:02d}{da:02d}_{hh:02d}:{mm:02d}"
    return f"{y}-{mo:02d}-{da:02d} {hh:02d}:{mm:02d}"


def rand_last4(rng: random.Random, five: bool = False) -> str:
    if five:
        return "".join(str(rng.randint(0, 9)) for _ in range(5))
    return f"{rng.randint(0, 9999):04d}"


def maybe_money(b: SegBuilder, rng: random.Random, cur: str, amt: str) -> None:
    if rng.random() < 0.15 and cur == "TWD":
        b.slot("AMOUNT", amt).txt("元")
    elif rng.random() < 0.12 and cur == "JPY":
        b.slot("AMOUNT", amt).txt("円")
    elif rng.random() < 0.12 and cur == "KRW":
        b.slot("AMOUNT", amt).txt("원")
    else:
        pref = rng.choice(CURRENCY_PREFIX_MAP[cur])
        b.slot("CURRENCY", pref.strip())
        if pref.endswith(" "):
            b.txt(" ")
        b.slot("AMOUNT", amt)
        if cur == "TWD" and pref in ("NT$", "NT$ ", "新台幣", "新臺幣", "台幣", "臺幣") and rng.random() < 0.55:
            b.txt("元")


def tw_promo_footer(rng: random.Random) -> str:
    return rng.choice([
        "",
        "",
        "",
        "。立即以點數即時折抵，最高可折抵消費金額30%，點擊查看消費明細",
        "。謹慎理財信用至上循環利率5~15%",
        "。本次消費可享1%回饋，詳情請見APP",
        "。實際商店名稱請以信用卡帳單列示為準",
        "，提醒您注意帳務安全",
        "。若有疑問請聯繫客服，謝謝您",
        "（實際入帳金額依商店請款為準）",
    ])


def maybe_balance_distractor(rng: random.Random, cur: str) -> str:
    bal = fmt_amt(rng, cur, lo=12000, hi=380000)
    pref = "NT$" if cur == "TWD" else ("JPY " if cur == "JPY" else "US$")
    return rng.choice([
        f"可用餘額{pref}{bal}",
        f"帳戶餘額 {pref}{bal}",
        f"餘額為{pref}{bal}元",
        f"剩餘可用額度 {pref}{bal}",
    ])


def maybe_truncate(rng: random.Random, s: str) -> str:
    # Simulate Android notification text truncation ~6% of the time
    if rng.random() < 0.06 and len(s) > 4:
        return s[: rng.randint(2, len(s) - 1)]
    return s


# ---------- Positive Template Generators ----------

def gen_tw_card_expense(rng: random.Random) -> dict:
    short, pkg, full = rng.choice(TW_BANKS)
    cur = rng.choices(["TWD", "USD", "JPY", "EUR", "HKD", "KRW"], weights=[78, 8, 7, 3, 2, 2])[0]
    amt = fmt_amt(rng, cur)
    l4 = rand_last4(rng)
    merch = rng.choice(TW_MERCHANTS if cur == "TWD" else (INTL_MERCHANTS + TW_MERCHANTS[:20]))
    t = fmt_time(rng)
    tb = SegBuilder().txt(rng.choice(["刷卡通知", "信用卡消費通知", f"{full}刷卡通知", "消費通知", f"{short}消費提醒", ""]))
    b = SegBuilder()
    style = rng.randint(0, 7)

    if style == 0:
        # Cathay style
        b.txt("金額")
        maybe_money(b, rng, cur, amt)
        b.txt(" 卡號末四碼").slot("CARD4", l4).txt("於 ").slot("TIME", t).txt(" 在").slot("MERCHANT", merch).txt(" 刷卡")
        b.txt(tw_promo_footer(rng))
    elif style == 1:
        # Sinopac style (sometimes ROC date)
        t_roc = fmt_time(rng, "roc" if rng.random() < 0.5 else "md_hm")
        b.txt(f"{short}貴賓您好，末四碼").slot("CARD4", l4).txt("感謝").slot("TIME", t_roc).txt("刷卡")
        maybe_money(b, rng, cur, amt)
        b.txt("，商店名稱:").slot("MERCHANT", merch).txt(tw_promo_footer(rng))
    elif style == 2:
        # CTBC / E.SUN style
        b.txt(f"您的{full}信用卡末四碼").slot("CARD4", l4).txt("於").slot("TIME", t).txt("在").slot("MERCHANT", merch).txt("消費")
        maybe_money(b, rng, cur, amt)
        b.txt(tw_promo_footer(rng))
    elif style == 3:
        # With balance/credit-limit distractor BEFORE real spend
        b.txt(maybe_balance_distractor(rng, cur)).txt("，本次卡號末四碼").slot("CARD4", l4).txt("消費")
        maybe_money(b, rng, cur, amt)
        if rng.random() < 0.8:
            b.txt("，商家：").slot("MERCHANT", merch)
    elif style == 4:
        # Minimalist push alert
        b.txt("您於 ").slot("TIME", t).txt(" 刷卡 ")
        maybe_money(b, rng, cur, amt)
        b.txt(" (末").slot("CARD4", l4).txt(") ").slot("MERCHANT", merch)
    elif style == 5:
        # Truncated merchant or without merchant
        b.txt(f"{full}信用卡授權通知 金額")
        maybe_money(b, rng, cur, amt)
        b.txt(" 卡號").slot("CARD4", l4).txt(" 時間").slot("TIME", t)
        if rng.random() < 0.7:
            b.txt(" 特店：").slot("MERCHANT", maybe_truncate(rng, merch))
    elif style == 6:
        # Debit / Visa debit card
        b.txt("金融卡刷卡消費通知 帳號末四碼").slot("CARD4", l4).txt("於").slot("TIME", t).txt("在").slot("MERCHANT", merch).txt("扣款")
        maybe_money(b, rng, cur, amt)
        if rng.random() < 0.5:
            b.txt("，").txt(maybe_balance_distractor(rng, "TWD"))
    else:
        # Apple Pay / Google Pay pass-through
        wallet = rng.choice(["Apple Pay", "Google Pay", "Samsung Pay"])
        b.txt(f"{short}卡號末四碼").slot("CARD4", l4).txt("使用 ").slot("WALLET", wallet).txt(" 於 ").slot("MERCHANT", merch).txt(" 交易")
        maybe_money(b, rng, cur, amt)
        b.txt(" ").slot("TIME", t)

    return make_sample(pkg, tb, b, "EXPENSE")


def gen_tw_wallet_expense(rng: random.Random) -> dict:
    wallet, pkg = rng.choice(TW_WALLETS[:7])
    cur = rng.choices(["TWD", "JPY", "KRW", "THB"], weights=[86, 8, 3, 3])[0]
    amt = fmt_amt(rng, cur, lo=15, hi=4200)
    merch = rng.choice(TW_MERCHANTS)
    t = fmt_time(rng, "md_hm")
    style = rng.randint(0, 4)

    if style == 0 and wallet == "LINE Pay":
        # Exact English LINE Wallet style
        tb = SegBuilder().txt("LINE錢包")
        b = SegBuilder().slot("WALLET", "LINE Pay").txt(" Purchase ")
        pref = rng.choice(["NT$ ", "NT$", "JPY "])
        cur_tok = "JPY" if pref.startswith("JPY") else "TWD"
        amt = fmt_amt(rng, cur_tok, lo=20, hi=3500)
        b.slot("CURRENCY", pref.strip()).txt(" " if pref.endswith(" ") else "").slot("AMOUNT", amt)
        b.txt("\nPayment complete.\nMerchant: ").slot("MERCHANT", maybe_truncate(rng, merch))
        return make_sample(pkg, tb, b, "EXPENSE")
    elif style == 1:
        tb = SegBuilder().slot("WALLET", wallet).txt("付款完成")
        b = SegBuilder().txt("您已於 ").slot("MERCHANT", merch).txt(" 付款 ")
        maybe_money(b, rng, cur, amt)
        if rng.random() < 0.5:
            b.txt(" (").slot("TIME", t).txt(")")
        return make_sample(pkg, tb, b, "EXPENSE")
    elif style == 2:
        tb = SegBuilder().txt("交易通知")
        b = SegBuilder().txt("使用").slot("WALLET", wallet).txt("於").slot("MERCHANT", merch).txt("消費")
        maybe_money(b, rng, cur, amt)
        if rng.random() < 0.45:
            b.txt("，").txt(maybe_balance_distractor(rng, cur))
        return make_sample(pkg, tb, b, "EXPENSE")
    elif style == 3:
        tb = SegBuilder().txt("扣款成功")
        b = SegBuilder().txt("時間 ").slot("TIME", t).txt(" ").slot("WALLET", wallet).txt("支付 ")
        maybe_money(b, rng, cur, amt)
        b.txt(" 商店：").slot("MERCHANT", merch)
        return make_sample(pkg, tb, b, "EXPENSE")
    else:
        tb = SegBuilder().txt("付款通知")
        b = SegBuilder().txt("您透過").slot("WALLET", wallet).txt("支付給").slot("MERCHANT", merch).txt(" ")
        maybe_money(b, rng, cur, amt)
        b.txt("，交易成功")
        return make_sample(pkg, tb, b, "EXPENSE")


def gen_intl_expense(rng: random.Random) -> dict:
    bank, pkg, cur, lang = rng.choice(INTL_BANKS)
    amt = fmt_amt(rng, cur)
    l4 = rand_last4(rng)
    merch = rng.choice(INTL_MERCHANTS)
    t = fmt_time(rng, "md_hm")

    if lang == "en":
        tb = SegBuilder().txt(rng.choice([f"{bank} Alert", "Purchase Alert", "Card Transaction", "Payment complete"]))
        b = SegBuilder()
        st = rng.randint(0, 3)
        if st == 0:
            b.txt("You spent ")
            maybe_money(b, rng, cur, amt)
            b.txt(" at ").slot("MERCHANT", merch).txt(" on card ending ").slot("CARD4", l4)
        elif st == 1:
            b.txt(f"{bank}: ")
            maybe_money(b, rng, cur, amt)
            b.txt(" charged at ").slot("MERCHANT", merch).txt(" (card *").slot("CARD4", l4).txt(")")
        elif st == 2:
            b.txt("Payment of ")
            maybe_money(b, rng, cur, amt)
            b.txt(" to ").slot("MERCHANT", merch).txt(" completed at ").slot("TIME", t)
        else:
            b.txt("Card *").slot("CARD4", l4).txt(" purchase ")
            maybe_money(b, rng, cur, amt)
            b.txt(" · Merchant: ").slot("MERCHANT", merch)
        return make_sample(pkg, tb, b, "EXPENSE")

    if lang == "ja":
        tb = SegBuilder().txt(rng.choice(["利用速報", "お支払い完了", "カード利用通知"]))
        b = SegBuilder()
        if rng.random() < 0.5:
            b.txt(f"{bank}：").slot("TIME", t).txt(" ").slot("MERCHANT", merch).txt("で")
            maybe_money(b, rng, cur, amt)
            b.txt("のご利用がありました（下4桁").slot("CARD4", l4).txt("）")
        else:
            b.slot("MERCHANT", merch).txt("にて")
            maybe_money(b, rng, cur, amt)
            b.txt("のお支払いが完了しました")
        return make_sample(pkg, tb, b, "EXPENSE")

    if lang == "ko":
        tb = SegBuilder().txt(rng.choice(["결제 완료", "카드 승인 알림", "결제 알림"]))
        b = SegBuilder()
        b.txt(f"[{bank}] ").slot("CARD4", l4).txt(" 승인 ")
        maybe_money(b, rng, cur, amt)
        b.txt(" ").slot("MERCHANT", merch).txt(" ").slot("TIME", t)
        return make_sample(pkg, tb, b, "EXPENSE")

    # Simplified Chinese
    tb = SegBuilder().txt(rng.choice(["消费提醒", "付款成功", "交易通知"]))
    b = SegBuilder()
    b.txt(f"您尾号").slot("CARD4", l4).txt("账户于").slot("TIME", t).txt("在").slot("MERCHANT", merch).txt("消费")
    maybe_money(b, rng, cur, amt)
    if rng.random() < 0.5:
        b.txt("，余额").txt(fmt_amt(rng, cur, lo=5000, hi=90000)).txt("元")
    return make_sample(pkg, tb, b, "EXPENSE")


def gen_income(rng: random.Random) -> dict:
    style = rng.randint(0, 5)
    cur = rng.choices(["TWD", "USD", "JPY", "EUR"], weights=[80, 10, 6, 4])[0]
    amt = fmt_amt(rng, cur, lo=50, hi=95000)
    t = fmt_time(rng)

    if style == 0:
        short, pkg, full = rng.choice(TW_BANKS)
        merch = rng.choice(TW_MERCHANTS)
        tb = SegBuilder().txt(rng.choice(["退款通知", "刷退通知", "退貨入帳"]))
        b = SegBuilder().txt("您於").slot("MERCHANT", merch).txt("的消費已退款 ")
        maybe_money(b, rng, cur, amt)
        if rng.random() < 0.45:
            b.txt("，").txt(maybe_balance_distractor(rng, cur))
        return make_sample(pkg, tb, b, "INCOME")
    elif style == 1:
        short, pkg, full = rng.choice(TW_BANKS)
        tb = SegBuilder().txt(rng.choice(["帳戶入帳通知", "薪資入帳", "入帳通知"]))
        src = rng.choice(["薪資轉帳", "股利發放", "現金回饋入帳", "平台撥款", "退稅入帳", "獎金入帳"])
        b = SegBuilder().txt(f"您的{short}帳戶已入帳（{src}）")
        maybe_money(b, rng, cur, amt)
        b.txt("，時間 ").slot("TIME", t)
        if rng.random() < 0.55:
            b.txt("，").txt(maybe_balance_distractor(rng, cur))
        return make_sample(pkg, tb, b, "INCOME")
    elif style == 2:
        # Cancelled + refund = INCOME
        short, pkg, full = rng.choice(TW_BANKS)
        merch = rng.choice(TW_MERCHANTS)
        tb = SegBuilder().txt("刷退/取消授權")
        b = SegBuilder().txt("卡號末四碼").slot("CARD4", rand_last4(rng)).txt("於").slot("MERCHANT", merch).txt("取消交易並退回原卡 ")
        maybe_money(b, rng, cur, amt)
        return make_sample(pkg, tb, b, "INCOME")
    elif style == 3:
        # LINE Pay English refund
        tb = SegBuilder().txt("LINE錢包")
        b = SegBuilder().slot("WALLET", "LINE Pay").txt(" Refund ")
        b.slot("CURRENCY", "NT$").txt(" ").slot("AMOUNT", fmt_amt(rng, "TWD", lo=30, hi=5000))
        b.txt("\nRefund complete.")
        return make_sample("jp.naver.line.android", tb, b, "INCOME")
    elif style == 4:
        bank, pkg, cur, lang = rng.choice([x for x in INTL_BANKS if x[3] == "en"])
        tb = SegBuilder().txt("Deposit / Refund")
        b = SegBuilder().txt(f"{bank}: ").slot("MERCHANT", rng.choice(["AMAZON.COM", "PAYPAL", "STRIPE", "EMPLOYER PAYROLL"]))
        b.txt(" refunded ")
        maybe_money(b, rng, cur, amt)
        b.txt(" to your account")
        return make_sample(pkg, tb, b, "INCOME")
    else:
        wallet, pkg = rng.choice(TW_WALLETS[:5])
        tb = SegBuilder().txt("收款通知")
        b = SegBuilder().txt("您的").slot("WALLET", wallet).txt("已收到退款或回饋 ")
        maybe_money(b, rng, "TWD", fmt_amt(rng, "TWD", lo=5, hi=1500))
        return make_sample(pkg, tb, b, "INCOME")


def gen_transfer(rng: random.Random, direction: str) -> dict:
    short, pkg, full = rng.choice(TW_BANKS)
    amt = fmt_amt(rng, "TWD", lo=100, hi=85000)
    t = fmt_time(rng)
    tail = rand_last4(rng, five=rng.random() < 0.5)
    other_bank = rng.choice([b[0] for b in TW_BANKS if b[0] != short])

    if direction == "TRANSFER_OUT":
        tb = SegBuilder().txt(rng.choice(["帳戶出帳通知", "轉帳通知", "轉出成功"]))
        b = SegBuilder()
        st = rng.randint(0, 3)
        if st == 0:
            b.txt("您於").slot("TIME", t).txt("電子轉出,金額為")
            maybe_money(b, rng, "TWD", amt)
        elif st == 1:
            b.txt(f"帳號末碼").slot("CARD4", tail).txt(f" 跨行轉出至{other_bank} ")
            maybe_money(b, rng, "TWD", amt)
            if rng.random() < 0.6:
                b.txt("，").txt(maybe_balance_distractor(rng, "TWD"))
        elif st == 2:
            b.txt(f"{full}網銀匯出成功 金額：")
            maybe_money(b, rng, "TWD", amt)
            b.txt(" 時間：").slot("TIME", t)
        else:
            b.txt("您的帳戶已轉出 ")
            maybe_money(b, rng, "TWD", amt)
            b.txt("，手續費 15 元，").txt(maybe_balance_distractor(rng, "TWD"))
        return make_sample(pkg, tb, b, "TRANSFER_OUT")
    else:
        tb = SegBuilder().txt(rng.choice(["帳戶入帳通知", "轉入通知", "入帳提醒"]))
        b = SegBuilder()
        st = rng.randint(0, 3)
        if st == 0:
            b.txt("您於").slot("TIME", t).txt("跨行轉入,金額為")
            maybe_money(b, rng, "TWD", amt)
        elif st == 1:
            b.txt("帳號末碼").slot("CARD4", tail).txt(f" 收到來自{other_bank}轉入 ")
            maybe_money(b, rng, "TWD", amt)
            if rng.random() < 0.6:
                b.txt("，").txt(maybe_balance_distractor(rng, "TWD"))
        elif st == 2:
            b.txt("您的帳戶已轉入 ")
            maybe_money(b, rng, "TWD", amt)
            b.txt("，").txt(maybe_balance_distractor(rng, "TWD"))
        else:
            b.txt(f"{full}匯入通知：").slot("TIME", t).txt(" 匯入金額 ")
            maybe_money(b, rng, "TWD", amt)
        return make_sample(pkg, tb, b, "TRANSFER_IN")


def gen_withdrawal(rng: random.Random) -> dict:
    short, pkg, full = rng.choice(TW_BANKS)
    amt = f"{rng.choice([500, 1000, 2000, 3000, 4000, 5000, 6000, 10000, 15000, 20000]):,}"
    t = fmt_time(rng)
    tail = rand_last4(rng, five=rng.random() < 0.5)
    tb = SegBuilder().txt(rng.choice(["帳戶出帳通知", "ATM提款通知", "提款提醒"]))
    b = SegBuilder()
    st = rng.randint(0, 2)
    if st == 0:
        b.txt("您於").slot("TIME", t).txt(rng.choice(["跨行提款", "ATM提款", "無卡提款"])).txt(",金額為")
        maybe_money(b, rng, "TWD", amt)
    elif st == 1:
        b.txt(f"{full}帳號末碼").slot("CARD4", tail).txt(" 提領現金 ")
        maybe_money(b, rng, "TWD", amt)
        if rng.random() < 0.5:
            b.txt("，").txt(maybe_balance_distractor(rng, "TWD"))
    else:
        b.txt("ATM現金領出 ")
        maybe_money(b, rng, "TWD", amt)
        b.txt(" 時間").slot("TIME", t)
    return make_sample(pkg, tb, b, "WITHDRAWAL")


def gen_topup(rng: random.Random, direction: str) -> dict:
    amt = f"{rng.choice([100, 200, 300, 500, 1000, 1500, 2000, 3000]):,}"
    t = fmt_time(rng)
    if direction == "TOPUP_OUT":
        short, pkg, full = rng.choice(TW_BANKS)
        wallet = rng.choice(["街口", "悠遊付", "一卡通", "全支付", "LINE Pay"])
        tail = rand_last4(rng, five=True)
        tb = SegBuilder().txt(rng.choice(["帳戶出帳通知", "電支扣款通知", "自動儲值扣款"]))
        b = SegBuilder()
        st = rng.randint(0, 2)
        if st == 0:
            b.txt("您於").slot("TIME", t).txt("電支交易,金額為")
            maybe_money(b, rng, "TWD", amt)
        elif st == 1:
            b.txt("【帳戶出帳通知】自動化通路交易 帳號：末五碼").slot("CARD4", tail)
            b.txt(" 交易時間：").slot("TIME", t).txt(" 摘要：電支交易 金額：")
            maybe_money(b, rng, "TWD", amt)
        else:
            b.txt("您連結之帳戶已儲值至").slot("WALLET", wallet).txt("，扣款 ")
            maybe_money(b, rng, "TWD", amt)
        return make_sample(pkg, tb, b, "TOPUP_OUT")
    else:
        wallet, pkg = rng.choice(TW_WALLETS[:6])
        tb = SegBuilder().txt(rng.choice(["系統通知", "自動儲值成功", "加值完成"]))
        b = SegBuilder()
        if rng.random() < 0.6:
            b.txt("因").slot("WALLET", wallet).txt(f"帳戶餘額低於{amt}元，已自動儲值")
            b.slot("AMOUNT", amt).txt("元至您的").slot("WALLET", wallet).txt("帳戶。")
        else:
            b.slot("WALLET", wallet).txt("已完成儲值/加值 ")
            maybe_money(b, rng, "TWD", amt)
            b.txt("，時間 ").slot("TIME", t)
        return make_sample(pkg, tb, b, "TOPUP_IN")


def gen_card_payment(rng: random.Random) -> dict:
    short, pkg, full = rng.choice(TW_BANKS)
    amt = fmt_amt(rng, "TWD", lo=500, hi=95000)
    t = fmt_time(rng)
    tb = SegBuilder().txt(rng.choice(["帳戶出帳通知", "卡費扣繳成功", "繳款入帳通知"]))
    b = SegBuilder()
    st = rng.randint(0, 2)
    if st == 0:
        b.txt("您於").slot("TIME", t).txt("信用卡款自動扣繳,金額為")
        maybe_money(b, rng, "TWD", amt)
    elif st == 1:
        b.txt("您的信用卡本期應繳金額")
        maybe_money(b, rng, "TWD", amt)
        b.txt("已扣繳成功")
    else:
        b.txt(f"{full}信用卡費已自動扣款 ")
        maybe_money(b, rng, "TWD", amt)
        b.txt("，").txt(maybe_balance_distractor(rng, "TWD"))
    return make_sample(pkg, tb, b, "CARD_PAYMENT")


def gen_stock_fill(rng: random.Random, side: str) -> dict:
    broker, pkg = rng.choice(TW_BROKERS)
    market = rng.choices(["TW", "US", "JP"], weights=[72, 22, 6])[0]
    t = fmt_time(rng, "md_hm")
    if market == "TW":
        sym, name, lo, hi = rng.choice(TW_STOCKS)
        price = round(rng.uniform(lo, hi), 2 if lo < 50 else 1)
        price_str = f"{price:,.2f}".rstrip("0").rstrip(".")
        is_odd = rng.random() < 0.42
        shares_str = f"{rng.randint(1, 950)}股" if is_odd else f"{rng.randint(1, 5)}張"
        side_zh = rng.choice(["買進", "現股買進", "零股買進"] if side == "STOCK_BUY" else ["賣出", "現股賣出", "零股賣出"])
        tb = SegBuilder().txt(rng.choice(["成交回報", "委託成交", f"{broker}成交"]))
        b = SegBuilder()
        if rng.random() < 0.55:
            b.txt(f"【成交】{side_zh} ").slot("STOCK_SYM", sym).txt(f" {name} ").slot("STOCK_SHARES", shares_str)
            b.txt(" 成交價 ").slot("STOCK_PRICE", price_str)
        else:
            b.txt(f"{side_zh} ").slot("STOCK_SYM", sym).txt(f" {name} ").slot("STOCK_SHARES", shares_str)
            b.txt(" @").slot("STOCK_PRICE", price_str).txt(" 時間").slot("TIME", t)
        return make_sample(pkg, tb, b, side)
    elif market == "US":
        sym, name, lo, hi = rng.choice(US_STOCKS)
        price_str = f"{rng.uniform(lo, hi):,.2f}"
        shares_str = f"{rng.choice([1, 2, 3, 5, 10, 0.5, 1.5, 2.5])}股"
        side_zh = "美股買進" if side == "STOCK_BUY" else "美股賣出"
        if rng.random() < 0.6:
            tb = SegBuilder().txt("複委託成交回報")
            b = SegBuilder().txt(f"{side_zh} ").slot("STOCK_SYM", sym).txt(" ").slot("STOCK_SHARES", shares_str)
            b.txt(" 成交價 ").slot("CURRENCY", "USD").txt(" ").slot("STOCK_PRICE", price_str)
        else:
            tb = SegBuilder().txt("Order Filled")
            verb = "Bought" if side == "STOCK_BUY" else "Sold"
            b = SegBuilder().txt(f"{verb} ").slot("STOCK_SHARES", f"{rng.randint(1, 20)} shares").txt(" of ")
            b.slot("STOCK_SYM", sym).txt(" @ ").slot("CURRENCY", "$").slot("STOCK_PRICE", price_str)
        return make_sample(pkg, tb, b, side)
    else:
        sym, name, lo, hi = rng.choice(JP_STOCKS)
        price_str = f"{int(rng.uniform(lo, hi)):,}"
        shares_str = f"{rng.choice([10, 50, 100, 200])}株"
        verb = "買付" if side == "STOCK_BUY" else "売付"
        tb = SegBuilder().txt("約定通知")
        b = SegBuilder().txt(f"{verb} ").slot("STOCK_SYM", sym).txt(f" {name} ").slot("STOCK_SHARES", shares_str)
        b.txt(" @").slot("CURRENCY", "¥").slot("STOCK_PRICE", price_str)
        return make_sample("jp.co.rakuten.sec", tb, b, side)


# ---------- Hard Negative Generator (IGNORE) ----------

def gen_ignore(rng: random.Random) -> dict:
    kind = rng.randint(0, 7)
    short, pkg, full = rng.choice(TW_BANKS)
    amt = fmt_amt(rng, "TWD", lo=300, hi=45000)
    otp = f"{rng.randint(100000, 999999)}"
    t = fmt_time(rng)

    if kind == 0:
        # OTP / verification code containing an amount!
        tb = SegBuilder().txt(rng.choice(["簡訊", "動態密碼", "OTP通知", "安全驗證"]))
        b = SegBuilder().txt(rng.choice([
            f"您的交易驗證碼為 {otp}，消費金額 NT${amt}，請勿洩漏給他人。",
            f"{full}一次性密碼：{otp}，本次交易金額新台幣{amt}元，有效時間5分鐘。",
            f"Your verification code is {otp} for a purchase of USD {fmt_amt(rng, 'USD')}.",
            f"認證碼 {otp}：將於{rng.choice(TW_MERCHANTS)}扣款NT${amt}，如非本人請勿輸入。",
        ]))
        return make_sample(pkg, tb, b, "IGNORE")

    if kind == 1:
        # Credit card statement notice (NOT a transaction!)
        min_amt = fmt_amt(rng, "TWD", lo=500, hi=3000)
        mo = rng.randint(1, 12)
        da = rng.randint(1, 28)
        tb = SegBuilder().txt(rng.choice(["電子帳單", "帳單通知", f"{full}帳單"]))
        b = SegBuilder().txt(rng.choice([
            f"您的信用卡本期帳單已產生，本期應繳總金額NT${amt}，最低應繳金額NT${min_amt}，繳款截止日{mo}/{da}",
            f"提醒您本期應繳金額NT${amt}，繳款期限{mo}/{da}，請於期限內繳款",
            f"電子帳單通知：{mo}月份帳單應繳金額 {amt} 元，結帳日 {mo}/05",
            f"Your statement is ready. Total balance due: ${fmt_amt(rng, 'USD')}. Due date {mo}/{da}.",
        ]))
        return make_sample(pkg, tb, b, "IGNORE")

    if kind == 2:
        # Conditional promo / cashback ads / ETF dividend marketing
        wallet, wpkg = rng.choice(TW_WALLETS[:5])
        use_pkg = rng.choice([pkg, wpkg])
        etf, ename, _, _ = rng.choice(TW_STOCKS)
        div = f"{rng.uniform(0.25, 1.85):.2f}"
        tb = SegBuilder().txt(rng.choice([
            "限時優惠", "好康報報", f"📣{etf}本季預估配息{div}元！把握今天最後買進日",
            "回饋活動", "信用卡加碼", "🎉雙12限定優惠",
        ]))
        b = SegBuilder().txt(rng.choice([
            f"即日起至12/31，刷卡消費滿NT${amt}送NT$300，名額有限",
            f"【最後一個月】使用{wallet}不限金額消費，筆筆最高享23%回饋(最高可賺1,000元)→",
            f"單筆滿 1,000 元贈送 100 元折價券，輸入優惠碼 SAVE100 現折，點此了解更多",
            f"掌握本次配息時程與高股息選股特色，連續配發{div}元，一次看懂{etf}",
            f"新戶申辦享最高NT${amt}刷卡金回饋，立即登錄！",
        ]))
        return make_sample(use_pkg, tb, b, "IGNORE")

    if kind == 3:
        # Failed / declined / unfilled stock orders
        sym, name, lo, _ = rng.choice(TW_STOCKS)
        broker, bpkg = rng.choice(TW_BROKERS)
        if rng.random() < 0.45:
            tb = SegBuilder().txt("委託回報")
            b = SegBuilder().txt(rng.choice([
                f"買進 {sym} {name} 1張 委託成功 未成交",
                f"賣出 {sym} 500股 限價{int(lo)} 委託取消",
                f"Order placed: Buy 10 shares AAPL (pending execution)",
            ]))
            return make_sample(bpkg, tb, b, "IGNORE")
        tb = SegBuilder().txt(rng.choice(["交易失敗", "授權失敗", "LINE錢包"]))
        b = SegBuilder().txt(rng.choice([
            f"您的信用卡末四碼{rand_last4(rng)}消費NT${amt}交易失敗，餘額或額度不足。",
            f"LINE Pay Purchase NT$ {fmt_amt(rng, 'TWD', lo=20, hi=900)}\nPayment failed.",
            f"付款未成功：本次扣款NT${amt}已拒絕，請改用其他卡片。",
            f"Your card transaction of USD {fmt_amt(rng, 'USD')} was declined.",
        ]))
        return make_sample(pkg, tb, b, "IGNORE")

    if kind == 4:
        # Security / login / device binding / card inquiry
        tb = SegBuilder().txt(rng.choice(["安全提醒", "系統通知", "登入通知", "裝置綁定"]))
        b = SegBuilder().txt(rng.choice([
            f"您於{t}完成信用卡片資訊查詢，若有疑問請聯繫客服，謝謝您。",
            f"【裝置綁定】您於{t}新增新裝置綁定，請確認是否本人操作",
            f"您已於{t}成功登入{full}網路銀行（IP: 203.69.x.x）",
            f"We noticed a new sign-in to your account from Android device.",
        ]))
        return make_sample(pkg, tb, b, "IGNORE")

    if kind == 5:
        # LINE / chat messages talking about money (critical false-positive guard!)
        friend = rng.choice(["小明", "阿華", "媽媽", "室友", "Kevin", "Yuki", "陳先生", "王小美"])
        tb = SegBuilder().txt(friend)
        b = SegBuilder().txt(rng.choice([
            f"你昨天欠我 {amt} 元記得轉帳給我喔",
            f"明天聚餐大概一人 {rng.randint(250, 900)} 塊，到時候再平分",
            f"我剛已經把 {amt} 轉過去了 你查收一下",
            f"Hey I paid ${rng.randint(15, 120)} for dinner, can you Venmo me later?",
            f"這個月的房租好像要繳 {amt} 元，下週一前匯款",
            f"那件外套只要 {amt} 元耶，好便宜",
        ]))
        return make_sample(rng.choice(["jp.naver.line.android", "com.instagram.android", "com.facebook.orca"]), tb, b, "IGNORE")

    if kind == 6:
        # General non-financial app alerts
        pkg2, title2, text2 = rng.choice([
            ("com.google.android.apps.weather", "天氣提醒", "今日台北氣溫 22~28 度，午後有局部短暫陣雨"),
            ("com.shopee.tw", "貨態通知", "您的包裹已配達門市，請於7日內取件"),
            ("com.google.android.calendar", "行事曆提醒", "14:00 產品週會（會議室 B）"),
            ("com.nytimes.android", "Breaking News", "Tech stocks rally 2% ahead of quarterly earnings"),
            ("com.uber.eats", "訂單狀態", "外送員已取餐，預計 18 分鐘後送達"),
            ("com.android.mms", "取貨簡訊", "您於全家超商有待領取包裹，末三碼 482"),
        ])
        return make_sample(pkg2, SegBuilder().txt(title2), SegBuilder().txt(text2), "IGNORE")

    # Japanese/Korean promo or statement
    tb = SegBuilder().txt(rng.choice(["キャンペーン", "ご請求額確定", "이벤트 안내"]))
    b = SegBuilder().txt(rng.choice([
        f"今月のご請求予定金額は{fmt_amt(rng, 'JPY')}円です。お支払日をご確認ください。",
        f"期間中エントリーで最大5,000ポイント還元！詳しくはこちら。",
        f"이번 달 결제 예정 금액은 {fmt_amt(rng, 'KRW')}원 입니다.",
    ]))
    return make_sample("jp.co.rakuten.card", tb, b, "IGNORE")


# ---------- Gold Holdout Eval Set (mirrors RealNotificationTest + NotificationParserTest + Edge Cases) ----------

def build_gold_eval() -> List[dict]:
    items: List[dict] = []

    # 1. Cathay card spend (RealNotificationTest.cathayCardSpend)
    items.append(make_sample(
        "com.cathaybk.cube",
        SegBuilder().txt("刷卡通知"),
        SegBuilder().txt("金額").slot("CURRENCY", "NT$").slot("AMOUNT", "229").txt("元 卡號末四碼").slot("CARD4", "1234")
        .txt("於 ").slot("TIME", "2026/01/26 16:22").txt(" 在").slot("MERCHANT", "合成商店")
        .txt(" 刷卡。立即以點數即時折抵，最高可折抵消費金額30%，點擊查看消費明細"),
        "EXPENSE",
    ))

    # 2. Sinopac LINE Pay (RealNotificationTest.sinopacLinePay)
    items.append(make_sample(
        "com.sinopac.dawho",
        None,
        SegBuilder().txt("永豐貴賓您好，末四碼").slot("CARD4", "1234").txt("感謝").slot("TIME", "01/28 13:24")
        .txt("刷卡").slot("CURRENCY", "台幣").slot("AMOUNT", "27").txt("元，商店名稱:").slot("MERCHANT", "LINE Pay")
        .txt("，實際商店名稱請以信用卡帳單列示為準。謹慎理財信用至上循環利率5~15%"),
        "EXPENSE",
    ))

    # 3. Sinopac ROC date (RealNotificationTest.sinopacRocDate)
    items.append(make_sample(
        "com.sinopac.dawho",
        None,
        SegBuilder().txt("永豐信用卡末四碼").slot("CARD4", "1234").txt("刷卡通知").slot("TIME", "1150106_21:44")
        .txt("金額").slot("CURRENCY", "台幣").slot("AMOUNT", "40").txt("元，商店名稱:").slot("MERCHANT", "數位服務")
        .txt("，實際商店名稱請以信用卡帳單列示為準"),
        "EXPENSE",
    ))

    # 4. Cathay e-payment top-up (RealNotificationTest.cathayEPaymentTopUp)
    items.append(make_sample(
        "com.cathaybk.cube",
        SegBuilder().txt("帳戶出帳通知"),
        SegBuilder().txt("您於").slot("TIME", "2026/01/20 12:31:57").txt("電支交易,金額為")
        .slot("CURRENCY", "NT$").slot("AMOUNT", "100").txt("元"),
        "TOPUP_OUT",
    ))

    # 5. JKO auto top-up (RealNotificationTest.jkoAutoTopUp)
    items.append(make_sample(
        "com.jkos.app",
        SegBuilder().txt("系統通知"),
        SegBuilder().txt("因").slot("WALLET", "街口").txt("帳戶餘額低於100元，已自動儲值")
        .slot("AMOUNT", "100").txt("元至您的").slot("WALLET", "街口").txt("帳戶。"),
        "TOPUP_IN",
    ))

    # 6. Withdrawal (RealNotificationTest.withdrawal)
    items.append(make_sample(
        "com.cathaybk.cube",
        SegBuilder().txt("帳戶出帳通知"),
        SegBuilder().txt("您於").slot("TIME", "2026/01/25 20:52:48").txt("跨行提款,金額為")
        .slot("CURRENCY", "NT$").slot("AMOUNT", "1,000").txt("元"),
        "WITHDRAWAL",
    ))

    # 7. Transfer In / Out
    items.append(make_sample(
        "com.cathaybk.cube",
        SegBuilder().txt("帳戶入帳通知"),
        SegBuilder().txt("您於").slot("TIME", "2026/01/28 05:06:52").txt("跨行轉入,金額為")
        .slot("CURRENCY", "NT$").slot("AMOUNT", "12,000").txt("元"),
        "TRANSFER_IN",
    ))
    items.append(make_sample(
        "com.cathaybk.cube",
        SegBuilder().txt("帳戶出帳通知"),
        SegBuilder().txt("您於").slot("TIME", "2026/01/20 09:30:30").txt("電子轉出,金額為")
        .slot("CURRENCY", "NT$").slot("AMOUNT", "25,200").txt("元"),
        "TRANSFER_OUT",
    ))

    # 8. Card autopay
    items.append(make_sample(
        "com.cathaybk.cube",
        SegBuilder().txt("帳戶出帳通知"),
        SegBuilder().txt("您於").slot("TIME", "2026/01/20 08:01:02").txt("信用卡款自動扣繳,金額為")
        .slot("CURRENCY", "NT$").slot("AMOUNT", "6,146").txt("元"),
        "CARD_PAYMENT",
    ))

    # 9. LINE Pay English purchase / truncated / refund / failed
    items.append(make_sample(
        "jp.naver.line.android",
        SegBuilder().txt("LINE錢包"),
        SegBuilder().slot("WALLET", "LINE Pay").txt(" Purchase ").slot("CURRENCY", "NT$").txt(" ").slot("AMOUNT", "25")
        .txt("\nPayment complete.\nMerchant: ").slot("MERCHANT", "合成商店"),
        "EXPENSE",
    ))
    items.append(make_sample(
        "jp.naver.line.android",
        SegBuilder().txt("LINE錢包"),
        SegBuilder().slot("WALLET", "LINE Pay").txt(" Refund ").slot("CURRENCY", "NT$").txt(" ").slot("AMOUNT", "120")
        .txt("\nRefund complete."),
        "INCOME",
    ))
    items.append(make_sample(
        "jp.naver.line.android",
        SegBuilder().txt("LINE錢包"),
        SegBuilder().txt("LINE Pay Purchase NT$ 25\nPayment failed."),
        "IGNORE",
    ))

    # 10. Balance distractor (NotificationParserTest.skipsBalanceAmount)
    items.append(make_sample(
        "com.ctbc.homebank",
        SegBuilder().txt("扣款通知"),
        SegBuilder().txt("可用餘額 NT$5,000，本次扣款 ").slot("CURRENCY", "NT$").slot("AMOUNT", "499"),
        "EXPENSE",
    ))

    # 11. Foreign currency USD (NotificationParserTest.foreignCurrency)
    items.append(make_sample(
        "com.ctbc.homebank",
        SegBuilder().txt("消費通知"),
        SegBuilder().txt("末四碼").slot("CARD4", "9999").txt("於").slot("MERCHANT", "NETFLIX.COM")
        .txt("消費").slot("CURRENCY", "USD").txt(" ").slot("AMOUNT", "15.49"),
        "EXPENSE",
    ))

    # 12. Refunds & Income
    items.append(make_sample(
        "com.esunbank.wallet",
        SegBuilder().txt("退款通知"),
        SegBuilder().txt("您於").slot("MERCHANT", "蝦皮購物").txt("的消費已退款 ")
        .slot("CURRENCY", "NT$").slot("AMOUNT", "299"),
        "INCOME",
    ))

    # 13. Stock Buy & Sell & Unfilled
    items.append(make_sample(
        "com.yuanta.trader",
        SegBuilder().txt("成交回報"),
        SegBuilder().txt("買進 ").slot("STOCK_SYM", "2330").txt(" 台積電 ").slot("STOCK_SHARES", "2張")
        .txt(" 成交價 ").slot("STOCK_PRICE", "1,050"),
        "STOCK_BUY",
    ))
    items.append(make_sample(
        "com.yuanta.trader",
        SegBuilder().txt("委託成交"),
        SegBuilder().txt("【成交】現股賣出 ").slot("STOCK_SYM", "0050").txt(" 元大台灣50 ")
        .slot("STOCK_SHARES", "150股").txt(" @").slot("STOCK_PRICE", "185.5"),
        "STOCK_SELL",
    ))
    items.append(make_sample(
        "com.yuanta.trader",
        SegBuilder().txt("委託回報"),
        SegBuilder().txt("買進 2330 1張 未成交"),
        "IGNORE",
    ))

    # 14. Hard Negatives (OTP, Statements, Promos, ETF ads, Device binding, Chat, Weather)
    hard_ignores = [
        ("com.android.mms", "簡訊", "您的交易驗證碼為 123456，消費金額 NT$1,000"),
        ("com.cathaybk.cube", "國泰世華", "您的信用卡本期帳單已產生，本期應繳總金額NT$12,438，最低應繳金額NT$1,244，繳款截止日12/18"),
        ("com.cathaybk.cube", "國泰世華", "即日起至12/31，刷卡消費滿NT$3,000送NT$300，名額有限"),
        ("com.easycard.wallet", "悠遊付", "【金門23%回饋，最後一個月】11月最後機會！在金門使用悠遊付不限金額消費，筆筆最高享23%回饋(最高可賺1,000元)"),
        ("com.cathaysec.app", "📣00878本季預估配息1.25元！把握今天最後買進日", "掌握本次配息時程與ESG高股息選股特色，一次看懂00878"),
        ("com.cathaybk.cube", "", "銀行通知：您於2026/01/29 01:28:59完成信用卡片資訊查詢，若有疑問請聯繫客服，謝謝您。"),
        ("com.cathaybk.cube", "", "【裝置綁定】您於2026/01/28 19:57:57新增新裝置綁定，請確認是否本人操作"),
        ("jp.naver.line.android", "小明", "你昨天欠我 350 元記得轉帳給我"),
        ("com.google.android.apps.weather", "天氣", "今日氣溫 25 度"),
    ]
    for pkg, title, text in hard_ignores:
        items.append(make_sample(pkg, SegBuilder().txt(title) if title else None, SegBuilder().txt(text), "IGNORE"))

    # 15. Unseen international / tricky real-world cases
    items.append(make_sample(
        "com.monzo.android",
        SegBuilder().txt("Spending Alert"),
        SegBuilder().txt("You paid ").slot("CURRENCY", "£").slot("AMOUNT", "14.50").txt(" at ").slot("MERCHANT", "Pret A Manger"),
        "EXPENSE",
    ))
    items.append(make_sample(
        "jp.co.smbc.vpass",
        SegBuilder().txt("ご利用通知"),
        SegBuilder().txt("カード下4桁").slot("CARD4", "7788").txt(" ").slot("MERCHANT", "セブン-イレブン")
        .txt("で").slot("AMOUNT", "680").txt("円のご利用"),
        "EXPENSE",
    ))
    items.append(make_sample(
        "com.robinhood.android",
        SegBuilder().txt("Order Filled"),
        SegBuilder().txt("Bought ").slot("STOCK_SHARES", "3 shares").txt(" of ").slot("STOCK_SYM", "NVDA")
        .txt(" @ ").slot("CURRENCY", "$").slot("STOCK_PRICE", "134.25"),
        "STOCK_BUY",
    ))
    items.append(make_sample(
        "com.ctbc.homebank",
        SegBuilder().txt("刷卡通知"),
        SegBuilder().txt("您的卡片末四碼").slot("CARD4", "1234").txt("於").slot("TIME", "12/14 19:02")
        .txt("刷卡消費").slot("CURRENCY", "NT$").slot("AMOUNT", "500").txt("，本次消費可享回饋，詳情請見APP"),
        "EXPENSE",
    ))
    return items


# ---------- Dataset Mixer ----------

def generate_one(rng: random.Random) -> dict:
    generators: Sequence[Tuple[float, Callable[[random.Random], dict]]] = [
        (0.28, gen_tw_card_expense),
        (0.11, gen_tw_wallet_expense),
        (0.09, gen_intl_expense),
        (0.07, gen_income),
        (0.04, lambda r: gen_transfer(r, "TRANSFER_OUT")),
        (0.04, lambda r: gen_transfer(r, "TRANSFER_IN")),
        (0.03, gen_withdrawal),
        (0.03, lambda r: gen_topup(r, "TOPUP_OUT")),
        (0.02, lambda r: gen_topup(r, "TOPUP_IN")),
        (0.03, gen_card_payment),
        (0.03, lambda r: gen_stock_fill(r, "STOCK_BUY")),
        (0.03, lambda r: gen_stock_fill(r, "STOCK_SELL")),
        (0.20, gen_ignore),
    ]
    # Reweight slightly so IGNORE is ~28-30% of dataset for low false-positive rate
    weights = [0.24, 0.10, 0.08, 0.07, 0.04, 0.04, 0.03, 0.03, 0.02, 0.03, 0.02, 0.02, 0.28]
    assert len(weights) == len(generators)
    fn = rng.choices([g[1] for g in generators], weights=weights, k=1)[0]
    return fn(rng)


def write_jsonl(path: Path, rows: List[dict]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8") as f:
        for r in rows:
            f.write(json.dumps(r, ensure_ascii=False) + "\n")


def summarize(name: str, rows: List[dict]) -> None:
    intents = Counter(r["intent"] for r in rows)
    slots = Counter(s["label"] for r in rows for s in r["spans"])
    print(f"[{name}] total={len(rows)}")
    print("  intents:", dict(sorted(intents.items(), key=lambda x: -x[1])))
    print("  slots  :", dict(sorted(slots.items(), key=lambda x: -x[1])))


def main() -> None:
    ap = argparse.ArgumentParser(description="Generate Ledgerly edge notification dataset.")
    ap.add_argument("--out", type=str, default="data", help="Output directory")
    ap.add_argument("--n-train", type=int, default=28000, help="Number of training samples")
    ap.add_argument("--n-val", type=int, default=3500, help="Number of validation samples")
    ap.add_argument("--seed", type=int, default=42, help="Random seed")
    args = ap.parse_args()

    out_dir = Path(args.out)
    rng = random.Random(args.seed)

    train_rows = [generate_one(rng) for _ in range(args.n_train)]
    val_rows = [generate_one(rng) for _ in range(args.n_val)]
    gold_rows = build_gold_eval()

    write_jsonl(out_dir / "train.jsonl", train_rows)
    write_jsonl(out_dir / "val.jsonl", val_rows)
    write_jsonl(out_dir / "gold_eval.jsonl", gold_rows)

    summarize("train", train_rows)
    summarize("val", val_rows)
    summarize("gold_eval", gold_rows)
    print(f"Wrote dataset to: {out_dir.resolve()}")


if __name__ == "__main__":
    main()
