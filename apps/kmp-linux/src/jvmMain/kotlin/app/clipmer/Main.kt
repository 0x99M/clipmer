package app.clipmer

import androidx.compose.foundation.LocalScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.clipmer.platform.Persistence
import app.clipmer.platform.Profile
import app.clipmer.platform.ShortcutRegistrar
import app.clipmer.platform.SingleInstance
import app.clipmer.platform.ToggleChannel
import app.clipmer.ui.BackButton
import app.clipmer.ui.BackupMode
import app.clipmer.ui.BackupOverlay
import app.clipmer.ui.ClipmerTheme
import app.clipmer.ui.Dimens
import app.clipmer.ui.DragStrip
import app.clipmer.ui.EmptyState
import app.clipmer.ui.EntryMenu
import app.clipmer.ui.EntryMenuView
import app.clipmer.ui.Fab
import app.clipmer.ui.FilterMenu
import app.clipmer.ui.FolderFilterEmpty
import app.clipmer.ui.FolderTabs
import app.clipmer.ui.FoldersScreen
import app.clipmer.ui.FoldersUpgradeCard
import app.clipmer.ui.HeaderBar
import app.clipmer.ui.HistoryRow
import app.clipmer.ui.LoadMoreRow
import app.clipmer.ui.LocalPalette
import app.clipmer.ui.Palette
import app.clipmer.ui.SearchBar
import app.clipmer.ui.SettingsModel
import app.clipmer.ui.SettingsScreen
import app.clipmer.ui.SettingsTab
import app.clipmer.ui.TypeScale
import app.clipmer.ui.ViewerOverlay
import com.kdroid.composetray.tray.api.Tray
import java.awt.Desktop
import java.awt.Dimension
import java.awt.FileDialog
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.net.URI
import kotlin.system.exitProcess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.swing.Swing

/** COLLAPSED_SIZE / EXPANDED_SIZE in main.js. */
private const val MIN_WIDTH = 380
private const val MIN_HEIGHT = 500
private const val EXPANDED_WIDTH = 800
private const val EXPANDED_HEIGHT = 900

fun main() {
    val profile = Profile.current()

    // A losing instance must touch nothing: no config write, no tray, no FIFO.
    val instance = SingleInstance(profile)
    if (!instance.acquire()) {
        println("${profile.displayName} is already running; asking it to show.")
        instance.signalExisting()
        exitProcess(0)
    }

    banner(profile)
    trayDiagnostics()

    // Dispatchers.Swing is the AWT/Skia event thread. State the UI reads must be
    // mutated there, so the poller and the persistence debounce both live on it.
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Swing)
    val persistence = Persistence(profile.dataFile, scope)
    val state = AppState(profile, persistence, scope)
    val toggle = ToggleChannel(profile)
    state.shortcuts = ShortcutRegistrar(profile, toggle)

    // Clipboard capture is the whole point of the app, so it starts before any
    // OS-integration work that might fail. Each of those is independently
    // guarded: a broken shortcut, a missing gsettings, or a refused tray must
    // degrade to "that feature is off", never to "the app silently stopped
    // recording anything".
    state.poller.start()
    state.windowVisible = !profile.isProduction

    for ((label, step) in listOf<Pair<String, () -> Unit>>(
        "toggle channel" to {
            toggle.start { command ->
                scope.launch {
                    // second-instance deliberately shows rather than toggles:
                    // clicking a launcher icon while the window is already up
                    // should not read as the app being dead.
                    if (command == "show") {
                        state.windowVisible = true
                    } else {
                        state.windowVisible = !state.windowVisible
                    }
                }
            }
        },
        "global shortcut" to { state.shortcuts.register(state.shortcut) },
    )) {
        runCatching { step() }.onFailure {
            System.err.println("Startup step failed ($label): ${it.message}")
        }
    }

    Runtime.getRuntime().addShutdownHook(Thread {
        runCatching { runBlocking { state.flush() } }
        runCatching { toggle.stop() }
        runCatching { state.shortcuts.unregister() }
        runCatching { instance.close() }
    })

    application { ClipmerApp(state, toggle) }
}

@Composable
private fun ApplicationScope.ClipmerApp(state: AppState, toggle: ToggleChannel) {
    val palette = remember(state.theme, state.accentColor) {
        Palette.forTheme(state.theme).withAccent(state.accentColor)
    }
    val typeScale = remember(state.fontSize) { TypeScale(state.fontSize) }

    // Compose's own Tray() is java.awt.SystemTray, the XEmbed tray GNOME dropped
    // in 3.26 — it does not appear on this desktop. This library speaks D-Bus
    // StatusNotifierItem instead, which is what the Electron build gets from
    // libayatana-appindicator.
    //
    // The iconPath overload, which the library marks deprecated in favour of the
    // composable/Painter ones. Those crash on this Compose version:
    //
    //   NoSuchMethodError: org.jetbrains.skia.Image.encodeToData$default
    //     at ComposableIconUtils.renderComposableToPngBytes
    //
    // ComposeNativeTray 1.3.3 is compiled against a different Skiko than Compose
    // 1.12.2 bundles, so every path that renders an icon to PNG is an ABI
    // mismatch. iconPath never renders anything — it already has a file — so it
    // is the one that works. Worth knowing before depending on this library: its
    // recommended API is broken against the current Compose release, and the
    // coupling is to Skiko rather than to anything either project versions
    // visibly.
    @Suppress("DEPRECATION")
    Tray(
        iconPath = trayIconPath(),
        tooltip = state.profile.displayName,
        primaryAction = { state.windowVisible = !state.windowVisible },
    ) {
        Item("Show/Hide") { state.windowVisible = !state.windowVisible }
        // Says "unsaved" because clearing keeps folder members. There is no
        // confirmation step from the tray, so the label carries the caveat.
        Item("Clear Unsaved History") { state.clearHistory() }
        Divider()
        Item("Quit") {
            runCatching { runBlocking { state.flush() } }
            toggle.stop()
            state.shortcuts.unregister()
            exitApplication()
        }
    }

    val windowState = rememberWindowState(
        width = (state.savedSize?.width ?: MIN_WIDTH).dp,
        height = (state.savedSize?.height ?: MIN_HEIGHT).dp,
        position = state.savedPosition
            ?.let { WindowPosition(it.x.dp, it.y.dp) }
            ?: WindowPosition.PlatformDefault,
    )
    val searchFocus = remember { FocusRequester() }

    Window(
        // Never closes. Only Quit from the tray menu ends the process.
        onCloseRequest = { state.hide() },
        state = windowState,
        visible = state.windowVisible,
        title = state.profile.displayName,
        undecorated = true,
        transparent = false,
        alwaysOnTop = true,
        resizable = true,
        onKeyEvent = { event -> handleKey(event, state, searchFocus) },
    ) {
        LaunchedEffect(window) {
            window.minimumSize = Dimension(MIN_WIDTH, MIN_HEIGHT)
            // Hide on blur. Required by the project rules: without it an
            // always-on-top list of SSH commands and connection strings stays
            // pinned over whatever the user switches to — including a screen
            // share.
            //
            // Suppressed while Settings or Folders is open, matching main.js: a
            // native dialog blurs us, and the list is covered anyway, so the
            // privacy reason for hiding does not apply there.
            window.addWindowFocusListener(object : WindowAdapter() {
                override fun windowLostFocus(e: WindowEvent?) {
                    if (!state.windowVisible) return
                    if (state.view != AppState.View.LIST) return
                    if (state.anyOverlayOpen) return
                    // The position is saved by the hide below rather than here,
                    // so that every route out records it and not just this one.
                    state.hide()
                }
            })
        }

        // Port of the visibilitychange handler plus showWindow()/hideWindow().
        LaunchedEffect(Unit) {
            var shownOnce = false
            snapshotFlow { state.windowVisible }.collect { visible ->
                if (!visible) {
                    // hideWindow() is deliberately the only route out in main.js —
                    // blur, Escape, auto-paste and the tray all go through it — so
                    // that the position is recorded however the window was
                    // dismissed, not only when it lost focus. The guard is for
                    // startup: the production profile starts hidden, and that first
                    // emission would otherwise bank an unplaced window's
                    // coordinates over the ones already on disk.
                    if (shownOnce) {
                        state.rememberBounds(window.x, window.y, window.width, window.height)
                    }
                    return@collect
                }
                shownOnce = true
                // showWindow(). The on-screen test is why the saved position is
                // not simply trusted: a position recorded on a monitor that has
                // since been unplugged would be restored onto empty space, taking
                // the drag handle with it and leaving no way to fetch the window
                // back.
                val saved = state.savedPosition?.takeIf { state.rememberPosition }
                if (saved != null && isOnAttachedScreen(saved.x, saved.y)) {
                    window.setLocation(saved.x, saved.y)
                } else {
                    window.setLocationRelativeTo(null)
                }
                state.onWindowShown()
                if (state.view == AppState.View.LIST) {
                    runCatching { searchFocus.requestFocus() }
                }
            }
        }
        LaunchedEffect(Unit) {
            // toggle-expand is the only thing in main.js that re-centres the
            // window, and it re-centres only because 800x900 has to be put
            // somewhere. A keyed effect would also fire on first composition,
            // which re-centred at every startup and so threw away the position
            // the window had been dragged to; drop(1) leaves only real changes.
            snapshotFlow { state.expanded }.drop(1).collect { expanded ->
                val w = if (expanded) EXPANDED_WIDTH else state.savedSize?.width ?: MIN_WIDTH
                val h = if (expanded) EXPANDED_HEIGHT else state.savedSize?.height ?: MIN_HEIGHT
                // 800x900 applied unconditionally put y at -79 on a 1366x768
                // laptop, pushing the only draggable surface above the top of the
                // screen and leaving the window unmovable. Clamp to the screen
                // instead.
                val screen = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .maximumWindowBounds
                window.setSize(minOf(w, screen.width), minOf(h, screen.height))
                window.setLocationRelativeTo(null)
            }
        }

        // Carried down to the drag regions: moving the window needs the AWT
        // window, and this scope is the only thing that has it.
        val windowScope = this
        ClipmerTheme(palette, typeScale) {
            AppContent(windowScope, state, searchFocus)
        }
    }
}

/** showWindow()'s display test, which setPosition on its own does not make. */
private fun isOnAttachedScreen(x: Int, y: Int): Boolean =
    java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.any {
        it.defaultConfiguration.bounds.contains(x, y)
    }

/**
 * `-webkit-app-region: drag`.
 *
 * The move starts on a press that nothing nested inside has claimed, so a
 * control in the chrome keeps its click and `noWindowDrag` carves out the rest.
 * On the JetBrains Runtime this hands the drag to the window manager; anywhere
 * else it repositions the window from the pointer's screen coordinates, which is
 * what the packaged build gets, its runtime being jlinked from a plain JDK.
 */
@Composable
private fun DragRegion(
    windowScope: FrameWindowScope,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (enabled) with(windowScope) { WindowDraggableArea(content = content) } else content()
}

@Composable
private fun AppContent(
    windowScope: FrameWindowScope,
    state: AppState,
    searchFocus: FocusRequester,
) {
    val p = LocalPalette.current

    Box(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(Dimens.windowRadius))
            .background(p.surfaceBase)
            .border(1.dp, p.borderDefault, RoundedCornerShape(Dimens.windowRadius)),
    ) {
        Column(Modifier.fillMaxSize()) {
            // #drag-strip / #header sit above the view switch because that is
            // where the renderer keeps them. toggleSettings() and
            // toggleFoldersView() hide #search-bar, the list, #fab and
            // #folder-tabs and nothing else, so the headerbar — and with it the
            // only way to move an undecorated window — stays up in Settings and
            // Folders too. body.minimal hides the header and promotes the drag
            // strip in its place.
            DragRegion(windowScope) {
                if (state.minimalView) {
                    DragStrip()
                } else {
                    HeaderBar(
                        entryCount = state.sourceData().size,
                        expanded = state.expanded,
                        onToggleExpand = { state.expanded = !state.expanded },
                    )
                }
            }

            when (state.view) {
                AppState.View.SETTINGS -> SettingsPane(state)
                AppState.View.FOLDERS -> FoldersPane(state)
                AppState.View.LIST -> ListPane(windowScope, state, searchFocus)
            }
        }

        // #fab is hidden while Settings or Folders is open; those views carry
        // their own round back button in the same corner instead.
        when (state.view) {
            AppState.View.LIST -> Fab(
                onFolders = { state.openFolders() },
                onSettings = { state.openSettings() },
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
            )
            else -> BackButton(
                onClick = { state.backToList() },
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
            )
        }

        // Stands in for the renderer's alert() — there is no native modal here.
        state.toast?.let { line ->
            Text(
                line,
                color = p.onAccent,
                fontSize = (state.fontSize - 3).sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(p.accent)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }

        // Both overlays are `position: fixed; inset: 0` in the CSS, so they are
        // drawn last and cover everything, including the folder strip.
        state.viewerEntry?.let { entry ->
            ViewerOverlay(
                entry = entry,
                revealed = state.viewerRevealed,
                onToggleReveal = { state.toggleViewerReveal() },
                onCopy = {
                    state.copyToClipboard(entry.id)
                    state.closeViewer()
                    state.hide()
                },
                onClose = { state.closeViewer() },
            )
        }

        state.backupMode?.let { mode ->
            BackupOverlay(
                mode = mode,
                meta = state.backupMeta,
                password = state.backupPassword,
                confirmPassword = state.backupConfirmPassword,
                replaceMode = state.backupReplaceMode,
                error = state.backupError,
                busy = state.backupBusy,
                onPassword = { state.backupPassword = it },
                onConfirmPassword = { state.backupConfirmPassword = it },
                onReplaceMode = { state.backupReplaceMode = it },
                onSubmit = { state.submitBackup(::pickSavePath) },
                onClose = { state.closeBackupOverlay() },
            )
        }
    }
}

@Composable
private fun ColumnScope.ListPane(
    windowScope: FrameWindowScope,
    state: AppState,
    searchFocus: FocusRequester,
) {
    val p = LocalPalette.current
    val entries = state.currentEntries()
    val listState = rememberLazyListState()

    // body.minimal #search-bar is a drag region as well: with the header hidden
    // the only other handle is an 8px strip. The field, the mode badge and the
    // filter button are carved back out of it.
    DragRegion(windowScope, enabled = state.minimalView) {
        SearchBar(
            query = state.query,
            onQueryChange = { state.updateQuery(it) },
            notesMode = state.notesMode,
            onToggleMode = { state.toggleSearchMode() },
            filterActive = state.activeFilter != "all",
            filterCount = state.filterCount(),
            onFilterClick = { state.filterMenuOpen = !state.filterMenuOpen },
            searchFocus = searchFocus,
            filterMenuOpen = state.filterMenuOpen,
            filterMenu = {
                FilterMenu(
                    groups = state.groups,
                    activeFilter = state.activeFilter,
                    onSelect = { state.setFilter(it); state.filterMenuOpen = false },
                )
            },
        )
    }

    FolderTabs(
        groups = state.groups,
        history = state.history,
        activeFilter = state.activeFilter,
        onSelect = { state.setFilter(it) },
    )

    // A folder filter with nothing in it gets a contextual empty state, not the
    // generic "Nothing copied yet".
    if (entries.isEmpty() && state.query.isBlank() && state.activeFilter != "all") {
        Box(Modifier.weight(1f)) {
            if (!state.isPro) {
                FoldersUpgradeCard(onBuy = ::openProPage)
            } else {
                FolderFilterEmpty(
                    state.groups.firstOrNull { it.id == state.activeFilter }?.name ?: "this folder",
                )
            }
        }
        return
    }

    if (entries.isEmpty()) {
        Box(Modifier.weight(1f)) { EmptyState() }
        return
    }

    val shown = entries.take(state.visibleCount)
    val remaining = entries.size - shown.size

    Box(Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            // itemsIndexed, not items + indexOf: the index is what selectedIndex
            // compares against, and indexOf would be a linear scan per row.
            itemsIndexed(shown, key = { _, e -> e.id }) { index, entry ->
                HistoryRow(
                    entry = entry,
                    memberGroups = state.groupsFor(entry),
                    selected = index == state.selectedIndex,
                    isPro = state.isPro,
                    expanded = state.expanded,
                    onClick = { state.selectEntry(entry.id) },
                    onActionsClick = { state.openEntryMenu(entry) },
                    onNoteChange = { state.updateNote(entry.id, it) },
                    onNoteCommit = { state.commitNote() },
                    onChipClick = { group -> state.removeFromGroup(group.id, entry.id) },
                    menuOpen = state.entryMenuTarget?.id == entry.id,
                    menu = {
                        EntryMenu(
                            entry = entry,
                            groups = state.groups,
                            isPro = state.isPro,
                            view = state.entryMenuView,
                            onView = { state.entryMenuView = it },
                            onAddToFolder = { state.addToGroup(it.id, entry.id) },
                            onRemoveFromFolder = { state.removeFromGroup(it.id, entry.id) },
                            onCreateFolderAndAdd = { name ->
                                state.createGroup(name)?.let { state.addToGroup(it, entry.id) }
                            },
                            onOpenViewer = { state.openViewer(entry) },
                            onToggleHidden = {
                                state.setHidden(entry.id, !entry.hidden)
                                state.closeEntryMenu()
                            },
                            onDelete = {
                                state.deleteEntry(entry.id)
                                state.closeEntryMenu()
                            },
                            onBuyPro = ::openProPage,
                        )
                    },
                )
            }
            if (remaining > 0) {
                item {
                    LoadMoreRow(
                        remaining = remaining,
                        pageSize = AppState.PAGE_SIZE,
                        selected = state.selectedIndex == shown.size,
                        onClick = { state.expandVisible() },
                    )
                }
            }
        }
        // Drawn by Compose, so it is themed by construction. Release 3.4.1
        // existed solely because two containers were missing from a
        // ::-webkit-scrollbar selector list and showed a white GTK bar.
        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(listState),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            style = LocalScrollbarStyle.current.copy(
                thickness = Dimens.scrollbarWidth,
                unhoverColor = p.borderDefault,
                hoverColor = p.borderInput,
            ),
        )
    }
}

@Composable
private fun ColumnScope.SettingsPane(state: AppState) {
    val p = LocalPalette.current
    val scroll = rememberScrollState()
    Box(Modifier.weight(1f).fillMaxWidth()) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            SettingsScreen(
                SettingsModel(
                    tab = state.settingsTab,
                    onTab = { state.settingsTab = it },
                    autostart = state.autostart.isEnabled(),
                    autoPaste = state.autoPaste,
                    autoPasteStatus = autoPasteHint(state),
                    autoScrollTop = state.autoScrollTop,
                    autoClearSearch = state.autoClearSearch,
                    closeSettingsOnOpen = state.closeSettingsOnOpen,
                    autoFocusFirst = state.autoFocusFirst,
                    rememberPosition = state.rememberPosition,
                    onAutostart = { state.autostart.set(it) },
                    onAutoPaste = { state.autoPaste = it; state.save() },
                    onAutoScrollTop = { state.autoScrollTop = it; state.save() },
                    onAutoClearSearch = { state.autoClearSearch = it; state.save() },
                    onCloseSettingsOnOpen = { state.closeSettingsOnOpen = it; state.save() },
                    onAutoFocusFirst = { state.autoFocusFirst = it; state.save() },
                    onRememberPosition = { state.rememberPosition = it; state.save() },
                    theme = state.theme,
                    accentColor = state.accentColor,
                    minimalView = state.minimalView,
                    fontSize = state.fontSize,
                    onTheme = { state.theme = it; state.save() },
                    onAccentColor = { state.accentColor = it; state.save() },
                    onMinimalView = {
                        // Turning it ON is Pro; turning it OFF must always work.
                        if (state.isPro || !it) { state.minimalView = it; state.save() }
                    },
                    onFontSize = { state.fontSize = it; state.save() },
                    shortcut = state.shortcut,
                    recording = state.recordingShortcut,
                    shortcutHint = state.shortcutHint,
                    onStartRecording = { state.recordingShortcut = !state.recordingShortcut },
                    isPro = state.isPro,
                    licenceEmail = state.licenceEmail,
                    licenceInput = state.licenceInput,
                    licenceMessage = state.licenceMessage,
                    onLicenceInput = { state.licenceInput = it },
                    onActivate = { state.activateLicence() },
                    onBuyPro = ::openProPage,
                    onDeactivate = { state.deactivateLicence() },
                    stats = state.stats,
                    backupMessage = state.backupMessage,
                    onExportBackup = { state.openBackupExport() },
                    onImportBackup = { pickOpenPath()?.let { state.openBackupImport(it) } },
                    onClearHistory = { state.clearHistory() },
                    onResetSettings = { state.resetSettings() },
                    version = BuildInfo.VERSION,
                ),
            )
        }
        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(scroll),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            style = LocalScrollbarStyle.current.copy(
                thickness = Dimens.scrollbarWidth,
                unhoverColor = p.borderDefault,
                hoverColor = p.borderInput,
            ),
        )
    }
}

@Composable
private fun ColumnScope.FoldersPane(state: AppState) {
    val p = LocalPalette.current
    val scroll = rememberScrollState()
    Box(Modifier.weight(1f).fillMaxWidth()) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            FoldersScreen(
                groups = state.groups,
                isPro = state.isPro,
                onOpenFolder = { id -> state.setFilter(id); state.backToList() },
                onCreate = { state.createGroup(it) },
                onRename = { id, name -> state.renameGroup(id, name) },
                onDelete = { state.deleteGroup(it.id) },
                onBuyPro = ::openProPage,
            )
        }
        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(scroll),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            style = LocalScrollbarStyle.current.copy(
                thickness = Dimens.scrollbarWidth,
                unhoverColor = p.borderDefault,
                hoverColor = p.borderInput,
            ),
        )
    }
}

/**
 * Port of `handleKeyDown`, in the same precedence order — which matters. The
 * backup prompt has to come before the settings branch because it opens from
 * the settings pane, and otherwise Escape would close settings out from under
 * it.
 */
private fun handleKey(event: KeyEvent, state: AppState, searchFocus: FocusRequester): Boolean {
    if (event.type != KeyEventType.KeyDown) return false

    // The recorder owns the keyboard while it is armed.
    if (state.recordingShortcut) {
        if (event.key == Key.Escape) { state.recordingShortcut = false; return true }
        if (event.key in MODIFIER_KEYS) return true
        // Require at least one modifier, as the renderer does.
        if (!event.isCtrlPressed && !event.isShiftPressed && !event.isAltPressed) return true
        accelerator(event)?.let { state.applyShortcut(it) }
        return true
    }

    if (state.filterMenuOpen) {
        if (event.key == Key.Escape) { state.filterMenuOpen = false; return true }
        return true
    }
    if (state.entryMenuTarget != null) {
        if (event.key == Key.Escape) { state.closeEntryMenu(); return true }
        return true
    }
    if (state.backupMode != null) {
        when (event.key) {
            Key.Escape -> if (!state.backupBusy) state.closeBackupOverlay()
            Key.Enter, Key.NumPadEnter -> state.submitBackup(::pickSavePath)
            else -> {}
        }
        return true
    }
    if (state.viewerEntry != null) {
        if (event.key == Key.Escape) { state.closeViewer(); return true }
        return true
    }
    if (state.view == AppState.View.FOLDERS) {
        if (event.key == Key.Escape) { state.backToList(); return true }
        return false
    }
    if (state.view == AppState.View.SETTINGS) {
        if (event.key == Key.Escape || (event.isCtrlPressed && event.key == Key.Comma)) {
            state.backToList()
            return true
        }
        if (event.key == Key.Tab) {
            val tabs = SettingsTab.entries
            val i = tabs.indexOf(state.settingsTab)
            state.settingsTab = if (event.isShiftPressed) {
                tabs[(i - 1 + tabs.size) % tabs.size]
            } else {
                tabs[(i + 1) % tabs.size]
            }
            return true
        }
        return false
    }

    val entries = state.currentEntries()
    val visibleLen = minOf(state.visibleCount, entries.size)
    val hasLoadMore = entries.size > visibleLen
    val loadMoreIndex = if (hasLoadMore) visibleLen else -1

    // Shift+Enter: view full content of the selected entry.
    if ((event.key == Key.Enter || event.key == Key.NumPadEnter) &&
        event.isShiftPressed && state.selectedIndex >= 0
    ) {
        // Skip the load-more row — its index is past the visible window.
        if (state.selectedIndex < visibleLen) {
            entries.getOrNull(state.selectedIndex)?.let { state.openViewer(it) }
        }
        return true
    }

    if (event.isCtrlPressed && event.key == Key.E) {
        state.expanded = !state.expanded
        return true
    }
    if (event.isCtrlPressed && event.key == Key.Comma) {
        state.openSettings()
        return true
    }

    when (event.key) {
        Key.DirectionDown -> {
            if (hasLoadMore && state.selectedIndex == loadMoreIndex) {
                state.expandVisible()
            } else {
                state.selectedIndex = minOf(
                    state.selectedIndex + 1,
                    if (hasLoadMore) loadMoreIndex else visibleLen - 1,
                )
            }
            return true
        }
        Key.DirectionUp -> {
            state.selectedIndex = maxOf(state.selectedIndex - 1, 0)
            return true
        }
        Key.Enter, Key.NumPadEnter -> {
            if (state.selectedIndex < 0) return false
            if (hasLoadMore && state.selectedIndex == loadMoreIndex) {
                state.expandVisible()
            } else {
                entries.getOrNull(state.selectedIndex)?.let { state.selectEntry(it.id) }
            }
            return true
        }
        Key.Tab -> {
            if (event.isShiftPressed) state.cycleFilter() else state.toggleSearchMode()
            return true
        }
        Key.Escape -> {
            state.hide()
            return true
        }
        else -> {}
    }

    // Auto-focus the search bar when a printable character is typed.
    if (!event.isCtrlPressed && !event.isAltPressed) {
        val ch = event.utf16CodePoint
        if (ch in 32..0x10FFFF && ch != 127) {
            runCatching { searchFocus.requestFocus() }
            return false
        }
    }
    return false
}

private val MODIFIER_KEYS = setOf(
    Key.CtrlLeft, Key.CtrlRight, Key.ShiftLeft, Key.ShiftRight,
    Key.AltLeft, Key.AltRight, Key.MetaLeft, Key.MetaRight,
)

/**
 * Builds an Electron-style accelerator from a key event.
 *
 * Super is emitted rather than Meta: GNOME writes `<Super>`, and `<Meta>` is a
 * different and usually unmapped modifier, so normalising at the point of
 * capture is what keeps the gsettings path working.
 */
private fun accelerator(event: KeyEvent): String? {
    val parts = mutableListOf<String>()
    if (event.isCtrlPressed) parts.add("Ctrl")
    if (event.isShiftPressed) parts.add("Shift")
    if (event.isAltPressed) parts.add("Alt")
    if (event.isMetaPressed) parts.add("Super")

    val name = KEY_NAMES[event.key] ?: run {
        val ch = event.utf16CodePoint
        if (ch in 33..126) ch.toChar().uppercaseChar().toString() else null
    } ?: return null

    parts.add(name)
    return if (parts.size >= 2) parts.joinToString("+") else null
}

/** DOM key names differ from accelerator names; these are the ones that matter. */
private val KEY_NAMES: Map<Key, String> = buildMap {
    put(Key.DirectionUp, "Up")
    put(Key.DirectionDown, "Down")
    put(Key.DirectionLeft, "Left")
    put(Key.DirectionRight, "Right")
    put(Key.Spacebar, "Space")
    put(Key.Tab, "Tab")
    put(Key.Backspace, "Backspace")
    put(Key.Delete, "Delete")
    put(Key.Insert, "Insert")
    put(Key.Enter, "Return")
    put(Key.MoveHome, "Home")
    put(Key.MoveEnd, "End")
    put(Key.PageUp, "PageUp")
    put(Key.PageDown, "PageDown")
    (1..12).forEach { n ->
        val key = when (n) {
            1 -> Key.F1; 2 -> Key.F2; 3 -> Key.F3; 4 -> Key.F4
            5 -> Key.F5; 6 -> Key.F6; 7 -> Key.F7; 8 -> Key.F8
            9 -> Key.F9; 10 -> Key.F10; 11 -> Key.F11; else -> Key.F12
        }
        put(key, "F$n")
    }
}

// ─── Native dialogs ─────────────────────────────────────────────────────────────

/**
 * AWT's FileDialog rather than JFileChooser: it is the platform dialog on Linux
 * and matches what Electron's `dialog.showSaveDialog` puts on screen.
 */
private fun pickSavePath(): String? {
    val dialog = FileDialog(null as java.awt.Frame?, "Export backup", FileDialog.SAVE)
    dialog.file = "clipmer-backup.clipmer"
    dialog.isVisible = true
    val dir = dialog.directory ?: return null
    val file = dialog.file ?: return null
    return java.io.File(dir, file).absolutePath
}

private fun pickOpenPath(): String? {
    val dialog = FileDialog(null as java.awt.Frame?, "Import backup", FileDialog.LOAD)
    dialog.setFilenameFilter { _, name -> name.endsWith(".clipmer") || name.endsWith(".json") }
    dialog.isVisible = true
    val dir = dialog.directory ?: return null
    val file = dialog.file ?: return null
    return java.io.File(dir, file).absolutePath
}

/**
 * `window.open('https://clipmer.app/pro')`. The renderer's window-open handler
 * sends it to the real browser rather than rendering a checkout page in a
 * chromeless window with no address bar to verify the origin against.
 */
private fun openProPage() {
    runCatching {
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().browse(URI(AppState.PRO_URL))
        } else {
            ProcessBuilder("xdg-open", AppState.PRO_URL).start()
        }
    }
}

private fun autoPasteHint(state: AppState): String? {
    if (state.autoPaste && !state.profile.canUsePasteHelper) {
        return "Auto-paste needs the installed package: the paste helper only accepts a " +
            "process whose binary is named \"clipmer\", and this one is running from " +
            "Gradle. Build and install it with ./dev.sh package."
    }
    return when (state.autoPasteHelper.status(state.autoPaste)) {
        null, app.clipmer.platform.AutoPaste.Status.OK -> null
        app.clipmer.platform.AutoPaste.Status.NOT_RUNNING ->
            "Not running yet. Log out and back in to start the paste helper."
        app.clipmer.platform.AutoPaste.Status.OUT_OF_DATE ->
            "Not running: your GNOME version is newer than this paste helper supports. " +
                "Update Clipmer, then log out and back in."
        app.clipmer.platform.AutoPaste.Status.ERROR ->
            "Not running: GNOME could not start the paste helper. Turn auto-paste off and " +
                "on again, then log out and back in."
        app.clipmer.platform.AutoPaste.Status.NOT_GNOME ->
            "Auto-paste needs GNOME. On this desktop, choosing an entry copies it without pasting."
    }
}

/**
 * The tray icon as a filesystem path, which is what both this library's working
 * overload and AppIndicator itself want — ARCHITECTURE.md already records that
 * constraint for the Electron build.
 *
 * jpackage puts resources beside the launcher and Gradle puts them on the
 * classpath; both resolve as /icon.png, so it is materialised to a temp file
 * either way.
 */
private fun trayIconPath(): String {
    val tmp = java.io.File.createTempFile("clipmer-tray", ".png")
    tmp.deleteOnExit()
    val stream = object {}.javaClass.getResourceAsStream("/icon.png")
    if (stream == null) {
        System.err.println("Tray icon /icon.png not on the classpath.")
        return tmp.absolutePath
    }
    stream.use { input -> tmp.outputStream().use { input.copyTo(it) } }
    return tmp.absolutePath
}

/**
 * Why the tray icon may not appear, checked up front instead of leaving the
 * library's one-line "failed to register with watcher" in the log.
 *
 * StatusNotifierItem needs a watcher on the session bus. GNOME does not provide
 * one itself — it comes from the AppIndicator extension. With that extension
 * disabled there is no watcher, so no SNI tray icon can appear from ANY
 * application, this one or the Electron build.
 */
private fun trayDiagnostics() {
    val hasWatcher = runCatching {
        val proc = ProcessBuilder(
            "gdbus", "introspect", "--session",
            "--dest", "org.kde.StatusNotifierWatcher",
            "--object-path", "/StatusNotifierWatcher",
        ).redirectErrorStream(true).start()
        proc.waitFor(5, java.util.concurrent.TimeUnit.SECONDS) && proc.exitValue() == 0
    }.getOrDefault(false)

    if (hasWatcher) {
        println("Tray: StatusNotifierWatcher present — the icon should appear.")
        return
    }
    println("Tray: no org.kde.StatusNotifierWatcher on the session bus.")
    println("      Nothing can show a tray icon on this desktop until one exists.")
    println("      On Ubuntu GNOME:  gnome-extensions enable ubuntu-appindicators@ubuntu.com")
    println("      The Electron build has the same constraint.")
}

private fun banner(profile: Profile) {
    println("─".repeat(60))
    println("${profile.displayName}  ${BuildInfo.VERSION}   profile=${profile.id}")
    println("  config    ${profile.configDir}")
    println("  lock      ${profile.lockFile}")
    println("  toggle    ${profile.togglePipe}")
    println("  keybind   ${profile.keybindingName}")
    println("  shortcut  ${profile.defaultShortcut} (default for this profile)")
    println("  binary    ${profile.binaryName}  (paste helper accepts: ${profile.canUsePasteHelper})")
    if (profile.isProduction) {
        println()
        println("  !! prod profile: these are the SAME paths the Electron app uses.")
    }
    println("─".repeat(60))
}

object BuildInfo {
    const val VERSION = "3.4.2"
}
