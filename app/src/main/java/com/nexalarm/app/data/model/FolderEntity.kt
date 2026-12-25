package com.nexalarm.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val isEnabled: Boolean = true,
    val color: String = "#1A73E8",
    val isSystem: Boolean = false,
    val emoji: String = "calendar",
    // 雲端／MCP 跨裝置同步欄位（v10 新增）
    val clientId: String = java.util.UUID.randomUUID().toString(),
    val updatedAt: Long = System.currentTimeMillis(),
    @androidx.room.ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    // 群組自動開啟日期欄位（v11 新增；autoActiveDays 沿用 1=週一 .. 7=週日）
    val autoScheduleEnabled: Boolean = false,
    val autoActiveDays: List<Int> = emptyList(),
    val autoLastEvaluatedAt: Long = 0L,
    // 群組指定日期自動開關（v12 新增；autoScheduleMode = "weekdays" | "dates"）
    @androidx.room.ColumnInfo(defaultValue = "'weekdays'") val autoScheduleMode: String = "weekdays",
    @androidx.room.ColumnInfo(defaultValue = "''") val autoActiveDates: List<String> = emptyList(),
) {
    val isDateScheduleMode: Boolean
        get() = autoScheduleMode == "dates"

    val hasActiveAutoSchedule: Boolean
        get() = autoScheduleEnabled && if (isDateScheduleMode) autoActiveDates.isNotEmpty() else autoActiveDays.isNotEmpty()
}
