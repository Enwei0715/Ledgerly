package com.enwei.ledgerly.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import java.time.LocalDate
import java.time.YearMonth

/**
 * Balanced two-column Start/End custom date selector row that fills each half cleanly
 * without awkward outer whitespace inside period drawer overlays.
 */
@Composable
fun CustomPeriodRangeRow(
    startDate: LocalDate,
    endDate: LocalDate,
    isZh: Boolean,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PeriodDateEndpointPill(
            prefix = strings.tr("起", "From", "開始"),
            date = startDate,
            accent = accent,
            onClick = onPickStart,
            modifier = Modifier.weight(1f),
        )
        PeriodDateEndpointPill(
            prefix = strings.tr("迄", "To", "終了"),
            date = endDate,
            accent = accent,
            onClick = onPickEnd,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PeriodDateEndpointPill(
    prefix: String,
    date: LocalDate,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    Surface(
        shape = CircleShape,
        color = colors.surfaceContainerHigh.copy(alpha = if (ext.isDark) 0.68f else 0.86f),
        border = BorderStroke(
            0.65.dp,
            Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.56f),
        ),
        modifier = modifier
            .height(38.dp)
            .pressableScale(
                pressedScale = 0.96f,
                shape = CircleShape,
                haptic = HapticStyle.LIGHT_IMPACT,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarToday,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "$prefix $date",
                style = MaterialTheme.typography.labelMedium.tabular,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Theme-matched Liquid Glass calendar date picker replacing the stock system DatePickerDialog.
 */
@Composable
fun ThemedDatePickerDialog(
    initialDate: LocalDate,
    title: String,
    isZh: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
    val onAccent = if (ext.isDark) ext.brandForest else Color.White

    var displayedYm by remember(initialDate) { mutableStateOf(YearMonth.from(initialDate)) }
    var selectedDate by remember(initialDate) { mutableStateOf(initialDate) }
    val today = remember { LocalDate.now() }

    val leading = displayedYm.atDay(1).dayOfWeek.value % 7
    val daysInMonth = displayedYm.lengthOfMonth()
    val totalCells = ((leading + daysInMonth + 6) / 7) * 7
    val weeks = totalCells / 7
    val dayHeaders = strings.weekdays

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = selectedDate.toString(),
                        style = MaterialTheme.typography.titleLarge.tabular,
                        color = colors.onSurface,
                    )
                }
                GlassFilterPill(
                    label = strings.todayLabel,
                    selected = selectedDate == today && displayedYm == YearMonth.from(today),
                    onClick = {
                        selectedDate = today
                        displayedYm = YearMonth.from(today)
                    },
                    horizontalPadding = 10.dp,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceContainerHigh.copy(alpha = if (ext.isDark) 0.72f else 0.88f),
                        modifier = Modifier
                            .size(32.dp)
                            .pressableScale(
                                pressedScale = 0.90f,
                                shape = CircleShape,
                                haptic = HapticStyle.LIGHT_IMPACT,
                                onClick = { displayedYm = displayedYm.minusMonths(1) },
                            ),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
                        }
                    }

                    Text(
                        text = if (strings.languageCode in listOf(1, 3, 4)) "${displayedYm.year} 年 ${displayedYm.monthValue} 月" else "%04d/%02d".format(displayedYm.year, displayedYm.monthValue),
                        style = MaterialTheme.typography.titleSmall.tabular,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )

                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceContainerHigh.copy(alpha = if (ext.isDark) 0.72f else 0.88f),
                        modifier = Modifier
                            .size(32.dp)
                            .pressableScale(
                                pressedScale = 0.90f,
                                shape = CircleShape,
                                haptic = HapticStyle.LIGHT_IMPACT,
                                onClick = { displayedYm = displayedYm.plusMonths(1) },
                            ),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    dayHeaders.forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (w in 0 until weeks) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (dow in 0 until 7) {
                                val cell = w * 7 + dow
                                val day = cell - leading + 1
                                if (day in 1..daysInMonth) {
                                    val dDate = displayedYm.atDay(day)
                                    val isSel = dDate == selectedDate
                                    val isTodayCell = dDate == today
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1.1f)
                                            .clip(CircleShape)
                                            .then(
                                                if (isSel) {
                                                    Modifier.background(accent, CircleShape)
                                                } else if (isTodayCell) {
                                                    Modifier.background(accent.copy(alpha = 0.14f), CircleShape)
                                                } else {
                                                    Modifier
                                                },
                                            )
                                            .clickable { selectedDate = dDate },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = day.toString(),
                                            style = MaterialTheme.typography.labelMedium.tabular,
                                            fontWeight = if (isSel || isTodayCell) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isSel -> onAccent
                                                isTodayCell -> accent
                                                else -> colors.onSurface
                                            },
                                        )
                                    }
                                } else {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1.1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            GlassFilterPill(
                label = strings.tr("取消", "Cancel", "キャンセル"),
                selected = false,
                onClick = onDismiss,
                horizontalPadding = 16.dp,
            )
        },
        confirmButton = {
            GlassFilterPill(
                label = strings.tr("確認", "Confirm", "確認"),
                selected = true,
                onClick = { onConfirm(selectedDate) },
                horizontalPadding = 16.dp,
            )
        },
    )
}
