package com.nexalarm.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexalarm.app.data.AiDeviceRepository
import com.nexalarm.app.data.ScheduleSyncPolicy
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.repository.AlarmRepository
import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.util.FeatureFlags
import com.nexalarm.app.widget.WidgetRefreshCoordinator
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * 鬧鐘 ViewModel
 * 加入 AlarmScheduler 整合，所有雲端同步統一收斂至單一 AlarmSyncWorker（經由 AiDeviceRepository.enqueue）。
 */
class AlarmViewModel(application: Application) : AndroidViewModel(application) {

    private val database = NexAlarmDatabase.getDatabase(application)
    private val alarmDao = database.alarmDao()
    private val folderDao = database.folderDao()
    private val repository = AlarmRepository(alarmDao)
    private val scheduler = AlarmScheduler(application)
    private val settings = SettingsManager(application)

    /** 有操作時刷新桌面小卡，並於已登入時排入單一 AlarmSyncWorker 執行同步與排程上報 */
    private fun triggerSync() {
        WidgetRefreshCoordinator.refreshAll(getApplication())
        if (settings.hasAuthSession()) {
            AiDeviceRepository.enqueue(getApplication())
        }
    }

    private suspend fun resolveActiveFolder(alarm: AlarmEntity) =
        (alarm.folderId?.let { folderDao.getFolderById(it) }
            ?: alarm.folderClientId?.let { folderDao.getByClientId(it) })
            ?.takeIf { !it.isDeleted }

    private suspend fun scheduleRespectingFolder(alarm: AlarmEntity) {
        val folder = resolveActiveFolder(alarm)
        scheduler.schedule(
            alarm,
            folderEnabled = folder?.isEnabled ?: true,
            folderUpdatedAt = folder?.updatedAt ?: 0L,
        )
    }

    private suspend fun resolveFolderClientId(alarm: AlarmEntity): AlarmEntity {
        val fid = alarm.folderId ?: return alarm.copy(folderClientId = null)
        val folder = folderDao.getFolderById(fid)?.takeIf { !it.isSystem && !it.isDeleted }
        return alarm.copy(folderClientId = folder?.clientId)
    }

    /** 新增鬧鐘超過免費版上限時觸發（UI 可收集並顯示升級提示） */
    private val _alarmLimitError = MutableSharedFlow<Unit>()
    val alarmLimitError: SharedFlow<Unit> = _alarmLimitError

    /** 同資料夾已有相同時間的鬧鐘時觸發 */
    private val _alarmDuplicateError = MutableSharedFlow<Unit>()
    val alarmDuplicateError: SharedFlow<Unit> = _alarmDuplicateError

    // 所有鬧鐘
    private val _allAlarms = MutableStateFlow<List<AlarmEntity>>(emptyList())
    val allAlarms: StateFlow<List<AlarmEntity>> = _allAlarms

    init {
        loadAlarms()
    }

    /**
     * 載入所有鬧鐘
     */
    private fun loadAlarms() {
        viewModelScope.launch {
            alarmDao.getAllAlarms().collect { alarms ->
                _allAlarms.value = alarms
            }
        }
    }

    private fun normalizeAlarmDates(alarm: AlarmEntity): AlarmEntity {
        val dates = alarm.effectiveScheduledDates()
        if (dates.isEmpty()) {
            return alarm.copy(scheduledDate = null, scheduledDates = emptyList())
        }
        val zone = com.nexalarm.app.util.FolderScheduleController.resolveTimeZone(settings).toZoneId()
        val nextDate = com.nexalarm.app.util.AlarmTimeCalculator.nextScheduledDate(alarm, zone = zone)
        return alarm.copy(
            scheduledDate = (nextDate?.toString()) ?: dates.last(),
            scheduledDates = dates,
            isRecurring = false,
            repeatDays = emptyList(),
        )
    }

    /**
     * 新增或更新鬧鐘
     * ⚠️ 重點：會自動排程鬧鐘
     */
    fun saveAlarm(alarm: AlarmEntity) {
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val normalized = normalizeAlarmDates(alarm.copy(updatedAt = now))
            val alarmWithTime = resolveFolderClientId(normalized)
            // 同資料夾相同時間衝突檢查（新增與編輯均適用）
            if (repository.hasTimeConflict(alarmWithTime)) {
                _alarmDuplicateError.emit(Unit)
                return@launch
            }
            if (alarmWithTime.id == 0L) {
                // 新增鬧鐘：先檢查免費版上限
                val currentCount = alarmDao.getTotalAlarmCount()
                if (!FeatureFlags.canCreateAlarm(currentCount)) {
                    _alarmLimitError.emit(Unit)
                    return@launch
                }
                // 使用 insertOrUpdate 防止相同鬧鐘重複新增（依 hour+minute+title+folderId+repeatDays 去重）
                val newId = repository.insertOrUpdate(alarmWithTime)
                scheduleRespectingFolder(alarmWithTime.copy(id = newId))
            } else {
                alarmDao.update(alarmWithTime)
                scheduleRespectingFolder(alarmWithTime)
            }
            triggerSync()
        }
    }

    /**
     * 切換鬧鐘啟用狀態
     * ⚠️ 重點：會自動排程或取消排程（尊重所屬群組總開關）
     */
    fun toggleAlarm(alarm: AlarmEntity) {
        val updated = alarm.copy(isEnabled = !alarm.isEnabled, updatedAt = System.currentTimeMillis())
        viewModelScope.launch {
            alarmDao.update(updated)
            scheduleRespectingFolder(updated)
            triggerSync()
        }
    }

    /**
     * 刪除鬧鐘
     * 採軟刪除：先標記 is_deleted=true、取消排程，再由 AlarmSyncWorker 通知伺服器；
     * 伺服器確認刪除後（回傳 is_deleted:true）AlarmSyncApplier 才進行硬刪。
     */
    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val folderUpdatedAt = resolveActiveFolder(alarm)?.updatedAt ?: 0L
            if (!settings.hasAuthSession()) {
                // 未登入：無需同步，直接硬刪
                scheduler.cancel(
                    alarm,
                    effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarm.updatedAt, folderUpdatedAt),
                )
                alarmDao.delete(alarm)
                WidgetRefreshCoordinator.refreshAll(getApplication())
            } else {
                val deletedAt = System.currentTimeMillis()
                val deletedAlarm = alarm.copy(isDeleted = true, updatedAt = deletedAt)
                scheduler.cancel(
                    deletedAlarm,
                    effectiveVersion = ScheduleSyncPolicy.effectiveVersion(deletedAt, folderUpdatedAt),
                )
                alarmDao.update(deletedAlarm)
                triggerSync()
            }
        }
    }

    /**
     * 批次刪除鬧鐘
     */
    fun deleteAlarms(alarms: List<AlarmEntity>) {
        viewModelScope.launch {
            if (!settings.hasAuthSession()) {
                // 未登入：無需同步，直接硬刪
                alarms.forEach { alarm ->
                    val folderUpdatedAt = resolveActiveFolder(alarm)?.updatedAt ?: 0L
                    scheduler.cancel(
                        alarm,
                        effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarm.updatedAt, folderUpdatedAt),
                    )
                }
                alarmDao.deleteAll(alarms)
                WidgetRefreshCoordinator.refreshAll(getApplication())
            } else {
                val deletedAt = System.currentTimeMillis()
                alarms.forEach { alarm ->
                    val folderUpdatedAt = resolveActiveFolder(alarm)?.updatedAt ?: 0L
                    val deletedAlarm = alarm.copy(isDeleted = true, updatedAt = deletedAt)
                    scheduler.cancel(
                        deletedAlarm,
                        effectiveVersion = ScheduleSyncPolicy.effectiveVersion(deletedAt, folderUpdatedAt),
                    )
                    alarmDao.update(deletedAlarm)
                }
                triggerSync()
            }
        }
    }

    /**
     * 根據 ID 取得鬧鐘
     */
    suspend fun getAlarmById(id: Long): AlarmEntity? {
        return alarmDao.getAlarmById(id)
    }

    /**
     * 更新鬧鐘（含排程）
     */
    fun updateAlarm(alarm: AlarmEntity) {
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val normalized = normalizeAlarmDates(alarm.copy(updatedAt = now))
            val updated = resolveFolderClientId(normalized)
            alarmDao.update(updated)
            scheduleRespectingFolder(updated)
            triggerSync()
        }
    }
}
