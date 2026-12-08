package app.clipmer.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * On-disk shapes, kept byte-compatible with what electron-store writes to
 * `clipmer-data.json` so the same file can be read by either build. That is not
 * cosmetic: it is the only way to evaluate this port against a real history
 * rather than an empty one, and it is what a migration would have to do anyway.
 *
 * Unknown keys are tolerated on read (see Persistence.kt) because the Electron
 * build has accumulated keys this one does not model yet, and dropping them on
 * the next write would quietly corrupt the user's settings.
 */
@Serializable
data class Entry(
    val id: String,
    val type: String = "text",
    val content: String,
    val preview: String = "",
    val truncated: Boolean = false,
    val timestamp: Long,
    val note: String = "",
    val hidden: Boolean = false,
)

@Serializable
data class Group(
    val id: String,
    val name: String,
    val memberIds: List<String> = emptyList(),
    val createdAt: Long,
)

@Serializable
data class WindowBox(val x: Int, val y: Int)

@Serializable
data class WindowSize(val width: Int, val height: Int)

/**
 * Defaults mirror the `defaults:` block in linux/main.js.
 */
@Serializable
data class Settings(
    val theme: String = "dark",
    val accentColor: String = DEFAULT_ACCENT,
    val shortcut: String = "",
    val autoPaste: Boolean = false,
    val autoScrollTop: Boolean = true,
    val autoClearSearch: Boolean = true,
    val closeSettingsOnOpen: Boolean = true,
    val autoFocusFirst: Boolean = false,
    val activeFilter: String = "all",
    val fontSize: Int = 13,
    val minimalView: Boolean = false,
    val rememberPosition: Boolean = true,
    val firstLaunch: Boolean = true,
    val licenseKey: String = "",
    val licenseEmail: String = "",
    @SerialName("lastWindowPosition") val lastWindowPosition: WindowBox? = null,
    @SerialName("lastWindowSize") val lastWindowSize: WindowSize? = null,
) {
    companion object {
        /**
         * The shipped renderer/style.css uses Ubuntu orange; .claude/CLAUDE.md
         * specifies #7c6af7. The rule wins here — see ui/Theme.kt, which carries
         * both palettes behind one switch so the discrepancy is settled in one
         * place rather than scattered through the UI.
         */
        const val DEFAULT_ACCENT = "#7c6af7"
    }
}

/** The complete persisted document. */
@Serializable
data class ClipmerData(
    val history: List<Entry> = emptyList(),
    val groups: List<Group> = emptyList(),
    val theme: String = "dark",
    val accentColor: String = Settings.DEFAULT_ACCENT,
    /**
     * Empty means "not chosen by the user", and the profile's own default
     * applies. It must NOT default to Ctrl+Shift+D here: the dev profile has to
     * resolve to a different combination from the production app, and a model
     * default silently overrode the profile's — which bound the dev build to the
     * production hotkey on its first run.
     */
    val shortcut: String = "",
    val autoPaste: Boolean = false,
    val autoScrollTop: Boolean = true,
    val autoClearSearch: Boolean = true,
    val closeSettingsOnOpen: Boolean = true,
    val autoFocusFirst: Boolean = false,
    val activeFilter: String = "all",
    val fontSize: Int = 13,
    val minimalView: Boolean = false,
    val rememberPosition: Boolean = true,
    val firstLaunch: Boolean = true,
    val licenseKey: String = "",
    val licenseEmail: String = "",
    val lastWindowPosition: WindowBox? = null,
    val lastWindowSize: WindowSize? = null,
)
