package com.nexalarm.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.nexalarm.app.util.AppSettingsProvider

val LocalMenuAction = staticCompositionLocalOf<() -> Unit> { {} }

// Global app state - Delegated to AppSettingsProvider for thread-safe access
var isDarkTheme: Boolean
    get() = AppSettingsProvider.isDarkThemeMutableState.value
    set(value) = AppSettingsProvider.setDarkMode(value)

var isAppEnglish: Boolean
    get() = AppSettingsProvider.isAppEnglishMutableState.value
    set(value) = AppSettingsProvider.setLanguageEnglish(value)

private val NexTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 56.sp,
        lineHeight = 62.sp,
        letterSpacing = (-1).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    )
)

object NexCornerRadius {
    val compact = 10.dp
    val control = 14.dp
    val card = 20.dp
    val panel = 24.dp
}

private val NexShapes = Shapes(
    extraSmall = RoundedCornerShape(NexCornerRadius.compact),
    small = RoundedCornerShape(NexCornerRadius.compact),
    medium = RoundedCornerShape(NexCornerRadius.control),
    large = RoundedCornerShape(NexCornerRadius.card),
    extraLarge = RoundedCornerShape(NexCornerRadius.panel)
)

@Composable
fun NexAlarmTheme(
    content: @Composable () -> Unit
) {
    val dark = isDarkTheme
    val colorScheme = if (dark) {
        darkColorScheme(
            primary = PrimaryBlue,
            onPrimary = TextOnPrimary,
            primaryContainer = AccentDim,
            onPrimaryContainer = PrimaryBlue,
            secondary = SecondaryBlue,
            background = DarkBackground,
            onBackground = TextPrimary,
            surface = DarkSurface,
            onSurface = TextPrimary,
            surfaceVariant = DarkCard,
            onSurfaceVariant = TextSecondary,
            surfaceContainerHighest = DarkCard,
            outline = DarkBorder,
            error = DangerRed
        )
    } else {
        lightColorScheme(
            primary = PrimaryBlue,
            onPrimary = TextOnPrimary,
            primaryContainer = AccentDim,
            onPrimaryContainer = PrimaryBlue,
            secondary = SecondaryBlue,
            background = DarkBackground,
            onBackground = TextPrimary,
            surface = DarkSurface,
            onSurface = TextPrimary,
            surfaceVariant = DarkCard,
            onSurfaceVariant = TextSecondary,
            surfaceContainerHighest = DarkCard,
            outline = DarkBorder,
            error = DangerRed
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        val hasIllustration = CurrentThemeVisualSpec.hasIllustration
        val statusBarArgb = if (hasIllustration) {
            androidx.compose.ui.graphics.Color.Transparent.toArgb()
        } else {
            DarkBackground.toArgb()
        }
        val navBarArgb = if (hasIllustration) {
            DarkSurface.copy(alpha = CurrentThemeVisualSpec.bottomBarAlpha).toArgb()
        } else {
            DarkBackground.toArgb()
        }
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            @Suppress("DEPRECATION")
            window.statusBarColor = statusBarArgb
            @Suppress("DEPRECATION")
            window.navigationBarColor = navBarArgb
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NexTypography,
        shapes = NexShapes,
        content = content
    )
}
