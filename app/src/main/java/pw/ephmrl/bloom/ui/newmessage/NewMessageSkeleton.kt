package pw.ephmrl.bloom.ui.newmessage

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.ui.components.rememberReducedMotion

@Composable
internal fun NewMessageSkeleton(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.surfaceContainerHighest
    val reduceMotion = rememberReducedMotion()
    val progress = if (reduceMotion) {
        null
    } else {
        rememberInfiniteTransition(label = "newMessageSkeleton").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "newMessageSkeletonProgress",
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .clearAndSetSemantics { }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()

                val shimmer = progress?.value ?: return@drawWithContent
                val band = size.width * 0.5f
                val start = -band + (size.width + band) * shimmer
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.32f),
                            Color.Transparent,
                        ),
                        start = Offset(start, 0f),
                        end = Offset(start + band, 0f),
                    ),
                    blendMode = BlendMode.SrcAtop,
                )
            },
    ) {
        repeat(10) {
            NewMessageSkeletonRow(color = color)
        }
    }
}

@Composable
private fun NewMessageSkeletonRow(color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(color),
        )

        Spacer(Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NewMessageSkeletonBar(
                modifier = Modifier
                    .widthIn(max = 180.dp)
                    .fillMaxWidth()
                    .height(16.dp),
                color = color,
            )
            NewMessageSkeletonBar(
                modifier = Modifier
                    .widthIn(max = 120.dp)
                    .fillMaxWidth()
                    .height(14.dp),
                color = color,
            )
        }
    }
}

@Composable
private fun NewMessageSkeletonBar(
    modifier: Modifier,
    color: Color,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color),
    )
}
