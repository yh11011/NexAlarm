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

class GroupFocusWidgetProvider : AppWidgetProvider() {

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
            val layoutId = if (compact) R.layout.widget_group_focus_compact else R.layout.widget_group_focus_expanded
            return RemoteViews(context.packageName, layoutId).also { views ->
                val palette = WidgetThemeRenderer.resolvePalette(context, config)
                WidgetThemeRenderer.applyCardSurface(views, palette)

                val isEn = snapshot.isEnglish
                val focusActive = snapshot.isFocusModeActive
                val focusText = if (isEn) {
                    if (focusActive) "Focus · ON" else "Focus · OFF"
                } else {
                    if (focusActive) "專注模式 · 開" else "專注模式 · 關"
                }
                views.setTextViewText(R.id.widget_focus_btn, focusText)
                views.setInt(
                    R.id.widget_focus_btn,
                    "setBackgroundResource",
                    if (focusActive) palette.activeChipBgDrawable else palette.chipBgDrawable,
                )
                views.setTextColor(
                    R.id.widget_focus_btn,
                    if (focusActive) palette.onAccentText else palette.primaryText,
                )

                val displayedFolders = selectFolders(snapshot.folders, config.pinnedFolderId, if (compact) 1 else 3)

                if (compact) {
                    val f1 = displayedFolders.firstOrNull()
                    if (f1 != null) {
                        views.setViewVisibility(R.id.widget_folder_1, View.VISIBLE)
                        bindFolderTile(
                            context = context,
                            views = views,
                            palette = palette,
                            folder = f1,
                            isEn = isEn,
                            containerId = R.id.widget_folder_1,
                            nameId = R.id.widget_folder_1_name,
                            metaId = R.id.widget_folder_1_meta,
                            appWidgetId = appWidgetId,
                            slot = 0,
                        )
                    } else {
                        views.setViewVisibility(R.id.widget_folder_1, View.VISIBLE)
                        views.setInt(R.id.widget_folder_1, "setBackgroundResource", palette.chipBgDrawable)
                        views.setTextViewText(R.id.widget_folder_1_name, if (isEn) "No groups" else "無群組")
                        views.setTextColor(R.id.widget_folder_1_name, palette.secondaryText)
                        views.setTextViewText(R.id.widget_folder_1_meta, if (isEn) "Tap to open" else "點擊管理")
                        views.setTextColor(R.id.widget_folder_1_meta, palette.secondaryText)
                    }
                } else {
                    views.setTextViewText(
                        R.id.widget_group_header,
                        if (isEn) "Groups & Focus" else "群組與專注",
                    )
                    views.setTextColor(R.id.widget_group_header, palette.secondaryText)

                    if (displayedFolders.isEmpty()) {
                        views.setViewVisibility(R.id.widget_group_empty, View.VISIBLE)
                        views.setTextViewText(
                            R.id.widget_group_empty,
                            if (isEn) "No alarm groups yet" else "尚未建立鬧鐘群組",
                        )
                        views.setTextColor(R.id.widget_group_empty, palette.secondaryText)
                        views.setViewVisibility(R.id.widget_folder_row, View.GONE)
                    } else {
                        views.setViewVisibility(R.id.widget_group_empty, View.GONE)
                        views.setViewVisibility(R.id.widget_folder_row, View.VISIBLE)
                        val slots = listOf(
                            Triple(R.id.widget_folder_1, R.id.widget_folder_1_name, R.id.widget_folder_1_meta),
                            Triple(R.id.widget_folder_2, R.id.widget_folder_2_name, R.id.widget_folder_2_meta),
                            Triple(R.id.widget_folder_3, R.id.widget_folder_3_name, R.id.widget_folder_3_meta),
                        )
                        slots.forEachIndexed { index, (containerId, nameId, metaId) ->
                            val folder = displayedFolders.getOrNull(index)
                            if (folder == null) {
                                views.setViewVisibility(containerId, View.GONE)
                            } else {
                                views.setViewVisibility(containerId, View.VISIBLE)
                                bindFolderTile(
                                    context = context,
                                    views = views,
                                    palette = palette,
                                    folder = folder,
                                    isEn = isEn,
                                    containerId = containerId,
                                    nameId = nameId,
                                    metaId = metaId,
                                    appWidgetId = appWidgetId,
                                    slot = index,
                                )
                            }
                        }
                    }
                }

                if (appWidgetId != null) {
                    views.setOnClickPendingIntent(
                        R.id.widget_root,
                        WidgetPendingIntents.openApp(context, 40_000 + appWidgetId),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_focus_btn,
                        WidgetPendingIntents.toggleFocusMode(context, 41_000 + appWidgetId),
                    )
                }
            }
        }

        private fun selectFolders(
            folders: List<FolderToggleSnapshot>,
            pinnedFolderId: Long?,
            limit: Int,
        ): List<FolderToggleSnapshot> {
            if (pinnedFolderId != null) {
                val pinned = folders.firstOrNull { it.folderId == pinnedFolderId }
                if (pinned != null) {
                    return if (limit <= 1) {
                        listOf(pinned)
                    } else {
                        (listOf(pinned) + folders.filter { it.folderId != pinnedFolderId }).take(limit)
                    }
                }
            }
            return folders.take(limit)
        }

        private fun bindFolderTile(
            context: Context,
            views: RemoteViews,
            palette: WidgetPalette,
            folder: FolderToggleSnapshot,
            isEn: Boolean,
            containerId: Int,
            nameId: Int,
            metaId: Int,
            appWidgetId: Int?,
            slot: Int,
        ) {
            views.setInt(
                containerId,
                "setBackgroundResource",
                if (folder.isEnabled) palette.activeChipBgDrawable else palette.chipBgDrawable,
            )
            views.setTextViewText(nameId, folder.name)
            views.setTextColor(nameId, if (folder.isEnabled) palette.onAccentText else palette.primaryText)

            val metaText = if (folder.isEnabled) {
                if (isEn) "${folder.enabledAlarmCount}/${folder.totalAlarmCount} on" else "${folder.enabledAlarmCount} 啟用"
            } else {
                if (isEn) "Off" else "已停用"
            }
            views.setTextViewText(metaId, metaText)
            views.setTextColor(metaId, if (folder.isEnabled) palette.onAccentText else palette.secondaryText)

            if (appWidgetId != null) {
                views.setOnClickPendingIntent(
                    containerId,
                    WidgetPendingIntents.toggleFolder(
                        context = context,
                        folderId = folder.folderId,
                        requestCode = 42_000 + appWidgetId * 10 + slot,
                    ),
                )
            }
        }

        internal fun updateWithSnapshot(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            snapshot: WidgetDataSnapshot,
        ) {
            val config = WidgetStyleStore.load(context, appWidgetId, WidgetKind.GROUP_FOCUS)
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
