package app.clipmer

import app.clipmer.model.Entry
import app.clipmer.model.Group
import app.clipmer.platform.Backup
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The test that decides whether the backup port is real.
 *
 * `node-backup.json` was produced by the SHIPPING linux/backup.js, not by this
 * code. If the Kotlin implementation can open it, then the canonical-JSON AAD,
 * the scrypt parameters, the GCM tag handling and the base64 field layout all
 * agree with the build users already have — which is the only thing that makes a
 * migration safe. Users keep backups for years; a port that cannot read them
 * strands them.
 */
class BackupTest {

    private fun fixture(): String =
        javaClass.getResourceAsStream("/node-backup.json")!!
            .bufferedReader().use { it.readText() }

    private val password = "correct horse battery"

    @Test
    fun `reads a backup written by the shipping Node implementation`() {
        val payload = Backup.decrypt(fixture(), password)

        assertEquals(3, payload.history.size)
        assertEquals(1, payload.groups.size)
        assertEquals("hello from node", payload.history[0].content)
        assertEquals("a note", payload.history[0].note)

        // The hidden flag has to survive the round trip or importing a backup
        // silently unmasks a secret the user had marked.
        val masked = payload.history.first { it.id == "aaaa-2" }
        assertTrue(masked.hidden, "hidden must survive a cross-implementation read")

        // Characters that the canonical-JSON escaping has to agree on exactly.
        val tricky = payload.history.first { it.id == "aaaa-3" }
        assertTrue(tricky.content.contains('"'))
        assertTrue(tricky.content.contains('\\'))
        assertTrue(tricky.content.contains('\n'))
        assertTrue(tricky.content.contains('\t'))

        assertEquals("Saved", payload.groups[0].name)
        assertEquals(listOf("aaaa-2"), payload.groups[0].memberIds)
    }

    @Test
    fun `describes a file without needing the password`() {
        val d = Backup.describe(fixture())
        assertEquals(3, d.entries)
        assertEquals(1, d.folders)
        assertEquals("3.4.2", d.app)
    }

    @Test
    fun `a wrong password is rejected by the tag, not by a guess`() {
        val err = assertFailsWith<Backup.BackupError> {
            Backup.decrypt(fixture(), "wrong password entirely")
        }
        assertEquals("bad_password_or_tampered", err.code)
    }

    @Test
    fun `editing the advertised entry count breaks authentication`() {
        // The counts are in the AAD precisely so they cannot be edited to
        // misdescribe a file that still decrypts.
        val tampered = fixture().replace("\"entries\":3", "\"entries\":99")
        val err = assertFailsWith<Backup.BackupError> { Backup.decrypt(tampered, password) }
        assertEquals("bad_password_or_tampered", err.code)
    }

    @Test
    fun `round-trips its own output`() {
        val payload = Backup.Payload(
            history = listOf(
                Entry(id = "k-1", content = "written by kotlin", preview = "p", timestamp = 1L),
                Entry(id = "k-2", content = "hidden one", preview = "p", timestamp = 2L, hidden = true),
            ),
            groups = listOf(Group("g-1", "Kotlin", listOf("k-2"), 0L)),
        )
        val envelope = Backup.encrypt(payload, password, "3.4.2")
        val back = Backup.decrypt(envelope, password)

        assertEquals(payload.history.map { it.id }, back.history.map { it.id })
        assertTrue(back.history.first { it.id == "k-2" }.hidden)
        assertEquals("Kotlin", back.groups[0].name)
    }

    @Test
    fun `a short password is refused before any work is done`() {
        val err = assertFailsWith<Backup.BackupError> {
            Backup.encrypt(Backup.Payload(emptyList(), emptyList()), "short", "3.4.2")
        }
        assertEquals("weak_password", err.code)
    }

    @Test
    fun `absurd KDF parameters are refused rather than allocated`() {
        // N=2^30 with r=8 would ask for ~1 TB. The parameters come out of an
        // untrusted file, so they are bounded, not trusted.
        val hostile = fixture().replace("\"N\":131072", "\"N\":1073741824")
        val err = assertFailsWith<Backup.BackupError> { Backup.decrypt(hostile, password) }
        assertEquals("kdf_params_rejected", err.code)
    }

    @Test
    fun `canonical JSON sorts keys and matches JSON stringify escaping`() {
        val obj = Json.parseToJsonElement(
            """{"b":1,"a":"x\"y","c":{"z":true,"y":null},"d":[3,"e"]}"""
        ) as JsonObject
        assertEquals(
            """{"a":"x\"y","b":1,"c":{"y":null,"z":true},"d":[3,"e"]}""",
            Backup.canonicalJson(obj),
        )
    }

    @Test
    fun `merge keeps the existing entry on an id collision`() {
        // The existing record may carry a hidden flag or a note the backup
        // predates, so it must win.
        val current = listOf(
            Entry(id = "dup", content = "local version", preview = "p", timestamp = 9L, hidden = true),
        )
        val incoming = Backup.Payload(
            history = listOf(Entry(id = "dup", content = "backup version", preview = "p", timestamp = 1L)),
            groups = emptyList(),
        )
        val (history, _) = Backup.merge(current, emptyList(), incoming)

        assertEquals(1, history.size)
        assertEquals("local version", history[0].content)
        assertTrue(history[0].hidden)
    }

    @Test
    fun `merge folds an incoming folder into the existing one of the same name`() {
        val current = listOf(
            Entry(id = "e1", content = "one", preview = "p", timestamp = 1L),
            Entry(id = "e2", content = "two", preview = "p", timestamp = 2L),
        )
        val groups = listOf(Group("g-local", "Saved", listOf("e1"), 0L))
        val incoming = Backup.Payload(
            history = emptyList(),
            groups = listOf(Group("g-remote", "saved", listOf("e2"), 0L)),
        )
        val (_, merged) = Backup.merge(current, groups, incoming)

        assertEquals(1, merged.size, "same name (case-insensitive) must not create a second folder")
        assertEquals(setOf("e1", "e2"), merged[0].memberIds.toSet())
    }
}
