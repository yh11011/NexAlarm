package com.nexalarm.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexalarm.app.data.AiDeviceRepository
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.data.repository.FolderRepository
import com.nexalarm.app.ui.theme.S
import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.util.FeatureFlags
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class FolderViewModel(application: Application) : AndroidViewModel(application) {

    private val db = NexAlarmDatabase.getDatabase(application)
    private val repository = FolderRepository(db.folderDao())
    private val alarmDao = db.alarmDao()
    private val scheduler = AlarmScheduler(application)
    private val settings = SettingsManager(application)
    val allFolders: StateFlow<List<FolderEntity>>

    private val _errorMessage = MutableSharedFlow<String>()
    val errorMessage: SharedFlow<String> = _errorMessage

    init {
        allFolders = repository.getAllFolders()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    private fun triggerSync() {
        if (settings.authToken != null) {
            AiDeviceRepository.enqueue(getApplication())
        }
    }

    fun addFolder(name: String, color: String = "#1A73E8", emoji: String = "📁") {
        viewModelScope.launch {
            val count = repository.getUserFolderCount()
            if (!FeatureFlags.canCreateFolder(count)) {
                _errorMessage.emit(S.folderLimitReached)
                return@launch
            }
            repository.insert(
                FolderEntity(
                    name = name,
                    color = color,
                    emoji = emoji,
                    updatedAt = System.currentTimeMillis()
                )
            )
            triggerSync()
        }
    }

    fun updateFolder(folder: FolderEntity) {
        if (folder.isSystem) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val updated = folder.copy(updatedAt = now)
            repository.update(updated)
            val alarms = alarmDao.getActiveAlarmsByFolder(updated.id)
            for (alarm in alarms) {
                scheduler.schedule(alarm, folderEnabled = updated.isEnabled, folderUpdatedAt = now)
            }
            triggerSync()
        }
    }

    fun deleteFolder(folder: FolderEntity) {
        if (folder.isSystem) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val alarms = alarmDao.getActiveAlarmsByFolder(folder.id)
            alarmDao.detachFolder(folder.id, now)
            for (alarm in alarms) {
                val detached = alarm.copy(folderId = null, folderClientId = null, updatedAt = now)
                scheduler.schedule(detached, folderEnabled = true, folderUpdatedAt = 0L)
            }
            if (settings.authToken == null) {
                repository.delete(folder)
            } else {
                repository.update(folder.copy(isDeleted = true, updatedAt = now))
            }
            triggerSync()
        }
    }

    /**
     * 群組總開關：
     * - 關閉群組：取消底下所有鬧鐘的系統排程，但保留各鬧鐘原本的 isEnabled 記憶。
     * - 開啟群組：自動恢復底下原本 isEnabled = true 的鬧鐘排程。
     */
    fun toggleFolder(folderId: Long) {
        viewModelScope.launch {
            val folder = repository.getFolderById(folderId) ?: return@launch
            val newEnabled = !folder.isEnabled
            val now = System.currentTimeMillis()
            repository.setEnabled(folderId, newEnabled, now)
            val alarms = alarmDao.getActiveAlarmsByFolder(folderId)
            for (alarm in alarms) {
                scheduler.schedule(alarm, folderEnabled = newEnabled, folderUpdatedAt = now)
            }
            triggerSync()
        }
    }

    suspend fun findByName(name: String): FolderEntity? = repository.findByName(name)
}
