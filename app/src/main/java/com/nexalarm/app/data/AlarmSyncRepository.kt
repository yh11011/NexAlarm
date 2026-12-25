package com.nexalarm.app.data

import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * 負責與伺服器同步鬧鐘與群組（資料夾）資料。
 * 同步策略：last-write-wins（以 updatedAt 時間戳記決定，較新的覆蓋較舊的）
 *
 * HTTP 請求統一透過 ApiClient 發送（自動帶 Bearer token、失敗重試）。
 */
object AlarmSyncRepository {

    private const val SYNC_URL = "https://alarm.nex11.me/auth/alarms/sync"

    /**
     * 雙向同步（相容舊呼叫端）：上傳本地鬧鐘 + 下載伺服器鬧鐘變更
     */
    suspend fun sync(
        token: String,
        localAlarms: List<AlarmEntity>,
        deletedClientIds: List<Pair<String, Long>> = emptyList()
    ): Result<List<ServerAlarm>> =
        syncWithFolders(token, localAlarms, emptyList(), deletedClientIds).map { it.alarms }

    /**
     * 雙向同步（v3）：同時上傳與下載群組（資料夾）及鬧鐘
     */
    suspend fun syncWithFolders(
        token: String,
        localAlarms: List<AlarmEntity>,
        localFolders: List<FolderEntity>,
        deletedClientIds: List<Pair<String, Long>> = emptyList()
    ): Result<SyncResultPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val alarmsArray = JSONArray()

            for (alarm in localAlarms) {
                alarmsArray.put(JSONObject().apply {
                    put("client_id",  alarm.clientId)
                    put("data",       if (alarm.isDeleted) JSONObject() else alarmToJson(alarm))
                    put("updated_at", alarm.updatedAt)
                    put("is_deleted", alarm.isDeleted)
                })
            }

            // 相容舊版呼叫方式：明確傳入的待刪除 clientId
            for ((clientId, updatedAt) in deletedClientIds) {
                alarmsArray.put(JSONObject().apply {
                    put("client_id",  clientId)
                    put("data",       JSONObject())
                    put("updated_at", updatedAt)
                    put("is_deleted", true)
                })
            }

            val foldersArray = JSONArray()
            for (folder in localFolders.filter { !it.isSystem }) {
                foldersArray.put(JSONObject().apply {
                    put("client_id",  folder.clientId)
                    put("data",       if (folder.isDeleted) JSONObject() else folderToJson(folder))
                    put("updated_at", folder.updatedAt)
                    put("is_deleted", folder.isDeleted)
                })
            }

            val folderItems = List(foldersArray.length()) { foldersArray.getJSONObject(it).toString() }
            val folderBatches = if (folderItems.isEmpty()) emptyList() else SyncBatchPolicy.group(folderItems)
            var response: ApiClient.Response? = null
            for (folderBatch in folderBatches) {
                val body = JSONObject()
                    .put("alarms", JSONArray())
                    .put("folders", JSONArray(folderBatch.map { JSONObject(it) }))
                    .put("capabilities", 4)
                response = ApiClient.post(SYNC_URL, body, token)
                if (response.code !in 200..299) throw Exception("HTTP ${response.code}")
            }

            val batches = SyncBatchPolicy.group(List(alarmsArray.length()) { alarmsArray.getJSONObject(it).toString() })
            for (batch in batches) {
                val body = JSONObject()
                    .put("alarms", JSONArray(batch.map { JSONObject(it) }))
                    .put("capabilities", 4)
                response = ApiClient.post(SYNC_URL, body, token)
                if (response.code !in 200..299) throw Exception("HTTP ${response.code}")
            }
            val resp = response!!
            val parsed = JSONObject(resp.body)

            val arr = parsed.getJSONArray("alarms")
            val alarms = (0 until arr.length()).map { i ->
                val item = arr.getJSONObject(i)
                ServerAlarm(
                    clientId  = item.getString("client_id"),
                    data      = item.getJSONObject("data"),
                    updatedAt = item.getLong("updated_at"),
                    isDeleted = item.optBoolean("is_deleted", false)
                )
            }
            val foldersArr = parsed.optJSONArray("folders")
            val folders = if (foldersArr != null) {
                (0 until foldersArr.length()).map { i ->
                    val item = foldersArr.getJSONObject(i)
                    ServerFolder(
                        clientId  = item.getString("client_id"),
                        data      = item.getJSONObject("data"),
                        updatedAt = item.getLong("updated_at"),
                        isDeleted = item.optBoolean("is_deleted", false)
                    )
                }
            } else emptyList()

            SyncResultPayload(alarms = alarms, folders = folders)
        }
    }

    /** 將 FolderEntity 轉為 JSON（同步到伺服器的格式） */
    fun folderToJson(folder: FolderEntity): JSONObject = JSONObject().apply {
        put("name",      folder.name)
        put("emoji",     folder.emoji)
        put("color",     folder.color)
        put("isEnabled", folder.isEnabled)
        put("autoScheduleEnabled", folder.autoScheduleEnabled)
        put("autoScheduleMode", com.nexalarm.app.util.FolderScheduleEngine.normalizeMode(folder.autoScheduleMode))
        put("autoActiveDays", JSONArray(folder.autoActiveDays))
        put("autoActiveDates", JSONArray(com.nexalarm.app.util.FolderScheduleEngine.normalizeDates(folder.autoActiveDates)))
    }

    /** 從伺服器 JSON 還原 FolderEntity（保留本地 id） */
    fun jsonToFolder(
        json: JSONObject,
        clientId: String,
        updatedAt: Long,
        localId: Long = 0,
        existingLocal: FolderEntity? = null,
    ): FolderEntity {
        val autoScheduleEnabled = if (json.has("autoScheduleEnabled")) {
            json.optBoolean("autoScheduleEnabled", false)
        } else {
            existingLocal?.autoScheduleEnabled ?: false
        }
        val autoScheduleMode = if (json.has("autoScheduleMode")) {
            com.nexalarm.app.util.FolderScheduleEngine.normalizeMode(json.optString("autoScheduleMode"))
        } else {
            existingLocal?.autoScheduleMode ?: com.nexalarm.app.util.FolderScheduleEngine.MODE_WEEKDAYS
        }
        val autoActiveDays = if (json.has("autoActiveDays")) {
            val arr = json.optJSONArray("autoActiveDays")
            if (arr != null) {
                (0 until arr.length()).map { arr.getInt(it) }.filter { it in 1..7 }.distinct().sorted()
            } else {
                emptyList()
            }
        } else {
            existingLocal?.autoActiveDays ?: emptyList()
        }
        val autoActiveDates = if (json.has("autoActiveDates")) {
            val arr = json.optJSONArray("autoActiveDates")
            if (arr != null) {
                val raw = (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf { it.isNotBlank() } }
                com.nexalarm.app.util.FolderScheduleEngine.normalizeDates(raw)
            } else {
                emptyList()
            }
        } else {
            existingLocal?.autoActiveDates ?: emptyList()
        }
        return FolderEntity(
            id        = localId,
            name      = json.optString("name", "群組").ifBlank { "群組" },
            isEnabled = json.optBoolean("isEnabled", true),
            color     = json.optString("color", "#1A73E8").ifBlank { "#1A73E8" },
            isSystem  = false,
            emoji     = json.optString("emoji", "📁").ifBlank { "📁" },
            clientId  = clientId,
            updatedAt = updatedAt,
            isDeleted = false,
            autoScheduleEnabled = autoScheduleEnabled,
            autoScheduleMode = autoScheduleMode,
            autoActiveDays = autoActiveDays,
            autoActiveDates = autoActiveDates,
            autoLastEvaluatedAt = existingLocal?.autoLastEvaluatedAt ?: 0L,
        )
    }

    /** 將 AlarmEntity 轉為 JSON（同步到伺服器的格式） */
    fun alarmToJson(alarm: AlarmEntity): JSONObject = JSONObject().apply {
        val dates = alarm.effectiveScheduledDates()
        put("scheduledDate", alarm.scheduledDate ?: dates.firstOrNull() ?: JSONObject.NULL)
        put("scheduledDates", JSONArray(dates))
        put("timePolicy", alarm.timePolicy)
        put("ringtoneUri", alarm.ringtoneUri)
        put("title",            alarm.title)
        put("hour",             alarm.hour)
        put("minute",           alarm.minute)
        put("isEnabled",        alarm.isEnabled)
        put("isRecurring",      alarm.isRecurring)
        put("repeatDays",       JSONArray(alarm.repeatDays))
        put("folderId",         alarm.folderId ?: JSONObject.NULL)
        put("folderClientId",   alarm.folderClientId ?: JSONObject.NULL)
        put("vibrateOnly",      alarm.vibrateOnly)
        put("volume",           alarm.volume)
        put("snoozeDelay",      alarm.snoozeDelay)
        put("maxSnoozeCount",   alarm.maxSnoozeCount)
        put("keepAfterRinging", alarm.keepAfterRinging)
        put("snoozeEnabled",    alarm.snoozeEnabled)
        put("createdAt",        alarm.createdAt)
    }

    /** 從伺服器 JSON 還原 AlarmEntity（保留本地 id，只更新內容） */
    fun jsonToAlarm(
        json: JSONObject,
        clientId: String,
        updatedAt: Long,
        localId: Long = 0,
        resolvedFolderId: Long? = null
    ): AlarmEntity {
        val repeatDaysArr = json.optJSONArray("repeatDays")
        val repeatDays = if (repeatDaysArr != null) {
            (0 until repeatDaysArr.length()).map { repeatDaysArr.getInt(it) }
        } else emptyList()
        val folderClientId = if (json.isNull("folderClientId")) null else json.optString("folderClientId").takeIf { it.isNotBlank() }
        val fallbackFolderId = if (json.isNull("folderId")) null else json.optLong("folderId").takeIf { it > 0L }
        val singleDate = if (json.isNull("scheduledDate")) null else json.optString("scheduledDate").takeIf { it.isNotBlank() }
        val datesArr = json.optJSONArray("scheduledDates")
        val parsedDates = if (datesArr != null) {
            val raw = (0 until datesArr.length()).mapNotNull { i -> datesArr.optString(i).takeIf { it.isNotBlank() } }
            com.nexalarm.app.util.AlarmTimeCalculator.normalizeDates(raw)
        } else {
            com.nexalarm.app.util.AlarmTimeCalculator.normalizeDates(listOfNotNull(singleDate))
        }
        val effectiveSingleDate = singleDate ?: parsedDates.firstOrNull()

        return AlarmEntity(
            id              = localId,
            scheduledDate   = effectiveSingleDate,
            scheduledDates  = parsedDates,
            timePolicy      = json.optString("timePolicy", "device_local"),
            clientId        = clientId,
            updatedAt       = updatedAt,
            title           = json.optString("title", ""),
            hour            = json.optInt("hour", 0),
            minute          = json.optInt("minute", 0),
            isEnabled       = json.optBoolean("isEnabled", true),
            isRecurring     = if (parsedDates.isNotEmpty()) false else json.optBoolean("isRecurring", repeatDays.isNotEmpty()),
            repeatDays      = if (parsedDates.isNotEmpty()) emptyList() else repeatDays,
            folderId        = if (folderClientId != null) resolvedFolderId else (resolvedFolderId ?: fallbackFolderId),
            folderClientId  = folderClientId,
            vibrateOnly     = json.optBoolean("vibrateOnly", false),
            volume          = json.optInt("volume", 80),
            ringtoneUri     = json.optString("ringtoneUri", ""),
            snoozeDelay     = json.optInt("snoozeDelay", 10),
            maxSnoozeCount  = json.optInt("maxSnoozeCount", 3),
            keepAfterRinging = json.optBoolean("keepAfterRinging", false),
            snoozeEnabled   = json.optBoolean("snoozeEnabled", true),
            createdAt       = json.optLong("createdAt", System.currentTimeMillis())
        )
    }
}

data class ServerAlarm(
    val clientId:  String,
    val data:      JSONObject,
    val updatedAt: Long,
    val isDeleted: Boolean
)

data class ServerFolder(
    val clientId:  String,
    val data:      JSONObject,
    val updatedAt: Long,
    val isDeleted: Boolean
)

data class SyncResultPayload(
    val alarms:  List<ServerAlarm>,
    val folders: List<ServerFolder>
)
