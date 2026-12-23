package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** Plenty for an arc; one expansion driver each. */
internal const val RadialMaxItems = 6

/** The defaults in px, set by the menu each composition. */
internal class RadialMetrics(
    val radius: Float,
    val itemSize: Float,
    val edgeMargin: Float,
    val topLimit: Float,
    val selectRadius: Float,
    val releaseRadius: Float,
)

/**
 * A [GlassRadialMenu]'s state, shared with the content that opens it via
 * [glassRadialMenuSource]. Read [sourceKey] to hide the source while it's
 * lifted, and [progress] to move other things out of the way.
 */
@Stable
class GlassRadialMenuState {
    /** Open from the long press until the finger lifts. */
    var isOpen by mutableStateOf(false)
        private set

    /** The lifted source's key, until the menu has finished closing. */
    var sourceKey by mutableStateOf<Any?>(null)
        private set

    /** Where the source sits, in the menu's coordinates. */
    var sourceBounds by mutableStateOf(Rect.Zero)
        private set

    /** Where the long press landed, in the menu's coordinates. */
    var anchor by mutableStateOf(Offset.Zero)
        private set

    /** The item under the finger, or -1. */
    var selected by mutableIntStateOf(-1)
        private set

    /** 0 closed, 1 open: the scrim and the lift. Overshoots a little opening. */
    val progress = Animatable(0f)

    /** The lens's size: pops out with [progress], shrinks away just behind the items. */
    internal val anchorScale = Animatable(0f)

    internal val expansions = List(RadialMaxItems) { Animatable(0f) }

    /** 0 while open, 1 once every item has shrunk away in place. */
    internal val dismissal = Animatable(0f)

    /** Each item's resting center for the current opening, in the menu's coordinates. */
    internal var restCenters by mutableStateOf<List<Offset>>(emptyList())

    /** What the arc turns around (the anchor, shifted off the edges) and which way index runs around it. */
    internal var arcCenter = Offset.Zero
    internal var arcDirection = 1f

    /** Per item: how selected it is, and how far its neighbors have given way to it (lagging, bouncy). */
    internal val selections = List(RadialMaxItems) { Animatable(0f) }
    internal val shoves = List(RadialMaxItems) { Animatable(0f) }

    internal var containerCoordinates: LayoutCoordinates? = null
    internal var itemCount = 0
    internal var haptics: HapticFeedback? = null
    internal var onSelect: (Int) -> Unit = {}
    internal var metrics: RadialMetrics? = null

    internal fun open(key: Any, bounds: Rect, anchor: Offset) {
        val m = metrics ?: return
        val width = containerCoordinates?.size?.width?.toFloat() ?: return
        sourceKey = key
        sourceBounds = bounds
        this.anchor = anchor
        selected = -1
        restCenters = arc(anchor, width, m)
        isOpen = true
        haptics?.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    /**
     * Fans the items out around [anchor]: above it, turned inward near the
     * sides, or below it when there's no room above. Left to right either
     * way, then shifted to stay clear of the side edges.
     */
    private fun arc(anchor: Offset, width: Float, m: RadialMetrics): List<Offset> {
        val n = itemCount
        if (n == 0) return emptyList()
        val f = (anchor.x / width).coerceIn(0f, 1f)
        val tilt = (0.5f - f) * 2f * GlassRadialMenuDefaults.EdgeTilt
        val reach = m.radius + m.itemSize / 2f + m.edgeMargin
        val up = anchor.y - reach >= m.topLimit
        val center = if (up) -90f + tilt else 90f - tilt
        val direction = if (up) 1f else -1f
        val centers = List(n) { i ->
            val degrees = center + direction * (i - (n - 1) / 2f) * GlassRadialMenuDefaults.AngleStep
            val radians = Math.toRadians(degrees.toDouble())
            anchor + Offset(cos(radians).toFloat() * m.radius, sin(radians).toFloat() * m.radius)
        }
        val minX = m.edgeMargin + m.itemSize / 2f
        val maxX = width - minX
        val left = centers.minOf { it.x }
        val right = centers.maxOf { it.x }
        val shift = when {
            left < minX -> minX - left
            right > maxX -> maxX - right
            else -> 0f
        }
        arcCenter = anchor + Offset(shift, 0f)
        arcDirection = direction
        return centers.map { it + Offset(shift, 0f) }
    }

    internal fun moveTo(finger: Offset) {
        if (!isOpen) return
        val m = metrics ?: return
        val rests = restCenters
        var sel = selected
        // Sticky: the selected item holds on until the finger's well clear.
        if (sel in rests.indices && (finger - rests[sel]).getDistance() > m.releaseRadius) sel = -1
        var best = -1
        var bestDistance = m.selectRadius
        rests.forEachIndexed { i, rest ->
            val d = (finger - rest).getDistance()
            if (d < bestDistance) {
                best = i
                bestDistance = d
            }
        }
        if (best >= 0 && best != sel && (sel < 0 || bestDistance < (finger - rests[sel]).getDistance())) sel = best
        if (sel != selected) {
            selected = sel
            if (sel >= 0) haptics?.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
    }

    /** The finger lifted: runs the selected item's action, if any, and closes. */
    internal fun release() {
        if (!isOpen) return
        val sel = selected
        close()
        if (sel >= 0) {
            haptics?.performHapticFeedback(HapticFeedbackType.Confirm)
            onSelect(sel)
        }
    }

    /** Closes without running anything. */
    fun dismiss() {
        if (isOpen) close()
    }

    private fun close() {
        isOpen = false
    }

    internal fun finishClosing() {
        sourceKey = null
        selected = -1
    }
}
