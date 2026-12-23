package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Stable
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.getValue

/**
 * How presses trade space between pieces lined up along one axis, in px:
 * a pressed piece grows by its press, and each neighbor gives up its share of
 * that growth with the press's lagging shove. Until the shove catches up, the
 * growth eats into the gap between them. So the total never changes.
 *
 * [sizes] is each piece's change along the axis, and [gaps] each gap's (gap
 * k is between pieces k and k + 1).
 */
internal class PressTrade(val sizes: FloatArray, val gaps: FloatArray)

internal fun pressTrade(press: FloatArray, shove: FloatArray, growth: FloatArray): PressTrade {
    val n = press.size
    // Clamped: only presses take space. Shoves aren't: their dip below 0 on
    // release is the neighbors bouncing back past their resting size.
    val p = FloatArray(n) { press[it].coerceAtLeast(0f) }
    val share = FloatArray(n) { i ->
        val neighbors = (if (i > 0) 1 else 0) + (if (i < n - 1) 1 else 0)
        if (neighbors == 0) 0f else growth[i] / neighbors
    }
    val sizes = FloatArray(n) { i ->
        var s = p[i] * growth[i]
        if (i > 0) s -= shove[i - 1] * share[i - 1]
        if (i < n - 1) s -= shove[i + 1] * share[i + 1]
        s
    }
    val gaps = FloatArray((n - 1).coerceAtLeast(0)) { k ->
        -(p[k] - shove[k]) * share[k] - (p[k + 1] - shove[k + 1]) * share[k + 1]
    }
    return PressTrade(sizes, gaps)
}

/** The split button's springs, shared by its layout and its two sides. */
@Stable
internal class GlassSplitButtonState {
    /** 0 = unchecked, 1 = checked. Bouncy, so it overshoots past 1 checking. */
    val checked = Animatable(0f)

    val leadingPress = Animatable(0f)
    val leadingShove = Animatable(0f)
    val trailingPress = Animatable(0f)
    val trailingShove = Animatable(0f)

    /**
     * Each side's resting width, from the last layout: a press grows a side
     * by [PressShape.Scale] of it. Plain (not snapshot) state: it only
     * matters mid-press, when the press itself re-lays them out.
     */
    val restWidths = FloatArray(2)

    /** Piece 0 leading, piece 1 trailing. */
    fun trade() = pressTrade(
        press = floatArrayOf(leadingPress.value, trailingPress.value),
        shove = floatArrayOf(leadingShove.value, trailingShove.value),
        growth = FloatArray(2) { PressShape.growth(restWidths[it]) },
    )
}
