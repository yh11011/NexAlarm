package com.nexalarm.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.nexalarm.app.data.AiDeviceRepository
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.data.repository.FolderRepository
import com.nexalarm.app.ui.theme.S
import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.util.FeatureFlags
import com.nexalarm.app.util.FolderScheduleController
import com.nexalarm.app.util.FolderScheduleEngine
import com.nexalarm.app.util.ScheduleGroupDuplicator
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class FolderViewModel(application: Application) : AndroidViewModel(application) {

    private val database = NexAlarmDatabase.getDatabase(application)
    private val repository = FolderRepository(database.folderDao())
    private val alarmDao = database.alarmDao()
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
        com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAll(getApplication())
        if (settings.authToken != null) {
            AiDeviceRepository.enqueue(getApplication())
        }
    }

    fun addFolder(
        name: String,
        color: String = "#1A73E8",
        emoji: String = "calendar",
        autoScheduleEnabled: Boolean = false,
        autoActiveDays: List<Int> = emptyList(),
        autoScheduleMode: String = FolderScheduleEngine.MODE_WEEKDAYS,
        autoActiveDates: List<String> = emptyList(),
    ) {
        viewModelScope.launch {
            val count = repository.getUserFolderCount()
            if (!FeatureFlags.canCreateFolder(count)) {
                _errorMessage.emit(S.folderLimitReached)
                return@launch
            }
            val now = System.currentTimeMillis()
            val normalizedMode = FolderScheduleEngine.normalizeMode(autoScheduleMode)
            val normalizedDays = FolderScheduleEngine.normalizeDays(autoActiveDays)
            val normalizedDates = FolderScheduleEngine.normalizeDates(autoActiveDates)
            val effectiveAuto = autoScheduleEnabled && if (normalizedMode == FolderScheduleEngine.MODE_DATES) {
                normalizedDates.isNotEmpty()
            } else {
                normalizedDays.isNotEmpty()
            }
            val tz = FolderScheduleController.resolveTimeZone(settings)
            val initialEnabled = if (effectiveAuto) {
                if (normalizedMode == FolderScheduleEngine.MODE_DATES) {
                    FolderScheduleEngine.isFolderActiveOnDatesAt(normalizedDates, now, tz)
                } else {
                    FolderScheduleEngine.isFolderActiveAt(normalizedDays, now, tz)
                }
            } else {
                true
            }
            repository.insert(
                FolderEntity(
                    name = name,
                    color = color,
                    emoji = emoji,
                    isEnabled = initialEnabled,
                    updatedAt = now,
                    autoScheduleEnabled = effectiveAuto,
                    autoScheduleMode = normalizedMode,
                    autoActiveDays = if (effectiveAuto && normalizedMode == FolderScheduleEngine.MODE_WEEKDAYS) normalizedDays else emptyList(),
                    autoActiveDates = if (effectiveAuto && normalizedMode == FolderScheduleEngine.MODE_DATES) normalizedDates else emptyList(),
                    autoLastEvaluatedAt = if (effectiveAuto) now else 0L,
                )
            )
            if (effectiveAuto) {
                FolderScheduleController.scheduleNextTransition(getApplication(), now)
            }
            triggerSync()
        }
    }

    fun updateFolderAutoSchedule(
        folderId: Long,
        enabled: Boolean,
        activeDays: List<Int>,
        mode: String = FolderScheduleEngine.MODE_WEEKDAYS,
        activeDates: List<String> = emptyList(),
    ) {
        viewModelScope.launch {
            val folder = repository.getFolderById(folderId) ?: return@launch
            if (folder.isSystem) return@launch
            val now = System.currentTimeMillis()
            val normalizedMode = FolderScheduleEngine.normalizeMode(mode)
            val normalizedDays = FolderScheduleEngine.normalizeDays(activeDays)
            val normalizedDates = FolderScheduleEngine.normalizeDates(activeDates)
            val effectiveAuto = enabled && if (normalizedMode == FolderScheduleEngine.MODE_DATES) {
                normalizedDates.isNotEmpty()
            } else {
                normalizedDays.isNotEmpty()
            }
            val tz = FolderScheduleController.resolveTimeZone(settings)
            val newEnabled = if (effectiveAuto) {
                if (normalizedMode == FolderScheduleEngine.MODE_DATES) {
                    FolderScheduleEngine.isFolderActiveOnDatesAt(normalizedDates, now, tz)
                } else {
                    FolderScheduleEngine.isFolderActiveAt(normalizedDays, now, tz)
                }
            } else {
                folder.isEnabled
            }
            repository.updateAutoSchedule(
                id = folderId,
                autoScheduleEnabled = effectiveAuto,
                autoScheduleMode = normalizedMode,
                autoActiveDays = if (effectiveAuto && normalizedMode == FolderScheduleEngine.MODE_WEEKDAYS) normalizedDays else emptyList(),
                autoActiveDates = if (effectiveAuto && normalizedMode == FolderScheduleEngine.MODE_DATES) normalizedDates else emptyList(),
                isEnabled = newEnabled,
                updatedAt = now,
                autoLastEvaluatedAt = if (effectiveAuto) now else 0L,
            )
            if (newEnabled != folder.isEnabled) {
                val alarms = alarmDao.getActiveAlarmsByFolder(folderId)
                for (alarm in alarms) {
                    scheduler.schedule(alarm, folderEnabled = newEnabled, folderUpdatedAt = now)
                }
            }
            FolderScheduleController.scheduleNextTransition(getApplication(), now)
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

    fun duplicateFolder(folder: FolderEntity) {
        if (folder.isSystem) return
        viewModelScope.launch {
            val folderCount = repository.getUserFolderCount()
            if (!FeatureFlags.canCreateFolder(folderCount)) {
                _errorMessage.emit(S.folderLimitReached)
                return@launch
            }

            val sourceAlarms = alarmDao.getAlarmsByFolderList(folder.id)
            val totalAlarmCount = alarmDao.getTotalAlarmCount()
            if (!FeatureFlags.isPremium && totalAlarmCount + sourceAlarms.size > FeatureFlags.FREE_ALARM_LIMIT) {
                _errorMessage.emit(S.duplicateFolderAlarmLimit)
                return@launch
            }

            var candidateName = S.folderCopyName(folder.name)
            var suffix = 2
            while (repository.findByName(candidateName) != null) {
                candidateName = S.folderCopyName(folder.name, suffix++)
            }

            val now = System.currentTimeMillis()
            val newClientId = java.util.UUID.randomUUID().toString()
            database.withTransaction {
                val newFolderId = repository.insert(
                    folder.copy(
                        id = 0,
                        name = candidateName,
                        isEnabled = false,
                        clientId = newClientId,
                        updatedAt = now,
                        isDeleted = false,
                        autoScheduleEnabled = false,
                        autoScheduleMode = FolderScheduleEngine.MODE_WEEKDAYS,
                        autoActiveDays = emptyList(),
                        autoActiveDates = emptyList(),
                        autoLastEvaluatedAt = 0L,
                    )
                )
                val copy = ScheduleGroupDuplicator.copy(
                    source = folder,
                    alarms = sourceAlarms,
                    copyName = candidateName,
                    newFolderId = newFolderId,
                )
                copy.alarms.forEach { alarm ->
                    alarmDao.insert(alarm.copy(folderClientId = newClientId, updatedAt = now))
                }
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
            repository.setEnabledWithAutoEval(folderId, newEnabled, now, autoLastEvaluatedAt = now)
            val alarms = alarmDao.getActiveAlarmsByFolder(folderId)
            for (alarm in alarms) {
                scheduler.schedule(alarm, folderEnabled = newEnabled, folderUpdatedAt = now)
            }
            if (folder.autoScheduleEnabled) {
                FolderScheduleController.scheduleNextTransition(getApplication(), now)
            }
            triggerSync()
        }
    }

    suspend fun findByName(name: String): FolderEntity? = repository.findByName(name)
}
