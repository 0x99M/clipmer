package app.clipmer.platform

import java.util.concurrent.TimeUnit

/**
 * Registers the desktop-wide hotkey by writing to the desktop's own
 * configuration, because no toolkit can do it under Wayland.
 *
 * Both paths point the binding at [ToggleChannel.hotkeyCommand], so neither
 * depends on signals.
 */
class ShortcutRegistrar(
    private val profile: Profile,
    private val toggle: ToggleChannel,
) {

    enum class Desktop { GNOME, KDE, OTHER }

    /**
     * Matched by substring and case-insensitively because the variable holds a
     * colon-separated list in practice: Ubuntu reports "ubuntu:GNOME", Plasma
     * reports "KDE" on some sessions and "KDE:plasma" on others.
     */
    val desktop: Desktop by lazy {
        val raw = (System.getenv("XDG_CURRENT_DESKTOP") ?: "").lowercase()
        when {
            raw.contains("kde") || raw.contains("plasma") -> Desktop.KDE
            raw.contains("gnome") || raw.contains("unity") -> Desktop.GNOME
            else -> Desktop.OTHER
        }
    }

    /** What actually bound, which is not always what is stored. */
    var effectiveShortcut: String = profile.defaultShortcut
        private set

    /**
     * Tries [shortcut], then [Profile.fallbackShortcut], and gives up rather than
     * stealing a combination something else already owns.
     *
     * The fallback exists in the Electron build because `globalShortcut.register`
     * returns false on an X11 combination that is already taken. The gsettings
     * path has no such signal — a write always "succeeds" and you simply end up
     * with two bindings fighting over one combination, with no error anywhere.
     *
     * So the collision check is done explicitly, by reading every other custom
     * keybinding first. This is not hypothetical: the first run of this build
     * bound the dev profile to the production app's hotkey, and nothing reported
     * it. [takenBindings] is what catches that.
     */
    fun register(shortcut: String): Boolean {
        val candidates = buildList {
            if (isValidAccelerator(shortcut)) add(shortcut)
            val fb = profile.fallbackShortcut
            if (fb != shortcut && isValidAccelerator(fb)) add(fb)
        }
        if (candidates.isEmpty()) {
            System.err.println("Refusing to register invalid accelerator: $shortcut")
            return false
        }

        val taken = if (desktop == Desktop.GNOME) takenBindings() else emptySet()

        for (candidate in candidates) {
            val gnomeForm = toGnomeBinding(candidate)
            if (gnomeForm in taken) {
                println(
                    "Shortcut $candidate is already bound by another application " +
                        "(or another Clipmer profile); not taking it."
                )
                continue
            }
            effectiveShortcut = candidate
            val ok = when (desktop) {
                Desktop.GNOME -> registerGnome(candidate)
                Desktop.KDE -> registerKde(candidate)
                Desktop.OTHER -> {
                    println("Unrecognised desktop; no global shortcut registered.")
                    false
                }
            }
            if (ok) return true
        }

        effectiveShortcut = "$shortcut (not bound)"
        println("No shortcut could be bound. Toggle with: ${toggle.hotkeyCommand()}")
        return false
    }

    /**
     * Every binding currently claimed by a custom keybinding other than ours, in
     * GNOME's own `<Ctrl><Shift>d` form. Our own path is excluded so
     * re-registering the same shortcut on restart is not mistaken for a clash.
     */
    private fun takenBindings(): Set<String> = runCatching {
        readCustomKeybindingPaths()
            .filter { it != profile.keybindingPath }
            .mapNotNull { path ->
                runCatching {
                    gsettings("get", "$CUSTOM_KEYBINDING_SCHEMA:$path", "binding")
                        .trim().trim('\'')
                }.getOrNull()?.takeIf { it.isNotBlank() }
            }
            .toSet()
    }.getOrElse { emptySet() }

    fun unregister() {
        if (desktop == Desktop.GNOME) unregisterGnome()
    }

    // ─── GNOME ──────────────────────────────────────────────────────────────────

    private fun registerGnome(shortcut: String): Boolean = runCatching {
        val paths = readCustomKeybindingPaths()
        if (profile.keybindingPath !in paths) {
            writeCustomKeybindingPaths(paths + profile.keybindingPath)
        }
        val target = "$CUSTOM_KEYBINDING_SCHEMA:${profile.keybindingPath}"
        gsettings("set", target, "name", "${profile.displayName} Toggle")
        gsettings("set", target, "command", toggle.hotkeyCommand())
        gsettings("set", target, "binding", toGnomeBinding(shortcut))
        println("GNOME shortcut registered: $shortcut -> ${profile.keybindingName}")
        true
    }.getOrElse {
        println("Could not register GNOME shortcut: ${it.message}")
        false
    }

    /**
     * Drop our binding so it does not squat the combination after the app exits.
     * Only ever removes [Profile.keybindingPath] — the dev profile's path is
     * distinct, so this cannot unbind the production app's hotkey.
     */
    private fun unregisterGnome() {
        runCatching {
            val paths = readCustomKeybindingPaths()
            if (profile.keybindingPath !in paths) return
            writeCustomKeybindingPaths(paths.filter { it != profile.keybindingPath })
        }
    }

    /**
     * GVariant 'as' is `@as []` when empty, otherwise `['a', 'b']`. Parsed
     * properly rather than regex-edited: an earlier version of the Electron
     * build stripped a *leading* comma, so removing the first of several paths
     * produced `[, '…']`, which GLib rejects — and the failure was swallowed, so
     * a stale binding survived every upgrade.
     */
    internal fun parseGVariantStringArray(raw: String): List<String> {
        if (raw.isBlank() || raw == "@as []" || raw == "[]") return emptyList()
        val out = mutableListOf<String>()
        val re = Regex("'((?:[^'\\\\]|\\\\.)*)'")
        for (m in re.findAll(raw)) {
            out.add(m.groupValues[1].replace(Regex("\\\\(.)"), "$1"))
        }
        return out
    }

    internal fun serializeGVariantStringArray(values: List<String>): String {
        if (values.isEmpty()) return "@as []"
        return values.joinToString(", ", "[", "]") {
            "'" + it.replace("\\", "\\\\").replace("'", "\\'") + "'"
        }
    }

    /**
     * GVariant switches to double quotes for any string containing an
     * apostrophe. The parser above only understands the single-quoted form, so
     * rewriting a list that contains one would silently drop another
     * application's keybinding. Refuse to touch it rather than destroying
     * someone else's shortcuts.
     */
    private fun readCustomKeybindingPaths(): List<String> {
        val raw = gsettings("get", MEDIA_KEYS_SCHEMA, "custom-keybindings")
        if (raw.contains('"')) {
            error("custom-keybindings contains a double-quoted entry; leaving it alone")
        }
        return parseGVariantStringArray(raw)
    }

    private fun writeCustomKeybindingPaths(paths: List<String>) {
        gsettings("set", MEDIA_KEYS_SCHEMA, "custom-keybindings", serializeGVariantStringArray(paths))
    }

    // ─── KDE Plasma ─────────────────────────────────────────────────────────────

    /**
     * Plasma has no equivalent of GNOME's custom-keybinding schema. It binds
     * global shortcuts to a .desktop file, so the file has to exist before the
     * binding can name it, and the binding lives in a group named after it.
     *
     * Plasma also names two modifiers differently: Super is Meta, and the Cmd
     * aliases do not exist.
     */
    private fun registerKde(shortcut: String): Boolean = runCatching {
        val home = System.getProperty("user.home")
        val appsDir = java.nio.file.Path.of(home, ".local", "share", "applications")
        java.nio.file.Files.createDirectories(appsDir)

        // Exec= is not a shell string — the desktop-entry spec gives it its own
        // quoting rules. Rather than encode a pipeline into it, write the command
        // to a script and point Exec at that one path.
        val scriptPath = appsDir.resolve("${profile.stateName}-toggle.sh")
        writeFilePrivate(scriptPath, "#!/bin/sh\nexec ${toggle.hotkeyCommand()}\n")
        scriptPath.toFile().setExecutable(true, true)

        val desktopPath = appsDir.resolve(profile.kdeDesktopFile)
        java.nio.file.Files.writeString(
            desktopPath,
            buildString {
                appendLine("[Desktop Entry]")
                appendLine("Type=Application")
                appendLine("Name=${profile.displayName} Toggle")
                appendLine("Exec=$scriptPath")
                appendLine("NoDisplay=true")
                appendLine("X-KDE-GlobalAccel-CommandShortcut=true")
            },
        )

        val kwriteconfig = listOf("kwriteconfig6", "kwriteconfig5")
            .firstOrNull { which(it) } ?: error("no kwriteconfig5/6 on PATH")

        run(
            kwriteconfig, "--file", "kglobalshortcutsrc",
            "--group", profile.kdeDesktopFile,
            "--key", "_launch", "${toKdeBinding(shortcut)},none,${profile.displayName} Toggle",
        )
        // Plasma only re-reads kglobalshortcutsrc when kglobalaccel is poked.
        runCatching { run("kquitapp6", "kglobalaccel") }
        println("KDE shortcut registered: $shortcut")
        true
    }.getOrElse {
        println("Could not register KDE shortcut: ${it.message}")
        false
    }

    private fun toKdeBinding(shortcut: String): String = shortcut
        .split("+")
        .joinToString("+") { part ->
            when (part) {
                "Super", "Cmd", "Command", "CmdOrCtrl", "CommandOrControl" -> "Meta"
                "Control" -> "Ctrl"
                "Option" -> "Alt"
                else -> part
            }
        }

    // ─── Shared helpers ─────────────────────────────────────────────────────────

    private fun toGnomeBinding(shortcut: String): String {
        val parts = shortcut.split("+")
        return parts.mapIndexed { i, part ->
            if (i == parts.lastIndex) part.lowercase() else "<$part>"
        }.joinToString("")
    }

    /**
     * Every gsettings call goes through an argv array — no shell, so nothing in
     * a value can be interpreted as syntax.
     */
    private fun gsettings(vararg args: String): String = run("gsettings", *args)

    private fun run(vararg argv: String): String {
        val proc = ProcessBuilder(*argv).redirectErrorStream(true).start()
        val out = proc.inputStream.bufferedReader().readText()
        if (!proc.waitFor(5, TimeUnit.SECONDS)) {
            proc.destroyForcibly()
            error("${argv.first()} timed out")
        }
        if (proc.exitValue() != 0) error("${argv.first()} failed: ${out.trim()}")
        return out.trim()
    }

    private fun which(cmd: String): Boolean = runCatching {
        val p = ProcessBuilder("sh", "-c", "command -v ${shellQuote(cmd)}")
            .redirectErrorStream(true).start()
        p.waitFor(3, TimeUnit.SECONDS) && p.exitValue() == 0
    }.getOrDefault(false)

    companion object {
        private const val MEDIA_KEYS_SCHEMA = "org.gnome.settings-daemon.plugins.media-keys"
        private const val CUSTOM_KEYBINDING_SCHEMA = "$MEDIA_KEYS_SCHEMA.custom-keybinding"

        private val ACCEL_MODIFIERS = setOf(
            "Ctrl", "Control", "CmdOrCtrl", "CommandOrControl",
            "Alt", "Option", "AltGr", "Shift", "Super", "Meta",
        )

        /**
         * Deliberately narrower than the full accelerator grammar: alphanumerics,
         * function keys and named keys only. Punctuation buys almost nothing as a
         * hotkey and keeps the value trivially safe to hand to gsettings and the
         * .desktop file without quoting games.
         */
        private val ACCEL_KEY = Regex(
            "^(?:[A-Z0-9]|F(?:[1-9]|1[0-9]|2[0-4])|Space|Tab|Backspace|Delete|Insert|" +
                "Return|Enter|Up|Down|Left|Right|Home|End|PageUp|PageDown|Escape|Esc)$"
        )

        fun isValidAccelerator(value: String): Boolean {
            if (value.length > 40) return false
            val parts = value.split("+")
            if (parts.size < 2 || parts.size > 5) return false
            val modifiers = parts.dropLast(1)
            if (!modifiers.all { it in ACCEL_MODIFIERS }) return false
            if (modifiers.toSet().size != modifiers.size) return false
            return ACCEL_KEY.matches(parts.last())
        }
    }
}
