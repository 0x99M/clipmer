package app.clipmer.platform

import app.clipmer.model.ClipmerData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermission
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * The `clipmer-data.json` document, read and written whole.
 *
 * Reading and writing the whole file per change is what electron-store 8 does,
 * and it is reproduced here on purpose so the two builds can be compared
 * fairly. It is also the thing that blocks image support: a 200-entry history
 * with image payloads inline would be re-serialised on every copy. Fixing it
 * means entries in their own files with the JSON holding only metadata — a
 * schema change, out of scope for a parity port, but the reason to do the port.
 *
 * Two things here are NOT reproduced, because they are defects rather than
 * behaviour:
 *
 *  - the file is written 0600, not 666
 *  - writes are atomic (temp file + ATOMIC_MOVE), so a kill mid-write leaves
 *    the previous document intact instead of a truncated one
 */
class Persistence(
    /**
     * The document to read and write.
     *
     * A path rather than a [Profile] on purpose: [Profile.configDir] resolves
     * XDG_CONFIG_HOME out of the environment, which a test cannot unset, so a
     * test that built its subject from a profile could end up writing over the
     * real history on a machine that happens to set it.
     */
    private val dataFile: Path,
    private val scope: CoroutineScope,
) {

    /**
     * `isLenient` and `ignoreUnknownKeys` are both load-bearing. The Electron
     * build has accumulated keys this port does not model (and older builds left
     * others behind); failing to parse them would make the dev build refuse to
     * open a real history, and silently dropping them on write would destroy
     * settings if the file were ever shared with the production app.
     */
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val writeMutex = Mutex()
    private var debounceJob: Job? = null

    /** Keys present in the file that this build does not model, preserved verbatim. */
    private var passthrough: Map<String, kotlinx.serialization.json.JsonElement> = emptyMap()

    /** Set when an unreadable document could not be moved aside. See [quarantine]. */
    private var writesBlocked = false

    fun load(): ClipmerData {
        ensurePrivateDir(dataFile.parent)
        val file = dataFile
        if (!Files.exists(file)) return ClipmerData()

        return runCatching {
            val text = Files.readString(file)
            val obj = json.parseToJsonElement(text) as? kotlinx.serialization.json.JsonObject
            if (obj != null) {
                val known = modelledKeys
                passthrough = obj.filterKeys { it !in known }
            }
            json.decodeFromString<ClipmerData>(text)
        }.getOrElse { err ->
            // Matching main.js: a corrupt store must not stop the app starting.
            // It does mean an empty history, so say so loudly rather than
            // looking like a first run.
            System.err.println("Could not read ${file}: ${err.message}. Starting empty.")
            passthrough = emptyMap()
            quarantine(file)
            ClipmerData()
        }
    }

    /**
     * Moves a document this build could not read aside instead of writing over it.
     *
     * [load] has to hand the app something to start with, and what it hands back
     * is empty — so the next copy would otherwise serialise that empty document
     * straight over a file that still held every entry the user had. main.js has
     * the same hole (`catch` sets `clipboardHistory = []` and the next
     * `store.set` commits it), and it is the one way a disagreement between the
     * two builds over the on-disk format could cost real data rather than just
     * failing to display it. Renaming first makes the worst case an app that
     * looks empty next to a file the user can recover from.
     *
     * If even the rename fails, writing stays off for the rest of the run. An
     * app that records nothing is recoverable; one that has overwritten the
     * document is not.
     */
    private fun quarantine(file: Path) {
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
        val aside = file.resolveSibling("${file.fileName}.unreadable-$stamp")
        runCatching { Files.move(file, aside) }
            .onSuccess { System.err.println("Moved the unreadable document to $aside.") }
            .onFailure {
                writesBlocked = true
                System.err.println(
                    "Could not move $file aside (${it.message}); " +
                        "not writing to it, so nothing in it is lost.",
                )
            }
    }

    /**
     * Port of `persistHistory`. Coalesces to one write per 400ms; [immediate]
     * writes through.
     *
     * `set-entry-hidden` must always use [immediate]: if the app dies in the
     * next 400ms an entry the user just masked must not come back unmasked.
     */
    fun save(data: ClipmerData, immediate: Boolean = false) {
        debounceJob?.cancel()
        if (immediate) {
            scope.launch { writeNow(data) }
            return
        }
        debounceJob = scope.launch {
            delay(DEBOUNCE_MS)
            writeNow(data)
        }
    }

    /** Commit anything the debounce is still holding. Called on quit. */
    suspend fun flush(data: ClipmerData) {
        debounceJob?.cancel()
        writeNow(data)
    }

    private suspend fun writeNow(data: ClipmerData) = writeMutex.withLock {
        if (writesBlocked) return@withLock
        runCatching {
            ensurePrivateDir(dataFile.parent)
            val target = dataFile

            // Merge back any keys the production build owns and this one does not.
            val encoded = json.encodeToJsonElement(ClipmerData.serializer(), data)
                as kotlinx.serialization.json.JsonObject
            val merged = kotlinx.serialization.json.JsonObject(passthrough + encoded)

            val tmp = Files.createTempFile(target.parent, ".clipmer-data", ".tmp")
            writeFilePrivate(tmp, json.encodeToString(merged))
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        }.onFailure {
            System.err.println("Could not write ${dataFile}: ${it.message}")
        }
    }

    companion object {
        const val DEBOUNCE_MS = 400L

        private val modelledKeys = setOf(
            "history", "groups", "theme", "accentColor", "shortcut", "autoPaste",
            "autoScrollTop", "autoClearSearch", "closeSettingsOnOpen", "autoFocusFirst",
            "activeFilter", "fontSize", "minimalView", "rememberPosition", "firstLaunch",
            "licenseKey", "licenseEmail", "lastWindowPosition", "lastWindowSize",
        )
    }
}

/** Write [text] to [path] with 0600, creating it if absent. */
fun writeFilePrivate(path: Path, text: String) {
    Files.writeString(path, text)
    runCatching {
        Files.setPosixFilePermissions(
            path,
            setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE),
        )
    }
}
