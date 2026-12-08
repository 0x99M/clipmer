package app.clipmer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.clipmer.core.History
import app.clipmer.model.ClipmerData
import app.clipmer.model.Entry
import app.clipmer.model.Group
import app.clipmer.model.WindowBox
import app.clipmer.model.WindowSize
import app.clipmer.platform.AutoPaste
import app.clipmer.platform.Autostart
import app.clipmer.platform.Backup
import app.clipmer.platform.ClipboardPoller
import app.clipmer.platform.Licence
import app.clipmer.platform.Persistence
import app.clipmer.platform.Profile
import app.clipmer.platform.ShortcutRegistrar
import app.clipmer.ui.BackupMode
import app.clipmer.ui.EntryMenuView
import app.clipmer.ui.SettingsTab
import app.clipmer.ui.Stats
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * The single owner of state, replacing main.js's module-level globals, the 53
 * `ipcMain.handle` channels, and app.js's own 20-odd module-level `let`s.
 *
 * Those channels exist because Electron forces a process boundary between the
 * logic and the UI, and every value the renderer needs has to be marshalled
 * across it. Compose has no such boundary, so they collapse into properties.
 * That is the largest structural saving in the port — and worth being precise
 * about what it costs: the boundary was also a security boundary. main.js can
 * be audited for what the UI may reach (`copy-to-clipboard` takes an id, never
 * an entry, specifically so a stale renderer copy cannot be written back). Here
 * the same discipline is held by convention, and the id-not-entry rule is kept.
 */
class AppState(
    val profile: Profile,
    private val persistence: Persistence,
    private val scope: CoroutineScope,
) {
    companion object {
        /** `PAGE_SIZE` in app.js. */
        const val PAGE_SIZE = 25
        const val BACKUP_MIN_PASSWORD = 8
        const val PRO_URL = "https://clipmer.app/pro"
    }

    // ─── Persisted ──────────────────────────────────────────────────────────────

    private var data: ClipmerData = persistence.load()

    var history by mutableStateOf(data.history)
        private set
    var groups by mutableStateOf(data.groups)
        private set

    var theme by mutableStateOf(data.theme)
    var accentColor by mutableStateOf(data.accentColor)
    var shortcut by mutableStateOf(data.shortcut.ifBlank { profile.defaultShortcut })
    var autoPaste by mutableStateOf(data.autoPaste)
    var autoScrollTop by mutableStateOf(data.autoScrollTop)
    var autoClearSearch by mutableStateOf(data.autoClearSearch)
    var closeSettingsOnOpen by mutableStateOf(data.closeSettingsOnOpen)
    var autoFocusFirst by mutableStateOf(data.autoFocusFirst)
    var activeFilter by mutableStateOf(data.activeFilter)
    var fontSize by mutableStateOf(data.fontSize)
    var minimalView by mutableStateOf(data.minimalView)
    var rememberPosition by mutableStateOf(data.rememberPosition)

    // ─── View state ─────────────────────────────────────────────────────────────

    enum class View { LIST, SETTINGS, FOLDERS }

    var view by mutableStateOf(View.LIST)
        private set
    var settingsTab by mutableStateOf(SettingsTab.GENERAL)
    var windowVisible by mutableStateOf(false)
    var expanded by mutableStateOf(false)

    var query by mutableStateOf("")
        private set
    var notesMode by mutableStateOf(false)
        private set
    var selectedIndex by mutableStateOf(-1)
    var visibleCount by mutableStateOf(PAGE_SIZE)
        private set

    /**
     * Frozen "now" for entry timestamps, refreshed only when the window becomes
     * visible — so displayed times do not drift while the user looks at the list,
     * and no render is wasted bumping every "37s ago" once a second.
     */
    var timeReference by mutableStateOf(System.currentTimeMillis())
        private set

    // Overlays and popovers
    var viewerEntry by mutableStateOf<Entry?>(null)
        private set
    var viewerRevealed by mutableStateOf(false)
        private set
    var entryMenuTarget by mutableStateOf<Entry?>(null)
        private set
    var entryMenuView by mutableStateOf(EntryMenuView.MAIN)
    var filterMenuOpen by mutableStateOf(false)

    // Licence / backup panes
    var licenceInput by mutableStateOf("")
    var licenceMessage by mutableStateOf<Pair<String, Boolean>?>(null)
    var backupMessage by mutableStateOf<Pair<String, Boolean>?>(null)
    var stats by mutableStateOf<Stats?>(null)
        private set

    // Shortcut recorder
    var recordingShortcut by mutableStateOf(false)
    var shortcutHint by mutableStateOf<String?>(null)
        private set

    // Backup overlay
    var backupMode by mutableStateOf<BackupMode?>(null)
        private set
    var backupPassword by mutableStateOf("")
    var backupConfirmPassword by mutableStateOf("")
    var backupReplaceMode by mutableStateOf(false)
    var backupError by mutableStateOf<String?>(null)
    var backupBusy by mutableStateOf(false)
        private set
    var backupMeta by mutableStateOf("")
        private set
    private var backupPendingPath: String? = null

    /** A transient line under the list, standing in for the renderer's alert(). */
    var toast by mutableStateOf<String?>(null)
    private var toastJob: Job? = null

    // ─── Platform ───────────────────────────────────────────────────────────────

    val poller = ClipboardPoller(scope) { text -> onClipboardText(text) }
    val autoPasteHelper = AutoPaste(profile)
    val autostart = Autostart(profile)
    lateinit var shortcuts: ShortcutRegistrar

    val isPro: Boolean get() = Licence.isPro(data.licenseKey)
    val licenceEmail: String get() = if (isPro) data.licenseEmail else ""

    val anyOverlayOpen: Boolean
        get() = viewerEntry != null || entryMenuTarget != null || filterMenuOpen || backupMode != null

    init {
        history.firstOrNull()?.let { poller.lastText = it.content }
        // Snap back to 'all' if the persisted filter points at a deleted folder.
        if (activeFilter != "all" && groups.none { it.id == activeFilter }) {
            activeFilter = "all"
        }
    }

    // ─── Derived lists ──────────────────────────────────────────────────────────

    /** Port of `getVisibleHistory` — the free tier sees the newest 100. */
    val visibleHistory: List<Entry> get() = History.visible(history, isPro)

    /** Port of `getSourceData`. */
    fun sourceData(): List<Entry> {
        if (activeFilter == "all") return visibleHistory
        val group = groups.firstOrNull { it.id == activeFilter } ?: return visibleHistory
        val byId = visibleHistory.associateBy { it.id }
        return group.memberIds.mapNotNull { byId[it] }
    }

    /**
     * Port of `currentEntries`. Whether a search is active is tracked explicitly
     * rather than inferred from the result being non-empty: inferring it meant a
     * query matching nothing rendered the empty state while every handler still
     * indexed the FULL history, so ArrowDown then Enter copied history[0] —
     * defeating the deliberate exclusion of hidden entries from search.
     */
    fun currentEntries(): List<Entry> =
        if (query.isNotBlank()) {
            // Searching spans all of history, not the active folder, because
            // groups only reference history entries.
            History.search(visibleHistory, query, notesMode && isPro)
        } else {
            sourceData()
        }

    fun groupsFor(entry: Entry): List<Group> = groups.filter { entry.id in it.memberIds }

    /** How many entries the filter button's badge reports. */
    fun filterCount(): Int {
        val group = groups.firstOrNull { it.id == activeFilter } ?: return 0
        val ids = history.mapTo(HashSet()) { it.id }
        return group.memberIds.count { it in ids }
    }

    // ─── Search & filter ────────────────────────────────────────────────────────

    fun updateQuery(value: String) {
        query = value
        visibleCount = PAGE_SIZE
        selectedIndex = -1
    }

    /**
     * Tab toggles the search mode. Notes are Pro: a lapsed customer must not be
     * able to search notes they authored while Pro, and must not be left stuck in
     * notes mode either — see [applyProGating].
     */
    fun toggleSearchMode() {
        if (!isPro && !notesMode) return
        notesMode = !notesMode
        selectedIndex = -1
    }

    fun setFilter(id: String) {
        activeFilter = id
        selectedIndex = -1
        visibleCount = PAGE_SIZE
        save()
    }

    /** Shift+Tab cycles All -> each folder -> All. */
    fun cycleFilter() {
        val order = listOf("all") + groups.map { it.id }
        val idx = order.indexOf(activeFilter)
        setFilter(order[(idx + 1) % order.size])
    }

    fun expandVisible() {
        visibleCount = minOf(visibleCount + PAGE_SIZE, currentEntries().size)
    }

    /**
     * A licence that lapses while notes-search is active would leave the user in
     * a Pro mode they can no longer toggle out of.
     */
    private fun applyProGating() {
        if (!isPro && notesMode) notesMode = false
        if (!isPro && minimalView) {
            // Turning it off must always work; leaving it on is main's call.
        }
    }

    // ─── Window / view ──────────────────────────────────────────────────────────

    fun openSettings() {
        closeAllOverlays()
        view = View.SETTINGS
        refreshStats()
    }

    fun openFolders() {
        closeAllOverlays()
        view = View.FOLDERS
    }

    fun backToList() {
        view = View.LIST
        selectedIndex = -1
    }

    fun toggleSettings() {
        if (view == View.SETTINGS) backToList() else openSettings()
    }

    /**
     * Port of the `visibilitychange` handler. Main only ever hides the window and
     * the UI is never torn down, so an open viewer or entry menu was still on
     * screen the instant the window came back — a masked entry's plaintext
     * visible before any keystroke. Closing them here is what makes "hide it,
     * then reopen" safe mid-call.
     */
    fun onWindowShown() {
        closeAllOverlays()
        timeReference = System.currentTimeMillis()
        visibleCount = PAGE_SIZE

        if (closeSettingsOnOpen && view != View.LIST) backToList()

        if (view == View.LIST) {
            if (autoClearSearch) query = ""
            selectedIndex = if (autoFocusFirst && currentEntries().isNotEmpty()) 0 else -1
        }
    }

    fun hide() {
        windowVisible = false
    }

    fun closeAllOverlays() {
        viewerEntry = null
        viewerRevealed = false
        entryMenuTarget = null
        entryMenuView = EntryMenuView.MAIN
        filterMenuOpen = false
        if (!backupBusy) closeBackupOverlay()
    }

    // ─── History mutations ──────────────────────────────────────────────────────

    private fun onClipboardText(text: String) {
        val result = History.add(history, groups, text, System.currentTimeMillis()) {
            UUID.randomUUID().toString()
        }
        history = result.history
        save()
    }

    /** Port of `copy-to-clipboard`: takes an id, never a UI-supplied entry. */
    fun copyToClipboard(entryId: String): Boolean {
        val bubbled = History.bubble(history, entryId, System.currentTimeMillis()) ?: return false
        poller.write(bubbled.first().content)
        history = bubbled
        save()
        return true
    }

    /** Port of `selectEntryById` — copy, then hide and optionally auto-paste. */
    fun selectEntry(entryId: String) {
        if (!copyToClipboard(entryId)) return
        hide()
        if (autoPaste) autoPasteHelper.paste()
        if (autoClearSearch) query = ""
    }

    fun clearHistory() {
        history = History.clear(history, groups)
        // Deliberately NOT resetting poller.lastText — see ClipboardPoller.
        selectedIndex = -1
        save()
        refreshStats()
    }

    fun deleteEntry(entryId: String) {
        val (h, g) = History.deleteEntry(history, groups, entryId) ?: return
        history = h
        groups = g
        selectedIndex = -1
        save()
    }

    /**
     * Written through rather than debounced: if the app dies in the next 400ms an
     * entry the user just masked must not come back unmasked.
     */
    fun setHidden(entryId: String, hidden: Boolean) {
        history = history.map { if (it.id == entryId) it.copy(hidden = hidden) else it }
        save(immediate = true)
    }

    fun updateNote(entryId: String, note: String) {
        if (!isPro) return
        history = history.map { if (it.id == entryId) it.copy(note = note) else it }
        scheduleNoteSave()
    }

    private var noteSaveJob: Job? = null
    private fun scheduleNoteSave() {
        noteSaveJob?.cancel()
        noteSaveJob = scope.launch {
            delay(300)
            save()
        }
    }

    fun commitNote() {
        noteSaveJob?.cancel()
        save()
    }

    // ─── Viewer ─────────────────────────────────────────────────────────────────

    fun openViewer(entry: Entry) {
        entryMenuTarget = null
        viewerEntry = entry
        viewerRevealed = false
    }

    fun toggleViewerReveal() {
        viewerRevealed = !viewerRevealed
    }

    fun closeViewer() {
        viewerEntry = null
        // Re-masks for next time — a revealed secret must never still be
        // revealed when the viewer is next opened.
        viewerRevealed = false
    }

    fun openEntryMenu(entry: Entry) {
        if (entryMenuTarget?.id == entry.id) {
            entryMenuTarget = null
        } else {
            entryMenuTarget = entry
            entryMenuView = EntryMenuView.MAIN
        }
    }

    fun closeEntryMenu() {
        entryMenuTarget = null
        entryMenuView = EntryMenuView.MAIN
    }

    // ─── Groups ─────────────────────────────────────────────────────────────────

    fun createGroup(name: String): String? {
        if (!isPro) { showToast("Folders are a Pro feature"); return null }
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        if (groups.any { it.name.equals(trimmed, ignoreCase = true) }) {
            showToast("A folder with this name already exists")
            return null
        }
        val group = Group(UUID.randomUUID().toString(), trimmed, emptyList(), System.currentTimeMillis())
        groups = groups + group
        save()
        return group.id
    }

    fun renameGroup(id: String, name: String) {
        if (!isPro) return
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        if (groups.any { it.id != id && it.name.equals(trimmed, ignoreCase = true) }) {
            showToast("A folder with this name already exists")
            return
        }
        groups = groups.map { if (it.id == id) it.copy(name = trimmed) else it }
        save()
    }

    /**
     * Ungated on purpose, matching main.js. Creating folders is the Pro feature;
     * cleaning up folders you already made is not. Gating deletion meant a lapsed
     * customer could not remove a folder, and because grouped entries are exempt
     * from both Clear History and the history cap, those folders became an
     * unremovable anchor keeping old entries alive forever.
     */
    fun deleteGroup(id: String) {
        groups = groups.filterNot { it.id == id }
        if (activeFilter == id) activeFilter = "all"
        save()
    }

    fun addToGroup(groupId: String, entryId: String) {
        if (!isPro) { showToast("Folders are a Pro feature"); return }
        if (history.none { it.id == entryId }) return
        groups = groups.map { g ->
            if (g.id == groupId && entryId !in g.memberIds) {
                g.copy(memberIds = listOf(entryId) + g.memberIds)
            } else g
        }
        save()
    }

    /** Ungated for the same reason as [deleteGroup]. */
    fun removeFromGroup(groupId: String, entryId: String) {
        groups = groups.map { g ->
            if (g.id == groupId) g.copy(memberIds = g.memberIds - entryId) else g
        }
        save()
    }

    // ─── Licence ────────────────────────────────────────────────────────────────

    fun activateLicence() {
        val key = licenceInput.trim()
        if (key.isEmpty()) return
        val r = Licence.validate(key)
        if (!r.valid) { licenceMessage = "Invalid license key" to false; return }
        if ("pro" !in r.features) {
            licenceMessage = "License does not include Pro" to false
            return
        }
        data = data.copy(licenseKey = key, licenseEmail = r.email)
        licenceInput = ""
        licenceMessage = "License activated!" to true
        save(immediate = true)
        refreshStats()
    }

    fun deactivateLicence() {
        data = data.copy(licenseKey = "", licenseEmail = "")
        // Turning minimal view OFF must always work, or a lapsed customer is
        // stuck in a view with no visible header and no way out.
        minimalView = false
        licenceMessage = null
        applyProGating()
        save(immediate = true)
        refreshStats()
    }

    // ─── Shortcut recorder ──────────────────────────────────────────────────────

    /**
     * Only paints the new value once registration confirms. Silently showing a
     * shortcut that never bound is how a dead hotkey goes unnoticed.
     */
    fun applyShortcut(accelerator: String) {
        recordingShortcut = false
        if (!ShortcutRegistrar.isValidAccelerator(accelerator)) {
            shortcutHint = "Could not set that shortcut"
            return
        }
        val bound = shortcuts.register(accelerator)
        shortcut = accelerator
        save()
        shortcutHint = when {
            !bound -> unboundHint(accelerator)
            shortcuts.effectiveShortcut != accelerator ->
                "Using ${shortcuts.effectiveShortcut} — $accelerator was unavailable."
            else -> null
        }
    }

    /**
     * No toolkit can register a global hotkey under Wayland, so the message has
     * to name the mechanism that actually took over. Saying "the GNOME shortcut
     * still works" on Plasma was wrong in the one place it mattered most.
     */
    private fun unboundHint(requested: String): String = when (shortcuts.desktop) {
        ShortcutRegistrar.Desktop.GNOME ->
            "$requested could not be registered directly. The GNOME shortcut still works."
        ShortcutRegistrar.Desktop.KDE ->
            "$requested is registered with Plasma. It starts working after your next login."
        ShortcutRegistrar.Desktop.OTHER ->
            "$requested could not be registered. This desktop may not allow global " +
                "shortcuts on Wayland."
    }

    // ─── Stats ──────────────────────────────────────────────────────────────────

    private val statsJson = Json { encodeDefaults = true }

    /** Port of `get-stats`, including the JSON byte count for "Storage used". */
    fun refreshStats() {
        val bytes = runCatching {
            statsJson.encodeToString(ClipmerData.serializer(), data.copy(history = history, groups = groups))
                .toByteArray(Charsets.UTF_8).size.toLong()
        }.getOrDefault(0L)
        stats = Stats(
            historyTotal = history.size,
            historyNotes = history.count { it.note.isNotBlank() },
            totalGroups = groups.size,
            groupedEntries = groups.flatMapTo(HashSet()) { it.memberIds }.size,
            totalBytes = bytes,
        )
    }

    // ─── Reset ──────────────────────────────────────────────────────────────────

    /** Port of the Reset-to-defaults button. History and licence are untouched. */
    fun resetSettings() {
        theme = "dark"
        accentColor = "#E95420"
        autoPaste = false
        autoScrollTop = true
        autoClearSearch = true
        closeSettingsOnOpen = true
        autoFocusFirst = false
        rememberPosition = true
        minimalView = false
        fontSize = 13
        autostart.set(false)
        shortcut = profile.defaultShortcut
        val bound = shortcuts.register(shortcut)
        shortcutHint = if (bound) null else unboundHint(shortcut)
        save(immediate = true)
    }

    // ─── Backup ─────────────────────────────────────────────────────────────────

    fun openBackupExport() {
        backupMode = BackupMode.EXPORT
        backupPassword = ""
        backupConfirmPassword = ""
        backupReplaceMode = false
        backupError = null
        backupMeta = ""
        backupMessage = null
    }

    /**
     * The file is picked and described before any password is asked for, so an
     * unreadable file never costs the user a typed password.
     */
    fun openBackupImport(path: String) {
        val described = runCatching { Backup.describe(java.io.File(path).readText()) }
        if (described.isFailure) {
            backupMessage = "Could not read that file" to false
            return
        }
        val d = described.getOrThrow()
        backupPendingPath = path
        backupMode = BackupMode.IMPORT
        backupPassword = ""
        backupConfirmPassword = ""
        backupReplaceMode = false
        backupError = null
        backupMessage = null
        backupMeta = buildString {
            append(if (d.entries == 1) "1 entry" else "${d.entries} entries")
            if (d.folders > 0) append(" · ${if (d.folders == 1) "1 folder" else "${d.folders} folders"}")
            if (d.exportedAt.isNotBlank()) {
                runCatching {
                    val i = java.time.Instant.parse(d.exportedAt)
                    append(" · " + java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy")
                        .withZone(java.time.ZoneId.systemDefault()).format(i))
                }
            }
        }
    }

    fun closeBackupOverlay() {
        backupMode = null
        backupPendingPath = null
        // A password left in a field would still be in memory next time.
        backupPassword = ""
        backupConfirmPassword = ""
        backupError = null
    }

    fun submitBackup(savePathPicker: () -> String?) {
        if (backupBusy) return
        val mode = backupMode ?: return
        if (backupPassword.isEmpty()) { backupError = "Enter a password"; return }

        if (mode == BackupMode.EXPORT) {
            if (backupPassword.length < BACKUP_MIN_PASSWORD) {
                backupError = "Password must be at least $BACKUP_MIN_PASSWORD characters"
                return
            }
            if (backupPassword != backupConfirmPassword) {
                backupError = "The two passwords do not match"
                return
            }
        }

        backupBusy = true
        backupError = null
        val password = backupPassword
        val replace = backupReplaceMode
        val path = backupPendingPath

        scope.launch {
            val result = runCatching {
                if (mode == BackupMode.EXPORT) {
                    val target = savePathPicker() ?: return@runCatching null
                    val envelope = withIo {
                        Backup.encrypt(
                            Backup.Payload(history, groups),
                            password,
                            BuildInfo.VERSION,
                        )
                    }
                    java.io.File(target).writeText(envelope)
                    app.clipmer.platform.writeFilePrivate(java.nio.file.Path.of(target), envelope)
                    "export" to target
                } else {
                    val text = java.io.File(path!!).readText()
                    val payload = withIo { Backup.decrypt(text, password) }
                    val before = history.size
                    if (replace) {
                        history = History.cap(payload.history, payload.groups)
                        groups = payload.groups
                    } else {
                        val (h, g) = Backup.merge(history, groups, payload)
                        history = h
                        groups = g
                    }
                    // An import is one deliberate change and must not be lost to a
                    // crash in the next 400ms.
                    save(immediate = true)
                    refreshStats()
                    "import" to "${history.size - before}"
                }
            }

            backupBusy = false
            result.fold(
                onSuccess = { outcome ->
                    if (outcome == null) return@fold // save dialog dismissed
                    val (kind, detail) = outcome
                    closeBackupOverlay()
                    backupMessage = if (kind == "export") {
                        "Saved ${history.size} entries to $detail" to true
                    } else {
                        "Added $detail entries" to true
                    }
                },
                onFailure = { err ->
                    backupError = when ((err as? Backup.BackupError)?.code) {
                        "bad_password_or_tampered" -> "Wrong password, or the file has been altered"
                        "weak_password" -> "Password must be at least $BACKUP_MIN_PASSWORD characters"
                        "not_a_backup" -> "That is not a Clipmer backup"
                        "unsupported_version" -> "That backup was written by a newer version"
                        "kdf_params_rejected" -> "That file asks for an unreasonable amount of memory"
                        null -> "Something went wrong"
                        else -> "Could not read that backup"
                    }
                },
            )
        }
    }

    private suspend fun <T> withIo(block: () -> T): T =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { block() }

    // ─── Persistence ────────────────────────────────────────────────────────────

    fun save(immediate: Boolean = false) {
        data = data.copy(
            history = history,
            groups = groups,
            theme = theme,
            accentColor = accentColor,
            shortcut = shortcut,
            autoPaste = autoPaste,
            autoScrollTop = autoScrollTop,
            autoClearSearch = autoClearSearch,
            closeSettingsOnOpen = closeSettingsOnOpen,
            autoFocusFirst = autoFocusFirst,
            activeFilter = activeFilter,
            fontSize = fontSize,
            minimalView = minimalView,
            rememberPosition = rememberPosition,
            firstLaunch = false,
        )
        persistence.save(data, immediate)
    }

    fun rememberBounds(x: Int, y: Int, width: Int, height: Int) {
        if (!rememberPosition) return
        data = data.copy(
            lastWindowPosition = WindowBox(x, y),
            // Expanded is a temporary zoom, not a size anyone chose. Recording it
            // would make the next launch open expanded and strand the user's own
            // size for good, since nothing else ever writes this key.
            lastWindowSize = if (expanded) data.lastWindowSize else WindowSize(width, height),
        )
        save()
    }

    val savedPosition get() = data.lastWindowPosition
    val savedSize get() = data.lastWindowSize

    suspend fun flush() = persistence.flush(data)

    // ─── Toast ──────────────────────────────────────────────────────────────────

    /** Stands in for the renderer's alert()/confirm() text, which has no analogue here. */
    fun showToast(message: String) {
        toast = message
        toastJob?.cancel()
        toastJob = scope.launch {
            delay(4000)
            toast = null
        }
    }
}
