package com.nexalarm.app.data.repository

import com.nexalarm.app.data.database.FolderDao
import com.nexalarm.app.data.model.FolderEntity
import kotlinx.coroutines.flow.Flow

class FolderRepository(private val folderDao: FolderDao) {

    fun getAllFolders(): Flow<List<FolderEntity>> = folderDao.getAllFolders()

    suspend fun getAllFoldersList(): List<FolderEntity> = folderDao.getAllFoldersList()

    suspend fun getSyncableFolders(): List<FolderEntity> = folderDao.getSyncableFolders()

    suspend fun getFolderById(id: Long): FolderEntity? = folderDao.getFolderById(id)

    suspend fun getByClientId(clientId: String): FolderEntity? = folderDao.getByClientId(clientId)

    suspend fun findByName(name: String): FolderEntity? = folderDao.findByName(name)

    suspend fun getDisabledFolderIds(): List<Long> = folderDao.getDisabledFolderIds()

    suspend fun insert(folder: FolderEntity): Long = folderDao.insert(folder)

    suspend fun update(folder: FolderEntity) = folderDao.update(folder)

    suspend fun delete(folder: FolderEntity) = folderDao.delete(folder)

    suspend fun setEnabled(id: Long, enabled: Boolean, updatedAt: Long = System.currentTimeMillis()) =
        folderDao.setEnabled(id, enabled, updatedAt)

    suspend fun setEnabledWithAutoEval(
        id: Long,
        enabled: Boolean,
        updatedAt: Long,
        autoLastEvaluatedAt: Long,
    ) = folderDao.setEnabledWithAutoEval(id, enabled, updatedAt, autoLastEvaluatedAt)

    suspend fun updateAutoSchedule(
        id: Long,
        autoScheduleEnabled: Boolean,
        autoScheduleMode: String,
        autoActiveDays: List<Int>,
        autoActiveDates: List<String>,
        isEnabled: Boolean,
        updatedAt: Long,
        autoLastEvaluatedAt: Long,
    ) = folderDao.updateAutoSchedule(
        id = id,
        autoScheduleEnabled = autoScheduleEnabled,
        autoScheduleMode = autoScheduleMode,
        autoActiveDays = autoActiveDays,
        autoActiveDates = autoActiveDates,
        isEnabled = isEnabled,
        updatedAt = updatedAt,
        autoLastEvaluatedAt = autoLastEvaluatedAt,
    )

    suspend fun getUserFolderCount(): Int = folderDao.getUserFolderCount()
}
