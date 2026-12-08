package com.enwei.moneymanager.core

import kotlinx.serialization.Serializable
import java.text.Normalizer

/** 商家字典的一筆：[keys] 任一命中即套用，[name] 為顯示名稱，[type] 為 [CategoryTypes] 的類型代碼。 */
@Serializable
data class MerchantEntry(val keys: List<String>, val name: String? = null, val type: String)

object MerchantDict {
    /** 最長的命中關鍵字勝出；比對規則與內建關鍵字相同（[CategorySuggester.canonical]、英文整字、單字排除詞）。 */
    fun lookup(entries: List<MerchantEntry>, merchant: String): MerchantEntry? {
        if (merchant.isBlank() || CategoryGuesser.isGenericMerchant(merchant)) return null
        val key = CategorySuggester.canonical(merchant)
        val raw = Normalizer.normalize(merchant, Normalizer.Form.NFKC).lowercase()
        var best: MerchantEntry? = null
        var bestLen = 0
        for (e in entries) for (k in e.keys) {
            if (k.length > bestLen && CategorySuggester.keywordHit(k, key, raw)) {
                best = e
                bestLen = k.length
            }
        }
        return best
    }
}
