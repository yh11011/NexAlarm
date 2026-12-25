package com.nexalarm.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import com.nexalarm.app.R

class AlarmListWidgetProvider : AppWidgetProvider() {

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
        /**
         * Swipe-Safe 分頁小卡（2×2 / 4×2）：無垂直 ListView，避免與 HyperOS 4 / One UI 堆疊上下滑動手勢衝突。
         */
        internal fun createCardRemoteViews(
            context: Context,
            config: WidgetConfig,
            snapshot: WidgetDataSnapshot,
            appWidgetId: Int? = null,
        ): RemoteViews = RemoteViews(context.packageName, R.layout.widget_alarm_list_card).also { views ->
            val palette = WidgetThemeRenderer.resolvePalette(context, config)
            WidgetThemeRenderer.applyCardSurface(views, palette)

            val isEn = snapshot.isEnglish
            val alarms = snapshot.alarms
            val totalPages = ((alarms.size + 1) / 2).coerceAtLeast(1)
            val page = config.alarmListPage.coerceIn(0, totalPages - 1)
            val pageItems = alarms.drop(page * 2).take(2)

            val headerText = if (isEn) {
                "Alarms · ${snapshot.enabledAlarmCount} on" + if (totalPages > 1) " (${page + 1}/$totalPages)" else ""
            } else {
                "鬧鐘 · ${snapshot.enabledAlarmCount} 啟用" + if (totalPages > 1) " (${page + 1}/$totalPages)" else ""
            }
            views.setTextViewText(R.id.widget_list_header, headerText)
            views.setTextColor(R.id.widget_list_header, palette.secondaryText)

            val showPager = totalPages > 1
            views.setViewVisibility(R.id.widget_list_prev, if (showPager) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_list_next, if (showPager) View.VISIBLE else View.GONE)
            views.setInt(R.id.widget_list_prev, "setBackgroundResource", palette.chipBgDrawable)
            views.setInt(R.id.widget_list_next, "setBackgroundResource", palette.chipBgDrawable)
            views.setTextColor(R.id.widget_list_prev, palette.primaryText)
            views.setTextColor(R.id.widget_list_next, palette.primaryText)

            views.setInt(R.id.widget_list_add, "setBackgroundResource", palette.activeChipBgDrawable)
            views.setTextColor(R.id.widget_list_add, palette.onAccentText)

            if (pageItems.isEmpty()) {
                views.setViewVisibility(R.id.widget_list_empty, View.VISIBLE)
                views.setTextViewText(
                    R.id.widget_list_empty,
                    if (isEn) "No alarms yet. Tap + to create." else "尚無鬧鐘，點擊右上角 + 建立",
                )
                views.setTextColor(R.id.widget_list_empty, palette.secondaryText)
                views.setViewVisibility(R.id.widget_row_1, View.GONE)
                views.setViewVisibility(R.id.widget_row_2, View.GONE)
            } else {
                views.setViewVisibility(R.id.widget_list_empty, View.GONE)
                bindCardRow(
                    context = context,
                    views = views,
                    palette = palette,
                    item = pageItems.getOrNull(0),
                    isEn = isEn,
                    rowId = R.id.widget_row_1,
                    timeId = R.id.widget_row_1_time,
                    titleId = R.id.widget_row_1_title,
                    subId = R.id.widget_row_1_sub,
                    toggleId = R.id.widget_row_1_toggle,
                    appWidgetId = appWidgetId,
                    rowIndex = 0,
                )
                bindCardRow(
                    context = context,
                    views = views,
                    palette = palette,
                    item = pageItems.getOrNull(1),
                    isEn = isEn,
                    rowId = R.id.widget_row_2,
                    timeId = R.id.widget_row_2_time,
                    titleId = R.id.widget_row_2_title,
                    subId = R.id.widget_row_2_sub,
                    toggleId = R.id.widget_row_2_toggle,
                    appWidgetId = appWidgetId,
                    rowIndex = 1,
                )
            }

            if (appWidgetId != null) {
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    WidgetPendingIntents.openApp(context, 30_000 + appWidgetId),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_list_add,
                    WidgetPendingIntents.openAddAlarm(context, 31_000 + appWidgetId),
                )
                if (showPager) {
                    views.setOnClickPendingIntent(
                        R.id.widget_list_prev,
                        WidgetPendingIntents.alarmListPage(context, appWidgetId, -1, 32_000 + appWidgetId),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_list_next,
                        WidgetPendingIntents.alarmListPage(context, appWidgetId, +1, 33_000 + appWidgetId),
                    )
                }
            }
        }

        private fun bindCardRow(
            context: Context,
            views: RemoteViews,
            palette: WidgetPalette,
            item: AlarmListItemSnapshot?,
            isEn: Boolean,
            rowId: Int,
            timeId: Int,
            titleId: Int,
            subId: Int,
            toggleId: Int,
            appWidgetId: Int?,
            rowIndex: Int,
        ) {
            if (item == null) {
                views.setViewVisibility(rowId, View.GONE)
                return
            }
            views.setViewVisibility(rowId, View.VISIBLE)
            views.setInt(rowId, "setBackgroundResource", palette.chipBgDrawable)
            views.setTextViewText(timeId, item.timeText)
            views.setTextColor(timeId, if (item.isEnabled) palette.primaryText else palette.secondaryText)
            views.setTextViewText(titleId, item.title)
            views.setTextColor(titleId, if (item.isEnabled) palette.primaryText else palette.secondaryText)
            views.setTextViewText(subId, item.subtitle)
            views.setTextColor(subId, palette.secondaryText)

            views.setTextViewText(
                toggleId,
                if (item.isEnabled) (if (isEn) "ON" else "開") else (if (isEn) "OFF" else "關"),
            )
            views.setInt(
                toggleId,
                "setBackgroundResource",
                if (item.isEnabled) palette.activeChipBgDrawable else palette.chipBgDrawable,
            )
            views.setTextColor(toggleId, if (item.isEnabled) palette.onAccentText else palette.secondaryText)

            if (appWidgetId != null) {
                views.setOnClickPendingIntent(
                    toggleId,
                    WidgetPendingIntents.toggleAlarm(
                        context = context,
                        alarmId = item.alarmId,
                        requestCode = 34_000 + appWidgetId * 10 + rowIndex,
                    ),
                )
            }
        }

        /**
         * 4×3 / 4×4 大卡捲動列表：API 31+ 使用 RemoteCollectionItems，低版本使用 RemoteViewsService。
         */
        @RequiresApi(Build.VERSION_CODES.S)
        internal fun createScrollableRemoteViewsS(
            context: Context,
            config: WidgetConfig,
            snapshot: WidgetDataSnapshot,
            appWidgetId: Int,
        ): RemoteViews = RemoteViews(context.packageName, R.layout.widget_alarm_list).also { views ->
            val palette = WidgetThemeRenderer.resolvePalette(context, config)
            WidgetThemeRenderer.applyCardSurface(views, palette)

            val isEn = snapshot.isEnglish
            views.setTextViewText(
                R.id.widget_list_header,
                if (isEn) "My Alarms · ${snapshot.enabledAlarmCount} active" else "我的鬧鐘 · ${snapshot.enabledAlarmCount} 啟用",
            )
            views.setTextColor(R.id.widget_list_header, palette.primaryText)
            views.setInt(R.id.widget_list_add, "setBackgroundResource", palette.activeChipBgDrawable)
            views.setTextColor(R.id.widget_list_add, palette.onAccentText)

            views.setEmptyView(R.id.widget_alarm_listview, R.id.widget_list_empty)
            views.setTextViewText(
                R.id.widget_list_empty,
                if (isEn) "No alarms yet. Tap + to create." else "尚無鬧鐘，點擊 + 建立",
            )
            views.setTextColor(R.id.widget_list_empty, palette.secondaryText)

            val builder = RemoteViews.RemoteCollectionItems.Builder()
            snapshot.alarms.forEach { item ->
                val itemView = RemoteViews(context.packageName, R.layout.widget_alarm_list_item).apply {
                    setInt(R.id.widget_item_root, "setBackgroundResource", palette.chipBgDrawable)
                    setTextViewText(R.id.widget_item_time, item.timeText)
                    setTextColor(R.id.widget_item_time, if (item.isEnabled) palette.primaryText else palette.secondaryText)
                    setTextViewText(R.id.widget_item_title, item.title)
                    setTextColor(R.id.widget_item_title, if (item.isEnabled) palette.primaryText else palette.secondaryText)
                    setTextViewText(R.id.widget_item_sub, item.subtitle)
                    setTextColor(R.id.widget_item_sub, palette.secondaryText)
                    setTextViewText(
                        R.id.widget_item_toggle,
                        if (item.isEnabled) (if (isEn) "ON" else "開") else (if (isEn) "OFF" else "關"),
                    )
                    setInt(
                        R.id.widget_item_toggle,
                        "setBackgroundResource",
                        if (item.isEnabled) palette.activeChipBgDrawable else palette.chipBgDrawable,
                    )
                    setTextColor(
                        R.id.widget_item_toggle,
                        if (item.isEnabled) palette.onAccentText else palette.secondaryText,
                    )
                    val fillIntent = Intent().apply {
                        action = WidgetActionReceiver.ACTION_TOGGLE_ALARM
                        putExtra(WidgetActionReceiver.EXTRA_ALARM_ID, item.alarmId)
                    }
                    setOnClickFillInIntent(R.id.widget_item_toggle, fillIntent)
                    setOnClickFillInIntent(R.id.widget_item_root, fillIntent)
                }
                builder.addItem(item.alarmId, itemView)
            }
            builder.setHasStableIds(true).setViewTypeCount(1)
            views.setRemoteAdapter(R.id.widget_alarm_listview, builder.build())
            views.setPendingIntentTemplate(
                R.id.widget_alarm_listview,
                WidgetPendingIntents.broadcastTemplate(context, 38_000 + appWidgetId),
            )
            views.setOnClickPendingIntent(
                R.id.widget_list_add,
                WidgetPendingIntents.openAddAlarm(context, 31_000 + appWidgetId),
            )
        }

        private fun createScrollableLegacyViews(
            context: Context,
            config: WidgetConfig,
            snapshot: WidgetDataSnapshot,
            appWidgetId: Int,
        ): RemoteViews = RemoteViews(context.packageName, R.layout.widget_alarm_list).also { views ->
            val palette = WidgetThemeRenderer.resolvePalette(context, config)
            WidgetThemeRenderer.applyCardSurface(views, palette)

            val isEn = snapshot.isEnglish
            views.setTextViewText(
                R.id.widget_list_header,
                if (isEn) "My Alarms · ${snapshot.enabledAlarmCount} active" else "我的鬧鐘 · ${snapshot.enabledAlarmCount} 啟用",
            )
            views.setTextColor(R.id.widget_list_header, palette.primaryText)
            views.setEmptyView(R.id.widget_alarm_listview, R.id.widget_list_empty)
            val serviceIntent = Intent(context, AlarmListRemoteViewsService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            @Suppress("DEPRECATION")
            views.setRemoteAdapter(R.id.widget_alarm_listview, serviceIntent)
            views.setPendingIntentTemplate(
                R.id.widget_alarm_listview,
                WidgetPendingIntents.broadcastTemplate(context, 38_000 + appWidgetId),
            )
            views.setOnClickPendingIntent(
                R.id.widget_list_add,
                WidgetPendingIntents.openAddAlarm(context, 31_000 + appWidgetId),
            )
        }

        internal fun updateWithSnapshot(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            snapshot: WidgetDataSnapshot,
        ) {
            val config = WidgetStyleStore.load(context, appWidgetId, WidgetKind.ALARM_LIST)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val cardView = createCardRemoteViews(context, config, snapshot, appWidgetId)
                val scrollView = createScrollableRemoteViewsS(context, config, snapshot, appWidgetId)
                appWidgetManager.updateAppWidget(
                    appWidgetId,
                    RemoteViews(
                        mapOf(
                            SizeF(110f, 110f) to cardView,
                            SizeF(220f, 110f) to cardView,
                            SizeF(220f, 200f) to scrollView,
                        ),
                    ),
                )
            } else {
                val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                val mode = WidgetLayoutMode.from(
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT),
                )
                if (mode.isScrollableList) {
                    appWidgetManager.updateAppWidget(
                        appWidgetId,
                        createScrollableLegacyViews(context, config, snapshot, appWidgetId),
                    )
                    @Suppress("DEPRECATION")
                    appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_alarm_listview)
                } else {
                    appWidgetManager.updateAppWidget(
                        appWidgetId,
                        createCardRemoteViews(context, config, snapshot, appWidgetId),
                    )
                }
            }
        }
    }
}
