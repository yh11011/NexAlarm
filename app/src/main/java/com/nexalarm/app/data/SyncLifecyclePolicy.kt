package com.nexalarm.app.data

/**
 * Pure Kotlin guardrails for cloud sync lifecycle:
 * - Guardrail A: 401/Unauthorized clears auth consistently in AlarmSyncWorker.
 * - Guardrail B: Failed device unregistrations trigger Result.retry() instead of silent success.
 * - Guardrail C: Unauthenticated sessions with no pending unregister skip Keystore, WorkManager,
 *   and periodic sync; FCM token refresh only enqueues when token actually changed.
 */
object SyncLifecyclePolicy {

    enum class NoTokenWorkerOutcome {
        RETRY_PENDING_UNREGISTER,
        SUCCESS_AND_CANCEL_PERIODIC,
    }

    data class WorkerFailureDecision(
        val phase: String,
        val shouldClearAuth: Boolean,
        val shouldRetry: Boolean,
    )

    fun shouldEnqueueSync(
        hasAuthSession: Boolean,
        hasPendingUnregister: Boolean,
    ): Boolean = hasAuthSession || hasPendingUnregister

    fun shouldRunWorker(
        hasAuthSession: Boolean,
        hasPendingUnregister: Boolean,
    ): Boolean = hasAuthSession || hasPendingUnregister

    fun shouldSchedulePeriodicSync(hasAuthSession: Boolean): Boolean = hasAuthSession

    fun shouldCancelPeriodicSync(
        hasAuthSession: Boolean,
        hasPendingUnregister: Boolean,
    ): Boolean = !hasAuthSession && !hasPendingUnregister

    fun shouldRefreshPushToken(hasAuthSession: Boolean): Boolean = hasAuthSession

    fun shouldEnqueueForFcmToken(
        previousToken: String?,
        newToken: String?,
    ): Boolean {
        val candidate = newToken?.trim().orEmpty()
        if (candidate.isEmpty()) return false
        return previousToken != candidate
    }

    fun shouldKeepUnregisterItem(httpStatusCode: Int?): Boolean =
        httpStatusCode == null || httpStatusCode == 429 || httpStatusCode >= 500

    fun decideNoTokenWorkerOutcome(remainingUnregistrations: Int): NoTokenWorkerOutcome =
        if (remainingUnregistrations > 0) {
            NoTokenWorkerOutcome.RETRY_PENDING_UNREGISTER
        } else {
            NoTokenWorkerOutcome.SUCCESS_AND_CANCEL_PERIODIC
        }

    private val HTTP_401_PATTERN = Regex("""(?i)\b(?:http(?:/\d+(?:\.\d+)?)?\s+401|status(?:\s+code)?\s*[:=]?\s*401)\b""")
    private val UNAUTHORIZED_WORD_PATTERN = Regex("""(?i)\bunauthorized\b""")

    fun isUnauthorizedError(statusCode: Int?, message: String?): Boolean {
        if (statusCode == 401) return true
        if (statusCode != null && statusCode > 0) return false
        val msg = message?.trim().orEmpty()
        if (msg.isEmpty()) return false
        return msg == "401" ||
            HTTP_401_PATTERN.containsMatchIn(msg) ||
            UNAUTHORIZED_WORD_PATTERN.containsMatchIn(msg)
    }

    fun classifyWorkerFailure(
        statusCode: Int?,
        message: String?,
        remainingUnregistrations: Int = 0,
    ): WorkerFailureDecision {
        if (isUnauthorizedError(statusCode, message)) {
            return WorkerFailureDecision(
                phase = "login_required",
                shouldClearAuth = true,
                shouldRetry = false,
            )
        }
        return when (statusCode) {
            403 -> WorkerFailureDecision(
                phase = "premium_required",
                shouldClearAuth = false,
                shouldRetry = remainingUnregistrations > 0,
            )
            409 -> WorkerFailureDecision(
                phase = "registration_conflict",
                shouldClearAuth = false,
                shouldRetry = true,
            )
            else -> WorkerFailureDecision(
                phase = "network_error",
                shouldClearAuth = false,
                shouldRetry = true,
            )
        }
    }
}
