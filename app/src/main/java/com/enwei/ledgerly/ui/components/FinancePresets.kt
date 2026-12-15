package com.enwei.ledgerly.ui.components

/**
 * 常見金融機構的預設值（參考值，實際以各家公告為準；選了只是自動帶入，使用者都可以再改）。
 */
data class BrokerPreset(val name: String, val discount: Double, val minFee: Double, val oddMinFee: Double)

val BROKER_PRESETS = listOf(
    BrokerPreset("永豐金", 0.28, 20.0, 1.0),
    BrokerPreset("國泰", 0.28, 20.0, 1.0),
    BrokerPreset("富邦", 0.6, 20.0, 1.0),
    BrokerPreset("元大", 0.6, 20.0, 1.0),
    BrokerPreset("凱基", 0.6, 20.0, 1.0),
    BrokerPreset("群益", 0.6, 20.0, 1.0),
    BrokerPreset("無折扣", 1.0, 20.0, 1.0),
)

/** 信用卡發卡銀行：點了帶入名稱 */
val CARD_ISSUERS = listOf("國泰世華", "中國信託", "台新", "玉山", "富邦", "永豐", "聯邦", "第一", "滙豐", "星展")

/** 多數銀行的繳款截止日約在結帳日後 15 天左右 */
fun suggestedDueDay(statementDay: Int): Int = ((statementDay - 1 + 15) % 28) + 1

fun brokerLabel(b: BrokerPreset): String =
    b.name + if (b.discount >= 0.999) "" else " ${String.format("%.1f", b.discount * 10).removeSuffix(".0")}折"

/** 手續費折數的顯示文字：0.28 → 2.8 折，1.0 → 無折扣。 */
fun discountLabel(d: Double): String =
    if (d >= 0.999) "無折扣" else (d * 10).let { v -> if (v == kotlin.math.floor(v)) "${v.toInt()} 折" else String.format(java.util.Locale.US, "%.1f 折", v) }
