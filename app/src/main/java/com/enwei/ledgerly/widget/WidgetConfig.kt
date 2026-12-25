package com.enwei.ledgerly.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.ambientGlassCanvas
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.LedgerlyThemePalette
import com.enwei.ledgerly.ui.tr

/**
 * 桌面摘要小工具的自訂設定（每個小工具各自一份，只存在這支手機）。
 * [metric] 主要指標：0 支出、1 預算剩餘、2 收入、3 淨收入；
 * [period] 期間：0 本月、1 本週、2 今天；
 * [buttons] 下方快捷按鈕（[BUTTONS] 索引）；[alpha] 背景不透明度（%）；
 * [showPie] 顯示分類圓餅圖；[showBreakdown] 顯示收支/淨額摘要列。
 */
data class WidgetCfg(
    val metric: Int = 0,
    val period: Int = 0,
    val buttons: List<Int> = listOf(0, 1, 2),
    val alpha: Int = 92,
    val showPie: Boolean = true,
    val showBreakdown: Boolean = true,
)

object WidgetConfig {
    /** 快捷按鈕：顯示文字、要打開的畫面（{cash} 換成現金帳戶 id）、文字顏色 */
    data class Btn(val label: String, val route: String, val color: Int)
    val BUTTONS = listOf(
        Btn("－ 支出", "txn/0?type=EXPENSE", 0xFFF26D6D.toInt()),
        Btn("＋ 收入", "txn/0?type=INCOME", 0xFFE5B13A.toInt()),
        Btn("⇄ 轉帳", "txn/0?type=TRANSFER", 0xFF8C8C8C.toInt()),
        Btn("－ 記支出", "txn/0?type=EXPENSE", 0xFFF26D6D.toInt()),
        Btn("待確認", "pending", 0xFFC9913F.toInt()),
        Btn("統計", "stats", 0xFF8C8C8C.toInt()),
    )
    // Display order keeps 0=支出, 2=收入, 3=淨收入, 1=預算剩餘 while preserving legacy IDs
    val METRIC_IDS = listOf(0, 2, 3, 1)
    val METRICS = mapOf(
        0 to "支出",
        2 to "收入",
        3 to "淨收入",
        1 to "預算剩餘",
    )
    val PERIODS = listOf("本月", "本週", "今天")
    val ALPHAS = listOf(100, 92, 75, 55)

    private fun prefs(c: Context) = c.getSharedPreferences("widget_cfg", Context.MODE_PRIVATE)

    fun load(c: Context, id: Int): WidgetCfg {
        val raw = prefs(c).getString("w$id", null) ?: return WidgetCfg()
        val f = raw.split('|')
        return runCatching {
            WidgetCfg(
                metric = f[0].toInt(),
                period = f[1].toInt(),
                buttons = f[2].split(',').mapNotNull { it.toIntOrNull() }.filter { it in BUTTONS.indices }.take(3),
                alpha = f[3].toInt(),
                showPie = f.getOrNull(4)?.toBooleanStrictOrNull() ?: true,
                showBreakdown = f.getOrNull(5)?.toBooleanStrictOrNull() ?: true,
            )
        }.getOrDefault(WidgetCfg())
    }

    fun save(c: Context, id: Int, cfg: WidgetCfg) = prefs(c).edit().putString(
        "w$id",
        "${cfg.metric}|${cfg.period}|${cfg.buttons.joinToString(",")}|${cfg.alpha}|${cfg.showPie}|${cfg.showBreakdown}",
    ).apply()

    fun remove(c: Context, id: Int) = prefs(c).edit().remove("w$id").apply()
}

/** 放上桌面時（或長按小工具「設定」）出現的主題化自訂頁 */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val id = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        val start = WidgetConfig.load(this, id)
        setContent {
            val s = com.enwei.ledgerly.LedgerlyApp.repo.settings.value
            val isDark = com.enwei.ledgerly.ui.isDarkTheme(s.themeMode)
            val palette = LedgerlyThemePalette.fromKey(s.themePreset)
            val appLocale = if (com.enwei.ledgerly.ui.I18n.isEnglish(s.language)) AppLocale.EN_TWD else AppLocale.ZH_TW_TWD
            LedgerlyTheme(darkTheme = isDark, palette = palette, locale = appLocale, fontStyle = s.fontStyle) {
                ConfigPage(start, onCancel = { finish() }) { cfg ->
                    WidgetConfig.save(this, id, cfg)
                    SummaryWidget.refresh(this)
                    Widgets.refreshAll(this)
                    setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                    finish()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConfigPage(start: WidgetCfg, onCancel: () -> Unit, onSave: (WidgetCfg) -> Unit) {
    var cfg by remember { mutableStateOf(start) }
    val colors = MaterialTheme.colorScheme
    val ext = com.enwei.ledgerly.ui.theme.LedgerlyTheme.colors
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
    val onAccent = if (ext.isDark) ext.brandForest else Color.White

    @Composable
    fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
        Surface(
            shape = CircleShape,
            color = if (on) accent else colors.surfaceContainerHigh.copy(alpha = if (ext.isDark) 0.65f else 0.85f),
            border = if (on) null else BorderStroke(0.65.dp, Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.56f)),
            modifier = Modifier
                .padding(end = 8.dp, bottom = 8.dp)
                .clickable(onClick = onClick),
        ) {
            Text(
                text = tr(label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                color = if (on) onAccent else colors.onSurface,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            )
        }
    }

    @Composable
    fun Section(title: String) {
        Text(
            text = tr(title),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
        )
    }

    var look by remember { mutableStateOf(com.enwei.ledgerly.LedgerlyApp.repo.settings.value.widgetLook) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .ambientGlassCanvas(ext.isDark),
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp)) {
                Text(tr("自訂桌面小工具"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Text(tr("調整後按「套用」，桌面上的這個小工具會馬上更新"), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FrostedGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 8.dp)) {
                        Section("顯示的數字")
                        FlowRow {
                            WidgetConfig.METRIC_IDS.forEach { metricId ->
                                val lbl = WidgetConfig.METRICS[metricId] ?: return@forEach
                                Chip(lbl, cfg.metric == metricId) {
                                    cfg = cfg.copy(metric = metricId, period = if (metricId == 1) 0 else cfg.period)
                                }
                            }
                        }
                        if (cfg.metric != 1) {
                            Section("統計期間")
                            FlowRow {
                                WidgetConfig.PERIODS.forEachIndexed { i, l ->
                                    Chip(l, cfg.period == i) { cfg = cfg.copy(period = i) }
                                }
                            }
                        }
                        Section("內容")
                        FlowRow {
                            Chip("分類圓餅圖", cfg.showPie) { cfg = cfg.copy(showPie = !cfg.showPie) }
                            Chip("收支明細列", cfg.showBreakdown) { cfg = cfg.copy(showBreakdown = !cfg.showBreakdown) }
                        }
                    }
                }

                FrostedGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 8.dp)) {
                        Section("快捷按鈕（最多 3 個，依點選順序排列）")
                        FlowRow {
                            // 「－ 記支出」和「－ 支出」重複，不再列出（舊設定仍可讀）
                            WidgetConfig.BUTTONS.forEachIndexed { i, b ->
                                if (i == 3 && 3 !in cfg.buttons) return@forEachIndexed
                                val pos = cfg.buttons.indexOf(i)
                                Chip(if (pos >= 0) "${pos + 1}  ${b.label}" else b.label, pos >= 0) {
                                    cfg = cfg.copy(buttons = if (pos >= 0) cfg.buttons - i else (cfg.buttons + i).takeLast(3))
                                }
                            }
                        }
                    }
                }

                FrostedGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 8.dp)) {
                        Section("外觀（所有小工具）")
                        FlowRow {
                            listOf("跟著 App", "淺色", "深色").forEachIndexed { i, l ->
                                Chip(l, look == i) {
                                    look = i
                                    com.enwei.ledgerly.LedgerlyApp.repo.settings.update { it.copy(widgetLook = i) }
                                }
                            }
                        }
                        Section("背景不透明度")
                        FlowRow {
                            WidgetConfig.ALPHAS.forEach { a -> Chip("$a%", cfg.alpha == a) { cfg = cfg.copy(alpha = a) } }
                        }
                    }
                }
            }
            // 底部固定兩顆一樣高的按鈕：取消有外框，不會像一段文字
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                androidx.compose.material3.OutlinedButton(
                    onClick = onCancel,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text(tr("取消"), color = colors.onSurface)
                }
                Button(
                    onClick = { onSave(cfg) },
                    enabled = cfg.buttons.isNotEmpty(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text(tr("套用"), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
