package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import pw.ephmrl.bloom.glass.R
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.sizedFor
import androidx.compose.runtime.getValue

/**
 * The FAB's closed size. Whatever the size, it morphs into the same 56dp
 * [GlassFabMenuDefaults.CloseButtonSize] circle, anchored to its top-end
 * corner, which is where the items come out of.
 */
enum class GlassFabSize(val containerSize: Dp, val corner: Dp, val iconSize: Dp) {
    Compact(52.dp, 16.dp, 24.dp),
    Baseline(56.dp, 16.dp, 24.dp),
    Medium(80.dp, 20.dp, 28.dp),
    Large(96.dp, 28.dp, 36.dp),
}

/**
 * Container colors tint the glass; content colors go on top. The FAB's
 * container deepens to [closeContainerColor] as it turns into the close
 * button, like M3's FAB menu.
 */
@Immutable
data class GlassFabMenuColors(
    val fabContainerColor: Color,
    val fabContentColor: Color,
    val closeContainerColor: Color,
    val closeContentColor: Color,
    val itemContainerColor: Color,
    val itemContentColor: Color,
)

object GlassFabMenuDefaults {
    // M3 FAB menu metrics (FabMenuBaselineTokens).
    val CloseButtonSize = 56.dp
    val CloseButtonCorner = CloseButtonSize / 2
    val CloseIconSize = 20.dp
    val ItemHeight = 56.dp
    val ItemCorner = ItemHeight / 2
    val ItemLeadingPadding = 24.dp
    val ItemTrailingPadding = 24.dp
    val ItemIconSize = 24.dp
    val ItemIconLabelSpacing = 8.dp

    /** Close button to the bottom item. */
    val CloseButtonGap = 8.dp

    /** Between items. Tight: anything past 2 * 4dp of merge radius fuses them. */
    val ItemGap = 4.dp

    /**
     * Drives a pressed piece's neighbors. Softer than the press itself, so
     * they lag it: the press squeezes the gap before they give way.
     * Bouncy, so they overshoot when squished, and again coming back on
     * release. Same reactor spring as the media controls.
     */
    val ShoveStiffness = 60f
    const val ShoveDamping = 0.45f

    /**
     * How far a traveling item reaches to blob, at the midpoint of its trip.
     * Same as the media controls: generous, so the beads stay stretched
     * between each other and the close button well into the trip.
     */
    val TravelMergeRadius = 60.dp

    /**
     * The fraction of an item's collapse spent sliding before it starts to
     * shrink, so it's still full-size when it blobs into the close button.
     * Opening, the same remap means it's full-size by 65% of the way out.
     */
    const val ShrinkDelay = 0.35f

    /**
     * The fraction of an item's expansion it travels as a circle before it
     * widens into a pill, the opening counterpart of [ShrinkDelay]. By then
     * the bead has (mostly) pinched off from its neighbors, so the pill
     * unrolls as its own shape instead of smearing the goo sideways.
     */
    const val WidenDelay = 0.6f

    /**
     * The fraction of an item's collapse over which its icon and label fade
     * out: gone before it starts blobbing. Opening, they fade in only over the
     * last 20%, after it's pinched off and widened.
     */
    const val ContentFadeEnd = 0.2f

    /** Delay between consecutive items launching: bottom first out, top first in. */
    const val StaggerDelayMillis = 40L

    const val TintAlpha = 0.75f

    /**
     * Sized ([sizedFor]) for the items and close button, the smallest pieces
     * at 56dp. The whole menu merges, so it shares one appearance, and a
     * Medium or Large FAB takes theirs.
     */
    val Appearance = GlassAppearance().sizedFor(ItemHeight)

    /** Bouncy out, calm in, as in the media controls. */
    fun expansionSpec(expanding: Boolean, stiffness: Float = Spring.StiffnessVeryLow): AnimationSpec<Float> = spring(
        dampingRatio = if (expanding) Spring.DampingRatioLowBouncy else Spring.DampingRatioNoBouncy,
        stiffness = stiffness,
        visibilityThreshold = 0.0001f,
    )


    /**
     * An Add icon that turns 45° into an X as the FAB becomes the close
     * button. The bounce in [progress] makes it wiggle past the X and settle.
     * Fills whatever size the menu gives it (24dp → 20dp for the baseline FAB).
     */
    val AddToCloseIcon: @Composable (progress: () -> Float) -> Unit = { progress ->
        Icon(
            painter = painterResource(R.drawable.ic_plus),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = 45f * progress() },
        )
    }

    @Composable
    fun primaryColors() = with(MaterialTheme.colorScheme) {
        GlassFabMenuColors(
            fabContainerColor = primaryContainer,
            fabContentColor = onPrimaryContainer,
            closeContainerColor = primary,
            closeContentColor = onPrimary,
            itemContainerColor = primaryContainer,
            itemContentColor = onPrimaryContainer,
        )
    }

    @Composable
    fun secondaryColors() = with(MaterialTheme.colorScheme) {
        GlassFabMenuColors(
            fabContainerColor = secondaryContainer,
            fabContentColor = onSecondaryContainer,
            closeContainerColor = secondary,
            closeContentColor = onSecondary,
            itemContainerColor = secondaryContainer,
            itemContentColor = onSecondaryContainer,
        )
    }

    @Composable
    fun tertiaryColors() = with(MaterialTheme.colorScheme) {
        GlassFabMenuColors(
            fabContainerColor = tertiaryContainer,
            fabContentColor = onTertiaryContainer,
            closeContainerColor = tertiary,
            closeContentColor = onTertiary,
            itemContainerColor = tertiaryContainer,
            itemContentColor = onTertiaryContainer,
        )
    }
}
