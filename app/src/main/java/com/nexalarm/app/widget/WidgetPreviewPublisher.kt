package com.nexalarm.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.Log
import android.widget.RemoteViews

internal object WidgetPreviewPublisher {

    fun publishAll(
        context: Context,
        snapshot: WidgetDataSnapshot = WidgetDataSnapshot.samplePreview(),
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return

        val manager = AppWidgetManager.getInstance(context)
        val previewSnapshot = if (snapshot.nextAlarm != null || snapshot.alarms.isNotEmpty()) {
            snapshot
        } else {
            WidgetDataSnapshot.samplePreview(snapshot.isEnglish)
        }

        val previews: List<Pair<Class<*>, RemoteViews>> = listOf(
            ClockWidgetProvider::class.java to BaseClockWidgetProvider.createRemoteViews(
                context,
                WidgetDefinition.CLASSIC,
                WidgetLayoutMode.EXPANDED,
                WidgetConfig.defaultFor(WidgetKind.CLOCK_CLASSIC),
                previewSnapshot,
            ),
            VerticalClockWidgetProvider::class.java to BaseClockWidgetProvider.createRemoteViews(
                context,
                WidgetDefinition.VERTICAL,
                WidgetLayoutMode.EXPANDED,
                WidgetConfig.defaultFor(WidgetKind.CLOCK_VERTICAL),
                previewSnapshot,
            ),
            WeatherClockWidgetProvider::class.java to BaseClockWidgetProvider.createRemoteViews(
                context,
                WidgetDefinition.WEATHER,
                WidgetLayoutMode.EXPANDED,
                WidgetConfig.defaultFor(WidgetKind.CLOCK_WEATHER),
                previewSnapshot,
            ),
            DateClockWidgetProvider::class.java to BaseClockWidgetProvider.createRemoteViews(
                context,
                WidgetDefinition.DATE,
                WidgetLayoutMode.EXPANDED,
                WidgetConfig.defaultFor(WidgetKind.CLOCK_DATE),
                previewSnapshot,
            ),
            FlipClockWidgetProvider::class.java to BaseClockWidgetProvider.createRemoteViews(
                context,
                WidgetDefinition.FLIP,
                WidgetLayoutMode.EXPANDED,
                WidgetConfig.defaultFor(WidgetKind.CLOCK_FLIP),
                previewSnapshot,
            ),
            NextAlarmWidgetProvider::class.java to NextAlarmWidgetProvider.createRemoteViews(
                context,
                compact = false,
                config = WidgetConfig.defaultFor(WidgetKind.NEXT_ALARM),
                snapshot = previewSnapshot,
            ),
            AlarmListWidgetProvider::class.java to AlarmListWidgetProvider.createCardRemoteViews(
                context,
                config = WidgetConfig.defaultFor(WidgetKind.ALARM_LIST),
                snapshot = previewSnapshot,
            ),
            GroupFocusWidgetProvider::class.java to GroupFocusWidgetProvider.createRemoteViews(
                context,
                compact = false,
                config = WidgetConfig.defaultFor(WidgetKind.GROUP_FOCUS),
                snapshot = previewSnapshot,
            ),
            TimerNapWidgetProvider::class.java to TimerNapWidgetProvider.createRemoteViews(
                context,
                config = WidgetConfig.defaultFor(WidgetKind.TIMER_NAP),
                snapshot = previewSnapshot,
            ),
        )

        previews.forEach { (providerClass, views) ->
            runCatching {
                manager.setWidgetPreview(
                    ComponentName(context, providerClass),
                    AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                    views,
                )
            }.onFailure { error ->
                Log.w(TAG, "Unable to publish preview for ${providerClass.simpleName}", error)
            }
        }
    }

    private const val TAG = "WidgetPreview"
}
