package app.clipmer.platform

import app.clipmer.model.Entry
import app.clipmer.model.Group
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.bouncycastle.crypto.generators.SCrypt
import java.security.SecureRandom
import java.time.Instant
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Port of linux/backup.js — password-protected export/import.
 *
 * Format-compatible with the shipping build, which matters more here than
 * anywhere else: a backup is a file users keep for years, and a port that could
 * not read existing `.clipmer` files would strand them.
 *
 * ## The one dependency the JDK could not supply
 *
 * AES-256-GCM comes from the JCE. **scrypt does not exist in the JDK** — there is
 * PBKDF2 and nothing else — so this is the single place in the whole port that
 * needs a third-party crypto library. BouncyCastle's [SCrypt] is used for the
 * KDF only; the cipher stays on the platform provider.
 *
 * That is worth weighing against the alternative of changing the KDF: the
 * parameters are recorded per-file (`header.kdf`), so a future format could move
 * to PBKDF2 and still read old files — but every existing backup would still
 * need scrypt to open, forever. Keeping BouncyCastle is the cheaper answer.
 */
object Backup {

    private const val FORMAT = "clipmer-backup"
    private const val FORMAT_VERSION = 1
    private const val KEY_LEN = 32
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val TAG_LEN = 16
    private const val MIN_PASSWORD_CHARS = 8

    // N=2^17 with r=8 costs ~134 MB and a few hundred milliseconds per attempt.
    // The memory cost is the point: it is what stops a GPU rig being a shortcut
    // in an offline guessing run against a file left in cloud storage for years.
    private const val KDF_N = 131072
    private const val KDF_R = 8
    private const val KDF_P = 1

    class BackupError(val code: String, message: String? = null) :
        Exception(message ?: code)

    @Serializable
    data class Payload(val history: List<Entry>, val groups: List<Group>)

    data class Description(
        val app: String,
        val exportedAt: String,
        val entries: Int,
        val folders: Int,
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }
    private val random = SecureRandom()
    private val b64: Base64.Encoder = Base64.getEncoder()
    private val b64d: Base64.Decoder = Base64.getDecoder()

    /**
     * Canonical JSON, matching `canonicalJson` in backup.js: object keys sorted,
     * no whitespace, `JSON.stringify` semantics for scalars.
     *
     * This has to agree with the JS byte for byte or the AAD differs and every
     * cross-build decryption fails authentication. It is the fiddliest part of
     * the port and the reason [roundTripsWithNodeFormat] exists.
     */
    internal fun canonicalJson(value: JsonElement): String = when (value) {
        is JsonObject -> value.keys.sorted().joinToString(",", "{", "}") { k ->
            "${quote(k)}:${canonicalJson(value.getValue(k))}"
        }
        is JsonArray -> value.joinToString(",", "[", "]") { canonicalJson(it) }
        JsonNull -> "null"
        is JsonPrimitive -> if (value.isString) quote(value.content) else value.content
    }

    /** JSON string escaping, as `JSON.stringify` produces it. */
    private fun quote(s: String): String = buildString {
        append('"')
        for (ch in s) when {
            ch == '"' -> append("\\\"")
            ch == '\\' -> append("\\\\")
            ch == '\n' -> append("\\n")
            ch == '\r' -> append("\\r")
            ch == '\t' -> append("\\t")
            ch == '\b' -> append("\\b")
            ch == '\u000C' -> append("\\f")
            ch < ' ' -> append("\\u%04x".format(ch.code))
            else -> append(ch)
        }
        append('"')
    }

    /**
     * Binding the header into the tag is what stops the KDF parameters, the salt
     * or the advertised entry count being swapped out underneath a ciphertext
     * that still decrypts.
     */
    private fun aadFor(header: JsonObject): ByteArray = canonicalJson(
        JsonObject(
            mapOf(
                "format" to JsonPrimitive(FORMAT),
                "version" to JsonPrimitive(FORMAT_VERSION),
                "header" to header,
            )
        )
    ).toByteArray(Charsets.UTF_8)

    private fun deriveKey(password: String, salt: ByteArray, n: Int, r: Int, p: Int): ByteArray {
        val secret = password.toByteArray(Charsets.UTF_8)
        try {
            return SCrypt.generate(secret, salt, n, r, p, KEY_LEN)
        } catch (err: Exception) {
            throw BackupError("kdf_failed", err.message)
        } finally {
            secret.fill(0)
        }
    }

    fun encrypt(payload: Payload, password: String, appVersion: String): String {
        if (password.length < MIN_PASSWORD_CHARS) throw BackupError("weak_password")

        val salt = ByteArray(SALT_LEN).also(random::nextBytes)
        val iv = ByteArray(IV_LEN).also(random::nextBytes)

        // Counts live in the header so the import flow can describe a file before
        // asking for its password. They are inside the AAD, so they cannot be
        // edited to misdescribe the contents.
        val header = JsonObject(
            mapOf(
                "app" to JsonPrimitive(appVersion),
                "exportedAt" to JsonPrimitive(Instant.now().toString()),
                "entries" to JsonPrimitive(payload.history.size),
                "folders" to JsonPrimitive(payload.groups.size),
                "cipher" to JsonPrimitive("aes-256-gcm"),
                "kdf" to JsonObject(
                    mapOf(
                        "name" to JsonPrimitive("scrypt"),
                        "N" to JsonPrimitive(KDF_N),
                        "r" to JsonPrimitive(KDF_R),
                        "p" to JsonPrimitive(KDF_P),
                        "salt" to JsonPrimitive(b64.encodeToString(salt)),
                    )
                ),
                "iv" to JsonPrimitive(b64.encodeToString(iv)),
            )
        )

        val key = deriveKey(password, salt, KDF_N, KDF_R, KDF_P)
        val combined: ByteArray
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.ENCRYPT_MODE,
                SecretKeySpec(key, "AES"),
                GCMParameterSpec(TAG_LEN * 8, iv),
            )
            cipher.updateAAD(aadFor(header))
            combined = cipher.doFinal(json.encodeToString(payload).toByteArray(Charsets.UTF_8))
        } finally {
            key.fill(0)
        }

        // The JCE appends the tag to the ciphertext; Node exposes it separately
        // via getAuthTag(). Split it back out so the envelope matches.
        val ctLen = combined.size - TAG_LEN
        val ciphertext = combined.copyOfRange(0, ctLen)
        val tag = combined.copyOfRange(ctLen, combined.size)

        return json.encodeToString(
            JsonObject.serializer(),
            JsonObject(
                mapOf(
                    "format" to JsonPrimitive(FORMAT),
                    "version" to JsonPrimitive(FORMAT_VERSION),
                    "header" to header,
                    "tag" to JsonPrimitive(b64.encodeToString(tag)),
                    "ciphertext" to JsonPrimitive(b64.encodeToString(ciphertext)),
                )
            )
        )
    }

    /**
     * Split from [decrypt] so the UI can describe a file — and reject an
     * unreadable one — before it has any reason to ask for a password.
     */
    fun describe(text: String): Description {
        val envelope = parse(text)
        val header = envelope["header"] as? JsonObject ?: throw BackupError("malformed")
        return Description(
            app = (header["app"] as? JsonPrimitive)?.content?.take(32) ?: "",
            exportedAt = (header["exportedAt"] as? JsonPrimitive)?.content ?: "",
            entries = (header["entries"] as? JsonPrimitive)?.content?.toIntOrNull() ?: 0,
            folders = (header["folders"] as? JsonPrimitive)?.content?.toIntOrNull() ?: 0,
        )
    }

    private fun parse(text: String): JsonObject {
        val envelope = runCatching { json.parseToJsonElement(text) as JsonObject }
            .getOrElse { throw BackupError("malformed") }
        if ((envelope["format"] as? JsonPrimitive)?.content != FORMAT) {
            throw BackupError("not_a_backup")
        }
        if ((envelope["version"] as? JsonPrimitive)?.content?.toIntOrNull() != FORMAT_VERSION) {
            throw BackupError("unsupported_version")
        }
        return envelope
    }

    fun decrypt(text: String, password: String): Payload {
        val envelope = parse(text)
        val header = envelope["header"] as? JsonObject ?: throw BackupError("malformed")
        val kdf = header["kdf"] as? JsonObject ?: throw BackupError("malformed")

        if ((kdf["name"] as? JsonPrimitive)?.content != "scrypt") {
            throw BackupError("unsupported_kdf")
        }

        val n = (kdf["N"] as? JsonPrimitive)?.content?.toIntOrNull() ?: throw BackupError("malformed")
        val r = (kdf["r"] as? JsonPrimitive)?.content?.toIntOrNull() ?: throw BackupError("malformed")
        val p = (kdf["p"] as? JsonPrimitive)?.content?.toIntOrNull() ?: throw BackupError("malformed")

        // Refuse a file whose KDF parameters would have us allocate the machine's
        // memory. 128 * N * r is scrypt's own working-set formula; this caps it at
        // ~1 GB rather than trusting a number out of an untrusted file.
        val costBytes = 128L * n * r
        if (n < 2 || (n and (n - 1)) != 0 || r < 1 || p < 1 || costBytes > 1L shl 30) {
            throw BackupError("kdf_params_rejected")
        }

        val salt = decodeExact(kdf["salt"], SALT_LEN)
        val iv = decodeExact(header["iv"], IV_LEN)
        val tag = decodeExact(envelope["tag"], TAG_LEN)
        val ciphertext = runCatching {
            b64d.decode((envelope["ciphertext"] as JsonPrimitive).content)
        }.getOrElse { throw BackupError("malformed") }

        val key = deriveKey(password, salt, n, r, p)
        val plaintext: ByteArray
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(key, "AES"),
                GCMParameterSpec(TAG_LEN * 8, iv),
            )
            cipher.updateAAD(aadFor(header))
            // The JCE expects the tag appended to the ciphertext.
            plaintext = runCatching { cipher.doFinal(ciphertext + tag) }
                .getOrElse { throw BackupError("bad_password_or_tampered") }
        } finally {
            key.fill(0)
        }

        return runCatching { json.decodeFromString<Payload>(plaintext.toString(Charsets.UTF_8)) }
            .getOrElse { throw BackupError("malformed_payload") }
    }

    private fun decodeExact(element: JsonElement?, length: Int): ByteArray {
        val content = (element as? JsonPrimitive)?.content ?: throw BackupError("malformed")
        val bytes = runCatching { b64d.decode(content) }.getOrElse { throw BackupError("malformed") }
        if (bytes.size != length) throw BackupError("malformed")
        return bytes
    }

    /**
     * Merge rules for import, matching backup.js: incoming entries are added,
     * an existing entry wins on id collision (it may carry a `hidden` flag or a
     * note the backup predates), and the result is capped with group members
     * exempt.
     */
    fun merge(
        currentHistory: List<Entry>,
        currentGroups: List<Group>,
        incoming: Payload,
    ): Pair<List<Entry>, List<Group>> {
        val existingIds = currentHistory.mapTo(HashSet()) { it.id }
        val existingContent = currentHistory.mapTo(HashSet()) { it.content }

        val added = incoming.history.filter { it.id !in existingIds && it.content !in existingContent }
        val history = app.clipmer.core.History.cap(currentHistory + added, currentGroups)

        val survivingIds = history.mapTo(HashSet()) { it.id }
        val byName = currentGroups.associateBy { it.name.lowercase() }
        val groups = currentGroups.toMutableList()
        for (g in incoming.groups) {
            val members = g.memberIds.filter { it in survivingIds }
            val existing = byName[g.name.lowercase()]
            if (existing == null) {
                groups.add(g.copy(memberIds = members))
            } else {
                val idx = groups.indexOfFirst { it.id == existing.id }
                groups[idx] = existing.copy(
                    memberIds = (existing.memberIds + members).distinct()
                )
            }
        }
        return history to groups
    }
}
