package pw.ephmrl.bloom.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import pw.ephmrl.bloom.ui.settings.AppearanceStore

private val BloomShapes = Shapes(
    extraSmall = RoundedCornerShape(BloomRadius.xxs),
    small = RoundedCornerShape(BloomRadius.xs),
    medium = RoundedCornerShape(BloomRadius.sm),
    large = RoundedCornerShape(BloomRadius.lg),
    extraLarge = RoundedCornerShape(BloomRadius.xl),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BloomTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val tokens = bloomColors(darkTheme)
    val accent = AppearanceStore.accent.value
    val clearGlass = AppearanceStore.isClearGlass.value
    val primary = accent.color
    val onPrimary = if (primary.luminance() > 0.55f) Color.Black else Color.White
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = tokens.settingsCard,
            onPrimaryContainer = tokens.text,
            secondary = tokens.accentCyan,
            onSecondary = Color.Black,
            secondaryContainer = tokens.settingsCard,
            onSecondaryContainer = tokens.text,
            tertiary = tokens.accentPurple,
            onTertiary = Color.White,
            background = tokens.background,
            onBackground = tokens.text,
            surface = tokens.background,
            onSurface = tokens.text,
            surfaceVariant = tokens.settingsCard,
            onSurfaceVariant = tokens.secondaryText,
            surfaceContainer = tokens.settingsCard,
            surfaceContainerHigh = tokens.secondaryBackground,
            surfaceContainerLow = tokens.background,
            outline = tokens.secondaryText,
            outlineVariant = tokens.border,
            error = tokens.accentRed,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = tokens.settingsCard,
            onPrimaryContainer = tokens.text,
            secondary = tokens.accentCyan,
            onSecondary = Color.White,
            secondaryContainer = tokens.settingsCard,
            onSecondaryContainer = tokens.text,
            tertiary = tokens.accentPurple,
            onTertiary = Color.White,
            background = tokens.background,
            onBackground = tokens.text,
            surface = tokens.background,
            onSurface = tokens.text,
            surfaceVariant = tokens.settingsCard,
            onSurfaceVariant = tokens.secondaryText,
            surfaceContainer = tokens.settingsCard,
            surfaceContainerHigh = tokens.secondaryBackground,
            surfaceContainerLow = tokens.background,
            outline = tokens.secondaryText,
            outlineVariant = tokens.border,
            error = tokens.accentRed,
            onError = Color.White,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val glass = BloomGlassTokens(clearGlass = clearGlass)
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = BloomTypography,
        shapes = BloomShapes,
    ) {
        CompositionLocalProvider(
            LocalBloomColors provides tokens,
            LocalBloomGlass provides glass,
            content = content,
        )
    }
}
