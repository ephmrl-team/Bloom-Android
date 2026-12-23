package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.GlassCorners
import pw.ephmrl.bloom.glass.glass.GlassGroup
import pw.ephmrl.bloom.glass.glass.GlassScope
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue

/** The glass tint for a container color: its own alpha (clear stays clear) scaled by [tintAlpha]. */
internal fun Color.withTint(tintAlpha: Float) = copy(alpha = alpha * tintAlpha)

/**
 * One side of the split button. Its glass hugs its content, which reports its
 * own width plus [widthDelta] (the press trade) and the size's height,
 * scaled up by its own press. So content that animates its width (a label
 * changing) carries the glass along.
 */
@Composable
internal fun GlassScope.SplitSide(
    press: Animatable<Float, *>,
    shove: Animatable<Float, *>,
    widthDelta: () -> Float,
    size: GlassButtonSize,
    restCorners: GlassCorners,
    tint: Color,
    contentColor: Color,
    border: BorderStroke?,
    mergeRadius: Dp,
    group: GlassGroup,
    appearance: GlassAppearance,
    onClick: () -> Unit,
    contentModifier: Modifier,
    horizontalArrangement: Arrangement.Horizontal,
    enabled: Boolean = true,
    glassScale: Float = 1f,
    collapsedWidth: Float = Float.NaN,
    collapse: Float = 0f,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    PressSpring(
        interactionSource = interactionSource,
        press = press,
        spatialSpec = GlassSplitButtonDefaults.MotionScheme.slowSpatialSpec(),
        shove = shove,
        shoveSpec = spring(GlassSplitButtonDefaults.ShoveDamping, GlassSplitButtonDefaults.ShoveStiffness),
    )
    val squish by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = GlassSplitButtonDefaults.MotionScheme.fastSpatialSpec(),
    )
    val corners = restCorners.lerpTo(GlassCorners(PressShape.corner(size.height)), squish)

    Box(
        modifier = Modifier
            .glass(
                corners = corners,
                tint = tint,
                group = group,
                scale = glassScale,
                appearance = appearance,
                mergeRadius = mergeRadius,
            )
            // After .glass, so the outline draws on the glass and follows its shape.
            .then(
                if (border != null) {
                    Modifier.border(
                        border,
                        RoundedCornerShape(
                            corners.topStart.coerceAtLeast(0.dp),
                            corners.topEnd.coerceAtLeast(0.dp),
                            corners.bottomEnd.coerceAtLeast(0.dp),
                            corners.bottomStart.coerceAtLeast(0.dp),
                        ),
                    )
                } else {
                    Modifier
                },
            )
            // No ripple: the squish, growth and seam fusing are the indication.
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides contentColor,
            LocalTextStyle provides GlassSplitButtonDefaults.labelStyle(size),
        ) {
            Row(
                modifier = Modifier
                    .layout { measurable, _ ->
                        val placeable = measurable.measure(Constraints())
                        var natural = placeable.width.toFloat().coerceAtLeast(1f)
                        if (!collapsedWidth.isNaN()) natural += (collapsedWidth - natural) * collapse
                        val w = (natural + widthDelta()).coerceAtLeast(0f)
                        val h = size.height.toPx() * PressShape.scale(press.value)
                        layout(w.roundToInt(), h.roundToInt()) {
                            // Centered, spilling past the glass when the
                            // other side's press squeezes it.
                            placeable.place(((w - placeable.width) / 2f).roundToInt(), ((h - placeable.height) / 2f).roundToInt())
                        }
                    }
                    .then(contentModifier),
                horizontalArrangement = horizontalArrangement,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

internal fun GlassCorners.lerpTo(other: GlassCorners, t: Float) = GlassCorners(
    topStart = lerp(topStart, other.topStart, t),
    topEnd = lerp(topEnd, other.topEnd, t),
    bottomEnd = lerp(bottomEnd, other.bottomEnd, t),
    bottomStart = lerp(bottomStart, other.bottomStart, t),
)
