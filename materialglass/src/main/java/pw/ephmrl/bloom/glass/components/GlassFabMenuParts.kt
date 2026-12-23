package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.GlassCorners
import pw.ephmrl.bloom.glass.glass.GlassGroup
import pw.ephmrl.bloom.glass.glass.GlassScope
import kotlin.math.round
import androidx.compose.runtime.getValue

/**
 * A press that starts on [start] and can sweep across the stack. Whichever
 * item is under the finger is pressed (through its interaction source, so it
 * gets the same grow, squish and shove as a tap); moving onto another item
 * cancels the old press and starts a new one, with a haptic tick. Releasing
 * clicks the item under the finger, if any. The item the gesture started on
 * keeps receiving its pointer events wherever the finger goes, so it tracks
 * the whole sweep.
 */
internal suspend fun PointerInputScope.sweepPress(
    start: GlassFabMenuItemSlot,
    state: GlassFabMenuState,
    haptics: HapticFeedback,
) {
    val gapPx = GlassFabMenuDefaults.ItemGap.toPx()
    awaitEachGesture {
        val down = awaitFirstDown()
        val startIndex = start.index
        if (startIndex !in 0 until state.itemCount || !start.enabled) return@awaitEachGesture
        down.consume()

        var active = startIndex
        var press = PressInteraction.Press(down.position)
        start.interactionSource.tryEmit(press)

        fun release(click: Boolean) {
            val slot = state.slots.getOrNull(active) ?: return
            if (click) {
                slot.interactionSource.tryEmit(PressInteraction.Release(press))
                if (slot.enabled) slot.onClick()
            } else {
                slot.interactionSource.tryEmit(PressInteraction.Cancel(press))
            }
        }

        try {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null) {
                    release(click = false)
                    break
                }
                if (!change.pressed) {
                    if (active >= 0) release(click = true)
                    break
                }
                change.consume()

                // This node's local position, moved into the menu's space by
                // where the starting item currently sits.
                val position = state.itemBounds[startIndex].topLeft + change.position
                val hit = state.itemAt(position, active, gapPx)
                if (hit != active) {
                    if (active >= 0) release(click = false)
                    active = hit
                    val slot = state.slots.getOrNull(hit)
                    if (slot != null) {
                        press = PressInteraction.Press(position - state.itemBounds[hit].topLeft)
                        slot.interactionSource.tryEmit(press)
                        haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    }
                }
            }
        } catch (e: Throwable) {
            // E.g. the pointer input was reset mid-sweep: don't leave an item pressed.
            if (active >= 0) release(click = false)
            throw e
        }
    }
}

/**
 * The FAB that turns into the close button. Its layout size stays the FAB
 * slot; the glass inside shrinks to the 56dp circle anchored top-end, deepens
 * its tint, and turns its icon. Pressed, it works like an item: squishes
 * toward [PressShape]'s corner and scales up a little, upward and toward the
 * leading edge, taking the room from the bottom item while open.
 * Pressing the bottom item squishes it.
 */
@Composable
internal fun GlassScope.GlassToggleFab(
    expanded: Boolean,
    onClick: () -> Unit,
    progress: Animatable<Float, *>,
    press: Animatable<Float, *>,
    shove: Animatable<Float, *>,
    heightDelta: Density.() -> Float,
    fabSize: GlassFabSize,
    colors: GlassFabMenuColors,
    tintAlpha: Float,
    group: GlassGroup,
    appearance: GlassAppearance,
    icon: @Composable (progress: () -> Float) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    PressSpring(
        interactionSource = interactionSource,
        press = press,
        spatialSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        shove = shove,
        shoveSpec = spring(GlassFabMenuDefaults.ShoveDamping, GlassFabMenuDefaults.ShoveStiffness),
    )
    val squish by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )

    val p = progress.value
    val pc = p.coerceIn(0f, 1f)
    // Unclamped: the opening bounce carries the corner (and size) a little
    // past the circle and back. The shader clamps radii to a stadium.
    val restCorner = lerp(fabSize.corner, GlassFabMenuDefaults.CloseButtonCorner, p)
    val pressedCorner = PressShape.corner(lerp(fabSize.containerSize, GlassFabMenuDefaults.CloseButtonSize, pc))
    val corner = lerp(restCorner, pressedCorner, squish)
    val tint = lerp(colors.fabContainerColor, colors.closeContainerColor, pc).copy(alpha = tintAlpha)
    val contentColor = lerp(colors.fabContentColor, colors.closeContentColor, pc)

    Box(
        modifier = Modifier
            .layout { measurable, constraints ->
                val slot = fabSize.containerSize.roundToPx()
                val size = lerp(fabSize.containerSize.toPx(), GlassFabMenuDefaults.CloseButtonSize.toPx(), progress.value)
                    .coerceAtLeast(0f)
                // Taller when pressed, shorter when the bottom item's press
                // squishes it; wider toward the leading edge when pressed.
                // Its bottom and trailing edges stay put.
                val delta = heightDelta()
                val w = size * PressShape.scale(press.value)
                // Rounds edges, not sizes, so the fixed bottom and trailing
                // edges never wobble a pixel as the other two move.
                val top = round(-delta).toInt()
                val bottom = round(size).toInt()
                val left = round(slot - w).toInt()
                val placeable = measurable.measure(
                    Constraints.fixed(slot - left, (bottom - top).coerceAtLeast(0)),
                )
                layout(slot, slot) {
                    // Anchored top-end.
                    placeable.placeRelative(x = left, y = top)
                }
            }
            .glass(
                corners = GlassCorners(corner),
                tint = tint,
                group = group,
                appearance = appearance,
            )
            .semantics {
                contentDescription = "Toggle menu"
                stateDescription = if (expanded) "Expanded" else "Collapsed"
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Box(
                Modifier.layout { measurable, _ ->
                    val s = lerp(fabSize.iconSize, GlassFabMenuDefaults.CloseIconSize, progress.value.coerceIn(0f, 1f))
                        .roundToPx()
                    val placeable = measurable.measure(Constraints.fixed(s, s))
                    layout(s, s) { placeable.place(0, 0) }
                },
            ) {
                icon { progress.value }
            }
        }
    }
}
