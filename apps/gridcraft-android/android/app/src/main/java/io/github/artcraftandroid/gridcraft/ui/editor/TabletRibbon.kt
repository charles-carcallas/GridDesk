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

/** Share the phone's command handlers, including their enabled and pressed states. */
internal val ribbonCommands by lazy { TELL_ME_ITEMS.associateBy { it.label } }

@Composable
internal fun TabletRibbon(vm: AppViewModel) {
    val tab = vm.paletteTab.takeIf { it in PALETTE_TABS } ?: "Home"
    val context = vm.contextTab
    Row(Modifier.fillMaxWidth().height(36.dp).background(GridColors.CardSurface).bottomEdge(GridColors.CardBorder)
        .horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        for (label in PALETTE_TABS + listOfNotNull(context)) {
            val contextual = label == context
            val selected = if (contextual) vm.paletteOpen && vm.paletteTab == label else label == tab && (!vm.paletteOpen || vm.paletteTab == tab)
            Column(Modifier.fillMaxHeight().clickable {
                vm.collapsePalette()
                if (label != "Draw" && vm.drawTool.isNotEmpty()) vm.chooseTool("")
                vm.showTab(label)
                if (contextual) vm.paletteOpen = true
            }.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.weight(1f).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                    Text(label, fontSize = 13.sp, maxLines = 1,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected || contextual) GridColors.Accent else GridColors.OnPill)
                }
                Box(Modifier.width(34.dp).height(3.dp).background(if (selected) GridColors.Accent else Color.Transparent))
            }
        }
    }
    LaunchedEffect(tab, vm.info?.revision) {
        if (tab == "Home") vm.loadCanPaste()
        if (tab == "Review") vm.loadHasNotes()
    }
    LaunchedEffect(vm.info?.documentId) { vm.loadThemeFonts() }
    key(tab) {
        Row(Modifier.fillMaxWidth().height(52.dp).background(GridColors.CardSurface).bottomEdge(GridColors.CardBorder)
            .horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            when (tab) {
                "Home" -> HomeCommands(vm)
                "Insert" -> InsertCommands(vm)
                "Draw" -> DrawCommands(vm)
                "Formulas" -> FormulaCommands(vm)
                "Data" -> DataCommands(vm)
                "Review" -> ReviewCommands(vm)
                "View" -> ViewCommands(vm)
            }
            DividerMark()
            Tool("More $tab commands", LucideIcons.Ellipsis.glyph()) {
                vm.showTab(tab)
                vm.paletteOpen = true
            }
        }
    }
}

@Composable
private fun DividerMark() {
    Box(Modifier.padding(horizontal = 4.dp).width(1.dp).height(26.dp).background(GridColors.CardBorder))
}

@Composable
private fun Tool(label: String, glyph: Glyph?, caption: String = "", active: Boolean = false,
    enabled: Boolean = true, arrow: Boolean = false, action: () -> Unit) {
    val ink = when {
        !enabled -> GridColors.Disabled
        active -> GridColors.Accent
        else -> GridColors.OnPill
    }
    Row(Modifier.height(38.dp).widthIn(min = 36.dp).clip(RoundedCornerShape(6.dp))
        .background(if (active) GridColors.AccentSoft else Color.Transparent)
        .clickable(enabled = enabled, onClick = action).semantics { contentDescription = label }
        .padding(horizontal = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically) {
        if (glyph != null) GlyphIcon(glyph, ink, size = 19.dp)
        if (caption.isNotEmpty()) Text(caption, color = ink, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        if (arrow) Icon(LucideIcons.ChevronDown, null, Modifier.size(13.dp), tint = ink)
    }
}

@Composable
private fun Command(vm: AppViewModel, label: String, caption: String = "") {
    val item = ribbonCommands.getValue(label)
    val check = item.control as? TellMeControl.Check
    val active = item.on?.invoke(vm) ?: check?.checked?.invoke(vm) ?: false
    val glyph = item.look?.invoke(vm) ?: item.glyph ?: if (check != null) {
        (if (active) LucideIcons.SquareCheck else LucideIcons.SquareDashedMousePointer).glyph()
    } else null
    Tool(label, glyph, caption.ifEmpty { if (glyph == null) label else "" }, active, item.enabled(vm) && !vm.editing) {
        vm.collapsePalette()
        item.run(vm)
    }
}

@Composable
private fun Picker(vm: AppViewModel, panel: String, icon: Glyph?, caption: String = "") {
    val name = PANEL_TITLES.getValue(panel)
    Tool(name, icon, caption, active = vm.paletteOpen && vm.panels.firstOrNull() == panel,
        enabled = !vm.editing || panel.startsWith("fn:"), arrow = true) {
        if (vm.paletteOpen && vm.panels.firstOrNull() == panel) vm.collapsePalette()
        else if (vm.editing) {
            vm.showPanel("Formulas", panel)
            vm.paletteOpen = true
        } else vm.openPage(panel)
    }
}

@Composable
private fun HomeCommands(vm: AppViewModel) {
    Command(vm, "Paste", "Paste")
    Command(vm, "Cut")
    Command(vm, "Copy")
    DividerMark()
    FontDropdown(vm, size = false)
    FontDropdown(vm, size = true)
    Command(vm, "Bold")
    Command(vm, "Italic")
    Command(vm, "Underline")
    Command(vm, "Strikethrough")
    Picker(vm, "borders", Glyph.Border("all"))
    Picker(vm, "fillColor", ribbonCommands.getValue("Fill Color").look?.invoke(vm))
    Picker(vm, "fontColor", ribbonCommands.getValue("Font Color").look?.invoke(vm))
    DividerMark()
    Command(vm, "Align Left")
    Command(vm, "Center")
    Command(vm, "Align Right")
    Command(vm, "Wrap Text")
    Command(vm, "Merge & Center", "Merge")
    DividerMark()
    Picker(vm, "numberFormat", LucideIcons.Hash.glyph(), vm.format?.numberKind?.ifBlank { null } ?: "General")
    Command(vm, "Decrease Decimal")
    Command(vm, "Increase Decimal")
    DividerMark()
    Picker(vm, "autoSum", LucideIcons.Sigma.glyph(), "AutoSum")
    Picker(vm, "sortFilter", LucideIcons.ArrowUpDown.glyph(), "Sort & Filter")
    Command(vm, "Find", "Find")
    Picker(vm, "cellStyles", LucideIcons.SwatchBook.glyph(), "Styles")
    Picker(vm, "insertDelete", LucideIcons.Table.glyph(), "Cells")
    Picker(vm, "cellSize", LucideIcons.ArrowLeftRight.glyph(), "Size")
    Picker(vm, "clear", LucideIcons.Eraser.glyph(), "Clear")
}

@Composable
private fun InsertCommands(vm: AppViewModel) {
    Command(vm, "Insert Table", "Table")
    Picker(vm, "pictures", LucideIcons.Image.glyph(), "Pictures")
    Picker(vm, "shapes", LucideIcons.Shapes.glyph(), "Shapes")
    Command(vm, "Insert Text Box", "Text Box")
    DividerMark()
    Picker(vm, "insertChart", LucideIcons.ChartColumn.glyph(), "Chart")
    Picker(vm, "recommendedCharts", LucideIcons.ChartColumn.glyph(), "Recommended")
    DividerMark()
    Command(vm, "Insert Comment", "Comment")
    Command(vm, "Checkbox", "Checkbox")
    Picker(vm, "links", LucideIcons.Link.glyph(), "Link")
}

@Composable
private fun DrawCommands(vm: AppViewModel) {
    Tool("Select", LucideIcons.Pointer.glyph(), "Select", vm.drawTool.isEmpty()) { vm.chooseTool("") }
    Tool("Eraser", LucideIcons.Eraser.glyph(), "Eraser", vm.drawTool == "eraser") {
        vm.chooseTool(if (vm.drawTool == "eraser") "" else "eraser")
    }
    DividerMark()
    vm.pens.forEachIndexed { i, pen ->
        val held = vm.drawTool == "pen" && vm.penIndex == i
        PenButton(pen, held) { if (held) vm.openPage("pen") else vm.pickPen(i) }
    }
    DividerMark()
    Picker(vm, "addPen", LucideIcons.Plus.glyph(), "Add pen")
    Picker(vm, "pen", LucideIcons.PenTool.glyph(), "Color & thickness")
}

@Composable
private fun FormulaCommands(vm: AppViewModel) {
    Tool("Insert function", Glyph.Letters("fx", italic = true), "Insert Function",
        enabled = vm.selectedObject == null && vm.selection?.editable != false) { vm.insertFunction() }
    Picker(vm, "autoSum", LucideIcons.Sigma.glyph(), "AutoSum")
    DividerMark()
    Picker(vm, "fn:Recent", LucideIcons.History.glyph(), "Recent")
    for (category in listOf("Financial", "Logical", "Text", "DateTime", "Lookup", "MathTrig", "Statistical")) {
        val panel = "fn:$category"
        Picker(vm, panel, null, PANEL_TITLES.getValue(panel))
    }
    DividerMark()
    Command(vm, "Calculate Now", "Calculate Now")
}

@Composable
private fun DataCommands(vm: AppViewModel) {
    Command(vm, "Sort Ascending", "Ascending")
    Command(vm, "Sort Descending", "Descending")
    DividerMark()
    Command(vm, "Add or Remove Filters", "Filter")
    Command(vm, "Clear All Filters", "Clear")
    Command(vm, "Reapply All", "Reapply")
    DividerMark()
    Command(vm, "Show Detail", "Show Detail")
    Command(vm, "Hide Detail", "Hide Detail")
    if (vm.pivotInfo != null) Command(vm, "Refresh", "Refresh Pivot")
}

@Composable
private fun ReviewCommands(vm: AppViewModel) {
    Command(vm, "Insert Comment", "New Comment")
    Command(vm, "Show Comments", "Show Comments")
    Command(vm, "Convert All Notes", "Convert All Notes")
    DividerMark()
    Command(vm, "Find", "Find")
    Command(vm, "Replace", "Replace")
}

@Composable
private fun ViewCommands(vm: AppViewModel) {
    val sheetLabel = if (vm.darkSheet) "Light Sheet" else "Dark Sheet"
    Tool(sheetLabel, LucideIcons.Palette.glyph(), sheetLabel, active = vm.darkSheet, action = vm::toggleDarkSheet)
    DividerMark()
    Command(vm, "Show Formula Bar", "Formula Bar")
    Command(vm, "Show Gridlines", "Gridlines")
    Command(vm, "Show Headings", "Headings")
    Command(vm, "Toggle Sheet Right-to-Left Direction", "Right-to-Left")
    DividerMark()
    Picker(vm, "freeze", LucideIcons.PanelsTopLeft.glyph(), "Freeze Panes")
    Command(vm, "Zoom Out")
    Tool("Reset zoom", null, "100%") { vm.zoom = 1f }
    Command(vm, "Zoom In")
}
