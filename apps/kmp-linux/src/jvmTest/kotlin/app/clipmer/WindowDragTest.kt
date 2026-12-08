package app.clipmer

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Density
import app.clipmer.ui.ClipmerTheme
import app.clipmer.ui.HeaderBar
import app.clipmer.ui.Palette
import app.clipmer.ui.TypeScale
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The window is undecorated, so `#header` is the only thing that can move it,
 * and `#header-right` has to be carved back out of it the way the stylesheet
 * carves it out with `-webkit-app-region: no-drag`.
 *
 * WindowDraggableArea starts the move on `awaitFirstDown()` — the default
 * `requireUnconsumed = true` — so the carve-out is built entirely out of a child
 * consuming the press before the region sees it. That is an assumption about
 * Compose's own dispatch order rather than anything visible in our code, which
 * is what these tests pin down. The gesture below is the library's, copied so
 * the assertion is about the press and not about a window actually moving.
 *
 * Rendered offscreen because this desktop is Wayland: the compositor drops XTEST
 * input, so a synthetic press at the real window never arrives.
 */
class WindowDragTest {
    @OptIn(ExperimentalComposeUiApi::class)
    private fun pressReachesDragRegion(x: Float, y: Float): Boolean {
        var reached = false
        val scene = ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
            ClipmerTheme(Palette.Dark, TypeScale(13)) {
                Box(
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown()
                            reached = true
                        }
                    },
                ) {
                    HeaderBar(entryCount = 9, expanded = false, onToggleExpand = {})
                }
            }
        }
        try {
            scene.render()
            scene.sendPointerEvent(PointerEventType.Press, Offset(x, y))
        } finally {
            scene.close()
        }
        return reached
    }

    @Test
    fun `the header moves the window`() {
        assertTrue(pressReachesDragRegion(120f, 24f), "a press on #header should start the move")
    }

    @Test
    fun `the expand button does not move the window`() {
        // #expand-btn is a 14px circle inset by the header's 16px padding.
        assertFalse(
            pressReachesDragRegion(WIDTH - 16f - 7f, 24f),
            "#expand-btn must keep its click instead of picking the window up",
        )
    }

    @Test
    fun `the gap inside header-right does not move the window`() {
        // The 8px gap between the entry count and the button: inside
        // #header-right but on no control, so only noWindowDrag can stop it.
        // Measured from the right edge, which makes it independent of how wide
        // "9 items" happens to render.
        assertFalse(
            pressReachesDragRegion(WIDTH - 16f - 14f - 4f, 24f),
            "#header-right is no-drag, gaps included",
        )
    }

    private companion object {
        const val WIDTH = 380
        const val HEIGHT = 49
    }
}
