package com.enwei.ledgerly.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as lazyGridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.enwei.ledgerly.data.CategoryEntity
import com.enwei.ledgerly.data.TxnType
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.components.verticalEdgeFeather
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import kotlin.math.roundToInt

/**
 * Unified Category Manager matching QuickAdd's two-level layout:
 * 1) Expense / Income segmented control
 * 2) Horizontal Main Category pills (+ Add Main pill)
 * 3) Grouped FrostedGlassCard showing ONLY the selected main category's subcategories
 *    with smooth live-gliding ≡ drag-to-reorder, inline subcategory creation, and batch delete.
 */
@Composable
fun CategoryManagerModal(
    state: LedgerlyUiState,
    initialIsIncome: Boolean = false,
    onDismiss: () -> Unit,
    onAddCategory: (isIncome: Boolean, mainName: String, subName: String) -> Unit,
    onReorderCategories: (List<CategoryEntity>) -> Unit,
    onDeleteCategories: (Set<Long>) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val isZh = strings.locale == AppLocale.ZH_TW_TWD
    val density = LocalDensity.current
    val keyboard = LocalSoftwareKeyboardController.current

    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.08f) else colors.surfaceContainerLow.copy(alpha = 0.90f)
    val glassInputTint = if (ext.isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.72f)
    val softRim = colors.outline.copy(alpha = if (ext.isDark) 0.22f else 0.16f)

    var catIncomeMode by remember { mutableStateOf(initialIsIncome) }
    var editMode by remember { mutableStateOf(false) }
    var selectedDeleteIds by remember { mutableStateOf(setOf<Long>()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var showNewMainBar by remember { mutableStateOf(false) }
    var newMainText by remember { mutableStateOf("") }
    var newFirstSubText by remember { mutableStateOf("") }
    var inlineSubText by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }

    val targetType = if (catIncomeMode) TxnType.INCOME else TxnType.EXPENSE
    val rawTypeCats = remember(state.categories, targetType) {
        state.categories
            .filter { it.kind == targetType && !it.archived }
            .sortedBy { it.sortOrder }
    }

    val mainCategories = remember(rawTypeCats) {
        rawTypeCats.filter { it.parentId == null }
    }
    val subsByParentId = remember(rawTypeCats) {
        rawTypeCats.filter { it.parentId != null }.groupBy { it.parentId!! }
    }

    var selectedMainId by remember(catIncomeMode) {
        mutableStateOf(mainCategories.firstOrNull()?.id ?: -1L)
    }
    LaunchedEffect(mainCategories) {
        if (mainCategories.isNotEmpty() && mainCategories.none { it.id == selectedMainId }) {
            selectedMainId = mainCategories.first().id
        }
    }

    val selectedMainEntity = remember(mainCategories, selectedMainId) {
        mainCategories.firstOrNull { it.id == selectedMainId } ?: mainCategories.firstOrNull()
    }
    val selectedMainName = selectedMainEntity?.name.orEmpty()
    val currentSubs = remember(subsByParentId, selectedMainEntity) {
        selectedMainEntity?.let { subsByParentId[it.id].orEmpty() }.orEmpty()
    }
    val currentMainIndex = remember(mainCategories, selectedMainEntity) {
        mainCategories.indexOfFirst { it.id == selectedMainEntity?.id }
    }

    // Drag-to-reorder state for current subcategories — Tree order stays frozen while dragging
    // so Compose never cancels pointer capture mid-gesture; rows glide smoothly via translationY.
    val rowHeightPx = with(density) { 50.dp.toPx() }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragOriginIdx by remember { mutableStateOf(-1) }
    var dragTargetIdx by remember { mutableStateOf(-1) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    fun commitMainOrder(reorderedMains: List<CategoryEntity>) {
        onReorderCategories(reorderedMains.mapIndexed { idx, e -> e.copy(sortOrder = idx) })
    }

    fun commitSubOrder(reorderedSubs: List<CategoryEntity>) {
        onReorderCategories(reorderedSubs.mapIndexed { idx, e -> e.copy(sortOrder = idx) })
    }

    GlassModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header matching QuickAdd's Category Sheet ("類別管理" + Main Add + Edit/Done toggle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isZh) {
                        if (editMode) "編輯分類" else "類別管理"
                    } else {
                        if (editMode) "Edit Categories" else "Categories"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (editMode && selectedDeleteIds.isNotEmpty()) {
                        Surface(
                            onClick = {
                                haptics.tap()
                                showDeleteConfirm = true
                            },
                            shape = CircleShape,
                            color = ext.destructive.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, ext.destructive.copy(alpha = 0.50f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = ext.destructive,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (isZh) "刪除 (${selectedDeleteIds.size})" else "Delete (${selectedDeleteIds.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ext.destructive,
                                )
                            }
                        }
                    }
                    if (editMode) {
                        Surface(
                            onClick = {
                                haptics.tap()
                                showNewMainBar = !showNewMainBar
                            },
                            shape = CircleShape,
                            color = accentPrimary.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, accentPrimary.copy(alpha = 0.50f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = accentPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (isZh) "主分類" else "Group",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentPrimary,
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            haptics.tap()
                            editMode = !editMode
                            if (!editMode) {
                                selectedDeleteIds = emptySet()
                                showNewMainBar = false
                            } else {
                                search = ""
                            }
                        },
                        shape = CircleShape,
                        color = if (editMode) accentPrimary else glassPillTint,
                        border = if (editMode) null else BorderStroke(0.8.dp, softRim),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = if (editMode) accentOnPrimary else colors.onSurface,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (editMode) (if (isZh) "完成" else "Done") else (if (isZh) "編輯" else "Edit"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (editMode) accentOnPrimary else colors.onSurface,
                            )
                        }
                    }
                }
            }

            // Segmented Expense / Income Switch
            GlassSegmentedControl(
                options = listOf(
                    if (isZh) "支出" else "Expense",
                    if (isZh) "收入" else "Income",
                ),
                selectedIndex = if (catIncomeMode) 1 else 0,
                onSelect = { idx ->
                    val nextIncome = idx == 1
                    if (nextIncome != catIncomeMode) {
                        catIncomeMode = nextIncome
                        selectedDeleteIds = emptySet()
                        showNewMainBar = false
                        inlineSubText = ""
                        search = ""
                    }
                },
            )

            // Search bar (when browsing)
            if (!editMode) {
                Surface(
                    shape = CircleShape,
                    color = glassPillTint,
                    border = BorderStroke(0.75.dp, softRim),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (search.isEmpty()) {
                                Text(
                                    text = if (isZh) "搜尋分類" else "Search categories",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                                )
                            }
                            BasicTextField(
                                value = search,
                                onValueChange = { search = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                                cursorBrush = SolidColor(accentPrimary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            // Horizontal Main Category Tabs matching QuickAdd Category Sheet
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalEdgeFeather(leftFade = 6.dp, rightFade = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
                items(mainCategories, key = { "set_cat_main_${it.id}" }) { mainCat ->
                    val isSelected = mainCat.id == selectedMainEntity?.id
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) accentPrimary else glassPillTint,
                        label = "catMgrMainBg",
                    )
                    val pillFg by animateColorAsState(
                        targetValue = if (isSelected) accentOnPrimary else colors.onSurface,
                        label = "catMgrMainFg",
                    )
                    Surface(
                        onClick = {
                            haptics.selection()
                            selectedMainId = mainCat.id
                        },
                        modifier = Modifier.height(38.dp),
                        shape = CircleShape,
                        color = pillBg,
                        border = if (isSelected) null else BorderStroke(0.75.dp, softRim),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = mainCat.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = pillFg,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (!editMode) {
                val filteredSubs = currentSubs.filter {
                    search.isBlank() || it.name.contains(search.trim(), ignoreCase = true)
                }
                val gridRows = ((filteredSubs.size + 2) / 3).coerceIn(1, 4)
                val dynamicGridHeight = (gridRows * 46 + (gridRows - 1) * 8).dp
                if (filteredSubs.isEmpty()) {
                    Text(
                        text = if (isZh) "尚無相符分類" else "No matching categories",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(dynamicGridHeight),
                    ) {
                        lazyGridItems(filteredSubs, key = { "grid_sub_${it.id}" }) { sub ->
                            Surface(
                                onClick = {
                                    haptics.tap()
                                    editMode = true
                                },
                                modifier = Modifier.height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = glassPillTint,
                                border = BorderStroke(0.75.dp, softRim),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = sub.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Main Group Reorder Row + New Group Form
                AnimatedVisibility(
                    visible = showNewMainBar,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    FrostedGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(glassInputTint)
                                        .border(0.75.dp, softRim, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    if (newMainText.isEmpty()) {
                                        Text(
                                            text = if (isZh) "主分類名稱" else "Group name",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                                            maxLines = 1,
                                        )
                                    }
                                    BasicTextField(
                                        value = newMainText,
                                        onValueChange = { newMainText = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.onSurface),
                                        cursorBrush = SolidColor(accentPrimary),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(glassInputTint)
                                        .border(0.75.dp, softRim, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    if (newFirstSubText.isEmpty()) {
                                        Text(
                                            text = if (isZh) "首個子分類" else "Subcategory",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                                            maxLines = 1,
                                        )
                                    }
                                    BasicTextField(
                                        value = newFirstSubText,
                                        onValueChange = { newFirstSubText = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.onSurface),
                                        cursorBrush = SolidColor(accentPrimary),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(onClick = { showNewMainBar = false }) {
                                    Text(if (isZh) "取消" else "Cancel")
                                }
                                Spacer(Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        val m = newMainText.trim()
                                        val s = newFirstSubText.trim().ifBlank { m }
                                        if (m.isNotEmpty()) {
                                            haptics.confirm()
                                            onAddCategory(catIncomeMode, m, s)
                                            newMainText = ""
                                            newFirstSubText = ""
                                            showNewMainBar = false
                                            keyboard?.hide()
                                        }
                                    },
                                    enabled = newMainText.isNotBlank(),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentPrimary,
                                        contentColor = accentOnPrimary,
                                    ),
                                ) {
                                    Text(if (isZh) "新增" else "Add", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Scrollable subcategory edit/reorder list
                val subListScrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalEdgeFeather(
                            topFade = if (subListScrollState.canScrollBackward) 10.dp else 0.dp,
                            bottomFade = 24.dp,
                            fadeTop = subListScrollState.canScrollBackward,
                            fadeBottom = subListScrollState.canScrollForward,
                        )
                        .verticalScroll(subListScrollState),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    currentSubs.forEachIndexed { index, sub ->
                        key(sub.id) {
                            val isDragging = draggingId == sub.id
                            val isChecked = sub.id in selectedDeleteIds
                            val latestIndex by rememberUpdatedState(index)
                            val latestSubs by rememberUpdatedState(currentSubs)

                            val siblingDisplacementPx by animateFloatAsState(
                                targetValue = when {
                                    draggingId == null || isDragging -> 0f
                                    dragOriginIdx in 0 until dragTargetIdx && index in (dragOriginIdx + 1)..dragTargetIdx -> -rowHeightPx
                                    dragOriginIdx > dragTargetIdx && dragTargetIdx >= 0 && index in dragTargetIdx until dragOriginIdx -> rowHeightPx
                                    else -> 0f
                                },
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "catSubShift",
                            )

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .zIndex(if (isDragging) 20f else 0f)
                                    .graphicsLayer {
                                        translationY = if (isDragging) dragOffsetPx else siblingDisplacementPx
                                        scaleX = if (isDragging) 1.02f else 1f
                                        scaleY = if (isDragging) 1.02f else 1f
                                    }
                                    .pointerInput(sub.id) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                haptics.selection()
                                                draggingId = sub.id
                                                dragOriginIdx = latestIndex
                                                dragTargetIdx = latestIndex
                                                dragOffsetPx = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val maxIdx = latestSubs.lastIndex
                                                if (maxIdx > 0) {
                                                    val minOff = -dragOriginIdx * rowHeightPx
                                                    val maxOff = (maxIdx - dragOriginIdx) * rowHeightPx
                                                    dragOffsetPx = (dragOffsetPx + dragAmount.y).coerceIn(minOff, maxOff)
                                                    val deltaSlots = (dragOffsetPx / rowHeightPx).roundToInt()
                                                    val nextTarget = (dragOriginIdx + deltaSlots).coerceIn(0, maxIdx)
                                                    if (nextTarget != dragTargetIdx) {
                                                        dragTargetIdx = nextTarget
                                                        haptics.selection()
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                val from = dragOriginIdx
                                                val to = dragTargetIdx
                                                val snapshot = latestSubs
                                                draggingId = null
                                                dragOriginIdx = -1
                                                dragTargetIdx = -1
                                                dragOffsetPx = 0f
                                                if (from in snapshot.indices && to in snapshot.indices && from != to) {
                                                    val mutable = snapshot.toMutableList()
                                                    val moved = mutable.removeAt(from)
                                                    mutable.add(to, moved)
                                                    commitSubOrder(mutable)
                                                    haptics.confirm()
                                                }
                                            },
                                            onDragCancel = {
                                                draggingId = null
                                                dragOriginIdx = -1
                                                dragTargetIdx = -1
                                                dragOffsetPx = 0f
                                            },
                                        )
                                    }
                                    .clickable {
                                        haptics.selection()
                                        selectedDeleteIds = if (isChecked) {
                                            selectedDeleteIds - sub.id
                                        } else {
                                            selectedDeleteIds + sub.id
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isChecked) ext.destructive.copy(alpha = 0.14f) else glassPillTint,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (isChecked) ext.destructive.copy(alpha = 0.55f) else softRim,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = if (isChecked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isChecked) ext.destructive else colors.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = sub.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = null,
                                        tint = if (isDragging) accentPrimary else colors.onSurfaceVariant.copy(alpha = 0.68f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Inline "+ 新增子分類" bar matching QuickAdd
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = CircleShape,
                        color = glassPillTint,
                        border = BorderStroke(0.75.dp, softRim),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (inlineSubText.isEmpty()) {
                                Text(
                                    text = if (isZh) "+ 新增「$selectedMainName」子分類" else "+ Add $selectedMainName subcategory",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = inlineSubText,
                                onValueChange = { inlineSubText = it },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        val s = inlineSubText.trim()
                                        if (s.isNotEmpty() && selectedMainName.isNotEmpty()) {
                                            haptics.confirm()
                                            onAddCategory(catIncomeMode, selectedMainName, s)
                                            inlineSubText = ""
                                            keyboard?.hide()
                                        }
                                    },
                                ),
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.onSurface),
                                cursorBrush = SolidColor(accentPrimary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            val s = inlineSubText.trim()
                            if (s.isNotEmpty() && selectedMainName.isNotEmpty()) {
                                haptics.confirm()
                                onAddCategory(catIncomeMode, selectedMainName, s)
                                inlineSubText = ""
                                keyboard?.hide()
                            }
                        },
                        enabled = inlineSubText.isNotBlank() && selectedMainName.isNotBlank(),
                        modifier = Modifier.height(42.dp),
                        shape = CircleShape,
                        color = if (inlineSubText.isNotBlank()) accentPrimary else glassPillTint,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (isZh) "新增" else "Add",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (inlineSubText.isNotBlank()) accentOnPrimary else colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }

    if (showDeleteConfirm) {
        GlassModalSheet(
            onDismissRequest = { showDeleteConfirm = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (isZh) "確認刪除類別？" else "Delete Categories?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
                Text(
                    text = if (isZh) "將刪除 ${selectedDeleteIds.size} 個所選子分類，既有交易紀錄仍會保留。"
                    else "Delete ${selectedDeleteIds.size} selected subcategories? Existing transactions remain.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = false },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (isZh) "取消" else "Cancel")
                    }
                    Button(
                        onClick = {
                            haptics.warning()
                            onDeleteCategories(selectedDeleteIds)
                            selectedDeleteIds = emptySet()
                            editMode = false
                            showDeleteConfirm = false
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.destructive,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (isZh) "確認刪除" else "Delete", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
