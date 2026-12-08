package app.clipmer.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The repeated shapes from style.css, as composables.
 *
 * Kept separate from the screens so a measurement appears once. The CSS has the
 * same discipline — `.settings-row`, `.toggle-switch` and `.license-btn` are
 * each defined once and reused across four panes.
 */

/** `.toggle-switch` — 36x20 track, 14px knob, 3px inset, 16px travel. */
@Composable
fun ToggleSwitch(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val p = LocalPalette.current
    val track by animateColorAsState(if (checked) p.accent else p.surfaceInput)
    val knobColor by animateColorAsState(if (checked) Color.White else p.textSecondary)
    val knobOffset by animateDpAsState(if (checked) 19.dp else 3.dp)

    Box(
        Modifier
            .size(width = 36.dp, height = 20.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(track)
            .then(if (enabled) Modifier.clickable { onChange(!checked) } else Modifier),
    ) {
        Box(
            Modifier
                .offset(x = knobOffset, y = 3.dp)
                .size(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(knobColor),
        )
    }
}

/** `.settings-row` — space-between, 6px vertical padding. */
@Composable
fun SettingsRow(
    modifier: Modifier = Modifier,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    content: @Composable RowScopeShim.() -> Unit,
) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = verticalAlignment,
    ) {
        with(RowScopeShim) { content() }
    }
}

/** Lets SettingsRow's content be written without importing RowScope everywhere. */
object RowScopeShim

/** `.settings-label`. */
@Composable
fun SettingsLabel(text: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    Text(text, color = p.textPrimary, fontSize = t.label.sp, modifier = modifier)
}

/** `.settings-value`. */
@Composable
fun SettingsValue(text: String) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    Text(text, color = p.textSecondary, fontSize = t.label.sp)
}

/** `.settings-title` — uppercase, letter-spaced, with a bottom rule. */
@Composable
fun SettingsTitle(text: String, danger: Boolean = false) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Text(
            text.uppercase(),
            color = if (danger) p.danger else p.textMuted,
            fontSize = t.small.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (t.small * 0.05f).sp,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        Box(
            Modifier.fillMaxWidth().height(1.dp)
                .background(if (danger) p.danger.copy(alpha = 0.25f) else p.borderSubtle),
        )
    }
}

/** `.settings-hint`, and `.settings-hint.is-warning` which uses the accent. */
@Composable
fun SettingsHint(text: String, warning: Boolean = false, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    Text(
        text,
        color = if (warning) p.accent else p.textMuted,
        fontSize = t.xs.sp,
        lineHeight = (t.xs * 1.4f).sp,
        modifier = modifier.padding(bottom = 4.dp),
    )
}

/** `.settings-section` — 20px gap below. */
@Composable
fun SettingsSection(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 20.dp)) { content() }
}

/** `.settings-key` / `kbd` — the shortcut chips in the Shortcuts pane. */
@Composable
fun KeyCap(
    text: String,
    modifier: Modifier = Modifier,
    recording: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val borderColor = when {
        recording || (hovered && onClick != null) -> p.accent
        else -> p.borderDefault
    }
    Text(
        text,
        color = if (recording) p.accent else p.textSecondary,
        fontSize = t.small.sp,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (recording) p.accentMuted else p.surfaceRaised)
            .border(1.dp, borderColor, RoundedCornerShape(4.dp))
            .hoverable(interaction)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** `.pro-badge`. Font size is a literal 9px in the CSS, not a scale step. */
@Composable
fun ProBadge(modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Text(
        "PRO",
        color = p.textPrimary,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(p.accent)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/** `.license-btn`. */
@Composable
fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Text(
        label,
        color = p.textPrimary,
        fontSize = t.small.sp,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (hovered && enabled) p.surfaceInput else p.surfaceRaised)
            .border(1.dp, p.borderDefault, RoundedCornerShape(6.dp))
            .hoverable(interaction)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 5.dp),
    )
}

/** `.license-btn-primary` and `.viewer-action` — both accent fills. */
@Composable
fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Text(
        label,
        color = p.onAccent,
        fontSize = t.small.sp,
        fontWeight = FontWeight.Medium,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (hovered && enabled) p.accentHover else p.accent)
            .hoverable(interaction)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

/** `.danger-btn` — outlined until hover, then a solid red fill. */
@Composable
fun DangerButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Text(
        label,
        color = if (hovered) Color.White else p.danger,
        fontSize = t.small.sp,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (hovered) p.danger else Color.Transparent)
            .border(1.dp, p.danger.copy(alpha = if (hovered) 1f else 0.35f), RoundedCornerShape(6.dp))
            .hoverable(interaction)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

/**
 * `border: 1px dashed` — used by `.load-more` and `.folder-create-btn`. Compose
 * has no dashed border modifier, so it is drawn.
 */
fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp = 1.dp): Modifier =
    this.drawBehind {
        val stroke = Stroke(
            width = width.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
        )
        drawRoundRect(
            color = color,
            style = stroke,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx()),
        )
    }

/** A one-line text field styled like `#search` / `.backup-input` / `#license-input`. */
@Composable
fun StyledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    monospace: Boolean = false,
    password: Boolean = false,
    focused: Boolean = false,
    textColor: Color? = null,
    fontSize: Int? = null,
    onSubmit: (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    val size = fontSize ?: t.small
    Box(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(p.surfaceInput)
            .border(1.dp, if (focused) p.accent else p.borderInput, RoundedCornerShape(6.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
    ) {
        if (value.isEmpty() && placeholder.isNotEmpty()) {
            Text(placeholder, color = p.textMuted, fontSize = size.sp)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = textColor ?: p.textPrimary,
                fontSize = size.sp,
                fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
            ),
            visualTransformation = if (password) PasswordVisualTransformation() else
                androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = KeyboardOptions(imeAction = if (onSubmit != null) ImeAction.Done else ImeAction.Default),
            keyboardActions = KeyboardActions(onDone = { onSubmit?.invoke() }),
            cursorBrush = SolidColor(p.accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** A row that reads as clickable text, used for menu items. */
@Composable
fun MenuItem(
    label: String,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    danger: Boolean = false,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(
                when {
                    hovered && danger -> p.danger.copy(alpha = 0.12f)
                    hovered -> p.surfaceInput
                    else -> Color.Transparent
                }
            )
            .hoverable(interaction)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        leading?.invoke()
        if (icon != null) {
            androidx.compose.material3.Icon(
                icon,
                contentDescription = null,
                tint = if (danger) p.danger else p.textPrimary,
                modifier = Modifier.size(13.dp),
            )
        }
        Text(
            label,
            color = if (danger) p.danger else p.textPrimary,
            fontSize = t.small.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (trailing != null) {
            Spacer(Modifier.weight(1f))
            trailing()
        }
    }
}

/** `.entry-menu-check` — a tick that reserves its width even when absent. */
@Composable
fun MenuCheck(present: Boolean) {
    val p = LocalPalette.current
    val t = LocalTypeScale.current
    Box(Modifier.width(14.dp), contentAlignment = Alignment.Center) {
        Text(
            "✓",
            color = if (present) p.accent else Color.Transparent,
            fontSize = t.small.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** `.entry-menu-separator`. */
@Composable
fun MenuSeparator() {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth().padding(vertical = 2.dp).height(1.dp).background(p.borderSubtle))
}
