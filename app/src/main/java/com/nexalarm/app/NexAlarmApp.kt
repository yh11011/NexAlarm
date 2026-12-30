package com.nexalarm.app

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.nexalarm.app.data.AiDeviceRepository
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.SyncLifecyclePolicy
import com.nexalarm.app.util.AppSettingsProvider
import com.nexalarm.app.util.BillingManager
import com.nexalarm.app.util.CrashReportingManager
import com.nexalarm.app.util.FeatureFlags
import com.nexalarm.app.util.NotificationHelper
import com.nexalarm.app.widget.WidgetPreviewPublisher

/**
 * Application 類別
 * 負責 App 啟動時的初始化工作，包含背景服務場景（AlarmService 等）
 */
class NexAlarmApp : Application() {

    companion object {
        @Volatile
        private var visibleActivityCount = 0

        @Volatile
        private var visibleRingingActivityCount = 0

        val isAppVisible: Boolean
            get() = visibleActivityCount > 0

        val isRingingActivityVisible: Boolean
            get() = visibleRingingActivityCount > 0
    }

    /** Application 級單例，避免每次重組重建 BillingClient 連線 */
    val billingManager: BillingManager by lazy { BillingManager(this) }

    override fun onCreate() {
        super.onCreate()

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                visibleActivityCount++
                if (activity is com.nexalarm.app.ui.screens.AlarmRingingActivity) {
                    visibleRingingActivityCount++
                }
            }

            override fun onActivityStopped(activity: Activity) {
                visibleActivityCount = (visibleActivityCount - 1).coerceAtLeast(0)
                if (activity is com.nexalarm.app.ui.screens.AlarmRingingActivity) {
                    visibleRingingActivityCount = (visibleRingingActivityCount - 1).coerceAtLeast(0)
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })

        // 初始化遠程崩潰報告（最先初始化，自動安裝本地和遠程異常處理器）
        CrashReportingManager.init(this)

        // 建立通知頻道
        NotificationHelper.createNotificationChannels(this)

        // 初始化應用設定提供者（統一管理所有設定，外部主題包於 IO 協程背景載入）
        AppSettingsProvider.init(this)

        // 初始化功能標誌
        val settings = SettingsManager(this)
        FeatureFlags.isPremium = settings.isPremium

        // 同步專注模式自動排程並註冊下一次切換時間
        com.nexalarm.app.util.FocusModeScheduler.syncAndSchedule(this)

        // 同步行程群組星期自動排程並註冊下一次午夜切換時間
        com.nexalarm.app.util.FolderScheduleController.syncAndScheduleAsync(this)

        // Android 15+ 桌面小工具預覽：於背景 IO 協程依 App versionCode + 語系去重發布
        WidgetPreviewPublisher.publishIfNeededAsync(this)

        // 僅於已登入時排程 15 分鐘周期同步；未登入且無待反註冊時取消既有周期工作，避免冷啟動觸碰 Keystore
        val hasAuthSession = settings.hasAuthSession()
        val hasPendingUnregister = settings.hasPendingUnregistrations()
        if (SyncLifecyclePolicy.shouldSchedulePeriodicSync(hasAuthSession)) {
            AiDeviceRepository.ensurePeriodicSyncScheduled(this)
        } else if (SyncLifecyclePolicy.shouldCancelPeriodicSync(hasAuthSession, hasPendingUnregister)) {
            AiDeviceRepository.cancelPeriodicSync(this)
        }

        android.util.Log.d("NexAlarmApp", "Application initialized with CrashReportingManager and AppSettingsProvider")
    }
}
