package com.nexalarm.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import com.nexalarm.app.R

enum class WidgetDefinition(
    @param:LayoutRes val layoutResource: Int,
    val usesSplitTime: Boolean,
    val isFlip: Boolean,
    val kind: WidgetKind,
) {
    CLASSIC(R.layout.widget_clock, usesSplitTime = false, isFlip = false, kind = WidgetKind.CLOCK_CLASSIC),
    VERTICAL(R.layout.widget_clock_vertical, usesSplitTime = true, isFlip = false, kind = WidgetKind.CLOCK_VERTICAL),
    WEATHER(R.layout.widget_clock_weather, usesSplitTime = false, isFlip = false, kind = WidgetKind.CLOCK_WEATHER),
    DATE(R.layout.widget_clock_date, usesSplitTime = false, isFlip = false, kind = WidgetKind.CLOCK_DATE),
    FLIP(R.layout.widget_clock_flip, usesSplitTime = true, isFlip = true, kind = WidgetKind.CLOCK_FLIP),
}

abstract class BaseClockWidgetProvider(
    private val definition: WidgetDefinition,
) : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        WidgetRefreshCoordinator.refreshAll(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        WidgetRefreshCoordinator.refreshAll(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        WidgetRefreshCoordinator.refreshWidget(context, appWidgetId)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetStyleStore.delete(context, it) }
    }

    companion object {
        internal fun createRemoteViews(
            context: Context,
            definition: WidgetDefinition,
            layoutMode: WidgetLayoutMode,
            config: WidgetConfig = WidgetConfig.defaultFor(definition.kind),
            snapshot: WidgetDataSnapshot = WidgetDataSnapshot.samplePreview(),
            appWidgetId: Int? = null,
        ): RemoteViews = RemoteViews(context.packageName, definition.layoutResource).also { views ->
            val palette = WidgetThemeRenderer.resolvePalette(context, config)
            WidgetThemeRenderer.applyCardSurface(views, palette)

            if (definition.usesSplitTime) {
                val textSize = when {
                    definition.isFlip && layoutMode == WidgetLayoutMode.COMPACT -> 34f
                    definition.isFlip -> 48f
                    layoutMode == WidgetLayoutMode.COMPACT -> 40f
                    else -> 50f
                }
                views.setTextViewTextSize(R.id.widget_text_clock_hour, TypedValue.COMPLEX_UNIT_SP, textSize)
                views.setTextViewTextSize(R.id.widget_text_clock_minute, TypedValue.COMPLEX_UNIT_SP, textSize)
                if (!definition.isFlip) {
                    views.setTextColor(R.id.widget_text_clock_hour, palette.primaryText)
                    views.setTextColor(R.id.widget_text_clock_minute, palette.primaryText)
                } else {
                    views.setTextColor(R.id.widget_flip_colon, palette.secondaryText)
                }
            } else {
                views.setTextViewTextSize(
                    R.id.widget_text_clock,
                    TypedValue.COMPLEX_UNIT_SP,
                    layoutMode.timeTextSizeSp,
                )
                views.setTextColor(R.id.widget_text_clock, palette.primaryText)
                views.setViewVisibility(
                    R.id.widget_details,
                    if (layoutMode == WidgetLayoutMode.COMPACT) View.GONE else View.VISIBLE,
                )
            }

            if (definition != WidgetDefinition.WEATHER) {
                views.setTextColor(R.id.widget_date_clock, palette.secondaryText)
            }

            val nextAlarm = snapshot.nextAlarm
            val showAlarm = config.showNextAlarmOnClock
            if (showAlarm && nextAlarm != null) {
                val text = if (definition == WidgetDefinition.WEATHER) {
                    "${nextAlarm.timeText} · ${nextAlarm.countdownText}"
                } else {
                    "⏰ ${nextAlarm.timeText}"
                }
                views.setViewVisibility(R.id.widget_next_alarm_label, View.VISIBLE)
                views.setTextViewText(R.id.widget_next_alarm_label, text)
                views.setTextColor(R.id.widget_next_alarm_label, palette.accentColor)
            } else if (showAlarm && definition == WidgetDefinition.WEATHER) {
                views.setViewVisibility(R.id.widget_next_alarm_label, View.VISIBLE)
                views.setTextViewText(
                    R.id.widget_next_alarm_label,
                    if (snapshot.isEnglish) "No alarm" else "無啟用鬧鐘",
                )
                views.setTextColor(R.id.widget_next_alarm_label, palette.secondaryText)
            } else {
                views.setViewVisibility(R.id.widget_next_alarm_label, View.GONE)
            }

            if (appWidgetId != null) {
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    WidgetPendingIntents.openApp(context, requestCode = 10_000 + appWidgetId),
                )
            }
        }

        internal fun updateWithSnapshot(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            definition: WidgetDefinition,
            snapshot: WidgetDataSnapshot,
        ) {
            val config = WidgetStyleStore.load(context, appWidgetId, definition.kind)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val compact = createRemoteViews(context, definition, WidgetLayoutMode.COMPACT, config, snapshot, appWidgetId)
                val expanded = createRemoteViews(context, definition, WidgetLayoutMode.EXPANDED, config, snapshot, appWidgetId)
                val responsive = RemoteViews(
                    mapOf(
                        SizeF(110f, 110f) to compact,
                        SizeF(220f, 110f) to expanded,
                    ),
                )
                appWidgetManager.updateAppWidget(appWidgetId, responsive)
            } else {
                val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                val layoutMode = WidgetLayoutMode.from(
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT),
                )
                val views = createRemoteViews(context, definition, layoutMode, config, snapshot, appWidgetId)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}

class VerticalClockWidgetProvider : BaseClockWidgetProvider(WidgetDefinition.VERTICAL)

class WeatherClockWidgetProvider : BaseClockWidgetProvider(WidgetDefinition.WEATHER)

class DateClockWidgetProvider : BaseClockWidgetProvider(WidgetDefinition.DATE)

class FlipClockWidgetProvider : BaseClockWidgetProvider(WidgetDefinition.FLIP)
