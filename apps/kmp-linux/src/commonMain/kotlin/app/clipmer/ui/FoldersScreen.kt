package app.clipmer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.clipmer.model.Group

/**
 * `#folders-view` — the folder manager.
 *
 * Create and rename happen inline, matching `startCreateFolderInline` and
 * `startRenameFolderInline`: Enter commits, Escape cancels, and losing focus
 * commits rather than discarding, because discarding a name someone has just
 * typed is the more annoying of the two failures.
 *
 * Delete asks first. Rename and delete are Pro-gated in the UI the same way the
 * main process gates them — except deletion, which main deliberately leaves
 * ungated so a lapsed customer can still clean up: folder members are exempt
 * from both Clear History and the entry cap, so an unremovable folder would keep
 * old entries alive forever.
 */
@Composable
fun FoldersScreen(
    groups: List<Group>,
    isPro: Boolean,
    onOpenFolder: (String) -> Unit,
    onCreate: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (Group) -> Unit,
    onBuyPro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current

    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var renamingId by remember { mutableStateOf<String?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var confirmingDelete by remember { mutableStateOf<String?>(null) }

    Column(modifier.fillMaxWidth().background(p.surfaceBase)) {
        // .folders-view-header
        Column(Modifier.fillMaxWidth()) {
            Text(
                "Folders",
                color = p.textPrimary,
                fontSize = t.base.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
            )
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.borderSubtle))
        }

        if (!isPro) {
            FoldersUpgradeCard(onBuyPro)
            return@Column
        }

        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 12.dp)) {
            // .folder-create-btn
            val interaction = remember { MutableInteractionSource() }
            val hovered by interaction.collectIsHoveredAsState()
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(Dimens.rowRadius))
                    .background(if (hovered) p.accentMuted else Color.Transparent)
                    .dashedBorder(if (hovered) p.accent else p.borderDefault, Dimens.rowRadius)
                    .hoverable(interaction)
                    .clickable { creating = true; newName = "" }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    ClipmerIcons.Plus,
                    contentDescription = null,
                    tint = if (hovered) p.accent else p.textSecondary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    "New folder",
                    color = if (hovered) p.accent else p.textSecondary,
                    fontSize = t.label.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            if (creating) {
                InlineNameField(
                    value = newName,
                    placeholder = "Folder name",
                    onChange = { newName = it },
                    onCommit = {
                        if (newName.isNotBlank()) onCreate(newName.trim())
                        creating = false
                        newName = ""
                    },
                    onCancel = { creating = false; newName = "" },
                )
            }

            if (groups.isEmpty() && !creating) {
                Text(
                    "No folders yet. Click \"New folder\" to create one.",
                    color = p.textMuted,
                    fontSize = t.small.sp,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 16.dp),
                )
            }

            groups.forEach { group ->
                if (renamingId == group.id) {
                    InlineNameField(
                        value = renameValue,
                        placeholder = group.name,
                        onChange = { renameValue = it },
                        onCommit = {
                            if (renameValue.isNotBlank() && renameValue.trim() != group.name) {
                                onRename(group.id, renameValue.trim())
                            }
                            renamingId = null
                        },
                        onCancel = { renamingId = null },
                    )
                } else {
                    FolderRow(
                        group = group,
                        confirmingDelete = confirmingDelete == group.id,
                        onOpen = { onOpenFolder(group.id) },
                        onRename = { renamingId = group.id; renameValue = group.name },
                        onDelete = {
                            if (confirmingDelete == group.id) {
                                onDelete(group)
                                confirmingDelete = null
                            } else {
                                confirmingDelete = group.id
                            }
                        },
                    )
                }
            }
        }
    }
}

/** `.folder-row` — actions fade in on hover. */
@Composable
private fun FolderRow(
    group: Group,
    confirmingDelete: Boolean,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp)
            .clip(RoundedCornerShape(Dimens.rowRadius))
            .background(if (hovered) p.borderSubtle else Color.Transparent)
            .hoverable(interaction)
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            ClipmerIcons.Folder,
            contentDescription = null,
            tint = p.accent,
            modifier = Modifier.size(14.dp),
        )
        Text(
            group.name,
            color = p.textPrimary,
            fontSize = t.label.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (confirmingDelete) {
            Text(
                "Click again to confirm",
                color = p.danger,
                fontSize = t.xs.sp,
            )
        }
        Row(
            Modifier.alpha(if (hovered || confirmingDelete) 1f else 0f),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            FolderActionButton(ClipmerIcons.Pencil, "Rename", onRename)
            FolderActionButton(ClipmerIcons.Trash, "Delete", onDelete, danger = true)
        }
    }
}

/** `.folder-action-btn`. */
@Composable
private fun FolderActionButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    danger: Boolean = false,
) {
    val p = LocalPalette.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(
        Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (hovered) p.surfaceInput else Color.Transparent)
            .hoverable(interaction)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = when {
                hovered && danger -> p.danger
                hovered -> p.accent
                else -> p.textMuted
            },
            modifier = Modifier.size(13.dp),
        )
    }
}

/** `.folder-inline-input` — an accent-bordered field for create and rename. */
@Composable
private fun InlineNameField(
    value: String,
    placeholder: String,
    onChange: (String) -> Unit,
    onCommit: () -> Unit,
    onCancel: () -> Unit,
) {
    val t = LocalTypeScale.current
    val focus = remember { FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    Box(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp)
            .focusRequester(focus)
            .onEscapeOrEnter(onEscape = onCancel, onEnter = onCommit),
    ) {
        StyledTextField(
            value = value,
            onValueChange = onChange,
            placeholder = placeholder,
            focused = true,
            fontSize = t.label,
            onSubmit = onCommit,
        )
    }
}

/** Enter commits, Escape cancels — the contract both inline editors use. */
private fun Modifier.onEscapeOrEnter(onEscape: () -> Unit, onEnter: () -> Unit): Modifier =
    this.onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (event.key) {
            Key.Escape -> { onEscape(); true }
            Key.Enter, Key.NumPadEnter -> { onEnter(); true }
            else -> false
        }
    }
