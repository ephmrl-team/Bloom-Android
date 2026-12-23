package pw.ephmrl.bloom.glass.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.GlassGroup
import pw.ephmrl.bloom.glass.glass.GlassScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue



/**
 * Makes this content open [state]'s radial menu on a long press, keyed by
 * [key] (which the menu's `lifted` content gets back). The same press then
 * drives the menu: slide toward an item to select it, lift to run it, or
 * lift anywhere else to close. Until the long press, touches pass through,
 * so a scrolling parent still scrolls.
 */
@Composable
fun Modifier.glassRadialMenuSource(state: GlassRadialMenuState, key: Any): Modifier {
    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return this
        .onGloballyPositioned { coordinates[0] = it }
        .pointerInput(state, key) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val longPress = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                if (state.isOpen) return@awaitEachGesture
                val source = coordinates[0]?.takeIf { it.isAttached } ?: return@awaitEachGesture
                val container = state.containerCoordinates?.takeIf { it.isAttached } ?: return@awaitEachGesture
                state.open(
                    key = key,
                    bounds = container.localBoundingBoxOf(source, clipBounds = false),
                    anchor = container.localPositionOf(source, longPress.position),
                )
                longPress.consume()
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == longPress.id }
                        if (change == null) {
                            state.dismiss()
                            break
                        }
                        change.consume()
                        if (!change.pressed) {
                            state.release()
                            break
                        }
                        if (source.isAttached) state.moveTo(container.localPositionOf(source, change.position))
                    }
                } catch (e: CancellationException) {
                    state.dismiss()
                    throw e
                }
            }
        }
}

/**
 * A liquid-glass radial menu, like Pinterest's long-press menu. A long press
 * on a [glassRadialMenuSource] lifts it ([lifted] redraws it above a scrim,
 * growing a little) and drops a faint glass lens under the finger, and the
 * [items] bead out of the lens and fan out around it, bridged to it while
 * they travel, as in the FAB menu. Moving the finger close enough to an
 * item selects it: it grows, squares off and fills with the selected color. Lifting runs it; lifting anywhere else just closes.
 * Closing, every item shrinks away right where it is, the selected one
 * from its selected size, and the lens with them, while the scrim lifts
 * and the content settles back.
 *
 * Place it over the content it lifts from, filling the same space as the
 * [GlassScope]'s content: it draws the scrim and the lifted copy there, in
 * its own coordinates.
 */
@Composable
fun GlassScope.GlassRadialMenu(
    state: GlassRadialMenuState,
    items: List<GlassRadialMenuItem>,
    modifier: Modifier = Modifier,
    colors: GlassRadialMenuColors = GlassRadialMenuDefaults.colors(),
    appearance: GlassAppearance = GlassRadialMenuDefaults.Appearance,
    tintAlpha: Float = GlassRadialMenuDefaults.TintAlpha,
    lifted: @Composable (key: Any) -> Unit,
) {
    val d = GlassRadialMenuDefaults
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val topInset = WindowInsets.statusBars.getTop(density)
    val currentItems by rememberUpdatedState(items)
    SideEffect {
        state.haptics = haptics
        state.itemCount = items.size.coerceAtMost(RadialMaxItems)
        state.onSelect = { i -> currentItems.getOrNull(i)?.onClick?.invoke() }
        state.metrics = with(density) {
            RadialMetrics(
                radius = d.Radius.toPx(),
                itemSize = d.ItemSize.toPx(),
                edgeMargin = d.EdgeMargin.toPx(),
                topLimit = topInset.toFloat(),
                selectRadius = d.SelectRadius.toPx(),
                releaseRadius = d.ReleaseRadius.toPx(),
            )
        }
    }
    val group = remember { GlassGroup(mergeRadius = 0.dp) }

    BackHandler(enabled = state.isOpen) { state.dismiss() }

    LaunchedEffect(state, state.isOpen) {
        val open = state.isOpen
        if (open) {
            // A fresh fan from the new anchor.
            state.expansions.forEach { it.snapTo(0f) }
            state.selections.forEach { it.snapTo(0f) }
            state.shoves.forEach { it.snapTo(0f) }
            state.anchorScale.snapTo(0f)
            state.dismissal.snapTo(0f)
        } else if (state.sourceKey == null) {
            return@LaunchedEffect
        }
        if (open) {
            launch { state.progress.animateTo(1f, d.progressSpec(true)) }
            launch { state.anchorScale.animateTo(1f, d.progressSpec(true)) }
            for (i in 0 until state.itemCount) {
                launch {
                    // Left first.
                    delay(i * d.StaggerDelayMillis)
                    state.expansions[i].animateTo(1f, d.expansionSpec(true))
                }
            }
        } else {
            // The items shrink away right where they are (any still heading
            // out stop where they got to), the lens with them, while the
            // scrim lifts and the pin settles back.
            listOf(
                launch { state.dismissal.animateTo(1f, d.DismissSpec) },
                launch { state.anchorScale.animateTo(0f, d.DismissSpec) },
                launch { state.progress.animateTo(0f, d.progressSpec(false)) },
            ).joinAll()
            state.finishClosing()
        }
    }

    LaunchedEffect(state) {
        snapshotFlow { state.selected }.collect { selected ->
            for (i in 0 until RadialMaxItems) {
                val target = if (i == selected) 1f else 0f
                launch { state.selections[i].animateTo(target, d.SelectionSpec) }
                launch { state.shoves[i].animateTo(target, d.ShoveSpec) }
            }
        }
    }

    Box(modifier.fillMaxSize().onPlaced { state.containerCoordinates = it }) {
        val key = state.sourceKey ?: return@Box
        // The scrim, then the lifted copy above it. The glass draws above both.
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { drawRect(colors.scrimColor, alpha = state.progress.value.coerceIn(0f, 1f)) },
        )
        val bounds = state.sourceBounds
        with(density) {
            Box(
                Modifier
                    .offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                    .size(bounds.width.toDp(), bounds.height.toDp())
                    .graphicsLayer {
                        val s = lerp(1f, d.LiftScale, state.progress.value)
                        scaleX = s
                        scaleY = s
                    },
            ) {
                lifted(key)
            }
        }
        RadialAnchor(state, colors, group, appearance)
        items.take(RadialMaxItems).forEachIndexed { i, item ->
            RadialItem(state, i, item, colors, tintAlpha, group, appearance)
        }
    }
}
