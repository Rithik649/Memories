package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemeMode

@Immutable
data class LiquidGlassTokens(
    val isAmoledDark: Boolean,
    val canvasBackground: Color,
    val glassFill: Color,
    val glassElevatedFill: Color,
    val glassSubtleFill: Color,
    val navBarFill: Color,
    val activePillFill: Color,
    val specularTopSheen: Color,
    val borderStart: Color,
    val borderMid: Color,
    val borderEnd: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val favoriteAccent: Color,
    val mutedText: Color,
    val dividerColor: Color
) {
    val borderBrush: Brush
        get() = Brush.linearGradient(
            colors = listOf(borderStart, borderMid, borderEnd)
        )

    val topSheenBrush: Brush
        get() = Brush.verticalGradient(
            colors = listOf(specularTopSheen, Color.Transparent)
        )
}

private val AmoledDarkGlassTokens = LiquidGlassTokens(
    isAmoledDark = true,
    canvasBackground = AmoledBlack,
    glassFill = ObsidianGlassFill,
    glassElevatedFill = ObsidianGlassElevated,
    glassSubtleFill = ObsidianGlassSubtle,
    navBarFill = Color(0xEB0E1118),
    activePillFill = Color(0x2B67E8F9),
    specularTopSheen = Color(0x18FFFFFF),
    borderStart = Color(0x47FFFFFF),
    borderMid = Color(0x14FFFFFF),
    borderEnd = Color(0x2B67E8F9),
    orbPrimary = Color(0x2267E8F9),
    orbSecondary = Color(0x22B794F4),
    orbTertiary = Color(0x16FF6B9D),
    favoriteAccent = RoseQuartz,
    mutedText = DarkOnSurfaceMuted,
    dividerColor = Color(0x1FFFFFFF)
)

private val FrostedLightGlassTokens = LiquidGlassTokens(
    isAmoledDark = false,
    canvasBackground = FrostedCanvas,
    glassFill = FrostedGlassFill,
    glassElevatedFill = FrostedGlassElevated,
    glassSubtleFill = FrostedGlassSubtle,
    navBarFill = Color(0xEBF8FAFE),
    activePillFill = Color(0x222563EB),
    specularTopSheen = Color(0xB3FFFFFF),
    borderStart = Color(0xFFFFFFFF),
    borderMid = Color(0x5594A3B8),
    borderEnd = Color(0x6693C5FD),
    orbPrimary = Color(0x3360A5FA),
    orbSecondary = Color(0x2EB794F4),
    orbTertiary = Color(0x22FDA4AF),
    favoriteAccent = CrimsonRose,
    mutedText = LightOnSurfaceMuted,
    dividerColor = Color(0x240F172A)
)

val LocalLiquidGlass = staticCompositionLocalOf { AmoledDarkGlassTokens }

private val AmoledDarkColorScheme = darkColorScheme(
    primary = LiquidCyan,
    onPrimary = LiquidCyanDark,
    primaryContainer = LiquidCyanContainer,
    onPrimaryContainer = LiquidCyan,
    secondary = PrismViolet,
    onSecondary = PrismVioletDark,
    secondaryContainer = PrismVioletContainer,
    onSecondaryContainer = PrismViolet,
    tertiary = RoseQuartz,
    onTertiary = Color(0xFF3B081B),
    tertiaryContainer = RoseQuartzContainer,
    onTertiaryContainer = RoseQuartz,
    background = AmoledBlack,
    onBackground = DarkOnSurface,
    surface = ObsidianSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = Color(0xFF151924),
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1E2433),
    error = DarkError,
    onError = Color(0xFF3E060D)
)

private val FrostedLightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = IrisSecondary,
    onSecondary = Color.White,
    secondaryContainer = IrisContainer,
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = CrimsonRose,
    onTertiary = Color.White,
    tertiaryContainer = CrimsonRoseContainer,
    onTertiaryContainer = Color(0xFF881337),
    background = FrostedCanvas,
    onBackground = LightOnSurface,
    surface = FrostedSurface,
    onSurface = LightOnSurface,
    surfaceVariant = Color(0xFFE7EEF8),
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    outlineVariant = Color(0xFFDCE5F2),
    error = LightError,
    onError = Color.White
)

val KeepsakeShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KeepsakeTheme(
    themeMode: AppThemeMode = AppThemeMode.AMOLED_DARK,
    content: @Composable () -> Unit
) {
    val isDark = themeMode == AppThemeMode.AMOLED_DARK
    val colorScheme = if (isDark) AmoledDarkColorScheme else FrostedLightColorScheme
    val glassTokens = if (isDark) AmoledDarkGlassTokens else FrostedLightGlassTokens

    CompositionLocalProvider(LocalLiquidGlass provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KeepsakeTypography,
            shapes = KeepsakeShapes,
            content = content
        )
    }
}
