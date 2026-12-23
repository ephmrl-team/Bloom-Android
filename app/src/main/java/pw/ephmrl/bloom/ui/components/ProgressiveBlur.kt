package pw.ephmrl.bloom.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Variable blur edge for floating chrome. Compose cannot blur backdrop pixels
 * on API 33 without glass, so this is a theme-colored gradient scrim that
 * fades content under the header/footer; swap to the glass engine per screen
 * where needed.
 */
@Composable
fun ProgressiveBlur(
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    fromTop: Boolean = true,
) {
    val colors = if (fromTop) {
        listOf(color, color.copy(alpha = 0.72f), color.copy(alpha = 0f))
    } else {
        listOf(color.copy(alpha = 0f), color.copy(alpha = 0.72f), color)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(Brush.verticalGradient(colors)),
    )
}
