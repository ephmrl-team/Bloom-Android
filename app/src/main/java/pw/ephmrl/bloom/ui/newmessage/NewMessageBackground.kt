package pw.ephmrl.bloom.ui.newmessage

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Composable
internal fun Modifier.newMessageBackground(): Modifier {
    val colors = MaterialTheme.colorScheme
    return drawBehind {
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to colors.primaryContainer,
                    0.38f to colors.surface,
                    1f to colors.background,
                ),
            ),
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.tertiaryContainer.copy(alpha = 0.55f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.86f, size.height * 0.08f),
                radius = size.width * 0.9f,
            ),
            radius = size.width * 0.9f,
            center = Offset(size.width * 0.86f, size.height * 0.08f),
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.primaryContainer.copy(alpha = 0.4f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.08f, size.height * 0.92f),
                radius = size.width * 0.85f,
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.08f, size.height * 0.92f),
        )
    }
}
