package com.nexalarm.app.worker

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nexalarm.app.MainActivity
import com.nexalarm.app.R
import com.nexalarm.app.data.*
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.util.NotificationHelper
import kotlinx.coroutines.sync.withLock

class AlarmSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = AiDeviceRepository.syncMutex.withLock {
        val settings = SettingsManager(applicationContext)
        var remainingUnregisters = 0
        try {
            runCatching { com.nexalarm.app.util.FocusModeScheduler.syncAndSchedule(applicationContext) }
            runCatching { com.nexalarm.app.util.FolderScheduleController.syncAndSchedule(applicationContext) }

            if (!SyncLifecyclePolicy.shouldRunWorker(
                    hasAuthSession = settings.hasAuthSession(),
                    hasPendingUnregister = settings.hasPendingUnregistrations(),
                )
            ) {
                AiDeviceRepository.cancelPeriodicSync(applicationContext)
                return@withLock Result.success()
            }

            remainingUnregisters = settings.flushDeviceUnregistrations()
            val token = settings.authToken
            if (token.isNullOrBlank()) {
                return@withLock when (SyncLifecyclePolicy.decideNoTokenWorkerOutcome(remainingUnregisters)) {
                    SyncLifecyclePolicy.NoTokenWorkerOutcome.RETRY_PENDING_UNREGISTER -> Result.retry()
                    SyncLifecyclePolicy.NoTokenWorkerOutcome.SUCCESS_AND_CANCEL_PERIODIC -> {
                        AiDeviceRepository.cancelPeriodicSync(applicationContext)
                        Result.success()
                    }
                }
            }

            SyncDiagnostics.save(applicationContext, "syncing")
            val applied = AiDeviceRepository.sync(applicationContext, token, settings)
            var remoteChangesApplied = applied > 0
            if (applied > 0 && NotificationHelper.hasNotificationPermission(applicationContext)) {
                val intent = PendingIntent.getActivity(
                    applicationContext,
                    701,
                    Intent(applicationContext, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                val notification = NotificationCompat.Builder(applicationContext, NotificationHelper.CHANNEL_ID_REMINDER)
                    .setSmallIcon(R.drawable.ic_alarm)
                    .setContentTitle(com.nexalarm.app.ui.theme.S.aiSyncTitle(settings.isEnglish))
                    .setContentText(com.nexalarm.app.ui.theme.S.aiSyncBody(settings.isEnglish))
                    .setContentIntent(intent)
                    .setAutoCancel(true)
                    .build()
                (applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                    .notify(701, notification)
            }
            if (settings.authToken != token || applied < 0) {
                if (remoteChangesApplied) {
                    com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAll(applicationContext)
                }
                return@withLock if (remainingUnregisters > 0) Result.retry() else Result.success()
            }
            val db = NexAlarmDatabase.getDatabase(applicationContext)
            val result = AlarmSyncRepository.syncWithFolders(
                token,
                db.alarmDao().getAllAlarmsList(),
                db.folderDao().getSyncableFolders()
            )
            if (result.isFailure) {
                val errMsg = result.exceptionOrNull()?.message.orEmpty()
                val code = Regex("HTTP (\\d+)").find(errMsg)?.groupValues?.get(1)?.toIntOrNull()
                    ?: if (SyncLifecyclePolicy.isUnauthorizedError(null, errMsg)) 401 else 0
                throw SyncFailure(code)
            }
            val payload = result.getOrThrow()
            val applier = AlarmSyncApplier(applicationContext)
            for (remoteFolder in payload.folders) {
                if (settings.authToken != token) break
                if (applier.applyFolder(remoteFolder).isNotEmpty()) {
                    remoteChangesApplied = true
                }
            }
            for (remote in payload.alarms) {
                if (settings.authToken != token) break
                if (applier.apply(remote) != null) {
                    remoteChangesApplied = true
                }
            }
            if (remoteChangesApplied) {
                com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAll(applicationContext)
            }
            AiDeviceRepository.uploadSchedules(applicationContext, token, settings)
            if (settings.authToken == token) SyncDiagnostics.save(applicationContext, "success", success = true)
            if (remainingUnregisters > 0) Result.retry() else Result.success()
        } catch (e: Exception) {
            val statusCode = (e as? SyncFailure)?.statusCode
            val decision = SyncLifecyclePolicy.classifyWorkerFailure(
                statusCode = statusCode,
                message = e.message,
                remainingUnregistrations = remainingUnregisters,
            )
            SyncDiagnostics.save(applicationContext, decision.phase)
            if (decision.shouldClearAuth) {
                settings.clearAuth()
            }
            // Tokens and API bodies are intentionally excluded from background logs.
            if (decision.shouldRetry) Result.retry() else Result.success()
        }
    }
}
