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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.window.Dialog

@Composable
internal fun TabletFileMenu(vm: AppViewModel, enabled: Boolean) {
    var open by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(false) }
    val createPdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) {
        if (it != null) vm.exportPdf(it)
    }
    Box {
        Row(Modifier.height(32.dp).background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(7.dp))
            .clickable(enabled = enabled) { open = true }.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("File", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Icon(LucideIcons.ChevronDown, null, Modifier.padding(start = 4.dp).size(14.dp), tint = Color.White)
        }
        DropdownMenu(open, onDismissRequest = { open = false }, modifier = Modifier.width(230.dp)) {
            @Composable fun item(label: String, icon: ImageVector, action: () -> Unit) {
                DropdownMenuItem(text = { Text(label, fontSize = 14.sp) },
                    leadingIcon = { Icon(icon, null, Modifier.size(19.dp), tint = GridColors.Accent) },
                    onClick = { open = false; action() })
            }
            item("New", LucideIcons.FilePlus2) { vm.startTab = "New"; vm.closeWorkbook() }
            item("Open", LucideIcons.FolderOpen) { vm.startTab = "Open"; vm.closeWorkbook() }
            HorizontalDivider()
            item("Save", LucideIcons.Save, vm::save)
            item("Save As", LucideIcons.FilePenLine, vm::saveCopy)
            item("Export PDF", LucideIcons.FileDown) {
                val sheet = vm.info?.let { it.sheets.getOrNull(it.activeSheet.toInt())?.name }
                createPdf.launch(listOfNotNull(vm.fileName, sheet).joinToString(" - ") + ".pdf")
            }
            item("Print", LucideIcons.Printer) { vm.dialog = "print" }
            HorizontalDivider()
            item("Workbook Info", LucideIcons.Info) { details = true }
            item("Settings", LucideIcons.Settings, vm::openSettings)
        }
    }
    if (details) {
        val info = vm.info
        AlertDialog(onDismissRequest = { details = false },
            title = { Text("Workbook Info") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(vm.fileName, fontWeight = FontWeight.SemiBold)
                    Text("Active sheet   " + info?.let { it.sheets.getOrNull(it.activeSheet.toInt())?.name }.orEmpty())
                    Text("Sheets   ${info?.sheets?.size ?: 0}")
                    Text("Workbook structure   " + if (info?.structureLocked == true) "Protected" else "Unlocked")
                    Text("AutoSave   " + when {
                        !vm.hasFile -> "Save an XLSX copy to enable"
                        vm.autoSaveOn -> "On"
                        else -> "Off"
                    })
                    Text("PDF export includes the active sheet.", color = GridColors.MutedText, fontSize = 13.sp)
                }
            },
            confirmButton = { TextButton(onClick = { details = false }) { Text("Close") } })
    }
}

@Composable
internal fun TabletShareMenu(vm: AppViewModel, labels: Boolean, enabled: Boolean) {
    var open by remember { mutableStateOf(false) }
    Box {
        TitleButton(LucideIcons.Share2, "Share", labels, enabled) { open = true }
        DropdownMenu(open, { open = false }) {
            DropdownMenuItem(text = { Text("Share workbook") }, onClick = { open = false; vm.share("xlsx") })
            DropdownMenuItem(text = { Text("Share sheet as PDF") }, onClick = { open = false; vm.share("pdf") })
        }
    }
}

@Composable
internal fun TabletTellMe(vm: AppViewModel) {
    Dialog(onDismissRequest = vm::collapsePalette) {
        Surface(shape = RoundedCornerShape(16.dp), color = GridColors.Surface) {
            Column {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Tell Me", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = GridColors.OnPill)
                    BarButton(LucideIcons.X.glyph(), GridColors.OnPill, vm::collapsePalette, label = "Close Tell Me")
                }
                TellMeSheet(vm, Modifier.fillMaxWidth(), tablet = true)
            }
        }
    }
}

@Composable
internal fun FontDropdown(vm: AppViewModel, size: Boolean) {
    var open by remember { mutableStateOf(false) }
    val value = if (size) sizeLabel(vm.format?.size ?: 11f) else vm.format?.font?.ifBlank { null } ?: "Font"
    Box {
        Row(Modifier.width(if (size) 62.dp else 136.dp).height(34.dp)
            .background(GridColors.SurfaceElevated, RoundedCornerShape(6.dp)).clickable { open = true }
            .semantics { contentDescription = if (size) "Font size" else "Font family" }.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(value, Modifier.weight(1f), color = GridColors.OnPill, maxLines = 1,
                overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
            Icon(LucideIcons.ChevronDown, null, Modifier.size(14.dp), tint = GridColors.MutedText)
        }
        DropdownMenu(open, { open = false }, modifier = Modifier.heightIn(max = 350.dp)) {
            val choices = if (size) SIZES.map(::sizeLabel) else (vm.themeFonts + FONTS).distinct()
            for (choice in choices) {
                DropdownMenuItem(text = {
                    Text(choice, fontSize = 14.sp, color = if (choice == value) GridColors.Accent else GridColors.OnPill)
                }, onClick = {
                    open = false
                    if (size) vm.command("home.fontSize", json("size" to choice.toDouble()))
                    else vm.command("home.fontName", json("name" to choice))
                })
            }
        }
    }
}
