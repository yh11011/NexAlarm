package com.nexalarm.app.data

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.work.*
import com.google.firebase.messaging.FirebaseMessaging
import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.util.FolderScheduleController
import com.nexalarm.app.worker.AlarmSyncWorker
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

object AiDeviceRepository {
    const val BASE = "https://login.nex11.me/api/v1"
    const val ONE_TIME_WORK_NAME = "ai_alarm_sync"
    const val PERIODIC_WORK_NAME = "alarm_sync"
    val syncMutex = Mutex()

    fun enqueue(context: Context) {
        val appContext = context.applicationContext ?: context
        val settings = SettingsManager(appContext)
        if (!SyncLifecyclePolicy.shouldEnqueueSync(
                hasAuthSession = settings.hasAuthSession(),
                hasPendingUnregister = settings.hasPendingUnregistrations(),
            )
        ) {
            return
        }
        val builder = OneTimeWorkRequestBuilder<AlarmSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        // Older Android requires a foreground notification for expedited work.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
        }
        val request = builder.build()
        runCatching {
            WorkManager.getInstance(appContext)
                .enqueueUniqueWork(ONE_TIME_WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        }
    }

    fun ensurePeriodicSyncScheduled(context: Context) {
        val appContext = context.applicationContext ?: context
        val settings = SettingsManager(appContext)
        if (!SyncLifecyclePolicy.shouldSchedulePeriodicSync(settings.hasAuthSession())) {
            return
        }
        val syncRequest = PeriodicWorkRequestBuilder<AlarmSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        runCatching {
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest,
            )
        }
    }

    fun cancelPeriodicSync(context: Context) {
        val appContext = context.applicationContext ?: context
        runCatching {
            WorkManager.getInstance(appContext).cancelUniqueWork(PERIODIC_WORK_NAME)
        }
    }

    fun refreshPushToken(context: Context) {
        val appContext = context.applicationContext ?: context
        val settings = SettingsManager(appContext)
        if (!SyncLifecyclePolicy.shouldRefreshPushToken(settings.hasAuthSession())) {
            return
        }
        FirebaseMessaging.getInstance().token.addOnSuccessListener { newToken ->
            val prefs = appContext.getSharedPreferences("ai_device", Context.MODE_PRIVATE)
            val previousToken = prefs.getString("fcm_token", null)
            if (SyncLifecyclePolicy.shouldEnqueueForFcmToken(previousToken, newToken)) {
                prefs.edit().putString("fcm_token", newToken).apply()
                enqueue(appContext)
            }
        }
    }

    fun deviceId(context: Context, settings: SettingsManager): String {
        val prefs = context.getSharedPreferences("ai_device", Context.MODE_PRIVATE)
        val owner = settings.authUserId.toString()
        val current = prefs.getString("device_id", null)
        if (current != null && prefs.getString("owner", null) == owner) return current
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()
        val id = if (!androidId.isNullOrBlank() && androidId != "9774d56d682e549c") {
            UUID.nameUUIDFromBytes("nexalarm-device:$owner:$androidId".toByteArray()).toString()
        } else {
            UUID.randomUUID().toString()
        }
        prefs.edit().putString("device_id", id).putString("owner", owner).commit()
        return id
    }

    suspend fun uploadSchedules(context: Context, token: String, settings: SettingsManager) {
        val db = com.nexalarm.app.data.database.NexAlarmDatabase.getDatabase(context)
        val dao = db.alarmDao()
        val folderDao = db.folderDao()
        val ledger = ScheduleLedger(context)
        val scheduler = com.nexalarm.app.util.AlarmScheduler(context)
        val alarms = dao.getAllAlarmsList()
        val foldersById = folderDao.getAllFoldersList().associateBy { it.id }
        val foldersByClientId = foldersById.values.associateBy { it.clientId }
        val nowMs = System.currentTimeMillis()
        val canScheduleExact = AlarmScheduler.canScheduleExactAlarms(context)
        for (alarm in alarms) {
            if (settings.authToken != token) return
            val folder = alarm.folderId?.let { foldersById[it] } ?: alarm.folderClientId?.let { foldersByClientId[it] }
            val folderEnabled = folder?.isEnabled ?: true
            val folderUpdatedAt = folder?.updatedAt ?: 0L
            val effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarm.updatedAt, folderUpdatedAt)
            val action = ScheduleSyncPolicy.decideUploadAction(
                isDeleted = alarm.isDeleted,
                isEnabled = alarm.isEnabled,
                folderEnabled = folderEnabled,
                effectiveVersion = effectiveVersion,
                ledgerEntry = ledger.snapshot(alarm),
                nowMs = nowMs,
                canScheduleExactAlarms = canScheduleExact,
            )
            // Initialize evidence for installations predating the ledger or after group toggle without resetting active snooze.
            when (action) {
                ScheduleSyncPolicy.UploadScheduleAction.CANCEL -> runCatching {
                    scheduler.cancel(
                        alarm,
                        effectiveVersion = effectiveVersion,
                        reason = if (!alarm.isDeleted && alarm.isEnabled && !folderEnabled) "Group disabled" else null,
                    )
                }
                ScheduleSyncPolicy.UploadScheduleAction.SCHEDULE -> runCatching {
                    scheduler.schedule(alarm, folderEnabled = true, folderUpdatedAt = folderUpdatedAt)
                }
                ScheduleSyncPolicy.UploadScheduleAction.PRESERVE_SNOOZE,
                ScheduleSyncPolicy.UploadScheduleAction.KEEP_EXISTING -> Unit
            }
        }
        for (chunk in alarms.chunked(20)) {
            if (settings.authToken != token) return
            val reports = chunk.map { alarm ->
                val folder = alarm.folderId?.let { foldersById[it] } ?: alarm.folderClientId?.let { foldersByClientId[it] }
                val effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarm.updatedAt, folder?.updatedAt ?: 0L)
                ledger.report(alarm, effectiveVersion)
            }
            val body = JSONObject().put("alarms", org.json.JSONArray(reports))
            val result = ApiClient.post("$BASE/devices/${deviceId(context, settings)}/schedule-status", body, token)
            if (result.code !in 200..299) throw SyncFailure(result.code)
        }
    }

    suspend fun sync(context: Context, token: String, settings: SettingsManager): Int {
        val prefs = context.getSharedPreferences("ai_device", Context.MODE_PRIVATE)
        val id = deviceId(context, settings)
        val resolvedTzId = FolderScheduleController.resolveTimeZoneId(settings)
        val registration = JSONObject().put("device_id", id).put("name", "${Build.MANUFACTURER} ${Build.MODEL}")
            .put("fcm_token", prefs.getString("fcm_token", ""))
            .put("timezone", resolvedTzId).put("capabilities", 4)
            .put("app_version", com.nexalarm.app.BuildConfig.VERSION_NAME).put("app_version_code", com.nexalarm.app.BuildConfig.VERSION_CODE)
        val registered = ApiClient.post("$BASE/devices/register", registration, token)
        // A downgraded account may still acknowledge already-queued operations.
        if (registered.code !in 200..299 && registered.code != 403) throw SyncFailure(registered.code)
        SyncDiagnostics.save(context, if (registered.code == 403) "premium_required" else "registered")
        val pending = ApiClient.get("$BASE/devices/$id/pending", token)
        if (pending.code == 404 && registered.code == 403) return -1
        if (pending.code !in 200..299) throw SyncFailure(pending.code)
        val operations = JSONObject(pending.body).getJSONArray("operations")
        val applier = AlarmSyncApplier(context)
        var applied = 0
        for (i in 0 until operations.length()) {
            if (settings.authToken != token) break
            val operation = operations.getJSONObject(i)
            val opId = operation.getString("operation_id")
            val cacheKey = "receipt_$id:$opId"
            val cached = prefs.getString(cacheKey, null)
            val receipt = if (cached != null) JSONObject(cached) else {
                val result = try {
                    if (operation.optString("kind") == "bundle") {
                        val resultsByKey = linkedMapOf<String, com.nexalarm.app.util.AlarmScheduler.ScheduleResult>()
                        val foldersArr = operation.optJSONArray("folders")
                        if (foldersArr != null) {
                            for (fi in 0 until foldersArr.length()) {
                                val fObj = foldersArr.getJSONObject(fi)
                                val remoteFolder = ServerFolder(
                                    fObj.getString("client_id"),
                                    fObj.getJSONObject("data"),
                                    fObj.getLong("updated_at"),
                                    fObj.optBoolean("is_deleted", false)
                                )
                                resultsByKey.putAll(applier.applyFolder(remoteFolder, forceReschedule = true))
                            }
                        }
                        val alarmsArr = operation.optJSONArray("alarms")
                        if (alarmsArr != null && alarmsArr.length() > 0) {
                            for (ai in 0 until alarmsArr.length()) {
                                val aObj = alarmsArr.getJSONObject(ai)
                                val remoteAlarm = ServerAlarm(
                                    aObj.getString("client_id"),
                                    aObj.getJSONObject("data"),
                                    aObj.getLong("updated_at"),
                                    aObj.optBoolean("is_deleted", false)
                                )
                                applier.apply(remoteAlarm, forceSchedule = true)?.let {
                                    resultsByKey[remoteAlarm.clientId] = it
                                }
                            }
                        }
                        AlarmSyncApplier.aggregateBundleResults(resultsByKey.values.toList())
                    } else {
                        val payload = operation.getJSONObject("alarm")
                        val remote = ServerAlarm(
                            payload.getString("client_id"),
                            payload.getJSONObject("data"),
                            payload.getLong("updated_at"),
                            payload.optBoolean("is_deleted")
                        )
                        applier.apply(remote, forceSchedule = true)!!
                    }
                } catch (e: Exception) {
                    com.nexalarm.app.util.AlarmScheduler.ScheduleResult("failed", reason = "Unable to apply this alarm operation")
                }
                applied++
                JSONObject().put("operation_id", opId).put("version", operation.getLong("version"))
                    .put("status", result.status).put("trigger_at", result.triggerAt ?: JSONObject.NULL)
                    .put("timezone", resolvedTzId).put("reason", result.reason ?: JSONObject.NULL)
                    .also { check(prefs.edit().putString(cacheKey, it.toString()).commit()) }
            }
            val ack = ApiClient.post("$BASE/devices/$id/receipt", receipt, token)
            if (ack.code !in 200..299) throw SyncFailure(ack.code)
            prefs.edit().remove(cacheKey).commit()
        }
        return if (registered.code == 403) -1 else applied
    }
}
