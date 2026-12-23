package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import pw.ephmrl.bloom.glass.glass.GlassAppearance
import pw.ephmrl.bloom.glass.glass.GlassCorners
import pw.ephmrl.bloom.glass.glass.GlassGroup
import pw.ephmrl.bloom.glass.glass.GlassScope
import androidx.compose.runtime.getValue

@Composable
internal fun GlassScope.MediaButton(
    press: Animatable<Float, *>,
    shove: Animatable<Float, *>,
    spatialSpec: AnimationSpec<Float>,
    shoveSpec: AnimationSpec<Float>,
    restCorner: Dp,
    pressedCorner: Dp,
    tint: Color,
    group: GlassGroup,
    appearance: GlassAppearance,
    onClick: () -> Unit,
    enabled: Boolean = true,
    scale: Float = 1f,
    contentAlpha: Float = 1f,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    PressSpring(interactionSource, press, spatialSpec, shove, shoveSpec)

    // The spring can overshoot below 0; the shader clamps each radius.
    val corner by animateDpAsState(
        targetValue = if (pressed) pressedCorner else restCorner,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )

    Box(
        modifier = Modifier
            .glass(
                corners = GlassCorners(corner),
                tint = tint,
                group = group,
                scale = scale,
                appearance = appearance,
            )
            // After .glass, so it fades the content drawn on the glass.
            .graphicsLayer { alpha = contentAlpha }
            // No ripple: the shape morph, resize and blobbing are the indication.
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
internal fun MediaIcon(
    @DrawableRes icon: Int,
    contentDescription: String,
    size: Dp,
    tint: Color,
) {
    Icon(painterResource(icon), contentDescription = contentDescription, modifier = Modifier.size(size), tint = tint)
}
