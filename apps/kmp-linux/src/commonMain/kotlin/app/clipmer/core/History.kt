package app.clipmer.core

import app.clipmer.model.Entry
import app.clipmer.model.Group

/**
 * The history rules, as pure functions over immutable lists.
 *
 * In the Electron build these live inside main.js as mutations of a module-level
 * `clipboardHistory` array, interleaved with `store.set` and
 * `webContents.send`. Separating them is the one structural change worth making
 * in this port: every rule below has a comment in main.js explaining a bug that
 * reached users, and not one of them was covered by a test, because testing them
 * required an Electron main process. Here they are ordinary functions and
 * commonTest covers them.
 */
object History {
    const val MAX_HISTORY = 200
    const val FREE_HISTORY_LIMIT = 100
    const val MAX_ENTRY_CHARS = 262_144
    const val MAX_PREVIEW_CHARS = 200

    /** Outcome of offering new clipboard content to the history. */
    data class AddResult(
        val history: List<Entry>,
        val changed: Boolean,
        /** True when an existing record was bubbled rather than a new one created. */
        val deduplicated: Boolean,
    )

    /**
     * Port of `addEntry`. Three rules, in order:
     *
     *  1. Content over [MAX_ENTRY_CHARS] is truncated before anything else, so a
     *     stray multi-megabyte copy cannot be filed into a folder and then made
     *     exempt from eviction forever.
     *  2. Exact content match bubbles the existing record to the top and reuses
     *     its id, keeping group membership, the note and the `hidden` flag.
     *     Matching happens AFTER truncation, matching main.js.
     *  3. Only then is the list capped, and entries referenced by a group are
     *     never evicted.
     */
    fun add(
        history: List<Entry>,
        groups: List<Group>,
        content: String,
        now: Long,
        newId: () -> String,
    ): AddResult {
        val truncated = content.length > MAX_ENTRY_CHARS
        val stored = if (truncated) content.take(MAX_ENTRY_CHARS) else content

        val existingIdx = history.indexOfFirst { it.content == stored }
        if (existingIdx != -1) {
            val existing = history[existingIdx].copy(timestamp = now)
            val rest = history.toMutableList().also { it.removeAt(existingIdx) }
            return AddResult(listOf(existing) + rest, changed = true, deduplicated = true)
        }

        val entry = Entry(
            id = newId(),
            type = "text",
            content = stored,
            preview = stored.take(MAX_PREVIEW_CHARS),
            truncated = truncated,
            timestamp = now,
            note = "",
        )
        return AddResult(cap(listOf(entry) + history, groups), changed = true, deduplicated = false)
    }

    /**
     * Port of the cap in `addEntry`. Note the condition is `kept.size <
     * MAX_HISTORY || isMember`, so a grouped entry is kept even once the budget
     * is spent — which means the list can legitimately exceed MAX_HISTORY. That
     * is intentional in main.js and preserved here.
     */
    fun cap(history: List<Entry>, groups: List<Group>): List<Entry> {
        if (history.size <= MAX_HISTORY) return history
        val memberIds = groups.flatMapTo(HashSet()) { it.memberIds }
        val kept = ArrayList<Entry>(MAX_HISTORY)
        for (e in history) {
            if (kept.size < MAX_HISTORY || e.id in memberIds) kept.add(e)
        }
        return kept
    }

    /**
     * Port of `clearHistory`. Keeps anything a group references — those were
     * saved on purpose.
     *
     * The caller must NOT reset its "last seen clipboard text" afterwards. The
     * system clipboard is not cleared by this, so a blanked tracker makes the
     * next poll re-add whatever is still on the clipboard as a brand new record
     * with no `hidden` flag — which would put a just-masked secret back on
     * screen in plaintext within one poll interval.
     */
    fun clear(history: List<Entry>, groups: List<Group>): List<Entry> {
        val memberIds = groups.flatMapTo(HashSet()) { it.memberIds }
        return history.filter { it.id in memberIds }
    }

    /** Port of `getVisibleHistory`. */
    fun visible(history: List<Entry>, isPro: Boolean): List<Entry> =
        if (isPro) history else history.take(FREE_HISTORY_LIMIT)

    /**
     * Port of `copy-to-clipboard`. Takes an id, never a caller-supplied entry:
     * routing back through [add] would fork an over-length record written by an
     * older build into a duplicate with a fresh id, an empty note and no
     * `hidden` flag.
     */
    fun bubble(history: List<Entry>, entryId: String, now: Long): List<Entry>? {
        val idx = history.indexOfFirst { it.id == entryId }
        if (idx == -1) return null
        val entry = history[idx].copy(timestamp = now)
        val rest = history.toMutableList().also { it.removeAt(idx) }
        return listOf(entry) + rest
    }

    /** Port of `delete-entry`, including pruning the id out of every group. */
    fun deleteEntry(
        history: List<Entry>,
        groups: List<Group>,
        entryId: String,
    ): Pair<List<Entry>, List<Group>>? {
        if (history.none { it.id == entryId }) return null
        return history.filter { it.id != entryId } to
            groups.map { g ->
                if (entryId in g.memberIds) g.copy(memberIds = g.memberIds - entryId) else g
            }
    }

    /**
     * Search. Hidden entries are excluded entirely rather than matched on their
     * masked form — the point of the flag is that the content is not on screen,
     * and a search hit would reveal it exists and what it contains.
     */
    fun search(history: List<Entry>, query: String, notesOnly: Boolean): List<Entry> {
        if (query.isBlank()) return history
        val q = query.trim().lowercase()
        return history.filter { e ->
            if (e.hidden) return@filter false
            if (notesOnly) e.note.lowercase().contains(q)
            else e.content.lowercase().contains(q) || e.note.lowercase().contains(q)
        }
    }

    /** Entries belonging to [groupId], in the order the group records them. */
    fun inGroup(history: List<Entry>, groups: List<Group>, groupId: String): List<Entry> {
        val group = groups.firstOrNull { it.id == groupId } ?: return emptyList()
        val byId = history.associateBy { it.id }
        return group.memberIds.mapNotNull { byId[it] }
    }
}
