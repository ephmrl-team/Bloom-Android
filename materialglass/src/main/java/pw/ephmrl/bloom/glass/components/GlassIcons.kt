package pw.ephmrl.bloom.glass.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue

/** Minimal custom vectors for MaterialGlass components (no material-icons-extended). */
object GlassIcons {
    private fun vector(name: String, pathData: String): ImageVector {
        val nodes = PathParser().parsePathString(pathData).toNodes()
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = nodes,
            fill = SolidColor(Color.Black),
        ).build()
    }

    val Add: ImageVector by lazy {
        vector("Add", "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z")
    }
    val KeyboardArrowDown: ImageVector by lazy {
        vector("KeyboardArrowDown", "M7.41 8.59L12 13.17l4.59-4.58L18 10l-6 6-6-6 1.41-1.41z")
    }
    val PlayArrow: ImageVector by lazy {
        vector("PlayArrow", "M8 5v14l11-7z")
    }
    val Pause: ImageVector by lazy {
        vector("Pause", "M6 19h4V5H6v14zm8-14v14h4V5h-4z")
    }
    val Replay10: ImageVector by lazy {
        vector(
            "Replay10",
            "M12 5V1L7 6l5 5V7c3.31 0 6 2.69 6 6s-2.69 6-6 6-6-2.69-6-6H4c0 4.42 3.58 8 8 8s8-3.58 8-8-3.58-8-8-8z",
        )
    }
    val Forward10: ImageVector by lazy {
        vector(
            "Forward10",
            "M12 5V1l5 5-5 5V7c-3.31 0-6 2.69-6 6s2.69 6 6 6 6-2.69 6-6h2c0 4.42-3.58 8-8 8s-8-3.58-8-8 3.58-8 8-8z",
        )
    }
}
