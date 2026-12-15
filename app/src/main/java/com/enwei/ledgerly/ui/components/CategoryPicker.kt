package com.enwei.ledgerly.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.data.CategoryEntity
import com.enwei.ledgerly.data.TxnType
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.tr

/**
 * 和記一筆（QuickAdd）一樣的選分類介面：搜尋列、主分類膠囊一排、子分類三欄格子。
 * 點到沒有子分類的主分類、或子分類格子，就回傳那個分類的 id。
 */
@Composable
fun CategoryPickerContent(
    title: String,
    subtitle: String?,
    categories: List<CategoryEntity>,
    kind: TxnType,
    onPick: (Long) -> Unit,
) {
    val strings = LedgerlyStringsCurrent
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
    val onAccent = if (ext.isDark) ext.brandForest else Color.White
    val pillTint = if (ext.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.62f)
    val rim = com.enwei.ledgerly.ui.effects.glassEdgeBrush(ext.isDark)

    val cats = remember(categories, kind) { categories.filter { !it.archived && it.kind == kind } }
    val mains = remember(cats) { cats.filter { it.parentId == null }.sortedBy { it.sortOrder } }
    var activeMainId by remember(mains) { mutableStateOf(mains.firstOrNull()?.id) }
    var search by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SheetTitle(title = title, subtitle = subtitle)
        // 搜尋列
        Surface(shape = CircleShape, color = pillTint, border = BorderStroke(0.6.dp, rim)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.onSurfaceVariant)
                Box(Modifier.weight(1f)) {
                    if (search.isEmpty()) {
                        Text(strings.tr("搜尋分類", "Search categories", "分類を検索"), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant.copy(alpha = 0.72f))
                    }
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (search.isNotBlank()) {
            // 搜尋時直接列出所有符合的分類
            val hits = cats.filter { tr(it.name).contains(search, ignoreCase = true) || it.name.contains(search, ignoreCase = true) }
            SubGrid(hits.map { it.id to tr(it.name) }, accent, onAccent, pillTint, rim, onPick)
        } else {
            ScrollHintRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(mains, key = { "pick_main_${it.id}" }) { m ->
                    val active = activeMainId == m.id
                    val hasSubs = cats.any { it.parentId == m.id }
                    Surface(
                        onClick = {
                            if (!hasSubs || active) onPick(m.id) else activeMainId = m.id
                        },
                        modifier = Modifier.height(38.dp),
                        shape = CircleShape,
                        color = if (active) accent else pillTint,
                        border = if (active) null else BorderStroke(0.6.dp, rim),
                    ) {
                        Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text(
                                tr(m.name),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) onAccent else colors.onSurface,
                            )
                        }
                    }
                }
            }
            val main = mains.firstOrNull { it.id == activeMainId }
            val subs = cats.filter { it.parentId == main?.id }.sortedBy { it.sortOrder }
            if (main != null && subs.isNotEmpty()) {
                SubGrid(
                    listOf(main.id to strings.tr("全部${tr(main.name)}", "All ${tr(main.name)}", "${tr(main.name)} 全般")) + subs.map { it.id to tr(it.name) },
                    accent, onAccent, pillTint, rim, onPick,
                )
            } else if (main != null) {
                Text(
                    strings.tr("再點一次「${tr(main.name)}」即可套用", "Tap ${tr(main.name)} again to apply", "もう一度タップで適用"),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SubGrid(
    items: List<Pair<Long, String>>,
    accent: Color,
    onAccent: Color,
    pillTint: Color,
    rim: androidx.compose.ui.graphics.Brush,
    onPick: (Long) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val rows = ((items.size + 2) / 3).coerceIn(1, 4)
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.height((rows * 46 + (rows - 1) * 8).dp),
    ) {
        items(items, key = { "pick_sub_${it.first}" }) { (id, label) ->
            Surface(
                onClick = { onPick(id) },
                modifier = Modifier.height(46.dp),
                shape = RoundedCornerShape(14.dp),
                color = pillTint,
                border = BorderStroke(0.6.dp, rim),
            ) {
                Box(Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                    FitText(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, color = colors.onSurface)
                }
            }
        }
    }
}
