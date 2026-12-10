package com.nexalarm.app.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * 專注模式自動排程規則
 *
 * repeatDays 採用與 AlarmEntity 相同的 1..7 慣例（1 = 週一 .. 7 = 週日）。
 * 當 endMinuteOfDay < startMinuteOfDay 時視為跨日排程（於 repeatDays 當天開始，隔日結束）。
 */
data class FocusSchedule(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "",
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val repeatDays: Set<Int> = ALL_DAYS,
    val isEnabled: Boolean = true,
) {
    val startMinuteOfDay: Int get() = startHour * 60 + startMinute
    val endMinuteOfDay: Int get() = endHour * 60 + endMinute
    val isOvernight: Boolean get() = endMinuteOfDay < startMinuteOfDay
    val isValid: Boolean get() = startMinuteOfDay != endMinuteOfDay

    fun effectiveDays(): Set<Int> = if (repeatDays.isEmpty()) ALL_DAYS else repeatDays

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("label", label)
        put("startHour", startHour)
        put("startMinute", startMinute)
        put("endHour", endHour)
        put("endMinute", endMinute)
        put("repeatDays", JSONArray(repeatDays.sorted()))
        put("isEnabled", isEnabled)
    }

    companion object {
        val ALL_DAYS: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7)
        val WEEKDAYS: Set<Int> = setOf(1, 2, 3, 4, 5)
        val WEEKEND: Set<Int> = setOf(6, 7)

        fun fromJson(obj: JSONObject): FocusSchedule? {
            val startHour = obj.optInt("startHour", -1)
            val startMinute = obj.optInt("startMinute", -1)
            val endHour = obj.optInt("endHour", -1)
            val endMinute = obj.optInt("endMinute", -1)
            if (startHour !in 0..23 || startMinute !in 0..59 || endHour !in 0..23 || endMinute !in 0..59) {
                return null
            }
            val daysArray = obj.optJSONArray("repeatDays")
            val days = buildSet {
                if (daysArray != null) {
                    for (i in 0 until daysArray.length()) {
                        val day = daysArray.optInt(i, -1)
                        if (day in 1..7) add(day)
                    }
                }
            }.ifEmpty { ALL_DAYS }

            return FocusSchedule(
                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                label = obj.optString("label", ""),
                startHour = startHour,
                startMinute = startMinute,
                endHour = endHour,
                endMinute = endMinute,
                repeatDays = days,
                isEnabled = obj.optBoolean("isEnabled", true),
            )
        }

        fun listToJsonString(schedules: List<FocusSchedule>): String {
            val array = JSONArray()
            schedules.forEach { array.put(it.toJson()) }
            return array.toString()
        }

        fun listFromJsonString(raw: String?): List<FocusSchedule> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        fromJson(obj)?.let(::add)
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
