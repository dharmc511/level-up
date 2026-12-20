package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = MidnightNavy,
    onPrimary = Color.White,
    primaryContainer = SoftLimeBg,
    onPrimaryContainer = ElectricLimeDeep,
    secondary = ElectricLime,
    onSecondary = MidnightNavy,
    secondaryContainer = SoftLimeChecked,
    onSecondaryContainer = ElectricLimeDeep,
    tertiary = CatPersonal,
    onTertiary = Color.White,
    background = CanvasLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = Color(0xFFF0F3F8),
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = SurfaceWhite,
    surfaceContainerLow = Color(0xFFF9FAFC),
    surfaceContainer = Color(0xFFF2F5FA),
    surfaceContainerHigh = Color(0xFFEDF0F6),
    surfaceContainerHighest = Color(0xFFE5EAF2),
    outline = BorderLight,
    outlineVariant = DividerSubtle,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF991B1B)
)

private val DarkColorScheme = darkColorScheme(
    primary = ElectricLime,
    onPrimary = MidnightNavy,
    primaryContainer = DeepSteel,
    onPrimaryContainer = ElectricLime,
    secondary = LimeProgress,
    onSecondary = MidnightNavy,
    secondaryContainer = Color(0xFF1F3822),
    onSecondaryContainer = ElectricLime,
    tertiary = CatPersonal,
    onTertiary = MidnightNavy,
    background = CanvasDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateNavy,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = Color(0xFF0A111B),
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceElevatedDark,
    surfaceContainerHigh = Color(0xFF22334A),
    surfaceContainerHighest = Color(0xFF2A3D57),
    outline = BorderDark,
    outlineVariant = Color(0xFF1E2D40),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFECACA)
)

val LevelUpShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun LevelUpTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = LevelUpShapes,
        content = content
    )
}
