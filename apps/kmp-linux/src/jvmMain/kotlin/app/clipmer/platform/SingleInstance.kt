package app.clipmer.platform

import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.file.Files
import java.nio.file.StandardOpenOption

/**
 * Port of `app.requestSingleInstanceLock()`.
 *
 * An advisory lock held on an open file descriptor, which the kernel releases
 * when the process dies however it dies — including SIGKILL. That removes the
 * class of bug the PID-file approach had, where a crash left a file naming a
 * process that no longer existed and every later launch had to guess whether it
 * was stale.
 *
 * A losing instance must touch nothing: no config write, no tray, no FIFO. In
 * the Electron build the loser used to fall through to `app.whenReady()`, whose
 * first statement stamped its own PID over the live instance's moments before
 * exiting, permanently breaking the hotkey. Here the loser's only action is to
 * nudge the winner through the FIFO and exit.
 */
class SingleInstance(private val profile: Profile) : AutoCloseable {

    private var channel: FileChannel? = null
    private var lock: FileLock? = null

    /** True if this process now owns the profile. */
    fun acquire(): Boolean {
        profile.ensureConfigDir()
        return runCatching {
            val ch = FileChannel.open(
                profile.lockFile,
                StandardOpenOption.CREATE,
                StandardOpenOption.WRITE,
            )
            val l = ch.tryLock()
            if (l == null) {
                ch.close()
                false
            } else {
                // Informational only — nothing reads it to decide liveness.
                ch.truncate(0)
                ch.write(java.nio.ByteBuffer.wrap(ProcessHandle.current().pid().toString().toByteArray()))
                ch.force(true)
                channel = ch
                lock = l
                true
            }
        }.getOrElse {
            // If locking is unavailable we would rather run than refuse to start.
            System.err.println("Single-instance lock unavailable (${it.message}); continuing.")
            true
        }
    }

    /**
     * Ask the instance that already holds the lock to show itself. Equivalent to
     * Electron's `second-instance` event, which deliberately shows rather than
     * toggles: clicking a launcher icon while the window is already up should
     * not read as the app being dead.
     */
    fun signalExisting() {
        runCatching {
            if (Files.exists(profile.togglePipe)) {
                Files.writeString(profile.togglePipe, "show\n")
            }
        }
    }

    override fun close() {
        runCatching { lock?.release() }
        runCatching { channel?.close() }
        runCatching { Files.deleteIfExists(profile.lockFile) }
    }
}
