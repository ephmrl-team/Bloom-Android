package pw.ephmrl.bloom.glass.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import pw.ephmrl.bloom.glass.glass.GlassAppearance

/**
 * Container colors tint the glass; content colors go on top. A checked
 * button changes to its checked pair. A transparent container leaves the
 * glass clear.
 */
@Immutable
data class GlassButtonGroupColors(
    val containerColor: Color,
    val contentColor: Color,
    val checkedContainerColor: Color,
    val checkedContentColor: Color,
)

/**
 * The group looks like the split button, which is what M3's connected button
 * group is next to: the same sizes ([GlassButtonSize]), seam, glass,
 * tint and color family.
 */
object GlassButtonGroupDefaults {
    /** The split button's seam. */
    val Gap = GlassSplitButtonDefaults.Gap

    const val TintAlpha = GlassSplitButtonDefaults.TintAlpha

    /** The split button's glass, tuned for these heights. */
    val Appearance: GlassAppearance = GlassSplitButtonDefaults.Appearance

    /** The split button's glass for [size]. */
    fun appearance(size: GlassButtonSize): GlassAppearance = GlassSplitButtonDefaults.appearance(size)

    /** The split button's leading padding, on both sides of each label. */
    fun contentPadding(size: GlassButtonSize) = PaddingValues(horizontal = size.leadingStartPadding)

    /**
     * The rest of the components' rule: primaryContainer at rest, primary for
     * the selected one, like the split button's checked side.
     */
    @Composable
    fun primaryColors() = with(MaterialTheme.colorScheme) {
        GlassButtonGroupColors(
            containerColor = primaryContainer,
            contentColor = onPrimaryContainer,
            checkedContainerColor = primary,
            checkedContentColor = onPrimary,
        )
    }
}
