package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.sizedFor
import pw.ephmrl.bloom.glass.glass.GlassScope

object GlassMediaControlsDefaults {
    // Fixed size, 272dp wide in all: 64 + 8 + 128 + 8 + 64.
    val Height = 96.dp
    val SideWidth = 64.dp
    val PlayWidth = 128.dp
    val Spacing = 8.dp

    // Play button: a pill while paused, a rounded rect while playing.
    val PausedCorner = Height / 2
    val PlayingCorner = 24.dp

    // Side buttons: tall pills at rest.
    val SideCorner = Height / 2

    val SideIconSize = 32.dp
    val PlayIconSize = 40.dp

    /**
     * Drives a pressed button's neighbors. Softer than the pressed button's
     * own spring, so they lag it: the growing button squeezes the gap (and
     * blobs into them) before they're shoved clear. Bouncy, so they overshoot
     * a little when shoved, and again when they come back on release.
     */
    val ShoveStiffness = 60f
    const val ShoveDamping = 0.45f

    /**
     * How far the group reaches to blob while the side buttons travel, at the
     * midpoint of the trip. Like the toolbar's FAB, they bridge to the play
     * button on the way in and pinch off on the way out.
     */
    val TravelMergeRadius = 60.dp

    /**
     * The fraction of the collapse spent sliding before the side buttons
     * start shrinking, so they're still full-size when they blob into the
     * play button. Same as the toolbar's FAB.
     */
    const val ShrinkDelay = 0.35f

    /**
     * The fraction of the collapse over which the side icons fade out: gone
     * before the containers start blobbing into the play button. Expanding,
     * they fade in only once the containers have pinched off.
     */
    const val IconFadeEnd = 0.2f

    /** How strongly the container colors tint the glass, as in the floating toolbar. */
    const val TintAlpha = 0.75f

    /** The GlassScope default, its bevel and extrusion sized for the buttons' [Height]: 20dp and 6dp, as tuned. */
    val Appearance = GlassAppearance().sizedFor(Height)


    /**
     * The FAB menu's primary set: primaryContainer side buttons, and a play
     * button that's primaryContainer while paused and deepens to primary
     * while playing, like the FAB turning into the close button.
     */
    @Composable
    fun colors(
        sideContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
        sideContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
        pausedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
        pausedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
        playingContainerColor: Color = MaterialTheme.colorScheme.primary,
        playingContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    ) = GlassMediaControlsColors(
        sideContainerColor,
        sideContentColor,
        pausedContainerColor,
        pausedContentColor,
        playingContainerColor,
        playingContentColor,
    )
}

/** Container colors tint the glass; content colors go to the icons on top. */
@Immutable
data class GlassMediaControlsColors(
    val sideContainerColor: Color,
    val sideContentColor: Color,
    val pausedContainerColor: Color,
    val pausedContentColor: Color,
    val playingContainerColor: Color,
    val playingContentColor: Color,
)
