package com.nexalarm.app.data.repository

import com.nexalarm.app.data.database.AlarmDao
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.RepeatDaysConverter
import kotlinx.coroutines.flow.Flow

class AlarmRepository(private val alarmDao: AlarmDao) {

    fun getAllAlarms(): Flow<List<AlarmEntity>> = alarmDao.getAllAlarms()

    fun getEnabledAlarms(): Flow<List<AlarmEntity>> = alarmDao.getEnabledAlarms()

    suspend fun getEnabledAlarmsList(): List<AlarmEntity> = alarmDao.getEnabledAlarmsList()

    fun getAlarmsByFolder(folderId: Long): Flow<List<AlarmEntity>> =
        alarmDao.getAlarmsByFolder(folderId)

    suspend fun getAlarmById(id: Long): AlarmEntity? = alarmDao.getAlarmById(id)

    suspend fun insertOrUpdate(alarm: AlarmEntity): Long {
        val converter = RepeatDaysConverter()
        val existing = alarmDao.findDuplicate(
            alarm.hour, alarm.minute, alarm.title,
            alarm.folderId, converter.fromList(alarm.repeatDays)
        )
        return if (existing != null && existing.effectiveScheduledDates() == alarm.effectiveScheduledDates()) {
            val updated = alarm.copy(
                id = existing.id,
                clientId = existing.clientId,
                createdAt = existing.createdAt,
                isDeleted = false
            )
            alarmDao.update(updated)
            existing.id
        } else {
            alarmDao.insert(alarm)
        }
    }

    suspend fun insert(alarm: AlarmEntity): Long = alarmDao.insert(alarm)

    suspend fun update(alarm: AlarmEntity) = alarmDao.update(alarm)

    suspend fun delete(alarm: AlarmEntity) = alarmDao.delete(alarm)

    suspend fun deleteById(id: Long) = alarmDao.deleteById(id)

    suspend fun setEnabled(id: Long, enabled: Boolean) = alarmDao.setEnabled(id, enabled)

    suspend fun setVibrateOnly(id: Long, vibrateOnly: Boolean) =
        alarmDao.setVibrateOnly(id, vibrateOnly)

    suspend fun getTodayAlarms(dayOfWeek: Int): List<AlarmEntity> =
        alarmDao.getTodayAlarms(dayOfWeek)

    /** 同資料夾內是否已有相同時間（且日期重疊）的鬧鐘，新增時 excludeId 傳 0L，編輯時傳自身 id */
    suspend fun hasTimeConflict(alarm: AlarmEntity): Boolean {
        val sameTime = alarmDao.findSameTimeAlarms(alarm.hour, alarm.minute, alarm.folderId, alarm.id)
        return sameTime.any { existing -> isTimeConflict(alarm, existing) }
    }

    companion object {
        fun isTimeConflict(candidate: AlarmEntity, existing: AlarmEntity): Boolean {
            if (candidate.hour != existing.hour || candidate.minute != existing.minute) return false
            if (candidate.folderId != existing.folderId) return false
            val candidateDates = candidate.effectiveScheduledDates()
            val existingDates = existing.effectiveScheduledDates()
            return when {
                candidateDates.isEmpty() && existingDates.isEmpty() -> true
                candidateDates.isNotEmpty() && existingDates.isNotEmpty() ->
                    candidateDates.any { it in existingDates }
                else -> false
            }
        }
    }
}
