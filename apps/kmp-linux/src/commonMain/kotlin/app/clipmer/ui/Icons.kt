package app.clipmer.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The Feather icon set the renderer uses, transcribed from the inline `<svg>`
 * elements in renderer/index.html and renderer/app.js.
 *
 * The originals mix `<path>` with `<polyline>`, `<line>`, `<circle>` and
 * `<rect>`, none of which exist in an ImageVector — so those are converted to
 * path data here:
 *
 *   <line x1 y1 x2 y2>     ->  M x1 y1 L x2 y2
 *   <polyline points>      ->  M p0 L p1 L p2 …
 *   <polygon points>       ->  M p0 L p1 … Z
 *   <circle cx cy r>       ->  two 180° arcs
 *   <rect x y w h rx>      ->  lines plus corner arcs
 *
 * Everything keeps the source viewBox of 24x24 and the stroke attributes the
 * SVGs carry (width 2, round caps and joins) so the weight matches at any size.
 * Colour comes from the `tint` on the Icon at the call site, not from here.
 */
object ClipmerIcons {

    private fun stroked(
        name: String,
        vararg pathData: String,
        strokeWidth: Float = 2f,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        pathData.forEach { d ->
            addPath(
                pathData = addPathNodes(d),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

    private fun filled(name: String, vararg pathData: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            pathData.forEach { d ->
                addPath(pathData = addPathNodes(d), fill = SolidColor(Color.Black))
            }
        }.build()

    /** A full circle as two arcs, since ImageVector has no circle primitive. */
    private fun circle(cx: Float, cy: Float, r: Float): String =
        "M${cx + r} $cy A$r $r 0 1 1 ${cx - r} $cy A$r $r 0 1 1 ${cx + r} $cy"

    // ─── Header ─────────────────────────────────────────────────────────────────

    /** #expand-icon — maximise. */
    val Expand: ImageVector by lazy {
        stroked(
            "expand",
            "M15 3 L21 3 L21 9",
            "M9 21 L3 21 L3 15",
            "M21 3 L14 10",
            "M3 21 L10 14",
        )
    }

    /** #collapse-icon — restore. */
    val Collapse: ImageVector by lazy {
        stroked(
            "collapse",
            "M4 14 L10 14 L10 20",
            "M20 10 L14 10 L14 4",
            "M14 10 L21 3",
            "M3 21 L10 14",
        )
    }

    // ─── Search bar ─────────────────────────────────────────────────────────────

    /** #search-icon. */
    val Search: ImageVector by lazy {
        stroked("search", circle(11f, 11f, 8f), "M21 21 L16.65 16.65")
    }

    /** #filter-btn-icon — a funnel, the one filled-polygon icon in the set. */
    val Filter: ImageVector by lazy {
        stroked("filter", "M22 3 L2 3 L10 12.46 L10 19 L14 21 L14 12.46 L22 3 Z")
    }

    // ─── Shared ─────────────────────────────────────────────────────────────────

    val Folder: ImageVector by lazy {
        stroked(
            "folder",
            "M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z",
        )
    }

    val Settings: ImageVector by lazy {
        stroked(
            "settings",
            circle(12f, 12f, 3f),
            "M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1-2.83 2.83l-.06-.06a1.65 " +
                "1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 " +
                "0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83-2.83l.06-.06A1.65 " +
                "1.65 0 0 0 4.68 15a1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 " +
                "4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 2.83-2.83l.06.06A1.65 1.65 " +
                "0 0 0 9 4.68a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 " +
                "1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 2.83l-.06.06A1.65 1.65 " +
                "0 0 0 19.4 9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z",
        )
    }

    /** "View full content" and "Unhide". */
    val Eye: ImageVector by lazy {
        stroked(
            "eye",
            "M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z",
            circle(12f, 12f, 3f),
        )
    }

    /** "Hide". */
    val EyeOff: ImageVector by lazy {
        stroked(
            "eye-off",
            "M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 " +
                "5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 " +
                "1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24",
            "M1 1 L23 23",
        )
    }

    /** Entry delete — the five-part feather trash. */
    val Trash: ImageVector by lazy {
        stroked(
            "trash",
            "M3 6 L5 6 L21 6",
            "M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6",
            "M10 11v6",
            "M14 11v6",
            "M9 6V4a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2v2",
        )
    }

    /** Folder rename. */
    val Pencil: ImageVector by lazy {
        stroked(
            "pencil",
            "M12 20h9",
            "M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z",
        )
    }

    val Plus: ImageVector by lazy {
        stroked("plus", "M12 5 L12 19", "M5 12 L19 12", strokeWidth = 2.5f)
    }

    /** The back buttons on Settings and Folders. */
    val ChevronLeft: ImageVector by lazy {
        stroked("chevron-left", "M15 18 L9 12 L15 6", strokeWidth = 2.5f)
    }

    val ChevronRight: ImageVector by lazy {
        stroked("chevron-right", "M9 18 L15 12 L9 6", strokeWidth = 2f)
    }

    val Close: ImageVector by lazy {
        stroked("close", "M18 6 L6 18", "M6 6 L18 18")
    }

    /** The "⋯" entry button and the FAB trigger — filled dots, not stroked. */
    val DotsVertical: ImageVector by lazy {
        filled(
            "dots-vertical",
            circle(12f, 5f, 1.9f),
            circle(12f, 12f, 1.9f),
            circle(12f, 19f, 1.9f),
        )
    }

    /** #empty-icon — a clipboard, drawn at stroke-width 1.5 in the original. */
    val Clipboard: ImageVector by lazy {
        stroked(
            "clipboard",
            "M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2",
            // <rect x="8" y="2" width="8" height="4" rx="1" ry="1">
            "M9 2 L15 2 A1 1 0 0 1 16 3 L16 5 A1 1 0 0 1 15 6 L9 6 A1 1 0 0 1 8 5 L8 3 A1 1 0 0 1 9 2 Z",
            strokeWidth = 1.5f,
        )
    }

    val Check: ImageVector by lazy {
        stroked("check", "M20 6 L9 17 L4 12", strokeWidth = 2.5f)
    }
}
