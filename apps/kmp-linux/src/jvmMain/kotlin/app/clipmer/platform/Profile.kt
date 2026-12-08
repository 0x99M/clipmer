package app.clipmer.platform

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermission

/**
 * Everything that could collide with the shipping Electron app, resolved in one
 * place.
 *
 * The shipping app owns these names on this machine:
 *
 *   ~/.config/clipmer/clipmer-data.json                 history + settings
 *   ~/.config/clipmer/clipmer.pid                       SIGUSR1 toggle target
 *   ~/.config/autostart/clipmer.desktop                 start on login
 *   gsettings custom-keybinding "clipmer-toggle"        the global hotkey
 *   ~/.local/share/applications/clipmer-toggle.desktop  the KDE hotkey target
 *   /opt/Clipmer/clipmer                                the binary
 *   D-Bus com.clipmer.PasteHelper                       auto-paste (GNOME ext)
 *
 * ## Why there are two names, not one
 *
 * [binaryName] and [stateName] are separate, and for [Dev] they deliberately
 * disagree. The GNOME paste helper authorises a caller by walking
 * `/proc/<pid>/exe` and requiring the basename to be *exactly* `clipmer`:
 *
 *     if (GLib.path_get_basename(exe) === 'clipmer') return true;
 *
 * With a single name the dev build had to be called `clipmer-dev`, which the
 * helper refused, so auto-paste could not be tested without aiming a build at
 * the real history. Splitting the two lets the dev build carry the binary name
 * the helper demands while every byte of state stays under `clipmer-dev`.
 *
 * [Dev] is the DEFAULT. The failure we cannot accept is a stray run writing
 * over ~/.config/clipmer/clipmer-data.json, so touching production paths has to
 * be the thing you opt into, never the thing you forget to opt out of.
 */
sealed class Profile(
    val id: String,
    /**
     * What the executable is called. This is the only thing the GNOME paste
     * helper looks at, so both profiles use `clipmer`; they are kept apart by
     * the install prefix instead, which follows the package name.
     */
    val binaryName: String,
    /**
     * What every piece of persistent state is named after: the config directory,
     * the lock, the FIFO, the gsettings keybinding and the autostart entry.
     * Never equal to "clipmer" except for [Prod].
     */
    val stateName: String,
) {
    /**
     * Isolated state, and a binary the paste helper accepts, so every feature
     * including auto-paste can be exercised without touching production.
     *
     * jpackage takes the launcher name from `--name` and the install prefix from
     * `--linux-package-name`, so this installs as
     * `/opt/clipmer-dev/bin/clipmer`: the basename the helper demands, under a
     * prefix that cannot collide with the Electron build's `/opt/Clipmer/`.
     * Nothing is placed outside `/opt`, so there is no `$PATH` shadowing either.
     */
    object Dev : Profile("dev", binaryName = "clipmer", stateName = "clipmer-dev")

    /** The real thing. Writes exactly what the Electron build writes. */
    object Prod : Profile("prod", binaryName = "clipmer", stateName = "clipmer")

    val isProduction: Boolean get() = this is Prod

    /** Window title and tray tooltip. */
    val displayName: String get() = if (isProduction) "Clipmer" else "Clipmer (dev)"

    /**
     * electron-store puts its file in app.getPath('userData'), which on Linux is
     * $XDG_CONFIG_HOME/<name>. Same resolution here so a build pointed at the
     * prod profile would read the real file rather than a different one.
     */
    val configDir: Path
        get() {
            val base = System.getenv("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() }
                ?: "${System.getProperty("user.home")}/.config"
            return Path.of(base, stateName)
        }

    val dataFile: Path get() = configDir.resolve("clipmer-data.json")

    /** Single-instance lock. FileChannel.tryLock releases on process death. */
    val lockFile: Path get() = configDir.resolve("instance.lock")

    /**
     * The toggle transport. See [ToggleChannel] for why this is a FIFO and not
     * a PID file plus SIGUSR1 like the Electron build uses.
     */
    val togglePipe: Path
        get() {
            val run = System.getenv("XDG_RUNTIME_DIR")?.takeIf { it.isNotBlank() }
                ?: System.getProperty("java.io.tmpdir")
            return Path.of(run, "$stateName.toggle")
        }

    /** gsettings custom-keybinding leaf name, and the dconf path built from it. */
    val keybindingName: String get() = "$stateName-toggle"

    val keybindingPath: String
        get() = "/org/gnome/settings-daemon/plugins/media-keys/custom-keybindings/$keybindingName/"

    val autostartFile: Path
        get() = Path.of(System.getProperty("user.home"), ".config", "autostart", "$stateName.desktop")

    val kdeDesktopFile: String get() = "$stateName-toggle.desktop"

    /**
     * Where the packaged launcher lands.
     *
     * jpackage takes the install prefix from --linux-package-name and the binary
     * name from --name, and for [Dev] those deliberately disagree — so this
     * cannot be built out of [binaryName] alone without pointing the dev build
     * at the production binary.
     */
    val installedLauncher: Path
        get() = Path.of("/opt", if (isProduction) "clipmer" else "clipmer-dev", "bin", binaryName)

    /**
     * Default hotkey. CLAUDE.md pins Ctrl+Shift+D with Ctrl+Shift+B as the
     * fallback, and [Prod] uses exactly that.
     *
     * [Dev] must avoid both, and also Ctrl+Shift+K, which is what the production
     * app is actually bound to on this machine right now.
     */
    val defaultShortcut: String get() = if (isProduction) "Ctrl+Shift+D" else "Ctrl+Shift+J"

    val fallbackShortcut: String get() = if (isProduction) "Ctrl+Shift+B" else "Ctrl+Shift+Y"

    /**
     * Whether this build may install or remove the GNOME paste extension.
     *
     * Production only. [Dev] may *call* the helper — that is the point of giving
     * it the `clipmer` binary name — but never manage it. The extension is one
     * directory under a fixed UUID that the production app installs and deletes;
     * a dev build touching it would uninstall auto-paste from under the real app.
     */
    val mayManagePasteExtension: Boolean get() = isProduction

    /**
     * Whether the GNOME paste helper will accept calls from this build, decided
     * by the same rule the extension uses. False when running from Gradle, where
     * `/proc/<pid>/exe` is the JVM launcher rather than our own.
     */
    val canUsePasteHelper: Boolean
        get() = runCatching {
            Path.of("/proc/self/exe").toRealPath().fileName.toString() == "clipmer"
        }.getOrDefault(false)

    companion object {
        /**
         * Resolved from -Dclipmer.profile (set by the Gradle build and baked into
         * the packaged launcher's jvmArgs), falling back to CLIPMER_PROFILE for
         * running the jar by hand.
         */
        fun current(): Profile = when (
            (System.getProperty("clipmer.profile") ?: System.getenv("CLIPMER_PROFILE") ?: "dev")
                .lowercase()
        ) {
            "prod", "production" -> Prod
            else -> Dev
        }
    }
}

/** Creates this profile's config directory 0700 and returns it. */
fun Profile.ensureConfigDir(): Path = ensurePrivateDir(configDir)

/**
 * Creates [dir] and everything above it, then takes it down to 0700.
 *
 * The Electron build's data file is mode 666 on this machine — world-writable,
 * holding clipboard history in plaintext. Nothing here reproduces that: the
 * directory is 0700 and [writeFilePrivate] writes 0600.
 */
fun ensurePrivateDir(dir: Path): Path {
    Files.createDirectories(dir)
    runCatching {
        Files.setPosixFilePermissions(
            dir,
            setOf(
                PosixFilePermission.OWNER_READ,
                PosixFilePermission.OWNER_WRITE,
                PosixFilePermission.OWNER_EXECUTE,
            ),
        )
    }
    return dir
}
