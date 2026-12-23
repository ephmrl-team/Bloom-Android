package pw.ephmrl.bloom.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun initials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return parts.take(2).mapNotNull { it.firstOrNull() }.joinToString("").uppercase()
}

private data class AvatarColors(val container: Color, val content: Color)

@Composable
private fun avatarColors(id: String): AvatarColors {
    val scheme = MaterialTheme.colorScheme
    val palette = listOf(
        AvatarColors(scheme.primaryContainer, scheme.onPrimaryContainer),
        AvatarColors(scheme.secondaryContainer, scheme.onSecondaryContainer),
        AvatarColors(scheme.tertiaryContainer, scheme.onTertiaryContainer),
    )
    var hash = 5381
    for (byte in id.encodeToByteArray()) hash = 33 * hash + byte.toInt()
    return palette[Math.floorMod(hash, palette.size)]
}

@Composable
fun BloomAvatar(
    id: String,
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
) {
    val colors = avatarColors(id)
    Surface(
        modifier = modifier.size(size),
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.container,
        contentColor = colors.content,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initials(name),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
            )
        }
    }
}
