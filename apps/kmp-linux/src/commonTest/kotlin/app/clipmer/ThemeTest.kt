package app.clipmer

import app.clipmer.ui.Palette
import app.clipmer.ui.formatBytes
import app.clipmer.ui.parseHexColor
import app.clipmer.ui.toHexString
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The colour and formatting arithmetic transcribed from app.js, where getting it
 * subtly wrong would be invisible until someone compared the two builds side by
 * side.
 */
class ThemeTest {

    @Test
    fun `accent hover is each channel at eighty percent, as applyAccent computes it`() {
        val p = Palette.Dark.withAccent("#E95420")
        // applyAccent does Math.round(channel * 0.8) per channel:
        //   0xE9 = 233 -> 186.4 -> 186 = 0xBA
        //   0x54 =  84 ->  67.2 ->  67 = 0x43
        //   0x20 =  32 ->  25.6 ->  26 = 0x1A
        assertEquals("#BA431A", p.accentHover.toHexString())
    }

    @Test
    fun `accent muted is the accent at twenty percent alpha`() {
        val p = Palette.Dark.withAccent("#7C6AF7")
        assertTrue(abs(p.accentMuted.alpha - 0.20f) < 0.01f, "alpha was ${p.accentMuted.alpha}")
        assertEquals(p.accent.red, p.accentMuted.red)
        assertEquals(p.accent.green, p.accentMuted.green)
        assertEquals(p.accent.blue, p.accentMuted.blue)
    }

    @Test
    fun `an unparseable accent leaves the palette alone rather than going black`() {
        val base = Palette.Dark
        listOf("", "#", "nope", "#12345", "#GGGGGG", "E95420").forEach { bad ->
            assertEquals(
                base.accent,
                base.withAccent(bad).accent,
                "'$bad' should not have changed the accent",
            )
        }
    }

    @Test
    fun `hex parsing round-trips`() {
        listOf("#E95420", "#000000", "#FFFFFF", "#7C6AF7").forEach { hex ->
            assertEquals(hex, parseHexColor(hex)!!.toHexString())
        }
        assertNull(parseHexColor("#FFF"))
    }

    @Test
    fun `the shipped palettes match the stylesheet, including the lighter muted accent`() {
        // body.theme-light drops --accent-muted to 0.12 where :root uses 0.20.
        assertTrue(abs(Palette.Dark.accentMuted.alpha - 0.20f) < 0.01f)
        assertTrue(abs(Palette.Light.accentMuted.alpha - 0.12f) < 0.01f)
        assertEquals("#E95420", Palette.Dark.accent.toHexString())
        assertEquals("#2D2D2D", Palette.Dark.surfaceBase.toHexString())
        assertEquals("#FFFFFF", Palette.Light.surfaceBase.toHexString())
    }

    @Test
    fun `storage size switches from KB to MB at one megabyte, like renderStats`() {
        assertEquals("0.0 KB", formatBytes(0))
        assertEquals("1.0 KB", formatBytes(1024))
        assertEquals("512.0 KB", formatBytes(512 * 1024))
        assertEquals("1.0 MB", formatBytes(1024 * 1024))
        assertEquals("2.5 MB", formatBytes((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun `the font scale derives every step from the base, as the CSS calc chain does`() {
        val t = app.clipmer.ui.TypeScale(13)
        assertEquals(13, t.base)
        assertEquals(12, t.label)
        assertEquals(11, t.small)
        assertEquals(10, t.xs)
        assertEquals(9, t.xxs)

        val big = app.clipmer.ui.TypeScale(18)
        assertEquals(17, big.label)
        assertEquals(14, big.xxs)
    }
}
