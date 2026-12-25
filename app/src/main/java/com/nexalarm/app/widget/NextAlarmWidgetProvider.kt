package com.nexalarm.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.nexalarm.app.R

class NextAlarmWidgetProvider : AppWidgetProvider() {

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
            compact: Boolean,
            config: WidgetConfig,
            snapshot: WidgetDataSnapshot,
            appWidgetId: Int? = null,
        ): RemoteViews {
            val layoutId = if (compact) R.layout.widget_next_alarm_compact else R.layout.widget_next_alarm_expanded
            return RemoteViews(context.packageName, layoutId).also { views ->
                val palette = WidgetThemeRenderer.resolvePalette(context, config)
                WidgetThemeRenderer.applyCardSurface(views, palette)

                val isEn = snapshot.isEnglish
                views.setTextViewText(
                    R.id.widget_next_header,
                    if (isEn) "Next Alarm" else "下一個鬧鐘",
                )
                views.setTextColor(R.id.widget_next_header, palette.secondaryText)
                views.setInt(R.id.widget_next_icon, "setColorFilter", palette.accentColor)

                val next = snapshot.nextAlarm
                if (next != null) {
                    views.setTextViewText(R.id.widget_next_time, next.timeText)
                    views.setTextColor(R.id.widget_next_time, palette.primaryText)
                    views.setTextViewText(R.id.widget_next_title, next.title)
                    views.setTextColor(R.id.widget_next_title, palette.primaryText)
                    views.setTextViewText(R.id.widget_next_countdown, next.countdownText)
                    views.setTextColor(R.id.widget_next_countdown, palette.accentColor)
                } else {
                    views.setTextViewText(R.id.widget_next_time, "--:--")
                    views.setTextColor(R.id.widget_next_time, palette.secondaryText)
                    views.setTextViewText(
                        R.id.widget_next_title,
                        if (isEn) "No active alarm" else "目前沒有啟用鬧鐘",
                    )
                    views.setTextColor(R.id.widget_next_title, palette.secondaryText)
                    views.setTextViewText(
                        R.id.widget_next_countdown,
                        if (isEn) "Tap to add" else "點擊建立鬧鐘",
                    )
                    views.setTextColor(R.id.widget_next_countdown, palette.accentColor)
                }

                if (!compact) {
                    views.setTextViewText(R.id.widget_next_add, if (isEn) "+ Add" else "+ 新增")
                    views.setInt(R.id.widget_next_add, "setBackgroundResource", palette.chipBgDrawable)
                    views.setTextColor(R.id.widget_next_add, palette.primaryText)

                    if (next != null) {
                        views.setViewVisibility(R.id.widget_next_toggle, View.VISIBLE)
                        views.setTextViewText(
                            R.id.widget_next_toggle,
                            if (isEn) "ON" else "已開啟",
                        )
                        views.setInt(R.id.widget_next_toggle, "setBackgroundResource", palette.activeChipBgDrawable)
                        views.setTextColor(R.id.widget_next_toggle, palette.onAccentText)
                    } else {
                        views.setViewVisibility(R.id.widget_next_toggle, View.GONE)
                    }
                }

                if (appWidgetId != null) {
                    views.setOnClickPendingIntent(
                        R.id.widget_root,
                        WidgetPendingIntents.openApp(context, 20_000 + appWidgetId),
                    )
                    if (!compact) {
                        views.setOnClickPendingIntent(
                            R.id.widget_next_add,
                            WidgetPendingIntents.openAddAlarm(context, 21_000 + appWidgetId),
                        )
                        if (next != null) {
                            views.setOnClickPendingIntent(
                                R.id.widget_next_toggle,
                                WidgetPendingIntents.toggleAlarm(context, next.alarmId, 22_000 + appWidgetId),
                            )
                        }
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
            val config = WidgetStyleStore.load(context, appWidgetId, WidgetKind.NEXT_ALARM)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val compact = createRemoteViews(context, true, config, snapshot, appWidgetId)
                val expanded = createRemoteViews(context, false, config, snapshot, appWidgetId)
                appWidgetManager.updateAppWidget(
                    appWidgetId,
                    RemoteViews(
                        mapOf(
                            SizeF(110f, 110f) to compact,
                            SizeF(220f, 110f) to expanded,
                        ),
                    ),
                )
            } else {
                val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                val mode = WidgetLayoutMode.from(
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT),
                )
                appWidgetManager.updateAppWidget(
                    appWidgetId,
                    createRemoteViews(context, mode == WidgetLayoutMode.COMPACT, config, snapshot, appWidgetId),
                )
            }
        }
    }
}
