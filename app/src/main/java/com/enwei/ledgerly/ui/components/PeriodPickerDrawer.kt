package com.enwei.ledgerly.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular

private val DrawerEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun PeriodPickerDrawer(
    visible: Boolean,
    year: Int,
    selectedMonth: Int,
    onYearChange: (Int) -> Unit,
    onSelectMonth: (Int) -> Unit,
    compactHalfYear: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val monthsRange = if (compactHalfYear) 7..12 else 1..12

    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(
            initialScale = 0.88f,
            transformOrigin = TransformOrigin(0.30f, 0f),
            animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
        ) + expandVertically(
            animationSpec = tween(durationMillis = 260, easing = DrawerEasing),
            expandFrom = Alignment.Top,
        ) + fadeIn(animationSpec = tween(durationMillis = 200)),
        exit = scaleOut(
            targetScale = 0.90f,
            transformOrigin = TransformOrigin(0.30f, 0f),
            animationSpec = tween(durationMillis = 190, easing = DrawerEasing),
        ) + shrinkVertically(
            animationSpec = tween(durationMillis = 210, easing = DrawerEasing),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(animationSpec = tween(durationMillis = 160)),
        modifier = modifier,
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(22.dp),
            tint = com.enwei.ledgerly.ui.components.themedPanel(0.50f, 0.64f),
            blurRadius = 26.dp,
            borderOverride = BorderStroke(
                0.8.dp,
                Color.White.copy(alpha = if (ext.isDark) 0.16f else 0.72f),
            ),
            shadowElevation = 10.dp,
            showGlossyHighlight = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceContainerHigh,
                        modifier = Modifier
                            .size(30.dp)
                            .pressableScale(
                                pressedScale = 0.90f,
                                shape = CircleShape,
                                haptic = HapticStyle.NONE,
                                onClick = { onYearChange(year - 1) },
                            )
                            .testTag("period_prev_year"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("前一年", "Previous Year", "前年"),
                                tint = colors.onSurface,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }

                    Text(
                        text = year.toString(),
                        style = MaterialTheme.typography.titleMedium.tabular,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )

                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceContainerHigh,
                        modifier = Modifier
                            .size(30.dp)
                            .pressableScale(
                                pressedScale = 0.90f,
                                shape = CircleShape,
                                haptic = HapticStyle.NONE,
                                onClick = { onYearChange(year + 1) },
                            )
                            .testTag("period_next_year"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("後一年", "Next Year", "翌年"),
                                tint = colors.onSurface,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }

                val rows = monthsRange.toList().chunked(if (compactHalfYear) 6 else 4)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    rows.forEach { rowMonths ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            rowMonths.forEach { m ->
                                val active = m == selectedMonth
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .pressableScale(
                                            pressedScale = 0.94f,
                                            shape = RoundedCornerShape(14.dp),
                                            haptic = HapticStyle.NONE,
                                            onClick = { onSelectMonth(m) },
                                        )
                                        .testTag("period_month_$m"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) {
                                        ext.brandForest.copy(alpha = if (ext.isDark) 0.94f else 0.90f)
                                    } else {
                                        colors.surfaceContainerHigh.copy(alpha = if (ext.isDark) 0.68f else 0.84f)
                                    },
                                    border = BorderStroke(
                                        0.6.dp,
                                        if (active) {
                                            if (ext.isDark) ext.brandLime.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.55f)
                                        } else {
                                            Color.White.copy(alpha = if (ext.isDark) 0.10f else 0.50f)
                                        },
                                    ),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = strings.monthAbbr[m - 1],
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (active) {
                                                if (ext.isDark) ext.brandLime else Color.White
                                            } else {
                                                colors.onSurface
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
