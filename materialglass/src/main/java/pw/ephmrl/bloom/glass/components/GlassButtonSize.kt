package pw.ephmrl.bloom.glass.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue

/**
 * The glass buttons' sizes, shared by the split button, button group and
 * icon button. M3 Expressive's split button sizes (`SplitButton{XSmall…XLarge}Tokens` in
 * material3 1.5.0-alpha27), except [innerCorner]: about double M3's (Medium
 * 8dp instead of 4dp), softer and more playful at the seam, and kinder to the
 * glass bevel.
 *
 * The press is [PressShape]'s, which started here: M3 presses only the inner
 * corners (4dp → 12dp at Medium); the glass press squishes the whole piece
 * to one even rounded rect, the same direction for the inner corners.
 */
enum class GlassButtonSize(
    val height: Dp,
    val leadingStartPadding: Dp,
    val leadingEndPadding: Dp,
    val trailingPadding: Dp,
    val leadingIconSize: Dp,
    val trailingIconSize: Dp,
    val iconLabelSpacing: Dp,
    val innerCorner: Dp,
) {
    ExtraSmall(32.dp, 12.dp, 10.dp, 13.dp, 20.dp, 22.dp, 4.dp, 6.dp),
    Small(40.dp, 16.dp, 12.dp, 13.dp, 20.dp, 22.dp, 8.dp, 6.dp),
    Medium(56.dp, 24.dp, 24.dp, 15.dp, 24.dp, 26.dp, 8.dp, 8.dp),
    Large(96.dp, 48.dp, 48.dp, 29.dp, 32.dp, 38.dp, 12.dp, 12.dp),
    ExtraLarge(136.dp, 64.dp, 64.dp, 43.dp, 40.dp, 50.dp, 16.dp, 16.dp),
}
