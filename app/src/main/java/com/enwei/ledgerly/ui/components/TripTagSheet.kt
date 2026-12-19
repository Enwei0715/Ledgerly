package com.enwei.ledgerly.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.glassEdgeBrush
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Shared frosted Period Tag configuration sheet usable from both
 * QuickAddScreen and SettingsScreen.
 */
@Composable
fun TripTagModalSheet(
    currentTag: String,
    currentEndIso: String,
    onSave: (tag: String, endIso: String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val isZh = strings.locale == AppLocale.ZH_TW_TWD
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White
    val hasActive = currentTag.isNotBlank()

    val today = remember { LocalDate.now() }
    val presetDays = remember { listOf(3, 7, 14) }

    var tagInput by remember(currentTag) { mutableStateOf(currentTag.trim().removePrefix("#")) }
    var endIso by remember(currentEndIso) { mutableStateOf(currentEndIso) }

    val initialDays = remember(currentEndIso, today) {
        if (currentEndIso.isBlank()) 7
        else runCatching {
            ChronoUnit.DAYS.between(today, LocalDate.parse(currentEndIso)).toInt().coerceIn(1, 365)
        }.getOrDefault(7)
    }
    var customDays by remember(currentEndIso) { mutableIntStateOf(initialDays) }
    var customExpanded by remember(currentEndIso) {
        mutableStateOf(currentEndIso.isNotBlank() && initialDays !in presetDays)
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val selectedEndDate = remember(endIso) {
        if (endIso.isBlank()) null else runCatching { LocalDate.parse(endIso) }.getOrNull()
    }
    val activePreset = remember(selectedEndDate, today, customExpanded) {
        when {
            customExpanded -> -1 // custom
            selectedEndDate == null -> 0 // no end
            else -> {
                val d = ChronoUnit.DAYS.between(today, selectedEndDate).toInt()
                if (d in presetDays) d else -1
            }
        }
    }

    val statusText = remember(selectedEndDate, today, strings) {
        if (selectedEndDate == null) {
            strings.tr("不限期", "No end", "無期限")
        } else {
            val days = ChronoUnit.DAYS.between(today, selectedEndDate).toInt().coerceAtLeast(0)
            val dateLabel = "${selectedEndDate.monthValue}/${selectedEndDate.dayOfMonth}"
            if (days == 0) {
                strings.tr("至 $dateLabel · 今天", "Until $dateLabel · Today", "$dateLabel まで · 今日")
            } else {
                strings.tr("至 $dateLabel · $days 天", "Until $dateLabel · ${days}d", "$dateLabel まで · ${days}日間")
            }
        }
    }

    GlassModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.LocalOffer,
                                contentDescription = null,
                                tint = accentPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Text(
                        text = strings.tr("期間標籤", "Period Tag", "期間タグ"),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                        color = colors.onSurface,
                    )
                }
                if (hasActive) {
                    Surface(
                        shape = CircleShape,
                        color = colors.error.copy(alpha = if (ext.isDark) 0.16f else 0.10f),
                        border = BorderStroke(0.75.dp, colors.error.copy(alpha = 0.42f)),
                        modifier = Modifier.pressableScale(
                            pressedScale = 0.94f,
                            shape = CircleShape,
                            haptic = HapticStyle.WARNING,
                            onClick = onClear,
                        ),
                    ) {
                        Text(
                            text = strings.tr("結束", "End", "終了"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.error,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = tagInput,
                onValueChange = { tagInput = it.replace("#", "").replace(" ", "").take(16) },
                placeholder = {
                    Text(
                        text = strings.tr("例如：東京自由行、裝潢", "e.g. TokyoTrip, Home", "例：東京旅行、リフォーム"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                prefix = {
                    Text(
                        text = "#",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentPrimary,
                    )
                },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentPrimary,
                    unfocusedBorderColor = colors.outline.copy(alpha = 0.42f),
                    cursorColor = accentPrimary,
                    focusedTextColor = colors.onSurface,
                    unfocusedTextColor = colors.onSurface,
                    focusedContainerColor = Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                    unfocusedContainerColor = Color.White.copy(alpha = if (ext.isDark) 0.04f else 0.42f),
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.tr("有效期間", "Duration", "有効期間"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium.tabular,
                        fontWeight = FontWeight.SemiBold,
                        color = accentPrimary,
                    )
                }

                val pillOptions = listOf(
                    0 to strings.tr("不限", "None", "無期限"),
                    3 to strings.tr("3天", "3d", "3日"),
                    7 to strings.tr("7天", "7d", "7日"),
                    14 to strings.tr("14天", "14d", "14日"),
                    -1 to strings.tr("自訂", "Custom", "カスタム"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    pillOptions.forEach { (key, label) ->
                        val active = activePreset == key
                        Surface(
                            shape = CircleShape,
                            color = if (active) accentPrimary.copy(alpha = if (ext.isDark) 0.20f else 0.14f)
                            else Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                            border = BorderStroke(
                                0.8.dp,
                                if (active) SolidColor(accentPrimary.copy(alpha = 0.6f)) else glassEdgeBrush(ext.isDark),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .pressableScale(
                                    pressedScale = 0.94f,
                                    shape = CircleShape,
                                    haptic = HapticStyle.TOGGLE,
                                    onClick = {
                                        when (key) {
                                            0 -> {
                                                customExpanded = false
                                                endIso = ""
                                            }
                                            -1 -> {
                                                customExpanded = true
                                                if (endIso.isBlank()) {
                                                    endIso = today.plusDays(customDays.toLong()).toString()
                                                }
                                            }
                                            else -> {
                                                customExpanded = false
                                                customDays = key
                                                endIso = today.plusDays(key.toLong()).toString()
                                            }
                                        }
                                    },
                                ),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) accentPrimary else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = customExpanded,
                    enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                    exit = fadeOut(tween(120)) + shrinkVertically(tween(160)),
                ) {
                    val barBg = Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.52f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(barBg)
                            .border(0.8.dp, glassEdgeBrush(ext.isDark), RoundedCornerShape(14.dp))
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StepperIconButton(
                                icon = Icons.Rounded.Remove,
                                enabled = customDays > 1,
                                isDark = ext.isDark,
                                onClick = {
                                    val next = (customDays - 1).coerceIn(1, 365)
                                    customDays = next
                                    endIso = today.plusDays(next.toLong()).toString()
                                },
                            )
                            Text(
                                text = strings.tr("$customDays 天", "${customDays}d", "${customDays}日"),
                                style = MaterialTheme.typography.bodyMedium.tabular,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            StepperIconButton(
                                icon = Icons.Rounded.Add,
                                enabled = customDays < 365,
                                isDark = ext.isDark,
                                onClick = {
                                    val next = (customDays + 1).coerceIn(1, 365)
                                    customDays = next
                                    endIso = today.plusDays(next.toLong()).toString()
                                },
                            )
                        }

                        val dateChipLabel = (selectedEndDate ?: today.plusDays(customDays.toLong()))
                            .let { "${it.monthValue}/${it.dayOfMonth}" }
                        Surface(
                            shape = CircleShape,
                            color = accentPrimary.copy(alpha = if (ext.isDark) 0.14f else 0.10f),
                            border = BorderStroke(0.7.dp, accentPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .height(32.dp)
                                .pressableScale(
                                    pressedScale = 0.94f,
                                    shape = CircleShape,
                                    haptic = HapticStyle.TAP,
                                    onClick = { showDatePicker = true },
                                ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = accentPrimary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = strings.tr("選日期 $dateChipLabel", dateChipLabel, "日付 $dateChipLabel"),
                                    style = MaterialTheme.typography.labelMedium.tabular,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                    },
                    shape = CircleShape,
                    border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                ) {
                    Text(
                        text = strings.tr("取消", "Cancel", "キャンセル"),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                    )
                }
                Button(
                    enabled = tagInput.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentPrimary,
                        contentColor = accentOnPrimary,
                        disabledContainerColor = accentPrimary.copy(alpha = if (ext.isDark) 0.24f else 0.28f),
                        disabledContentColor = accentOnPrimary.copy(alpha = 0.55f),
                    ),
                    onClick = {
                        haptics.confirm()
                        val clean = tagInput.trim().removePrefix("#").replace(" ", "")
                        onSave(clean, endIso)
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                ) {
                    Text(
                        text = strings.saveLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val initial = selectedEndDate ?: today.plusDays(customDays.toLong())
        ThemedDatePickerDialog(
            initialDate = initial,
            title = strings.tr("選擇結束日期", "End Date", "終了日を選択"),
            isZh = isZh,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                val safeDate = if (picked.isBefore(today)) today else picked
                endIso = safeDate.toString()
                customDays = ChronoUnit.DAYS.between(today, safeDate).toInt().coerceIn(1, 365)
                customExpanded = customDays !in presetDays
                showDatePicker = false
            },
        )
    }
}

@Composable
private fun StepperIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = if (isDark) 0.09f else 0.70f),
        border = BorderStroke(0.7.dp, glassEdgeBrush(isDark)),
        modifier = Modifier
            .size(30.dp)
            .then(
                if (enabled) Modifier.pressableScale(
                    pressedScale = 0.90f,
                    shape = CircleShape,
                    haptic = HapticStyle.KEY_TICK,
                    onClick = onClick,
                ) else Modifier,
            ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
