package pw.ephmrl.bloom.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import pw.ephmrl.bloom.glass.glass.GlassScope
import pw.ephmrl.bloom.ui.theme.BloomThemeTokens

/** App-level entry point to the MaterialGlass engine with Bloom's glass tokens. */
@Composable
fun BloomGlassScope(
    modifier: Modifier = Modifier,
    content: @Composable GlassScope.() -> Unit,
) {
    val glass = BloomThemeTokens.glass
    GlassScope(modifier = modifier, appearance = glass.appearance, content = content)
}
