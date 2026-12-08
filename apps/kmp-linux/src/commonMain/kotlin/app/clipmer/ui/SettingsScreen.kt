package app.clipmer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The four panes of `#settings-view`, in the order the tab strip lists them. */
enum class SettingsTab(val label: String) {
    GENERAL("General"),
    APPEARANCE("Appearance"),
    SHORTCUTS("Shortcuts"),
    LICENSE("License"),
}

/** Statistics, as `get-stats` returns them. */
data class Stats(
    val historyTotal: Int,
    val historyNotes: Int,
    val totalGroups: Int,
    val groupedEntries: Int,
    val totalBytes: Long,
)

/**
 * Everything the settings view needs. Passing it as one object keeps the pane
 * stateless and keeps the call site in Main.kt honest about how much surface
 * area the pane actually has — 23 settings across four tabs.
 */
class SettingsModel(
    val tab: SettingsTab,
    val onTab: (SettingsTab) -> Unit,
    // General
    val autostart: Boolean,
    val autoPaste: Boolean,
    val autoPasteStatus: String?,
    val autoScrollTop: Boolean,
    val autoClearSearch: Boolean,
    val closeSettingsOnOpen: Boolean,
    val autoFocusFirst: Boolean,
    val rememberPosition: Boolean,
    val onAutostart: (Boolean) -> Unit,
    val onAutoPaste: (Boolean) -> Unit,
    val onAutoScrollTop: (Boolean) -> Unit,
    val onAutoClearSearch: (Boolean) -> Unit,
    val onCloseSettingsOnOpen: (Boolean) -> Unit,
    val onAutoFocusFirst: (Boolean) -> Unit,
    val onRememberPosition: (Boolean) -> Unit,
    // Appearance
    val theme: String,
    val accentColor: String,
    val minimalView: Boolean,
    val fontSize: Int,
    val onTheme: (String) -> Unit,
    val onAccentColor: (String) -> Unit,
    val onMinimalView: (Boolean) -> Unit,
    val onFontSize: (Int) -> Unit,
    // Shortcuts
    val shortcut: String,
    val recording: Boolean,
    val shortcutHint: String?,
    val onStartRecording: () -> Unit,
    // License
    val isPro: Boolean,
    val licenceEmail: String,
    val licenceInput: String,
    val licenceMessage: Pair<String, Boolean>?, // text to success?
    val onLicenceInput: (String) -> Unit,
    val onActivate: () -> Unit,
    val onBuyPro: () -> Unit,
    val onDeactivate: () -> Unit,
    val stats: Stats?,
    val backupMessage: Pair<String, Boolean>?,
    val onExportBackup: () -> Unit,
    val onImportBackup: () -> Unit,
    val onClearHistory: () -> Unit,
    val onResetSettings: () -> Unit,
    val version: String,
)

@Composable
fun SettingsScreen(m: SettingsModel, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Column(modifier.fillMaxWidth().background(p.surfaceBase)) {
        SettingsTabStrip(m.tab, m.onTab)
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            when (m.tab) {
                SettingsTab.GENERAL -> GeneralPane(m)
                SettingsTab.APPEARANCE -> AppearancePane(m)
                SettingsTab.SHORTCUTS -> ShortcutsPane(m)
                SettingsTab.LICENSE -> LicensePane(m)
            }
        }
    }
}

/** `#settings-tabs` — equal-width tabs with an accent underline on the active one. */
@Composable
private fun SettingsTabStrip(active: SettingsTab, onTab: (SettingsTab) -> Unit) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SettingsTab.entries.forEach { tab ->
                val interaction = remember { MutableInteractionSource() }
                val hovered by interaction.collectIsHoveredAsState()
                val isActive = tab == active
                Column(
                    Modifier.weight(1f).hoverable(interaction).clickable { onTab(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        tab.label,
                        color = when {
                            isActive -> p.accent
                            hovered -> p.textPrimary
                            else -> p.textMuted
                        },
                        fontSize = t.label.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                    Box(
                        Modifier.fillMaxWidth().height(2.dp)
                            .background(if (isActive) p.accent else Color.Transparent),
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.borderSubtle))
    }
}

// ─── General ────────────────────────────────────────────────────────────────────

@Composable
private fun GeneralPane(m: SettingsModel) {
    SettingsSection {
        SettingsTitle("Behavior")
        ToggleSettingRow("Start on login", m.autostart, m.onAutostart)
        ToggleSettingRow("Auto-paste on select", m.autoPaste, m.onAutoPaste)
        SettingsHint("Requires a one-time logout & login to activate.")
        m.autoPasteStatus?.let { SettingsHint(it, warning = true) }
        ToggleSettingRow("Scroll to top on open", m.autoScrollTop, m.onAutoScrollTop)
        ToggleSettingRow("Clear search on open", m.autoClearSearch, m.onAutoClearSearch)
        ToggleSettingRow("Close settings on open", m.closeSettingsOnOpen, m.onCloseSettingsOnOpen)
        ToggleSettingRow("Focus first item on open", m.autoFocusFirst, m.onAutoFocusFirst)
        ToggleSettingRow(
            "Remember window size and position",
            m.rememberPosition,
            m.onRememberPosition,
        )
    }
}

@Composable
private fun ToggleSettingRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    pro: Boolean = false,
    /**
     * `.pro-locked` sets pointer-events:none, which would make a Pro row a lapsed
     * customer is stuck ON unreachable — see applyProGating. Minimal view passes
     * false here while it is on, so it can always be switched off.
     */
    locked: Boolean = false,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).alpha(if (locked) 0.45f else 1f),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingsLabel(label)
            if (pro) ProBadge(Modifier.padding(start = 6.dp))
        }
        ToggleSwitch(checked, onChange, enabled = !locked)
    }
}

// ─── Appearance ─────────────────────────────────────────────────────────────────

@Composable
private fun AppearancePane(m: SettingsModel) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    SettingsSection {
        SettingsTitle("Appearance")

        // #theme-toggle — a two-segment control, both free.
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsLabel("Theme")
            Row(
                Modifier
                    .clip(RoundedCornerShape(Dimens.controlRadius))
                    .border(1.dp, p.borderDefault, RoundedCornerShape(Dimens.controlRadius)),
            ) {
                listOf("dark" to "Dark", "light" to "Light").forEach { (value, label) ->
                    val isActive = m.theme == value
                    Text(
                        label,
                        color = if (isActive) p.onAccent else p.textSecondary,
                        fontSize = t.small.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .background(if (isActive) p.accent else Color.Transparent)
                            .clickable { m.onTheme(value) }
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // #accent-picker is a native <input type="color">, which has no Compose
        // equivalent. A swatch row plus the hex field covers the same job without
        // pulling in a colour-picker dependency; the stored value is identical.
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsLabel("Accent color")
            Row(verticalAlignment = Alignment.CenterVertically) {
                ACCENT_PRESETS.forEach { hex ->
                    val selected = m.accentColor.equals(hex, ignoreCase = true)
                    Box(
                        Modifier
                            .padding(end = 4.dp)
                            .size(width = 20.dp, height = 20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(parseHexColor(hex) ?: p.accent)
                            .border(
                                if (selected) 2.dp else 1.dp,
                                if (selected) p.textPrimary else p.borderDefault,
                                RoundedCornerShape(4.dp),
                            )
                            .clickable { m.onAccentColor(hex) },
                    )
                }
                Box(Modifier.width(80.dp)) {
                    StyledTextField(
                        value = m.accentColor,
                        onValueChange = { v ->
                            m.onAccentColor(if (v.startsWith("#")) v else "#$v")
                        },
                        monospace = true,
                        fontSize = t.xs,
                    )
                }
            }
        }

        ToggleSettingRow(
            label = "Minimal view",
            checked = m.minimalView,
            onChange = m.onMinimalView,
            pro = !m.isPro,
            // Stuck-on stays operable so it can be turned off.
            locked = !m.isPro && !m.minimalView,
        )

        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsLabel("Font size")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Slider(
                    value = m.fontSize.toFloat(),
                    onValueChange = { m.onFontSize(it.toInt()) },
                    valueRange = 10f..18f,
                    steps = 7,
                    colors = SliderDefaults.colors(
                        thumbColor = p.accent,
                        activeTrackColor = p.accent,
                        inactiveTrackColor = p.surfaceInput,
                    ),
                    modifier = Modifier.width(80.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "${m.fontSize}px",
                    color = p.textSecondary,
                    fontSize = t.small.sp,
                    modifier = Modifier.width(34.dp),
                )
            }
        }
    }
}

/** The accent swatches offered in place of the native colour dialog. */
private val ACCENT_PRESETS = listOf("#E95420", "#7C6AF7", "#2F81F7", "#3FB950", "#DB61A2")

// ─── Shortcuts ──────────────────────────────────────────────────────────────────

@Composable
private fun ShortcutsPane(m: SettingsModel) {
    SettingsSection {
        SettingsTitle("Keyboard Shortcuts")
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsLabel("Toggle window")
            KeyCap(
                text = if (m.recording) "Press shortcut..." else m.shortcut,
                recording = m.recording,
                onClick = m.onStartRecording,
            )
        }
        // #shortcut-hint — only rendered when a shortcut fell back or never bound.
        m.shortcutHint?.let { SettingsHint(it, warning = true) }

        // The static list, verbatim from index.html.
        STATIC_SHORTCUTS.forEach { (label, keys) ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SettingsLabel(label)
                KeyCap(keys)
            }
        }
    }
}

private val STATIC_SHORTCUTS = listOf(
    "Navigate entries" to "↑ ↓",
    "Select entry" to "Enter",
    "Close window" to "Esc",
    "Search mode" to "Tab",
    "Cycle filter" to "Shift+Tab",
    "View full content" to "Shift+Enter",
    "Expand window" to "Ctrl+E",
    "Open settings" to "Ctrl+,",
    "Next settings tab" to "Tab",
    "Previous settings tab" to "Shift+Tab",
)

// ─── License ────────────────────────────────────────────────────────────────────

@Composable
private fun LicensePane(m: SettingsModel) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current

    SettingsSection {
        SettingsTitle("License")
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsLabel("Status")
            Text(
                if (m.isPro) "Pro" else "Free",
                color = if (m.isPro) p.accent else p.textSecondary,
                fontSize = t.label.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        if (m.isPro) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SettingsLabel("Email")
                SettingsValue(m.licenceEmail)
            }
            SecondaryButton("Deactivate", m.onDeactivate, modifier = Modifier.padding(top = 6.dp))
        } else {
            Box(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                StyledTextField(
                    value = m.licenceInput,
                    onValueChange = m.onLicenceInput,
                    placeholder = "Paste license key...",
                    monospace = true,
                    onSubmit = m.onActivate,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SecondaryButton("Activate", m.onActivate)
                PrimaryButton("Buy Pro", m.onBuyPro)
            }
        }
        m.licenceMessage?.let { (text, ok) -> Message(text, ok) }
    }

    SettingsSection {
        SettingsTitle("Statistics")
        val s = m.stats
        if (s == null) {
            SettingsHint("…")
        } else {
            listOf(
                "History entries" to s.historyTotal.toString(),
                "Notes" to s.historyNotes.toString(),
                "Groups" to s.totalGroups.toString(),
                "Grouped entries" to s.groupedEntries.toString(),
                "Storage used" to formatBytes(s.totalBytes),
            ).forEach { (label, value) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SettingsLabel(label)
                    SettingsValue(value)
                }
            }
        }
    }

    SettingsSection {
        SettingsTitle("Backup")
        // The badge goes on the description and the lock on the buttons, so a
        // free user can read what the feature is before deciding to pay for it.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Encrypted backup",
                color = p.textPrimary,
                fontSize = t.label.sp,
                fontWeight = FontWeight.Medium,
            )
            if (!m.isPro) ProBadge(Modifier.padding(start = 6.dp))
        }
        SettingsHint(
            "History, notes and folders in one password-protected file. " +
                "Your license key is never included.",
        )
        Row(
            Modifier.padding(top = 4.dp).alpha(if (m.isPro) 1f else 0.45f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SecondaryButton("Export…", m.onExportBackup, enabled = m.isPro)
            SecondaryButton("Import…", m.onImportBackup, enabled = m.isPro)
        }
        m.backupMessage?.let { (text, ok) -> Message(text, ok) }
    }

    SettingsSection {
        SettingsTitle("Danger zone", danger = true)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Clear history",
                    color = p.textPrimary,
                    fontSize = t.label.sp,
                    fontWeight = FontWeight.Medium,
                )
                SettingsHint(
                    "Removes clipboard entries from History. Entries saved in folders " +
                        "are kept. This can't be undone.",
                )
            }
            DangerButton("Clear", m.onClearHistory)
        }
    }

    // .settings-about
    Column(
        Modifier.fillMaxWidth().padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Clipmer v${m.version}", color = p.textMuted, fontSize = t.small.sp)
        val interaction = remember { MutableInteractionSource() }
        val hovered by interaction.collectIsHoveredAsState()
        Text(
            "Reset to defaults",
            color = if (hovered) p.accent else p.textMuted,
            fontSize = t.small.sp,
            modifier = Modifier
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(Dimens.controlRadius))
                .border(
                    1.dp,
                    if (hovered) p.accent else p.borderDefault,
                    RoundedCornerShape(Dimens.controlRadius),
                )
                .hoverable(interaction)
                .clickable(onClick = m.onResetSettings)
                .padding(horizontal = 16.dp, vertical = 6.dp),
        )
    }
}

/** `.license-message` — green on success, red on failure. */
@Composable
private fun Message(text: String, success: Boolean) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    Text(
        text,
        color = if (success) p.success else p.danger,
        fontSize = t.xs.sp,
        lineHeight = (t.xs * 1.4f).sp,
        modifier = Modifier.padding(vertical = 4.dp),
    )
}

/** Matches renderStats: KB below a megabyte, MB above, one decimal either way. */
fun formatBytes(bytes: Long): String =
    if (bytes < 1024 * 1024) {
        "%.1f KB".format(bytes / 1024.0)
    } else {
        "%.1f MB".format(bytes / (1024.0 * 1024.0))
    }
