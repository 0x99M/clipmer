package app.clipmer

import app.clipmer.core.History
import app.clipmer.model.Entry
import app.clipmer.model.Group
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Covers the rules that each have a bug-fix comment in main.js and no test.
 *
 * That gap is not an oversight in the Electron build so much as a consequence of
 * it: these rules live inside an Electron main process, interleaved with
 * `store.set` and `webContents.send`, so exercising them means booting Electron.
 * Here they are ordinary functions.
 */
class HistoryTest {

    private var counter = 0
    private fun ids(): String = "id-${counter++}"

    private fun entry(id: String, content: String, hidden: Boolean = false, note: String = "") =
        Entry(id = id, content = content, preview = content.take(200), timestamp = 1L, note = note, hidden = hidden)

    @Test
    fun `identical content bubbles and keeps id note and hidden flag`() {
        val history = listOf(
            entry("a", "alpha"),
            entry("secret", "p@ssw0rd", hidden = true, note = "prod db"),
        )
        val r = History.add(history, emptyList(), "p@ssw0rd", now = 99L, newId = ::ids)

        assertTrue(r.deduplicated, "exact content match must reuse the record")
        assertEquals(2, r.history.size, "no duplicate should be created")
        val top = r.history.first()
        assertEquals("secret", top.id, "id must be reused or group membership breaks")
        assertTrue(top.hidden, "the hidden flag must survive — this is the unmask bug")
        assertEquals("prod db", top.note)
        assertEquals(99L, top.timestamp)
    }

    @Test
    fun `over-length content is truncated and matches itself on re-copy`() {
        val long = "x".repeat(History.MAX_ENTRY_CHARS + 500)
        val first = History.add(emptyList(), emptyList(), long, 1L, ::ids)
        assertEquals(History.MAX_ENTRY_CHARS, first.history.first().content.length)
        assertTrue(first.history.first().truncated)

        // Matching happens after truncation, so copying the same oversized text
        // again must dedupe rather than fork a second record.
        val second = History.add(first.history, emptyList(), long, 2L, ::ids)
        assertTrue(second.deduplicated, "an over-length entry must match itself")
        assertEquals(1, second.history.size)
    }

    @Test
    fun `cap evicts oldest but never a group member`() {
        val groups = listOf(Group("g", "Saved", listOf("keep-me"), 0L))
        val filler = (0 until History.MAX_HISTORY).map { entry("f$it", "filler $it") }
        val history = filler + entry("keep-me", "important")

        val capped = History.cap(history, groups)

        assertTrue(capped.any { it.id == "keep-me" }, "a grouped entry must survive eviction")
        assertEquals(History.MAX_HISTORY + 1, capped.size, "grouped entries are kept beyond the cap")
    }

    @Test
    fun `clear keeps group members and drops everything else`() {
        val groups = listOf(Group("g", "Saved", listOf("b"), 0L))
        val history = listOf(entry("a", "one"), entry("b", "two"), entry("c", "three"))

        val cleared = History.clear(history, groups)

        assertEquals(listOf("b"), cleared.map { it.id })
    }

    @Test
    fun `free tier sees only the newest hundred`() {
        val history = (0 until 150).map { entry("e$it", "entry $it") }
        assertEquals(History.FREE_HISTORY_LIMIT, History.visible(history, isPro = false).size)
        assertEquals(150, History.visible(history, isPro = true).size)
    }

    @Test
    fun `search never returns a hidden entry`() {
        val history = listOf(
            entry("v", "visible token"),
            entry("h", "hidden token", hidden = true),
        )
        val hits = History.search(history, "token", notesOnly = false)

        assertEquals(listOf("v"), hits.map { it.id })
        assertFalse(hits.any { it.hidden }, "a hidden entry must not be findable")
    }

    @Test
    fun `deleting an entry prunes it from every group`() {
        val groups = listOf(
            Group("g1", "A", listOf("x", "y"), 0L),
            Group("g2", "B", listOf("x"), 0L),
        )
        val history = listOf(entry("x", "one"), entry("y", "two"))

        val (h, g) = History.deleteEntry(history, groups, "x")!!

        assertEquals(listOf("y"), h.map { it.id })
        assertTrue(g.none { "x" in it.memberIds }, "a deleted id must not be left in a group")
    }

    @Test
    fun `bubble refuses an unknown id`() {
        assertNull(History.bubble(listOf(entry("a", "one")), "nope", 2L))
    }

    @Test
    fun `group listing follows the group's own order not history order`() {
        val history = listOf(entry("a", "one"), entry("b", "two"), entry("c", "three"))
        val groups = listOf(Group("g", "Saved", listOf("c", "a"), 0L))

        assertEquals(listOf("c", "a"), History.inGroup(history, groups, "g").map { it.id })
    }
}
