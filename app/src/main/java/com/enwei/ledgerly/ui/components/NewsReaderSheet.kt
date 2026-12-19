package com.enwei.ledgerly.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.data.NewsItem
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import java.time.Instant
import java.time.ZoneId

/**
 * Shared frosted glass reader sheet for stock / market news articles across
 * StocksScreen, StockDetailScreen, and AiStockReportScreen.
 */
@Composable
fun NewsArticleModalSheet(
    article: NewsItem,
    onDismiss: () -> Unit,
    onOpenStockDetail: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val ctx = LocalContext.current
    val scrollState = rememberScrollState()

    val publishedDate = remember(article.epochSec) {
        if (article.epochSec > 0L) {
            Instant.ofEpochSecond(article.epochSec)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toString()
        } else ""
    }

    GlassModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScrollbar(scrollState, outset = 20.dp, endInset = 2.dp)
                .verticalEdgeFeather(
                    topFade = 8.dp,
                    bottomFade = 20.dp,
                    fadeTop = scrollState.canScrollBackward,
                    fadeBottom = scrollState.canScrollForward,
                )
                .verticalScroll(scrollState)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = colors.secondaryContainer,
                    ) {
                        Text(
                            text = article.source.ifBlank { if (article.local) "TW" else "Global" },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    if (article.theme.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceContainerHigh,
                        ) {
                            Text(
                                text = article.theme,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                if (publishedDate.isNotBlank()) {
                    Text(
                        text = publishedDate,
                        style = MaterialTheme.typography.labelSmall.tabular,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = article.title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onSurface,
            )

            if (article.note.isNotBlank()) {
                FrostedGlassCard(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = strings.tr("AI 重點摘要", "AI Takeaway", "AI 要点"),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (ext.isDark) ext.brandLime else colors.secondary,
                        )
                        Text(
                            text = article.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface,
                        )
                    }
                }
            }

            val fullBody = article.content.ifBlank { article.note }
            if (fullBody.isNotBlank()) {
                Text(
                    text = fullBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }

            if (article.symbols.isNotEmpty()) {
                ScrollHintRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(article.symbols.take(6).size) { idx ->
                        val ticker = article.symbols[idx]
                        GlassFilterPill(
                            label = ticker,
                            selected = false,
                            onClick = {
                                onDismiss()
                                onOpenStockDetail(ticker)
                            },
                        )
                    }
                }
            }

            if (article.url.isNotBlank()) {
                Button(
                    onClick = {
                        haptics.confirm()
                        runCatching {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(article.url)))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (ext.isDark) ext.brandLime else ext.brandForest,
                        contentColor = if (ext.isDark) ext.brandForest else Color.White,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(strings.tr("開啟原文報導", "Open Full Article", "元の記事を開く"))
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
