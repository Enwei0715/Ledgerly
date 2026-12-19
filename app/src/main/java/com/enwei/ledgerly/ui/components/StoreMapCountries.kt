package com.enwei.ledgerly.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.core.places.StoreMapFile
import com.enwei.ledgerly.core.places.StoreMapIndex
import com.enwei.ledgerly.net.FeedClient
import com.enwei.ledgerly.net.StoreMapClient
import com.enwei.ledgerly.ui.effects.glassEdgeBrush
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import kotlinx.coroutines.launch

/** 國家代碼 → 顯示名稱（中 / 英 / 日）。 */
@Composable
fun storeMapCountryName(cc: String): String {
    val s = LedgerlyStringsCurrent
    return when (cc) {
        "tw" -> s.tr("台灣", "Taiwan", "台湾")
        "jp" -> s.tr("日本", "Japan", "日本")
        "kr" -> s.tr("韓國", "South Korea", "韓国")
        "th" -> s.tr("泰國", "Thailand", "タイ")
        "vn" -> s.tr("越南", "Vietnam", "ベトナム")
        "ph" -> s.tr("菲律賓", "Philippines", "フィリピン")
        "my-sg" -> s.tr("馬來西亞・新加坡", "Malaysia & Singapore", "マレーシア・シンガポール")
        "hk" -> s.tr("香港", "Hong Kong", "香港")
        else -> cc.uppercase()
    }
}

private fun mb(bytes: Long): String = if (bytes < 1_000_000) "<1 MB" else "%.0f MB".format(bytes / 1_000_000.0)

/**
 * 下載前的確認：說明大小、用途、位置不會上傳；使用行動數據時另外提醒流量。
 * [onConfirm] 的參數是「是否允許用行動數據」。
 */
@Composable
fun StoreMapDownloadDialog(
    country: StoreMapIndex,
    intro: String? = null,
    onConfirm: (allowMetered: Boolean) -> Unit,
    onDecline: () -> Unit,
    declineLabel: String? = null,
) {
    val s = LedgerlyStringsCurrent
    val ctx = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
    val onAccent = if (ext.isDark) ext.brandForest else Color.White
    val wifi = remember { FeedClient.unmetered(ctx) }
    val name = storeMapCountryName(country.cc)
    GlassAlertDialog(
        onDismissRequest = onDecline,
        title = { Text(s.tr("要下載${name}的商店地圖嗎？", "Download the $name store map?", "${name}の店舗マップをダウンロードしますか？")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (intro != null) Text(intro, style = MaterialTheme.typography.bodyMedium)
                Text(
                    s.tr(
                        "約 ${mb(country.bytes)}，收錄 ${"%,d".format(country.count)} 間店家。下載後，記帳時可以在手機上直接找到附近的店名，位置不會上傳到任何伺服器。",
                        "About ${mb(country.bytes)}, ${"%,d".format(country.count)} places. Nearby shop names are then found on your phone; your location is never uploaded.",
                        "約 ${mb(country.bytes)}、${"%,d".format(country.count)} 件。近くの店名を端末内で探せます。位置情報は送信されません。",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!wifi) {
                    Text(
                        s.tr(
                            "目前使用行動數據，下載會用到約 ${mb(country.bytes)} 的流量。也可以選「連上 Wi-Fi 再下載」。",
                            "You're on mobile data; this uses about ${mb(country.bytes)}. You can also wait for Wi-Fi.",
                            "モバイルデータ通信中です（約 ${mb(country.bytes)}）。Wi-Fi 接続時のダウンロードも選べます。",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = LedgerlyTheme.colors.warning,
                    )
                }
                Text(s.tr("地圖資料 © OpenStreetMap 貢獻者", "Map data © OpenStreetMap contributors", "地図データ © OpenStreetMap 貢献者"),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(true) },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
            ) {
                Text(if (wifi) s.tr("下載", "Download", "ダウンロード") else s.tr("現在下載", "Download now", "今すぐ"))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!wifi) TextButton(onClick = { onConfirm(false) }) { Text(s.tr("連上 Wi-Fi 再下載", "On Wi-Fi", "Wi-Fi 時"), color = accent) }
                OutlinedButton(
                    onClick = onDecline,
                    border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                ) { Text(declineLabel ?: s.tr("不用了", "No thanks", "不要"), color = colors.onSurface) }
            }
        },
    )
}

/** 設定裡的「國外商店地圖」：列出可下載的國家、大小、是否已下載，可下載或刪除。 */
@Composable
fun StoreMapCountriesSheet(onDismiss: () -> Unit) {
    val s = LedgerlyStringsCurrent
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    var catalog by remember { mutableStateOf<List<StoreMapIndex>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var retryTick by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf<StoreMapIndex?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(retryTick) {
        failed = false
        catalog = null
        val c = StoreMapClient.catalog()
        if (c == null) failed = true else catalog = c.countries
    }
    GlassModalSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(s.tr("商店地圖", "Store maps", "店舗マップ"), style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp))
            Text(
                s.tr(
                    "出國時下載當地的地圖，記帳時就能在手機上找到附近店名，不需要連網查詢，位置也不會上傳。台灣的地圖會自動在 Wi-Fi 下更新。",
                    "Download a country's map before or during a trip to find nearby shop names offline. Taiwan's map updates on Wi-Fi automatically.",
                    "旅行先の地図をダウンロードすると、近くの店名を端末内で探せます。台湾の地図は Wi-Fi で自動更新されます。",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ext.warning) }
            val list = catalog
            when {
                failed -> Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        s.tr("目前拿不到地圖清單，請確認網路後再試一次。", "Couldn't load the list. Please check your connection.", "一覧を取得できませんでした。"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { retryTick++ },
                        shape = CircleShape,
                        border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                    ) {
                        Text(s.tr("重試", "Retry", "再試行"), color = colors.onSurface)
                    }
                }
                list == null -> Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(26.dp), color = if (ext.isDark) ext.brandLime else ext.brandForest, strokeWidth = 2.5.dp)
                }
                else -> {
                    val listState = rememberLazyListState()
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScrollbar(listState, outset = 20.dp, endInset = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(list, key = { it.cc }) { c ->
                            @Suppress("UNUSED_EXPRESSION") refresh
                            val have = StoreMapClient.hasCountry(ctx, c.cc)
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                    .background(ext.heroCardOnBg.copy(alpha = 0.05f))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(storeMapCountryName(c.cc), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    Text(
                                        (if (have) s.tr("已下載 · ", "Downloaded · ", "保存済み · ") else "") +
                                            "${mb(c.bytes)} · ${"%,d".format(c.count)} " + s.tr("間店家", "places", "件"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (have) ext.success else colors.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                when {
                                    busy == c.cc -> CircularProgressIndicator(Modifier.size(22.dp), color = if (ext.isDark) ext.brandLime else ext.brandForest, strokeWidth = 2.dp)
                                    c.cc == "tw" -> Text(if (have) s.tr("自動更新", "Auto", "自動") else s.tr("Wi-Fi 時下載", "On Wi-Fi", "Wi-Fi 時"),
                                        style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                    have -> OutlinedButton(
                                        onClick = { StoreMapClient.removeCountry(ctx, c.cc); refresh++ },
                                        shape = CircleShape,
                                        border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                                    ) { Text(s.tr("刪除", "Remove", "削除"), color = colors.onSurface) }
                                    else -> OutlinedButton(
                                        onClick = { confirm = c },
                                        enabled = busy == null,
                                        shape = CircleShape,
                                        border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                                    ) { Text(s.tr("下載", "Get", "取得"), color = colors.onSurface) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    confirm?.let { c ->
        StoreMapDownloadDialog(
            country = c,
            onConfirm = { metered ->
                confirm = null
                busy = c.cc; message = null
                scope.launch {
                    val err = StoreMapClient.downloadCountry(ctx, c.cc, allowMetered = metered)
                    if (err != null && !metered && !FeedClient.unmetered(ctx)) com.enwei.ledgerly.work.PlacesWorker.queueCountry(ctx, c.cc)
                    message = err?.let { if (!metered) s.tr("連上 Wi-Fi 後會自動下載。", "It will download on Wi-Fi.", "Wi-Fi 接続時にダウンロードします。") else it }
                    busy = null; refresh++
                }
            },
            onDecline = { confirm = null },
        )
    }
}

/** 使用者所在國家還沒有地圖時，問一次要不要下載。回傳要詢問的國家，或 null。 */
suspend fun storeMapCountryToOffer(ctx: android.content.Context, declined: Set<String>): StoreMapIndex? {
    val loc = com.enwei.ledgerly.data.PlaceHints.current(ctx) ?: return null
    val catalog = StoreMapClient.catalog() ?: return null
    val c = StoreMapFile.countryAt(catalog.countries, loc.latitude, loc.longitude) ?: return null
    if (c.cc == "tw" || c.cc in declined || StoreMapClient.hasCountry(ctx, c.cc)) return null
    return c
}
