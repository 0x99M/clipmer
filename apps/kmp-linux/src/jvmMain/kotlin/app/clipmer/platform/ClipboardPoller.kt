package app.clipmer.platform

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.UnsupportedFlavorException

/**
 * Port of `startClipboardPolling` / `checkClipboard`.
 *
 * Polls at the same 500ms as the Electron build. Clipboard *change
 * notification* exists on X11 and Wayland but neither AWT nor Electron exposes
 * it, so both builds poll; this is not a regression.
 *
 * ## The Wayland question, and why it is a wash here
 *
 * AWT's clipboard is X11-based. Under a Wayland session it therefore talks to
 * XWayland, and sees only what XWayland bridges. That sounds like a port-killer
 * until you check what the shipping app does: Clipmer's Electron build runs
 * under XWayland too (it sets no ozone platform flags), so it reads the same
 * bridged clipboard through the same path. And GNOME's Mutter does not implement
 * wlr-data-control at all, so no clipboard manager can read a native Wayland
 * clipboard on this desktop whatever toolkit it is written in.
 *
 * In other words this constraint is already shipped, not introduced. It is worth
 * measuring, not worth blocking on.
 */
class ClipboardPoller(
    private val scope: CoroutineScope,
    private val onText: (String) -> Unit,
) {
    private var job: Job? = null

    /**
     * Seeded from the newest stored entry at startup, mirroring main.js, so the
     * first poll does not re-add what is already at the top of the list.
     *
     * Never reset this when clearing history or deleting an entry. The system
     * clipboard is untouched by either, so a blanked tracker makes the next tick
     * re-add the content as a brand new record with no `hidden` flag — which
     * would put a just-masked secret back on screen within 500ms.
     */
    @Volatile
    var lastText: String = ""

    fun start() {
        if (job != null) return
        job = scope.launch {
            while (isActive) {
                read()?.let { text ->
                    if (text.isNotEmpty() && text != lastText) {
                        lastText = text
                        onText(text)
                    }
                }
                delay(POLL_MS)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    /** Write [text] and record it, so the poller does not treat it as new. */
    fun write(text: String) {
        lastText = text
        runCatching {
            Toolkit.getDefaultToolkit().systemClipboard
                .setContents(java.awt.datatransfer.StringSelection(text), null)
        }.onFailure { System.err.println("Clipboard write failed: ${it.message}") }
    }

    /**
     * `IllegalStateException` here is routine, not exceptional: it is what the
     * X server returns while another client holds the selection, which happens
     * constantly during a copy. Swallow it and try again on the next tick — the
     * alternative is a poller that dies on the first contended read.
     */
    private fun read(): String? = try {
        val cb = Toolkit.getDefaultToolkit().systemClipboard
        if (cb.isDataFlavorAvailable(DataFlavor.stringFlavor)) {
            cb.getData(DataFlavor.stringFlavor) as? String
        } else null
    } catch (_: IllegalStateException) {
        null
    } catch (_: UnsupportedFlavorException) {
        null
    } catch (err: Exception) {
        System.err.println("Clipboard read failed: ${err.message}")
        null
    }

    companion object {
        const val POLL_MS = 500L
    }
}
