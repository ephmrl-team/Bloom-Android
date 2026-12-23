package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.GlassGroup
import pw.ephmrl.bloom.glass.glass.GlassScope
import kotlin.math.round


/**
 * Glass remake of M3 Expressive's HorizontalFloatingToolbar with a trailing
 * FAB, moving like [GlassMediaControls]. The pill and the FAB share one
 * [GlassGroup] but are separate shapes at rest. When [showFab] changes, the
 * FAB shoots out of (or slides back into) the pill's trailing end, bridged to
 * it mid-trip and pinched off at both ends, like the media controls' side
 * buttons out of the play button.
 *
 * With [recenter] (the default) the component's width follows the FAB's
 * slide, so a centered parent keeps the whole toolbar centered and the pill
 * shifts over as the FAB comes and goes. Without it the pill never moves,
 * the way the play button stays put while the side buttons fly.
 *
 * Pressing the FAB squishes it and scales it up uniformly, and the pill gets
 * narrower and pushed on a softer spring, as in the media controls and the
 * FAB menu. The pill itself doesn't react to presses: its buttons do, with
 * [GlassToolbarItem]'s selection pill and ripples. The only merging is the
 * FAB's travel bell.
 *
 * @param colors container colors become the glass tints (at [tintAlpha]),
 * content colors go on top. Pass M3's vibrant or standard toolbar colors to
 * match a material3 toolbar.
 * @param content the pill's buttons, usually [GlassToolbarItem]s.
 */
@Composable
fun GlassScope.GlassHorizontalFloatingToolbar(
    showFab: Boolean,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: FloatingToolbarColors = GlassFloatingToolbarDefaults.colors(),
    fabSize: GlassFabSize = GlassFabSize.Baseline,
    appearance: GlassAppearance = GlassFloatingToolbarDefaults.appearance(fabSize),
    tintAlpha: Float = GlassFloatingToolbarDefaults.TintAlpha,
    travelMergeRadius: Dp = GlassFloatingToolbarDefaults.TravelMergeRadius,
    expansionStiffness: Float = GlassFloatingToolbarDefaults.ExpansionStiffness,
    recenter: Boolean = true,
    fabIcon: @Composable () -> Unit = GlassFloatingToolbarDefaults.FabIcon,
    content: @Composable RowScope.() -> Unit,
) {
    // Crisp at rest: the only merging is the FAB's own travel radius.
    val group = remember { GlassGroup(mergeRadius = 0.dp) }
    // 0 = tucked into the pill, 1 = out beside it. Bouncy, so it overshoots past 1.
    val expansion = remember { Animatable(if (showFab) 1f else 0f) }
    val press = remember { Animatable(0f) }
    val shove = remember { Animatable(0f) }

    LaunchedEffect(showFab) {
        expansion.animateTo(
            if (showFab) 1f else 0f,
            GlassFloatingToolbarDefaults.expansionSpec(showFab, expansionStiffness),
        )
    }

    Layout(
        modifier = modifier,
        content = {
            GlassToolbarFab(
                enabled = showFab,
                onClick = onFabClick,
                expansion = expansion,
                press = press,
                shove = shove,
                fabSize = fabSize,
                colors = colors,
                tintAlpha = tintAlpha,
                travelMergeRadius = travelMergeRadius,
                group = group,
                appearance = appearance,
                icon = fabIcon,
            )
            GlassToolbarPill(
                colors = colors,
                tintAlpha = tintAlpha,
                group = group,
                appearance = appearance,
                content = content,
            )
        },
    ) { measurables, _ ->
        val (fab, pill) = measurables
        val d = GlassFloatingToolbarDefaults
        val e = expansion.value
        val p = press.value.coerceAtLeast(0f)
        // Not clamped: its dip below 0 on release is the pill bouncing back
        // past its size.
        val s = shove.value
        val height = maxOf(d.ContainerHeight, fabSize.containerSize).roundToPx()
        val pillHeight = d.PillHeight.roundToPx()
        val fabSize = fabSize.containerSize.toPx()
        val gap = d.FabGap.toPx()
        val pillWidth = pill.maxIntrinsicWidth(pillHeight)
        // The FAB presses as PressShape says, scaling up uniformly about its
        // center. The pill has no press of its own: it just gives up the
        // FAB's growth toward it as the shove catches up (until then the
        // growth eats the gap), getting narrower, never shorter.
        val fabHalfGrowth = PressShape.growth(fabSize) / 2f
        val pillRight = pillWidth - s * fabHalfGrowth
        val pt = (height - pillHeight) / 2
        val pillPlaceable = pill.measure(
            Constraints.fixed(round(pillRight).toInt().coerceAtLeast(0), pillHeight),
        )

        // The FAB's trailing edge slides from the pill's trailing edge
        // (tucked, e = 0) out to its resting spot (e = 1; past 1 flings it a
        // little further). Pressed, it scales up uniformly from its center.
        val restRight = pillWidth + e * (gap + fabSize)
        val fabRight = restRight + p * fabHalfGrowth
        val fabLeft = restRight - fabSize - p * fabHalfGrowth
        val fabHeight = fabSize + p * 2f * fabHalfGrowth
        val fabTop = (height - fabHeight) / 2f
        // Rounds edges, not sizes, so the edges a press doesn't move never
        // wobble a pixel.
        val l = round(fabLeft).toInt()
        val t = round(fabTop).toInt()
        val fabPlaceable = fab.measure(
            Constraints.fixed(
                (round(fabRight).toInt() - l).coerceAtLeast(0),
                (round(fabTop + fabHeight).toInt() - t).coerceAtLeast(0),
            ),
        )

        // Recentering: follows the FAB's slide, so a centered parent keeps
        // the whole toolbar centered and the pill shifts over as the FAB
        // comes and goes. Otherwise always the FAB-out width, so the pill
        // never moves. Either way, presses and the bounce's overshoot just
        // place a little outside it.
        val width = if (recenter) {
            round(restRight).toInt().coerceAtLeast(pillWidth)
        } else {
            round(pillWidth + gap + fabSize).toInt()
        }
        layout(width, height) {
            fabPlaceable.placeRelative(l, t)
            // Last, so it's on top for touches while the FAB is tucked behind it.
            pillPlaceable.placeRelative(0, pt)
        }
    }
}
