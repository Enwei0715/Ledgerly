package com.enwei.ledgerly.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * 英文介面：介面文字以繁體中文撰寫，英文模式時在顯示前查表翻譯（assets/i18n_en.tsv）。
 * 先找完整句子；找不到時逐詞替換，但只替換前後不接中文字的詞，避免把使用者自己取的名稱（帳戶、分類）翻成一半。
 */
object I18n {
    /** 0 跟隨系統、1 繁體中文、2 English */
    var english by mutableStateOf(false)
        private set

    private var exact: Map<String, String> = emptyMap()
    private var keys: List<String> = emptyList()
    private val cache = ConcurrentHashMap<String, String>()

    fun init(context: Context, language: Int) {
        // 中文介面不用翻譯表：只有切到英文時才讀取（啟動時少解析 18 萬字的檔案）
        if (exact.isEmpty() && isEnglish(language)) runCatching {
            val map = LinkedHashMap<String, String>()
            fun read(name: String) = context.assets.open(name).bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    val i = line.indexOf('\t')
                    if (i > 0) map[unescape(line.substring(0, i))] = unescape(line.substring(i + 1))
                }
            }
            read("i18n_en.tsv")
            // 只有 GitHub 版的功能，文字另外放（src/github/assets）
            if (com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT) read("i18n_en_notif.tsv")
            exact = map
            keys = map.keys.sortedByDescending { it.length }
        }
        english = isEnglish(language)
        cache.clear()
    }

    fun isEnglish(language: Int): Boolean = when (language) {
        1, 4 -> false
        2, 3, 5, 6, 7, 8, 9, 10 -> true
        else -> Locale.getDefault().language == "en"
    }

    private fun unescape(s: String) = s.replace("\\n", "\n").replace("\\t", "\t").replace("\\\\", "\\")

    private fun isCjk(c: Char) = c in '一'..'鿿'

    val isEnglishNow: Boolean get() = english

    fun tr(s: String): String {
        if (!english || s.isEmpty() || s.none(::isCjk)) return s
        return cache.getOrPut(s) { translate(s) }
    }

    private val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val yearMonth = Regex("(\\d{4})\\s*年\\s*(\\d{1,2})\\s*月")
    private val monthOnly = Regex("(?<![\\d年])(\\d{1,2})\\s*月(?![\\u4e00-\\u9fff])")
    private val yearOnly = Regex("(\\d{4})\\s*年(?![\\u4e00-\\u9fff])")
    private val everyMonthDay = Regex("每月\\s*(\\d{1,2})\\s*日")

    private fun month(n: String) = n.toIntOrNull()?.takeIf { it in 1..12 }?.let { months[it - 1] } ?: n

    private fun translate(src: String): String {
        exact[src]?.let { return it }
        // 前後有空白（例如「本期 」「收入 」）：去掉空白查表，再把空白加回去
        val trimmed = src.trim()
        if (trimmed != src && trimmed.isNotEmpty()) exact[trimmed]?.let { return src.substringBefore(trimmed) + it + src.substringAfterLast(trimmed) }
        // 日期格式：2026年10月 → Oct 2026、10月 → Oct、每月 5 日 → Day 5 of month
        var s = src.replace(yearMonth) { "${month(it.groupValues[2])} ${it.groupValues[1]}" }
            .replace(everyMonthDay) { "Day ${it.groupValues[1]} of month" }
            .replace(monthOnly) { month(it.groupValues[1]) }
            .replace(yearOnly) { it.groupValues[1] }
        for (k in keys) {
            var from = 0
            while (true) {
                val i = s.indexOf(k, from)
                if (i < 0) break
                val before = s.getOrNull(i - 1)
                val after = s.getOrNull(i + k.length)
                val okStart = !isCjk(k.first()) || before == null || !isCjk(before)
                val okEnd = !isCjk(k.last()) || after == null || !isCjk(after)
                if (okStart && okEnd) {
                    val v = exact.getValue(k)
                    s = s.substring(0, i) + v + s.substring(i + k.length)
                    from = i + v.length
                } else from = i + k.length
            }
        }
        // 全形標點：整句已沒有中文時才換成英文標點
        if (s.none(::isCjk)) {
            s = s.replace("，", ", ").replace("：", ": ").replace("（", " (").replace("）", ")").replace("、", ", ")
                .replace("。", ". ").replace("「", "\"").replace("」", "\"").replace("；", "; ").replace("　", " ")
                .replace("  ", " ").trim()
        }
        return s
    }
}

/**
 * App 語言（Android 13 起為「個別應用程式語言」）：連帶讓桌面上的 App 名稱在「帳理」與「Ledgerly」之間切換。
 */
fun applyAppLocale(context: Context, language: Int) {
    if (android.os.Build.VERSION.SDK_INT < 33) return
    val lm = context.getSystemService(android.app.LocaleManager::class.java) ?: return
    val desired = when (language) {
        1 -> android.os.LocaleList.forLanguageTags("zh-TW")
        4 -> android.os.LocaleList.forLanguageTags("zh-CN")
        2 -> android.os.LocaleList.forLanguageTags("en")
        3 -> android.os.LocaleList.forLanguageTags("ja")
        5 -> android.os.LocaleList.forLanguageTags("ko")
        6 -> android.os.LocaleList.forLanguageTags("es")
        7 -> android.os.LocaleList.forLanguageTags("fr")
        8 -> android.os.LocaleList.forLanguageTags("de")
        9 -> android.os.LocaleList.forLanguageTags("th")
        10 -> android.os.LocaleList.forLanguageTags("vi")
        else -> android.os.LocaleList.getEmptyLocaleList()
    }
    if (lm.applicationLocales != desired) runCatching { lm.applicationLocales = desired }
}

/** 非 Compose 的地方（通知、小工具）使用。 */
fun tr(s: String): String = I18n.tr(s)

/** 句子裡夾著名字或數字時用這個：兩種語言各寫一整句，不靠逐詞翻譯。 */
fun bi(zh: String, en: String): String = if (I18n.isEnglishNow) en else zh
