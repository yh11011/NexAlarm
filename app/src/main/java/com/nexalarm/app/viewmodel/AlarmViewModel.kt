package com.nexalarm.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.AlarmSyncRepository
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.repository.AlarmRepository
import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.util.FeatureFlags
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

/**
 * 鬧鐘 ViewModel
 * 加入 AlarmScheduler 整合
 */
class AlarmViewModel(application: Application) : AndroidViewModel(application) {

    private val database = NexAlarmDatabase.getDatabase(application)
    private val alarmDao = database.alarmDao()
    private val folderDao = database.folderDao()
    private val repository = AlarmRepository(alarmDao)
    private val scheduler = AlarmScheduler(application)
    private val settings = SettingsManager(application)

    /** 有操作時立即觸發與伺服器同步（僅在已登入時執行）並同步刷新桌面小卡 */
    private fun triggerSync() {
        com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAll(getApplication())
        val token = settings.authToken ?: return
        com.nexalarm.app.data.AiDeviceRepository.enqueue(getApplication())
        viewModelScope.launch {
            // getAllAlarmsList() 包含軟刪除（is_deleted=true）的鬧鐘，
            // 同步時會帶 is_deleted:true 送至伺服器；伺服器確認後 applyServerSync 會硬刪
            val localAlarms = alarmDao.getAllAlarmsList()
            val localFolders = folderDao.getSyncableFolders()
            AlarmSyncRepository.syncWithFolders(token, localAlarms, localFolders)
                .onSuccess { payload ->
                    applyServerSync(payload)
                }
                .onFailure { e ->
                    // Token 過期（401）：自動清除登入狀態，下次操作或開啟帳號頁時提示重新登入
                    if (e.message?.contains("401") == true || e.message?.contains("Unauthorized") == true) {
                        settings.clearAuth()
                    }
                }
        }
    }

    private suspend fun applyServerSync(payload: com.nexalarm.app.data.SyncResultPayload) {
        com.nexalarm.app.data.AiDeviceRepository.syncMutex.withLock {
            val applier = com.nexalarm.app.data.AlarmSyncApplier(getApplication())
            for (remoteFolder in payload.folders) applier.applyFolder(remoteFolder)
            for (remote in payload.alarms) applier.apply(remote)
        }
    }

    private suspend fun scheduleRespectingFolder(alarm: AlarmEntity) {
        val folder = alarm.folderId?.let { folderDao.getFolderById(it) }?.takeIf { !it.isDeleted }
        scheduler.schedule(alarm, folderEnabled = folder?.isEnabled ?: true, folderUpdatedAt = folder?.updatedAt ?: 0L)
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

    // 單次鬧鐘
    private val _singleAlarms = MutableStateFlow<List<AlarmEntity>>(emptyList())
    val singleAlarms: StateFlow<List<AlarmEntity>> = _singleAlarms

    // 重複鬧鐘
    private val _repeatAlarms = MutableStateFlow<List<AlarmEntity>>(emptyList())
    val repeatAlarms: StateFlow<List<AlarmEntity>> = _repeatAlarms

    // 下一個要響的鬧鐘（StateFlow，自動隨 allAlarms 更新，UI 可直接 collectAsState）
    val nextAlarm: StateFlow<AlarmEntity?> = _allAlarms
        .map { alarms ->
            alarms.filter { it.isEnabled && scheduler.getNextTriggerTime(it) > System.currentTimeMillis() }
                  .minByOrNull { scheduler.getNextTriggerTime(it) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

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
                _singleAlarms.value = alarms.filter { !it.isRecurring }
                _repeatAlarms.value = alarms.filter { it.isRecurring }
            }
        }
    }

    /**
     * 新增或更新鬧鐘
     * ⚠️ 重點：會自動排程鬧鐘
     */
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

    fun saveAlarm(alarm: AlarmEntity) {
        // 確保每次儲存都更新 updatedAt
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
     * 採軟刪除：先標記 is_deleted=true、取消排程，再由同步流程通知伺服器；
     * 伺服器確認刪除後（回傳 is_deleted:true）applyServerAlarms 才進行硬刪。
     * 這樣即使同步在刪除前失敗或 app 重裝，WorkManager 定期同步也能把刪除帶上去。
     */
    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            scheduler.cancel(alarm)
            if (settings.authToken == null) {
                // 未登入：無需同步，直接硬刪
                alarmDao.delete(alarm)
                com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAll(getApplication())
            } else {
                val deletedAt = System.currentTimeMillis()
                alarmDao.update(alarm.copy(isDeleted = true, updatedAt = deletedAt))
                triggerSync()
            }
        }
    }

    /**
     * 批次刪除鬧鐘
     */
    fun deleteAlarms(alarms: List<AlarmEntity>) {
        viewModelScope.launch {
            if (settings.authToken == null) {
                // 未登入：無需同步，直接硬刪
                alarms.forEach { alarm -> scheduler.cancel(alarm) }
                alarmDao.deleteAll(alarms)
                com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAll(getApplication())
            } else {
                val deletedAt = System.currentTimeMillis()
                alarms.forEach { alarm ->
                    scheduler.cancel(alarm)
                    alarmDao.update(alarm.copy(isDeleted = true, updatedAt = deletedAt))
                }
                triggerSync()
            }
        }
    }

    /**
     * 取得特定資料夾的鬧鐘
     */
    fun getAlarmsByFolder(folderId: Long): StateFlow<List<AlarmEntity>> {
        val flow = MutableStateFlow<List<AlarmEntity>>(emptyList())
        viewModelScope.launch {
            alarmDao.getAlarmsByFolder(folderId).collect { alarms ->
                flow.value = alarms
            }
        }
        return flow
    }

    /**
     * 取得下一個要響的鬧鐘（同步讀值，建議 UI 改用 nextAlarm StateFlow）
     */
    fun getNextAlarm(): AlarmEntity? = nextAlarm.value

    /**
     * 取得距離下次響鈴的時間文字
     */
    fun getTimeUntilNextAlarm(): String {
        val nextAlarm = getNextAlarm() ?: return ""
        val isEnglish = SettingsManager(getApplication()).isEnglish
        return scheduler.getTimeUntilText(nextAlarm, isEnglish)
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
