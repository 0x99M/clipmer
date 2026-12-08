package app.clipmer

import app.clipmer.platform.Persistence
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * The cutover check: what happens when this build is pointed at the production
 * profile and opens a `clipmer-data.json` the Electron app wrote.
 *
 * Reading it is not the risk — the risk is the write that follows. Persistence
 * serialises the whole document on every copy, so anything the model fails to
 * carry across is not merely hidden, it is gone at the next clipboard event.
 * Three things have to hold, and each has a test below:
 *
 *  1. everything the Electron build wrote survives, including the keys this
 *     build does not model
 *  2. a history longer than the cap is not trimmed just by being opened
 *  3. a document this build cannot parse is moved aside, not overwritten
 *
 * The fixture is the exact key set of a real `clipmer-data.json` on this
 * machine — 21 top-level keys, two of them left behind by Electron-only
 * migrations — with synthetic values.
 */
class ProdDataCompatTest {

    private val json = Json { prettyPrint = false }

    /**
     * Keys written by linux/main.js and linux/license.js, plus two this build
     * does not model.
     *
     * Note what the entries do NOT carry. electron-store writes a key only once
     * something sets it, so `hidden` is absent from every entry that has never
     * been masked — 212 of the 213 in the real document. The fixture reproduces
     * that, because an entry shape that always carries every key would hide the
     * one difference a round trip really does make.
     */
    private fun electronDocument(ids: List<String>, groupMembers: List<String>): String {
        val history = ids.mapIndexed { i, id ->
            val tail = when (i) {
                1 -> ""","note":"a note""""
                2 -> ""","note":"","hidden":true"""
                else -> ""","note":"""""
            }
            """{"id":"$id","type":"text","content":"copied $i","preview":"copied $i",""" +
                """"truncated":false,"timestamp":${1_700_000_000_000L + i}$tail}"""
        }
        val members = groupMembers.joinToString(",") { "\"$it\"" }
        return """{
          "history":[${history.joinToString(",")}],
          "groups":[{"id":"g1","name":"Snippets","memberIds":[$members],"createdAt":1700000000000}],
          "theme":"dark","accentColor":"#E95420","shortcut":"Ctrl+Shift+K",
          "autoPaste":true,"autoScrollTop":true,"autoClearSearch":false,
          "closeSettingsOnOpen":true,"autoFocusFirst":false,"activeFilter":"all",
          "fontSize":13,"minimalView":false,"rememberPosition":true,"firstLaunch":false,
          "licenseKey":"a-signed-key","licenseEmail":"user@example.com",
          "lastWindowPosition":{"x":755,"y":281},"lastWindowSize":{"width":380,"height":500},
          "autoPasteMigratedTo305":true,
          "remoteDesktopRestoreToken":"a-token-only-the-electron-build-knows-about"
        }""".trimIndent()
    }

    /**
     * Keys this build may legitimately ADD to an entry, and nothing else.
     *
     * `encodeDefaults = true`, so a field Electron omitted is written out at its
     * default. That is additive and inert — the renderer already read a missing
     * `hidden` as falsy — but it has to be bounded, or a field that silently
     * replaced an omission with the wrong value would look like the same
     * harmless noise.
     */
    private val addableEntryKeys = setOf("type", "preview", "truncated", "note", "hidden")

    private fun docIn(dir: Path): Path = dir.resolve("clipmer-data.json")

    /** Opens [file] with a fresh Persistence and writes the loaded document straight back. */
    private fun loadAndSaveBack(file: Path) = runBlocking {
        val persistence = Persistence(file, CoroutineScope(Dispatchers.Unconfined))
        val loaded = persistence.load()
        persistence.flush(loaded)
        loaded
    }

    private fun readObject(file: Path): JsonObject =
        json.parseToJsonElement(Files.readString(file)).jsonObject

    /**
     * Asserts every key and value in [before] is still present and unchanged in
     * [after]. [after] is allowed to hold more — see [addableEntryKeys] — which
     * is the difference between "nothing was lost" and byte equality.
     */
    private fun assertCarriesOver(before: JsonObject, after: JsonObject, where: String) {
        for ((key, value) in before) {
            val got = after[key] ?: fail("$where: '$key' was dropped")
            if (key == "history" || key == "groups") {
                val b = value.jsonArray
                val a = got.jsonArray
                assertEquals(b.size, a.size, "$where: '$key' changed length")
                b.forEachIndexed { i, element ->
                    assertCarriesOver(element.jsonObject, a[i].jsonObject, "$where.$key[$i]")
                }
            } else {
                assertEquals(value, got, "$where: '$key' changed")
            }
        }
    }

    /** Asserts [after]'s entries added nothing beyond [addableEntryKeys]. */
    private fun assertAddedNothingUnexpected(before: JsonObject, after: JsonObject) {
        assertTrue(
            after.keys.containsAll(before.keys),
            "top-level keys were dropped: ${before.keys - after.keys}",
        )
        assertEquals(
            emptySet(),
            after.keys - before.keys,
            "a top-level key appeared that the Electron build never wrote",
        )
        before["history"]!!.jsonArray.forEachIndexed { i, element ->
            val added = after["history"]!!.jsonArray[i].jsonObject.keys - element.jsonObject.keys
            assertTrue(added.all { it in addableEntryKeys }, "entry $i gained unexpected keys: $added")
        }
    }

    @Test
    fun `everything the Electron build wrote survives a load and save`() {
        val dir = Files.createTempDirectory("clipmer-compat")
        val file = docIn(dir)
        Files.writeString(file, electronDocument(listOf("e1", "e2", "e3"), groupMembers = listOf("e1")))
        val before = readObject(file)

        loadAndSaveBack(file)
        val after = readObject(file)

        assertCarriesOver(before, after, "document")
        assertAddedNothingUnexpected(before, after)
    }

    @Test
    fun `the two keys this build does not model are preserved verbatim`() {
        val dir = Files.createTempDirectory("clipmer-compat")
        val file = docIn(dir)
        Files.writeString(file, electronDocument(listOf("e1"), groupMembers = emptyList()))

        loadAndSaveBack(file)
        val after = readObject(file)

        // Neither appears in Models.kt, so both reach disk only through the
        // passthrough map. remoteDesktopRestoreToken in particular cannot be
        // reconstructed from anywhere else: losing it breaks auto-paste.
        assertEquals("true", after["autoPasteMigratedTo305"]?.jsonPrimitive?.content)
        assertEquals(
            "a-token-only-the-electron-build-knows-about",
            after["remoteDesktopRestoreToken"]?.jsonPrimitive?.content,
        )
    }

    @Test
    fun `an entry that was never masked keeps its note and gains only hidden false`() {
        val dir = Files.createTempDirectory("clipmer-compat")
        val file = docIn(dir)
        Files.writeString(file, electronDocument(listOf("e1", "e2", "e3"), groupMembers = emptyList()))

        loadAndSaveBack(file)
        val entries = readObject(file)["history"]!!.jsonArray.map { it.jsonObject }

        assertEquals("false", entries[0]["hidden"]!!.jsonPrimitive.content)
        assertEquals("a note", entries[1]["note"]!!.jsonPrimitive.content)
        assertEquals("true", entries[2]["hidden"]!!.jsonPrimitive.content, "a masked entry must stay masked")
    }

    @Test
    fun `a history over the cap is not trimmed just by being opened`() {
        // Real documents exceed MAX_HISTORY: the cap in addEntry exempts entries
        // a folder references, so they accumulate past 200. Opening a document
        // must not apply the cap retroactively and evict them.
        val dir = Files.createTempDirectory("clipmer-compat")
        val file = docIn(dir)
        val ids = (1..213).map { "e$it" }
        Files.writeString(file, electronDocument(ids, groupMembers = ids.takeLast(13)))

        val loaded = loadAndSaveBack(file)
        assertEquals(213, loaded.history.size, "entries were dropped in memory")

        val after = readObject(file)["history"]!!.jsonArray
        assertEquals(213, after.size, "entries were dropped on disk")
        assertContentEquals(ids, after.map { it.jsonObject["id"]!!.jsonPrimitive.content })
    }

    @Test
    fun `an unreadable document is moved aside rather than written over`() {
        val dir = Files.createTempDirectory("clipmer-compat")
        val file = docIn(dir)
        val original = """{"history":[{"id":"e1","content":"secret","timestamp":1}],"truncated here"""
        Files.writeString(file, original)

        val loaded = loadAndSaveBack(file)
        assertTrue(loaded.history.isEmpty(), "an unparsable document cannot produce entries")

        val aside = Files.list(dir).use { stream ->
            stream.filter { it.fileName.toString().startsWith("clipmer-data.json.unreadable-") }.toList()
        }
        assertEquals(1, aside.size, "the unreadable document should have been kept, exactly once")
        assertEquals(original, Files.readString(aside.single()), "the kept copy must be byte-identical")
        assertFalse(
            Files.exists(file) && Files.readString(file) == original,
            "the app must not keep writing to a document it could not read",
        )
    }

    /**
     * Opt-in: `./gradlew jvmTest -Pclipmer.compatDoc=/path/to/clipmer-data.json`
     * round-trips a real document through a copy. The original is only read,
     * never written. Run it against the production file before any cutover.
     */
    @Test
    fun `a real document named by clipmer_compatDoc survives a round trip`() {
        val source = System.getProperty("clipmer.compatDoc")
        if (source.isNullOrBlank()) {
            println("clipmer.compatDoc not set; skipping the real-document check")
            return
        }
        val dir = Files.createTempDirectory("clipmer-compat-real")
        val file = docIn(dir)
        Files.copy(Path.of(source), file)
        val before = readObject(file)

        loadAndSaveBack(file)
        val after = readObject(file)

        assertCarriesOver(before, after, "document")
        assertAddedNothingUnexpected(before, after)
        println(
            "compatDoc: ${before["history"]!!.jsonArray.size} entries, " +
                "${before["groups"]!!.jsonArray.size} folders, " +
                "${before.keys.size} keys — all carried over",
        )
    }
}
