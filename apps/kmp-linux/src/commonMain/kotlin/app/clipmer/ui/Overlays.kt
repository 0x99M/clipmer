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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.clipmer.model.Entry
import app.clipmer.model.Group

/**
 * The two modal overlays, the per-entry menu and the floating action button.
 *
 * `.viewer-overlay` is `position: fixed; inset: 0`, so in Compose these are
 * drawn as the last children of a full-size Box rather than as separate windows.
 * That also matches a deliberate detail of the original: the entry viewer needs
 * no rule to hide the folder strip, because it covers everything anyway.
 */

private const val MASK = "••••••••••"

/** The shared overlay shell: a dimming backdrop plus a centred panel. */
@Composable
private fun OverlayShell(
    onDismiss: () -> Unit,
    maxWidth: androidx.compose.ui.unit.Dp,
    content: @Composable ColumnShim.() -> Unit,
) {
    val p = LocalPalette.current
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(16.dp)
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .clip(RoundedCornerShape(Dimens.windowRadius))
                .background(p.surfacePopover)
                .border(1.dp, p.borderDefault, RoundedCornerShape(Dimens.windowRadius))
                // Swallow clicks so they do not reach the dismissing backdrop.
                .clickable(enabled = false) {},
        ) {
            with(ColumnShim) { content() }
        }
    }
}

object ColumnShim

/** `.viewer-header`. */
@Composable
private fun OverlayHeader(title: String, meta: String, onClose: () -> Unit) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    Column {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                title,
                color = p.textPrimary,
                fontSize = t.label.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.weight(1f))
            if (meta.isNotEmpty()) {
                Text(
                    meta,
                    color = p.textMuted,
                    fontSize = t.xs.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
            val interaction = remember { MutableInteractionSource() }
            val hovered by interaction.collectIsHoveredAsState()
            Box(
                Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (hovered) p.surfaceInput else Color.Transparent)
                    .hoverable(interaction)
                    .clickable(onClick = onClose)
                    .padding(4.dp),
            ) {
                Icon(
                    ClipmerIcons.Close,
                    contentDescription = "Close",
                    tint = if (hovered) p.textPrimary else p.textMuted,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.borderSubtle))
    }
}

/** `.viewer-footer`. */
@Composable
private fun OverlayFooter(content: @Composable () -> Unit) {
    val p = LocalPalette.current
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.borderSubtle))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
    }
}

/**
 * `#viewer-overlay` — the full-content viewer.
 *
 * A masked entry opens masked, and the length and line count are withheld while
 * it is: they leak the shape of the secret, which is often enough to identify
 * it. Revealing is per-open and never persists — `viewerRevealed` resets on
 * close, so a revealed secret is masked again next time.
 */
@Composable
fun ViewerOverlay(
    entry: Entry,
    revealed: Boolean,
    onToggleReveal: () -> Unit,
    onCopy: () -> Unit,
    onClose: () -> Unit,
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    val masked = entry.hidden && !revealed
    val scroll = rememberScrollState()

    OverlayShell(onDismiss = onClose, maxWidth = 560.dp) {
        OverlayHeader(
            title = if (masked) "Hidden entry" else "Full content",
            meta = if (masked) "Masked" else buildString {
                val chars = entry.content.length
                val lines = entry.content.count { it == '\n' } + 1
                append("%,d chars · %d line%s".format(chars, lines, if (lines == 1) "" else "s"))
                if (entry.truncated) append(" · truncated")
            },
            onClose = onClose,
        )
        Box(Modifier.heightIn(max = 420.dp).verticalScroll(scroll).padding(14.dp)) {
            Text(
                if (masked) MASK else entry.content,
                color = if (masked) p.textMuted else p.textPrimary,
                fontSize = t.base.sp,
                lineHeight = (t.base * 1.5f).sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = if (masked) (t.base * 0.28f).sp else 0.sp,
            )
        }
        OverlayFooter {
            if (entry.hidden) {
                SecondaryButton(if (revealed) "Hide" else "Reveal", onToggleReveal)
            }
            PrimaryButton("Copy", onCopy)
        }
    }
}

/** Which half of the backup flow the overlay is showing. */
enum class BackupMode { EXPORT, IMPORT }

@Composable
fun BackupOverlay(
    mode: BackupMode,
    meta: String,
    password: String,
    confirmPassword: String,
    replaceMode: Boolean,
    error: String?,
    busy: Boolean,
    onPassword: (String) -> Unit,
    onConfirmPassword: (String) -> Unit,
    onReplaceMode: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onClose: () -> Unit,
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current

    OverlayShell(onDismiss = { if (!busy) onClose() }, maxWidth = 460.dp) {
        OverlayHeader(
            title = if (mode == BackupMode.EXPORT) "Export backup" else "Import backup",
            meta = meta,
            onClose = { if (!busy) onClose() },
        )
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (mode == BackupMode.EXPORT) {
                    // Says hidden entries are included, because the whole point of
                    // marking one hidden is that it should not turn up where you
                    // did not expect it.
                    "Your history, notes and folders go into one encrypted file — hidden " +
                        "entries included. There is no recovery: forget this password and " +
                        "the file can never be opened again."
                } else {
                    "Enter the password this backup was created with."
                },
                color = p.textSecondary,
                fontSize = t.small.sp,
                lineHeight = (t.small * 1.5f).sp,
            )

            BackupField("Password") {
                StyledTextField(
                    value = password,
                    onValueChange = onPassword,
                    monospace = true,
                    password = true,
                    onSubmit = onSubmit,
                )
            }

            if (mode == BackupMode.EXPORT) {
                BackupField("Confirm password") {
                    StyledTextField(
                        value = confirmPassword,
                        onValueChange = onConfirmPassword,
                        monospace = true,
                        password = true,
                        onSubmit = onSubmit,
                    )
                }
            } else {
                BackupField("Existing history") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RadioRow(
                            selected = !replaceMode,
                            label = "Merge — keep what is here and add what is missing",
                            onClick = { onReplaceMode(false) },
                        )
                        // Replace is the destructive half, so it reads as a warning
                        // the moment it is chosen rather than only in the confirm.
                        RadioRow(
                            selected = replaceMode,
                            label = "Replace — discard everything here first",
                            danger = replaceMode,
                            onClick = { onReplaceMode(true) },
                        )
                    }
                }
            }

            error?.let {
                Text(
                    it,
                    color = p.danger,
                    fontSize = t.xs.sp,
                    lineHeight = (t.xs * 1.4f).sp,
                )
            }
        }
        OverlayFooter {
            SecondaryButton("Cancel", { if (!busy) onClose() }, enabled = !busy)
            PrimaryButton(
                label = when {
                    busy && mode == BackupMode.EXPORT -> "Encrypting…"
                    busy -> "Decrypting…"
                    mode == BackupMode.EXPORT -> "Export"
                    else -> "Import"
                },
                onClick = onSubmit,
                enabled = !busy,
            )
        }
    }
}

/** `.backup-field`. */
@Composable
private fun BackupField(label: String, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = p.textMuted, fontSize = t.xs.sp)
        content()
    }
}

/** `.backup-radio`. */
@Composable
private fun RadioRow(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    danger: Boolean = false,
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            Modifier
                .padding(top = 2.dp)
                .size(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .border(
                    if (selected) 4.dp else 1.dp,
                    if (selected) p.accent else p.borderInput,
                    RoundedCornerShape(7.dp),
                ),
        )
        Text(
            label,
            color = if (danger) p.danger else p.textSecondary,
            fontSize = t.small.sp,
            lineHeight = (t.small * 1.4f).sp,
        )
    }
}

/** Which view the per-entry menu is showing. */
enum class EntryMenuView { MAIN, FOLDERS }

/**
 * `.entry-menu` — the per-entry actions popover.
 *
 * Positioned by the caller. Delete is two-step: the first click relabels to
 * "Click again to confirm" rather than opening a dialog, matching the original.
 */
@Composable
fun EntryMenu(
    entry: Entry,
    groups: List<Group>,
    isPro: Boolean,
    view: EntryMenuView,
    onView: (EntryMenuView) -> Unit,
    onAddToFolder: (Group) -> Unit,
    onRemoveFromFolder: (Group) -> Unit,
    onCreateFolderAndAdd: (String) -> Unit,
    onOpenViewer: () -> Unit,
    onToggleHidden: () -> Unit,
    onDelete: () -> Unit,
    onBuyPro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    var confirmingDelete by remember { mutableStateOf(false) }
    var creatingFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    Column(
        modifier
            .widthIn(min = 180.dp, max = 240.dp)
            .clip(RoundedCornerShape(Dimens.rowRadius))
            .background(p.surfacePopover)
            .border(1.dp, p.borderDefault, RoundedCornerShape(Dimens.rowRadius))
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        when (view) {
            EntryMenuView.MAIN -> {
                MenuItem(
                    label = "Add to folder",
                    icon = ClipmerIcons.Folder,
                    onClick = { onView(EntryMenuView.FOLDERS) },
                    trailing = {
                        if (!isPro) ProBadge() else Text("›", color = p.textMuted, fontSize = t.small.sp)
                    },
                )
                MenuItem("View full content", onOpenViewer, icon = ClipmerIcons.Eye)
                MenuItem(
                    label = if (entry.hidden) "Unhide" else "Hide",
                    onClick = onToggleHidden,
                    icon = if (entry.hidden) ClipmerIcons.Eye else ClipmerIcons.EyeOff,
                )
                MenuSeparator()
                MenuItem(
                    label = if (confirmingDelete) "Click again to confirm" else "Delete",
                    onClick = {
                        if (confirmingDelete) onDelete() else confirmingDelete = true
                    },
                    icon = ClipmerIcons.Trash,
                    danger = true,
                )
            }

            EntryMenuView.FOLDERS -> {
                // .entry-menu-back
                MenuItem(
                    label = "Actions",
                    icon = ClipmerIcons.ChevronLeft,
                    onClick = { onView(EntryMenuView.MAIN) },
                )
                MenuSeparator()

                if (!isPro) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            "Organize entries with folders.",
                            color = p.textSecondary,
                            fontSize = t.xs.sp,
                        )
                        PrimaryButton("Get Clipmer Pro", onBuyPro)
                    }
                    return@Column
                }

                if (groups.isEmpty() && !creatingFolder) {
                    Text(
                        "No folders yet. Create one below.",
                        color = p.textSecondary,
                        fontSize = t.xs.sp,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
                    )
                }

                groups.forEach { group ->
                    val isMember = entry.id in group.memberIds
                    MenuItem(
                        label = group.name,
                        onClick = {
                            if (isMember) onRemoveFromFolder(group) else onAddToFolder(group)
                        },
                        leading = { MenuCheck(isMember) },
                    )
                }

                if (creatingFolder) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        StyledTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            placeholder = "Folder name",
                            focused = true,
                            onSubmit = {
                                if (newFolderName.isNotBlank()) {
                                    onCreateFolderAndAdd(newFolderName.trim())
                                }
                                creatingFolder = false
                                newFolderName = ""
                            },
                        )
                    }
                } else {
                    MenuItem(
                        label = "New folder…",
                        onClick = { creatingFolder = true; newFolderName = "" },
                        leading = {
                            Box(Modifier.size(13.dp), contentAlignment = Alignment.Center) {
                                Text("+", color = p.textSecondary, fontSize = t.small.sp)
                            }
                        },
                    )
                }
            }
        }
    }
}

/** `.filter-menu` — the same popover shape, listing All plus every folder. */
@Composable
fun FilterMenu(
    groups: List<Group>,
    activeFilter: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    Column(
        modifier
            .widthIn(min = 200.dp, max = 260.dp)
            .clip(RoundedCornerShape(Dimens.rowRadius))
            .background(p.surfacePopover)
            .border(1.dp, p.borderDefault, RoundedCornerShape(Dimens.rowRadius))
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        MenuItem(
            label = "All entries",
            onClick = { onSelect("all") },
            leading = { MenuCheck(activeFilter == "all") },
        )
        groups.forEach { g ->
            MenuItem(
                label = g.name,
                onClick = { onSelect(g.id) },
                leading = { MenuCheck(activeFilter == g.id) },
            )
        }
    }
}

/**
 * `#fab` — a trigger that reveals two pills on hover.
 *
 * Hidden entirely while Settings or Folders is open (`body.settings-open #fab`),
 * which is why those views carry their own round back button in the same corner.
 */
@Composable
fun Fab(
    onFolders: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Column(
        modifier.hoverable(interaction),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (hovered) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FabAction("Folders", ClipmerIcons.Folder, onFolders)
                FabAction("Settings", ClipmerIcons.Settings, onSettings)
            }
        }
        // .fab-trigger
        val triggerInteraction = remember { MutableInteractionSource() }
        val triggerHovered by triggerInteraction.collectIsHoveredAsState()
        Box(
            Modifier
                .size(Dimens.fabSize)
                .clip(RoundedCornerShape(Dimens.fabSize / 2))
                .background(if (triggerHovered) p.accentHover else p.accent)
                .hoverable(triggerInteraction),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                ClipmerIcons.DotsVertical,
                contentDescription = "Menu",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** `.fab-action` — a pill. */
@Composable
private fun FabAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(p.surfaceRaised)
            .border(
                1.dp,
                if (hovered) p.accent else p.borderDefault,
                RoundedCornerShape(999.dp),
            )
            .hoverable(interaction)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (hovered) p.accent else p.textPrimary,
            modifier = Modifier.size(13.dp),
        )
        Text(
            label,
            color = if (hovered) p.accent else p.textPrimary,
            fontSize = t.label.sp,
        )
    }
}

/** `#settings-back-btn` / `#folders-back-btn` — the FAB's round shape, reused. */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(
        modifier
            .size(Dimens.fabSize)
            .clip(RoundedCornerShape(Dimens.fabSize / 2))
            .background(if (hovered) p.accentHover else p.accent)
            .hoverable(interaction)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            ClipmerIcons.ChevronLeft,
            contentDescription = "Back",
            tint = Color.White,
            modifier = Modifier.size(16.dp),
        )
    }
}
