package com.nexalarm.app.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.ui.theme.S
import com.nexalarm.app.ui.theme.isAppEnglish
import com.nexalarm.app.util.FocusModeScheduler

class MeetingModeTileService : TileService() {

    private val settingsManager: SettingsManager by lazy {
        SettingsManager(applicationContext)
    }

    override fun onStartListening() {
        super.onStartListening()
        FocusModeScheduler.syncAndSchedule(applicationContext)
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        val isActive = FocusModeScheduler.syncIfNeeded(applicationContext)
        FocusModeScheduler.setManualFocusMode(applicationContext, !isActive)
        updateTile()
        com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAll(applicationContext)
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val isActive = settingsManager.isMeetingMode
        tile.state = if (isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (isActive) {
            if (isAppEnglish) "Focus Mode ON" else "專注模式已開啟"
        } else {
            S.meetingMode
        }
        tile.updateTile()
    }
}
