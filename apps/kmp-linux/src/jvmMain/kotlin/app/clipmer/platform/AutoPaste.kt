package app.clipmer.platform

import java.util.concurrent.TimeUnit

/**
 * Auto-paste, which is the one feature that needs no porting at all.
 *
 * It is not implemented in Electron. It is a GNOME Shell extension written in
 * GJS (clipmer-paste@clipmer.local) that exposes a D-Bus service,
 * com.clipmer.PasteHelper, and the app's entire involvement is one `gdbus call`.
 * Replacing the app around it changes nothing — the extension is untouched by
 * this port and keeps working.
 *
 * ## The one catch
 *
 * The extension authorises callers by walking /proc/<pid>/exe up four ancestors
 * looking for a binary named exactly `clipmer`. A jpackage launcher IS a native
 * binary named after the package, so a *production* KMP build named `clipmer`
 * would satisfy it. This dev build is named `clipmer-dev` and runs through
 * Gradle besides, so it will be refused with AccessDenied — exactly as running
 * the Electron build via `npm start` is refused. That is the check working, not
 * a port problem.
 */
class AutoPaste(private val profile: Profile) {

    enum class Status { OK, NOT_RUNNING, OUT_OF_DATE, ERROR, NOT_GNOME }

    private companion object {
        const val EXTENSION_ID = "clipmer-paste@clipmer.local"
    }

    /** Fire and forget. Matches the 150ms delay main.js waits after hiding. */
    fun paste() {
        Thread {
            runCatching {
                Thread.sleep(150)
                val proc = ProcessBuilder(
                    "gdbus", "call", "--session",
                    "--dest", "com.clipmer.PasteHelper",
                    "--object-path", "/com/clipmer/PasteHelper",
                    "--method", "com.clipmer.PasteHelper.Paste",
                ).redirectErrorStream(true).start()

                val out = proc.inputStream.bufferedReader().readText()
                if (!proc.waitFor(5, TimeUnit.SECONDS)) {
                    proc.destroyForcibly()
                    return@runCatching
                }
                if (proc.exitValue() == 0) return@runCatching

                // Distinguish the two failures: they need completely different
                // actions, and telling someone to enable an extension that is
                // already working sends them in the wrong direction entirely.
                when {
                    out.contains("AccessDenied") -> println(
                        "Auto-paste refused: the paste helper only accepts the installed " +
                            "`clipmer` binary. This is the ${profile.id} build, so refusal is expected."
                    )
                    out.contains("ServiceUnknown") || out.contains("was not provided") -> println(
                        "Auto-paste unavailable: helper not running (GNOME Shell reports " +
                            "${state() ?: "no such extension"})."
                    )
                    else -> println("Auto-paste failed: ${out.trim()}")
                }
            }
        }.apply { isDaemon = true }.start()
    }

    /**
     * Read-only probe. This build never installs or removes the extension —
     * see [Profile.mayManagePasteExtension] for why that would be destructive.
     *
     * LC_ALL=C because the "State:" label is translated.
     */
    fun state(): String? = runCatching {
        val pb = ProcessBuilder("gnome-extensions", "info", EXTENSION_ID)
        pb.environment()["LC_ALL"] = "C"
        val proc = pb.redirectErrorStream(true).start()
        val out = proc.inputStream.bufferedReader().readText()
        if (!proc.waitFor(5, TimeUnit.SECONDS)) { proc.destroyForcibly(); return null }
        if (proc.exitValue() != 0) return null
        Regex("^\\s*State:\\s*(.+?)\\s*$", RegexOption.MULTILINE)
            .find(out)?.groupValues?.get(1)
    }.getOrNull()

    fun status(enabled: Boolean): Status? {
        if (!enabled) return null
        return when (val s = state()) {
            // GNOME 49 renamed ENABLED to ACTIVE; older Shells still print ENABLED.
            "ACTIVE", "ENABLED" -> Status.OK
            "OUT OF DATE" -> Status.OUT_OF_DATE
            "ERROR" -> Status.ERROR
            null -> if (commandMissing()) Status.NOT_GNOME else Status.NOT_RUNNING
            else -> { println("Paste helper state: $s"); Status.NOT_RUNNING }
        }
    }

    private fun commandMissing(): Boolean = runCatching {
        val p = ProcessBuilder("sh", "-c", "command -v gnome-extensions").start()
        p.waitFor(3, TimeUnit.SECONDS) && p.exitValue() != 0
    }.getOrDefault(true)
}
