package app.clipmer

import app.clipmer.platform.ShortcutRegistrar
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The accelerator grammar, which is deliberately narrower than Electron's:
 * alphanumerics, function keys and named keys only. Punctuation is excluded
 * because it buys almost nothing as a hotkey and keeps the value trivially safe
 * to hand to gsettings and a .desktop file without quoting games.
 */
class AcceleratorTest {

    @Test
    fun `accepts the shapes the recorder can produce`() {
        listOf(
            "Ctrl+Shift+D", "Ctrl+Shift+J", "Ctrl+Alt+F12", "Super+Space",
            "Ctrl+Shift+Alt+K", "Shift+Escape", "Ctrl+PageDown", "Alt+Up",
        ).forEach { assertTrue(ShortcutRegistrar.isValidAccelerator(it), "should accept $it") }
    }

    @Test
    fun `refuses anything without a modifier`() {
        listOf("D", "F5", "Space").forEach {
            assertFalse(ShortcutRegistrar.isValidAccelerator(it), "should refuse $it")
        }
    }

    @Test
    fun `refuses punctuation, duplicates and nonsense`() {
        listOf(
            "Ctrl+Shift+,",          // punctuation is out of the grammar
            "Ctrl+Ctrl+D",           // duplicate modifier
            "Ctrl+Shift+Alt+Super+Meta+D", // too many parts
            "Ctrl+",                 // no key
            "Ctrl+F25",              // past F24
            "Ctrl+d",                // lowercase key
            "Hyper+D",               // not a known modifier
        ).forEach { assertFalse(ShortcutRegistrar.isValidAccelerator(it), "should refuse $it") }
    }

    @Test
    fun `refuses an absurdly long value rather than passing it to gsettings`() {
        assertFalse(ShortcutRegistrar.isValidAccelerator("Ctrl+" + "A".repeat(60)))
    }
}
