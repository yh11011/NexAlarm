package com.nexalarm.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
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
    themePackOverride: ThemePack? = null,
    content: @Composable () -> Unit
) {
    val activePack = themePackOverride ?: AppSettingsProvider.currentThemePackMutableState.value
    val palette = activePack.colors
    val dark = palette.isDark
    val typography = remember(activePack.typography) {
        activePack.typography.toMaterialTypography()
    }
    val colorScheme = if (dark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primary.copy(alpha = 0.15f),
            onPrimaryContainer = palette.primary,
            secondary = palette.secondary,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.card,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerHighest = palette.card,
            outline = palette.border,
            error = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primary.copy(alpha = 0.15f),
            onPrimaryContainer = palette.primary,
            secondary = palette.secondary,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.card,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerHighest = palette.card,
            outline = palette.border,
            error = palette.danger
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode && themePackOverride == null) {
        val hasBackdrop = activePack.background.hasAtmosphericBackdrop
        val statusBarArgb = if (hasBackdrop) {
            androidx.compose.ui.graphics.Color.Transparent.toArgb()
        } else {
            palette.background.toArgb()
        }
        val navBarArgb = if (hasBackdrop) {
            palette.surface.copy(alpha = activePack.background.bottomBarAlpha).toArgb()
        } else {
            palette.background.toArgb()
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

    CompositionLocalProvider(LocalThemePack provides activePack) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = NexShapes,
            content = content
        )
    }
}
