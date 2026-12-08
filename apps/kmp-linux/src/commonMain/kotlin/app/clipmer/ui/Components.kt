package app.clipmer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.TextStyle

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.clipmer.model.Entry
import app.clipmer.model.Group

/**
 * The history view's chrome and rows, matching renderer/index.html element for
 * element and renderer/style.css measurement for measurement.
 *
 * Masked entries render exactly ten bullets, as `render()` does. The count is
 * deliberately fixed and not derived from the content's length — a mask whose
 * width tracked the secret would leak the shape of it, which is often enough to
 * identify it.
 */

private const val MASK = "••••••••••"

/** `body.minimal #drag-strip` — the only drag handle once the header is hidden. */
@Composable
fun DragStrip(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(Dimens.dragStripHeight)
            // cursor: grab. The strip is 8px of transparent nothing, so the
            // cursor is the only thing that says it can be grabbed; the header
            // it stands in for needs no such hint and the stylesheet gives it
            // none. Hand rather than grab because that is as close as Compose's
            // cross-platform icons get.
            .pointerHoverIcon(PointerIcon.Hand),
    )
}

/** `#header`, border-bottom included. */
@Composable
fun HeaderBar(
    entryCount: Int,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    // The border-bottom is a child rather than a sibling because the caller
    // makes the whole header the window's drag handle, and a drag region is a
    // single node: emitting the rule alongside the row would stack it over the
    // row instead of under it.
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(Dimens.headerHeight)
                .background(p.surfaceHeaderbar)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Clipmer",
                color = p.textPrimary,
                fontSize = t.base.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.weight(1f))
            // #header-right — a flex row with an 8px gap, carved out of the
            // header's drag region so the count is not a drag handle and the
            // expand button cannot be mistaken for one.
            Row(
                Modifier.noWindowDrag(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (entryCount > 0) {
                    Text("$entryCount items", color = p.textSecondary, fontSize = t.small.sp)
                }
                // #expand-btn — a 14px circle on the border colour, accent on hover.
                val interaction = remember { MutableInteractionSource() }
                val hovered by interaction.collectIsHoveredAsState()
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (hovered) p.accent else p.borderInput)
                        .hoverable(interaction)
                        .clickable(onClick = onToggleExpand),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (expanded) ClipmerIcons.Collapse else ClipmerIcons.Expand,
                        contentDescription = if (expanded) "Collapse window" else "Expand window",
                        tint = if (hovered) Color.White else p.textSecondary,
                        modifier = Modifier.size(8.dp),
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.borderDefault))
    }
}

/** `#search-bar` — input with leading icon, trailing mode badge, filter button. */
@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    notesMode: Boolean,
    onToggleMode: () -> Unit,
    filterActive: Boolean,
    filterCount: Int,
    onFilterClick: () -> Unit,
    searchFocus: FocusRequester,
    modifier: Modifier = Modifier,
    filterMenuOpen: Boolean = false,
    filterMenu: @Composable () -> Unit = {},
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    Row(
        modifier.fillMaxWidth().background(p.surfaceBase).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // #search is no-drag: in minimal view the bar around it becomes a drag
        // region, and a press that lands on the field has to put the caret there
        // rather than pick the window up.
        Box(
            Modifier
                .weight(1f)
                .noWindowDrag()
                .clip(RoundedCornerShape(Dimens.controlRadius))
                .background(p.surfaceInput)
                .border(1.dp, p.borderInput, RoundedCornerShape(Dimens.controlRadius)),
            contentAlignment = Alignment.CenterStart,
        ) {
            Icon(
                ClipmerIcons.Search,
                contentDescription = null,
                tint = p.textMuted,
                modifier = Modifier.padding(start = 12.dp).size(14.dp),
            )
            Box(Modifier.padding(start = 34.dp, end = 80.dp, top = 8.dp, bottom = 8.dp)) {
                if (query.isEmpty()) {
                    Text(
                        if (notesMode) "Search notes..." else "Search...",
                        color = p.textMuted,
                        fontSize = t.base.sp,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = p.textPrimary, fontSize = t.base.sp),
                    cursorBrush = SolidColor(p.accent),
                    modifier = Modifier.fillMaxWidth().focusRequester(searchFocus),
                )
            }
            // #search-mode-badge, with its own nested <kbd>.
            Row(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (notesMode) p.accent else p.surfaceRaised)
                    .border(
                        1.dp,
                        if (notesMode) p.accent else p.borderDefault,
                        RoundedCornerShape(4.dp),
                    )
                    .clickable(onClick = onToggleMode)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (notesMode) "notes" else "content",
                    color = if (notesMode) Color.White else p.textSecondary,
                    fontSize = t.xs.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    "tab",
                    color = if (notesMode) Color.White.copy(alpha = 0.7f) else p.textMuted,
                    fontSize = t.xxs.sp,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (notesMode) Color.White.copy(alpha = 0.2f) else p.borderDefault
                        )
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        }

        // .filter-btn — shows a count instead of the funnel once a folder is active.
        val interaction = remember { MutableInteractionSource() }
        val hovered by interaction.collectIsHoveredAsState()
        Box(
            Modifier
                .height(36.dp)
                .widthIn(min = 36.dp)
                .clip(RoundedCornerShape(Dimens.controlRadius))
                .background(if (filterActive) p.accent else p.surfaceInput)
                .border(
                    1.dp,
                    if (filterActive || hovered) p.accent else p.borderInput,
                    RoundedCornerShape(Dimens.controlRadius),
                )
                .hoverable(interaction)
                .clickable(onClick = onFilterClick)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (filterActive) {
                Text(
                    filterCount.toString(),
                    color = Color.White,
                    fontSize = t.label.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                Icon(
                    ClipmerIcons.Filter,
                    contentDescription = "Filter entries",
                    tint = if (hovered) p.accent else p.textSecondary,
                    modifier = Modifier.size(14.dp),
                )
            }
            if (filterMenuOpen) {
                AnchoredPopup(alignRight = true, content = filterMenu)
            }
        }
    }
}

/**
 * A popover anchored below its parent, flipping above when there is no room.
 *
 * This replaces `positionEntryMenu()`, which measures the anchor and the menu
 * with getBoundingClientRect and clamps to the viewport by hand. Compose's
 * PopupPositionProvider is handed the same numbers and does the clamping, so
 * the arithmetic lives in one place instead of being repeated for the filter
 * menu and the entry menu.
 */
@Composable
internal fun AnchoredPopup(alignRight: Boolean, content: @Composable () -> Unit) {
    androidx.compose.ui.window.Popup(
        popupPositionProvider = remember(alignRight) {
            object : androidx.compose.ui.window.PopupPositionProvider {
                override fun calculatePosition(
                    anchorBounds: androidx.compose.ui.unit.IntRect,
                    windowSize: androidx.compose.ui.unit.IntSize,
                    layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                    popupContentSize: androidx.compose.ui.unit.IntSize,
                ): androidx.compose.ui.unit.IntOffset {
                    val gap = 4
                    var x = if (alignRight) {
                        anchorBounds.right - popupContentSize.width
                    } else {
                        anchorBounds.left
                    }
                    var y = anchorBounds.bottom + gap
                    if (y + popupContentSize.height > windowSize.height) {
                        y = (anchorBounds.top - popupContentSize.height - gap).coerceAtLeast(gap)
                    }
                    x = x.coerceIn(gap, (windowSize.width - popupContentSize.width - gap).coerceAtLeast(gap))
                    return androidx.compose.ui.unit.IntOffset(x, y)
                }
            }
        },
        content = { content() },
    )
}

/**
 * `#folder-tabs`. Hidden entirely when there are no folders — a lone "All" tab
 * would cost 30px of a 500px window to say nothing.
 *
 * Counts are against the history actually loaded, matching the filter button's
 * badge: a folder's memberIds can outlive the entries they name.
 */
@Composable
fun FolderTabs(
    groups: List<Group>,
    history: List<Entry>,
    activeFilter: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (groups.isEmpty()) return
    val p = LocalPalette.current
    val ids = remember(history) { history.mapTo(HashSet()) { it.id } }
    val scroll = androidx.compose.foundation.rememberScrollState()

    Column(modifier.fillMaxWidth().background(p.surfaceBase)) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScrollNoBar(scroll)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            FolderTab("All", history.size, activeFilter == "all") { onSelect("all") }
            groups.forEach { g ->
                FolderTab(
                    name = g.name,
                    count = g.memberIds.count { it in ids },
                    active = activeFilter == g.id,
                ) { onSelect(g.id) }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.borderSubtle))
    }
}

/**
 * The strip scrolls past about four folders at the 380px minimum width, and
 * `scrollbar-width: none` hides the bar there because it would eat more height
 * than the tabs themselves. Compose draws no bar unless asked, so this is just
 * the scroll.
 */
private fun Modifier.horizontalScrollNoBar(
    state: androidx.compose.foundation.ScrollState,
): Modifier = this.horizontalScroll(state)

@Composable
private fun FolderTab(name: String, count: Int, active: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier
                .widthIn(max = 140.dp)
                .hoverable(interaction)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                name,
                color = when {
                    active -> p.accent
                    hovered -> p.textPrimary
                    else -> p.textMuted
                },
                fontSize = t.label.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(
                count.toString(),
                color = if (active) p.accent else p.textMuted,
                fontSize = t.xxs.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (active) p.accentMuted else p.surfaceRaised)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
        Box(
            Modifier
                .width(if (active) 60.dp else 0.dp)
                .height(2.dp)
                .background(if (active) p.accent else Color.Transparent),
        )
    }
}

/** `.history-entry`. */
@Composable
fun HistoryRow(
    entry: Entry,
    memberGroups: List<Group>,
    selected: Boolean,
    isPro: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    onActionsClick: () -> Unit,
    onNoteChange: (String) -> Unit,
    onNoteCommit: () -> Unit,
    onChipClick: (Group) -> Unit,
    menuOpen: Boolean = false,
    menu: @Composable () -> Unit = {},
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .clip(RoundedCornerShape(Dimens.rowRadius))
            .background(
                when {
                    selected -> p.accentMuted
                    hovered -> p.borderSubtle
                    else -> Color.Transparent
                }
            )
            .hoverable(interaction)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // .entry-type-badge.badge-text — always "T"; image entries were removed.
            Box(
                Modifier
                    .padding(top = 1.dp)
                    .size(Dimens.typeBadge)
                    .clip(RoundedCornerShape(Dimens.controlRadius))
                    .background(p.borderDefault),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "T",
                    color = p.textSecondary,
                    fontSize = t.xs.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Column(Modifier.weight(1f)) {
                Text(
                    if (entry.hidden) MASK else entry.preview,
                    color = if (entry.hidden) p.textMuted else p.textPrimary,
                    fontSize = t.base.sp,
                    lineHeight = (t.base * 1.5f).sp,
                    // body.expanded unsets -webkit-line-clamp, so the full
                    // preview shows once the window is zoomed.
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    fontFamily = if (entry.hidden) FontFamily.Monospace else FontFamily.Default,
                    letterSpacing = if (entry.hidden) (t.base * 0.15f).sp else 0.sp,
                )
                Text(
                    timeAgo(entry.timestamp),
                    color = p.textMuted,
                    fontSize = t.small.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )

                // .note-input — Pro only, and locked while the entry is masked so
                // the mask can never be saved over the real note.
                if (isPro) {
                    NoteField(
                        entry = entry,
                        onChange = onNoteChange,
                        onCommit = onNoteCommit,
                    )
                }
            }

            // .entry-actions-btn
            val actionsInteraction = remember { MutableInteractionSource() }
            val actionsHovered by actionsInteraction.collectIsHoveredAsState()
            Box(
                Modifier
                    .size(Dimens.typeBadge)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (actionsHovered) p.surfaceInput else Color.Transparent)
                    .hoverable(actionsInteraction)
                    .clickable(onClick = onActionsClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    ClipmerIcons.DotsVertical,
                    contentDescription = "More actions",
                    tint = if (actionsHovered) p.accent else p.textMuted,
                    modifier = Modifier.size(14.dp),
                )
                if (menuOpen) {
                    AnchoredPopup(alignRight = true, content = menu)
                }
            }
        }

        // .entry-chips — their own line at the row's left edge.
        if (memberGroups.isNotEmpty()) {
            FlowRow(
                Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                memberGroups.forEach { group -> EntryChip(group) { onChipClick(group) } }
            }
        }
        Box(Modifier.fillMaxWidth().padding(top = 11.dp).height(1.dp).background(p.borderSubtle))
    }
}

@Composable
private fun NoteField(entry: Entry, onChange: (String) -> Unit, onCommit: () -> Unit) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val locked = entry.hidden

    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (hovered && !locked) p.surfaceInput else Color.Transparent)
            .border(
                1.dp,
                if (hovered && !locked) p.borderInput else Color.Transparent,
                RoundedCornerShape(4.dp),
            )
            .hoverable(interaction)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        if (locked) {
            Text(
                if (entry.note.isNotEmpty()) MASK else "",
                color = p.textMuted,
                fontSize = t.small.sp,
                fontFamily = FontFamily.Monospace,
            )
        } else {
            if (entry.note.isEmpty()) {
                Text("Add a note...", color = p.textMuted, fontSize = t.small.sp)
            }
            BasicTextField(
                value = entry.note,
                // maxLength="500" on the input.
                onValueChange = { if (it.length <= 500) onChange(it) },
                singleLine = true,
                textStyle = TextStyle(color = p.textSecondary, fontSize = t.small.sp),
                cursorBrush = SolidColor(p.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** `.entry-chip` — click removes the entry from that folder. */
@Composable
private fun EntryChip(group: Group, onClick: () -> Unit) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .widthIn(max = 140.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (hovered) p.accent else p.accentMuted)
            .hoverable(interaction)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            ClipmerIcons.Folder,
            contentDescription = null,
            tint = if (hovered) Color.White else p.accent,
            modifier = Modifier.size(9.dp),
        )
        Text(
            group.name,
            color = if (hovered) Color.White else p.accent,
            fontSize = t.xs.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** `.load-more` — a dashed row that reveals another page. */
@Composable
fun LoadMoreRow(remaining: Int, pageSize: Int, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val lit = hovered || selected
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp)
            .clip(RoundedCornerShape(Dimens.rowRadius))
            .background(if (lit) p.accentMuted else Color.Transparent)
            .dashedBorder(if (lit) p.accent else p.borderDefault, Dimens.rowRadius)
            .hoverable(interaction)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "Load ${minOf(pageSize, remaining)} more · $remaining hidden",
            color = if (lit) p.accent else p.textSecondary,
            fontSize = t.label.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/** `#empty-state`. */
@Composable
fun EmptyState(modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    Column(
        modifier.fillMaxSize().padding(40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            ClipmerIcons.Clipboard,
            contentDescription = null,
            tint = p.textMuted,
            modifier = Modifier.size(32.dp).alpha(0.5f).padding(bottom = 12.dp),
        )
        Text(
            "Nothing copied yet",
            color = p.textSecondary,
            fontSize = t.base.sp,
            fontWeight = FontWeight.Medium,
        )
        Text(
            "Copy something to get started",
            color = p.textMuted,
            fontSize = t.small.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** `.folder-filter-empty` — the contextual empty state inside a folder. */
@Composable
fun FolderFilterEmpty(folderName: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    Column(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row {
            Text("No entries in ", color = p.textSecondary, fontSize = t.label.sp)
            Text(
                folderName,
                color = p.textPrimary,
                fontSize = t.label.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(" yet.", color = p.textSecondary, fontSize = t.label.sp)
        }
        Text(
            "Open the ⋯ menu on any entry to add it.",
            color = p.textMuted,
            fontSize = t.xs.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** `.folders-upgrade` — the Pro gate card, used by both the folders view and the filter empty state. */
@Composable
fun FoldersUpgradeCard(onBuy: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(p.accentMuted),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                ClipmerIcons.Folder,
                contentDescription = null,
                tint = p.accent,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            "Folders is a Pro feature",
            color = p.textPrimary,
            fontSize = t.label.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            "Organize your clipboard entries into named folders. Create, rename, " +
                "and delete folders with Clipmer Pro.",
            color = p.textSecondary,
            fontSize = t.small.sp,
            lineHeight = (t.small * 1.5f).sp,
            modifier = Modifier.widthIn(max = 280.dp),
        )
        PrimaryButton("Get Clipmer Pro", onBuy, modifier = Modifier.padding(top = 8.dp))
    }
}

/**
 * Port of `timeAgo`. Note the minute bucket reads "N min ago", not "Nm ago" —
 * the only bucket that is not a single-letter unit.
 *
 * [now] is the frozen reference the renderer keeps, refreshed only when the
 * window becomes visible, so displayed times do not drift while the user is
 * looking at the list.
 */
fun timeAgo(timestamp: Long, now: Long = currentTimeMs()): String {
    val seconds = ((now - timestamp) / 1000).coerceAtLeast(0)
    if (seconds < 5) return "just now"
    if (seconds < 60) return "${seconds}s ago"
    val minutes = seconds / 60
    if (minutes < 60) return "$minutes min ago"
    val hours = minutes / 60
    if (hours < 24) return "${hours}h ago"
    return "${hours / 24}d ago"
}

internal expect fun currentTimeMs(): Long
