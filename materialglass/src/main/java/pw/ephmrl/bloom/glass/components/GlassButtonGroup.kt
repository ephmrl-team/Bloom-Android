package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.GlassGroup
import pw.ephmrl.bloom.glass.glass.GlassScope
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue

/**
 * Glass remake of M3 Expressive's connected button group, styled like the
 * split button: a row of toggle buttons a [gap] apart in one [GlassGroup],
 * fully round on the group's outside with the size's small inner corners
 * between buttons.
 *
 * - **Checked**, a button's inner corners round off fully (a pill), and its
 *   tint and content change to the checked pair, on the split button's
 *   checked spring.
 * - **Press** a button and it presses like every glass piece ([PressShape]):
 *   it squishes into one even rounded rect and scales up a little, taking
 *   the room from its neighbors, so the group's width never changes.
 *
 * Selection works like M3: each button is a toggle, and the caller decides
 * whether it's single-select (pass [Role.RadioButton] and check exactly one)
 * or multi-select.
 *
 * Without a fixed width the buttons take their content width. With one (e.g.
 * `fillMaxWidth`), they share it equally.
 *
 * @param checked one entry per button.
 * @param item the content of the button at `index`, usually a label, maybe
 * with an icon.
 */
@Composable
fun GlassScope.GlassButtonGroup(
    checked: List<Boolean>,
    onCheckedChange: (index: Int, checked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    size: GlassButtonSize = GlassButtonSize.Medium,
    role: Role = Role.Checkbox,
    colors: GlassButtonGroupColors = GlassButtonGroupDefaults.primaryColors(),
    appearance: GlassAppearance = GlassButtonGroupDefaults.appearance(size),
    gap: Dp = GlassButtonGroupDefaults.Gap,
    tintAlpha: Float = GlassButtonGroupDefaults.TintAlpha,
    checkedStiffness: Float = Spring.StiffnessMediumLow,
    contentPadding: PaddingValues = GlassButtonGroupDefaults.contentPadding(size),
    item: @Composable RowScope.(index: Int) -> Unit,
) {
    val count = checked.size
    // The growth on the slow spring, the corners on the fast one, so the
    // shape leads and it reads as a squish.
    val spatialSpec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val group = remember { GlassGroup(mergeRadius = 0.dp) }

    // 0 = at rest, 1 = fully pressed. Read only during measure, so a press
    // re-lays out the row without recomposing it.
    val presses = remember(count) { List(count) { Animatable(0f) } }

    Layout(
        modifier = modifier,
        content = {
            for (index in 0 until count) {
                GlassGroupButton(
                    index = index,
                    count = count,
                    checked = checked[index],
                    onCheckedChange = { onCheckedChange(index, it) },
                    size = size,
                    role = role,
                    colors = colors,
                    tintAlpha = tintAlpha,
                    checkedStiffness = checkedStiffness,
                    appearance = appearance,
                    group = group,
                    press = presses[index],
                    spatialSpec = spatialSpec,
                    contentPadding = contentPadding,
                    content = { item(index) },
                )
            }
        },
    ) { measurables, constraints ->
        val spacingPx = gap.roundToPx()
        val totalSpacing = spacingPx * (count - 1).coerceAtLeast(0)
        val height = size.height.roundToPx()
        val intrinsic = IntArray(count) { measurables[it].maxIntrinsicWidth(height) }

        // A fixed group width wider than the content is shared equally.
        val fillWidth = constraints.minWidth - totalSpacing
        val base = if (count > 0 && fillWidth > intrinsic.sum()) {
            IntArray(count) { maxOf(fillWidth / count, intrinsic[it]) }
        } else {
            intrinsic
        }

        // Each pressed button grows by PressShape's scale of its width and
        // takes that from its neighbors (split between two), so the group's
        // width never changes. Undershoot below 0 is ignored.
        val widths = base.copyOf()
        if (count > 1) {
            for (i in 0 until count) {
                val t = presses[i].value.coerceAtLeast(0f)
                if (t == 0f) continue
                val prev = i - 1
                val next = i + 1
                when (i) {
                    0, count - 1 -> {
                        val neighbor = if (i == 0) next else prev
                        val growth = (t * PressShape.growth(base[i].toFloat())).roundToInt()
                        widths[neighbor] -= growth
                        widths[i] += growth
                    }
                    else -> {
                        val growth = (t * PressShape.growth(base[i].toFloat()) / 2f).roundToInt()
                        widths[prev] -= growth
                        widths[next] -= growth
                        widths[i] += growth * 2
                    }
                }
            }
        }

        // Taller by the same factor, about the row's center line. Neighbors
        // only get narrower, never shorter.
        val tops = IntArray(count)
        val placeables = measurables.mapIndexed { i, measurable ->
            val w = widths[i].coerceAtLeast(0)
            val h = height * PressShape.scale(presses[i].value)
            tops[i] = ((height - h) / 2f).roundToInt()
            val bottom = ((height + h) / 2f).roundToInt()
            measurable.measure(Constraints.fixed(w, bottom - tops[i]))
        }
        val width = (placeables.sumOf { it.width } + totalSpacing)
            .coerceIn(constraints.minWidth, constraints.maxWidth)
        layout(width, height) {
            var x = 0
            placeables.forEachIndexed { i, placeable ->
                placeable.placeRelative(x, tops[i])
                x += placeable.width + spacingPx
            }
        }
    }
}
