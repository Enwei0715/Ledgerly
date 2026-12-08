package com.enwei.moneymanager.core

import kotlinx.serialization.Serializable
import java.text.Normalizer

/** 商家字典的一筆：[keys] 任一命中即套用，[name] 為顯示名稱，[type] 為 [CategoryTypes] 的類型代碼。 */
@Serializable
data class MerchantEntry(val keys: List<String>, val name: String? = null, val type: String)

object MerchantDict {
    /**
     * 最長的命中關鍵字勝出；比對規則與內建關鍵字相同（[CategorySuggester.canonical]、英文整字、單字排除詞）。
     * 純數字的關鍵字（例如 711）只是店名裡剛好含有的數字（「家樂福 0711店」）時算弱命中：
     * 只用於分類、不用於改名（回傳的 name 為 null），而且輸給任何一個強命中；強弱相同才比關鍵字長度。
     */
    fun lookup(entries: List<MerchantEntry>, merchant: String): MerchantEntry? {
        if (merchant.isBlank() || CategoryGuesser.isGenericMerchant(merchant)) return null
        val key = CategorySuggester.canonical(merchant)
        val raw = Normalizer.normalize(merchant, Normalizer.Form.NFKC).lowercase()
        var best: MerchantEntry? = null
        var bestWeak = true
        var bestLen = 0
        for (e in entries) for (k in e.keys) {
            if (!CategorySuggester.keywordHit(k, key, raw)) continue
            val ck = CategorySuggester.canonical(k)
            val weak = ck.isNotEmpty() && ck.all { it.isDigit() } && key != ck
            if (best == null || (bestWeak && !weak) || (weak == bestWeak && k.length > bestLen)) {
                best = e
                bestWeak = weak
                bestLen = k.length
            }
        }
        return if (best != null && bestWeak && best.name != null) best.copy(name = null) else best
    }
}

/** 新交易的店名：使用者改過的名字（原始店名或字典名稱的對照）優先，其次字典名稱，最後原始店名。 */
object MerchantNaming {
    data class Choice(val name: String?, val skipAiRename: Boolean)

    fun choose(raw: String?, aliases: Map<String, String>, dictName: String?): Choice {
        raw?.let { aliases[it] }?.let { return Choice(it, true) }
        if (dictName != null) return Choice(aliases[dictName] ?: dictName, true)
        return Choice(raw, false)
    }
}
