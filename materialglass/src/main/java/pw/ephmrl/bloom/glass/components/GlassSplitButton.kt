package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.GlassCorners
import pw.ephmrl.bloom.glass.glass.GlassGroup
import pw.ephmrl.bloom.glass.glass.GlassScope
import kotlin.math.round
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue



/**
 * A liquid-glass M3 Expressive split button: a leading action and a trailing
 * toggle, two glass shapes a [gap] apart in one [GlassGroup], fully round on
 * the outside with small inner corners.
 *
 * - **Press** either side and it squishes into [PressShape]'s pressed corner
 *   for the size and scales up by [PressShape.Scale], taking the room from
 *   the other side on a softer, lagging spring. Both sides are the same
 *   height, so they grow equally tall. The growth runs ahead of the other
 *   side giving way, so it squeezes the seam, which opens back up as the
 *   other side catches up. The sides never merge.
 * - **Checked**, the trailing side's inner corners round off fully (a
 *   circle around M3's chevron, a pill around a label), its tint changes to
 *   the checked pair, and its content gets the progress to turn an icon.
 *
 * It's a permanent split, not a transition, so it moves calmly: M3's
 * standard springs and a reactor spring that doesn't bounce.
 *
 * The trailing side is a slot: M3's chevron by default, or a label that
 * carries the selected state (Google Photos' month pill), with an icon-only
 * leading side.
 *
 * Its size is the two sides' at rest; presses trade width between them, so
 * the total stays put.
 *
 * [collapse] folds it into its trailing side alone, as a [GlassIconButton]
 * of [GlassIconButtonWidth.Wide]: the leading side shrinks into the seam and
 * blobs into the trailing side as it goes, the gap closes, and the trailing
 * side rounds off and settles at the icon button's width. The trailing end
 * edge stays put. 0 is the split button, 1 the icon button; the trailing
 * content is the caller's to resize.
 */
@Composable
fun GlassScope.GlassSplitButton(
    onLeadingClick: () -> Unit,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    size: GlassButtonSize = GlassButtonSize.Medium,
    colors: GlassSplitButtonColors = GlassSplitButtonDefaults.primaryColors(),
    border: BorderStroke? = null,
    appearance: GlassAppearance = GlassSplitButtonDefaults.appearance(size),
    gap: Dp = GlassSplitButtonDefaults.Gap,
    tintAlpha: Float = GlassSplitButtonDefaults.TintAlpha,
    checkedStiffness: Float = Spring.StiffnessMediumLow,
    leadingContentPadding: PaddingValues = GlassSplitButtonDefaults.leadingContentPadding(size),
    trailingContentPadding: PaddingValues = GlassSplitButtonDefaults.trailingContentPadding(size),
    trailingContentDescription: String? = "More options",
    trailingStateDescription: (checked: Boolean) -> String = { if (it) "Expanded" else "Collapsed" },
    trailingContent: @Composable RowScope.(progress: () -> Float) -> Unit = GlassSplitButtonDefaults.chevron(size),
    collapse: () -> Float = { 0f },
    leadingContent: @Composable RowScope.() -> Unit,
) {
    val group = remember { GlassGroup(mergeRadius = 0.dp) }
    val state = remember { GlassSplitButtonState() }

    LaunchedEffect(checked) {
        state.checked.animateTo(if (checked) 1f else 0f, GlassSplitButtonDefaults.checkedSpec(checkedStiffness))
    }

    val gapPx = with(LocalDensity.current) { gap.toPx() }
    val full = size.height / 2
    val c = state.checked.value
    val cc = c.coerceIn(0f, 1f)
    val trailingTint = lerp(colors.trailingContainerColor, colors.checkedTrailingContainerColor, cc)
    val trailingContent = lerp(colors.trailingContentColor, colors.checkedTrailingContentColor, cc)
    // Unclamped: the bounce carries the corners a little past round and
    // back. The shader clamps radii to a stadium.
    val k = collapse().coerceIn(0f, 1f)
    val trailingInner = lerp(lerp(size.innerCorner, full, c), full, k)
    val collapsedWidthPx = with(LocalDensity.current) { size.iconButtonWidth(GlassIconButtonWidth.Wide).toPx() }

    Layout(
        modifier = modifier,
        content = {
            SplitSide(
                press = state.leadingPress,
                shove = state.leadingShove,
                widthDelta = { state.trade().sizes[0] },
                size = size,
                restCorners = GlassCorners(topStart = full, topEnd = size.innerCorner, bottomEnd = size.innerCorner, bottomStart = full),
                tint = colors.leadingContainerColor.withTint(tintAlpha),
                contentColor = colors.leadingContentColor,
                border = border,
                // Reaches for the trailing side as it shrinks away, so it
                // blobs into it instead of just vanishing beside it.
                mergeRadius = GlassSplitButtonDefaults.CollapseMergeRadius * k,
                group = group,
                appearance = appearance,
                onClick = onLeadingClick,
                enabled = k < 0.5f,
                glassScale = 1f - k,
                contentModifier = Modifier
                    .graphicsLayer {
                        alpha = (1f - k * 2f).coerceIn(0f, 1f)
                        scaleX = 1f - k
                        scaleY = 1f - k
                    }
                    .padding(leadingContentPadding),
                horizontalArrangement = Arrangement.spacedBy(size.iconLabelSpacing),
                content = leadingContent,
            )
            SplitSide(
                press = state.trailingPress,
                shove = state.trailingShove,
                widthDelta = { state.trade().sizes[1] },
                size = size,
                restCorners = GlassCorners(topStart = trailingInner, topEnd = full, bottomEnd = full, bottomStart = trailingInner),
                tint = trailingTint.withTint(tintAlpha),
                contentColor = trailingContent,
                border = border,
                mergeRadius = 0.dp,
                group = group,
                appearance = appearance,
                onClick = { onCheckedChange(!checked) },
                collapsedWidth = collapsedWidthPx,
                collapse = k,
                contentModifier = Modifier
                    .padding(trailingContentPadding)
                    .semantics {
                        trailingContentDescription?.let { contentDescription = it }
                        stateDescription = trailingStateDescription(checked)
                    },
                horizontalArrangement = Arrangement.spacedBy(size.iconLabelSpacing, Alignment.CenterHorizontally),
            ) {
                trailingContent { state.checked.value }
            }
        },
    ) { measurables, _ ->
        // The sides size themselves (content plus press delta), so a label
        // that animates its width carries the glass with it.
        val leading = measurables[0].measure(Constraints())
        val trailing = measurables[1].measure(Constraints())
        val trade = state.trade()
        val leadingRest = leading.width - trade.sizes[0]
        val trailingRest = trailing.width - trade.sizes[1]
        state.restWidths[0] = leadingRest
        state.restWidths[1] = trailingRest
        // Collapsing, the leading side's slot and the gap close up; the
        // leading side slides out past the start with its slot's end.
        val leadingSlot = leading.width * (1f - k)
        val gapSlot = gapPx * (1f - k)
        val restWidth = leadingRest * (1f - k) + gapSlot + trailingRest
        val height = size.height.toPx()
        val centerY = height / 2f
        layout(restWidth.roundToInt(), height.roundToInt()) {
            // About the row's center line. The leading start edge and the
            // trailing end edge stay put; presses move the seam.
            leading.placeRelative(round(leadingSlot - leading.width).toInt(), round(centerY - leading.height / 2f).toInt())
            val trailingX = leadingSlot + gapSlot + trade.gaps[0]
            trailing.placeRelative(round(trailingX).toInt(), round(centerY - trailing.height / 2f).toInt())
        }
    }
}
