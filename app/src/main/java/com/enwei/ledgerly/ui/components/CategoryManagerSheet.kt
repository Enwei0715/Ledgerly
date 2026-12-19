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
import androidx.compose.ui.unit.sp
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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header matching QuickAdd's Category Sheet ("類別管理" + Main Add + Edit/Done toggle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editMode) {
                        strings.tr("編輯分類", "Edit Categories", "カテゴリ編集")
                    } else {
                        strings.tr("類別管理", "Categories", "カテゴリ管理")
                    },
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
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
                                    maxLines = 1,
                                    softWrap = false,
                                    text = strings.tr("刪除 (${selectedDeleteIds.size})", "Delete (${selectedDeleteIds.size})", "削除 (${selectedDeleteIds.size})"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ext.destructive,
                                )
                            }
                        }
                    }
                    if (editMode && selectedDeleteIds.isEmpty()) {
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
                                    maxLines = 1,
                                    softWrap = false,
                                    text = strings.tr("主分類", "Group", "大分類"),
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
                                maxLines = 1,
                                softWrap = false,
                                text = if (editMode) (strings.tr("完成", "Done", "完了")) else (strings.tr("編輯", "Edit", "編集")),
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
                    strings.tr("支出", "Expense", "支出"),
                    strings.tr("收入", "Income", "収入"),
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

            // Search bar (when browsing)；編輯時換成同高的說明，下面的分類不會跳
            if (editMode) {
                Box(Modifier.fillMaxWidth().height(42.dp), contentAlignment = Alignment.CenterStart) {
                    Text(
                        text = strings.tr("點選要刪除的分類，長按拖曳排序", "Tap to select for deleting, hold and drag to reorder", "タップで選択、長押しでドラッグして並べ替え"),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            } else {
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
                                    text = strings.tr("搜尋分類", "Search categories", "分類を検索"),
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

            // 主分類一列、子分類三欄格（和記一筆選分類同一套）：長按進入編輯並選取，按住拖曳排序，編輯中點一下加選
            val toggleSel: (Long) -> Unit = { id ->
                selectedDeleteIds = if (id in selectedDeleteIds) selectedDeleteIds - id else selectedDeleteIds + id
            }
            val enterEdit: (EditChip) -> Unit = {
                if (!editMode) {
                    editMode = true
                    search = ""
                }
            }
            val mainChips = remember(mainCategories) { mainCategories.map { EditChip("m${it.id}", it.id, it.name) } }
            ReorderableChips(
                items = mainChips,
                editMode = editMode,
                selected = selectedDeleteIds,
                grid = false,
                activeKey = selectedMainEntity?.let { "m${it.id}" },
                accent = accentPrimary,
                onAccent = accentOnPrimary,
                fg = colors.onSurface,
                pillTint = glassPillTint,
                rim = SolidColor(softRim),
                moreText = { "" },
                onTap = { c ->
                    val id = c.id ?: return@ReorderableChips
                    haptics.selection()
                    // 編輯中：點別的主分類是切過去看它的子分類，再點一次目前這個才是選取
                    if (editMode && id == selectedMainEntity?.id) toggleSel(id) else selectedMainId = id
                },
                onLongPress = { c -> enterEdit(c); c.id?.let { selectedMainId = it } },
                onReorder = { list ->
                    val byId = mainCategories.associateBy { it.id }
                    commitMainOrder(list.mapNotNull { it.id?.let(byId::get) })
                },
                onDropNoMove = { c -> c.id?.let { if (it !in selectedDeleteIds) toggleSel(it) } },
                onMoved = { c -> c.id?.let { selectedDeleteIds = selectedDeleteIds - it } },
            )

            if (editMode) {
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
                                            text = strings.tr("主分類名稱", "Group name", "大分類名"),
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
                                            text = strings.tr("首個子分類", "Subcategory", "最初の小分類"),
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
                                    Text(strings.tr("取消", "Cancel", "キャンセル"))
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
                                    Text(strings.tr("新增", "Add", "追加"), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            val subChips = remember(currentSubs, search, editMode) {
                currentSubs
                    .filter { editMode || search.isBlank() || it.name.contains(search.trim(), ignoreCase = true) }
                    .map { EditChip("s${it.id}", it.id, it.name) }
            }
            if (subChips.isEmpty()) {
                Text(
                    text = if (editMode || search.isBlank()) strings.tr("「$selectedMainName」還沒有子分類", "No subcategories in $selectedMainName yet", "「$selectedMainName」に小分類はまだありません")
                    else strings.tr("尚無相符分類", "No matching categories", "一致する分類がありません"),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                ReorderableChips(
                    items = subChips,
                    editMode = editMode,
                    selected = selectedDeleteIds,
                    grid = true,
                    activeKey = null,
                    accent = accentPrimary,
                    onAccent = accentOnPrimary,
                    fg = colors.onSurface,
                    pillTint = glassPillTint,
                    rim = SolidColor(softRim),
                    maxGridRows = 4,
                    moreText = { n -> if (n > 0) strings.tr("往下還有 $n 個", "$n more below", "下にあと $n 件") else strings.tr("往下還有更多", "More below", "下にまだあります") },
                    onTap = { c -> if (editMode) c.id?.let(toggleSel) },
                    onLongPress = enterEdit,
                    onReorder = { list ->
                        val byId = currentSubs.associateBy { it.id }
                        commitSubOrder(list.mapNotNull { it.id?.let(byId::get) })
                    },
                    onDropNoMove = { c -> c.id?.let { if (it !in selectedDeleteIds) toggleSel(it) } },
                    onMoved = { c -> c.id?.let { selectedDeleteIds = selectedDeleteIds - it } },
                )
            }

            if (editMode) {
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
                                FitText(
                                    text = strings.tr("+ 新增「$selectedMainName」子分類", "+ Add $selectedMainName subcategory", "+「$selectedMainName」に小分類を追加"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.72f),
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
                                text = strings.tr("新增", "Add", "追加"),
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
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = strings.tr("確認刪除類別？", "Delete Categories?", "分類を削除しますか？"),
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp),
                    color = colors.onSurface,
                )
                Text(
                    text = if (state.categories.any { it.id in selectedDeleteIds && it.parentId == null }) {
                        strings.tr("將刪除 ${selectedDeleteIds.size} 個分類，主分類底下的子分類會一起刪除，已記下的交易會保留。", "Delete ${selectedDeleteIds.size} categories? Subcategories of a main category go too. Existing entries are kept.", "${selectedDeleteIds.size} 個の分類を削除します。大分類の小分類も一緒に削除され、記録済みの取引は残ります。")
                    } else {
                        strings.tr("將刪除 ${selectedDeleteIds.size} 個分類，已記下的交易會保留。", "Delete ${selectedDeleteIds.size} categories? Existing entries are kept.", "${selectedDeleteIds.size} 個の分類を削除します。記録済みの取引は残ります。")
                    },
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
                        Text(strings.tr("取消", "Cancel", "キャンセル"))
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
                        Text(strings.tr("確認刪除", "Delete", "削除"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
