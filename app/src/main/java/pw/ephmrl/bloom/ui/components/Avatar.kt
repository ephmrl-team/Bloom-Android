package pw.ephmrl.bloom.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val avatarColors = listOf(
    listOf(Color(0xFFF64DFF), Color(0xFFF980FF)),
    listOf(Color(0xFF404040), Color(0xFF595959)),
    listOf(Color(0xFF4DA6FF), Color(0xFF80BFFF)),
    listOf(Color(0xFFB74DFF), Color(0xFFCC80FF)),
    listOf(Color(0xFFFF784D), Color(0xFFFF9E80)),
    listOf(Color(0xFF6DDF6D), Color(0xFF96E896)),
    listOf(Color(0xFF4D76FF), Color(0xFF809DFF)),
    listOf(Color(0xFFFF4D4F), Color(0xFFFF8081)),
)

fun avatarGradient(id: String): List<Color> {
    var hash = 5381UL
    for (byte in id.encodeToByteArray()) {
        hash = 33UL * hash + byte.toUByte().toULong()
    }
    return avatarColors[(hash % avatarColors.size.toULong()).toInt()]
}

fun avatarBrush(id: String): Brush = Brush.verticalGradient(
    colors = avatarGradient(id),
    startY = Float.POSITIVE_INFINITY,
    endY = 0f,
)

fun initials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return parts.take(2).mapNotNull { it.firstOrNull() }.joinToString("").uppercase()
}

@Composable
fun BloomAvatar(
    id: String,
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    fontSize: TextUnit = 20.sp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(avatarBrush(id)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials(name),
            color = Color.White,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
