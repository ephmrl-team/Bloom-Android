package pw.ephmrl.bloom.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import pw.ephmrl.bloom.glass.glass.GlassAppearance

enum class BloomAccent(val color: Color) {
    Blue(Color(0xFF42A1FF)),
    Orange(Color(0xFFFFB752)),
    Red(Color(0xFFF44343)),
    Purple(Color(0xFFAF52DE)),
    Green(Color(0xFF34C759)),
    Cyan(Color(0xFF30B0C7)),
    Pink(Color(0xFFC47FE6)),
}

@Immutable
data class BloomGlassTokens(
    val appearance: GlassAppearance = GlassAppearance(),
    val clearGlass: Boolean = false,
) {
    /** Tint for glass containers; clear glass drops the tint strength. */
    fun containerTint(accent: Color): Color =
        accent.copy(alpha = if (clearGlass) 0.12f else 0.75f)
}

val LocalBloomGlass = staticCompositionLocalOf { BloomGlassTokens() }

object BloomThemeTokens {
    val glass: BloomGlassTokens
        @androidx.compose.runtime.Composable
        @androidx.compose.runtime.ReadOnlyComposable
        get() = LocalBloomGlass.current
}
