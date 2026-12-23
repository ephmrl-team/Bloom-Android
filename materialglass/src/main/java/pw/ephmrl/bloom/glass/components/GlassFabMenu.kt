package pw.ephmrl.bloom.glass.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.GlassGroup
import pw.ephmrl.bloom.glass.glass.GlassScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue



/**
 * A liquid-glass M3 Expressive FAB menu. A tinted glass FAB morphs into a 56dp
 * circular close button, and the [GlassFabMenuItem]s goo out of its top:
 * each one grows out of the button as a bead, travels up still bridged to
 * the button and the item below it, pinches off, then unrolls toward the
 * leading edge into a labeled pill. Out bottom first on a bouncy spring, in
 * top first on a calm one, where they blob back into the button and shrink
 * away. Every piece shares one [GlassGroup].
 *
 * The menu's size is the fully expanded stack's, so place it with a
 * bottom-end alignment: the FAB stays put and the items grow upward. Items
 * are trailing-aligned and mirror in RTL.
 *
 * @param travelMergeRadius how far an item reaches to blob with its
 * neighbors at the midpoint of its trip out or in.
 */
@Composable
fun GlassScope.GlassFabMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    colors: GlassFabMenuColors = GlassFabMenuDefaults.primaryColors(),
    fabSize: GlassFabSize = GlassFabSize.Medium,
    appearance: GlassAppearance = GlassFabMenuDefaults.Appearance,
    travelMergeRadius: Dp = GlassFabMenuDefaults.TravelMergeRadius,
    tintAlpha: Float = GlassFabMenuDefaults.TintAlpha,
    staggerDelayMillis: Long = GlassFabMenuDefaults.StaggerDelayMillis,
    expansionStiffness: Float = Spring.StiffnessVeryLow,
    fabIcon: @Composable (progress: () -> Float) -> Unit = GlassFabMenuDefaults.AddToCloseIcon,
    content: @Composable GlassFabMenuScope.() -> Unit,
) {
    val group = remember { GlassGroup(mergeRadius = 0.dp) }
    val state = remember { GlassFabMenuState() }
    SideEffect {
        state.fabSize = fabSize
    }
    val currentOnExpandedChange by rememberUpdatedState(onExpandedChange)
    val stableOnExpandedChange = remember { { value: Boolean -> currentOnExpandedChange(value) } }

    BackHandler(enabled = expanded) { stableOnExpandedChange(false) }

    LaunchedEffect(expanded) {
        val target = if (expanded) 1f else 0f
        val spec = GlassFabMenuDefaults.expansionSpec(expanded, expansionStiffness)
        launch { state.checkedProgress.animateTo(target, spec) }
        val count = state.itemCount
        state.expansions.forEachIndexed { i, expansion ->
            // Bottom first out, top first in.
            val order = if (expanded) i else (count - 1 - i).coerceAtLeast(0)
            // Only items still sitting at their start wait their turn. One a
            // re-tap catches mid-flight turns around right away, keeping its
            // velocity, instead of freezing for its stagger.
            val waiting = abs(expansion.value - (1f - target)) < 0.05f
            launch {
                if (waiting) delay(order * staggerDelayMillis)
                expansion.animateTo(target, spec)
            }
        }
    }

    val scope = remember(
        this, group, state, expanded, colors, appearance, tintAlpha, travelMergeRadius,
    ) {
        GlassFabMenuScope(
            glassScope = this,
            group = group,
            state = state,
            expanded = expanded,
            onExpandedChange = stableOnExpandedChange,
            colors = colors,
            appearance = appearance,
            tintAlpha = tintAlpha,
            travelMergeRadius = travelMergeRadius,
        )
    }

    Layout(
        modifier = modifier,
        content = {
            scope.content()
            // Last, so its content draws over the tucked items'.
            GlassToggleFab(
                expanded = expanded,
                onClick = { stableOnExpandedChange(!expanded) },
                progress = state.checkedProgress,
                press = state.fabPress,
                shove = state.fabShove,
                // The close button's own height change: its press growth,
                // less what the bottom item's press takes from it.
                heightDelta = { with(state) { pressDeltas(itemCount, expanded).first[0] } },
                fabSize = fabSize,
                colors = colors,
                tintAlpha = tintAlpha,
                group = group,
                appearance = appearance,
                icon = fabIcon,
            )
        },
    ) { measurables, _ ->
        val fab = measurables.last()
        val items = measurables.dropLast(1).take(FabMaxItems)
        if (state.itemCount != items.size) state.itemCount = items.size

        val itemHeight = GlassFabMenuDefaults.ItemHeight.toPx()
        val itemGap = GlassFabMenuDefaults.ItemGap.toPx()
        val closeGap = GlassFabMenuDefaults.CloseButtonGap.toPx()
        val fabSlot = fabSize.containerSize.roundToPx()

        val fabPlaceable = fab.measure(Constraints.fixed(fabSlot, fabSlot))

        // Each item's resting width hugs its content.
        val fullWidths = items.map { it.maxIntrinsicWidth(itemHeight.roundToInt()).coerceAtLeast(itemHeight.roundToInt()) }
        // Sized to the fully expanded, unpressed stack, so it doesn't resize
        // as items move. Overshoot and presses just place outside it.
        val width = maxOf(fabSlot, fullWidths.maxOrNull() ?: 0)
        val stackHeight = if (items.isEmpty()) {
            0
        } else {
            (closeGap + itemHeight + (items.size - 1) * (itemHeight + itemGap)).roundToInt()
        }
        // The close button sits at the top-end of the FAB's slot, so this is
        // also its (unpressed) top: where tucked items sit, and the stack's floor.
        val fabTop = stackHeight

        val (heightDeltas, gapDeltas) = with(state) { pressDeltas(items.size, expanded) }

        // Each item's top and height in fractional px, stacked up from the
        // close button's (pressed) top with every piece's pressed height and
        // every gap's squeeze, then blended from tucked (e = 0: exactly
        // behind the close button) to its slot (e = 1; past 1 flings it
        // higher). Only rounded at the very end, edge by edge.
        val heights = FloatArray(items.size) { i -> (itemHeight + heightDeltas[i + 1]).coerceAtLeast(0f) }
        val tops = FloatArray(items.size)
        var floor = fabTop - heightDeltas[0] - (closeGap + gapDeltas.getOrElse(0) { 0f })
        for (i in items.indices) {
            val restTop = floor - heights[i]
            floor = restTop - (itemGap + gapDeltas.getOrElse(i + 1) { 0f })
            val e = state.expansions[i].value.coerceAtLeast(0f)
            tops[i] = fabTop + e * (restTop - fabTop)
        }

        val itemPlaceables = items.mapIndexed { i, measurable ->
            val slot = measurable.layoutId as? GlassFabMenuItemSlot
            if (slot != null && slot.index != i) slot.index = i
            state.slots[i] = slot
            val e = state.expansions[i].value
            // Travels as a circle, then unrolls into a pill. Clamped: the
            // bounce overshoots vertically, never wider than the content.
            val widen = ((e - GlassFabMenuDefaults.WidenDelay) / (1f - GlassFabMenuDefaults.WidenDelay))
                .coerceIn(0f, 1f)
            val press = state.itemPresses[i].value.coerceAtLeast(0f)
            // Wider by the same factor its press makes it taller, toward
            // the leading edge (the trailing edge stays put).
            val w = (lerp(itemHeight, fullWidths[i].toFloat(), widen) * PressShape.scale(press)).roundToInt()
            // Rounds this item's edges, not its height: rounding each height
            // on its own and stacking them adds the errors up the stack, so
            // items no press touches would jump a pixel or two as the
            // springs cross their .5s. Edges only move when the item does.
            val h = (round(tops[i] + heights[i]) - round(tops[i])).toInt()
            measurable.measure(Constraints.fixed(w, h))
        }

        for (i in items.size until FabMaxItems) state.slots[i] = null

        layout(width, fabTop + fabSlot) {
            itemPlaceables.forEachIndexed { i, placeable ->
                val y = round(tops[i]).toInt()
                placeable.placeRelative(width - placeable.width, y)
                // Where it actually landed: placeRelative mirrors x in RTL.
                val left = if (layoutDirection == LayoutDirection.Ltr) width - placeable.width else 0
                state.itemBounds[i] = Rect(
                    left.toFloat(),
                    y.toFloat(),
                    (left + placeable.width).toFloat(),
                    (y + placeable.height).toFloat(),
                )
            }
            // Last, so it's on top for touches while items are tucked behind it.
            fabPlaceable.placeRelative(width - fabSlot, fabTop)
        }
    }
}
