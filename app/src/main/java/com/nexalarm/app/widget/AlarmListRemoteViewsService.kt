package com.nexalarm.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.nexalarm.app.R
import kotlinx.coroutines.runBlocking

class AlarmListRemoteViewsService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        return AlarmListRemoteViewsFactory(applicationContext, appWidgetId)
    }
}

private class AlarmListRemoteViewsFactory(
    private val context: Context,
    private val appWidgetId: Int,
) : RemoteViewsService.RemoteViewsFactory {

    private var items: List<AlarmListItemSnapshot> = emptyList()
    private var isEnglish: Boolean = false
    private var palette: WidgetPalette = WidgetThemeRenderer.resolvePalette(
        context,
        WidgetConfig.defaultFor(WidgetKind.ALARM_LIST),
    )

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        val snapshot = runBlocking { WidgetSnapshotLoader.load(context) }
        items = snapshot.alarms
        isEnglish = snapshot.isEnglish
        val config = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetStyleStore.load(context, appWidgetId, WidgetKind.ALARM_LIST)
        } else {
            WidgetConfig.defaultFor(WidgetKind.ALARM_LIST)
        }
        palette = WidgetThemeRenderer.resolvePalette(context, config)
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val item = items.getOrNull(position) ?: return RemoteViews(context.packageName, R.layout.widget_alarm_list_item)
        return RemoteViews(context.packageName, R.layout.widget_alarm_list_item).apply {
            setInt(R.id.widget_item_root, "setBackgroundResource", palette.chipBgDrawable)
            setTextViewText(R.id.widget_item_time, item.timeText)
            setTextColor(R.id.widget_item_time, if (item.isEnabled) palette.primaryText else palette.secondaryText)
            setTextViewText(R.id.widget_item_title, item.title)
            setTextColor(R.id.widget_item_title, if (item.isEnabled) palette.primaryText else palette.secondaryText)
            setTextViewText(R.id.widget_item_sub, item.subtitle)
            setTextColor(R.id.widget_item_sub, palette.secondaryText)
            setTextViewText(
                R.id.widget_item_toggle,
                if (item.isEnabled) (if (isEnglish) "ON" else "開") else (if (isEnglish) "OFF" else "關"),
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
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = items.getOrNull(position)?.alarmId ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
