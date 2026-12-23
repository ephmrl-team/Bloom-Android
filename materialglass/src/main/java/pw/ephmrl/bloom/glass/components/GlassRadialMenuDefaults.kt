package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.sizedFor
import androidx.compose.runtime.getValue

/** One of the radial menu's actions: an icon-only glass button. */
@Immutable
data class GlassRadialMenuItem(
    val icon: Painter,
    val label: String,
    val onClick: () -> Unit,
)

/**
 * Container colors tint the glass; content colors go on top. The item under
 * the finger turns [selectedContainerColor]. The anchor under the finger is
 * a faint lens in [anchorColor]. [scrimColor] dims everything behind the
 * lifted content, at its own alpha when fully open.
 */
@Immutable
data class GlassRadialMenuColors(
    val containerColor: Color,
    val contentColor: Color,
    val selectedContainerColor: Color,
    val selectedContentColor: Color,
    val anchorColor: Color,
    val scrimColor: Color,
)

object GlassRadialMenuDefaults {
    val ItemSize = 56.dp
    val IconSize = 24.dp

    /** The lens under the finger that the items bead out of. */
    val AnchorSize = 44.dp

    /** From the anchor's center to each item's. */
    val Radius = 88.dp

    /**
     * Between neighboring items around the arc, in degrees. About as tight
     * as 56dp items go at [Radius] with a few dp between them.
     */
    const val AngleStep = 42f

    /**
     * How far the fan turns toward the middle of the screen at either edge,
     * in degrees: straight up from the middle, up and inward near the sides.
     */
    const val EdgeTilt = 55f

    /** The closest an item gets to the container's edges. */
    val EdgeMargin = 12.dp

    /** The finger this close to an item's resting center selects it... */
    val SelectRadius = 40.dp

    /** ...and has to get this far away again to let go of it. */
    val ReleaseRadius = 58.dp

    /** The selected item grows by this and squares off into [PressShape]'s corner. */
    const val SelectedScale = 1.2f

    /**
     * How far an item reaches to blob: at the midpoint of its trip out, and
     * for most of its trip back in. As in the FAB menu.
     */
    val TravelMergeRadius = 60.dp

    /**
     * The selected item's neighbors give way along the arc, like the FAB
     * menu's neighbors give way to a press: this many degrees for the next
     * one over, half that for the one after.
     */
    const val ShoveAngle = 6f

    /** How much a shoved neighbor squishes, as a fraction of its size. */
    const val ShoveSquish = 0.1f

    /** The neighbors giving way: softer than the selection, so they lag it, and bouncy. */
    val ShoveSpec: AnimationSpec<Float> = spring(dampingRatio = 0.45f, stiffness = 180f)

    /**
     * Heading out, an item stays shrunk for the first part of its trip,
     * full size by 65% of the way out.
     */
    const val ShrinkDelay = 0.35f

    /** Heading out, the icon fades in over the last of the trip. */
    const val ContentFadeEnd = 0.2f

    /** Between consecutive items heading out, left first. */
    const val StaggerDelayMillis = 30L

    /** Dismissing, the icon has faded out by this fraction of the shrink. */
    const val DismissContentFadeEnd = 0.6f

    const val TintAlpha = 0.75f
    const val AnchorTintAlpha = 0.3f

    /** How much the lifted content grows while the menu's open. */
    const val LiftScale = 1.18f

    /**
     * Sized ([sizedFor]) for the smallest piece, the 44dp anchor: the items
     * and anchor merge, so they share one appearance.
     */
    val Appearance = GlassAppearance().sizedFor(AnchorSize)

    /** Bouncy out; back in calm and fairly quick, slow enough to see the goo. */
    fun expansionSpec(expanding: Boolean): AnimationSpec<Float> = spring(
        dampingRatio = if (expanding) Spring.DampingRatioLowBouncy else Spring.DampingRatioNoBouncy,
        stiffness = if (expanding) Spring.StiffnessLow else 700f,
        visibilityThreshold = 0.0001f,
    )

    /** Closing: every item and the lens shrink away in place, together. */
    val DismissSpec: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 600f,
        visibilityThreshold = 0.0001f,
    )

    /** The scrim, the lift and the anchor: a little bounce up, none coming down. */
    fun progressSpec(opening: Boolean): AnimationSpec<Float> = spring(
        dampingRatio = if (opening) 0.65f else Spring.DampingRatioNoBouncy,
        stiffness = if (opening) 400f else Spring.StiffnessMediumLow,
        visibilityThreshold = 0.0001f,
    )


    /** The selected item's growth, shape and color. */
    val SelectionSpec: AnimationSpec<Float> = spring(dampingRatio = 0.55f, stiffness = 500f)

    @Composable
    fun colors(
        containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
        contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedContainerColor: Color = MaterialTheme.colorScheme.primary,
        selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
        anchorColor: Color = containerColor,
        scrimColor: Color = Color.Black.copy(alpha = 0.85f),
    ) = GlassRadialMenuColors(
        containerColor = containerColor,
        contentColor = contentColor,
        selectedContainerColor = selectedContainerColor,
        selectedContentColor = selectedContentColor,
        anchorColor = anchorColor,
        scrimColor = scrimColor,
    )
}
