package com.nexalarm.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object WidgetRefreshCoordinator {

    private const val TAG = "WidgetRefresh"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshAllLock = Any()
    private var refreshAllJob: Job? = null
    private var refreshAllPending: Boolean = false

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext ?: context
        synchronized(refreshAllLock) {
            refreshAllPending = true
            if (refreshAllJob?.isActive == true) return
            refreshAllJob = scope.launch {
                while (true) {
                    synchronized(refreshAllLock) {
                        if (!refreshAllPending) {
                            refreshAllJob = null
                            return@launch
                        }
                        refreshAllPending = false
                    }
                    runCatching {
                        refreshAllBlocking(appContext)
                    }.onFailure { error ->
                        Log.w(TAG, "refreshAll failed", error)
                    }
                }
            }
        }
    }

    fun refreshWidgets(context: Context, kind: WidgetKind, appWidgetIds: IntArray) {
        val validIds = WidgetRefreshPolicy.filterValidWidgetIds(appWidgetIds)
        if (validIds.isEmpty()) return
        val appContext = context.applicationContext ?: context
        scope.launch {
            runCatching {
                refreshWidgetsBlocking(appContext, kind, validIds)
            }.onFailure { error ->
                Log.w(TAG, "refreshWidgets($kind, $validIds) failed", error)
            }
        }
    }

    fun refreshWidget(context: Context, appWidgetId: Int) {
        if (appWidgetId == WidgetRefreshPolicy.INVALID_APPWIDGET_ID) return
        val appContext = context.applicationContext ?: context
        scope.launch {
            runCatching {
                refreshWidgetBlocking(appContext, appWidgetId)
            }.onFailure { error ->
                Log.w(TAG, "refreshWidget($appWidgetId) failed", error)
            }
        }
    }

    suspend fun refreshAllBlocking(context: Context) {
        val appContext = context.applicationContext ?: context
        val manager = AppWidgetManager.getInstance(appContext)

        val clockProviderIds = clockProviders.map { (providerClass, definition) ->
            definition to manager.getAppWidgetIds(ComponentName(appContext, providerClass))
        }
        val nextAlarmIds = manager.getAppWidgetIds(ComponentName(appContext, NextAlarmWidgetProvider::class.java))
        val alarmListIds = manager.getAppWidgetIds(ComponentName(appContext, AlarmListWidgetProvider::class.java))
        val groupFocusIds = manager.getAppWidgetIds(ComponentName(appContext, GroupFocusWidgetProvider::class.java))
        val timerNapIds = manager.getAppWidgetIds(ComponentName(appContext, TimerNapWidgetProvider::class.java))

        val allIdArrays = buildList(clockProviderIds.size + 4) {
            clockProviderIds.forEach { add(it.second) }
            add(nextAlarmIds)
            add(alarmListIds)
            add(groupFocusIds)
            add(timerNapIds)
        }
        if (WidgetRefreshPolicy.shouldSkipRefreshAll(allIdArrays)) {
            return
        }

        val snapshot = WidgetSnapshotLoader.load(appContext)

        clockProviderIds.forEach { (definition, ids) ->
            WidgetRefreshPolicy.filterValidWidgetIds(ids).forEach { id ->
                BaseClockWidgetProvider.updateWithSnapshot(
                    context = appContext,
                    appWidgetManager = manager,
                    appWidgetId = id,
                    definition = definition,
                    snapshot = snapshot,
                )
            }
        }

        WidgetRefreshPolicy.filterValidWidgetIds(nextAlarmIds).forEach { id ->
            NextAlarmWidgetProvider.updateWithSnapshot(appContext, manager, id, snapshot)
        }
        WidgetRefreshPolicy.filterValidWidgetIds(alarmListIds).forEach { id ->
            AlarmListWidgetProvider.updateWithSnapshot(appContext, manager, id, snapshot)
        }
        WidgetRefreshPolicy.filterValidWidgetIds(groupFocusIds).forEach { id ->
            GroupFocusWidgetProvider.updateWithSnapshot(appContext, manager, id, snapshot)
        }
        WidgetRefreshPolicy.filterValidWidgetIds(timerNapIds).forEach { id ->
            TimerNapWidgetProvider.updateWithSnapshot(appContext, manager, id, snapshot)
        }
    }

    suspend fun refreshWidgetsBlocking(
        context: Context,
        kind: WidgetKind,
        appWidgetIds: List<Int>,
    ) {
        if (appWidgetIds.isEmpty()) return
        val appContext = context.applicationContext ?: context
        val manager = AppWidgetManager.getInstance(appContext)
        val snapshot = WidgetSnapshotLoader.load(appContext)
        appWidgetIds.forEach { appWidgetId ->
            updateSingleWidget(appContext, manager, appWidgetId, kind, snapshot)
        }
    }

    suspend fun refreshWidgetBlocking(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext ?: context
        val manager = AppWidgetManager.getInstance(appContext)
        val info = manager.getAppWidgetInfo(appWidgetId) ?: return
        val kind = WidgetKind.fromProviderClassName(info.provider?.className)
        val snapshot = WidgetSnapshotLoader.load(appContext)
        updateSingleWidget(appContext, manager, appWidgetId, kind, snapshot)
    }

    private fun updateSingleWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        kind: WidgetKind,
        snapshot: WidgetDataSnapshot,
    ) {
        when (kind) {
            WidgetKind.CLOCK_CLASSIC -> BaseClockWidgetProvider.updateWithSnapshot(context, manager, appWidgetId, WidgetDefinition.CLASSIC, snapshot)
            WidgetKind.CLOCK_VERTICAL -> BaseClockWidgetProvider.updateWithSnapshot(context, manager, appWidgetId, WidgetDefinition.VERTICAL, snapshot)
            WidgetKind.CLOCK_WEATHER -> BaseClockWidgetProvider.updateWithSnapshot(context, manager, appWidgetId, WidgetDefinition.WEATHER, snapshot)
            WidgetKind.CLOCK_DATE -> BaseClockWidgetProvider.updateWithSnapshot(context, manager, appWidgetId, WidgetDefinition.DATE, snapshot)
            WidgetKind.CLOCK_FLIP -> BaseClockWidgetProvider.updateWithSnapshot(context, manager, appWidgetId, WidgetDefinition.FLIP, snapshot)
            WidgetKind.NEXT_ALARM -> NextAlarmWidgetProvider.updateWithSnapshot(context, manager, appWidgetId, snapshot)
            WidgetKind.ALARM_LIST -> AlarmListWidgetProvider.updateWithSnapshot(context, manager, appWidgetId, snapshot)
            WidgetKind.GROUP_FOCUS -> GroupFocusWidgetProvider.updateWithSnapshot(context, manager, appWidgetId, snapshot)
            WidgetKind.TIMER_NAP -> TimerNapWidgetProvider.updateWithSnapshot(context, manager, appWidgetId, snapshot)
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
