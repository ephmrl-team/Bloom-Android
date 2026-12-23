package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.material3.ripple
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.lerp
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.lerp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.GlassCorners
import pw.ephmrl.bloom.glass.glass.GlassGroup
import pw.ephmrl.bloom.glass.glass.GlassScope
import androidx.compose.runtime.getValue

/**
 * The toolbar's FAB: plain glass, no ripple. It slides at full size for the
 * first [GlassFloatingToolbarDefaults.ShrinkDelay] of the tuck, then shrinks
 * away behind the pill, with its icon gone before any blobbing.
 */
@Composable
internal fun GlassScope.GlassToolbarFab(
    enabled: Boolean,
    onClick: () -> Unit,
    expansion: Animatable<Float, *>,
    press: Animatable<Float, *>,
    shove: Animatable<Float, *>,
    fabSize: GlassFabSize,
    colors: FloatingToolbarColors,
    tintAlpha: Float,
    travelMergeRadius: Dp,
    group: GlassGroup,
    appearance: GlassAppearance,
    icon: @Composable () -> Unit,
) {
    val d = GlassFloatingToolbarDefaults
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    PressSpring(
        interactionSource = interactionSource,
        press = press,
        spatialSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        shove = shove,
        shoveSpec = spring(d.ShoveDamping, d.ShoveStiffness),
    )
    val squish by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )

    val e = expansion.value
    val collapse = 1f - e
    val shrink = ((collapse - d.ShrinkDelay) / (1f - d.ShrinkDelay)).coerceIn(0f, 1f)
    // Swells mid-trip only: bridged to the pill while it slides, separate at
    // both ends.
    val travel = (4f * e * collapse).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .glass(
                corners = GlassCorners(lerp(fabSize.corner, PressShape.corner(fabSize.containerSize), squish)),
                tint = colors.fabContainerColor.copy(alpha = tintAlpha),
                group = group,
                scale = 1f - shrink,
                appearance = appearance,
                mergeRadius = travelMergeRadius * travel,
            )
            // After .glass, so it fades the icon drawn on the glass. Read in
            // the draw phase: gone in the first 20% of the tuck, back only in
            // the last 20% coming out.
            .graphicsLayer {
                alpha = (1f - (1f - expansion.value) / d.ContentFadeEnd).coerceIn(0f, 1f)
            }
            .then(if (enabled) Modifier else Modifier.clearAndSetSemantics {})
            .clickable(
                interactionSource = interactionSource,
                // No ripple: the squish, growth and blob are the indication.
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.fabContentColor) {
            Box(Modifier.size(fabSize.iconSize), contentAlignment = Alignment.Center) {
                icon()
            }
        }
    }
}
