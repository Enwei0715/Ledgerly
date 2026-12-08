package com.enwei.moneymanager.core

import kotlinx.serialization.Serializable
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

/**
 * 開發者撰寫的通知樣板規則：一條規則一個具名群組正規表示式。
 * 群組：amount（必要）、currency、merchant、last4。
 */
@Serializable
data class NotifyRule(
    val id: String,
    /** 空＝任何 App */
    val pkgs: List<String> = emptyList(),
    val pattern: String,
    /** "EXPENSE" | "INCOME" */
    val type: String,
    /** ParsedKind 名稱 */
    val kind: String = "NORMAL",
    val samples: List<NotifySample> = emptyList(),
)

@Serializable
data class NotifySample(
    val title: String? = null,
    val text: String,
    val amountMinor: Long,
    val currency: String = "TWD",
    val merchant: String? = null,
    val last4: String? = null,
)

object NotifyRules {
    const val MAX_CHARS = 600

    /** 編譯結果快取（id + pattern）；編譯失敗存 null，之後直接略過 */
    private val cache = ConcurrentHashMap<String, Optional>()
    private class Optional(val pattern: Pattern?)

    private fun compiled(rule: NotifyRule): Pattern? =
        cache.getOrPut(rule.id + "\u0000" + rule.pattern) {
            Optional(try { Pattern.compile(rule.pattern) } catch (_: PatternSyntaxException) { null })
        }.pattern

    private fun group(m: java.util.regex.Matcher, name: String): String? =
        try { m.group(name)?.trim()?.takeIf { it.isNotEmpty() } } catch (_: IllegalArgumentException) { null }

    fun parse(
        rules: List<NotifyRule>, pkg: String, title: String?, text: String?, now: LocalDateTime = LocalDateTime.now(),
    ): ParsedTransaction? {
        val full = NotificationParser.clean(listOfNotNull(title, text).joinToString(" ").replace('\n', ' '))
        if (full.isBlank() || NotificationParser.shouldIgnore(full) || NotificationParser.isPromo(full)) return null
        val head = full.take(MAX_CHARS)
        for (rule in rules) {
            if (rule.pkgs.isNotEmpty() && pkg !in rule.pkgs) continue
            val type = runCatching { ParsedType.valueOf(rule.type) }.getOrNull() ?: continue
            val kind = runCatching { ParsedKind.valueOf(rule.kind) }.getOrNull() ?: continue
            val pattern = compiled(rule) ?: continue
            val m = pattern.matcher(head)
            if (!m.find()) continue
            val amountText = group(m, "amount") ?: continue
            val (amount, currency) = NotificationParser.findAmount((group(m, "currency") ?: "NT$") + amountText) ?: continue
            if (amount <= 0) continue
            return ParsedTransaction(
                type = type,
                amountMinor = amount,
                currency = currency,
                merchant = group(m, "merchant"),
                cardLast4 = group(m, "last4"),
                kind = kind,
                occurredAt = NotificationParser.findDateTime(full, now),
            )
        }
        return null
    }
}
