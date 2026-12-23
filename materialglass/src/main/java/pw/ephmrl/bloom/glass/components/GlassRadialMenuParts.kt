package pw.ephmrl.bloom.glass.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.GlassCorners
import pw.ephmrl.bloom.glass.glass.GlassGroup
import pw.ephmrl.bloom.glass.glass.GlassScope
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import androidx.compose.runtime.getValue

/** The faint lens under the finger: where the items come out of and go back into. */
@Composable
internal fun GlassScope.RadialAnchor(
    state: GlassRadialMenuState,
    colors: GlassRadialMenuColors,
    group: GlassGroup,
    appearance: GlassAppearance,
) {
    val d = GlassRadialMenuDefaults
    Box(
        Modifier
            .offset {
                val half = d.AnchorSize.toPx() / 2f
                IntOffset((state.anchor.x - half).roundToInt(), (state.anchor.y - half).roundToInt())
            }
            .size(d.AnchorSize)
            .glass(
                cornerRadius = d.AnchorSize / 2,
                tint = colors.anchorColor.copy(alpha = d.AnchorTintAlpha),
                group = group,
                scale = state.anchorScale.value.coerceAtLeast(0f),
                appearance = appearance,
            ),
    )
}

@Composable
internal fun GlassScope.RadialItem(
    state: GlassRadialMenuState,
    index: Int,
    item: GlassRadialMenuItem,
    colors: GlassRadialMenuColors,
    tintAlpha: Float,
    group: GlassGroup,
    appearance: GlassAppearance,
) {
    val d = GlassRadialMenuDefaults
    val rest = state.restCenters.getOrNull(index) ?: return
    val selection = state.selections[index].value
    val s = selection.coerceIn(0f, 1f)

    // Given way to the selected neighbors: turned away from them along the
    // arc and squished, the next one over fully, the one after by half.
    // Shoves aren't clamped: their dip below 0 is the bounce back.
    var turn = 0f
    var squish = 0f
    for (k in 0 until state.itemCount) {
        val apart = index - k
        val falloff = when (abs(apart)) {
            1 -> 1f
            2 -> 0.5f
            else -> 0f
        }
        if (falloff == 0f) continue
        val shove = state.shoves[k].value * falloff
        turn += sign(apart.toFloat()) * shove
        squish += shove
    }
    val turnRadians = Math.toRadians((state.arcDirection * turn * d.ShoveAngle).toDouble())
    val fromCenter = rest - state.arcCenter
    val turned = state.arcCenter + Offset(
        (fromCenter.x * cos(turnRadians) - fromCenter.y * sin(turnRadians)).toFloat(),
        (fromCenter.x * sin(turnRadians) + fromCenter.y * cos(turnRadians)).toFloat(),
    )

    val e = state.expansions[index].value
    val collapse = 1f - e
    val shrink = ((collapse - d.ShrinkDelay) / (1f - d.ShrinkDelay)).coerceIn(0f, 1f)
    val dismiss = state.dismissal.value.coerceIn(0f, 1f)
    val itemScale = (1f - shrink) * (1f - dismiss)
    val contentAlpha = (1f - collapse / d.ContentFadeEnd).coerceIn(0f, 1f) *
        (1f - dismiss / d.DismissContentFadeEnd).coerceIn(0f, 1f)
    // Out: swells mid-trip only, bridged to the lens while it travels,
    // separate at both ends. Selecting never merges it into its neighbors.
    // Dismissing, the reach goes with the size: a shape shrunk to nothing
    // still bulks up the blob by its reach.
    val travel = (4f * e * collapse).coerceIn(0f, 1f)
    val merge = d.TravelMergeRadius * travel * (1f - dismiss)

    // The bounce may overshoot the growth a little; never below rest size.
    val size: Dp = d.ItemSize *
        lerp(1f, d.SelectedScale, selection.coerceAtLeast(0f)) *
        (1f - d.ShoveSquish * squish).coerceIn(0.5f, 1.2f)
    val corner = lerp(size / 2, PressShape.corner(size), s)

    Box(
        modifier = Modifier
            .offset {
                val t = state.expansions[index].value
                val center = state.anchor + (turned - state.anchor) * t
                val half = size.toPx() / 2f
                IntOffset((center.x - half).roundToInt(), (center.y - half).roundToInt())
            }
            .size(size)
            .glass(
                corners = GlassCorners(corner),
                tint = lerp(colors.containerColor, colors.selectedContainerColor, s).copy(alpha = tintAlpha),
                group = group,
                scale = itemScale,
                appearance = appearance,
                mergeRadius = merge,
            )
            // After .glass, so it fades the icon drawn on the glass.
            .graphicsLayer { alpha = contentAlpha }
            .semantics { contentDescription = item.label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = item.icon,
            contentDescription = null,
            tint = lerp(colors.contentColor, colors.selectedContentColor, s),
            // The glass's scale is the shape's only: shrink the icon with it.
            modifier = Modifier
                .size(d.IconSize)
                .graphicsLayer {
                    scaleX = itemScale
                    scaleY = itemScale
                },
        )
    }
}
