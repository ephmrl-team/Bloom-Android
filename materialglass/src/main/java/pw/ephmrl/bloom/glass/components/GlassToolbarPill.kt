package pw.ephmrl.bloom.glass.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onPlaced
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.GlassGroup
import pw.ephmrl.bloom.glass.glass.GlassScope

/** The toolbar's pill: plain glass that doesn't react to presses. Its buttons do. */
@Composable
internal fun GlassScope.GlassToolbarPill(
    colors: FloatingToolbarColors,
    tintAlpha: Float,
    group: GlassGroup,
    appearance: GlassAppearance,
    content: @Composable RowScope.() -> Unit,
) {
    val d = GlassFloatingToolbarDefaults
    val selection = remember { ToolbarSelection() }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(selection) {
        // Wherever the selected item is, the pill goes: snapped there the
        // first time, sliding after that.
        snapshotFlow { selection.target }.filterNotNull().collect { target ->
            if (!selection.shown) {
                selection.left.snapTo(target.left)
                selection.right.snapTo(target.right)
                selection.shown = true
                return@collect
            }
            val rightward = selection.rightward
            launch {
                selection.left.animateTo(
                    target.left,
                    if (rightward) d.SelectionTrailingSpec else d.SelectionLeadingSpec,
                )
            }
            launch {
                selection.right.animateTo(
                    target.right,
                    if (rightward) d.SelectionLeadingSpec else d.SelectionTrailingSpec,
                )
            }
        }
    }
    Box(
        modifier = Modifier
            .glass(
                cornerRadius = d.PillHeight / 2,
                tint = colors.toolbarContainerColor.copy(alpha = tintAlpha),
                group = group,
                appearance = appearance,
            )
            // After .glass so it's recorded with the content the glass
            // overlay draws, keeping the buttons inside the pill when a FAB
            // press narrows it.
            .graphicsLayer {
                shape = RoundedCornerShape(d.PillHeight / 2)
                clip = true
            },
        contentAlignment = Alignment.Center,
    ) {
        // There's no Surface, so nothing else provides a content color.
        CompositionLocalProvider(
            LocalContentColor provides colors.toolbarContentColor,
            LocalToolbarSelection provides selection,
        ) {
            // Measured unbounded and centered: when a FAB press narrows the
            // pill, the buttons shift over a little instead of getting
            // squashed.
            Row(
                modifier = Modifier
                    .wrapContentWidth(Alignment.CenterHorizontally, unbounded = true)
                    .padding(horizontal = d.PillContentPadding)
                    .onPlaced { selection.rowCoordinates = it }
                    // Same space as the items' bounds: after the padding.
                    .pointerInput(selection) { sweepSelect(selection, haptics) }
                    // The selection pill: solid, not glass, behind the items.
                    .drawBehind {
                        val target = selection.target
                        if (!selection.shown || target == null) return@drawBehind
                        val left = selection.left.value
                        val width = selection.right.value - left
                        if (width <= 0f) return@drawBehind
                        drawRoundRect(
                            color = selection.color,
                            topLeft = Offset(left, target.top),
                            size = Size(width, target.height),
                            cornerRadius = CornerRadius(target.height / 2),
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}
