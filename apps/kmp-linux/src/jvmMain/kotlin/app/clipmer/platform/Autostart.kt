package app.clipmer.platform

import java.nio.file.Files

/**
 * Start on login, via a freedesktop autostart entry.
 *
 * Writes [Profile.autostartFile], which for the dev profile is
 * clipmer-dev.desktop — it cannot disable or overwrite the production app's
 * own autostart entry.
 */
class Autostart(private val profile: Profile) {

    fun isEnabled(): Boolean = Files.exists(profile.autostartFile)

    fun set(enabled: Boolean) {
        runCatching {
            val file = profile.autostartFile
            if (!enabled) {
                Files.deleteIfExists(file)
                return
            }
            Files.createDirectories(file.parent)

            val exec = launcherCommand() ?: run {
                System.err.println(
                    "Cannot determine a stable launch command for this build, so " +
                        "autostart was not enabled. Install the package first."
                )
                return
            }

            Files.writeString(
                file,
                buildString {
                    appendLine("[Desktop Entry]")
                    appendLine("Type=Application")
                    appendLine("Name=${profile.displayName}")
                    appendLine("Exec=$exec")
                    appendLine("Terminal=false")
                    appendLine("X-GNOME-Autostart-enabled=true")
                },
            )
        }.onFailure { System.err.println("Could not write autostart entry: ${it.message}") }
    }

    /**
     * Only meaningful for an installed package. Running through Gradle there is
     * no stable binary to point at — the Electron build has the same problem with
     * AppImages, whose mount path changes on every run, and solves it by
     * resolving $APPIMAGE rather than the exec path.
     */
    private fun launcherCommand(): String? {
        val installed = profile.installedLauncher
        if (Files.isExecutable(installed)) return installed.toString()

        val onPath = runCatching {
            val p = ProcessBuilder("sh", "-c", "command -v ${shellQuote(profile.binaryName)}")
                .redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().readText().trim()
            if (p.waitFor() == 0 && out.isNotEmpty()) out else null
        }.getOrNull()

        return onPath
    }
}
