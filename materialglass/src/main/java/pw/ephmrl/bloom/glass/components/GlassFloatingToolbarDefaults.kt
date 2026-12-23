package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.glass.R
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.sizedFor

object GlassFloatingToolbarDefaults {
    // M3 FloatingToolbar metrics. Internal to material3, hence the copies.

    /**
     * The component's minimum height: a medium FAB's, so the pill sits
     * centered in it. A bigger FAB makes it taller.
     */
    val ContainerHeight = 80.dp
    val PillHeight = FloatingToolbarDefaults.ContainerSize
    val PillContentPadding = 4.dp

    /**
     * A [GlassToolbarItem]'s height, and so its selection pill's: the pill's
     * height less its content padding top and bottom, so the selection sits
     * concentric in it, close to the glass's edge.
     */
    val ItemHeight = 56.dp

    /**
     * The selected item is wider, so its pill is roomy, and the rest are
     * narrower, drawing their icons closer together. With one selected the
     * row's width is the same whichever it is.
     */
    val ItemWidth = 48.dp
    val SelectedItemWidth = 72.dp

    /**
     * Items widening and narrowing as the selection moves. All on the same
     * spring, so one grows exactly as much as another shrinks.
     */
    val ItemWidthSpec: AnimationSpec<Dp> = spring(dampingRatio = 0.8f, stiffness = 380f)

    /**
     * The selection pill's slide. The edge leading the way is on the stiffer
     * spring and the trailing edge catches up on the softer one, so the pill
     * stretches toward where it's going and settles back, with an expressive spring.
     */
    val SelectionLeadingSpec: AnimationSpec<Float> = spring(dampingRatio = 0.7f, stiffness = 700f)
    val SelectionTrailingSpec: AnimationSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 300f)

    /** Pill to FAB. */
    val FabGap = 8.dp

    /** The pill giving way to a FAB press: softer and bouncier than the press. */
    val ShoveStiffness = 60f
    const val ShoveDamping = 0.45f

    /**
     * How far the FAB reaches to blob with the pill, at the midpoint of its
     * trip. 0 at both ends, so the two are separate shapes at rest. Same as
     * the media controls and the FAB menu.
     */
    val TravelMergeRadius = 60.dp

    /** The fraction of the tuck the FAB slides at full size before it shrinks away. */
    const val ShrinkDelay = 0.35f

    /** The fraction of the tuck over which the FAB's icon fades out, before any blobbing. */
    const val ContentFadeEnd = 0.2f

    const val TintAlpha = 0.75f

    /**
     * Sized ([sizedFor]) for the smaller of the pill and a [fabSize] FAB: the
     * Baseline FAB's 56dp, or the 64dp pill next to a bigger one. The pill
     * and FAB merge, so they share one appearance.
     */
    fun appearance(fabSize: GlassFabSize): GlassAppearance =
        GlassAppearance().sizedFor(minOf(PillHeight, fabSize.containerSize))

    /** Same as the media controls. */
    const val ExpansionStiffness = Spring.StiffnessVeryLow

    /** Bouncy coming out, calm tucking in. Same spring as the media controls. */
    fun expansionSpec(expanding: Boolean, stiffness: Float = ExpansionStiffness): AnimationSpec<Float> = spring(
        dampingRatio = if (expanding) Spring.DampingRatioLowBouncy else Spring.DampingRatioNoBouncy,
        stiffness = stiffness,
        visibilityThreshold = 0.0001f,
    )

    /**
     * The FAB menu's primary set, as in [GlassMediaControlsDefaults.colors]:
     * the pill in primaryContainer like the side buttons, the FAB in primary,
     * the accent, like the playing play button and the close button.
     */
    @Composable
    fun colors(
        toolbarContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
        toolbarContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
        fabContainerColor: Color = MaterialTheme.colorScheme.primary,
        fabContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    ) = FloatingToolbarColors(
        toolbarContainerColor = toolbarContainerColor,
        toolbarContentColor = toolbarContentColor,
        fabContainerColor = fabContainerColor,
        fabContentColor = fabContentColor,
    )

    /** Fills the icon size the [GlassFabSize] gives it. */
    val FabIcon: @Composable () -> Unit = {
        Icon(
            painter = painterResource(R.drawable.ic_plus),
            contentDescription = "Add",
            modifier = Modifier.fillMaxSize(),
        )
    }
}
