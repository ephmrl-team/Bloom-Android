package pw.ephmrl.bloom.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pw.ephmrl.bloom.glass.glass.GlassAppearance

object BloomSpacing {
    val xxs: Dp = 2.dp
    val micro: Dp = 6.dp
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 20.dp
    val xxl: Dp = 24.dp
    val xxxl: Dp = 28.dp
    val modal: Dp = 40.dp
}

object BloomRadius {
    val xxs: Dp = 8.dp
    val xs: Dp = 12.dp
    val sm: Dp = 16.dp
    val md: Dp = 20.dp
    val lg: Dp = 24.dp
    val xl: Dp = 28.dp
    val xxl: Dp = 32.dp
    val xxxl: Dp = 42.dp
    val composer: Dp = 22.dp
    val full: Dp = 999.dp
}

object BloomSizes {
    val borderWidth: Dp = 0.85.dp
    val minTouchTarget: Dp = 48.dp
    val primaryButtonHeight: Dp = 52.dp
    val settingsCardPadding: Dp = 16.dp
    val settingsSectionSpacing: Dp = 24.dp
    val profileAvatar: Dp = 120.dp
    val profileAction: Dp = 52.dp
    val profileActionIcon: Dp = 32.dp
}

@Immutable
data class BloomColors(
    val background: Color,
    val secondaryBackground: Color,
    val linkPreviewBackground: Color,
    val profileBackground: Color,
    val text: Color,
    val grayBackground: Color,
    val secondaryText: Color,
    val switcher: Color,
    val pressable: Color,
    val sectionForeground: Color,
    val foreground: Color,
    val settingsBackground: Color,
    val settingsCard: Color,
    val foregroundTransparent: Color,
    val indicator: Color,
    val border: Color,
    val shadow: Color,
    val menuBackdrop: Color,
    val liftedShadow: Color,
    val accentBlue: Color,
    val accentOrange: Color,
    val accentRed: Color,
    val accentPurple: Color,
    val accentGreen: Color,
    val accentCyan: Color,
    val accentPink: Color,
    val orange: Color,
    val green: Color,
    val pink: Color,
    val yellow: Color,
    val cyan: Color,
    val purple: Color,
    val red: Color,
    val gray: Color,
)

private val LightBloomColors = BloomColors(
    background = Color(0xFFFFFFFF),
    secondaryBackground = Color(0xFFF2F2F7),
    linkPreviewBackground = Color(0xFFEAEAEF),
    profileBackground = Color(0xFFF2F2F7),
    text = Color(0xFF000000),
    grayBackground = Color(0xFFF1F1F4),
    secondaryText = Color(0x80000000),
    switcher = Color(0xFFD7D7DB),
    pressable = Color(0xFFD7D6DC),
    sectionForeground = Color(0xFFFFFFFF),
    foreground = Color(0xFFF1F1F4),
    settingsBackground = Color(0xFFF1F1F4),
    settingsCard = Color(0xFFFFFFFF),
    foregroundTransparent = Color(0x1C000000),
    indicator = Color(0x1A000000),
    border = Color(0x0D000000),
    shadow = Color(0x14000000),
    menuBackdrop = Color(0xFF000000),
    liftedShadow = Color(0x38000000),
    accentBlue = Color(0xFF42A1FF),
    accentOrange = Color(0xFFFFB752),
    accentRed = Color(0xFFF44343),
    accentPurple = Color(0xFFAF52DE),
    accentGreen = Color(0xFF34C759),
    accentCyan = Color(0xFF30B0C7),
    accentPink = Color(0xFFC47FE6),
    orange = Color(0xFFFF531B),
    green = Color(0xFF1AFF7A),
    pink = Color(0xFFFF1A45),
    yellow = Color(0xFFFF901A),
    cyan = Color(0xFF28A8E9),
    purple = Color(0xFFA41AFF),
    red = Color(0xFFEE362B),
    gray = Color(0xFF8C8C8C),
)

private val DarkBloomColors = BloomColors(
    background = Color(0xFF000000),
    secondaryBackground = Color(0xFF1C1C1E),
    linkPreviewBackground = Color(0xFF26262A),
    profileBackground = Color(0xFF000000),
    text = Color(0xFFFFFFFF),
    grayBackground = Color(0xFF000000),
    secondaryText = Color(0x80FFFFFF),
    switcher = Color(0xFF595959),
    pressable = Color(0xFF333333),
    sectionForeground = Color(0xFF1B1B1D),
    foreground = Color(0xFF1B1B1D),
    settingsBackground = Color(0xFF000000),
    settingsCard = Color(0xFF1C1C1E),
    foregroundTransparent = Color(0x1CFFFFFF),
    indicator = Color(0x26FFFFFF),
    border = Color(0x17FFFFFF),
    shadow = Color(0x00000000),
    menuBackdrop = Color(0xFF000000),
    liftedShadow = Color(0x8C000000),
    accentBlue = Color(0xFF42A1FF),
    accentOrange = Color(0xFFFFB752),
    accentRed = Color(0xFFF44343),
    accentPurple = Color(0xFFAF52DE),
    accentGreen = Color(0xFF34C759),
    accentCyan = Color(0xFF30B0C7),
    accentPink = Color(0xFFC47FE6),
    orange = Color(0xFFFF531B),
    green = Color(0xFF1AFF7A),
    pink = Color(0xFFFF1A45),
    yellow = Color(0xFFFF901A),
    cyan = Color(0xFF28A8E9),
    purple = Color(0xFFA41AFF),
    red = Color(0xFFEE362B),
    gray = Color(0xFF8C8C8C),
)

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

val LocalBloomColors = staticCompositionLocalOf { LightBloomColors }
val LocalBloomGlass = staticCompositionLocalOf { BloomGlassTokens() }

object BloomThemeTokens {
    val colors: BloomColors
        @androidx.compose.runtime.Composable
        @androidx.compose.runtime.ReadOnlyComposable
        get() = LocalBloomColors.current

    val glass: BloomGlassTokens
        @androidx.compose.runtime.Composable
        @androidx.compose.runtime.ReadOnlyComposable
        get() = LocalBloomGlass.current
}

fun bloomColors(dark: Boolean): BloomColors = if (dark) DarkBloomColors else LightBloomColors

private val roundedFamily = FontFamily.SansSerif

val BloomTypography = androidx.compose.material3.Typography(
    titleLarge = TextStyle(fontFamily = roundedFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = roundedFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp),
    titleSmall = TextStyle(fontFamily = roundedFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontFamily = roundedFamily, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = roundedFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = roundedFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = roundedFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    labelMedium = TextStyle(fontFamily = roundedFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 21.sp),
    labelSmall = TextStyle(fontFamily = roundedFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
)
