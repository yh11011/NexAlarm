package com.nexalarm.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.nexalarm.app.R

class TimerNapWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        WidgetRefreshCoordinator.refreshAll(context)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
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
            config: WidgetConfig,
            snapshot: WidgetDataSnapshot,
            appWidgetId: Int? = null,
        ): RemoteViews {
            val palette = WidgetThemeRenderer.resolvePalette(context, config)
            val isEn = snapshot.isEnglish
            val timer = snapshot.timer

            return if (timer.isActive) {
                RemoteViews(context.packageName, R.layout.widget_timer_nap_running).also { views ->
                    WidgetThemeRenderer.applyCardSurface(views, palette)

                    views.setTextViewText(
                        R.id.widget_timer_status,
                        if (timer.isRunning) {
                            if (isEn) "Timer running" else "倒數計時中"
                        } else {
                            if (isEn) "Timer paused" else "計時已暫停"
                        },
                    )
                    views.setTextColor(R.id.widget_timer_status, palette.accentColor)

                    if (timer.isRunning) {
                        views.setViewVisibility(R.id.widget_timer_chronometer, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_timer_paused_text, View.GONE)
                        val base = SystemClock.elapsedRealtime() + timer.remainingSec * 1000L
                        views.setChronometer(R.id.widget_timer_chronometer, base, null, true)
                        views.setChronometerCountDown(R.id.widget_timer_chronometer, true)
                        views.setTextColor(R.id.widget_timer_chronometer, palette.primaryText)
                    } else {
                        views.setViewVisibility(R.id.widget_timer_chronometer, View.GONE)
                        views.setViewVisibility(R.id.widget_timer_paused_text, View.VISIBLE)
                        views.setTextViewText(
                            R.id.widget_timer_paused_text,
                            WidgetSnapshotMath.formatTimerClock(timer.remainingSec),
                        )
                        views.setTextColor(R.id.widget_timer_paused_text, palette.primaryText)
                    }

                    views.setTextViewText(
                        R.id.widget_timer_toggle,
                        if (timer.isRunning) (if (isEn) "Pause" else "暫停") else (if (isEn) "Resume" else "繼續"),
                    )
                    views.setInt(R.id.widget_timer_toggle, "setBackgroundResource", palette.activeChipBgDrawable)
                    views.setTextColor(R.id.widget_timer_toggle, palette.onAccentText)

                    views.setTextViewText(R.id.widget_timer_add_min, if (isEn) "+1m" else "+1 分")
                    views.setInt(R.id.widget_timer_add_min, "setBackgroundResource", palette.chipBgDrawable)
                    views.setTextColor(R.id.widget_timer_add_min, palette.primaryText)

                    views.setTextViewText(R.id.widget_timer_reset, if (isEn) "Reset" else "重設")
                    views.setInt(R.id.widget_timer_reset, "setBackgroundResource", palette.chipBgDrawable)
                    views.setTextColor(R.id.widget_timer_reset, palette.primaryText)

                    if (appWidgetId != null) {
                        views.setOnClickPendingIntent(
                            R.id.widget_root,
                            WidgetPendingIntents.openTimerTab(context, 50_000 + appWidgetId),
                        )
                        views.setOnClickPendingIntent(
                            R.id.widget_timer_toggle,
                            WidgetPendingIntents.timerControl(
                                context,
                                WidgetActionReceiver.ACTION_TIMER_TOGGLE,
                                51_000 + appWidgetId,
                            ),
                        )
                        views.setOnClickPendingIntent(
                            R.id.widget_timer_add_min,
                            WidgetPendingIntents.timerControl(
                                context,
                                WidgetActionReceiver.ACTION_TIMER_ADD_MINUTE,
                                52_000 + appWidgetId,
                            ),
                        )
                        views.setOnClickPendingIntent(
                            R.id.widget_timer_reset,
                            WidgetPendingIntents.timerControl(
                                context,
                                WidgetActionReceiver.ACTION_TIMER_RESET,
                                53_000 + appWidgetId,
                            ),
                        )
                    }
                }
            } else {
                RemoteViews(context.packageName, R.layout.widget_timer_nap_idle).also { views ->
                    WidgetThemeRenderer.applyCardSurface(views, palette)

                    val header = when (config.napActionMode) {
                        NapActionMode.TIMER -> if (isEn) "Quick Timer · Live" else "快速計時 · 聯動實況窗"
                        NapActionMode.ONE_TIME_ALARM -> if (isEn) "Quick Nap Alarm" else "一鍵午休鬧鐘"
                    }
                    views.setTextViewText(R.id.widget_timer_header, header)
                    views.setTextColor(R.id.widget_timer_header, palette.secondaryText)
                    views.setInt(R.id.widget_timer_icon, "setColorFilter", palette.accentColor)

                    views.setTextViewText(R.id.widget_timer_open, if (isEn) "Custom" else "自訂")
                    views.setInt(R.id.widget_timer_open, "setBackgroundResource", palette.chipBgDrawable)
                    views.setTextColor(R.id.widget_timer_open, palette.primaryText)

                    val presets = config.effectivePresets
                    val btnIds = listOf(R.id.widget_nap_btn_1, R.id.widget_nap_btn_2, R.id.widget_nap_btn_3)
                    btnIds.forEachIndexed { idx, btnId ->
                        val minutes = presets.getOrNull(idx)
                        if (minutes == null) {
                            views.setViewVisibility(btnId, View.GONE)
                        } else {
                            views.setViewVisibility(btnId, View.VISIBLE)
                            val label = if (isEn) "${minutes}m" else "${minutes} 分"
                            views.setTextViewText(btnId, label)
                            val highlighted = idx == 1
                            views.setInt(
                                btnId,
                                "setBackgroundResource",
                                if (highlighted) palette.activeChipBgDrawable else palette.chipBgDrawable,
                            )
                            views.setTextColor(
                                btnId,
                                if (highlighted) palette.onAccentText else palette.primaryText,
                            )
                            if (appWidgetId != null) {
                                views.setOnClickPendingIntent(
                                    btnId,
                                    WidgetPendingIntents.startNapOrTimer(
                                        context = context,
                                        appWidgetId = appWidgetId,
                                        minutes = minutes,
                                        requestCode = 54_000 + appWidgetId * 10 + idx,
                                    ),
                                )
                            }
                        }
                    }

                    if (appWidgetId != null) {
                        views.setOnClickPendingIntent(
                            R.id.widget_root,
                            WidgetPendingIntents.openTimerTab(context, 50_000 + appWidgetId),
                        )
                        views.setOnClickPendingIntent(
                            R.id.widget_timer_open,
                            WidgetPendingIntents.openTimerTab(context, 58_000 + appWidgetId),
                        )
                    }
                }
            }
        }

        internal fun updateWithSnapshot(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            snapshot: WidgetDataSnapshot,
        ) {
            val config = WidgetStyleStore.load(context, appWidgetId, WidgetKind.TIMER_NAP)
            appWidgetManager.updateAppWidget(
                appWidgetId,
                createRemoteViews(context, config, snapshot, appWidgetId),
            )
        }
    }
}
