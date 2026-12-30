package com.nexalarm.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncLifecyclePolicyTest {

    @Test
    fun skipsEnqueueAndWorkerWhenLoggedOutWithNoPendingUnregister() {
        assertFalse(SyncLifecyclePolicy.shouldEnqueueSync(hasAuthSession = false, hasPendingUnregister = false))
        assertFalse(SyncLifecyclePolicy.shouldRunWorker(hasAuthSession = false, hasPendingUnregister = false))
        assertFalse(SyncLifecyclePolicy.shouldSchedulePeriodicSync(hasAuthSession = false))
        assertTrue(SyncLifecyclePolicy.shouldCancelPeriodicSync(hasAuthSession = false, hasPendingUnregister = false))
        assertFalse(SyncLifecyclePolicy.shouldRefreshPushToken(hasAuthSession = false))
    }

    @Test
    fun allowsEnqueueAndWorkerWhenPendingUnregisterExistsEvenAfterLogout() {
        assertTrue(SyncLifecyclePolicy.shouldEnqueueSync(hasAuthSession = false, hasPendingUnregister = true))
        assertTrue(SyncLifecyclePolicy.shouldRunWorker(hasAuthSession = false, hasPendingUnregister = true))
        assertFalse(SyncLifecyclePolicy.shouldSchedulePeriodicSync(hasAuthSession = false))
        assertFalse(SyncLifecyclePolicy.shouldCancelPeriodicSync(hasAuthSession = false, hasPendingUnregister = true))
    }

    @Test
    fun periodicSyncScheduledOnlyWhenLoggedInAndCancelledOnceUnregistersDrained() {
        assertTrue(SyncLifecyclePolicy.shouldSchedulePeriodicSync(hasAuthSession = true))
        assertFalse(SyncLifecyclePolicy.shouldCancelPeriodicSync(hasAuthSession = true, hasPendingUnregister = false))
        assertTrue(SyncLifecyclePolicy.shouldRefreshPushToken(hasAuthSession = true))

        assertEquals(
            SyncLifecyclePolicy.NoTokenWorkerOutcome.RETRY_PENDING_UNREGISTER,
            SyncLifecyclePolicy.decideNoTokenWorkerOutcome(remainingUnregistrations = 1),
        )
        assertEquals(
            SyncLifecyclePolicy.NoTokenWorkerOutcome.SUCCESS_AND_CANCEL_PERIODIC,
            SyncLifecyclePolicy.decideNoTokenWorkerOutcome(remainingUnregistrations = 0),
        )
    }

    @Test
    fun fcmTokenRefreshEnqueuesOnlyWhenTokenActuallyChanges() {
        assertTrue(SyncLifecyclePolicy.shouldEnqueueForFcmToken(previousToken = null, newToken = "tok_a"))
        assertFalse(SyncLifecyclePolicy.shouldEnqueueForFcmToken(previousToken = "tok_a", newToken = "tok_a"))
        assertTrue(SyncLifecyclePolicy.shouldEnqueueForFcmToken(previousToken = "tok_a", newToken = "tok_b"))
        assertFalse(SyncLifecyclePolicy.shouldEnqueueForFcmToken(previousToken = "tok_a", newToken = ""))
        assertFalse(SyncLifecyclePolicy.shouldEnqueueForFcmToken(previousToken = null, newToken = "   "))
    }

    @Test
    fun unregisterQueueRetainsTransientFailuresAndDropsPermanentResponses() {
        assertTrue(SyncLifecyclePolicy.shouldKeepUnregisterItem(null))
        assertTrue(SyncLifecyclePolicy.shouldKeepUnregisterItem(429))
        assertTrue(SyncLifecyclePolicy.shouldKeepUnregisterItem(500))
        assertTrue(SyncLifecyclePolicy.shouldKeepUnregisterItem(503))
        assertFalse(SyncLifecyclePolicy.shouldKeepUnregisterItem(200))
        assertFalse(SyncLifecyclePolicy.shouldKeepUnregisterItem(401))
        assertFalse(SyncLifecyclePolicy.shouldKeepUnregisterItem(404))
    }

    @Test
    fun workerFailureClearsAuthOn401OrUnauthorizedAndRetriesTransientErrors() {
        val status401 = SyncLifecyclePolicy.classifyWorkerFailure(statusCode = 401, message = null)
        assertEquals("login_required", status401.phase)
        assertTrue(status401.shouldClearAuth)
        assertFalse(status401.shouldRetry)

        val messageUnauthorized = SyncLifecyclePolicy.classifyWorkerFailure(
            statusCode = null,
            message = "HTTP 401 Unauthorized",
        )
        assertEquals("login_required", messageUnauthorized.phase)
        assertTrue(messageUnauthorized.shouldClearAuth)
        assertFalse(messageUnauthorized.shouldRetry)

        val forbiddenNoPending = SyncLifecyclePolicy.classifyWorkerFailure(
            statusCode = 403,
            message = null,
            remainingUnregistrations = 0,
        )
        assertEquals("premium_required", forbiddenNoPending.phase)
        assertFalse(forbiddenNoPending.shouldClearAuth)
        assertFalse(forbiddenNoPending.shouldRetry)

        val forbiddenWithPending = SyncLifecyclePolicy.classifyWorkerFailure(
            statusCode = 403,
            message = null,
            remainingUnregistrations = 1,
        )
        assertTrue(forbiddenWithPending.shouldRetry)

        val networkErr = SyncLifecyclePolicy.classifyWorkerFailure(statusCode = 502, message = "Bad Gateway")
        assertEquals("network_error", networkErr.phase)
        assertFalse(networkErr.shouldClearAuth)
        assertTrue(networkErr.shouldRetry)
    }

    @Test
    fun unauthorizedDetectionRejectsIncidental401SubstringsAndNon401StatusCodes() {
        // Real 401 / Unauthorized responses must trigger auth clear
        assertTrue(SyncLifecyclePolicy.isUnauthorizedError(401, null))
        assertTrue(SyncLifecyclePolicy.isUnauthorizedError(null, "HTTP 401"))
        assertTrue(SyncLifecyclePolicy.isUnauthorizedError(null, "HTTP/1.1 401"))
        assertTrue(SyncLifecyclePolicy.isUnauthorizedError(null, "status code: 401"))
        assertTrue(SyncLifecyclePolicy.isUnauthorizedError(null, "401"))
        assertTrue(SyncLifecyclePolicy.isUnauthorizedError(0, "Token Unauthorized"))

        // Non-auth errors incidentally containing digits "401" must NOT log user out
        val falsePositives = listOf(
            "Failed to connect to 10.0.0.1:4401",
            "SocketTimeoutException: timeout after 4010ms",
            "Upstream error requestId=req_94012",
            "Connection reset at offset 1401",
            "HTTP 502 Bad Gateway (err 4012)",
        )
        for (msg in falsePositives) {
            assertFalse("Should not treat '$msg' as 401", SyncLifecyclePolicy.isUnauthorizedError(null, msg))
            val decision = SyncLifecyclePolicy.classifyWorkerFailure(statusCode = null, message = msg)
            assertEquals("network_error", decision.phase)
            assertFalse("Should not clear auth for '$msg'", decision.shouldClearAuth)
            assertTrue("Should retry transient error '$msg'", decision.shouldRetry)
        }

        // Explicit non-401 HTTP status code must not be overridden by message text
        assertFalse(SyncLifecyclePolicy.isUnauthorizedError(500, "HTTP 401 from downstream proxy"))
        val explicit500 = SyncLifecyclePolicy.classifyWorkerFailure(
            statusCode = 500,
            message = "upstream Unauthorized",
        )
        assertEquals("network_error", explicit500.phase)
        assertFalse(explicit500.shouldClearAuth)
        assertTrue(explicit500.shouldRetry)
    }
}
