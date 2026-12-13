package io.github.artcraftandroid.gridcraft.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artcraftandroid.gridcraft.ui.AppViewModel
import io.github.artcraftandroid.gridcraft.ui.GridColors
import io.github.artcraftandroid.gridcraft.ui.LucideIcons
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.artcraftandroid.gridcraft.core.CellRange
import io.github.artcraftandroid.gridcraft.core.SelectionStats
import kotlin.math.roundToInt

private val DeskGreen = Color(0xFF1E8A4C)

@Composable
internal fun TabletEditor(vm: AppViewModel) {
    var collapsed by rememberSaveable { mutableStateOf(false) }
    val tellMe = vm.paletteOpen && vm.tellMeOpen && vm.panels.isEmpty()
    val shapeText = vm.editingShapeText != null
    val pane = vm.pickingList || vm.filterAt != null || vm.commentsOpen || vm.paletteOpen
    BoxWithConstraints(Modifier.fillMaxSize().background(DeskGreen).statusBarsPadding()
        .background(GridColors.Bar).navigationBarsPadding().imePadding()) {
        val short = maxHeight < 460.dp
        val paneWidth = (maxWidth * 0.39f).coerceIn(344.dp, 440.dp)
        Column(Modifier.fillMaxSize()) {
            TabletTitleBar(vm, collapsed) { collapsed = !collapsed }
            if (vm.findOpen) FindBar(vm)
            else if (!collapsed && !shapeText && !vm.cropping && !(short && (vm.editing || pane))) TabletRibbon(vm)
            if (!shapeText && !vm.cropping && (vm.showFormulaBar || vm.editing)) FormulaBar(vm, tablet = true)
            Row(Modifier.weight(1f).fillMaxWidth()) {
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    GridView(vm, Modifier.fillMaxSize())
                    if (vm.editing && !vm.paletteOpen) {
                        Column(Modifier.align(Alignment.TopStart).widthIn(max = 560.dp).verticalScroll(rememberScrollState())) {
                            FunctionSuggestions(vm)
                            ListSuggestions(vm)
                            SignatureTip(vm)
                        }
                    } else if (!pane && !vm.editing) {
                        Box(Modifier.align(Alignment.BottomEnd).widthIn(max = 390.dp)) {
                            if (vm.comment != null) CommentCard(vm) else InputMessage(vm)
                        }
                    }
                }
                if (pane && !tellMe) {
                    Box(Modifier.width(1.dp).fillMaxHeight().background(GridColors.CardBorder))
                    Box(Modifier.width(paneWidth).fillMaxHeight().background(GridColors.Surface)) {
                        when {
                            vm.pickingList -> ValidationSheet(vm)
                            vm.filterAt != null -> FilterSheet(vm)
                            vm.paletteOpen -> PaletteSheet(vm, Modifier.fillMaxSize())
                            vm.commentsOpen -> CommentsPane(vm)
                        }
                    }
                }
            }
            if (vm.editing && vm.keypad && !vm.paletteOpen) Keypad(vm)
            if (shapeText) CommandBar(vm)
            SheetsBar(vm, tablet = true)
            TabletStatusBar(vm)
        }
    }
    EditorDialog(vm)
    vm.renaming?.let { RenameDialog(vm, it) }
    if (tellMe) TabletTellMe(vm)
}

@Composable
private fun TabletTitleBar(vm: AppViewModel, collapsed: Boolean, toggle: () -> Unit) {
    val editing = vm.editing || vm.editingShapeText != null
    val badge = workbookBadge(vm.hasFile, vm.readOnlyFile, vm.info?.dirty == true, editing)
    BoxWithConstraints(Modifier.fillMaxWidth().height(44.dp).background(DeskGreen)) {
        val labels = maxWidth >= 870.dp
        Row(Modifier.fillMaxSize().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            TitleButton(LucideIcons.ArrowLeft, "Back to Home") {
                if (editing) vm.tell("Finish editing before closing the workbook.") else vm.closeWorkbook()
            }
            TabletFileMenu(vm, enabled = !editing)
            Box(Modifier.padding(horizontal = 6.dp).width(1.dp).height(18.dp).background(Color.White.copy(alpha = 0.32f)))
            TitleButton(LucideIcons.Undo2, "Undo", enabled = !editing && vm.info?.canUndo == true, action = vm::undo)
            TitleButton(LucideIcons.Redo2, "Redo", enabled = !editing && vm.info?.canRedo == true, action = vm::redo)
            Row(Modifier.weight(1f).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(vm.fileName.ifBlank { "Workbook" }, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                    color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Text(badge, color = Color.White, fontSize = 11.sp, maxLines = 1,
                    modifier = Modifier.padding(start = 8.dp).background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp))
            }
            TitleButton(LucideIcons.Lightbulb, "Tell Me", labels, !editing) {
                vm.closeFind()
                vm.collapsePalette()
                vm.paletteOpen = true
                vm.tellMeOpen = true
            }
            TitleButton(LucideIcons.MessageSquare, "Comments", labels, !editing, vm.commentsOpen) {
                vm.collapsePalette()
                vm.showComments(!vm.commentsOpen)
            }
            TabletShareMenu(vm, labels, enabled = !editing)
            TitleButton(if (collapsed) LucideIcons.ChevronDown else LucideIcons.ChevronUp,
                if (collapsed) "Expand ribbon" else "Collapse ribbon", action = toggle)
        }
    }
}

@Composable
internal fun TitleButton(icon: ImageVector, label: String, showLabel: Boolean = false,
    enabled: Boolean = true, pressed: Boolean = false, action: () -> Unit) {
    val ink = Color.White.copy(alpha = if (enabled) 1f else 0.48f)
    Row(Modifier.height(38.dp).widthIn(min = 40.dp).clip(RoundedCornerShape(7.dp))
        .background(if (pressed) Color.White.copy(alpha = 0.18f) else Color.Transparent)
        .clickable(enabled = enabled, onClick = action).padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Icon(icon, if (showLabel) null else label, Modifier.size(19.dp), tint = ink)
        if (showLabel) Text(label, Modifier.padding(start = 6.dp), color = ink, fontSize = 13.sp, maxLines = 1)
    }
}

internal fun workbookBadge(hasFile: Boolean, readOnly: Boolean, dirty: Boolean, editing: Boolean): String = when {
    editing || dirty -> "Draft"
    readOnly -> "Read-only"
    hasFile -> "Saved"
    else -> "Draft"
}

internal fun rangeAddress(range: CellRange): String {
    fun ref(row: UInt, col: UInt) = columnLetters(col.toInt()) + (row.toLong() + 1)
    val start = ref(range.firstRow, range.firstCol)
    val end = ref(range.lastRow, range.lastCol)
    return if (start == end) start else "$start:$end"
}

private fun address(vm: AppViewModel): String {
    val sel = vm.selection ?: return "A1"
    return sel.ranges.lastOrNull()?.let(::rangeAddress) ?: (columnLetters(sel.activeCol.toInt()) + (sel.activeRow.toLong() + 1))
}

@Composable
internal fun TabletNameBox(vm: AppViewModel) {
    Row(Modifier.width(136.dp).height(40.dp).background(GridColors.CardSurface)
        .clickable(enabled = !vm.editing) { vm.dialog = "goTo" }
        .semantics { contentDescription = "Go to cell or range" }.padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(address(vm), Modifier.weight(1f), fontSize = 13.sp, color = GridColors.OnPill,
            fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Icon(LucideIcons.ChevronDown, null, Modifier.size(14.dp), tint = GridColors.MutedText)
    }
    Box(Modifier.width(1.dp).height(40.dp).background(GridColors.BarEdge))
}

internal fun selectionFigures(stats: SelectionStats?): List<String> = buildList {
    if (stats == null) return@buildList
    add("Count  ${stats.count}")
    if (stats.numeric > 0uL) {
        add("Sum  ${stats.sum}")
        add("Average  ${stats.average}")
        add("Min  ${stats.min}")
        add("Max  ${stats.max}")
    }
}

@Composable
private fun TabletStatusBar(vm: AppViewModel) {
    val info = vm.info ?: return
    val mode = when {
        vm.editing || vm.editingShapeText != null -> "Editing"
        vm.cropping -> "Crop"
        vm.drawTool.isNotEmpty() -> if (vm.drawTool == "eraser") "Erase" else "Draw"
        vm.formatPainting -> "Format Painter"
        vm.selectedObject != null -> vm.contextTab ?: "Object"
        else -> "Ready"
    }
    val extra = (vm.selection?.ranges?.size ?: 0) - 1
    val summary = address(vm) + if (extra > 0) " +$extra" else ""
    Row(Modifier.fillMaxWidth().height(48.dp).background(GridColors.CardSurface).topEdge(GridColors.CardBorder)
        .padding(start = 12.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(mode, color = GridColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text("Sheet ${info.activeSheet.toLong() + 1} of ${info.sheets.size}", Modifier.padding(horizontal = 12.dp),
            color = GridColors.MutedText, fontSize = 12.sp)
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(15.dp)) {
            if (vm.selectedObject == null) {
                Text(summary, color = GridColors.OnPill, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                if (!vm.editing) for (value in selectionFigures(vm.stats)) {
                    Text(value, color = GridColors.OnPill, fontSize = 12.sp)
                }
            }
        }
        BarButton(LucideIcons.Minus.glyph(), GridColors.OnPill, { vm.zoom = stepZoom(vm.zoom, -10) },
            width = 48.dp, height = 48.dp, iconSize = 19.dp, enabled = vm.zoom > 0.1f, label = "Zoom out")
        Text("${(vm.zoom * 100).roundToInt()}%", color = GridColors.OnPill, fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 6.dp))
        BarButton(LucideIcons.Plus.glyph(), GridColors.OnPill, { vm.zoom = stepZoom(vm.zoom, 10) },
            width = 48.dp, height = 48.dp, iconSize = 19.dp, enabled = vm.zoom < 4f, label = "Zoom in")
        Text("Reset", color = GridColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.height(48.dp).clickable { vm.zoom = 1f }.wrapContentHeight().padding(horizontal = 12.dp))
    }
}
