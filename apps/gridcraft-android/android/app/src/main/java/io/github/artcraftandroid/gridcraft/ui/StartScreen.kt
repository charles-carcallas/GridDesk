package io.github.artcraftandroid.gridcraft.ui

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import io.github.artcraftandroid.gridcraft.R
import io.github.artcraftandroid.gridcraft.engine.FolderCrumb
import io.github.artcraftandroid.gridcraft.engine.FolderEntry
import io.github.artcraftandroid.gridcraft.engine.PinnedFolder
import io.github.artcraftandroid.gridcraft.engine.RecentFile
import io.github.artcraftandroid.gridcraft.engine.RecentFiles

private enum class HomeSection { Start, Settings }
private enum class WorkbookFilterTab { Recent, Favorites }

private data class TemplateSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
)

private val CORE_TEMPLATES = listOf(
    TemplateSpec("", "Blank workbook", "Start with an empty sheet", Color(0xFF1E8A4C)),
    TemplateSpec("budget", "Household Budget", "Income and expenses", Color(0xFF1B5EC9)),
    TemplateSpec("sales", "Quarterly Sales", "Compare sales by quarter", Color(0xFFB95724)),
    TemplateSpec("grades", "Gradebook", "Track student grades", Color(0xFF7C3AED)),
)

@Composable
fun StartScreen(vm: AppViewModel, onOpen: () -> Unit, onAddFolder: () -> Unit) {
    var section by rememberSaveable { mutableStateOf(HomeSection.Start) }
    var docFilter by rememberSaveable { mutableStateOf(WorkbookFilterTab.Recent) }
    var query by rememberSaveable(vm.activeFolder?.treeUri, vm.folderTrail.lastOrNull()?.documentId) { mutableStateOf("") }
    var showTemplatesDialog by rememberSaveable { mutableStateOf(false) }

    // Tell Me can return to Home with a pending New or Open command.
    LaunchedEffect(vm.startTab) {
        val action = vm.startTab
        vm.startTab = "Home"
        when (action) {
            "New" -> showTemplatesDialog = true
            "Open" -> onOpen()
        }
    }

    BackHandler(enabled = showTemplatesDialog || query.isNotEmpty() || vm.activeFolder != null || section == HomeSection.Settings) {
        when {
            showTemplatesDialog -> showTemplatesDialog = false
            section == HomeSection.Settings -> section = HomeSection.Start
            query.isNotEmpty() -> query = ""
            vm.activeFolder != null -> vm.navigateFolderUp()
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(GridColors.HomeBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val landscape = maxWidth > maxHeight && maxWidth >= 600.dp && maxHeight >= 340.dp
        val wide = landscape && maxWidth >= 880.dp && maxHeight >= 530.dp
        val compact = maxHeight < 530.dp
        Row(Modifier.fillMaxSize()) {
            if (landscape) LeftNavigationRail(section) { section = it }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (section) {
                        HomeSection.Start -> StartMainContent(
                            vm = vm,
                            isLandscapeTablet = landscape,
                            wide = wide,
                            compact = compact,
                            query = query,
                            onQueryChange = { query = it },
                            docFilter = docFilter,
                            onDocFilterChange = {
                                vm.closeFolder()
                                docFilter = it
                            },
                            onOpen = onOpen,
                            onAddFolder = onAddFolder,
                            onMoreTemplates = { showTemplatesDialog = true },
                        )
                        HomeSection.Settings -> {
                            val version = remember(vm.engine) {
                                runCatching { io.github.artcraftandroid.gridcraft.core.engineVersion() }.getOrDefault("")
                            }
                            SettingsContent(vm, version, Modifier.fillMaxSize())
                        }
                    }
                }
                if (!landscape) PortraitBottomBar(section) { section = it }
            }
        }

        if (showTemplatesDialog) {
            TemplatesModal(
                enabled = vm.engine != null,
                onPick = { templateId ->
                    showTemplatesDialog = false
                    vm.newWorkbook(templateId)
                },
                onDismiss = { showTemplatesDialog = false },
            )
        }
    }
}

@Composable
private fun LeftNavigationRail(selected: HomeSection, onSelect: (HomeSection) -> Unit) {
    Column(
        Modifier
            .width(96.dp)
            .fillMaxHeight()
            .background(GridColors.CardSurface)
            .border(width = 0.dp, color = Color.Transparent),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // GridDesk brand mark
                Image(
                    painter = painterResource(R.drawable.ic_launcher_tile),
                    contentDescription = "GridDesk",
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)),
                )
                Text(
                    "GridDesk",
                    color = GridColors.OnPill,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 5.dp, bottom = 18.dp),
                )

                RailNavItem(
                    label = "Start",
                    icon = GridDeskIcons.Home,
                    selected = selected == HomeSection.Start,
                    onClick = { onSelect(HomeSection.Start) },
                )
                Spacer(Modifier.height(6.dp))
                RailNavItem(
                    label = "Settings",
                    icon = LucideIcons.Settings,
                    selected = selected == HomeSection.Settings,
                    onClick = { onSelect(HomeSection.Settings) },
                )

                Spacer(Modifier.weight(1f))

                // Desk Suite family strip
                Box(Modifier.fillMaxWidth().height(1.dp).background(GridColors.CardBorder))
                Spacer(Modifier.height(10.dp))
                Text(
                    "DESK SUITE",
                    color = GridColors.MutedText,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SuiteDot("P", Color(0xFF1B5EC9), active = false)
                    SuiteDot("G", Color(0xFF1E8A4C), active = true)
                    SuiteDot("S", Color(0xFFD65B26), active = false)
                    SuiteDot("D", Color(0xFFC9303E), active = false)
                }
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(GridColors.CardBorder))
        }
    }
}

@Composable
private fun SuiteDot(letter: String, color: Color, active: Boolean) {
    Box(
        Modifier
            .size(16.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) color else color.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(letter, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RailNavItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) GridColors.AccentSoft else Color.Transparent
    val fg = if (selected) GridColors.Accent else GridColors.MutedText
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(22.dp))
        Text(label, color = fg, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

@Composable
private fun PortraitBottomBar(selected: HomeSection, onSelect: (HomeSection) -> Unit) {
    Column(Modifier.fillMaxWidth().background(GridColors.CardSurface)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(GridColors.CardBorder))
        Row(
            Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PortraitNavButton(
                label = "Start",
                icon = GridDeskIcons.Home,
                selected = selected == HomeSection.Start,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(HomeSection.Start) },
            )
            PortraitNavButton(
                label = "Settings",
                icon = LucideIcons.Settings,
                selected = selected == HomeSection.Settings,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(HomeSection.Settings) },
            )
        }
    }
}

@Composable
private fun PortraitNavButton(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val fg = if (selected) GridColors.Accent else GridColors.MutedText
    Row(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) GridColors.AccentSoft else Color.Transparent)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = fg, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

@Composable
private fun StartMainContent(
    vm: AppViewModel,
    isLandscapeTablet: Boolean,
    wide: Boolean,
    compact: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    docFilter: WorkbookFilterTab,
    onDocFilterChange: (WorkbookFilterTab) -> Unit,
    onOpen: () -> Unit,
    onAddFolder: () -> Unit,
    onMoreTemplates: () -> Unit,
) {
    val engineReady = vm.engine != null
    val activeFolder = vm.activeFolder
    val favoriteCount = remember(vm.recent) { vm.recent.count { it.starred } }
    val filteredDocs = remember(vm.recent, docFilter, query) {
        RecentFiles.filtered(vm.recent, docFilter == WorkbookFilterTab.Favorites, query)
    }
    val filteredFolderEntries = remember(vm.folderEntries, query) {
        if (query.isBlank()) vm.folderEntries
        else vm.folderEntries.filter { it.name.contains(query, ignoreCase = true) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = if (isLandscapeTablet) 20.dp else 14.dp, vertical = if (compact) 6.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 14.dp),
    ) {
        // The portrait layout has no rail, so the brand mark goes beside search.
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!isLandscapeTablet) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_tile),
                    contentDescription = "GridDesk",
                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)),
                )
            }
            SearchPillBar(
                query = query,
                placeholder = if (activeFolder != null) {
                    "Search inside ${vm.folderTrail.lastOrNull()?.name ?: activeFolder.name}…"
                } else {
                    "Search workbooks in Recent or Favorites…"
                },
                onQueryChange = onQueryChange,
                modifier = Modifier.weight(1f),
            )
        }

        val selectFolder: (PinnedFolder) -> Unit = { folder ->
            if (activeFolder?.treeUri == folder.treeUri) vm.closeFolder() else vm.openFolder(folder)
        }
        if (!compact || (activeFolder == null && query.isBlank())) {
            Row(
                Modifier.fillMaxWidth().height(if (wide) 148.dp else if (compact) 50.dp else 116.dp),
                horizontalArrangement = Arrangement.spacedBy(if (wide) 12.dp else 8.dp),
            ) {
                val card = if (wide) Modifier.width(132.dp) else Modifier.weight(1f)
                QuickActionCard("New Workbook", LucideIcons.Plus, engineReady, compact, { vm.newWorkbook() }, card)
                QuickActionCard("Open Workbook", LucideIcons.FolderOpen, true, compact, onOpen, card)
                QuickActionCard("Templates", LucideIcons.Table, engineReady, compact, onMoreTemplates, card)
                if (wide) {
                    LandscapeBrowsePanel(
                        folders = vm.pinnedFolders,
                        activeFolder = activeFolder,
                        onAddFolder = onAddFolder,
                        onSelectFolder = selectFolder,
                        onUnpinFolder = { vm.unpinFolder(it.treeUri) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
        if (!wide && (!compact || activeFolder == null)) {
            PortraitBrowseStrip(vm.pinnedFolders, activeFolder, onAddFolder, selectFolder)
        }

        // Both tabs leave the folder browser.
        SegmentedDocToggle(
            selected = if (activeFolder == null) docFilter else null,
            favoriteCount = favoriteCount,
            onSelect = onDocFilterChange,
        )


        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (activeFolder != null) {
                FolderBrowserArea(
                    folder = activeFolder,
                    trail = vm.folderTrail,
                    entries = filteredFolderEntries,
                    loading = vm.folderLoading,
                    error = vm.folderError,
                    hasActiveQuery = query.isNotBlank(),
                    onClearQuery = { onQueryChange("") },
                    onNavigateUp = vm::navigateFolderUp,
                    onNavigateCrumb = vm::navigateFolderTo,
                    onRefresh = vm::refreshActiveFolder,
                    onOpenEntry = vm::openFolderEntry,
                    onUnpin = { vm.unpinFolder(activeFolder.treeUri) },
                    onReaddFolder = onAddFolder,
                    onClose = vm::closeFolder,
                )
            } else {
                WorkbookListArea(
                    vm = vm,
                    files = filteredDocs,
                    docFilter = docFilter,
                    hasActiveQuery = query.isNotBlank(),
                    onClearFilters = { onQueryChange("") },
                    onOpen = onOpen,
                    onNewSample = { vm.newWorkbook("budget") },
                    onNewBlank = { vm.newWorkbook() },
                )
            }
        }
    }
}

@Composable
private fun SearchPillBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .height(46.dp)
            .clip(RoundedCornerShape(23.dp))
            .background(GridColors.CardSurface)
            .border(1.dp, GridColors.CardBorder, RoundedCornerShape(23.dp))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(LucideIcons.Search, contentDescription = "Search", tint = GridColors.MutedText, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    placeholder,
                    color = GridColors.MutedText,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = GridColors.OnPill, fontSize = 14.sp),
                cursorBrush = SolidColor(GridColors.Accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(LucideIcons.X, contentDescription = "Clear search", tint = GridColors.MutedText, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    icon: ImageVector,
    enabled: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val accent = if (enabled) GridColors.Accent else GridColors.Disabled
    Column(
        modifier.fillMaxHeight()
            .clip(RoundedCornerShape(14.dp))
            .background(GridColors.CardSurface)
            .border(1.dp, GridColors.CardBorder, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (!compact) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(GridColors.AccentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(10.dp))
        }
        Text(
            title,
            color = if (enabled) GridColors.OnPill else GridColors.Disabled,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LandscapeBrowsePanel(
    folders: List<PinnedFolder>,
    activeFolder: PinnedFolder?,
    onAddFolder: () -> Unit,
    onSelectFolder: (PinnedFolder) -> Unit,
    onUnpinFolder: (PinnedFolder) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(GridColors.CardSurface)
            .border(1.dp, GridColors.CardBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Browse Folders", color = GridColors.MutedText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(
                if (folders.isEmpty()) "Pin a folder" else "${folders.size} pinned",
                color = GridColors.MutedText,
                fontSize = 11.sp,
            )
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Primary Add Folder tile (SAF OpenDocumentTree)
            Column(
                Modifier
                    .width(98.dp)
                    .height(84.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GridColors.AccentSoft)
                    .clickable(onClick = onAddFolder)
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(GridDeskIcons.FolderPlus, contentDescription = "Add Folder", tint = GridColors.Accent, modifier = Modifier.size(24.dp))
                Spacer(Modifier.height(6.dp))
                Text("Add Folder", color = GridColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }

            if (folders.isEmpty()) {
                Column(
                    Modifier
                        .height(84.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GridColors.SurfaceElevated)
                        .clickable(onClick = onAddFolder)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        "Pin a school or project folder",
                        color = GridColors.OnPill,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Browse subfolders and open spreadsheets here.",
                        color = GridColors.MutedText,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                    )
                }
            } else {
                for (folder in folders) {
                    val active = activeFolder?.treeUri == folder.treeUri
                    var menu by remember(folder.treeUri) { mutableStateOf(false) }
                    Box {
                        Column(
                            Modifier
                                .width(108.dp)
                                .height(84.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) GridColors.Accent else GridColors.SurfaceElevated)
                                .border(
                                    width = if (active) 0.dp else 1.dp,
                                    color = if (active) Color.Transparent else GridColors.CardBorder,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { onSelectFolder(folder) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                GridDeskIcons.Folder,
                                contentDescription = folder.name,
                                tint = if (active) Color.White else GridColors.Accent,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                folder.name,
                                color = if (active) Color.White else GridColors.OnPill,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable { menu = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                LucideIcons.EllipsisVertical,
                                contentDescription = "Folder options",
                                tint = if (active) Color.White.copy(alpha = 0.85f) else GridColors.MutedText,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text("Open folder") },
                                onClick = {
                                    menu = false
                                    onSelectFolder(folder)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Unpin folder") },
                                onClick = {
                                    menu = false
                                    onUnpinFolder(folder)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortraitBrowseStrip(
    folders: List<PinnedFolder>,
    activeFolder: PinnedFolder?,
    onAddFolder: () -> Unit,
    onSelectFolder: (PinnedFolder) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GridColors.CardSurface)
            .border(1.dp, GridColors.CardBorder, RoundedCornerShape(14.dp))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(GridColors.AccentSoft)
                .clickable(onClick = onAddFolder)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(GridDeskIcons.FolderPlus, contentDescription = "Add Folder", tint = GridColors.Accent, modifier = Modifier.size(18.dp))
            Text("Add Folder", color = GridColors.Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        if (folders.isEmpty()) {
            Text(
                "Pin a folder to browse workbooks here",
                color = GridColors.MutedText,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        } else {
            for (folder in folders) {
                val active = activeFolder?.treeUri == folder.treeUri
                Row(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) GridColors.Accent else GridColors.SurfaceElevated)
                        .clickable { onSelectFolder(folder) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        GridDeskIcons.Folder,
                        contentDescription = null,
                        tint = if (active) Color.White else GridColors.Accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        folder.name,
                        color = if (active) Color.White else GridColors.OnPill,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun SegmentedDocToggle(
    selected: WorkbookFilterTab?,
    favoriteCount: Int,
    onSelect: (WorkbookFilterTab) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(GridColors.CardSurface)
            .border(1.dp, GridColors.CardBorder, RoundedCornerShape(22.dp))
            .padding(4.dp),
    ) {
        SegmentButton(
            label = "Recent",
            selected = selected == WorkbookFilterTab.Recent,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(WorkbookFilterTab.Recent) },
        )
        SegmentButton(
            label = if (favoriteCount > 0) "Favorites ($favoriteCount)" else "Favorites",
            selected = selected == WorkbookFilterTab.Favorites,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(WorkbookFilterTab.Favorites) },
        )
    }
}

@Composable
private fun FolderBrowserArea(
    folder: PinnedFolder,
    trail: List<FolderCrumb>,
    entries: List<FolderEntry>,
    loading: Boolean,
    error: String?,
    hasActiveQuery: Boolean,
    onClearQuery: () -> Unit,
    onNavigateUp: () -> Unit,
    onNavigateCrumb: (Int) -> Unit,
    onRefresh: () -> Unit,
    onOpenEntry: (FolderEntry) -> Unit,
    onUnpin: () -> Unit,
    onReaddFolder: () -> Unit,
    onClose: () -> Unit,
) {
    val dirCount = entries.count { it.isDirectory }
    val docCount = entries.size - dirCount
    val countLabel = buildList {
        if (dirCount > 0) add("$dirCount ${if (dirCount == 1) "folder" else "folders"}")
        if (docCount > 0) add("$docCount ${if (docCount == 1) "workbook" else "workbooks"}")
    }.joinToString(" · ").ifEmpty { "Empty" }

    Column(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(GridColors.CardSurface)
            .border(1.dp, GridColors.CardBorder, RoundedCornerShape(14.dp)),
    ) {
        // Folder Browser Header (breadcrumbs + actions)
        Row(
            Modifier
                .fillMaxWidth()
                .background(GridColors.SurfaceElevated)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (trail.size > 1) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNavigateUp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(LucideIcons.ArrowLeft, contentDescription = "Up one folder", tint = GridColors.OnPill, modifier = Modifier.size(18.dp))
                }
            } else {
                Icon(GridDeskIcons.Folder, contentDescription = null, tint = GridColors.Accent, modifier = Modifier.size(20.dp))
            }

            // Keep the current subfolder visible as a long path grows.
            val crumbs = rememberScrollState()
            LaunchedEffect(trail, crumbs.maxValue) { crumbs.scrollTo(crumbs.maxValue) }
            Row(
                Modifier.weight(1f).horizontalScroll(crumbs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                trail.forEachIndexed { idx, crumb ->
                    val isLast = idx == trail.lastIndex
                    Text(
                        crumb.name,
                        color = if (isLast) GridColors.OnPill else GridColors.Accent,
                        fontSize = 14.sp,
                        fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = !isLast) { onNavigateCrumb(idx) }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                    if (!isLast) {
                        Icon(LucideIcons.ChevronRight, contentDescription = null, tint = GridColors.MutedText, modifier = Modifier.size(14.dp))
                    }
                }
                if (!loading && error == null && trail.size == 1 && androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600) {
                    Text(
                        "· $countLabel",
                        color = GridColors.MutedText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }

            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRefresh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(GridDeskIcons.RefreshCw, contentDescription = "Refresh folder", tint = GridColors.MutedText, modifier = Modifier.size(16.dp))
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onUnpin)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Text("Unpin", color = GridColors.MutedText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(LucideIcons.X, contentDescription = "Close folder", tint = GridColors.MutedText, modifier = Modifier.size(17.dp))
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(GridColors.CardBorder))

        // Body
        when {
            loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Loading ${folder.name}…", color = GridColors.MutedText, fontSize = 14.sp)
                }
            }
            error != null -> {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(GridDeskIcons.Folder, contentDescription = null, tint = GridColors.MutedText, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(error, color = GridColors.OnPill, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        EmptyActionChip("Pick Folder Again", primary = true, onClick = onReaddFolder)
                        EmptyActionChip("Unpin", primary = false, onClick = onUnpin)
                    }
                }
            }
            entries.isEmpty() -> {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        if (hasActiveQuery) LucideIcons.Search else GridDeskIcons.Folder,
                        contentDescription = null,
                        tint = GridColors.MutedText,
                        modifier = Modifier.size(32.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (hasActiveQuery) "No matching items in this folder." else "No workbooks in this folder yet.",
                        color = GridColors.OnPill,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (hasActiveQuery) "Clear your search to see everything in ${trail.lastOrNull()?.name ?: folder.name}."
                        else "Supports XLSX, XLS, ODS, CSV and TSV.",
                        color = GridColors.MutedText,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                    if (hasActiveQuery) {
                        Spacer(Modifier.height(14.dp))
                        EmptyActionChip("Clear Search", primary = true, onClick = onClearQuery)
                    }
                }
            }
            else -> {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(entries, key = { it.documentId }) { entry ->
                        FolderEntryRow(entry = entry, onClick = { onOpenEntry(entry) })
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderEntryRow(entry: FolderEntry, onClick: () -> Unit) {
    val ext = entry.name.substringAfterLast('.', "").uppercase().take(4).ifEmpty { "XLSX" }
    val sizeText = remember(entry.sizeBytes) {
        when {
            entry.sizeBytes <= 0L -> null
            entry.sizeBytes < 1024L -> "${entry.sizeBytes} B"
            entry.sizeBytes < 1024L * 1024L -> "${entry.sizeBytes / 1024L} KB"
            else -> String.format("%.1f MB", entry.sizeBytes / (1024f * 1024f))
        }
    }
    val dateText = remember(entry.lastModified) {
        if (entry.lastModified > 0L) {
            DateUtils.getRelativeTimeSpanString(entry.lastModified, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
        } else null
    }
    val meta = if (entry.isDirectory) {
        "Folder"
    } else {
        listOfNotNull(dateText, sizeText).joinToString(" · ").ifEmpty { ext }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GridColors.HomeBg)
            .border(1.dp, GridColors.CardBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (entry.isDirectory) {
            Box(
                Modifier
                    .size(40.dp, 40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(GridColors.AccentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(GridDeskIcons.Folder, contentDescription = null, tint = GridColors.Accent, modifier = Modifier.size(20.dp))
            }
        } else {
            Box(
                Modifier
                    .size(40.dp, 44.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(GridColors.AccentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(ext, color = GridColors.Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (entry.isDirectory) entry.name else entry.name.substringBeforeLast('.', entry.name),
                color = GridColors.OnPill,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                meta,
                color = GridColors.MutedText,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (entry.isDirectory) {
            Icon(LucideIcons.ChevronRight, contentDescription = null, tint = GridColors.MutedText, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SegmentButton(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) GridColors.Accent else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) Color.White else GridColors.MutedText,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Today, Yesterday, This week, Earlier. */
private fun groupOf(time: Long): String {
    val zone = java.time.ZoneId.systemDefault()
    val date = java.time.Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
    val days = (java.time.LocalDate.now(zone).toEpochDay() - date.toEpochDay()).toInt()
    return when {
        days <= 0 -> "Today"
        days == 1 -> "Yesterday"
        days < 7 -> "This week"
        else -> "Earlier"
    }
}

@Composable
private fun WorkbookListArea(
    vm: AppViewModel,
    files: List<RecentFile>,
    docFilter: WorkbookFilterTab,
    hasActiveQuery: Boolean,
    onClearFilters: () -> Unit,
    onOpen: () -> Unit,
    onNewSample: () -> Unit,
    onNewBlank: () -> Unit,
) {
    if (files.isEmpty()) {
        Column(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .background(GridColors.CardSurface)
                .border(1.dp, GridColors.CardBorder, RoundedCornerShape(14.dp))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                if (docFilter == WorkbookFilterTab.Favorites) GridDeskIcons.StarOutline else LucideIcons.Table,
                contentDescription = null,
                tint = GridColors.MutedText,
                modifier = Modifier.size(34.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                when {
                    hasActiveQuery -> "No matching workbooks found."
                    docFilter == WorkbookFilterTab.Favorites -> "No favorite workbooks yet."
                    else -> "Workbooks you open will show up here."
                },
                color = GridColors.OnPill,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                when {
                    hasActiveQuery -> "Try a different search term or clear your filter."
                    docFilter == WorkbookFilterTab.Favorites -> "Star a recent workbook to see it here."
                    else -> "Open a workbook or try the Household Budget template."
                },
                color = GridColors.MutedText,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasActiveQuery) {
                    EmptyActionChip("Clear Filters", primary = true, onClick = onClearFilters)
                } else if (docFilter == WorkbookFilterTab.Recent) {
                    EmptyActionChip("Open Workbook", primary = true, onClick = onOpen)
                    if (vm.engine != null) {
                        EmptyActionChip("New Workbook", primary = false, onClick = onNewBlank)
                        EmptyActionChip("Try Budget", primary = false, onClick = onNewSample)
                    }
                }
            }
        }
        return
    }

    val groups = files.groupBy { groupOf(it.opened) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (docFilter == WorkbookFilterTab.Favorites) {
            items(files, key = { "fav-${it.uri}" }) { r -> WorkbookRowCard(vm, r) }
        } else {
            for (g in listOf("Today", "Yesterday", "This week", "Earlier")) {
                val list = groups[g] ?: continue
                item(key = "h-$g") {
                    Text(
                        g,
                        color = GridColors.MutedText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 2.dp),
                    )
                }
                items(list, key = { it.uri }) { r -> WorkbookRowCard(vm, r) }
            }
        }
    }
}

@Composable
private fun EmptyActionChip(label: String, primary: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (primary) GridColors.Accent else GridColors.SurfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(
            label,
            color = if (primary) Color.White else GridColors.OnPill,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun WorkbookRowCard(vm: AppViewModel, r: RecentFile) {
    var menu by remember { mutableStateOf(false) }
    val ext = r.name.substringAfterLast('.', "").uppercase().take(4).ifEmpty { "XLSX" }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GridColors.CardSurface)
            .border(1.dp, GridColors.CardBorder, RoundedCornerShape(12.dp))
            .clickable { vm.openRecent(r) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp, 44.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(GridColors.AccentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Text(ext, color = GridColors.Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                r.name.substringBeforeLast('.', r.name),
                color = GridColors.OnPill,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                r.place.ifBlank { "This device" },
                color = GridColors.MutedText,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        // One-tap Star toggle for Favorites
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable { vm.starRecent(r.uri, !r.starred) }
                .semantics { contentDescription = if (r.starred) "Remove from Favorites" else "Add to Favorites" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (r.starred) GridDeskIcons.StarFilled else GridDeskIcons.StarOutline,
                contentDescription = null,
                tint = if (r.starred) GridColors.FavoriteGold else GridColors.MutedText,
                modifier = Modifier.size(20.dp),
            )
        }
        Box {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { menu = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(LucideIcons.EllipsisVertical, contentDescription = "More options", tint = GridColors.MutedText, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(if (r.starred) "Remove from Favorites" else "Add to Favorites") },
                    onClick = {
                        menu = false
                        vm.starRecent(r.uri, !r.starred)
                    },
                )
                DropdownMenuItem(
                    text = { Text("Remove from list") },
                    onClick = {
                        menu = false
                        vm.removeRecent(r.uri)
                    },
                )
            }
        }
    }
}

@Composable
private fun TemplatesModal(enabled: Boolean, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = GridColors.CardSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, GridColors.CardBorder, RoundedCornerShape(18.dp)),
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("New from Template", color = GridColors.OnPill, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(LucideIcons.X, contentDescription = "Close", tint = GridColors.MutedText, modifier = Modifier.size(18.dp))
                    }
                }

                val rows = CORE_TEMPLATES.chunked(if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600) 2 else 1)
                for (pair in rows) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (tpl in pair) {
                            Row(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GridColors.SurfaceElevated)
                                    .border(1.dp, GridColors.CardBorder, RoundedCornerShape(12.dp))
                                    .clickable(enabled = enabled) { onPick(tpl.id) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(34.dp, 40.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(tpl.accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        if (tpl.id.isEmpty()) LucideIcons.FilePlus2 else LucideIcons.Table,
                                        contentDescription = null,
                                        tint = tpl.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(tpl.title, color = GridColors.OnPill, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(tpl.subtitle, color = GridColors.MutedText, fontSize = 11.sp, maxLines = 2, lineHeight = 14.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
