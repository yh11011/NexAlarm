package com.nexalarm.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.Log
import android.widget.RemoteViews
import com.nexalarm.app.BuildConfig
import com.nexalarm.app.data.SettingsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale

internal object WidgetPreviewPublisher {

    private const val TAG = "WidgetPreview"
    private const val PREFS_NAME = "widget_preview_meta"
    private const val KEY_LAST_PUBLISHED = "last_published_key"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun publishIfNeededAsync(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val appContext = context.applicationContext ?: context
        scope.launch {
            runCatching {
                publishIfNeeded(appContext)
            }.onFailure { error ->
                Log.w(TAG, "Background widget preview publish failed", error)
            }
        }
    }

    fun publishIfNeeded(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return false
        val appContext = context.applicationContext ?: context
        val isEnglish = SettingsManager(appContext).isEnglish
        val currentKey = WidgetRefreshPolicy.previewDedupKey(
            versionCode = BuildConfig.VERSION_CODE.toLong(),
            isEnglish = isEnglish,
            systemLocaleTag = Locale.getDefault().toLanguageTag(),
        )
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastKey = prefs.getString(KEY_LAST_PUBLISHED, null)
        if (!WidgetRefreshPolicy.shouldPublishPreviews(Build.VERSION.SDK_INT, lastKey, currentKey)) {
            return false
        }
        val published = publishAll(appContext, WidgetDataSnapshot.samplePreview(isEnglish = isEnglish))
        if (published) {
            prefs.edit().putString(KEY_LAST_PUBLISHED, currentKey).apply()
        }
        return published
    }

    fun publishAll(
        context: Context,
        snapshot: WidgetDataSnapshot = WidgetDataSnapshot.samplePreview(),
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return false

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

        var allSucceeded = true
        previews.forEach { (providerClass, views) ->
            runCatching {
                manager.setWidgetPreview(
                    ComponentName(context, providerClass),
                    AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                    views,
                )
            }.onFailure { error ->
                allSucceeded = false
                Log.w(TAG, "Unable to publish preview for ${providerClass.simpleName}", error)
            }
        }
        return allSucceeded
    }
}
