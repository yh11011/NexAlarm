package com.nexalarm.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object WidgetRefreshCoordinator {

    private const val TAG = "WidgetRefresh"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                refreshAllBlocking(appContext)
            }.onFailure { error ->
                Log.w(TAG, "refreshAll failed", error)
            }
        }
    }

    fun refreshWidget(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                refreshWidgetBlocking(appContext, appWidgetId)
            }.onFailure { error ->
                Log.w(TAG, "refreshWidget($appWidgetId) failed", error)
            }
        }
    }

    suspend fun refreshAllBlocking(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val snapshot = WidgetSnapshotLoader.load(appContext)

        clockProviders.forEach { (providerClass, definition) ->
            val ids = manager.getAppWidgetIds(ComponentName(appContext, providerClass))
            ids.forEach { id ->
                BaseClockWidgetProvider.updateWithSnapshot(
                    context = appContext,
                    appWidgetManager = manager,
                    appWidgetId = id,
                    definition = definition,
                    snapshot = snapshot,
                )
            }
        }

        manager.getAppWidgetIds(ComponentName(appContext, NextAlarmWidgetProvider::class.java)).forEach { id ->
            NextAlarmWidgetProvider.updateWithSnapshot(appContext, manager, id, snapshot)
        }
        manager.getAppWidgetIds(ComponentName(appContext, AlarmListWidgetProvider::class.java)).forEach { id ->
            AlarmListWidgetProvider.updateWithSnapshot(appContext, manager, id, snapshot)
        }
        manager.getAppWidgetIds(ComponentName(appContext, GroupFocusWidgetProvider::class.java)).forEach { id ->
            GroupFocusWidgetProvider.updateWithSnapshot(appContext, manager, id, snapshot)
        }
        manager.getAppWidgetIds(ComponentName(appContext, TimerNapWidgetProvider::class.java)).forEach { id ->
            TimerNapWidgetProvider.updateWithSnapshot(appContext, manager, id, snapshot)
        }

        WidgetPreviewPublisher.publishAll(appContext, snapshot)
    }

    suspend fun refreshWidgetBlocking(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val info = manager.getAppWidgetInfo(appWidgetId) ?: return
        val kind = WidgetKind.fromProviderClassName(info.provider?.className)
        val snapshot = WidgetSnapshotLoader.load(appContext)

        when (kind) {
            WidgetKind.CLOCK_CLASSIC -> BaseClockWidgetProvider.updateWithSnapshot(appContext, manager, appWidgetId, WidgetDefinition.CLASSIC, snapshot)
            WidgetKind.CLOCK_VERTICAL -> BaseClockWidgetProvider.updateWithSnapshot(appContext, manager, appWidgetId, WidgetDefinition.VERTICAL, snapshot)
            WidgetKind.CLOCK_WEATHER -> BaseClockWidgetProvider.updateWithSnapshot(appContext, manager, appWidgetId, WidgetDefinition.WEATHER, snapshot)
            WidgetKind.CLOCK_DATE -> BaseClockWidgetProvider.updateWithSnapshot(appContext, manager, appWidgetId, WidgetDefinition.DATE, snapshot)
            WidgetKind.CLOCK_FLIP -> BaseClockWidgetProvider.updateWithSnapshot(appContext, manager, appWidgetId, WidgetDefinition.FLIP, snapshot)
            WidgetKind.NEXT_ALARM -> NextAlarmWidgetProvider.updateWithSnapshot(appContext, manager, appWidgetId, snapshot)
            WidgetKind.ALARM_LIST -> AlarmListWidgetProvider.updateWithSnapshot(appContext, manager, appWidgetId, snapshot)
            WidgetKind.GROUP_FOCUS -> GroupFocusWidgetProvider.updateWithSnapshot(appContext, manager, appWidgetId, snapshot)
            WidgetKind.TIMER_NAP -> TimerNapWidgetProvider.updateWithSnapshot(appContext, manager, appWidgetId, snapshot)
        }
    }

    private val clockProviders: List<Pair<Class<out BaseClockWidgetProvider>, WidgetDefinition>> = listOf(
        ClockWidgetProvider::class.java to WidgetDefinition.CLASSIC,
        VerticalClockWidgetProvider::class.java to WidgetDefinition.VERTICAL,
        WeatherClockWidgetProvider::class.java to WidgetDefinition.WEATHER,
        DateClockWidgetProvider::class.java to WidgetDefinition.DATE,
        FlipClockWidgetProvider::class.java to WidgetDefinition.FLIP,
    )
}
