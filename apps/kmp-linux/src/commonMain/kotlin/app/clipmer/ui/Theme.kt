package app.clipmer.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * The design tokens, transcribed from the `:root` and `body.theme-light` blocks
 * in renderer/style.css.
 *
 * These are the shipped values, not the ones in .claude/CLAUDE.md. CLAUDE.md
 * specifies bg #1e1e1e / text #f0f0f0 / accent #7c6af7; the stylesheet has
 * drifted to #2d2d2d / #EEEEEC / #E95420 (Ubuntu orange). The brief for this
 * build is "replicate the same design", so the stylesheet wins — see
 * [Palette.ClaudeMd], kept so the question stays visible and answerable rather
 * than quietly dropped.
 */
@Immutable
data class Palette(
    val accent: Color,
    val accentHover: Color,
    val accentMuted: Color,
    val surfaceBase: Color,
    val surfaceHeaderbar: Color,
    val surfaceRaised: Color,
    val surfaceInput: Color,
    val surfacePopover: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val borderDefault: Color,
    val borderSubtle: Color,
    val borderInput: Color,
    /** #f87171 throughout the stylesheet; not themed. */
    val danger: Color = Color(0xFFF87171),
    /** #4ade80, used only by the success licence/backup message. */
    val success: Color = Color(0xFF4ADE80),
    /** Text on an accent fill is a literal #fff in the CSS, never a token. */
    val onAccent: Color = Color.White,
) {
    companion object {
        /** `:root` — the shipped dark theme. */
        val Dark = Palette(
            accent = Color(0xFFE95420),
            accentHover = Color(0xFFC34113),
            accentMuted = Color(0xFFE95420).copy(alpha = 0.20f),
            surfaceBase = Color(0xFF2D2D2D),
            surfaceHeaderbar = Color(0xFF1F1F1F),
            surfaceRaised = Color(0xFF383838),
            surfaceInput = Color(0xFF404040),
            surfacePopover = Color(0xFF323232),
            textPrimary = Color(0xFFEEEEEC),
            textSecondary = Color(0xFFA9A9A9),
            textMuted = Color(0xFF6C6C6C),
            borderDefault = Color.White.copy(alpha = 0.10f),
            borderSubtle = Color.White.copy(alpha = 0.06f),
            borderInput = Color.White.copy(alpha = 0.15f),
        )

        /** `body.theme-light`. Note the muted accent drops to 0.12 here, not 0.20. */
        val Light = Palette(
            accent = Color(0xFFE95420),
            accentHover = Color(0xFFC34113),
            accentMuted = Color(0xFFE95420).copy(alpha = 0.12f),
            surfaceBase = Color(0xFFFFFFFF),
            surfaceHeaderbar = Color(0xFFF5F5F5),
            surfaceRaised = Color(0xFFEBEBEB),
            surfaceInput = Color(0xFFF0F0F0),
            surfacePopover = Color(0xFFFAFAFA),
            textPrimary = Color(0xFF1A1A1A),
            textSecondary = Color(0xFF5C5C5C),
            textMuted = Color(0xFF999999),
            borderDefault = Color.Black.copy(alpha = 0.12f),
            borderSubtle = Color.Black.copy(alpha = 0.06f),
            borderInput = Color.Black.copy(alpha = 0.18f),
        )

        /**
         * The palette .claude/CLAUDE.md asks for. Unused by default; kept so the
         * discrepancy with the shipped stylesheet is recorded in code rather
         * than only in a conversation.
         */
        val ClaudeMd = Dark.copy(
            accent = Color(0xFF7C6AF7),
            accentHover = Color(0xFF6554D8),
            accentMuted = Color(0xFF7C6AF7).copy(alpha = 0.20f),
            surfaceBase = Color(0xFF1E1E1E),
            textPrimary = Color(0xFFF0F0F0),
        )

        fun forTheme(theme: String): Palette = if (theme == "light") Light else Dark
    }

    /**
     * Port of `applyAccent` in app.js. Hover is each channel at 80%, and muted
     * is the accent at 20% alpha (the CSS light override's 0.12 is not
     * reapplied — applyAccent writes one value for both themes, and matching
     * that matters more than matching the stylesheet it overrides).
     */
    fun withAccent(hex: String): Palette {
        val parsed = parseHexColor(hex) ?: return this
        return copy(
            accent = parsed,
            accentHover = Color(
                red = parsed.red * 0.8f,
                green = parsed.green * 0.8f,
                blue = parsed.blue * 0.8f,
                alpha = 1f,
            ),
            accentMuted = parsed.copy(alpha = 0.20f),
        )
    }
}

/** `#RRGGBB`, the only form the colour input produces. */
fun parseHexColor(hex: String): Color? {
    val s = hex.removePrefix("#")
    if (s.length != 6) return null
    val v = s.toLongOrNull(16) ?: return null
    return Color(v or 0xFF000000L)
}

/** Rounds rather than truncates, so a channel cannot drift down by one. */
fun Color.toHexString(): String = "#%02X%02X%02X".format(
    (red * 255).roundToInt(),
    (green * 255).roundToInt(),
    (blue * 255).roundToInt(),
)

/**
 * The font scale from style.css, all derived from `--font-size-base` so the
 * settings slider moves everything at once exactly as the CSS `calc()` chain
 * does.
 */
@Immutable
data class TypeScale(val base: Int) {
    val label: Int get() = base - 1
    val small: Int get() = base - 2
    val xs: Int get() = base - 3
    val xxs: Int get() = base - 4
}

/** Fixed sizes that do not scale with the font slider. */
object Dimens {
    val windowRadius: Dp = 10.dp
    val headerHeight: Dp = 48.dp
    val searchBarPaddingH: Dp = 16.dp
    val controlRadius: Dp = 6.dp
    val rowRadius: Dp = 8.dp
    val dragStripHeight: Dp = 8.dp
    val fabSize: Dp = 40.dp
    val typeBadge: Dp = 24.dp
    val scrollbarWidth: Dp = 6.dp
}

val LocalPalette: ProvidableCompositionLocal<Palette> = staticCompositionLocalOf { Palette.Dark }
val LocalTypeScale: ProvidableCompositionLocal<TypeScale> = staticCompositionLocalOf { TypeScale(13) }

@Composable
fun ClipmerTheme(
    palette: Palette,
    typeScale: TypeScale,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalPalette provides palette,
        LocalTypeScale provides typeScale,
        content = content,
    )
}
