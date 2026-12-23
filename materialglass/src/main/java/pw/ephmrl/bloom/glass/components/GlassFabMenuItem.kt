package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import pw.ephmrl.bloom.glass.glass.GlassCorners
import androidx.compose.runtime.getValue

/**
 * A menu item: a 56dp glass pill with an icon and a label, hugging its
 * content. It comes out of the close button as a circle and unrolls into
 * the pill. Pressed, it works like a media controls button turned vertical:
 * it squishes toward [PressShape]'s corner and scales up uniformly, wider
 * toward the leading edge and taller by taking the room from its neighbors
 * above and below (the close button included), which squish to make it. It grows
 * ahead of them giving way, so it squeezes the gaps without merging into
 * them, then they bounce back on release.
 *
 * A press can sweep: slide from one item onto another and the press moves
 * with you, and releasing clicks whichever item is under your finger then
 * (or nothing, off the items).
 */
@Composable
fun GlassFabMenuScope.GlassFabMenuItem(
    onClick: () -> Unit,
    text: @Composable () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slot = remember { GlassFabMenuItemSlot() }
    val index = slot.index
    val e = state.expansionOf(index)
    val collapse = 1f - e
    val shrink = ((collapse - GlassFabMenuDefaults.ShrinkDelay) / (1f - GlassFabMenuDefaults.ShrinkDelay))
        .coerceIn(0f, 1f)
    val contentAlpha = (1f - collapse / GlassFabMenuDefaults.ContentFadeEnd).coerceIn(0f, 1f)
    // Swells mid-trip only, so the bead stays bridged to the button and the
    // item below while it travels, and pinches off before it lands.
    val travel = (4f * e * collapse).coerceIn(0f, 1f)
    val out = expanded && contentAlpha > 0f

    val interactionSource = slot.interactionSource
    val pressed by interactionSource.collectIsPressedAsState()
    val currentOnClick by rememberUpdatedState(onClick)
    SideEffect {
        slot.onClick = { currentOnClick() }
        slot.enabled = out
    }
    val haptics = LocalHapticFeedback.current
    // Until the layout has placed it, it has no springs of its own: it's
    // tucked and disabled then anyway.
    val unplaced = remember { Animatable(0f) }
    PressSpring(
        interactionSource = interactionSource,
        press = state.itemPresses.getOrNull(index) ?: unplaced,
        spatialSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        shove = state.itemShoves.getOrNull(index),
        shoveSpec = spring(GlassFabMenuDefaults.ShoveDamping, GlassFabMenuDefaults.ShoveStiffness),
    )
    val squish by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )
    val count = state.itemCount
    val isTop = index == count - 1
    // Touch goes through the sweep below instead of clickable, so give
    // screen readers and switch access the click directly.
    val semantics = if (!out) {
        Modifier.clearAndSetSemantics {}
    } else {
        Modifier.semantics {
            role = Role.Button
            onClick {
                currentOnClick()
                true
            }
            // Lets screen reader users close the menu from its far end, as
            // in the M3 sample.
            if (isTop) {
                customActions = listOf(
                    CustomAccessibilityAction("Close menu") {
                        onExpandedChange(false)
                        true
                    },
                )
            }
        }
    }

    with(glassScope) {
        Box(
            modifier = modifier
                .layoutId(slot)
                .glass(
                    corners = GlassCorners(lerp(GlassFabMenuDefaults.ItemCorner, PressShape.corner(GlassFabMenuDefaults.ItemHeight), squish)),
                    tint = colors.itemContainerColor.copy(alpha = tintAlpha),
                    group = group,
                    scale = 1f - shrink,
                    appearance = appearance,
                    mergeRadius = travelMergeRadius * travel,
                )
                // After .glass, so it fades the content drawn on the glass.
                .graphicsLayer { alpha = contentAlpha }
                .then(semantics)
                // No ripple: the shape morph, resize and blobbing are the
                // indication, driven through the slot's interaction source.
                .pointerInput(slot, state) { sweepPress(slot, state, haptics) },
            contentAlignment = Alignment.CenterEnd,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides colors.itemContentColor,
                LocalTextStyle provides MaterialTheme.typography.titleMedium,
            ) {
                // Measured unbounded and kept trailing: while the glass is
                // still a circle, the content spills past its leading edge
                // (faded out) instead of getting squashed.
                Row(
                    modifier = Modifier
                        .wrapContentWidth(Alignment.End, unbounded = true)
                        .padding(
                            start = GlassFabMenuDefaults.ItemLeadingPadding,
                            end = GlassFabMenuDefaults.ItemTrailingPadding,
                        ),
                    horizontalArrangement = Arrangement.spacedBy(GlassFabMenuDefaults.ItemIconLabelSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(GlassFabMenuDefaults.ItemIconSize), contentAlignment = Alignment.Center) {
                        icon()
                    }
                    text()
                }
            }
        }
    }
}
