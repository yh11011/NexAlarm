package com.nexalarm.app.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.nexalarm.app.R

data class WidgetPalette(
    @param:ColorInt val primaryText: Int,
    @param:ColorInt val secondaryText: Int,
    @param:ColorInt val accentColor: Int,
    @param:ColorInt val onAccentText: Int,
    @param:DrawableRes val cardFillDrawable: Int,
    @param:DrawableRes val cardStrokeDrawable: Int,
    @param:DrawableRes val chipBgDrawable: Int,
    @param:DrawableRes val activeChipBgDrawable: Int,
    val fillAlpha255: Int,
    val showCardBackground: Boolean,
)

object WidgetThemeRenderer {

    fun resolvePalette(context: Context, config: WidgetConfig): WidgetPalette {
        val isNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val effectiveStyle = when (config.style) {
            WidgetThemeStyle.SYSTEM -> if (isNight) WidgetThemeStyle.GLASS_DARK else WidgetThemeStyle.GLASS_LIGHT
            else -> config.style
        }

        val alpha255 = (config.clampedAlphaPercent * 255 / 100).coerceIn(0, 255)

        return when (effectiveStyle) {
            WidgetThemeStyle.TRANSPARENT -> WidgetPalette(
                primaryText = Color.WHITE,
                secondaryText = Color.parseColor("#D9FFFFFF"),
                accentColor = Color.parseColor("#60A5FA"),
                onAccentText = Color.parseColor("#0B1220"),
                cardFillDrawable = R.drawable.bg_widget_glass_dark_fill,
                cardStrokeDrawable = R.drawable.bg_widget_glass_dark_stroke,
                chipBgDrawable = R.drawable.bg_widget_chip_dark,
                activeChipBgDrawable = R.drawable.bg_widget_chip_active,
                fillAlpha255 = 0,
                showCardBackground = false,
            )
            WidgetThemeStyle.GLASS_LIGHT -> WidgetPalette(
                primaryText = Color.parseColor("#0F172A"),
                secondaryText = Color.parseColor("#475569"),
                accentColor = Color.parseColor("#2563EB"),
                onAccentText = Color.WHITE,
                cardFillDrawable = R.drawable.bg_widget_glass_light_fill,
                cardStrokeDrawable = R.drawable.bg_widget_glass_light_stroke,
                chipBgDrawable = R.drawable.bg_widget_chip_light,
                activeChipBgDrawable = R.drawable.bg_widget_chip_active,
                fillAlpha255 = alpha255.coerceAtLeast(36),
                showCardBackground = true,
            )
            WidgetThemeStyle.MATERIAL_YOU -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val primary = ContextCompat.getColor(
                        context,
                        if (isNight) android.R.color.system_neutral1_50 else android.R.color.system_neutral1_900,
                    )
                    val secondary = ContextCompat.getColor(
                        context,
                        if (isNight) android.R.color.system_neutral2_200 else android.R.color.system_neutral2_700,
                    )
                    val accent = ContextCompat.getColor(
                        context,
                        if (isNight) android.R.color.system_accent1_200 else android.R.color.system_accent1_600,
                    )
                    val onAccent = ContextCompat.getColor(
                        context,
                        if (isNight) android.R.color.system_accent1_900 else android.R.color.system_neutral1_10,
                    )
                    WidgetPalette(
                        primaryText = primary,
                        secondaryText = secondary,
                        accentColor = accent,
                        onAccentText = onAccent,
                        cardFillDrawable = if (isNight) R.drawable.bg_widget_dynamic_dark_fill else R.drawable.bg_widget_dynamic_light_fill,
                        cardStrokeDrawable = if (isNight) R.drawable.bg_widget_glass_dark_stroke else R.drawable.bg_widget_glass_light_stroke,
                        chipBgDrawable = if (isNight) R.drawable.bg_widget_chip_dark else R.drawable.bg_widget_chip_light,
                        activeChipBgDrawable = R.drawable.bg_widget_chip_active,
                        fillAlpha255 = alpha255.coerceAtLeast(48),
                        showCardBackground = true,
                    )
                } else {
                    resolvePalette(
                        context,
                        config.copy(style = if (isNight) WidgetThemeStyle.GLASS_DARK else WidgetThemeStyle.GLASS_LIGHT),
                    )
                }
            }
            WidgetThemeStyle.GLASS_DARK,
            WidgetThemeStyle.SYSTEM -> WidgetPalette(
                primaryText = Color.parseColor("#F8FAFC"),
                secondaryText = Color.parseColor("#B8C4D8"),
                accentColor = Color.parseColor("#60A5FA"),
                onAccentText = Color.parseColor("#0B1220"),
                cardFillDrawable = R.drawable.bg_widget_glass_dark_fill,
                cardStrokeDrawable = R.drawable.bg_widget_glass_dark_stroke,
                chipBgDrawable = R.drawable.bg_widget_chip_dark,
                activeChipBgDrawable = R.drawable.bg_widget_chip_active,
                fillAlpha255 = alpha255.coerceAtLeast(36),
                showCardBackground = true,
            )
        }
    }

    fun applyCardSurface(views: RemoteViews, palette: WidgetPalette) {
        if (palette.showCardBackground && palette.fillAlpha255 > 0) {
            views.setViewVisibility(R.id.widget_bg_fill, View.VISIBLE)
            views.setViewVisibility(R.id.widget_bg_stroke, View.VISIBLE)
            views.setImageViewResource(R.id.widget_bg_fill, palette.cardFillDrawable)
            views.setInt(R.id.widget_bg_fill, "setImageAlpha", palette.fillAlpha255)
            views.setImageViewResource(R.id.widget_bg_stroke, palette.cardStrokeDrawable)
        } else {
            views.setViewVisibility(R.id.widget_bg_fill, View.GONE)
            views.setViewVisibility(R.id.widget_bg_stroke, View.GONE)
        }
    }
}
