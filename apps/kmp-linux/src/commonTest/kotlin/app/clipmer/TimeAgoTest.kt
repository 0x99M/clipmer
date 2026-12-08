package app.clipmer

import app.clipmer.ui.timeAgo
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The buckets `timeAgo` in app.js produces. The minute bucket is the odd one
 * out — "N min ago", not "Nm ago" — and that is the sort of detail a port
 * silently gets wrong.
 */
class TimeAgoTest {
    private val now = 1_000_000_000L

    @Test
    fun `renders the same buckets the renderer does`() {
        assertEquals("just now", timeAgo(now - 2_000, now))
        assertEquals("just now", timeAgo(now - 4_999, now))
        assertEquals("5s ago", timeAgo(now - 5_000, now))
        assertEquals("45s ago", timeAgo(now - 45_000, now))
        assertEquals("1 min ago", timeAgo(now - 60_000, now))
        assertEquals("5 min ago", timeAgo(now - 5 * 60_000, now))
        assertEquals("59 min ago", timeAgo(now - 59 * 60_000, now))
        assertEquals("1h ago", timeAgo(now - 60 * 60_000, now))
        assertEquals("3h ago", timeAgo(now - 3 * 3_600_000, now))
        assertEquals("23h ago", timeAgo(now - 23 * 3_600_000, now))
        assertEquals("1d ago", timeAgo(now - 24 * 3_600_000, now))
        assertEquals("2d ago", timeAgo(now - 2 * 86_400_000, now))
    }

    @Test
    fun `an entry newer than the frozen reference does not render a negative age`() {
        // The reference is only refreshed when the window becomes visible, so
        // entries added since the last open are genuinely "in the future".
        assertEquals("just now", timeAgo(now + 60_000, now))
    }
}
