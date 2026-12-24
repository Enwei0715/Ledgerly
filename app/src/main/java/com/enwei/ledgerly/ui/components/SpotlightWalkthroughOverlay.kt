package com.enwei.ledgerly.ui.components

import androidx.activity.compose.BackHandler
import android.os.Build
import android.view.RoundedCorner
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class GestureGuideKind {
    NONE,
    SWIPE_UP,
    HOLD_SLIDE,
    PINCH,
    PULL_DOWN,
    TAP,
}

/** 導覽進度：放在導覽元件外層保存，元件被重建也不會回到第 1 步。 */
class WalkthroughProgress {
    var step by mutableIntStateOf(0)
    var done by mutableStateOf(false)
    internal var targeted = -1
    internal var baselineFor = -1
    internal var enter = IntArray(5)
    /** 使用者打開了這一步的頁面時，在那頁上顯示的說明（新增帳戶視窗自己畫） */
    var pageHint by mutableStateOf<Pair<String, String>?>(null)
}

data class WalkthroughStepSpec(
    val key: String,
    val anchorLookupKey: String,
    val title: String,
    val description: String,
    val cornerRadiusDp: Float,
    val gestureGuide: GestureGuideKind,
    /** 打開這一步的頁面後，在頁面上方帶著看的說明 */
    val pageTitle: String = "",
    val pageDesc: String = "",
)

/** 中文說明文字：最後一行只剩一到三個字時，稍微縮窄寬度讓各行平均，不留孤字 */
@Composable
private fun NoOrphanText(text: String, style: androidx.compose.ui.text.TextStyle, color: Color) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val full = maxWidth
        var shrink by remember(text, full) { mutableIntStateOf(0) }
        Text(
            text = text,
            style = style,
            color = color,
            modifier = Modifier.widthIn(max = full * (1f - 0.035f * shrink)),
            onTextLayout = { r ->
                val last = r.lineCount - 1
                if (last > 0 && shrink < 8) {
                    val tail = text.substring(r.getLineStart(last), r.getLineEnd(last)).trim()
                    if (tail.length <= 3) shrink++
                }
            },
        )
    }
}

/** 打開的頁面上方的小說明卡：不遮暗、不擋操作，告訴使用者這頁做什麼、怎麼離開 */
@Composable
fun WalkthroughPageHint(title: String, desc: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
    LiquidGlassSurface(
        shape = RoundedCornerShape(20.dp),
        blurRadius = 20.dp,
        tint = com.enwei.ledgerly.ui.components.themedPanel(0.94f, 0.95f),
        borderOverride = BorderStroke(0.85.dp, accent.copy(alpha = 0.55f)),
        shadowElevation = 10.dp,
        showGlossyHighlight = false,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent)
                NoOrphanText(desc, style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
            }
            // 關閉手勢示範：玻璃指尖往下滑
            val loop = rememberInfiniteTransition(label = "page_hint_pull")
            val ph by loop.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
                label = "page_hint_pull_phase",
            )
            Canvas(modifier = Modifier.size(width = 40.dp, height = 64.dp)) {
                val cx = size.width / 2f
                val y0 = 14.dp.toPx()
                val y1 = size.height - 14.dp.toPx()
                val a = smooth(seg(ph, 0f, 0.12f)) * (1f - smooth(seg(ph, 0.72f, 0.86f)))
                val press = smooth(seg(ph, 0.06f, 0.16f)) * (1f - smooth(seg(ph, 0.62f, 0.72f)))
                val cur = Offset(cx, y0 + (y1 - y0) * smooth(seg(ph, 0.16f, 0.62f)))
                glassTrail(Offset(cx, y0), cur, a * press, accent, widthDp = 8f)
                glassTip(cur, a, press, accent, radiusDp = 9f)
            }
        }
    }
}

private fun smooth(x: Float): Float = x.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

/** 把 phase 的 [from, to] 區段換成 0..1 */
private fun seg(phase: Float, from: Float, to: Float): Float = ((phase - from) / (to - from)).coerceIn(0f, 1f)

/** 液態玻璃指尖：半透明玻璃珠＋柔光，跟 App 的毛玻璃與 Logo 載入動畫同一個語彙 */
private fun DrawScope.glassTip(c: Offset, alpha: Float, pressed: Float, accent: Color, radiusDp: Float = 15f) {
    if (alpha <= 0.01f) return
    val r = radiusDp.dp.toPx() * (1f - 0.12f * pressed)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(accent.copy(alpha = (0.20f + 0.18f * pressed) * alpha), Color.Transparent),
            center = c,
            radius = r * 2.6f,
        ),
        radius = r * 2.6f,
        center = c,
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.55f * alpha), Color.White.copy(alpha = 0.14f * alpha)),
            center = c + Offset(-r * 0.35f, -r * 0.35f),
            radius = r * 1.5f,
        ),
        radius = r,
        center = c,
    )
    drawCircle(Color.White.copy(alpha = 0.70f * alpha), radius = r, center = c, style = Stroke(1.2.dp.toPx()))
    if (pressed > 0.01f) drawCircle(accent.copy(alpha = 0.45f * pressed * alpha), radius = r * 0.5f, center = c)
}

/** 指尖滑過留下的漸淡光帶（沒有箭頭） */
private fun DrawScope.glassTrail(from: Offset, to: Offset, alpha: Float, accent: Color, widthDp: Float = 12f) {
    if (alpha <= 0.01f || (to - from).getDistance() < 2f) return
    drawLine(
        brush = Brush.linearGradient(
            listOf(Color.Transparent, accent.copy(alpha = 0.32f * alpha)),
            start = from,
            end = to,
        ),
        start = from,
        end = to,
        strokeWidth = widthDp.dp.toPx(),
        cap = StrokeCap.Round,
    )
}

/**
 * 功能導覽：框出畫面上真的要操作的地方，讓使用者自己做一次；做完才前進。
 * 換步時框與說明卡先淡出，等頁面切換穩定後再於新位置淡入，不會邊滑邊跳。
 */
@Composable
fun SpotlightWalkthroughOverlay(
    anchors: Map<String, Rect>,
    showStocksTab: Boolean,
    onStepTargetTab: (String) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    heroCollapsedSignal: Int = 0,
    quickAddOpenedSignal: Int = 0,
    quickAddClosedSignal: Int = 0,
    popupOpenedSignal: Int = 0,
    mapGestureSignal: Int = 0,
    currentTabKey: String = "",
    /** 使用者自己打開的頁面（新增交易以外）還開著：導覽先讓開，等關掉再繼續。 */
    hostPopupOpen: Boolean = false,
    /** 使用者正按住 + 展開快捷按鈕：導覽整個讓開，不要蓋暗真正的按鈕 */
    radialOpen: Boolean = false,
    progress: WalkthroughProgress? = null,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White

    val steps = remember(strings.locale, showStocksTab) {
        fun step(
            key: String, title: String, desc: String, corner: Float, g: GestureGuideKind,
            lookup: String = key, pageTitle: String = "", pageDesc: String = "",
        ) = WalkthroughStepSpec(key, lookup, title, desc, corner, g, pageTitle, pageDesc)
        // 文案原則：站在使用者角度、口語自然、有禮貌，用「可以」「試著」邀請，不下命令
        val closeHint = strings.tr("看完後，往下滑就能回到導覽。", "When you're done, swipe down to return to the guide.", "ご覧になったら、下にスワイプするとガイドに戻ります。")
        buildList {
            add(step("hero",
                strings.tr("試著往上滑動卡片", "Try swiping the card up", "カードを上にスワイプしてみましょう"),
                strings.tr("卡片中能清楚看到本月結餘、支出與收入；往上滑可以收合卡片，讓交易明細有更多空間閱讀。", "The card shows this month's balance, spending and income. Swipe up to fold it and give your transactions more room.", "カードで今月の残高・支出・収入を確認できます。上にスワイプすると畳まれ、明細が読みやすくなります。"),
                24f, GestureGuideKind.SWIPE_UP))
            add(step("dock_quickadd",
                strings.tr("試著按住 +", "Try holding +", "+ を長押ししてみましょう"),
                strings.tr("點一下 + 可以記一筆支出；按住 + 再滑向收入、轉帳或借貸，放開就能直接進入。", "Tap + to add an expense, or hold it and slide to income, transfer or loan, then let go to open it.", "+ をタップで支出を記録。長押しして収入・振替・貸借へスライドし、指を離すとそのまま開きます。"),
                28f, GestureGuideKind.HOLD_SLIDE))
            add(step("quickadd_map",
                strings.tr("試著用兩指移動地圖", "Try moving the map with two fingers", "2本指で地図を動かしてみましょう"),
                strings.tr("用兩指拖曳或縮放地圖，就能標出這筆消費的地點，之後也能在統計地圖中回顧。", "Drag or zoom with two fingers to mark where you spent. You can look back on it later in the map view.", "2本指で移動・拡大すると、支出した場所を記録できます。あとで地図で振り返れます。"),
                24f, GestureGuideKind.PINCH))
            add(step("quickadd_close",
                strings.tr("往下滑就能關閉", "Swipe down to close", "下にスワイプで閉じられます"),
                strings.tr("在輸入金額並按下儲存之前，都不會留下紀錄，可以放心關閉。", "Nothing is recorded until you enter an amount and tap Save, so it's safe to close.", "金額を入力して保存するまで記録されないので、安心して閉じられます。"),
                24f, GestureGuideKind.PULL_DOWN, lookup = "quickadd_map"))
            add(step("home_review",
                strings.tr("點開待審核看看", "Take a look at Pending", "保留中を開いてみましょう"),
                if (!com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT) strings.tr("好友傳來的分帳會先放在這裡，等您確認後才入帳。", "Splits from friends wait here until you confirm them.", "友達からの割り勘はここに入り、確認後に記帳されます。")
                else strings.tr("開啟通知權限後，銀行、信用卡與 LINE Pay 的消費通知會自動整理成帳，先放在這裡等您確認。", "With notification access on, bank, card and LINE Pay alerts are turned into records and wait here for you to confirm.", "通知を許可すると、銀行・カード・LINE Pay の通知が自動で記録になり、ここで確認を待ちます。"),
                20f, GestureGuideKind.TAP,
                pageTitle = strings.tr("待審核", "Pending", "保留中"),
                pageDesc = (if (!com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT) strings.tr("還沒確認的項目都會集中在這裡。", "Everything still to be confirmed is gathered here. ", "未確認の項目はここにまとまります。") else strings.tr("自動辨識的消費會先放在這裡，經您確認後才會入帳。", "Detected spending waits here and is only recorded once you confirm it. ", "自動で認識した支出はここに入り、確認後に記帳されます。")) + closeHint))
            add(step("home_split",
                strings.tr("點開好友分帳看看", "Take a look at Split", "割り勘を開いてみましょう"),
                strings.tr("和朋友一起付的帳可以記在這裡；加入好友後，分攤的金額會同步到對方的手機。", "Bills you share with friends go here. Once you add friends, their share syncs to their phones.", "友達と払った分はここに記録できます。友達を追加すると、分担額が相手にも同期されます。"),
                22f, GestureGuideKind.TAP,
                pageTitle = strings.tr("好友分帳", "Split with friends", "友達と割り勘"),
                pageDesc = strings.tr("可以透過「加好友 / QR」加入朋友，再用「新增分帳」選擇一起分攤的人。", "Add friends with Add / QR, then use New Split to choose who shares the bill. ", "「友だち追加 / QR」で友達を追加し、「割り勘を追加」で一緒に払う人を選べます。") + closeHint))
            add(step("assets_add_account",
                strings.tr("點開新增帳戶看看", "Take a look at Add Account", "口座の追加を開いてみましょう"),
                strings.tr("銀行、信用卡、電子支付可以分開管理，餘額會自動計算，轉帳時也能直接選用。", "Keep banks, cards and e-wallets separate. Balances update on their own and are ready to pick in transfers.", "銀行・カード・電子決済を分けて管理でき、残高は自動計算。振替でもすぐ選べます。"),
                22f, GestureGuideKind.TAP,
                pageTitle = strings.tr("新增帳戶", "Add an account", "口座を追加"),
                pageDesc = strings.tr("選擇帳戶類型，填入名稱與期初餘額後，按下「新增帳戶」就完成了。", "Choose a type, enter a name and opening balance, then tap Add Account. ", "種類を選び、名前と初期残高を入れて「口座を追加」を押せば完了です。") + closeHint))
            if (showStocksTab) {
                add(step("dock_stocks",
                    strings.tr("點開股市看看", "Take a look at Stocks", "株式を開いてみましょう"),
                    strings.tr("可以記錄台、美、日、韓股的持股與損益；K 線圖能用兩指縮放，長按則可查看區間漲跌。", "Track holdings and gains for TW, US, JP and KR stocks. Pinch the chart to zoom, or press and hold to see a range.", "台・米・日・韓株の保有と損益を記録できます。チャートはピンチで拡大、長押しで期間の騰落を確認できます。"),
                    24f, GestureGuideKind.TAP))
            }
        }
    }

    // 進度存在外層（progress）：導覽所在的毛玻璃容器在開關彈窗時會重建內容，
    // 若存在這裡會被重設回第 1 步，造成一二一二循環
    val p = progress ?: remember { WalkthroughProgress() }
    if (p.baselineFor != p.step) {
        p.baselineFor = p.step
        p.enter = intArrayOf(heroCollapsedSignal, quickAddOpenedSignal, quickAddClosedSignal, popupOpenedSignal, mapGestureSignal)
        p.done = false
    }
    val currentStep = steps[p.step.coerceIn(0, steps.lastIndex)]

    // 使用者打開的頁面還在時，導覽整個讓開，不擋操作也不搶返回鍵
    val hidden = (hostPopupOpen && !currentStep.key.startsWith("quickadd")) || radialOpen
    BackHandler(enabled = !hidden) { onFinish() }

    fun goNext() {
        if (p.step < steps.lastIndex) p.step += 1 else onFinish()
    }

    LaunchedEffect(p.step) {
        // 只在真的換步時切頁／開關彈窗；容器重建後重新進入同一步不要再做一次（否則會關掉使用者剛開的頁面）
        if (p.targeted != p.step) {
            p.targeted = p.step
            onStepTargetTab(currentStep.key)
        }
    }

    // 偵測使用者真的做了這一步要的動作
    LaunchedEffect(p.step, heroCollapsedSignal, quickAddOpenedSignal, quickAddClosedSignal, popupOpenedSignal, mapGestureSignal, currentTabKey) {
        val e = p.enter
        val ok = when (currentStep.key) {
            "hero" -> heroCollapsedSignal > e[0]
            "dock_quickadd" -> quickAddOpenedSignal > e[1]
            "quickadd_map" -> mapGestureSignal > e[4]
            "quickadd_close" -> quickAddClosedSignal > e[2]
            "home_review", "home_split", "assets_add_account" -> popupOpenedSignal > e[3]
            "dock_stocks" -> currentTabKey == "stocks"
            else -> false
        }
        if (ok && !p.done) {
            p.done = true
            haptics.confirm()
        }
    }


    // 換步轉場：先淡出，等新目標的位置連續幾格不變（頁面切換完）再淡入
    var shownStep by remember { mutableIntStateOf(p.step) }
    val reveal = remember { Animatable(0f) }
    val dimIn = remember { Animatable(0f) }
    val anchorsState = rememberUpdatedState(anchors)
    LaunchedEffect(Unit) { dimIn.animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }
    LaunchedEffect(p.step) {
        if (shownStep != p.step && reveal.value > 0f) {
            reveal.animateTo(0f, tween(120, easing = FastOutSlowInEasing))
        }
        val key = steps[p.step.coerceIn(0, steps.lastIndex)].anchorLookupKey
        var last: Rect? = null
        var stable = 0
        val start = System.currentTimeMillis()
        while (stable < 2 && System.currentTimeMillis() - start < 500L) {
            withFrameNanos { }
            val r = anchorsState.value[key]
            if (r != null && r == last) stable++ else stable = 0
            last = r
        }
        shownStep = p.step
        reveal.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
    }
    // 頁面打開時框立刻收起（不留在原處等一秒）
    LaunchedEffect(hidden) {
        if (hidden) {
            reveal.snapTo(0f)
        } else if (!p.done && shownStep == p.step && reveal.value < 1f) {
            // 使用者關掉頁面或放開 + 但還沒完成：框淡回原位
            reveal.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        }
    }
    // 完成後：打勾停一下就收起框再前進；從頁面回來的（框已收起）直接前進
    LaunchedEffect(p.done, hidden) {
        if (p.done && !hidden) {
            if (reveal.value > 0f) {
                delay(380L)
                reveal.animateTo(0f, tween(130, easing = FastOutSlowInEasing))
            }
            goNext()
        }
    }
    val rectAnim = remember { Animatable(Rect.Zero, Rect.VectorConverter) }
    var snappedFor by remember { mutableIntStateOf(-1) }

    val pageHint = if (hidden && p.done && currentStep.pageTitle.isNotEmpty()) currentStep.pageTitle to currentStep.pageDesc else null
    SideEffect { p.pageHint = pageHint }
    if (hidden) {
        // 新增帳戶是獨立視窗，說明畫在視窗裡；其他頁面畫在上方空白處
        if (pageHint != null && currentStep.key != "assets_add_account") {
            Box(modifier = modifier.fillMaxSize()) {
                WalkthroughPageHint(
                    title = pageHint.first,
                    desc = pageHint.second,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .widthIn(max = 460.dp),
                )
            }
        }
        return
    }

    val shown = steps[shownStep.coerceIn(0, steps.lastIndex)]
    val shownDone = p.done && shownStep == p.step

    val loop = rememberInfiniteTransition(label = "walkthrough_loop")
    val gesturePhase by loop.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "walkthrough_gesture",
    )
    val breathe by loop.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "walkthrough_breathe",
    )

    val view = LocalView.current
    val safeInsets = WindowInsets.safeDrawing

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val rootW = with(density) { maxWidth.toPx() }
        val rootH = with(density) { maxHeight.toPx() }
        val padPx = with(density) { 8.dp.toPx() }
        val gapPx = with(density) { 6.dp.toPx() }
        val sidePx = with(density) { 8.dp.toPx() }

        // 安全範圍：避開狀態列、挖孔鏡頭與螢幕圓角，框不貼上下緣
        val deviceCornerPx = remember(view) {
            if (Build.VERSION.SDK_INT >= 31) {
                view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat() ?: 0f
            } else {
                0f
            }
        }
        val safeTop = maxOf(safeInsets.getTop(density).toFloat(), deviceCornerPx * 0.6f) + gapPx
        val safeBottom = rootH - maxOf(safeInsets.getBottom(density).toFloat(), deviceCornerPx * 0.35f) - gapPx

        val lookupKey = shown.anchorLookupKey
        val fallbackTarget = remember(lookupKey, rootW, rootH) {
            when (lookupKey) {
                "hero" -> Rect(rootW * 0.05f, rootH * 0.12f, rootW * 0.95f, rootH * 0.34f)
                "dock_quickadd" -> Rect(rootW * 0.80f, rootH * 0.90f, rootW * 0.95f, rootH * 0.97f)
                "quickadd_map" -> Rect(0f, 0f, rootW, rootH * 0.44f)
                "home_review" -> Rect(rootW * 0.37f, rootH * 0.33f, rootW * 0.62f, rootH * 0.37f)
                "home_split" -> Rect(rootW * 0.63f, rootH * 0.33f, rootW * 0.73f, rootH * 0.37f)
                "assets_add_account" -> Rect(rootW * 0.56f, rootH * 0.055f, rootW * 0.86f, rootH * 0.11f)
                "dock_stocks" -> Rect(rootW * 0.56f, rootH * 0.92f, rootW * 0.74f, rootH * 0.98f)
                else -> Rect(rootW * 0.3f, rootH * 0.4f, rootW * 0.7f, rootH * 0.5f)
            }
        }
        val raw = anchorsState.value[lookupKey] ?: fallbackTarget
        val rawBottom = if (shown.key == "hero") maxOf(raw.bottom, rootH * 0.60f) else raw.bottom
        // 框要精準對齊目標：目標在安全範圍內時，四周用相同留白（靠邊時一起縮小留白，不偏移）；
        // 只有本身就延伸到螢幕邊緣的大區塊（如地圖）才把那一邊裁進安全範圍，留出呼吸空間
        val minTop = safeTop
        val maxBottom = rootH - with(density) { 4.dp.toPx() }
        val insideX = raw.left >= sidePx && raw.right <= rootW - sidePx
        val insideY = raw.top >= minTop && rawBottom <= maxBottom
        val padX = if (insideX) minOf(padPx, raw.left - sidePx, rootW - sidePx - raw.right).coerceAtLeast(0f) else padPx
        val padY = if (insideY) minOf(padPx, raw.top - minTop, maxBottom - rawBottom).coerceAtLeast(0f) else padPx
        val pad = if (insideX && insideY) minOf(padX, padY) else 0f
        val target = if (insideX && insideY) {
            Rect(raw.left - pad, raw.top - pad, raw.right + pad, rawBottom + pad)
        } else {
            Rect(
                left = maxOf(raw.left - padX, sidePx),
                top = maxOf(raw.top - padY, minTop),
                right = minOf(raw.right + padX, rootW - sidePx),
                bottom = minOf(rawBottom + padY, maxBottom),
            )
        }
        LaunchedEffect(shownStep, target) {
            if (snappedFor != shownStep || rectAnim.value == Rect.Zero) {
                rectAnim.snapTo(target)
                snappedFor = shownStep
            } else {
                rectAnim.animateTo(target, spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow))
            }
        }
        val frame = if (snappedFor == shownStep) rectAnim.value else target

        // 觸控洞：+ 要留出長按後往外展開的選單空間
        // 「往下滑關閉」那步不框選：整個畫面都可以滑，只示範手勢
        val framed = shown.key != "quickadd_close"
        val holeExtra = if (shown.key == "dock_quickadd") with(density) { 170.dp.toPx() } else 0f
        val touchHole = if (!framed) {
            Rect(0f, 0f, rootW, rootH)
        } else {
            Rect(
                left = (minOf(frame.left, raw.left - holeExtra)).coerceAtLeast(0f),
                top = (minOf(frame.top, raw.top - holeExtra)).coerceAtLeast(0f),
                right = (maxOf(frame.right, raw.right + holeExtra)).coerceAtMost(rootW),
                bottom = (maxOf(frame.bottom, rawBottom)).coerceAtMost(rootH),
            )
        }

        val blockerMod = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
        )
        if (touchHole.top > 0f) {
            Box(
                modifier = blockerMod
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(with(density) { touchHole.top.toDp() }),
            )
        }
        if (touchHole.bottom < rootH) {
            Box(
                modifier = blockerMod
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(with(density) { (rootH - touchHole.bottom).coerceAtLeast(0f).toDp() }),
            )
        }
        if (touchHole.left > 0f && touchHole.bottom > touchHole.top) {
            Box(
                modifier = blockerMod
                    .align(Alignment.TopStart)
                    .offset { IntOffset(0, touchHole.top.roundToInt()) }
                    .size(
                        width = with(density) { touchHole.left.toDp() },
                        height = with(density) { (touchHole.bottom - touchHole.top).toDp() },
                    ),
            )
        }
        if (touchHole.right < rootW && touchHole.bottom > touchHole.top) {
            Box(
                modifier = blockerMod
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(0, touchHole.top.roundToInt()) }
                    .size(
                        width = with(density) { (rootW - touchHole.right).coerceAtLeast(0f).toDp() },
                        height = with(density) { (touchHole.bottom - touchHole.top).toDp() },
                    ),
            )
        }

        val cornerPx = minOf(with(density) { shown.cornerRadiusDp.dp.toPx() }, minOf(frame.width, frame.height) / 2f)
        val dimLevel by animateFloatAsState(if (framed) 1f else 0f, tween(220), label = "walkthrough_dim")
        val r = reveal.value
        val fr = r * dimLevel
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            val corner = CornerRadius(cornerPx, cornerPx)
            drawRect(Color.Black.copy(alpha = (if (ext.isDark) 0.66f else 0.52f) * dimIn.value * dimLevel))
            // 框內挖空（隨轉場淡入淡出，像光圈開合）
            drawRoundRect(
                color = Color.Black.copy(alpha = fr),
                topLeft = frame.topLeft,
                size = frame.size,
                cornerRadius = corner,
                blendMode = BlendMode.DstOut,
            )
            // 柔光邊框：呼吸般的淡光暈，不用擴散圈
            val glow = 0.75f + 0.25f * breathe
            listOf(10.dp to 0.05f, 6.dp to 0.09f, 3.dp to 0.14f).forEach { (w, a) ->
                drawRoundRect(
                    color = accentPrimary.copy(alpha = a * glow * fr),
                    topLeft = frame.topLeft,
                    size = frame.size,
                    cornerRadius = corner,
                    style = Stroke(w.toPx()),
                )
            }
            drawRoundRect(
                color = accentPrimary.copy(alpha = (if (shownDone) 0.95f else 0.70f) * fr),
                topLeft = frame.topLeft,
                size = frame.size,
                cornerRadius = corner,
                style = Stroke(1.5.dp.toPx()),
            )
            if (shownDone) {
                drawRoundRect(
                    color = accentPrimary.copy(alpha = 0.10f * fr),
                    topLeft = frame.topLeft,
                    size = frame.size,
                    cornerRadius = corner,
                )
            }

            // 手勢示範：玻璃指尖照實際的手勢走一次，做完這步就不再播
            if (!shownDone && r > 0.01f) {
                val ph = gesturePhase
                val inA = smooth(seg(ph, 0f, 0.10f))
                val outA = 1f - smooth(seg(ph, 0.70f, 0.82f))
                val a = inA * outA * r
                when (shown.gestureGuide) {
                    GestureGuideKind.SWIPE_UP, GestureGuideKind.PULL_DOWN -> {
                        val up = shown.gestureGuide == GestureGuideKind.SWIPE_UP
                        val dist = minOf(frame.height * 0.5f, 220.dp.toPx())
                        val cx = frame.center.x
                        val y0 = if (up) frame.bottom - 48.dp.toPx() else frame.top + 72.dp.toPx()
                        val y1 = if (up) y0 - dist else y0 + dist
                        val press = smooth(seg(ph, 0.06f, 0.16f)) * (1f - smooth(seg(ph, 0.62f, 0.72f)))
                        val move = smooth(seg(ph, 0.16f, 0.62f))
                        val cur = Offset(cx, y0 + (y1 - y0) * move)
                        glassTrail(Offset(cx, y0), cur, a * press, accentPrimary)
                        glassTip(cur, a, press, accentPrimary)
                    }
                    GestureGuideKind.PINCH -> {
                        val c = Offset(frame.center.x, frame.top + frame.height * 0.45f)
                        val press = smooth(seg(ph, 0.06f, 0.16f)) * (1f - smooth(seg(ph, 0.62f, 0.72f)))
                        val k = smooth(seg(ph, 0.16f, 0.62f))
                        val d0 = 26.dp.toPx()
                        val d1 = 78.dp.toPx()
                        val d = d0 + (d1 - d0) * k
                        val dir = Offset(0.82f, -0.57f)
                        val a0 = c - dir * d0
                        val b0 = c + dir * d0
                        val a1 = c - dir * d
                        val b1 = c + dir * d
                        glassTrail(a0, a1, a * press, accentPrimary)
                        glassTrail(b0, b1, a * press, accentPrimary)
                        glassTip(a1, a, press, accentPrimary)
                        glassTip(b1, a, press, accentPrimary)
                    }
                    GestureGuideKind.HOLD_SLIDE -> {
                        val c = raw.center
                        val menuR = 132.dp.toPx()  // 與 FloatingNavDock 的快捷按鈕半徑一致
                        val isLeft = c.x < size.width * 0.5f
                        val angles = if (isLeft) listOf(0.0, 31.0, 62.0, 93.0) else listOf(180.0, 149.0, 118.0, 87.0)
                        val press = smooth(seg(ph, 0.08f, 0.30f)) * (1f - smooth(seg(ph, 0.66f, 0.74f)))
                        val open = smooth(seg(ph, 0.28f, 0.40f)) * outA
                        val slide = smooth(seg(ph, 0.40f, 0.62f))
                        angles.forEachIndexed { idx, deg ->
                            val rad = Math.toRadians(deg)
                            val g = c + Offset((cos(rad) * menuR * open).toFloat(), (-sin(rad) * menuR * open).toFloat())
                            val picked = idx == 2 && slide > 0.95f
                            val br = 29.dp.toPx()  // 快捷按鈕 58dp
                            drawCircle(
                                color = (if (picked) accentPrimary else Color.White).copy(alpha = (if (picked) 0.45f else 0.14f) * open * r),
                                radius = br,
                                center = g,
                            )
                            drawCircle(Color.White.copy(alpha = 0.40f * open * r), radius = br, center = g, style = Stroke(1.dp.toPx()))
                        }
                        val tRad = Math.toRadians(angles[2])
                        val tgt = c + Offset((cos(tRad) * menuR).toFloat(), (-sin(tRad) * menuR).toFloat())
                        val cur = Offset(c.x + (tgt.x - c.x) * slide, c.y + (tgt.y - c.y) * slide)
                        glassTrail(c, cur, a * press, accentPrimary)
                        glassTip(cur, a, press, accentPrimary)
                    }
                    GestureGuideKind.TAP -> {
                        val c = raw.center
                        val approach = smooth(seg(ph, 0f, 0.18f))
                        val press = smooth(seg(ph, 0.18f, 0.28f)) * (1f - smooth(seg(ph, 0.32f, 0.42f)))
                        val ripple = seg(ph, 0.30f, 0.62f)
                        val from = c + Offset(14.dp.toPx(), 18.dp.toPx())
                        val cur = Offset(from.x + (c.x - from.x) * approach, from.y + (c.y - from.y) * approach)
                        if (ripple > 0f && ripple < 1f) {
                            drawCircle(
                                color = accentPrimary.copy(alpha = 0.22f * (1f - ripple) * r),
                                radius = 8.dp.toPx() + 26.dp.toPx() * smooth(ripple),
                                center = c,
                            )
                        }
                        glassTip(cur, a, press, accentPrimary)
                    }
                    GestureGuideKind.NONE -> Unit
                }
            }
        }

        // 說明卡：目標在上半部放框下方；在底部（+、股市）或下半部放上方，不擋到手勢與選單
        // 說明卡緊貼焦點：上半部放下方；下半部放上方。+ 那步要讓出快捷按鈕展開的範圍（半徑 132dp＋按鈕 29dp）
        val placeBelow = frame.center.y < rootH * 0.5f
        val reserveAbove = if (shown.key == "dock_quickadd") with(density) { (132 + 29 + 8).dp.toPx() } else 0f
        val cardOffsetPx = when {
            placeBelow -> (frame.bottom + with(density) { 16.dp.toPx() }).roundToInt().coerceAtMost((rootH * 0.66f).roundToInt())
            else -> (rootH - (frame.top - reserveAbove) + with(density) { 14.dp.toPx() }).roundToInt()
        }
        val slidePx = with(density) { 10.dp.toPx() }
        Box(
            modifier = Modifier
                .align(if (placeBelow) Alignment.TopCenter else Alignment.BottomCenter)
                .offset { IntOffset(0, if (placeBelow) cardOffsetPx else -cardOffsetPx) }
                .graphicsLayer {
                    alpha = r
                    translationY = (1f - r) * slidePx
                }
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp),
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                blurRadius = 26.dp,
                tint = com.enwei.ledgerly.ui.components.themedPanel(0.94f, 0.95f),
                borderOverride = BorderStroke(0.75.dp, Color.White.copy(alpha = if (ext.isDark) 0.18f else 0.76f)),
                shadowElevation = 12.dp,
                showGlossyHighlight = false,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        steps.forEachIndexed { idx, _ ->
                            val frac = when {
                                idx < shownStep -> 1f
                                idx == shownStep -> if (shownDone) 1f else 0.5f
                                else -> 0f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(colors.onSurface.copy(alpha = 0.14f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(accentPrimary),
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = shown.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                            )
                            if (shownDone) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = accentPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        NoOrphanText(
                            text = shown.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${shownStep + 1} / ${steps.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accentPrimary,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = strings.tr("跳過", "Skip", "スキップ"),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onFinish() }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                        val isLast = shownStep >= steps.lastIndex
                        Surface(
                            shape = CircleShape,
                            color = accentPrimary,
                            modifier = Modifier.pressableScale(
                                pressedScale = 0.94f,
                                shape = CircleShape,
                                haptic = if (isLast) HapticStyle.CONFIRM else HapticStyle.NONE,
                                onClick = { if (shownStep == p.step) goNext() },
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isLast) {
                                        strings.tr("開始記帳", "Get Started", "はじめる")
                                    } else {
                                        strings.tr("下一步", "Next", "次へ")
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentOnPrimary,
                                )
                                Icon(
                                    imageVector = if (isLast) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = accentOnPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
