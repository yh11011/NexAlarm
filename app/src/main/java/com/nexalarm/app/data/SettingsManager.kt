package com.nexalarm.app.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.io.File

/**
 * 設定管理器
 *
 * 注意：EncryptedSharedPreferences 被 AndroidX 標記為 deprecated，
 * 但這是目前官方推薦的使用方式。未來 AndroidX 可能會推出新的加密儲存 API。
 * 當前實作使用 MasterKey.AES256_GCM 方案，提供足夠的安全性保護。
 */
class SettingsManager(context: Context) {
    private val appContext = context.applicationContext ?: context

    // 一般設定（非敏感，使用普通 SharedPreferences）
    private val prefs = appContext.getSharedPreferences("nexalarm_settings", Context.MODE_PRIVATE)

    // 敏感認證資料（延遲初始化並共用實例，避免讀取一般設定時重複存取 Android Keystore）
    private val securePrefs by lazy { getOrCreateSecurePrefs(appContext) }

    companion object {
        private const val KEY_HAS_AUTH_SESSION = "has_auth_session"
        private const val KEY_HAS_PENDING_UNREGISTER = "has_pending_unregister"

        @Volatile
        private var cachedSecurePrefs: android.content.SharedPreferences? = null

        private fun getOrCreateSecurePrefs(appContext: Context): android.content.SharedPreferences {
            cachedSecurePrefs?.let { return it }
            return synchronized(this) {
                cachedSecurePrefs?.let { return it }
                runCatching {
                    val masterKey = MasterKey.Builder(appContext)
                        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                        .build()
                    EncryptedSharedPreferences.create(
                        appContext,
                        "nexalarm_auth_secure",
                        masterKey,
                        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                    )
                }.getOrElse {
                    // 極少數裝置不支援 Keystore 時 fallback（仍安全於一般 prefs）
                    appContext.getSharedPreferences("nexalarm_auth_fallback", Context.MODE_PRIVATE)
                }.also { cachedSecurePrefs = it }
            }
        }
    }

    // ── 一般設定 ──

    var isDarkMode: Boolean
        get() = prefs.getBoolean("dark_mode", true)
        set(value) = prefs.edit().putBoolean("dark_mode", value).apply()

    var themeId: String
        get() = prefs.getString("theme_id", "minimalist") ?: "minimalist"
        set(value) = prefs.edit().putString("theme_id", value).apply()

    var isEnglish: Boolean
        get() = prefs.getBoolean("is_english", false)
        set(value) = prefs.edit().putBoolean("is_english", value).apply()

    // 使用者選擇的時區 ID（e.g. "Asia/Taipei"）；null 表示跟隨系統時區
    var timeZoneId: String?
        get() = prefs.getString("time_zone_id", null)
        set(value) {
            if (value != null) prefs.edit().putString("time_zone_id", value).apply()
            else prefs.edit().remove("time_zone_id").apply()
        }

    // 專注模式（原會議模式）：開啟時所有鬧鐘完全靜音（不響鈴、不震動），僅顯示視覺提醒
    // 保留 "meeting_mode" 鍵名以維持既有使用者設定相容性
    var isMeetingMode: Boolean
        get() = prefs.getBoolean("meeting_mode", false)
        set(value) = prefs.edit().putBoolean("meeting_mode", value).apply()

    // 專注模式自動排程清單（JSON 儲存）
    var focusSchedules: List<com.nexalarm.app.data.model.FocusSchedule>
        get() = com.nexalarm.app.data.model.FocusSchedule.listFromJsonString(
            prefs.getString("focus_schedules", null)
        )
        set(value) = prefs.edit()
            .putString("focus_schedules", com.nexalarm.app.data.model.FocusSchedule.listToJsonString(value))
            .apply()

    // 上次評估排程或使用者手動切換專注模式的時間戳記（用於避免手動覆蓋被重複改寫）
    var focusLastEvaluatedAt: Long
        get() = prefs.getLong("focus_last_evaluated_at", 0L)
        set(value) = prefs.edit().putLong("focus_last_evaluated_at", value).apply()

    var isPremium: Boolean
        get() = prefs.getBoolean("is_premium", false)
        set(value) = prefs.edit().putBoolean("is_premium", value).apply()

    var hasRequestedExactAlarmPerm: Boolean
        get() = prefs.getBoolean("requested_exact_alarm", false)
        set(value) = prefs.edit().putBoolean("requested_exact_alarm", value).apply()

    var hasShownBatteryOptDialog: Boolean
        get() = prefs.getBoolean("shown_battery_opt", false)
        set(value) = prefs.edit().putBoolean("shown_battery_opt", value).apply()

    // 首次安裝標記：true = 尚未完成首次登入引導
    var isFirstLaunch: Boolean
        get() = prefs.getBoolean("is_first_launch", true)
        set(value) = prefs.edit().putBoolean("is_first_launch", value).apply()

    // ── 非敏感登入狀態鏡像（阻斷未登入冷啟動與背景流程初始化 Android Keystore）──

    private fun hasExistingSecurePrefsFile(): Boolean {
        val dataDir = runCatching { appContext.applicationInfo?.dataDir }.getOrNull() ?: return true
        val sharedPrefsDir = File(dataDir, "shared_prefs")
        return File(sharedPrefsDir, "nexalarm_auth_secure.xml").exists() ||
            File(sharedPrefsDir, "nexalarm_auth_fallback.xml").exists()
    }

    private fun ensureAuthMirrorFlagsInitialized() {
        if (prefs.contains(KEY_HAS_AUTH_SESSION) && prefs.contains(KEY_HAS_PENDING_UNREGISTER)) {
            return
        }
        val hasSession: Boolean
        val hasPending: Boolean
        if (cachedSecurePrefs == null && !hasExistingSecurePrefsFile()) {
            // 全新未登入裝置：直接初始化為 false，不觸碰 Android Keystore
            hasSession = false
            hasPending = false
        } else {
            // 升級相容：既有版本可能已登入或有待反註冊佇列，僅檢查一次並寫入非敏感鏡像旗標
            hasSession = !securePrefs.getString("auth_token", null).isNullOrBlank()
            val queueStr = securePrefs.getString("device_unregistrations", "[]")
            hasPending = runCatching { org.json.JSONArray(queueStr).length() > 0 }.getOrDefault(false)
        }
        prefs.edit()
            .putBoolean(KEY_HAS_AUTH_SESSION, hasSession)
            .putBoolean(KEY_HAS_PENDING_UNREGISTER, hasPending)
            .apply()
    }

    fun hasAuthSession(): Boolean {
        ensureAuthMirrorFlagsInitialized()
        return prefs.getBoolean(KEY_HAS_AUTH_SESSION, false)
    }

    fun hasPendingUnregistrations(): Boolean {
        ensureAuthMirrorFlagsInitialized()
        return prefs.getBoolean(KEY_HAS_PENDING_UNREGISTER, false)
    }

    // ── 敏感認證資料（加密儲存）──

    // JWT Token（AES256 加密）
    var authToken: String?
        get() = if (hasAuthSession()) securePrefs.getString("auth_token", null) else null
        set(value) {
            val hasToken = !value.isNullOrBlank()
            if (value != null) securePrefs.edit().putString("auth_token", value).apply()
            else securePrefs.edit().remove("auth_token").apply()
            prefs.edit().putBoolean(KEY_HAS_AUTH_SESSION, hasToken).apply()
            if (hasToken) {
                AiDeviceRepository.ensurePeriodicSyncScheduled(appContext)
            } else if (SyncLifecyclePolicy.shouldCancelPeriodicSync(false, hasPendingUnregistrations())) {
                AiDeviceRepository.cancelPeriodicSync(appContext)
            }
        }

    // 使用者 ID（加密）
    var authUserId: Int
        get() = if (hasAuthSession()) securePrefs.getInt("auth_user_id", -1) else -1
        set(value) = securePrefs.edit().putInt("auth_user_id", value).apply()

    // 帳號名稱（加密）
    var authUsername: String?
        get() = if (hasAuthSession()) securePrefs.getString("auth_username", null) else null
        set(value) {
            if (value != null) securePrefs.edit().putString("auth_username", value).apply()
            else securePrefs.edit().remove("auth_username").apply()
        }

    // 顯示名稱（加密）
    var authDisplayName: String?
        get() = if (hasAuthSession()) securePrefs.getString("auth_display_name", null) else null
        set(value) {
            if (value != null) securePrefs.edit().putString("auth_display_name", value).apply()
            else securePrefs.edit().remove("auth_display_name").apply()
        }

    /**
     * 送出待反註冊裝置佇列，回傳剩餘尚未成功的項目數。
     * 若有項目因網路／429／5xx 失敗會保留並由 AlarmSyncWorker 回傳 Result.retry()。
     */
    suspend fun flushDeviceUnregistrations(): Int {
        if (!hasPendingUnregistrations()) return 0
        val queue = runCatching {
            org.json.JSONArray(securePrefs.getString("device_unregistrations", "[]"))
        }.getOrElse { org.json.JSONArray() }
        val remaining = org.json.JSONArray()
        for (i in 0 until queue.length()) {
            val item = queue.getJSONObject(i)
            val result = runCatching {
                ApiClient.post(
                    "${AiDeviceRepository.BASE}/devices/${item.getString("id")}/unregister",
                    org.json.JSONObject(),
                    item.getString("token"),
                )
            }.getOrNull()
            if (SyncLifecyclePolicy.shouldKeepUnregisterItem(result?.code)) {
                remaining.put(item)
            }
        }
        val remainingCount = remaining.length()
        securePrefs.edit().putString("device_unregistrations", remaining.toString()).commit()
        prefs.edit().putBoolean(KEY_HAS_PENDING_UNREGISTER, remainingCount > 0).commit()
        if (SyncLifecyclePolicy.shouldCancelPeriodicSync(hasAuthSession(), remainingCount > 0)) {
            AiDeviceRepository.cancelPeriodicSync(appContext)
        }
        return remainingCount
    }

    fun clearAuth() {
        val id = appContext.getSharedPreferences("ai_device", Context.MODE_PRIVATE).getString("device_id", null)
        var hasPending = hasPendingUnregistrations()
        if (hasAuthSession() || cachedSecurePrefs != null || hasExistingSecurePrefsFile()) {
            val token = securePrefs.getString("auth_token", null)
            if (!token.isNullOrBlank() && !id.isNullOrBlank()) {
                val queue = runCatching {
                    org.json.JSONArray(securePrefs.getString("device_unregistrations", "[]"))
                }.getOrElse { org.json.JSONArray() }
                queue.put(org.json.JSONObject().put("id", id).put("token", token))
                securePrefs.edit().putString("device_unregistrations", queue.toString()).commit()
                hasPending = true
            }
            securePrefs.edit()
                .remove("auth_token")
                .remove("auth_user_id")
                .remove("auth_username")
                .remove("auth_display_name")
                .commit()
        }
        appContext.getSharedPreferences("ai_device", Context.MODE_PRIVATE).edit().remove("device_id").remove("owner").commit()
        prefs.edit()
            .putBoolean(KEY_HAS_AUTH_SESSION, false)
            .putBoolean(KEY_HAS_PENDING_UNREGISTER, hasPending)
            .commit()
        if (hasPending) {
            AiDeviceRepository.enqueue(appContext)
        } else {
            AiDeviceRepository.cancelPeriodicSync(appContext)
        }
    }
}
