package com.nexalarm.app.data.database

import androidx.room.*
import com.nexalarm.app.data.model.FolderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {

    @Query("SELECT * FROM folders WHERE is_deleted = 0 ORDER BY isSystem DESC, name ASC")
    fun getAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE is_deleted = 0 ORDER BY isSystem DESC, name ASC")
    suspend fun getAllFoldersList(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE isSystem = 0")
    suspend fun getSyncableFolders(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE id = :id")
    suspend fun getFolderById(id: Long): FolderEntity?

    @Query("SELECT * FROM folders WHERE clientId = :clientId LIMIT 1")
    suspend fun getByClientId(clientId: String): FolderEntity?

    @Query("SELECT * FROM folders WHERE name = :name AND is_deleted = 0 LIMIT 1")
    suspend fun findByName(name: String): FolderEntity?

    @Query("SELECT id FROM folders WHERE is_deleted = 0 AND isEnabled = 0")
    suspend fun getDisabledFolderIds(): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(folder: FolderEntity): Long

    @Update
    suspend fun update(folder: FolderEntity)

    @Delete
    suspend fun delete(folder: FolderEntity)

    @Query("UPDATE folders SET isEnabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE folders SET isEnabled = :enabled, updatedAt = :updatedAt, autoLastEvaluatedAt = :autoLastEvaluatedAt WHERE id = :id")
    suspend fun setEnabledWithAutoEval(
        id: Long,
        enabled: Boolean,
        updatedAt: Long,
        autoLastEvaluatedAt: Long,
    )

    @Query(
        "UPDATE folders SET autoScheduleEnabled = :autoScheduleEnabled, autoScheduleMode = :autoScheduleMode, autoActiveDays = :autoActiveDays, autoActiveDates = :autoActiveDates, isEnabled = :isEnabled, updatedAt = :updatedAt, autoLastEvaluatedAt = :autoLastEvaluatedAt WHERE id = :id"
    )
    suspend fun updateAutoSchedule(
        id: Long,
        autoScheduleEnabled: Boolean,
        autoScheduleMode: String,
        autoActiveDays: List<Int>,
        autoActiveDates: List<String>,
        isEnabled: Boolean,
        updatedAt: Long,
        autoLastEvaluatedAt: Long,
    )

    @Query("SELECT COUNT(*) FROM folders WHERE isSystem = 0 AND is_deleted = 0")
    suspend fun getUserFolderCount(): Int
}
