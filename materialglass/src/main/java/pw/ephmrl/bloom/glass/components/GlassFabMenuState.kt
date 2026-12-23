package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.GlassGroup
import pw.ephmrl.bloom.glass.glass.GlassScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** M3 allows 2–6 items. One per expansion driver. */
internal const val FabMaxItems = 6

/**
 * Receiver of [GlassFabMenu]'s content: what a [GlassFabMenuItem] needs from
 * its menu (the shared glass group, its expansion driver, colors).
 */
@Stable
class GlassFabMenuScope internal constructor(
    internal val glassScope: GlassScope,
    internal val group: GlassGroup,
    internal val state: GlassFabMenuState,
    internal val expanded: Boolean,
    internal val onExpandedChange: (Boolean) -> Unit,
    internal val colors: GlassFabMenuColors,
    internal val appearance: GlassAppearance,
    internal val tintAlpha: Float,
    internal val travelMergeRadius: Dp,
)

/** The menu's animation drivers, shared by the menu's layout and its items. */
@Stable
internal class GlassFabMenuState {
    /** 0 = FAB, 1 = close button. Bouncy, so it overshoots past 1 opening. */
    val checkedProgress = Animatable(0f)

    /** Per item, bottom (0) to top: 0 = tucked behind the close button, 1 = in its slot. */
    val expansions = List(FabMaxItems) { Animatable(0f) }

    /** How many items the layout last measured, for the top-first closing order. */
    var itemCount by mutableIntStateOf(0)

    /** The FAB's size, for how far its press grows. Set by the menu. */
    var fabSize = GlassFabSize.Medium

    /** The FAB's current side, from the FAB's size to the close button's. */
    fun fabLength(): Dp = lerp(fabSize.containerSize, GlassFabMenuDefaults.CloseButtonSize, checkedProgress.value.coerceIn(0f, 1f))

    /**
     * How much taller piece [piece] gets fully pressed ([PressShape]'s
     * scale): the FAB / close button by its side, an item by its height.
     */
    fun pressGrowth(piece: Int): Dp =
        PressShape.growth(if (piece == 0) fabLength() else GlassFabMenuDefaults.ItemHeight)

    // Presses, bottom (0) to top, and the close button's. Each press drives
    // its own piece; its shove (the same press on a softer spring) drives how
    // far its neighbors have given way.
    val itemPresses = List(FabMaxItems) { Animatable(0f) }
    val itemShoves = List(FabMaxItems) { Animatable(0f) }
    val fabPress = Animatable(0f)
    val fabShove = Animatable(0f)

    fun expansionOf(index: Int): Float = expansions.getOrNull(index)?.value ?: 0f

    // Each item's slot and where the layout last placed it, in the menu's
    // coordinates, for hit testing a press that sweeps across the stack.
    val slots = arrayOfNulls<GlassFabMenuItemSlot>(FabMaxItems)
    val itemBounds = Array(FabMaxItems) { Rect.Zero }

    /**
     * The item under [position] (menu coordinates), or -1. Inside a gap next
     * to the [current] item it holds on to that one, so sliding between
     * neighbors doesn't flicker through "nothing". The pressed item has also
     * grown into its gaps, which makes it a little sticky on its own.
     */
    fun itemAt(position: Offset, current: Int, gapPx: Float): Int {
        // The current item first, gaps included: where a squeezed gap lets
        // two items overlap, it keeps the press instead of the lower one
        // taking it, reshaping the stack, and maybe handing it back.
        if (current in 0 until itemCount && slots[current]?.enabled == true) {
            val b = itemBounds[current]
            if (Rect(b.left, b.top - gapPx, b.right, b.bottom + gapPx).contains(position)) return current
        }
        for (i in 0 until itemCount) {
            if (slots[i]?.enabled == true && itemBounds[i].contains(position)) return i
        }
        return -1
    }

    /**
     * How presses reshape the stack, in px: the media controls' trade of
     * space, turned vertical. Piece 0 is the close button, piece j > 0 is item
     * j - 1. A pressed piece grows by its press; each neighbor gives up its
     * share of that growth with the press's lagging shove, and until it
     * catches up, the growth eats into the gap between them instead.
     *
     * Returns each piece's height change, and each gap's change (gap j is
     * between pieces j and j + 1). [linked] is false while the menu is
     * closed, so a FAB press doesn't touch the tucked items.
     */
    fun Density.pressDeltas(count: Int, linked: Boolean): Pair<FloatArray, FloatArray> {
        val pieces = count + 1
        // Piece j's neighbor below / above, if it has one.
        fun hasBelow(j: Int) = j > 1 || (j == 1 && linked)
        fun hasAbove(j: Int) = j + 1 < pieces && (j > 0 || linked)
        val growth = FloatArray(pieces) { j -> pressGrowth(j).toPx() }
        // Clamped: only presses take space. Shoves aren't: their dip below
        // 0 on release is the neighbors bouncing back past their size.
        val press = FloatArray(pieces) { j ->
            (if (j == 0) fabPress.value else itemPresses[j - 1].value).coerceAtLeast(0f)
        }
        val shove = FloatArray(pieces) { j -> if (j == 0) fabShove.value else itemShoves[j - 1].value }
        // How much of its growth a piece takes from each neighbor.
        val share = FloatArray(pieces) { j ->
            val neighbors = (if (hasBelow(j)) 1 else 0) + (if (hasAbove(j)) 1 else 0)
            if (neighbors == 0) 0f else growth[j] / neighbors
        }
        val heights = FloatArray(pieces) { j ->
            var h = press[j] * growth[j]
            if (hasBelow(j)) h -= shove[j - 1] * share[j - 1]
            if (hasAbove(j)) h -= shove[j + 1] * share[j + 1]
            h
        }
        val gaps = FloatArray(count) { j ->
            if (!hasAbove(j)) {
                0f
            } else {
                -(press[j] - shove[j]) * share[j] - (press[j + 1] - shove[j + 1]) * share[j + 1]
            }
        }
        return heights to gaps
    }
}

/**
 * Tags an item for the menu's layout. The layout writes the item's [index]
 * (its position in the stack, which the item can't know on its own), and
 * the item picks up its press springs from the menu by it. The rest is what
 * a press sweeping across the stack needs to press and click any item.
 */
internal class GlassFabMenuItemSlot {
    var index by mutableIntStateOf(-1)
    val interactionSource = MutableInteractionSource()
    var onClick: () -> Unit = {}

    /** Out and settled enough to press: the menu's open and its label's showing. */
    var enabled = false
}
