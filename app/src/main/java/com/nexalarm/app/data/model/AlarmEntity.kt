package com.nexalarm.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters

@Entity(tableName = "alarms")
@TypeConverters(RepeatDaysConverter::class, StringListConverter::class)
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val scheduledDate: String? = null,
    // 多個指定日期（YYYY-MM-DD，v12 新增；單日鬧鐘亦會同步寫入以保持統一查詢）
    @androidx.room.ColumnInfo(defaultValue = "''") val scheduledDates: List<String> = emptyList(),
    @androidx.room.ColumnInfo(defaultValue = "'device_local'") val timePolicy: String = "device_local",
    val hour: Int,
    val minute: Int,
    val title: String = "",
    val isEnabled: Boolean = true,
    val isRecurring: Boolean = false,
    val repeatDays: List<Int> = emptyList(),
    val folderId: Long? = null,
    val folderClientId: String? = null,
    val vibrateOnly: Boolean = false,
    val volume: Int = 80,
    val ringtoneUri: String = "",
    val snoozeDelay: Int = 10,
    val maxSnoozeCount: Int = 3,
    val keepAfterRinging: Boolean = false,
    val snoozeEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    // 雲端同步欄位（v6 新增）
    val clientId: String = java.util.UUID.randomUUID().toString(),
    val updatedAt: Long = System.currentTimeMillis(),
    // 軟刪除欄位（v8 新增）：true = 待同步刪除，同步成功後硬刪
    @androidx.room.ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false
) {
    /** 正規化後的指定日期清單（優先讀 scheduledDates，相容舊版單一 scheduledDate） */
    fun effectiveScheduledDates(): List<String> {
        val raw = if (scheduledDates.isNotEmpty()) {
            scheduledDates
        } else {
            listOfNotNull(scheduledDate)
        }
        return raw.mapNotNull { value ->
            val trimmed = value.trim()
            if (trimmed.isEmpty()) null
            else runCatching { java.time.LocalDate.parse(trimmed).toString() }.getOrNull()
        }.distinct().sorted()
    }

    fun hasScheduledDates(): Boolean = effectiveScheduledDates().isNotEmpty()
}

class RepeatDaysConverter {
    @TypeConverter
    fun fromList(days: List<Int>): String = days.joinToString(",")

    @TypeConverter
    fun toList(data: String): List<Int> =
        if (data.isBlank()) emptyList() else data.split(",").mapNotNull { it.trim().toIntOrNull() }
}

class StringListConverter {
    @TypeConverter
    fun fromStringList(items: List<String>): String = items.joinToString(",")

    @TypeConverter
    fun toStringList(data: String): List<String> =
        if (data.isBlank()) emptyList() else data.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}
