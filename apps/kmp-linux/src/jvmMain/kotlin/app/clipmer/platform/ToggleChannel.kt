package app.clipmer.platform

import java.nio.file.Files
import java.util.concurrent.atomic.AtomicBoolean

/**
 * How the desktop-wide hotkey reaches a running instance.
 *
 * ## Why not SIGUSR1
 *
 * The Electron build cannot register a global shortcut under Wayland, so it
 * works around it by having the desktop's own keybinding run:
 *
 *     p=$(cat ~/.config/clipmer/clipmer.pid); kill -USR1 "$p"
 *
 * That cannot be ported. On a JVM, SIGUSR1 is **reserved**: HotSpot uses it to
 * implement `Thread.interrupt()` on Linux, the handler cannot be overridden, and
 * it cannot be chained. A JVM that receives SIGUSR1 does not run application
 * code — at best nothing happens, at worst thread interruption misbehaves.
 * This is the single hardest blocker in the whole port and it has no workaround
 * at the signal layer.
 *
 * ## What replaces it
 *
 * A FIFO. The keybinding becomes:
 *
 *     sh -c 'echo t > $XDG_RUNTIME_DIR/clipmer-dev.toggle'
 *
 * which is the same shape of command, the same cost (no process beyond `sh`,
 * so no JVM start on the hotkey path, so the same latency as `kill`), and
 * strictly better in three ways:
 *
 *  - **No stale-PID hazard.** The PID approach had a real bug: a losing second
 *    instance stamped its PID over the live one's, after which the hotkey
 *    signalled a dead process forever. It needed a `/proc/$p/cmdline` guard to
 *    stop SIGUSR1 (default disposition: terminate) hitting whatever recycled
 *    the PID. A FIFO with no reader just discards the write.
 *  - **It carries a payload.** `echo t` could as easily be `echo show` or
 *    `echo clear`. A signal carries nothing.
 *  - **It lives in $XDG_RUNTIME_DIR**, which is 0700 and cleared on logout, so
 *    there is no stale file to reason about across reboots.
 *
 * The one thing it does not give you is single-instance detection, which is why
 * [SingleInstance] is separate and uses a file lock.
 */
class ToggleChannel(private val profile: Profile) {

    private val running = AtomicBoolean(false)
    private var thread: Thread? = null

    /** The shell command a desktop keybinding should run. */
    fun hotkeyCommand(): String = "sh -c ${shellQuote("echo t > ${profile.togglePipe}")}"

    /**
     * Create the FIFO and start reading. [onToggle] is invoked on the reader
     * thread for each line received; it must hop to the UI thread itself.
     */
    fun start(onToggle: (String) -> Unit) {
        if (!running.compareAndSet(false, true)) return

        val pipe = profile.togglePipe
        if (!createFifo(pipe)) {
            System.err.println(
                "Could not create toggle FIFO at $pipe — the global hotkey will not work. " +
                    "Everything else still does."
            )
            running.set(false)
            return
        }

        thread = Thread({ readLoop(pipe, onToggle) }, "clipmer-toggle").apply {
            isDaemon = true
            start()
        }
    }

    /**
     * Opening a FIFO for reading blocks until a writer appears, and read returns
     * EOF as soon as the last writer closes. So the loop reopens rather than
     * treating EOF as the end — otherwise the hotkey works exactly once.
     */
    private fun readLoop(pipe: java.nio.file.Path, onToggle: (String) -> Unit) {
        while (running.get()) {
            try {
                Files.newBufferedReader(pipe).use { reader ->
                    while (running.get()) {
                        val line = reader.readLine() ?: break // writer closed; reopen
                        onToggle(line.trim())
                    }
                }
            } catch (_: InterruptedException) {
                return
            } catch (err: Exception) {
                if (!running.get()) return
                System.err.println("Toggle FIFO read failed: ${err.message}")
                // Do not spin on a hard failure (the FIFO was deleted, say).
                try { Thread.sleep(500) } catch (_: InterruptedException) { return }
            }
        }
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return
        thread?.interrupt()
        // Unblock a reader parked in open() or readLine() by writing once.
        runCatching { Files.writeString(profile.togglePipe, "\n") }
        runCatching { Files.deleteIfExists(profile.togglePipe) }
    }

    /**
     * There is no FIFO support in java.nio, so this shells out to mkfifo. The
     * path is ours (derived from the profile, not from input), and it is passed
     * as an argv element with no shell involved.
     */
    private fun createFifo(path: java.nio.file.Path): Boolean = runCatching {
        Files.deleteIfExists(path)
        val proc = ProcessBuilder("mkfifo", "-m", "600", path.toString())
            .redirectErrorStream(true)
            .start()
        if (!proc.waitFor(5, java.util.concurrent.TimeUnit.SECONDS)) {
            proc.destroyForcibly()
            return false
        }
        proc.exitValue() == 0
    }.getOrDefault(false)
}

/** Single-quote for a POSIX shell, escaping embedded quotes. */
internal fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
