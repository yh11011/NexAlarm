package com.nexalarm.app.ui.theme

object S {
    val syncStatus get() = if (isAppEnglish) "Phone synchronization" else "手機同步狀態"
    val syncNow get() = if (isAppEnglish) "Sync now" else "立即同步"
    val lastSync get() = if (isAppEnglish) "Last successful sync" else "上次成功同步"
    val notConfirmed get() = if (isAppEnglish) "Not confirmed" else "尚未確認"
    val appUpdates get() = if (isAppEnglish) "App updates" else "App 更新"
    val currentVersion get() = if (isAppEnglish) "Installed version" else "目前版本"
    val latestVersion get() = if (isAppEnglish) "Latest version" else "最新版本"
    val checkUpdates get() = if (isAppEnglish) "Check for updates" else "檢查更新"
    val downloadUpdate get() = if (isAppEnglish) "Download update" else "下載更新"
    val installUpdate get() = if (isAppEnglish) "Continue installation" else "繼續安裝"
    val downloadSource get() = if (isAppEnglish) "Official download source" else "官方下載來源"
    val releaseNotes get() = if (isAppEnglish) "Release notes" else "更新說明"
    fun syncPhase(phase: String): String = when (phase) {
        "queued" -> if (isAppEnglish) "Waiting for network/background execution" else "等待網路與背景執行"
        "syncing" -> if (isAppEnglish) "Registering this phone" else "正在註冊手機"
        "registered" -> if (isAppEnglish) "Phone registered; syncing alarms and reports" else "手機已註冊，正在同步鬧鐘與回報"
        "success" -> if (isAppEnglish) "Phone and alarm status synchronized" else "手機與鬧鐘狀態已同步"
        "login_required" -> if (isAppEnglish) "Login expired; sign in again" else "登入已失效，請重新登入"
        "premium_required" -> if (isAppEnglish) "Cloud synchronization requires account Premium" else "帳號需要 Premium 才能使用雲端同步"
        "registration_conflict" -> if (isAppEnglish) "Phone registration conflicts; sign out and sign in again" else "手機註冊衝突，請登出再登入"
        "network_error" -> if (isAppEnglish) "Sync failed; check the network and retry" else "同步失敗，請檢查網路並重試"
        else -> if (isAppEnglish) "No synchronization confirmed; sign in and sync" else "尚未確認同步，請登入並立即同步"
    }
    fun updatePhase(phase: String): String = when (phase) {
        "checking" -> if (isAppEnglish) "Checking updates…" else "正在檢查更新…"
        "available" -> if (isAppEnglish) "A compatible update is available" else "有可相容安裝的更新"
        "current" -> if (isAppEnglish) "No newer published version" else "目前沒有較新的已發佈版本"
        "unavailable" -> if (isAppEnglish) "No verified beta APK published yet" else "尚未發佈具完整驗證資訊的 Beta APK"
        "incompatible" -> if (isAppEnglish) "Update incompatible with this installation; keep your app and data" else "新版與目前安裝不相容，請保留現有 App 與資料"
        "downloading" -> if (isAppEnglish) "Downloading and verifying APK…" else "正在下載並驗證 APK…"
        "ready" -> if (isAppEnglish) "APK verified; confirm installation in Android" else "APK 已驗證，請在 Android 確認安裝"
        "permission_required" -> if (isAppEnglish) "Allow this app as an installation source, then continue installation" else "允許此 App 安裝來源後，請點「繼續安裝」"
        "download_failed" -> if (isAppEnglish) "Download or verification failed; retry" else "下載或驗證失敗，請重試"
        "install_failed" -> if (isAppEnglish) "Installation could not start; retry or check device restrictions" else "無法開啟安裝，請重試或檢查裝置限制"
        "check_failed" -> if (isAppEnglish) "Unable to check updates; try again later" else "無法檢查更新，請稍後重試"
        else -> if (isAppEnglish) "Check for an update or view the official download source" else "檢查是否有新版，或查看官方下載來源"
    }

    // Navigation & Screen titles
    val home: String get() = if (isAppEnglish) "Home" else "首頁"
    val alarm: String get() = if (isAppEnglish) "Alarm" else "鬧鐘"
    val folders: String get() = if (isAppEnglish) "Schedule groups" else "行程群組"
    val stopwatch: String get() = if (isAppEnglish) "Stopwatch" else "碼錶"
    val timer: String get() = if (isAppEnglish) "Timer" else "計時"
    val settings: String get() = if (isAppEnglish) "Settings" else "設定"
    val account: String get() = if (isAppEnglish) "Account" else "帳號"
    val menu: String get() = if (isAppEnglish) "Menu" else "選單"
    val back: String get() = if (isAppEnglish) "Back" else "返回"

    // Alarm screen
    val single: String get() = if (isAppEnglish) "Single" else "單次"
    val repeat: String get() = if (isAppEnglish) "Repeat" else "多次"
    val noSingleAlarms: String get() = if (isAppEnglish) "No single alarms" else "尚無單次鬧鐘"
    val noRepeatAlarms: String get() = if (isAppEnglish) "No repeat alarms" else "尚無重複鬧鐘"
    val tapPlusToAdd: String get() = if (isAppEnglish) "Tap + to add" else "點擊 + 新增"
    val nextAlarmShort: String get() = if (isAppEnglish) "Next" else "下一響"
    val enabledShort: String get() = if (isAppEnglish) "Enabled" else "已啟用"
    val once: String get() = if (isAppEnglish) "Once" else "單次"
    val everyDay: String get() = if (isAppEnglish) "Every day" else "每天"
    val weekdays: String get() = if (isAppEnglish) "Weekdays" else "平日"
    val weekend: String get() = if (isAppEnglish) "Weekend" else "週末"
    fun weekdayName(day: Int): String {
        val zh = listOf("", "週一", "週二", "週三", "週四", "週五", "週六", "週日")
        val en = listOf("", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        return if (isAppEnglish) en.getOrElse(day) { "?" } else zh.getOrElse(day) { "?" }
    }

    // Alarm edit screen
    val editAlarm: String get() = if (isAppEnglish) "Edit Alarm" else "編輯鬧鐘"
    val newAlarm: String get() = if (isAppEnglish) "New Alarm" else "新增鬧鐘"
    val save: String get() = if (isAppEnglish) "Save" else "儲存"
    val folderLabel: String get() = if (isAppEnglish) "Schedule group" else "行程群組"
    val repeatDaysLabel: String get() = if (isAppEnglish) "Repeat days" else "重複日"
    val snoozeLabel: String get() = if (isAppEnglish) "Snooze" else "貪睡"
    val snoozeSubtitle: String get() = if (isAppEnglish) "Delay alarm" else "延後響鈴"
    val snoozeIntervalLabel: String get() = if (isAppEnglish) "Snooze Interval" else "貪睡間隔"
    val vibrateOnlyLabel: String get() = if (isAppEnglish) "Vibrate Only" else "僅震動"
    val vibrateOnlySubtitle: String get() = if (isAppEnglish) "Silent but vibrate" else "靜音時仍震動"
    val deleteAlarmLabel: String get() = if (isAppEnglish) "Delete Alarm" else "刪除鬧鐘"
    val keepAfterRingingLabel: String get() = if (isAppEnglish) "Keep After Ringing" else "響鈴後保留"
    val keepAfterRingingSubtitle: String get() = if (isAppEnglish) "Don't delete one-time alarms" else "單次鬧鐘不自動刪除"
    val maxSnoozeCountLabel: String get() = if (isAppEnglish) "Max Snooze" else "最多貪睡"
    val unlimited: String get() = if (isAppEnglish) "Unlimited" else "無限制"
    fun times(n: Int): String = if (isAppEnglish) "$n×" else "$n 次"
    val addOneMinute: String get() = if (isAppEnglish) "+1 min" else "+1 分"
    val noneLabel: String get() = if (isAppEnglish) "None" else "無"
    val alarmTitleHint: String get() = if (isAppEnglish) "Alarm title (optional)" else "鬧鐘標題（選填）"
    val hourFullLabel: String get() = if (isAppEnglish) "Hour" else "小時"
    val minuteFullLabel: String get() = if (isAppEnglish) "Minute" else "分鐘"
    fun minutesSuffix(min: Int): String = if (isAppEnglish) "$min min" else "$min 分鐘"
    val ringtoneLabel: String get() = if (isAppEnglish) "Ringtone" else "鈴聲"
    val ringtoneDefault: String get() = if (isAppEnglish) "Default alarm sound" else "預設鬧鐘鈴聲"
    val ringtoneSilent: String get() = if (isAppEnglish) "Silent" else "靜音"
    val ringtonePickerTitle: String get() = if (isAppEnglish) "Select ringtone" else "選擇鈴聲"

    // Alarm ringing screen
    fun snoozeReminder(min: Int): String = if (isAppEnglish) "Remind in $min min" else "${min}分鐘後提醒"
    val slideToClose: String get() = if (isAppEnglish) "Slide up to dismiss" else "滑動關閉鬧鐘"

    // Alarm service & notification
    val alarmDefaultTitle: String get() = if (isAppEnglish) "Alarm" else "鬧鐘"
    val alarmRinging: String get() = if (isAppEnglish) "Alarm ringing" else "鬧鐘響鈴中"
    val snoozeAction: String get() = if (isAppEnglish) "Snooze" else "延後"
    val dismissAction: String get() = if (isAppEnglish) "Dismiss" else "關閉"

    // Timer
    val tapToEdit: String get() = if (isAppEnglish) "Tap to edit" else "點擊編輯"
    val timeUp: String get() = if (isAppEnglish) "Time's up!" else "時間到！"
    val setTime: String get() = if (isAppEnglish) "Set Time" else "設定時間"
    val hourLabel: String get() = if (isAppEnglish) "H" else "時"
    val minuteLabel: String get() = if (isAppEnglish) "M" else "分"
    val secondLabel: String get() = if (isAppEnglish) "S" else "秒"
    val confirm: String get() = if (isAppEnglish) "Confirm" else "確認"
    val cancel: String get() = if (isAppEnglish) "Cancel" else "取消"

    // Stopwatch
    val lap: String get() = if (isAppEnglish) "Lap" else "圈次"
    val reset: String get() = if (isAppEnglish) "Reset" else "重置"
    val start: String get() = if (isAppEnglish) "Start" else "開始"
    val pause: String get() = if (isAppEnglish) "Pause" else "暫停"

    // Settings
    val language: String get() = if (isAppEnglish) "Language" else "語言"
    val theme: String get() = if (isAppEnglish) "Theme" else "主題"
    val darkMode: String get() = if (isAppEnglish) "Dark" else "深色"
    val lightMode: String get() = if (isAppEnglish) "Light" else "淺色"
    val timezone: String get() = if (isAppEnglish) "Timezone" else "時區"
    val timezoneSystem: String get() = if (isAppEnglish) "System Default" else "跟隨系統"
    val timezoneSearch: String get() = if (isAppEnglish) "Search timezone..." else "搜尋時區..."
    val timezoneSelect: String get() = if (isAppEnglish) "Select Timezone" else "選擇時區"
    val timezoneReset: String get() = if (isAppEnglish) "Reset to System" else "重置為系統時區"

    // Folders
    val newFolder: String get() = if (isAppEnglish) "New schedule group" else "新增行程群組"
    val customFolders: String get() = if (isAppEnglish) "Schedule groups" else "行程群組"
    val emptyFolder: String get() = if (isAppEnglish) "This schedule group has no alarms" else "此行程群組尚無鬧鐘"
    val deleteFolder: String get() = if (isAppEnglish) "Delete schedule group" else "刪除行程群組"
    val duplicateFolder: String get() = if (isAppEnglish) "Duplicate schedule group" else "複製行程群組"
    val folderActions: String get() = if (isAppEnglish) "Schedule group actions" else "行程群組操作"
    fun folderCopyName(name: String, suffix: Int? = null): String = if (isAppEnglish) {
        if (suffix == null) "$name copy" else "$name copy $suffix"
    } else {
        if (suffix == null) "$name 副本" else "$name 副本 $suffix"
    }
    val duplicateFolderAlarmLimit: String get() = if (isAppEnglish) {
        "There is not enough alarm quota to duplicate this schedule group."
    } else {
        "剩餘鬧鐘額度不足，無法複製此行程群組。"
    }
    fun deleteFolderMessage(name: String, alarmCount: Int): String = if (isAppEnglish) {
        "Delete \"$name\" and its $alarmCount alarms permanently?"
    } else {
        "確定要永久刪除「$name」及其中 $alarmCount 個鬧鐘嗎？"
    }
    val folderLimitReached: String get() = if (isAppEnglish) "Folder limit reached. Upgrade to Premium for unlimited folders." else "資料夾已達上限，升級付費版可建立無限資料夾"
    fun alarmCount(count: Int): String = if (isAppEnglish) "$count alarms" else "$count 個鬧鐘"
    fun folderQuota(used: Int, max: Int): String =
        if (isAppEnglish) "Free: $used / $max folders" else "免費版：已用 $used / $max 個資料夾"
    fun timerPreset(mins: Int): String = if (isAppEnglish) "$mins min" else "$mins 分"

    fun totalDuration(totalSeconds: Int): String {
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        return if (isAppEnglish) {
            when {
                hours > 0 && minutes > 0 -> "Total: ${hours}h ${minutes}m"
                hours > 0 -> "Total: ${hours}h"
                else -> "Total: ${minutes}m"
            }
        } else {
            when {
                hours > 0 && minutes > 0 -> "共${hours}小時${minutes}分鐘"
                hours > 0 -> "共${hours}小時"
                else -> "共${minutes}分鐘"
            }
        }
    }

    // Home screen
    val homeNextAlarm: String get() = if (isAppEnglish) "Next alarm" else "下一個鬧鐘"
    val homeNoActiveAlarm: String get() = if (isAppEnglish) "No alarms set" else "尚未設定鬧鐘"
    fun homeActiveCount(n: Int): String = if (isAppEnglish) "$n active" else "$n 個已啟用"
    val goToAlarms: String get() = if (isAppEnglish) "View all alarms" else "查看所有鬧鐘"
    val reliabilityTitle: String get() = if (isAppEnglish) "Alarm reliability" else "鬧鐘可靠性"
    val reliabilityReady: String get() = if (isAppEnglish) "Ready to ring" else "已準備好響鈴"
    val reliabilityNeedsAttention: String get() = if (isAppEnglish) "Needs attention" else "需要處理"
    val reliabilityReadyDesc: String get() = if (isAppEnglish) "Core alarm safeguards are enabled." else "核心鬧鐘保護已啟用。"
    val reliabilityNeedsAttentionDesc: String get() = if (isAppEnglish) "Some settings may affect alarm delivery." else "部分設定可能影響鬧鐘準時響鈴。"
    val testAlarm: String get() = if (isAppEnglish) "Test in 30 sec" else "30 秒後測試"
    val testAlarmScheduled: String get() = if (isAppEnglish) "Test alarm will ring in 30 seconds." else "測試鬧鐘將在 30 秒後響鈴。"
    val reliabilityNotifications: String get() = if (isAppEnglish) "Notifications" else "通知權限"
    val reliabilityExactAlarm: String get() = if (isAppEnglish) "Exact alarms" else "精確鬧鐘"
    val reliabilityFullScreen: String get() = if (isAppEnglish) "Full-screen alert" else "全螢幕提醒"
    val reliabilityBattery: String get() = if (isAppEnglish) "Battery unrestricted" else "省電限制"
    val reliabilityBoot: String get() = if (isAppEnglish) "Boot reschedule" else "開機重排"
    val reliabilityOk: String get() = if (isAppEnglish) "OK" else "正常"
    val reliabilityCheck: String get() = if (isAppEnglish) "Check" else "檢查"

    // Account screen
    val currentPlan: String get() = if (isAppEnglish) "Current Plan" else "目前方案"
    val freePlan: String get() = if (isAppEnglish) "Free" else "免費版"
    val premiumPlan: String get() = if (isAppEnglish) "Premium" else "付費版"
    val upgradeToPremium: String get() = if (isAppEnglish) "Upgrade to Premium" else "升級付費版"
    val deactivatePremium: String get() = if (isAppEnglish) "Deactivate Premium" else "停用付費版"
    val unlimitedFolders: String get() = if (isAppEnglish) "Unlimited folders" else "無限資料夾"
    val unlimitedAlarms: String get() = if (isAppEnglish) "Unlimited alarms" else "無限鬧鐘"
    val cloudBackupRestore: String get() = if (isAppEnglish) "Cloud sync" else "雲端同步"
    val prioritySupport: String get() = if (isAppEnglish) "Priority support" else "優先客服支援"
    val premiumFeatures: String get() = if (isAppEnglish) "Premium features" else "付費版功能"
    val alarmTimeDuplicate: String get() = if (isAppEnglish)
        "An alarm already exists at this time in the same folder."
    else
        "此資料夾已有相同時間的鬧鐘，請選擇不同時間"
    val alarmLimitReached: String get() = if (isAppEnglish)
        "Alarm limit reached (${com.nexalarm.app.util.FeatureFlags.FREE_ALARM_LIMIT}). Upgrade to Premium for unlimited alarms."
    else
        "鬧鐘已達上限（${com.nexalarm.app.util.FeatureFlags.FREE_ALARM_LIMIT} 個），升級付費版可建立無限鬧鐘"
    fun alarmUsage(used: Int, limit: Int): String =
        if (isAppEnglish) "$used / $limit alarms" else "$used / $limit 個鬧鐘"
    val premiumUnlocked: String get() = if (isAppEnglish) "Premium Unlocked" else "付費版已解鎖"
    val usageLimits: String get() = if (isAppEnglish) "Free plan usage limits:" else "免費版使用限制："

    // Other
    val welcomeNexAlarm: String get() = if (isAppEnglish) "Welcome to NexAlarm" else "歡迎使用 NexAlarm"

    // Login / Register
    val login: String get() = if (isAppEnglish) "Login" else "登入"
    val register: String get() = if (isAppEnglish) "Register" else "註冊"
    val skip: String get() = if (isAppEnglish) "Skip" else "跳過"
    val logout: String get() = if (isAppEnglish) "Logout" else "登出"
    val loginTitle: String get() = if (isAppEnglish) "Sign in to NexAlarm" else "登入 NexAlarm"
    val loginWelcome: String get() = if (isAppEnglish) "Sign in to sync your settings across devices." else "登入後可跨裝置同步設定。"
    val usernameOrEmail: String get() = if (isAppEnglish) "Username or Email" else "帳號或 Email"
    val password: String get() = if (isAppEnglish) "Password" else "密碼"
    val displayNameOptional: String get() = if (isAppEnglish) "Display Name (optional)" else "顯示名稱（選填）"
    val loginError: String get() = if (isAppEnglish) "Login failed. Please try again." else "登入失敗，請再試一次。"
    val notLoggedIn: String get() = if (isAppEnglish) "Not signed in" else "尚未登入"
    val loginToAccount: String get() = if (isAppEnglish) "Sign in" else "登入帳號"
    val loggedInAs: String get() = if (isAppEnglish) "Signed in as" else "已登入"

    // 修改密碼
    val changePassword: String get() = if (isAppEnglish) "Change Password" else "修改密碼"
    val currentPassword: String get() = if (isAppEnglish) "Current Password" else "目前密碼"
    val newPassword: String get() = if (isAppEnglish) "New Password" else "新密碼"
    val confirmNewPassword: String get() = if (isAppEnglish) "Confirm New Password" else "確認新密碼"
    val passwordChanged: String get() = if (isAppEnglish) "Password changed successfully." else "密碼已成功修改。"
    val passwordMismatch: String get() = if (isAppEnglish) "New passwords do not match." else "兩次輸入的新密碼不一致。"
    val passwordTooShort: String get() = if (isAppEnglish) "Password must be at least 6 characters." else "密碼至少需要 6 個字元。"
    val changingPassword: String get() = if (isAppEnglish) "Changing..." else "修改中..."

    // 優惠碼
    val promoCode: String get() = if (isAppEnglish) "Promo Code" else "優惠碼"
    val promoCodeHint: String get() = if (isAppEnglish) "Have a promo code? Enter it below, or purchase via Google Play." else "有優惠碼嗎？輸入後套用，或直接透過 Google Play 購買。"
    val applyPromo: String get() = if (isAppEnglish) "Apply Promo Code" else "套用優惠碼"
    val buyWithGooglePlay: String get() = if (isAppEnglish) "Purchase via Google Play" else "透過 Google Play 購買"
    val promoSuccess: String get() = if (isAppEnglish) "Promo code applied! Premium activated." else "優惠碼套用成功，已升級付費版！"
    val promoCodeInvalid: String get() = if (isAppEnglish) "Invalid promo code." else "優惠碼無效，請確認後再試。"
    val promoCodeEmpty: String get() = if (isAppEnglish) "Please enter a promo code." else "請輸入優惠碼。"
    val validating: String get() = if (isAppEnglish) "Validating..." else "驗證中..."
    val promoNetworkError: String get() = if (isAppEnglish) "Network error. Please try again." else "網路錯誤，請稍後再試。"

    // 主題
    val themeStyle: String get() = if (isAppEnglish) "Theme Style" else "主題風格"
    val themeStyleDesc: String get() = if (isAppEnglish) "Choose your visual style" else "選擇你的視覺風格"
    val themePreview: String get() = if (isAppEnglish) "Preview" else "預覽"

    // 會議模式
    val meetingMode: String get() = if (isAppEnglish) "Meeting Mode" else "會議模式"
    val meetingModeDesc: String get() = if (isAppEnglish) "All alarms will vibrate only without ringing" else "所有鬆鐘將只震動而不響鈴"
    val meetingModeActive: String get() = if (isAppEnglish) "Meeting mode is ON" else "會議模式已開啟"

    val alarmDate: String get() = if (isAppEnglish) "Date (phone local time)" else "日期（手機當地時間）"
    val nextOccurrence: String get() = if (isAppEnglish) "Next occurrence" else "下一次此時間"
    val clearDate: String get() = if (isAppEnglish) "Clear date" else "清除日期"
    val datePassed: String get() = if (isAppEnglish) "This date/time has passed." else "此日期與時間已過，請重新選擇。"
    val aiPremiumBenefit: String get() = if (isAppEnglish) "Manage alarms with Codex / ChatGPT" else "透過 Codex／ChatGPT 管理鬧鐘"
    val aiConnectionGuide: String get() = if (isAppEnglish) "Connect Codex or ChatGPT" else "連接 Codex 或 ChatGPT"
    val aiDeviceStatus: String get() = if (isAppEnglish) "Devices and connections" else "裝置與連接狀態"
    val aiRefreshStatus: String get() = if (isAppEnglish) "Refresh status" else "重新整理狀態"
    val aiRevoke: String get() = if (isAppEnglish) "Disconnect" else "解除授權"
    val aiWaiting: String get() = if (isAppEnglish) "Waiting for phone confirmation" else "等待手機確認"
    val aiLocalTimeHint: String get() = if (isAppEnglish) "Alarms ring at each phone's local time. Offline phones remain pending." else "鬧鐘依各手機當地時間響；離線手機會顯示待接收。"
    val aiNoDevices: String get() = if (isAppEnglish) "No phones registered. Open the updated app while signed in." else "尚無已註冊手機，請登入並開啟新版 App。"
    val aiNoConnections: String get() = if (isAppEnglish) "No AI connections yet." else "尚未連接 AI 助手。"
    fun aiSyncTitle(english: Boolean) = if (english) "AI alarm update processed" else "已處理 AI 鬧鐘更新"
    fun aiSyncBody(english: Boolean) = if (english) "Open NexAlarm to review the alarm. Your assistant has the delivery result." else "開啟 NexAlarm 檢查鬧鐘，AI 助手可查詢處理結果。"
    val aiSyncNotification: String get() = if (isAppEnglish) "AI alarm updated" else "AI 鬧鐘已更新"
    // AI 整合
    val aiIntegration: String get() = if (isAppEnglish) "AI Integration" else "AI 整合"
    val aiIntegrationDesc: String get() = if (isAppEnglish) "Connect your AI assistant to manage alarms" else "連接 AI 助理，讓 AI 幫你管理鬧鐘"
    val aiSelectModel: String get() = if (isAppEnglish) "Select AI Model" else "選擇 AI 模型"
    val aiSelectHint: String get() = if (isAppEnglish) "Tap an AI to connect — it will open automatically" else "點擊 AI 即可連接，自動開啟設定頁面"
    val aiLoginRequired: String get() = if (isAppEnglish) "Please sign in first to use AI integration" else "請先登入帳號才能使用 AI 整合"
    val aiSetupFailed: String get() = if (isAppEnglish) "Unable to start secure AI setup. Please try again later." else "無法啟動安全的 AI 連接流程，請稍後再試。"
    val aiOpenLoginPage: String get() = if (isAppEnglish) "Open Login Page" else "開啟登入頁"
}
