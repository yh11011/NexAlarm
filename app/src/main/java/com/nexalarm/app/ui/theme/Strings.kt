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
        "premium_required" -> if (isAppEnglish) "Cloud synchronization requires Pro" else "帳號需要 Pro 方案才能使用雲端同步"
        "registration_conflict" -> if (isAppEnglish) "Phone registration conflicts; sign out and sign in again" else "手機註冊衝突，請登出再登入"
        "network_error" -> if (isAppEnglish) "Sync failed; check the network and retry" else "同步失敗，請檢查網路並重試"
        else -> if (isAppEnglish) "No synchronization confirmed; sign in and sync" else "尚未確認同步，請登入並立即同步"
    }
    fun updatePhase(phase: String): String = when (phase) {
        "checking" -> if (isAppEnglish) "Checking updates…" else "正在檢查更新…"
        "available" -> if (isAppEnglish) "A compatible update is available" else "有可相容安裝的更新"
        "current" -> if (isAppEnglish) "Up to date" else "已是最新版本"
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
    val folders: String get() = if (isAppEnglish) "Schedule groups" else "組合"
    val stopwatch: String get() = if (isAppEnglish) "Stopwatch" else "碼錶"
    val timer: String get() = if (isAppEnglish) "Timer" else "計時"
    val settings: String get() = if (isAppEnglish) "Settings" else "設定"
    val account: String get() = if (isAppEnglish) "Account" else "帳號"
    val menu: String get() = if (isAppEnglish) "Menu" else "選單"
    val back: String get() = if (isAppEnglish) "Back" else "返回"
    val moreActions: String get() = if (isAppEnglish) "More actions" else "更多操作"
    val create: String get() = if (isAppEnglish) "Create" else "建立"

    // Alarm screen
    val single: String get() = if (isAppEnglish) "Single" else "單次"
    val repeat: String get() = if (isAppEnglish) "Repeat" else "多次"
    val noSingleAlarms: String get() = if (isAppEnglish) "No single alarms" else "尚無單次鬧鐘"
    val noRepeatAlarms: String get() = if (isAppEnglish) "No repeat alarms" else "尚無重複鬧鐘"
    val tapPlusToAdd: String get() = if (isAppEnglish) "Tap + to add" else "點擊 + 新增"
    val nextAlarmShort: String get() = if (isAppEnglish) "Next" else "下一響"
    val enabledShort: String get() = if (isAppEnglish) "Enabled" else "已啟用"
    val allAlarmsOff: String get() = if (isAppEnglish) "All alarms are off" else "所有鬧鐘皆已關閉"
    val once: String get() = if (isAppEnglish) "Once" else "單次"
    val everyDay: String get() = if (isAppEnglish) "Every day" else "每天"
    val weekdays: String get() = if (isAppEnglish) "Weekdays" else "平日"
    val weekend: String get() = if (isAppEnglish) "Weekend" else "週末"
    fun weekdayName(day: Int): String {
        val zh = listOf("", "週一", "週二", "週三", "週四", "週五", "週六", "週日")
        val en = listOf("", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        return if (isAppEnglish) en.getOrElse(day) { "?" } else zh.getOrElse(day) { "?" }
    }
    fun weekdayShort(day: Int): String {
        val zh = listOf("", "一", "二", "三", "四", "五", "六", "日")
        val en = listOf("", "M", "T", "W", "T", "F", "S", "S")
        return if (isAppEnglish) en.getOrElse(day) { "?" } else zh.getOrElse(day) { "?" }
    }

    // Alarm edit screen
    val editAlarm: String get() = if (isAppEnglish) "Edit Alarm" else "編輯鬧鐘"
    val newAlarm: String get() = if (isAppEnglish) "New Alarm" else "新增鬧鐘"
    val save: String get() = if (isAppEnglish) "Save" else "儲存"
    val alarmLabelField: String get() = if (isAppEnglish) "Label" else "標籤"
    val folderLabel: String get() = if (isAppEnglish) "Schedule group" else "組合"
    val folderNameHint: String get() = if (isAppEnglish) "Group name (e.g. Morning shift)" else "組合名稱（例如：早班、課表）"
    val scheduleSection: String get() = if (isAppEnglish) "Schedule" else "排程"
    val soundAndAlertSection: String get() = if (isAppEnglish) "Sound & Snooze" else "鈴聲與貪睡"
    val repeatDaysLabel: String get() = if (isAppEnglish) "Repeat days" else "重複日"
    val snoozeLabel: String get() = if (isAppEnglish) "Snooze" else "貪睡"
    val snoozeSubtitle: String get() = if (isAppEnglish) "Allow delaying alarm when ringing" else "響鈴時允許延後提醒"
    val snoozeIntervalLabel: String get() = if (isAppEnglish) "Snooze Interval" else "貪睡間隔"
    val vibrateOnlyLabel: String get() = if (isAppEnglish) "Vibrate Only" else "僅震動"
    val vibrateOnlySubtitle: String get() = if (isAppEnglish) "Vibrate without playing sound" else "不播放鈴聲，僅震動提醒"
    val deleteAlarmLabel: String get() = if (isAppEnglish) "Delete Alarm" else "刪除鬧鐘"
    val keepAfterRingingLabel: String get() = if (isAppEnglish) "Keep After Ringing" else "響鈴後保留"
    val keepAfterRingingSubtitle: String get() = if (isAppEnglish) "Keep one-time alarm in list after dismissed" else "單次鬧鐘關閉後不自動移除"
    val maxSnoozeCountLabel: String get() = if (isAppEnglish) "Max Snooze" else "最多貪睡"
    val unlimited: String get() = if (isAppEnglish) "Unlimited" else "無限制"
    fun times(n: Int): String = if (isAppEnglish) "$n×" else "$n 次"
    val addOneMinute: String get() = if (isAppEnglish) "+1 min" else "+1 分"
    val noneLabel: String get() = if (isAppEnglish) "None" else "無"
    val alarmTitleHint: String get() = if (isAppEnglish) "Optional label" else "輸入鬧鐘名稱（選填）"
    val hourFullLabel: String get() = if (isAppEnglish) "Hour" else "小時"
    val minuteFullLabel: String get() = if (isAppEnglish) "Minute" else "分鐘"
    fun minutesSuffix(min: Int): String = if (isAppEnglish) "$min min" else "$min 分鐘"
    val ringtoneLabel: String get() = if (isAppEnglish) "Ringtone" else "鈴聲"
    val ringtoneDefault: String get() = if (isAppEnglish) "Default alarm sound" else "預設鬧鐘鈴聲"
    val ringtoneSilent: String get() = if (isAppEnglish) "Silent" else "靜音"
    val ringtonePickerTitle: String get() = if (isAppEnglish) "Select ringtone" else "選擇鈴聲"

    // Alarm ringing screen
    fun snoozeReminder(min: Int): String = if (isAppEnglish) "Snooze $min min" else "${min} 分鐘後提醒"
    val slideToClose: String get() = if (isAppEnglish) "Slide up to dismiss" else "向上滑動關閉鬧鐘"
    val dismissAndKeep: String get() = if (isAppEnglish) "Dismiss & keep alarm" else "關閉並保留此鬧鐘"
    fun ringingDate(month: Int, day: Int, dayOfWeek: Int): String {
        return if (isAppEnglish) {
            val dowEn = listOf("", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
            val monthsEn = listOf("", "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            "${dowEn.getOrElse(dayOfWeek) { "" }}, ${monthsEn.getOrElse(month) { "" }} $day"
        } else {
            val dowZh = listOf("", "日", "一", "二", "三", "四", "五", "六")
            "${month}月${day}日 星期${dowZh.getOrElse(dayOfWeek) { "" }}"
        }
    }

    // Alarm service & notification
    val alarmDefaultTitle: String get() = if (isAppEnglish) "Alarm" else "鬧鐘"
    val alarmRinging: String get() = if (isAppEnglish) "Alarm ringing" else "鬧鐘響鈴中"
    val snoozeAction: String get() = if (isAppEnglish) "Snooze" else "延後"
    val dismissAction: String get() = if (isAppEnglish) "Dismiss" else "關閉"

    // Timer & Stopwatch
    val tapToEdit: String get() = if (isAppEnglish) "Tap time to adjust" else "點擊時間可調整"
    val timeUp: String get() = if (isAppEnglish) "Time's up!" else "時間到！"
    val setTime: String get() = if (isAppEnglish) "Set Time" else "設定時間"
    val hourLabel: String get() = if (isAppEnglish) "H" else "時"
    val minuteLabel: String get() = if (isAppEnglish) "M" else "分"
    val secondLabel: String get() = if (isAppEnglish) "S" else "秒"
    val confirm: String get() = if (isAppEnglish) "Confirm" else "確認"
    val cancel: String get() = if (isAppEnglish) "Cancel" else "取消"
    val lap: String get() = if (isAppEnglish) "Lap" else "圈次"
    val lapSplit: String get() = if (isAppEnglish) "Split" else "單圈"
    val lapTotal: String get() = if (isAppEnglish) "Total" else "總計"
    val reset: String get() = if (isAppEnglish) "Reset" else "重置"
    val start: String get() = if (isAppEnglish) "Start" else "開始"
    val pause: String get() = if (isAppEnglish) "Pause" else "暫停"

    // Settings sections & labels
    val settingsReliabilitySection: String get() = if (isAppEnglish) "Safeguards & Behavior" else "響鈴保護與模式"
    val settingsAppearanceSection: String get() = if (isAppEnglish) "Appearance & Region" else "外觀與地區"
    val settingsCloudSection: String get() = if (isAppEnglish) "Sync & Maintenance" else "同步與維護"
    val language: String get() = if (isAppEnglish) "Language" else "語言"
    val theme: String get() = if (isAppEnglish) "Theme" else "主題"
    val themePersonalization: String get() = if (isAppEnglish) "Theme & Personalization" else "主題與個人化"
    val themePersonalizationDesc: String get() = if (isAppEnglish) "Choose curated themes and preview ringing screens" else "切換精選造型主題與預覽響鈴畫面"
    val themeCuratedSection: String get() = if (isAppEnglish) "Curated Themes" else "精選造型主題"
    val themeClassicSection: String get() = if (isAppEnglish) "Classic Solid" else "經典純色"
    val themeSkinPackSection: String get() = if (isAppEnglish) "Theme Skin Packs (Full Visual Kit)" else "造型主題包（全套視覺素材）"
    val themeSkinPackBadge: String get() = if (isAppEnglish) "Full Skin" else "全套造型"
    val themeFilterSkinPacks: String get() = if (isAppEnglish) "Skin Packs" else "造型主題包"
    val themePreviewRinging: String get() = if (isAppEnglish) "Preview Ringing" else "預覽響鈴"
    val themeLivingSection: String get() = if (isAppEnglish) "Living Ambient" else "動態氛圍主題"
    val themeIllustratedSection: String get() = if (isAppEnglish) "Illustrated Themes" else "插畫版面主題"
    val themeViewAll: String get() = if (isAppEnglish) "View all" else "查看全部"
    val themeGalleryTitle: String get() = if (isAppEnglish) "Theme Studio" else "主題櫥窗"
    val themeFilterAll: String get() = if (isAppEnglish) "All" else "全部"
    val themeFilterLiving: String get() = if (isAppEnglish) "Living" else "動態氛圍"
    val themeFilterIllustrated: String get() = if (isAppEnglish) "Illustrated" else "插畫版面"
    val quickThemeSwitch: String get() = if (isAppEnglish) "Switch theme" else "切換主題"
    val themeLightGroup: String get() = if (isAppEnglish) "Daylight Comfort" else "淺色護眼"
    val themeDarkGroup: String get() = if (isAppEnglish) "Night Comfort" else "深色舒眠"
    val darkMode: String get() = if (isAppEnglish) "Dark" else "深色"
    val lightMode: String get() = if (isAppEnglish) "Light" else "淺色"
    val timezone: String get() = if (isAppEnglish) "Timezone" else "時區"
    val timezoneSystem: String get() = if (isAppEnglish) "System Default" else "跟隨系統"
    val timezoneSearch: String get() = if (isAppEnglish) "Search timezone…" else "搜尋時區…"
    val timezoneSelect: String get() = if (isAppEnglish) "Select Timezone" else "選擇時區"
    val timezoneReset: String get() = if (isAppEnglish) "Reset to System" else "重置為系統時區"

    // Folders / Schedule groups
    val newFolder: String get() = if (isAppEnglish) "New schedule group" else "新增組合"
    val customFolders: String get() = if (isAppEnglish) "Schedule groups" else "組合"
    val noFoldersYet: String get() = if (isAppEnglish) "No schedule groups yet" else "尚無組合"
    val emptyFolder: String get() = if (isAppEnglish) "This schedule group has no alarms" else "此組合尚無鬧鐘"
    val groupPausedHint: String get() = if (isAppEnglish) "Group is paused — alarms inside will not ring" else "此組合已停用，組內鬧鐘暫不響鈴"
    val deleteFolder: String get() = if (isAppEnglish) "Delete schedule group" else "刪除組合"
    val duplicateFolder: String get() = if (isAppEnglish) "Duplicate schedule group" else "複製組合"
    val folderActions: String get() = if (isAppEnglish) "Schedule group actions" else "組合操作"
    fun folderCopyName(name: String, suffix: Int? = null): String = if (isAppEnglish) {
        if (suffix == null) "$name copy" else "$name copy $suffix"
    } else {
        if (suffix == null) "$name 副本" else "$name 副本 $suffix"
    }
    val duplicateFolderAlarmLimit: String get() = if (isAppEnglish) {
        "There is not enough alarm quota to duplicate this schedule group."
    } else {
        "剩餘鬧鐘額度不足，無法複製此組合。"
    }
    fun deleteFolderMessage(name: String, alarmCount: Int): String = if (isAppEnglish) {
        "Delete \"$name\" and its $alarmCount alarms permanently?"
    } else {
        "確定要永久刪除「$name」及其中 $alarmCount 個鬧鐘嗎？"
    }
    val folderLimitReached: String get() = if (isAppEnglish) "Group limit reached. Upgrade to Pro for unlimited groups." else "組合已達上限，升級 Pro 方案可建立無限組合"
    fun alarmCount(count: Int): String = if (isAppEnglish) "$count alarms" else "$count 個鬧鐘"
    fun folderQuota(used: Int, max: Int): String =
        if (isAppEnglish) "$used / $max groups used" else "已使用 $used / $max 組"
    fun timerPreset(mins: Int): String = if (isAppEnglish) "$mins min" else "$mins 分"

    fun totalDuration(totalSeconds: Int): String {
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        return if (isAppEnglish) {
            when {
                hours > 0 && minutes > 0 -> "Total ${hours}h ${minutes}m"
                hours > 0 -> "Total ${hours}h"
                else -> "Total ${minutes}m"
            }
        } else {
            when {
                hours > 0 && minutes > 0 -> "共 ${hours} 小時 ${minutes} 分鐘"
                hours > 0 -> "共 ${hours} 小時"
                else -> "共 ${minutes} 分鐘"
            }
        }
    }

    // Home screen
    val homeNextAlarm: String get() = if (isAppEnglish) "Next alarm" else "下一個鬧鐘"
    val homeNoActiveAlarm: String get() = if (isAppEnglish) "No alarms set" else "尚未設定鬧鐘"
    fun homeActiveCount(n: Int): String = if (isAppEnglish) "$n active" else "$n 個已啟用"
    val homeActiveAlarmsLabel: String get() = if (isAppEnglish) "Active alarms" else "啟用中鬧鐘"
    val homeActiveGroupsLabel: String get() = if (isAppEnglish) "Active groups" else "啟用中組合"
    val statusActive: String get() = if (isAppEnglish) "Active" else "啟用中"
    val statusInactive: String get() = if (isAppEnglish) "Inactive" else "未啟用"
    fun statusSummaryPair(active: Int, inactive: Int): String =
        if (isAppEnglish) "Active $active · Inactive $inactive" else "啟用中 $active · 未啟用 $inactive"
    val homeStandaloneAlarmsTitle: String get() = if (isAppEnglish) "Standalone alarms" else "獨立鬧鐘"
    val homeGroupsTitle: String get() = if (isAppEnglish) "Schedule groups" else "組合"
    val homeNoStandaloneAlarms: String get() = if (isAppEnglish) "No standalone alarms yet" else "尚無獨立鬧鐘"
    val goToAlarms: String get() = if (isAppEnglish) "Manage alarms" else "管理所有鬧鐘"
    val goToGroups: String get() = if (isAppEnglish) "Manage groups" else "管理組合"
    val viewAll: String get() = if (isAppEnglish) "View all" else "查看全部"
    val openFullPage: String get() = if (isAppEnglish) "Open details" else "前往詳細頁面"
    val manageSchedules: String get() = if (isAppEnglish) "Manage schedules" else "管理全部排程"
    val statusOn: String get() = if (isAppEnglish) "On" else "已開啟"
    val statusOff: String get() = if (isAppEnglish) "Off" else "已關閉"
    fun focusScheduleCount(n: Int): String =
        if (isAppEnglish) "$n schedule${if (n == 1) "" else "s"}" else "$n 組排程"

    fun dayPeriodLabel(hour: Int): String = when (hour) {
        in 5..8 -> if (isAppEnglish) "Dawn" else "清晨"
        in 9..11 -> if (isAppEnglish) "Morning" else "上午"
        in 12..17 -> if (isAppEnglish) "Afternoon" else "午後"
        in 18..22 -> if (isAppEnglish) "Evening" else "夜晚"
        else -> if (isAppEnglish) "Late night" else "深夜"
    }

    fun circadianGreeting(hour: Int): String = when (hour) {
        in 5..10 -> if (isAppEnglish) "Good morning" else "早安，開啟清爽的一天"
        in 11..16 -> if (isAppEnglish) "Good afternoon" else "午安，保持穩定節奏"
        in 17..21 -> if (isAppEnglish) "Good evening" else "晚安，慢慢放鬆步調"
        else -> if (isAppEnglish) "Rest well tonight" else "夜深了，安心好眠"
    }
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
    val premiumPlan: String get() = if (isAppEnglish) "Pro" else "Pro 方案"
    val upgradeToPremium: String get() = if (isAppEnglish) "Upgrade to Pro" else "升級 Pro 方案"
    val deactivatePremium: String get() = if (isAppEnglish) "Deactivate Pro" else "停用 Pro 方案"
    val unlimitedFolders: String get() = if (isAppEnglish) "Unlimited schedule groups" else "無限組合"
    val unlimitedAlarms: String get() = if (isAppEnglish) "Unlimited alarms" else "無限鬧鐘數量"
    val cloudBackupRestore: String get() = if (isAppEnglish) "Cross-device cloud sync" else "跨裝置雲端同步"
    val prioritySupport: String get() = if (isAppEnglish) "Priority support" else "優先客服支援"
    val premiumFeatures: String get() = if (isAppEnglish) "Pro benefits" else "Pro 方案專屬權益"
    val alarmTimeDuplicate: String get() = if (isAppEnglish)
        "An alarm already exists at this time in the same group."
    else
        "此組合已有相同時間的鬧鐘，請選擇不同時間"
    val alarmLimitReached: String get() = if (isAppEnglish)
        "Alarm limit reached (${com.nexalarm.app.util.FeatureFlags.FREE_ALARM_LIMIT}). Upgrade to Pro for unlimited alarms."
    else
        "鬧鐘已達上限（${com.nexalarm.app.util.FeatureFlags.FREE_ALARM_LIMIT} 個），升級 Pro 方案可建立無限鬧鐘"
    fun alarmUsage(used: Int, limit: Int): String =
        if (isAppEnglish) "$used / $limit alarms" else "$used / $limit 個鬧鐘"
    val premiumUnlocked: String get() = if (isAppEnglish) "All features unlocked permanently" else "已解鎖所有進階功能與雲端同步"
    val usageLimits: String get() = if (isAppEnglish) "Current quota usage" else "目前額度使用量"

    // Other
    val welcomeNexAlarm: String get() = if (isAppEnglish) "Welcome to NexAlarm" else "歡迎使用 NexAlarm"

    // Login / Register
    val login: String get() = if (isAppEnglish) "Login" else "登入"
    val register: String get() = if (isAppEnglish) "Register" else "註冊"
    val skip: String get() = if (isAppEnglish) "Skip" else "跳過"
    val logout: String get() = if (isAppEnglish) "Sign out" else "登出"
    val loginTitle: String get() = if (isAppEnglish) "Account" else "帳號登入"
    val loginWelcome: String get() = if (isAppEnglish) "Sign in to sync your alarms and schedule groups across devices." else "登入帳號即可跨裝置同步鬧鐘與組合。"
    val usernameOrEmail: String get() = if (isAppEnglish) "Username or Email" else "帳號或 Email"
    val password: String get() = if (isAppEnglish) "Password" else "密碼"
    val displayNameOptional: String get() = if (isAppEnglish) "Display Name (optional)" else "顯示名稱（選填）"
    val loginError: String get() = if (isAppEnglish) "Login failed. Please try again." else "登入失敗，請再試一次。"
    val notLoggedIn: String get() = if (isAppEnglish) "Not signed in" else "尚未登入帳號"
    val notLoggedInSubtitle: String get() = if (isAppEnglish) "Sign in to enable cloud sync" else "登入以啟用雲端同步"
    val loginToAccount: String get() = if (isAppEnglish) "Sign in" else "登入"
    val loggedInAs: String get() = if (isAppEnglish) "Signed in" else "已登入"

    // 修改密碼
    val changePassword: String get() = if (isAppEnglish) "Change Password" else "修改密碼"
    val currentPassword: String get() = if (isAppEnglish) "Current Password" else "目前密碼"
    val newPassword: String get() = if (isAppEnglish) "New Password" else "新密碼"
    val confirmNewPassword: String get() = if (isAppEnglish) "Confirm New Password" else "確認新密碼"
    val passwordChanged: String get() = if (isAppEnglish) "Password changed successfully." else "密碼已成功修改。"
    val passwordMismatch: String get() = if (isAppEnglish) "New passwords do not match." else "兩次輸入的新密碼不一致。"
    val passwordTooShort: String get() = if (isAppEnglish) "Password must be at least 6 characters." else "密碼至少需要 6 個字元。"
    val changingPassword: String get() = if (isAppEnglish) "Changing…" else "修改中…"

    // 優惠碼
    val promoCode: String get() = if (isAppEnglish) "Promo Code" else "優惠碼"
    val promoCodeHint: String get() = if (isAppEnglish) "Have a promo code? Enter it below, or purchase via Google Play." else "輸入優惠碼直接啟用，或透過 Google Play 購買。"
    val applyPromo: String get() = if (isAppEnglish) "Apply Promo Code" else "套用優惠碼"
    val buyWithGooglePlay: String get() = if (isAppEnglish) "Purchase via Google Play" else "透過 Google Play 購買"
    val promoSuccess: String get() = if (isAppEnglish) "Promo code applied! Pro activated." else "優惠碼套用成功，已升級 Pro 方案！"
    val promoCodeInvalid: String get() = if (isAppEnglish) "Invalid promo code." else "優惠碼無效，請確認後再試。"
    val promoCodeEmpty: String get() = if (isAppEnglish) "Please enter a promo code." else "請輸入優惠碼。"
    val validating: String get() = if (isAppEnglish) "Validating…" else "驗證中…"
    val promoNetworkError: String get() = if (isAppEnglish) "Network error. Please try again." else "網路錯誤，請稍後再試。"

    // 主題
    val themeStyle: String get() = if (isAppEnglish) "Appearance" else "主題模式"
    val themeStyleDesc: String get() = if (isAppEnglish) "Choose your visual style" else "選擇你的視覺風格"
    val themePreview: String get() = if (isAppEnglish) "Preview" else "預覽"

    // 專注模式（原會議模式）
    val meetingMode: String get() = if (isAppEnglish) "Focus Mode" else "專注模式"
    val meetingModeDesc: String get() = if (isAppEnglish) "Silence all alarm sound and vibration; show visual alert only" else "所有鬧鐘完全靜音（不響鈴、不震動），僅顯示提醒通知或畫面"
    val meetingModeActive: String get() = if (isAppEnglish) "Focus mode is ON" else "專注模式已開啟"
    val focusSchedulesTitle: String get() = if (isAppEnglish) "Auto schedule" else "自動排程"
    val focusAddSchedule: String get() = if (isAppEnglish) "Add" else "新增時段"
    val focusEditSchedule: String get() = if (isAppEnglish) "Edit schedule" else "編輯專注時段"
    val focusNewSchedule: String get() = if (isAppEnglish) "New focus schedule" else "新增專注時段"
    val focusNoSchedules: String get() = if (isAppEnglish) "No auto schedules set. Add time windows to toggle Focus Mode automatically." else "尚未設定自動排程，新增時段即可定時自動開啟與關閉。"
    val focusStartTime: String get() = if (isAppEnglish) "Start" else "開始時間"
    val focusEndTime: String get() = if (isAppEnglish) "End" else "結束時間"
    val focusLabelHint: String get() = if (isAppEnglish) "Label (optional, e.g. Work, Study)" else "標籤（選填，例如：開會、讀書）"
    val focusOvernightBadge: String get() = if (isAppEnglish) "Next day" else "隔日"
    fun focusOvernightHint(endTime: String): String =
        if (isAppEnglish) "Overnight schedule: ends at $endTime the next day" else "跨日排程：將於隔日 $endTime 自動關閉"
    val focusSameTimeError: String get() = if (isAppEnglish) "Start and end times cannot be the same." else "開始與結束時間不能相同。"
    val focusSelectDayError: String get() = if (isAppEnglish) "Select at least one day." else "請至少選擇一天。"
    val focusDeleteSchedule: String get() = if (isAppEnglish) "Delete" else "刪除"
    val focusActiveBySchedule: String get() = if (isAppEnglish) "Schedule active" else "排程生效中"
    fun focusNextOn(time: String): String =
        if (isAppEnglish) "Turns on at $time" else "將於 $time 自動開啟"
    fun focusNextOff(time: String): String =
        if (isAppEnglish) "Turns off at $time" else "將於 $time 自動關閉"

    // 行程群組（資料夾）自動開啟日期
    val folderAutoSchedule: String get() = if (isAppEnglish) "Auto-enable days" else "自動開啟日期"
    val folderAutoScheduleDesc: String get() = if (isAppEnglish) "Automatically enable or disable this group by weekday" else "依星期自動開啟或關閉此組合"
    val folderAutoScheduleOff: String get() = if (isAppEnglish) "Off (manual)" else "未設定（手動控制）"
    fun folderAutoScheduleBadge(daysSummary: String): String =
        if (isAppEnglish) "Auto: $daysSummary" else "自動：$daysSummary"
    fun folderAutoScheduleSummary(activeDaysSummary: String): String =
        if (isAppEnglish) {
            "Auto-enables at 00:00 on $activeDaysSummary, disables on other days"
        } else {
            "於$activeDaysSummary 00:00 自動開啟，其餘日期自動關閉"
        }
    val folderAutoScheduleAllDaysHint: String get() = if (isAppEnglish) "Stays enabled every day" else "每天皆會保持開啟"
    val folderAutoScheduleManualHint: String get() = if (isAppEnglish) "Manual toggles stay active until 00:00 the next day" else "當日手動切換會保留至隔日 00:00 恢復自動排程"
    val folderAutoScheduleSelectDayError: String get() = if (isAppEnglish) "Select at least one day, or turn off auto-enable." else "請至少選擇一天，或關閉自動排程。"

    val alarmDate: String get() = if (isAppEnglish) "Specific date" else "指定日期"
    val nextOccurrence: String get() = if (isAppEnglish) "Next occurrence" else "自動（下一次此時間）"
    val clearDate: String get() = if (isAppEnglish) "Clear" else "清除"
    val datePassed: String get() = if (isAppEnglish) "This date/time has passed." else "此日期與時間已過，請重新選擇。"
    val aiPremiumBenefit: String get() = if (isAppEnglish) "Manage alarms with AI assistants" else "透過 AI 助理管理鬧鐘"
    val aiConnectionGuide: String get() = if (isAppEnglish) "Connect Codex or ChatGPT" else "開啟連接設定指南"
    val aiDeviceStatus: String get() = if (isAppEnglish) "Registered phones" else "已註冊裝置"
    val aiAuthorizedClients: String get() = if (isAppEnglish) "Authorized assistants" else "已授權 AI 助理"
    val aiRefreshStatus: String get() = if (isAppEnglish) "Refresh" else "重新整理"
    val aiRevoke: String get() = if (isAppEnglish) "Revoke" else "解除"
    val aiRemoveDevice: String get() = if (isAppEnglish) "Remove" else "移除"
    val aiCurrentDevice: String get() = if (isAppEnglish) "This phone" else "目前裝置"
    val aiWaiting: String get() = if (isAppEnglish) "Waiting for phone confirmation" else "等待手機確認"
    val aiLocalTimeHint: String get() = if (isAppEnglish) "Alarms ring at each phone's local time. Offline phones sync when back online." else "鬧鐘依各手機當地時間響鈴；離線手機將於連線後自動同步。"
    val aiNoDevices: String get() = if (isAppEnglish) "No phones registered yet." else "尚無已註冊手機。"
    val aiNoConnections: String get() = if (isAppEnglish) "No AI connections yet." else "尚未授權任何 AI 助理。"
    fun aiSyncTitle(english: Boolean) = if (english) "AI alarm update processed" else "已處理 AI 鬧鐘更新"
    fun aiSyncBody(english: Boolean) = if (english) "Open NexAlarm to review the alarm. Your assistant has the delivery result." else "開啟 NexAlarm 檢查鬧鐘，AI 助手可查詢處理結果。"
    val aiSyncNotification: String get() = if (isAppEnglish) "AI alarm updated" else "AI 鬧鐘已更新"
    // AI 整合
    val aiIntegration: String get() = if (isAppEnglish) "AI Integration" else "AI 助理整合"
    val aiIntegrationDesc: String get() = if (isAppEnglish) "Connect Claude, ChatGPT, or Codex via MCP" else "透過 MCP 連接 AI 助理管理鬧鐘"
    val aiSelectModel: String get() = if (isAppEnglish) "Select AI Model" else "選擇 AI 模型"
    val aiSelectHint: String get() = if (isAppEnglish) "Tap an AI to connect — it will open automatically" else "點擊 AI 即可連接，自動開啟設定頁面"
    val aiLoginRequired: String get() = if (isAppEnglish) "Sign in required" else "請先登入帳號"
    val aiSetupFailed: String get() = if (isAppEnglish) "Unable to load AI connection status." else "無法讀取連接狀態，請稍後再試。"
    val aiOpenLoginPage: String get() = if (isAppEnglish) "Open Login Page" else "開啟登入頁"

    // Pro 月曆與雙軌日期排程
    val calendar: String get() = if (isAppEnglish) "Calendar" else "日曆"
    val timeTools: String get() = if (isAppEnglish) "Time" else "計時"
    val today: String get() = if (isAppEnglish) "Today" else "今天"
    val scheduleModeWeekdays: String get() = if (isAppEnglish) "By weekday" else "依星期"
    val scheduleModeDates: String get() = if (isAppEnglish) "Specific dates" else "指定日期"
    val calendarFilterDatedOnly: String get() = if (isAppEnglish) "Dated only" else "只看指定日期"
    val calendarFilterAll: String get() = if (isAppEnglish) "All alarms" else "全部排程"
    val calendarNoAlarmsOnDay: String get() = if (isAppEnglish) "No alarms scheduled on this day" else "這一天沒有排程鬧鐘"
    val calendarAddForDay: String get() = if (isAppEnglish) "Add alarm" else "新增鬧鐘"
    val calendarEditGroupDates: String get() = if (isAppEnglish) "Edit dates" else "調整日期"
    val calendarPastBadge: String get() = if (isAppEnglish) "Past" else "歷史紀錄"
    val calendarGroupBadge: String get() = if (isAppEnglish) "Group" else "群組排班"
    val calendarWeeklyHint: String get() = if (isAppEnglish) "Showing weekly schedules. Add dated alarms or shift schedules to switch to focused date view." else "目前顯示每週重複排程；設定指定日期或班表後將自動聚焦日期排程。"
    val selectDates: String get() = if (isAppEnglish) "Select dates" else "選擇日期"
    val selectDatesHint: String get() = if (isAppEnglish) "Tap dates to toggle" else "點選日曆上的日期可多選"
    val selectAtLeastOneDate: String get() = if (isAppEnglish) "Please select at least one future date." else "請至少選擇一個未來的日期。"
    val folderAutoScheduleSelectDateError: String get() = if (isAppEnglish) "Select at least one date, or turn off auto-enable." else "請至少選擇一個日期，或關閉自動排程。"
    val calendarPremiumBenefit: String get() = if (isAppEnglish) "Calendar view & shift/date scheduling" else "月曆排程視圖與指定日期班表"
    fun calendarMonthTitle(year: Int, month: Int): String =
        if (isAppEnglish) {
            val monthName = java.time.Month.of(month).getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH)
            "$monthName $year"
        } else {
            "${year}年${month}月"
        }
    fun calendarDaySheetTitle(month: Int, day: Int, dayOfWeekIso: Int): String =
        if (isAppEnglish) {
            val monthName = java.time.Month.of(month).getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH)
            "$monthName $day · ${weekdayName(dayOfWeekIso)}"
        } else {
            "${month}月${day}日 ${weekdayName(dayOfWeekIso)}"
        }
    fun selectedDatesCount(count: Int): String =
        if (isAppEnglish) "$count date${if (count == 1) "" else "s"} selected" else "已選 $count 天"
    fun folderDateScheduleSummary(totalCount: Int, nextDateShort: String?): String =
        if (isAppEnglish) {
            if (nextDateShort != null) "$totalCount dates · Next $nextDateShort"
            else "$totalCount dates (completed)"
        } else {
            if (nextDateShort != null) "指定 $totalCount 天・下次 $nextDateShort"
            else "指定 $totalCount 天（已結束）"
        }
    fun folderDateScheduleDetailHint(totalCount: Int, upcomingCount: Int): String =
        if (isAppEnglish) {
            "Auto-enables at 00:00 on $totalCount selected date(s) ($upcomingCount upcoming), disables on other days"
        } else {
            "已選 $totalCount 個指定日期（含未來 $upcomingCount 天），於當日 00:00 自動開啟、其餘日期關閉"
        }
    fun multiDateSummary(firstShort: String, count: Int): String =
        if (isAppEnglish) "$firstShort +${count - 1} more" else "$firstShort 等 $count 天"
}
