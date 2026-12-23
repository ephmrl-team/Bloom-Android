package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/**
 * Where the toolbar's selection pill is headed and where it is, in the
 * pill's row's coordinates. The selected [GlassToolbarItem] reports its
 * bounds and color; the pill slides there and draws it.
 */
@Stable
internal class ToolbarSelection {
    var rowCoordinates: LayoutCoordinates? = null
    var target by mutableStateOf<Rect?>(null)
    var color by mutableStateOf(Color.Transparent)
    var shown by mutableStateOf(false)

    /**
     * Which way the pill is headed, set once when the selection changes:
     * the target keeps moving as the items resize on the way, which would
     * make comparing positions flip-flop.
     */
    var rightward = true
    val left = Animatable(0f)
    val right = Animatable(0f)

    /** The items in the row, for sweeping across them. */
    val items = mutableListOf<ToolbarItemEntry>()

    /**
     * The item under [x] in the row, or [current] off the ends: dragging
     * past either end, or above or below the row, keeps the last one.
     */
    fun itemAt(x: Float, current: ToolbarItemEntry?): ToolbarItemEntry? =
        items.firstOrNull { item -> item.bounds?.let { x >= it.left && x < it.right } == true } ?: current

    /** [item]'s bounds in the row, or null before both are laid out. */
    fun boundsOf(item: LayoutCoordinates): Rect? {
        val row = rowCoordinates ?: return null
        if (!row.isAttached || !item.isAttached) return null
        return row.localBoundingBoxOf(item, clipBounds = false)
    }
}

/** One [GlassToolbarItem], as the sweep sees it. */
internal class ToolbarItemEntry {
    var bounds: Rect? = null
    var onClick: () -> Unit = {}
}

/**
 * Touch and drag across the toolbar's items, like the FAB menu's sweep:
 * crossing into another item selects it (its onClick) with a haptic tick,
 * and the pill slides along under the finger. It watches on the way in
 * (Initial pass) without consuming, so a plain tap is still the item's own
 * click; once the finger has crossed into another item it takes the rest
 * of the gesture, which cancels the click where it started.
 */
internal suspend fun PointerInputScope.sweepSelect(selection: ToolbarSelection, haptics: HapticFeedback) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var current = selection.itemAt(down.position.x, null) ?: return@awaitEachGesture
        var sweeping = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                if (sweeping) change.consume()
                break
            }
            val hit = selection.itemAt(change.position.x, current)
            if (hit != null && hit !== current) {
                sweeping = true
                current = hit
                hit.onClick()
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }
            if (sweeping) change.consume()
        }
    }
}

internal val LocalToolbarSelection = staticCompositionLocalOf<ToolbarSelection?> { null }
