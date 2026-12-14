package com.adhamelgendy.nixura.presentation.components

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.remember
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import com.adhamelgendy.nixura.presentation.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.components.sky.FROST_PAINT_ALPHA
import com.adhamelgendy.nixura.presentation.components.sky.FrostedBackdrop
import com.adhamelgendy.nixura.presentation.components.sky.frostRim
import com.adhamelgendy.nixura.presentation.components.sky.LocalNightSky
import com.adhamelgendy.nixura.presentation.components.sky.LocalFrostBehind
import com.adhamelgendy.nixura.presentation.components.sky.CardLensBlur
import androidx.compose.ui.graphics.graphicsLayer
import com.adhamelgendy.nixura.presentation.theme.NixType

@Composable
fun NixCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = Nix.colors.surface,
    borderColor: Color = Nix.colors.border,
    padding: PaddingValues = PaddingValues(18.dp),
    shapeRadius: Dp = 22.dp,
    /** Custom painting inside the card's shape (a liquid fill, say), drawn instead of [color]. */
    paint: Modifier? = null,
    onLongClick: (() -> Unit)? = null,
    /** Lifts the card off the page with a soft shadow whose glow takes this color (DESIGN.md, Elevation & Depth). */
    lift: Color? = null,
    /**
     * Frosted glass over the night sky: the blurred sky shows through the card. On by default for plain surface cards;
     * a painted card (good-habit fill, event gradient) opts in and keeps its painting slightly see-through. Quit cards
     * never do: their colour is earned light. No effect without the sky (light theme, setting off, sheets, dialogs).
     */
    frosted: Boolean = paint == null && color == Nix.colors.surface,
    /** A short scene drawn on top of the card, content included (the workout card's "logged" moment). Taps pass through. */
    scene: Modifier? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(shapeRadius)
    if (frosted && LocalNightSky.current != null) {
        // No lift: a shadow would show through the glass.
        Box(
            modifier
                .then(if (onClick != null) Modifier.pressable(pressedScale = 0.98f, onLongClick = onLongClick, onClick = onClick) else Modifier)
                .clip(shape)
                .then(if (borderColor == Nix.colors.border) Modifier.frostRim(shape) else Modifier.border(1.dp, borderColor, shape)),
        ) {
            FrostedBackdrop(shape, color, Modifier.matchParentSize(), behind = LocalFrostBehind.current, lensBlur = CardLensBlur)
            if (paint != null) Spacer(Modifier.matchParentSize().graphicsLayer { alpha = FROST_PAINT_ALPHA; compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha }.then(paint))
            Column(Modifier.padding(padding), content = content)
            if (scene != null) Spacer(Modifier.matchParentSize().then(scene))
        }
        return
    }
    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.pressable(pressedScale = 0.98f, onLongClick = onLongClick, onClick = onClick) else Modifier)
            .then(if (lift != null) Modifier.softLift(shape, lift) else Modifier)
            .clip(shape)
            .then(paint ?: Modifier.background(color, shape))
            .then(scene ?: Modifier)
            .border(1.dp, borderColor, shape)
            .padding(padding),
        content = content,
    )
}

@Composable
fun ScreenHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(eyebrow.uppercase(), style = NixType.Eyebrow, color = Nix.colors.accent)
            Spacer(Modifier.height(6.dp))
            Text(title, style = NixType.Title, color = Nix.colors.textPrimary)
            if (subtitle != null) {
                Spacer(Modifier.height(6.dp))
                Text(subtitle, style = NixType.Body, color = Nix.colors.textSecondary)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Nix.colors.textMuted,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), style = NixType.Eyebrow, color = color, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/**
 * The "See all" link at the end of a [SectionLabel]: quiet text (textSecondary passes contrast on navy, rose did not),
 * a small chevron, and a 48dp touch target. Shifted 12dp toward the end so the chevron lines up with the cards below.
 */
@Composable
fun SeeAllLink(onClick: () -> Unit, modifier: Modifier = Modifier, text: String = LocalStrings.current.seeAll) {
    val c = Nix.colors
    Row(
        modifier
            .offset(x = 12.dp)
            .pressable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = NixType.SmallStrong, color = c.textSecondary)
        Spacer(Modifier.width(2.dp))
        NixIconView(NixIcon.Chevron, c.textSecondary, size = 14.dp)
    }
}

enum class NixButtonStyle { Primary, Secondary, Ghost, Danger }

@Composable
fun NixButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: NixButtonStyle = NixButtonStyle.Primary,
    icon: NixIcon? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val c = Nix.colors
    val bg = when (style) {
        NixButtonStyle.Primary -> c.accent
        NixButtonStyle.Secondary -> c.surfaceRaised
        NixButtonStyle.Ghost -> Color.Transparent
        NixButtonStyle.Danger -> c.danger.copy(alpha = 0.14f)
    }
    val fg = when (style) {
        NixButtonStyle.Primary -> c.onAccent
        NixButtonStyle.Secondary -> c.textPrimary
        NixButtonStyle.Ghost -> c.textSecondary
        NixButtonStyle.Danger -> c.danger
    }
    val border = when (style) {
        NixButtonStyle.Secondary -> c.border
        NixButtonStyle.Danger -> c.danger.copy(alpha = 0.35f)
        else -> Color.Transparent
    }
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .pressable(enabled = enabled && !loading, onClick = onClick)
            // At least the usual height; a label too long for one line wraps and the button grows, never "Sign out a…".
            .heightIn(min = 50.dp)
            .clip(shape)
            .background(if (enabled) bg else bg.copy(alpha = bg.alpha * 0.45f), shape)
            .border(1.dp, border, shape)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(color = fg, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        } else {
            if (icon != null) {
                NixIconView(icon, fg, size = 18.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = NixType.Button, color = if (enabled) fg else fg.copy(alpha = 0.5f), textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun NixIconButton(
    icon: NixIcon,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Nix.colors.textPrimary,
    background: Color = Nix.colors.surface,
    size: Dp = 42.dp,
    bordered: Boolean = true,
    haptic: Boolean = false,
) {
    Box(
        modifier = modifier
            .pressable(pressedScale = 0.9f, haptic = haptic, onClick = onClick)
            .size(size)
            .clip(CircleShape)
            .background(background, CircleShape)
            .then(if (bordered) Modifier.border(1.dp, Nix.colors.border, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        NixIconView(icon, tint, size = size * 0.5f)
    }
}

@Composable
fun NixChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
) {
    val c = Nix.colors
    val shape = RoundedCornerShape(50)
    val bg by animateColorAsState(if (selected) c.accent else c.surfaceRaised, tween(150))
    val fg = if (selected) c.onAccent else c.textSecondary
    Row(
        modifier = modifier
            .pressable(pressedScale = 0.94f, onClick = onClick)
            .semantics { this.selected = selected }
            .clip(shape)
            .background(bg, shape)
            .border(1.dp, if (selected) Color.Transparent else c.border, shape)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dotColor != null) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(dotColor))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = NixType.SmallStrong, color = fg, maxLines = 1)
    }
}

@Composable
fun NixTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    maxLength: Int = 200,
    focusRequester: FocusRequester? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    /** Frosted glass over the night sky (the Coach chat input); solid without the sky. */
    frosted: Boolean = false,
) {
    val c = Nix.colors
    val frost = frosted && LocalNightSky.current != null
    Column(modifier) {
        if (label != null) {
            Text(label, style = NixType.SmallStrong, color = c.textSecondary)
            Spacer(Modifier.height(6.dp))
        }
        BasicTextField(
            modifier = Modifier.fillMaxWidth().then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
            value = value,
            onValueChange = { if (it.length <= maxLength) onValueChange(it) },
            singleLine = singleLine,
            visualTransformation = visualTransformation,
            textStyle = NixType.Body.copy(color = c.textPrimary),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            decorationBox = { inner ->
                val shape = RoundedCornerShape(14.dp)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .then(if (frost) Modifier else Modifier.background(c.surfaceRaised))
                        .then(if (frost) Modifier.frostRim(shape) else Modifier.border(1.dp, c.border, shape)),
                ) {
                    if (frost) FrostedBackdrop(shape, c.surfaceRaised, Modifier.matchParentSize())
                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                        if (value.isEmpty()) Text(placeholder, style = NixType.Body, color = c.textMuted)
                        inner()
                    }
                }
            },
        )
    }
}

@Composable
fun NixSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = Nix.colors
    val track by animateColorAsState(if (checked) c.accent else c.surfaceRaised, tween(160))
    val thumbX by animateDpAsState(if (checked) 22.dp else 2.dp, tween(160))
    // TalkBack hears "Switch, on/off"; the touch area is at least 48 dp around the 28 dp track.
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .toggleable(
                value = checked,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        contentAlignment = Alignment.Center,
    ) {
    Box(
        modifier = Modifier
            .width(48.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(50))
            .background(track)
            .border(1.dp, c.border, RoundedCornerShape(50)),
    ) {
        Box(
            Modifier
                .offset(x = thumbX, y = 2.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(if (checked) c.onAccent else c.textSecondary),
        )
    }
    }
}

@Composable
fun NixProgressBar(progress: Float, modifier: Modifier = Modifier, color: Color = Nix.colors.accent, track: Color = Nix.colors.surfaceRaised, height: Dp = 8.dp) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(500))
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(track)) {
        Box(Modifier.fillMaxWidth(animated).height(height).clip(RoundedCornerShape(50)).background(color))
    }
}

@Composable
fun Avatar(initial: String, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val c = Nix.colors
    // A raised disc with a thin brand ring (2026-12-12): the solid gradient is kept for the Home mic, so the two
    // round controls at the top of Home no longer look like the same button.
    val ring = (size.value / 20f).coerceIn(1.5f, 3f).dp
    Box(
        modifier = modifier
            .size(size)
            .softLift(CircleShape, c.accent)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(c.accent, c.accentWarm)))
            .padding(ring)
            .clip(CircleShape)
            .background(c.surfaceRaised),
        contentAlignment = Alignment.Center,
    ) {
        Text(initial.take(1).uppercase(), style = NixType.Heading, color = c.accentWarm)
    }
}

@Composable
fun ErrorBanner(message: String, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val c = Nix.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.danger.copy(alpha = 0.14f))
            .border(1.dp, c.danger.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable(onClick = onDismiss)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Errors from the domain arrive as English text; the language turns the known ones into its own words.
        Text(LocalStrings.current.errorText(message), style = NixType.Body, color = c.danger, modifier = Modifier.weight(1f))
        NixIconView(NixIcon.Close, c.danger, size = 18.dp)
    }
}

/** Two dialog buttons sit side by side only while their labels together are this short (about what fits at 320 dp). */
private const val SIDE_BY_SIDE_LABEL_CHARS = 15

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = false,
    onCancel: () -> Unit = onDismiss,
) {
    Dialog(onDismissRequest = onDismiss) {
        NixCard(color = Nix.colors.surface, padding = PaddingValues(22.dp)) {
            Text(title, style = NixType.Heading, color = Nix.colors.textPrimary)
            Spacer(Modifier.height(8.dp))
            Text(message, style = NixType.Body, color = Nix.colors.textSecondary)
            Spacer(Modifier.height(20.dp))
            val confirmStyle = if (danger) NixButtonStyle.Danger else NixButtonStyle.Primary
            if (confirmText.length + cancelText.length > SIDE_BY_SIDE_LABEL_CHARS) {
                // Long labels get a full-width button each, so both read on one line.
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NixButton(confirmText, onConfirm, Modifier.fillMaxWidth(), style = confirmStyle)
                    NixButton(cancelText, onCancel, Modifier.fillMaxWidth(), style = NixButtonStyle.Secondary)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NixButton(cancelText, onCancel, Modifier.weight(1f), style = NixButtonStyle.Secondary)
                    NixButton(confirmText, onConfirm, Modifier.weight(1f), style = confirmStyle)
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    icon: NixIcon,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    /** A quieter second way in (ghost button), e.g. "Import from a calendar". */
    secondaryText: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    val c = Nix.colors
    NixCard(modifier.fillMaxWidth(), padding = PaddingValues(28.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) { NixIconView(icon, c.accent, size = 26.dp) }
            Spacer(Modifier.height(16.dp))
            Text(title, style = NixType.Heading, color = c.textPrimary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(body, style = NixType.Body, color = c.textSecondary, textAlign = TextAlign.Center)
            if (actionText != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                NixButton(actionText, onAction, icon = NixIcon.Plus)
            }
            if (secondaryText != null && onSecondary != null) {
                Spacer(Modifier.height(4.dp))
                NixButton(secondaryText, onSecondary, style = NixButtonStyle.Ghost)
            }
        }
    }
}

@Composable
fun Stepper(
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    min: Int = 0,
    max: Int = 99,
    suffix: String = "",
    step: Int = 1,
    valueWidth: Dp = 72.dp,
) {
    val c = Nix.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        NixIconButton(NixIcon.Minus, { onChange((value - step).coerceAtLeast(min)) }, size = 40.dp)
        Text(
            "$value$suffix",
            style = NixType.Heading,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(valueWidth),
        )
        NixIconButton(NixIcon.Plus, { onChange((value + step).coerceAtMost(max)) }, size = 40.dp)
    }
}

/**
 * Degrees of a progress ring's arc. Any progress above zero draws at least [MIN_RING_SWEEP] so a small value reads
 * as a short arc, not as a lone round dot; zero draws nothing (the track shows the empty ring).
 */
fun ringSweep(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    return if (p <= 0f) 0f else maxOf(360f * p, MIN_RING_SWEEP)
}

const val MIN_RING_SWEEP = 14f

/** The app's one card shadow: 12dp, black ambient, a spot shadow tinted [glow] (DESIGN.md, Elevation & Depth). */
fun Modifier.softLift(shape: Shape, glow: Color): Modifier =
    shadow(elevation = 12.dp, shape = shape, clip = false, ambientColor = Color.Black, spotColor = glow)

/**
 * The cards' look on a small round control (owner-approved 2026-11-14): a diagonal gradient from a deep shade of [colors]
 * to its lighter end, a soft light in the top corner and a thin edge of the same hue, lifted with the app's soft
 * shadow. The same recipe as the emerald good-habit and event cards, without a glassy shine.
 */
fun Modifier.cardGlow(shape: Shape, colors: List<Color>): Modifier {
    val deep = lerp(colors.first(), Color(0xFF1D1A39), 0.38f)
    val light = colors.last()
    return this
        .softLift(shape, colors.first())
        .clip(shape)
        .drawBehind {
            drawRect(Brush.linearGradient(listOf(deep, colors.first(), light), Offset.Zero, Offset(size.width, size.height)))
            drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.20f), Color.Transparent), Offset(size.width * 0.85f, 0f), size.maxDimension * 0.75f))
        }
        .border(1.dp, lerp(light, Color.White, 0.35f).copy(alpha = 0.45f), shape)
}

/** A round button ("+" and similar): a flat accent tint with a thin accent edge. */
@Composable
fun GlowIconButton(icon: NixIcon, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 42.dp, haptic: Boolean = false, label: String? = null) {
    val c = Nix.colors
    Box(
        modifier = modifier
            .pressable(pressedScale = 0.9f, haptic = haptic, onClick = onClick)
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)
            .size(size)
            // A flat accent tint, not a gradient (2026-12-12): the gradient belongs to the Home mic only.
            .clip(CircleShape)
            .background(c.accent.copy(alpha = 0.22f))
            .border(1.dp, c.accent.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        NixIconView(icon, c.textPrimary, size = size * 0.5f)
    }
}
