package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.sizedFor
import androidx.compose.runtime.getValue

/**
 * Container colors tint the glass; content colors go on top. The trailing
 * button changes to its checked pair while checked. A transparent container
 * leaves the glass clear.
 */
@Immutable
data class GlassSplitButtonColors(
    val leadingContainerColor: Color,
    val leadingContentColor: Color,
    val trailingContainerColor: Color,
    val trailingContentColor: Color,
    val checkedTrailingContainerColor: Color,
    val checkedTrailingContentColor: Color,
)

object GlassSplitButtonDefaults {
    /**
     * Twice M3's 2dp (`BetweenSpace`): still tight enough to read as one
     * split control, wide enough that the seam reads as a gap in the glass
     * rather than a crease.
     */
    val Gap = 4.dp

    /**
     * The other side's spring. Calmer than the media controls' and FAB
     * menu's (60 / 0.45): it still lags the press a little, so the seam
     * squeezes before it gives way, but it doesn't bounce back past its size.
     */
    val ShoveStiffness = 150f
    const val ShoveDamping = 0.9f

    /**
     * The split button's springs come from M3's standard motion scheme, not
     * the expressive one the theme uses: same timing, almost no overshoot.
     * It's a settled control that stays split, so it shouldn't wobble.
     */
    val MotionScheme: androidx.compose.material3.MotionScheme = androidx.compose.material3.MotionScheme.standard()

    /** How the trailing side's corners, tint and icon move into and out of checked. */
    const val CheckedDamping = 0.9f

    const val TintAlpha = 0.75f

    /**
     * How strongly the content color lays over the trailing container while
     * checked, like an M3 state layer. That's what the docs' selected
     * variants show: filled gets lighter, elevated and outlined a little
     * darker.
     */
    const val CheckedStateLayerAlpha = 0.12f

    /**
     * Gentler than the other components' glass. The default 20dp bevel was
     * tuned on the 96dp media buttons; on a 56dp button it eats much of the
     * shape and creases hard at the 4dp inner corners. This keeps about the
     * media controls' bevel-to-height ratio, with a lower, softer extrusion
     * and less aberration.
     */
    val Appearance = GlassAppearance(
        bevelWidth = 12.dp,
        extrusion = 4.dp,
        strength = 80f,
        aberration = 16f,
        blurRadius = 2.dp,
    )

    /**
     * [Appearance] with the bevel and extrusion sized for [size]'s height
     * ([sizedFor]): cut down below Medium, where 12dp would be nearly a third
     * of a Small button and wider than its 6dp inner corners, creasing into
     * hard lines; grown above it, where 12dp looks flat on a 96dp button.
     */
    fun appearance(size: GlassButtonSize): GlassAppearance = Appearance.sizedFor(size.height)

    /** Barely any overshoot either way. */
    fun checkedSpec(stiffness: Float = Spring.StiffnessMediumLow) = spring(
        dampingRatio = CheckedDamping,
        stiffness = stiffness,
        visibilityThreshold = 0.0001f,
    )

    /** M3's leading padding for a label (and optional icon). */
    fun leadingContentPadding(size: GlassButtonSize) =
        PaddingValues(start = size.leadingStartPadding, end = size.leadingEndPadding)

    /** How far the leading side reaches to blob into the trailing one, fully collapsed. See [GlassSplitButton]'s `collapse`. */
    val CollapseMergeRadius = 12.dp

    /** M3's trailing padding around its icon. */
    fun trailingContentPadding(size: GlassButtonSize) = PaddingValues(horizontal = size.trailingPadding)

    /** M3's chevron in its icon box, for [GlassSplitButton]'s trailing side. */
    fun chevron(size: GlassButtonSize): @Composable RowScope.(progress: () -> Float) -> Unit = { progress ->
        Box(Modifier.size(size.trailingIconSize), contentAlignment = Alignment.Center) {
            ChevronIcon(progress)
        }
    }

    /** M3's button label styles by size. */
    @Composable
    fun labelStyle(size: GlassButtonSize): TextStyle = with(MaterialTheme.typography) {
        when (size) {
            GlassButtonSize.ExtraSmall, GlassButtonSize.Small -> labelLarge
            GlassButtonSize.Medium -> titleMedium
            GlassButtonSize.Large -> headlineSmall
            GlassButtonSize.ExtraLarge -> headlineLarge
        }
    }

    /** M3's chevron: down, turning 180° to point up while checked. */
    val ChevronIcon: @Composable (progress: () -> Float) -> Unit = { progress ->
        Icon(
            GlassIcons.KeyboardArrowDown,
            contentDescription = null,
            modifier = Modifier.graphicsLayer { rotationZ = 180f * progress() },
        )
    }

    private fun checked(container: Color, content: Color) =
        content.copy(alpha = CheckedStateLayerAlpha).compositeOver(container)

    // M3's four styles. Each checked trailing container is its container with
    // the content color laid over it.

    /**
     * The rest of the components' rule: one primary family, primaryContainer
     * pieces at rest and primary for the active one. Here the checked
     * trailing side deepens to primary, like the play button starting or the
     * FAB becoming the close button.
     */
    @Composable
    fun primaryColors() = with(MaterialTheme.colorScheme) {
        GlassSplitButtonColors(
            leadingContainerColor = primaryContainer,
            leadingContentColor = onPrimaryContainer,
            trailingContainerColor = primaryContainer,
            trailingContentColor = onPrimaryContainer,
            checkedTrailingContainerColor = primary,
            checkedTrailingContentColor = onPrimary,
        )
    }

    /** Elevated: a light surface with primary content. The closest to the frosted Google Photos look. */
    @Composable
    fun elevatedColors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor: Color = MaterialTheme.colorScheme.primary,
        checkedContainerColor: Color = checked(containerColor, contentColor),
        checkedContentColor: Color = contentColor,
    ) = GlassSplitButtonColors(containerColor, contentColor, containerColor, contentColor, checkedContainerColor, checkedContentColor)

    /** Filled: high emphasis, primary. */
    @Composable
    fun filledColors(
        containerColor: Color = MaterialTheme.colorScheme.primary,
        contentColor: Color = MaterialTheme.colorScheme.onPrimary,
        checkedContainerColor: Color = checked(containerColor, contentColor),
        checkedContentColor: Color = contentColor,
    ) = GlassSplitButtonColors(containerColor, contentColor, containerColor, contentColor, checkedContainerColor, checkedContentColor)

    /** Tonal: medium emphasis, secondary container. */
    @Composable
    fun tonalColors(
        containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
        checkedContainerColor: Color = checked(containerColor, contentColor),
        checkedContentColor: Color = contentColor,
    ) = GlassSplitButtonColors(containerColor, contentColor, containerColor, contentColor, checkedContainerColor, checkedContentColor)

    /** Outlined: clear glass with an outline. Pair with [outlinedBorder]. */
    @Composable
    fun outlinedColors(
        contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor: Color = checked(Color.Transparent, contentColor),
        checkedContentColor: Color = contentColor,
    ) = GlassSplitButtonColors(Color.Transparent, contentColor, Color.Transparent, contentColor, checkedContainerColor, checkedContentColor)

    @Composable
    fun outlinedBorder() = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
}
