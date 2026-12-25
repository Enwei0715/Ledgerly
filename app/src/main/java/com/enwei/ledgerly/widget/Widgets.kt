package com.enwei.ledgerly.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.R
import com.enwei.ledgerly.core.Money
import com.enwei.ledgerly.core.Periods
import com.enwei.ledgerly.data.AccountType
import com.enwei.ledgerly.data.TxnStatus
import com.enwei.ledgerly.data.TxnType
import com.enwei.ledgerly.data.toLocalDate
import com.enwei.ledgerly.ui.MainActivity
import com.enwei.ledgerly.ui.theme.LedgerlyThemePalette
import com.enwei.ledgerly.ui.theme.darkSchemeForPalette
import com.enwei.ledgerly.ui.theme.lightSchemeForPalette
import com.enwei.ledgerly.ui.tr
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.reflect.KClass

/** 所有桌面小工具共用：深淺色、透明度、開啟 App 指定頁面、資料變動時全部更新。 */
object Widgets {
    private val all: List<KClass<out AppWidgetProvider>> = listOf(
        QuickWidget::class, RecentWidget::class, TodayWidget::class,
    )

    private suspend fun build(cls: KClass<out AppWidgetProvider>, c: Context): RemoteViews? = when (cls) {
        QuickWidget::class -> QuickWidget.build(c)
        RecentWidget::class -> RecentWidget.build(c)
        TodayWidget::class -> TodayWidget.build(c)
        else -> null
    }

    /** 資料變動後更新所有已放到桌面的小工具。 */
    fun refreshAll(context: Context) {
        SummaryWidget.refresh(context)
        val m = AppWidgetManager.getInstance(context)
        all.forEach { cls ->
            val ids = m.getAppWidgetIds(ComponentName(context, cls.java))
            if (ids.isNotEmpty()) LedgerlyApp.instance.appScope.launch {
                ids.forEach { id -> runCatching { build(cls, context)?.let { m.updateAppWidget(id, fit(context, m, id, cls, it)) } } }
            }
        }
    }

    fun open(context: Context, code: Int, route: String): PendingIntent = PendingIntent.getActivity(
        context, code,
        Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_ROUTE, route)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** 小工具預設跟著 App 的深淺色；在小工具設定頁可以單獨指定淺色或深色。 */
    fun dark(context: Context): Boolean = when (LedgerlyApp.repo.settings.value.widgetLook.takeIf { it != 0 } ?: LedgerlyApp.repo.settings.value.themeMode) {
        1 -> false
        2 -> true
        else -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    private fun activeScheme(context: Context): androidx.compose.material3.ColorScheme {
        val preset = LedgerlyThemePalette.fromKey(LedgerlyApp.repo.settings.value.themePreset)
        return if (dark(context)) darkSchemeForPalette(preset) else lightSchemeForPalette(preset)
    }

    /** 背景、主要文字與次要文字顏色。 */
    fun style(context: Context, v: RemoteViews, primaryIds: List<Int>, secondaryIds: List<Int>, tintIcon: Boolean = true) {
        val d = dark(context)
        // 標題列的小圖示跟著次要文字顏色（深色模式變淺）
        if (tintIcon) v.setInt(R.id.w_icon, "setColorFilter", secondary(context))
        v.setInt(R.id.widget_bg, "setColorFilter", bg(context))
        v.setInt(R.id.widget_bg, "setImageAlpha", WidgetPrefs.alpha * 255 / 100)
        primaryIds.forEach { v.setTextColor(it, primary(context)) }
        secondaryIds.forEach { v.setTextColor(it, secondary(context)) }
    }

    /**
     * 依小工具實際大小調整：字級跟著大小等比例放大縮小（有上下限），太矮時收起次要的那一行、清單只放得下的列數。
     * 原本字級固定：縮小時字被截掉，放大時只是留白。
     */
    class Fit(val baseW: Float, val baseH: Float, val sizes: Map<Int, Float>, val hideShort: List<Int> = emptyList(), val shortH: Float = 0f,
              val listHeader: Float = 0f, val rowH: Float = 0f)

    private fun specOf(cls: KClass<out AppWidgetProvider>): Fit? = when (cls) {
        QuickWidget::class -> Fit(70f, 70f, mapOf(R.id.w_title to 12f), hideShort = listOf(R.id.w_title), shortH = 56f)
        RecentWidget::class -> Fit(230f, 200f, mapOf(R.id.w_title to 13f, R.id.w_sub to 11f) + (rowName + rowAmount).associateWith { 13f },
            listHeader = 64f, rowH = 38f)
        else -> null
    }

    /** 小工具目前的大小（dp）：直向時寬取 minWidth、高取 maxHeight */
    fun sizeOf(m: AppWidgetManager, id: Int): Pair<Float, Float>? {
        val o = m.getAppWidgetOptions(id) ?: return null
        val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        return if (w > 0 && h > 0) w.toFloat() to h.toFloat() else null
    }

    fun fit(context: Context, m: AppWidgetManager, id: Int, cls: KClass<out AppWidgetProvider>, v: RemoteViews): RemoteViews {
        // 多尺寸版面（Android 12 起的記一筆）由桌面自己挑，不能再改
        if (cls == QuickWidget::class && android.os.Build.VERSION.SDK_INT >= 31) return v
        val spec = specOf(cls) ?: return v
        val (w, h) = sizeOf(m, id) ?: return v
        val k = minOf(w / spec.baseW, h / spec.baseH).coerceIn(0.8f, 1.25f)
        spec.sizes.forEach { (vid, sp) -> v.setTextViewTextSize(vid, android.util.TypedValue.COMPLEX_UNIT_SP, sp * k) }
        if (spec.shortH > 0 && h < spec.shortH) spec.hideShort.forEach { v.setViewVisibility(it, android.view.View.GONE) }
        // 清單：只顯示放得下的列數（原本固定 5 列，矮的時候最後幾列被截一半）
        if (spec.rowH > 0) {
            val fitRows = ((h - spec.listHeader * k) / (spec.rowH * k)).toInt().coerceIn(1, rows.size)
            rows.forEachIndexed { i, r -> if (i >= fitRows) v.setViewVisibility(r, android.view.View.GONE) }
        }
        return v
    }

    fun money(minor: Long, currency: String) = if (WidgetPrefs.hide) "••••" else Money.withSymbol(minor, currency)
    fun full(minor: Long) = if (WidgetPrefs.hide) "••••" else Money.full(minor)

    // 主題配色：自動對齊 App 的 ThemePreset 與深淺模式
    fun bg(c: Context) = activeScheme(c).surfaceContainer.toArgb()
    fun primary(c: Context) = activeScheme(c).onSurface.toArgb()
    fun secondary(c: Context) = activeScheme(c).onSurfaceVariant.toArgb()
    fun accent(c: Context) = activeScheme(c).tertiaryContainer.toArgb()
    fun themePrimary(c: Context) = activeScheme(c).primary.toArgb()

    private fun lum(c: Int): Float {
        fun ch(v: Int): Float { val x = v / 255f; return if (x <= 0.03928f) x / 12.92f else Math.pow(((x + 0.055f) / 1.055f).toDouble(), 2.4).toFloat() }
        return 0.2126f * ch((c shr 16) and 0xFF) + 0.7152f * ch((c shr 8) and 0xFF) + 0.0722f * ch(c and 0xFF)
    }
    /** 對比度（WCAG）：圖表色塊和背景要拉開，才不會融進背景 */
    fun contrast(a: Int, b: Int): Float { val la = lum(a); val lb = lum(b); return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f) }

    /** 圖表配色：主題色放第一個（若和背景太接近就不用），其餘用高彩度色，全部排除跟背景太像的顏色 */
    fun chartPalette(c: Context, base: IntArray): IntArray {
        val bg = bg(c)
        // 主題色若是白、灰這類沒有色彩的顏色就不用（深色主題的 primary 常是近白色，放進圓餅圖會像一塊空白）
        fun chroma(col: Int): Boolean { val hsv = FloatArray(3); android.graphics.Color.colorToHSV(col, hsv); return hsv[1] >= 0.3f && hsv[2] >= 0.35f }
        val first = themePrimary(c).takeIf { contrast(it, bg) >= 2.2f && chroma(it) }
        return (listOfNotNull(first) + base.toList()).filter { contrast(it, bg) >= 1.8f && chroma(it) }.distinct().ifEmpty { base.toList() }.toIntArray()
    }

    /** 進度條跟著主題色（Android 12 起才能從小工具改色） */
    fun tintProgress(c: Context, v: RemoteViews, id: Int) {
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            val col = chartPalette(c, intArrayOf(0xFFE5B13A.toInt()))[0]
            v.setColorStateList(id, "setProgressTintList", android.content.res.ColorStateList.valueOf(col))
            v.setColorStateList(id, "setProgressBackgroundTintList", android.content.res.ColorStateList.valueOf(secondary(c) and 0x00FFFFFF or 0x33000000))
        }
    }
    private fun amounts(c: Context) = com.enwei.ledgerly.core.Vault.amountColors(LedgerlyApp.repo.settings.value.colorMode, dark(c))
    fun income(c: Context) = amounts(c).first.toInt()
    fun expense(c: Context) = amounts(c).second.toInt()
    fun transfer(c: Context) = amounts(c).third.toInt()
    const val UP = 0xFFE53935.toInt()
    const val DOWN = 0xFF2E9E4F.toInt()

    val rowName = listOf(R.id.w_n1, R.id.w_n2, R.id.w_n3, R.id.w_n4, R.id.w_n5)
    val rowAmount = listOf(R.id.w_a1, R.id.w_a2, R.id.w_a3, R.id.w_a4, R.id.w_a5)
    val rows = listOf(R.id.w_row1, R.id.w_row2, R.id.w_row3, R.id.w_row4, R.id.w_row5)
    val rowSub = listOf(R.id.w_s1, R.id.w_s2, R.id.w_s3, R.id.w_s4, R.id.w_s5)
    val rowChip = listOf(R.id.w_c1, R.id.w_c2, R.id.w_c3, R.id.w_c4, R.id.w_c5)

    suspend fun monthTxns(): Triple<List<com.enwei.ledgerly.data.TxnEntity>, LocalDate, LocalDate> {
        val s = LedgerlyApp.repo.settings.value
        val (start, end) = Periods.month(Periods.monthOf(LocalDate.now(), s.monthStartDay), s.monthStartDay)
        val txns = LedgerlyApp.repo.allTxns().filter {
            val d = it.date.toLocalDate()
            it.status == TxnStatus.CONFIRMED && !d.isBefore(start) && !d.isAfter(end) && it.accountId?.toString() !in s.statsExcluded
        }
        return Triple(txns, start, end)
    }
}

/** 共用：onUpdate 時在背景產生畫面。 */
abstract class BaseWidget : AppWidgetProvider() {
    abstract suspend fun render(context: Context): RemoteViews
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        LedgerlyApp.instance.appScope.launch {
            try { ids.forEach { id -> runCatching { manager.updateAppWidget(id, Widgets.fit(context, manager, id, this@BaseWidget::class, render(context))) } } }
            finally { pending.finish() }
        }
    }

    /** 使用者在桌面縮放小工具：依新的大小重畫 */
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: android.os.Bundle) {
        onUpdate(context, manager, intArrayOf(id))
    }
}

/** 記一筆：小的時候是一顆主題色的 ＋，拉寬後變成支出／收入／轉帳三顆按鈕。 */
class QuickWidget : BaseWidget() {
    override suspend fun render(context: Context) = build(context)
    companion object {
        private val types = listOf("EXPENSE", "INCOME", "TRANSFER")

        private fun small(context: Context): RemoteViews = RemoteViews(context.packageName, R.layout.widget_quick).apply {
            setTextViewText(R.id.w_title, tr(listOf("記一筆", "記收入", "記轉帳")[WidgetPrefs.quickType]))
            Widgets.style(context, this, emptyList(), listOf(R.id.w_title), tintIcon = false)
            val accent = Widgets.chartPalette(context, intArrayOf(Widgets.expense(context)))[0]
            setInt(R.id.w_badge, "setColorFilter", accent)
            setInt(R.id.w_icon, "setColorFilter", 0xFFFFFFFF.toInt())
            setOnClickPendingIntent(R.id.w_root, Widgets.open(context, 101, "txn/0?type=" + types[WidgetPrefs.quickType]))
        }

        private val qIds = listOf(R.id.w_q1, R.id.w_q2, R.id.w_q3)
        private fun cols(context: Context) = listOf(Widgets.expense(context), Widgets.income(context), Widgets.transfer(context))

        /** 一排三顆（寬扁）或直排三顆（方形）：文字按鈕 */
        private fun pills(context: Context, layout: Int): RemoteViews = RemoteViews(context.packageName, layout).apply {
            Widgets.style(context, this, emptyList(), emptyList(), tintIcon = false)
            if (layout == R.layout.widget_quick_tall) {
                setTextViewText(R.id.w_title, tr("記一筆"))
                setTextColor(R.id.w_title, Widgets.themePrimary(context))
            }
            val labels = listOf("－ ${tr("支出")}", "＋ ${tr("收入")}", "⇄ ${tr("轉帳")}")
            val c = cols(context)
            qIds.forEachIndexed { i, vid ->
                setTextViewText(vid, labels[i]); setTextColor(vid, c[i])
                setOnClickPendingIntent(vid, Widgets.open(context, 111 + i, "txn/0?type=" + types[i]))
            }
        }

        /** 大尺寸：三張卡片，彩色圓章 + 文字 */
        private fun large(context: Context): RemoteViews = RemoteViews(context.packageName, R.layout.widget_quick_large).apply {
            Widgets.style(context, this, listOf(R.id.w_n1, R.id.w_n2, R.id.w_n3), emptyList(), tintIcon = false)
            val c = cols(context)
            listOf(R.id.w_n1, R.id.w_n2, R.id.w_n3).forEachIndexed { i, id -> setTextViewText(id, tr(listOf("支出", "收入", "轉帳")[i])) }
            listOf(R.id.w_c1, R.id.w_c2, R.id.w_c3).forEachIndexed { i, id -> setInt(id, "setColorFilter", c[i]) }
            qIds.forEachIndexed { i, vid -> setOnClickPendingIntent(vid, Widgets.open(context, 121 + i, "txn/0?type=" + types[i])) }
        }

        suspend fun build(context: Context): RemoteViews =
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                // 桌面依實際大小挑版面：1 格用 ＋；寬扁一排三顆；方形直排三顆；大的用三張卡片——不會出現中間一大片空白
                RemoteViews(mapOf(
                    android.util.SizeF(40f, 40f) to small(context),
                    android.util.SizeF(170f, 40f) to pills(context, R.layout.widget_quick_wide),
                    android.util.SizeF(110f, 130f) to pills(context, R.layout.widget_quick_tall),
                    android.util.SizeF(240f, 110f) to large(context),
                ))
            } else small(context)
    }
}

/** 4×3：最近 5 筆交易與本月總預算進度。 */
class RecentWidget : BaseWidget() {
    override suspend fun render(context: Context) = build(context)
    companion object {
        suspend fun build(context: Context): RemoteViews {
            val repo = LedgerlyApp.repo
            val fx = repo.fx.first()
            val s = repo.settings.value
            val cats = repo.categories.first().associateBy { it.id }
            val accs = repo.accounts.first().associateBy { it.id }
            val recent = repo.allTxns().filter { it.status == TxnStatus.CONFIRMED && it.date <= System.currentTimeMillis() }
                .sortedByDescending { it.date }.take(5)
            val (month, _, _) = Widgets.monthTxns()
            val exp = month.filter { it.type == TxnType.EXPENSE }.sumOf { fx.convert(it.amount, it.currency) }
            val budget = s.budgets[0L] ?: 0L
            return RemoteViews(context.packageName, R.layout.widget_recent).apply {
                setTextViewText(R.id.w_title, tr("最近交易"))
                Widgets.style(context, this, Widgets.rowName, listOf(R.id.w_sub, R.id.w_total) + Widgets.rowSub)
                // 標題用主題色，和 App 一致
                setTextColor(R.id.w_title, Widgets.chartPalette(context, intArrayOf(Widgets.primary(context)))[0])
                setTextViewText(R.id.w_total, "${tr("本月支出")} ${Widgets.money(exp, s.baseCurrency)}")
                Widgets.rows.forEachIndexed { i, row ->
                    val t = recent.getOrNull(i)
                    setViewVisibility(row, if (t == null) android.view.View.GONE else android.view.View.VISIBLE)
                    if (t != null) {
                        val d = t.date.toLocalDate()
                        val label = com.enwei.ledgerly.data.TxnLabels.merchantOf(t)
                            ?: if (t.type == TxnType.TRANSFER) tr("轉帳") else t.categoryId?.let { cats[it]?.name }?.let(::tr) ?: tr("未分類")
                        val catName = t.categoryId?.let { cats[it]?.name }?.let(::tr)
                        setTextViewText(Widgets.rowName[i], label)
                        // 第二行：日期 · 分類 · 帳戶
                        setTextViewText(Widgets.rowSub[i], listOfNotNull("${d.monthValue}/${d.dayOfMonth}", catName?.takeIf { it != label }, accs[t.accountId]?.name).joinToString(" · "))
                        // 左邊圓章：分類的第一個字，顏色跟著收支類型
                        val typeCol = when (t.type) { TxnType.EXPENSE -> Widgets.expense(context); TxnType.INCOME -> Widgets.income(context); else -> Widgets.transfer(context) }
                        setTextViewText(Widgets.rowChip[i], (if (t.type == TxnType.TRANSFER) "⇄" else (catName ?: label).take(1)))
                        setTextColor(Widgets.rowChip[i], typeCol)
                        val sign = when (t.type) { TxnType.EXPENSE -> "-"; TxnType.INCOME -> "+"; else -> "" }
                        setTextViewText(Widgets.rowAmount[i], sign + Widgets.money(t.amount, t.currency))
                        setTextColor(Widgets.rowAmount[i], when (t.type) { TxnType.EXPENSE -> Widgets.expense(context); TxnType.INCOME -> Widgets.income(context); else -> Widgets.transfer(context) })
                    }
                }
                if (budget > 0) {
                    val pct = (exp * 100 / budget).toInt()
                    setTextViewText(R.id.w_sub, "${tr("總預算")} ${Widgets.money(exp, s.baseCurrency)} / ${Widgets.money(budget, s.baseCurrency)}（$pct%）")
                    setProgressBar(R.id.w_progress, 100, pct.coerceIn(0, 100), false)
                    Widgets.tintProgress(context, this, R.id.w_progress)
                    setViewVisibility(R.id.w_progress, android.view.View.VISIBLE)
                } else {
                    setViewVisibility(R.id.w_sub, android.view.View.GONE)
                    setViewVisibility(R.id.w_progress, android.view.View.GONE)
                }
                setOnClickPendingIntent(R.id.w_root, Widgets.open(context, 105, WidgetPrefs.tapRoute))
            }
        }
    }
}


/** 今日支出：今天花了多少、幾筆，有設預算時再顯示今天約還能花多少。 */
class TodayWidget : BaseWidget() {
    override suspend fun render(context: Context) = build(context)
    companion object {
        suspend fun build(context: Context): RemoteViews {
            val repo = LedgerlyApp.repo
            val fx = repo.fx.first()
            val s = repo.settings.value
            val today = LocalDate.now()
            val (month, _, end) = Widgets.monthTxns()
            val todayExp = month.filter { it.type == TxnType.EXPENSE && it.date.toLocalDate() == today }
            val spent = todayExp.sumOf { fx.convert(it.amount, it.currency) }
            val monthExp = month.filter { it.type == TxnType.EXPENSE }.sumOf { fx.convert(it.amount, it.currency) }
            val budget = s.budgets[0L] ?: 0L
            return RemoteViews(context.packageName, R.layout.widget_today).apply {
                Widgets.style(context, this, listOf(R.id.w_total), listOf(R.id.w_sub, R.id.w_extra))
                setTextViewText(R.id.w_title, tr("今日支出"))
                setTextColor(R.id.w_title, Widgets.chartPalette(context, intArrayOf(Widgets.primary(context)))[0])
                setTextViewText(R.id.w_total, Widgets.money(spent, s.baseCurrency))
                setTextViewText(R.id.w_sub, if (todayExp.isEmpty()) tr("今天還沒有支出") else "${today.monthValue}/${today.dayOfMonth} · " + com.enwei.ledgerly.ui.bi("${todayExp.size} 筆", if (todayExp.size == 1) "1 entry" else "${todayExp.size} entries"))
                if (budget > 0) {
                    // 本月剩下的預算平均分到剩下的天數（含今天）
                    val daysLeft = (java.time.temporal.ChronoUnit.DAYS.between(today, end) + 1).coerceAtLeast(1)
                    val perDay = (budget - monthExp + spent).coerceAtLeast(0) / daysLeft
                    val left = perDay - spent
                    setTextViewText(R.id.w_extra, if (left >= 0) "${tr("今天約還能花")} ${Widgets.money(left, s.baseCurrency)}" else "${tr("今天已超出")} ${Widgets.money(-left, s.baseCurrency)}")
                    setTextColor(R.id.w_extra, if (left >= 0) Widgets.secondary(context) else Widgets.expense(context))
                    val pct = if (perDay > 0) (spent * 100 / perDay).toInt() else 100
                    setProgressBar(R.id.w_progress, 100, pct.coerceIn(0, 100), false)
                    Widgets.tintProgress(context, this, R.id.w_progress)
                    setViewVisibility(R.id.w_extra, android.view.View.VISIBLE)
                    setViewVisibility(R.id.w_progress, android.view.View.VISIBLE)
                } else {
                    setViewVisibility(R.id.w_extra, android.view.View.GONE)
                    setViewVisibility(R.id.w_progress, android.view.View.GONE)
                }
                setOnClickPendingIntent(R.id.w_root, Widgets.open(context, 107, WidgetPrefs.tapRoute))
            }
        }
    }
}

/** 桌面小工具的共用設定（在 App 的「設定 › 桌面小工具」修改，所有小工具一起套用） */
object WidgetPrefs {
    private val p get() = LedgerlyApp.instance.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
    /** 隱藏金額：桌面上只顯示 ••••（旁人看不到餘額與支出） */
    var hide: Boolean get() = p.getBoolean("hide", false); set(v) = p.edit().putBoolean("hide", v).apply()
    /** 背景不透明度 % */
    var alpha: Int get() = p.getInt("alpha", 92); set(v) = p.edit().putInt("alpha", v).apply()
    /** 點今日支出、最近交易：0＝打開帳本，1＝直接記一筆 */
    var tap: Int get() = p.getInt("tap", 0); set(v) = p.edit().putInt("tap", v).apply()
    /** 記一筆小工具：0 支出、1 收入、2 轉帳 */
    var quickType: Int get() = p.getInt("quickType", 0); set(v) = p.edit().putInt("quickType", v).apply()
    /** 支出小工具的期間：0 今天、1 本週、2 本月 */
    var period: Int get() = p.getInt("period", 0); set(v) = p.edit().putInt("period", v).apply()
    /** 帳戶餘額小工具：0 依金額大小、1 依帳戶順序 */
    var accountOrder: Int get() = p.getInt("accountOrder", 0); set(v) = p.edit().putInt("accountOrder", v).apply()
    val tapRoute get() = if (tap == 1) "txn/0?type=EXPENSE" else "txns"
}
