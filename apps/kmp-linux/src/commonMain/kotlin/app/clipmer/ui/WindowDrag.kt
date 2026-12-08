package app.clipmer.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * `-webkit-app-region: no-drag`.
 *
 * The window is undecorated, so the WM gives it no title bar and the chrome has
 * to move it instead — but a control sitting in that chrome has to keep its
 * click. The renderer spells this out twice: `#header` is a drag region with
 * `#header-right` carved out of it, and in minimal view `#search-bar` is a drag
 * region with `#search`, `#search-mode-badge` and `.filter-btn` carved out.
 *
 * Compose dispatches the main pointer pass innermost-first, and a drag region
 * only starts on a press nothing else has claimed, so consuming the press here
 * is the whole carve-out: a control nested inside still sees the press first and
 * still gets its click, and dead space between controls stops moving the window.
 */
fun Modifier.noWindowDrag(): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false).consume()
    }
}
