package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.GlassGroup
import pw.ephmrl.bloom.glass.glass.GlassScope
import pw.ephmrl.bloom.glass.R
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue


/**
 * Glass media controls: a large play/pause button between replay-10 and
 * forward-10, all in one [GlassGroup] so they blob together.
 *
 * While paused, only the play button shows: a lightly tinted pill, with the side
 * buttons tucked behind it. Playing tints it and shoots the side buttons out;
 * pausing slides them back in, where they blob into the play button and
 * shrink away, like the glass floating toolbar's FAB. The whole thing changes
 * width as they travel, so a centered parent keeps it centered.
 *
 * Presses trade space between the buttons. Every pressed button presses as
 * [PressShape] says: into the small-cornered rect for its height, scaled up
 * uniformly. Neighbors only get narrower and pushed. The pressed button grows ahead of its
 * neighbors giving way, so it squeezes the gap, then shoves them clear: held,
 * the gaps are back to [GlassMediaControlsDefaults.Spacing]. Presses never
 * merge the buttons; only traveling does.
 * - A pressed side button takes its room from the play button.
 * - A pressed play button squeezes both side buttons (or, with them tucked
 *   away, just grows).
 */
@Composable
fun GlassScope.GlassMediaControls(
    playing: Boolean,
    onPlayingChange: (Boolean) -> Unit,
    onReplay: () -> Unit,
    onForward: () -> Unit,
    modifier: Modifier = Modifier,
    colors: GlassMediaControlsColors = GlassMediaControlsDefaults.colors(),
    appearance: GlassAppearance = GlassMediaControlsDefaults.Appearance,
    travelMergeRadius: Dp = GlassMediaControlsDefaults.TravelMergeRadius,
    tintAlpha: Float = GlassMediaControlsDefaults.TintAlpha,
    expansionStiffness: Float = Spring.StiffnessVeryLow,
) {
    val spatialSpec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val sidePressGrowth = PressShape.growth(GlassMediaControlsDefaults.SideWidth)
    val playPressGrowth = PressShape.growth(GlassMediaControlsDefaults.PlayWidth)
    val pressedCorner = PressShape.corner(GlassMediaControlsDefaults.Height)
    val group = remember { GlassGroup(mergeRadius = 0.dp) }
    // 0 = at rest, 1 = fully pressed. Read only during measure, so a press
    // re-lays out the row without recomposing it.
    val replayPress = remember { Animatable(0f) }
    val playPress = remember { Animatable(0f) }
    val forwardPress = remember { Animatable(0f) }
    // The same presses on a softer spring: how far each one has shoved its
    // neighbors so far. The gap a press squeezes is (press - shove) * growth.
    val replayShove = remember { Animatable(0f) }
    val playShove = remember { Animatable(0f) }
    val forwardShove = remember { Animatable(0f) }
    val shoveSpec = spring<Float>(
        dampingRatio = GlassMediaControlsDefaults.ShoveDamping,
        stiffness = GlassMediaControlsDefaults.ShoveStiffness,
    )

    // 0 = side buttons tucked behind play, 1 = out. Out, a bouncy spring
    // shoots them past their spots and they settle back; in, an unbouncy one
    // merges them into the play button smoothly.
    val expansion by animateFloatAsState(
        targetValue = if (playing) 1f else 0f,
        animationSpec = spring(
            dampingRatio = if (playing) {
                Spring.DampingRatioLowBouncy
            } else {
                Spring.DampingRatioNoBouncy
            },
            stiffness = expansionStiffness,
            visibilityThreshold = 0.0001f,
        ),
    )
    val collapse = 1f - expansion
    val shrink = ((collapse - GlassMediaControlsDefaults.ShrinkDelay) /
        (1f - GlassMediaControlsDefaults.ShrinkDelay)).coerceIn(0f, 1f)
    val sideIconAlpha = (1f - collapse / GlassMediaControlsDefaults.IconFadeEnd).coerceIn(0f, 1f)
    // Swells mid-trip only, so the buttons blob while traveling but sit
    // crisp (merging only under a press) once out.
    val travel = (4f * expansion * collapse).coerceIn(0f, 1f)
    SideEffect { group.mergeRadius = travelMergeRadius * travel }

    val sideTint = colors.sideContainerColor.copy(alpha = tintAlpha)
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val playTint by animateColorAsState(
        targetValue = if (playing) {
            colors.playingContainerColor.copy(alpha = tintAlpha)
        } else {
            colors.pausedContainerColor.copy(alpha = tintAlpha)
        },
        animationSpec = effectsSpec,
    )
    val playIconColor by animateColorAsState(
        targetValue = if (playing) colors.playingContentColor else colors.pausedContentColor,
        animationSpec = effectsSpec,
    )

    Layout(
        modifier = modifier,
        content = {
            MediaButton(
                press = replayPress,
                shove = replayShove,
                spatialSpec = spatialSpec,
                shoveSpec = shoveSpec,
                restCorner = GlassMediaControlsDefaults.SideCorner,
                pressedCorner = pressedCorner,
                enabled = playing,
                scale = 1f - shrink,
                contentAlpha = sideIconAlpha,
                tint = sideTint,
                group = group,
                appearance = appearance,
                onClick = onReplay,
            ) {
                MediaIcon(R.drawable.ic_ios_arrow_turn_left, "Replay 10 seconds", GlassMediaControlsDefaults.SideIconSize, colors.sideContentColor)
            }
            MediaButton(
                press = playPress,
                shove = playShove,
                spatialSpec = spatialSpec,
                shoveSpec = shoveSpec,
                restCorner = if (playing) {
                    GlassMediaControlsDefaults.PlayingCorner
                } else {
                    GlassMediaControlsDefaults.PausedCorner
                },
                pressedCorner = pressedCorner,
                tint = playTint,
                group = group,
                appearance = appearance,
                onClick = { onPlayingChange(!playing) },
            ) {
                Crossfade(playing, animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) { isPlaying ->
                    MediaIcon(
                        icon = if (isPlaying) R.drawable.ic_ios_x_mark else R.drawable.ic_ios_chevron_right,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        size = GlassMediaControlsDefaults.PlayIconSize,
                        tint = playIconColor,
                    )
                }
            }
            MediaButton(
                press = forwardPress,
                shove = forwardShove,
                spatialSpec = spatialSpec,
                shoveSpec = shoveSpec,
                restCorner = GlassMediaControlsDefaults.SideCorner,
                pressedCorner = pressedCorner,
                enabled = playing,
                scale = 1f - shrink,
                contentAlpha = sideIconAlpha,
                tint = sideTint,
                group = group,
                appearance = appearance,
                onClick = onForward,
            ) {
                MediaIcon(R.drawable.ic_ios_arrow_turn_right, "Forward 10 seconds", GlassMediaControlsDefaults.SideIconSize, colors.sideContentColor)
            }
        },
    ) { measurables, constraints ->
        val height = GlassMediaControlsDefaults.Height.roundToPx()
        val spacing = GlassMediaControlsDefaults.Spacing.roundToPx()
        val side = GlassMediaControlsDefaults.SideWidth.toPx()
        val growth = sidePressGrowth.toPx()
        val playGrowth = playPressGrowth.toPx()

        // Springs can undershoot below 0; only let presses take space. A
        // pressed button grows with its press; its neighbors give up the room
        // with its (lagging) shove. Until the shove catches up, the growth
        // eats into the gaps instead, so the total width never changes.
        val r = replayPress.value.coerceAtLeast(0f)
        val p = playPress.value.coerceAtLeast(0f)
        val f = forwardPress.value.coerceAtLeast(0f)
        // Shoves aren't clamped: their overshoot below 0 on release is the
        // neighbors bouncing back past their resting size.
        val rs = replayShove.value
        val ps = playShove.value
        val fs = forwardShove.value
        val playBase = GlassMediaControlsDefaults.PlayWidth.toPx()
        val replayWidth = (side + r * growth - ps * playGrowth / 2f).roundToInt()
        val forwardWidth = (side + f * growth - ps * playGrowth / 2f).roundToInt()
        val playWidth = (playBase + p * playGrowth - (rs + fs) * growth)
            .roundToInt().coerceAtLeast(0)
        // Each gap shrinks by however far its neighbors' growth is ahead of
        // their shove. Negative overlaps the shapes, and the merge blobs them.
        val leftGap = spacing - ((r - rs) * growth + (p - ps) * playGrowth / 2f).roundToInt()
        val rightGap = spacing - ((f - fs) * growth + (p - ps) * playGrowth / 2f).roundToInt()

        val widths = intArrayOf(replayWidth, playWidth, forwardWidth)
        // Uniform scaling for the pressed button only: taller by the same
        // factor its own press widens it, about the row's center line. A
        // squeezed neighbor just gets narrower (and pushed), never shorter.
        val ownScale = floatArrayOf(PressShape.scale(r), PressShape.scale(p), PressShape.scale(f))
        val tops = IntArray(3)
        val (replay, play, forward) = measurables.mapIndexed { i, measurable ->
            val h = height * ownScale[i]
            tops[i] = ((height - h) / 2f).roundToInt()
            val bottom = ((height + h) / 2f).roundToInt()
            measurable.measure(
                constraints.copy(
                    minWidth = widths[i],
                    maxWidth = widths[i],
                    minHeight = (bottom - tops[i]).coerceAtLeast(0),
                    maxHeight = (bottom - tops[i]).coerceAtLeast(0),
                )
            )
        }

        // Out (e = 1): replay, gap, play, gap, forward. Tucked (e = 0): each
        // side button just inside the play button's matching edge. The
        // bounce can carry e past 1, flinging them a little further out.
        val e = expansion.coerceAtLeast(0f)
        val playX = (e * (replay.width + leftGap)).roundToInt()
        val forwardX = playX + play.width - forward.width +
            (e * (forward.width + rightGap)).roundToInt()
        val width = maxOf(playX + play.width, forwardX + forward.width)
        layout(width, height) {
            replay.placeRelative(0, tops[0])
            forward.placeRelative(forwardX, tops[2])
            // Placed last so it's on top for touches while the others are
            // tucked behind it.
            play.placeRelative(playX, tops[1])
        }
    }
}
