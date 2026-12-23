package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.lerp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.GlassCorners
import pw.ephmrl.bloom.glass.glass.GlassGroup
import pw.ephmrl.bloom.glass.glass.GlassScope
import androidx.compose.runtime.getValue

@Composable
internal fun GlassScope.GlassGroupButton(
    index: Int,
    count: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    size: GlassButtonSize,
    role: Role,
    colors: GlassButtonGroupColors,
    tintAlpha: Float,
    checkedStiffness: Float,
    appearance: GlassAppearance,
    group: GlassGroup,
    press: Animatable<Float, *>,
    spatialSpec: AnimationSpec<Float>,
    contentPadding: PaddingValues,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    PressSpring(interactionSource, press, spatialSpec)
    val squish by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )

    // 0 = unchecked, 1 = checked, on the split button's checked spring.
    val checkedProgress = remember { Animatable(if (checked) 1f else 0f) }
    LaunchedEffect(checked) {
        checkedProgress.animateTo(if (checked) 1f else 0f, GlassSplitButtonDefaults.checkedSpec(checkedStiffness))
    }
    val c = checkedProgress.value
    val cc = c.coerceIn(0f, 1f)

    // Fully round on the group's outside; the inner corners round off while
    // checked. Unclamped, so the bounce carries them a little past round and
    // back (the shader clamps radii to a stadium).
    val full = size.height / 2
    val inner = lerp(size.innerCorner, full, c)
    val leading = index == 0
    val trailing = index == count - 1
    val restCorners = GlassCorners(
        topStart = if (leading) full else inner,
        topEnd = if (trailing) full else inner,
        bottomEnd = if (trailing) full else inner,
        bottomStart = if (leading) full else inner,
    )
    val corners = restCorners.lerpTo(GlassCorners(PressShape.corner(size.height)), squish)
    val tint = lerp(colors.containerColor, colors.checkedContainerColor, cc).withTint(tintAlpha)
    val contentColor = lerp(colors.contentColor, colors.checkedContentColor, cc)

    Box(
        modifier = Modifier
            .glass(
                corners = corners,
                tint = tint,
                group = group,
                appearance = appearance,
            )
            // No ripple: the glass's own press response (shape morph,
            // growth) is the indication.
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                role = role,
                onValueChange = onCheckedChange,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Always measured at its natural width and centered, so a squeezed
        // button's content spills evenly past both edges instead of being
        // crushed against one side.
        Row(
            modifier = Modifier
                .wrapContentWidth(unbounded = true)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(size.iconLabelSpacing, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // No Surface sits under the content (the glass draws separately),
            // so provide the content color and text style ourselves.
            CompositionLocalProvider(
                LocalContentColor provides contentColor,
                LocalTextStyle provides GlassSplitButtonDefaults.labelStyle(size),
            ) {
                content()
            }
        }
    }
}
