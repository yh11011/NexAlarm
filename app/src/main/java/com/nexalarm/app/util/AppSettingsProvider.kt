package com.nexalarm.app.util

import android.content.Context
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.ui.theme.AppTheme
import com.nexalarm.app.ui.theme.ThemePackLoader
import com.nexalarm.app.ui.theme.ThemePackRegistry
import com.nexalarm.app.ui.theme.toSupportedTheme
import com.nexalarm.app.ui.theme.toThemePack
import com.nexalarm.app.widget.WidgetPreviewPublisher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 統一的應用設定提供者
 *
 * 設計目的：
 * - 作為全域設定的單一真實源（Single Source of Truth）
 * - 在 Compose UI 層和非 Compose 背景服務層之間協調狀態
 * - 防止競態條件和狀態不一致
 *
 * 執行緒安全性：
 * - SharedPreferences 操作在主執行緒安全（Android 框架保證）
 * - 外部主題包磁碟掃描於背景 IO 協程執行，避免阻塞冷啟動主執行緒
 * - Compose 的 MutableState 於主執行緒更新
 */
object AppSettingsProvider {
    private const val TAG = "AppSettingsProvider"
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var appContext: Context
    private lateinit var settingsManager: SettingsManager

    // Compose 層使用（自動感應 UI 更新）
    val isDarkThemeMutableState = mutableStateOf(true)
    val isAppEnglishMutableState = mutableStateOf(false)
    val timeZoneIdMutableState = mutableStateOf<String?>(null)
    val currentThemeMutableState = mutableStateOf(AppTheme.MINIMALIST)
    val currentThemePackMutableState = mutableStateOf(ThemePackRegistry.defaultPack)

    /**
     * 初始化設定提供者
     * 必須在應用啟動時呼叫一次（NexAlarmApp.onCreate 中）
     */
    fun init(context: Context) {
        val resolvedContext = context.applicationContext ?: context
        appContext = resolvedContext
        settingsManager = SettingsManager(resolvedContext)

        val savedId = settingsManager.themeId
        val resolvedPack = ThemePackRegistry.resolve(savedId)
        val supportedTheme = AppTheme.fromId(savedId).toSupportedTheme()
        settingsManager.isDarkMode = resolvedPack.colors.isDark
        currentThemeMutableState.value = supportedTheme
        currentThemePackMutableState.value = resolvedPack
        isDarkThemeMutableState.value = resolvedPack.colors.isDark
        isAppEnglishMutableState.value = settingsManager.isEnglish
        timeZoneIdMutableState.value = settingsManager.timeZoneId

        // 將外部主題包的磁碟目錄與 JSON 掃描移離冷啟動主執行緒
        ioScope.launch {
            val loadedPacks = runCatching {
                ThemePackLoader.loadInstalledExternalPacks(resolvedContext)
            }.onFailure { err ->
                Log.w(TAG, "Failed to load external theme packs on IO", err)
            }.getOrDefault(emptyList())

            ThemePackRegistry.registerExternalPacks(loadedPacks)
            if (loadedPacks.isEmpty()) return@launch

            val activeSavedId = settingsManager.themeId
            val matchingExternal = loadedPacks.firstOrNull { it.id == activeSavedId } ?: return@launch
            withContext(Dispatchers.Main.immediate) {
                if (settingsManager.themeId == matchingExternal.id) {
                    settingsManager.isDarkMode = matchingExternal.colors.isDark
                    currentThemeMutableState.value = AppTheme.fromId(matchingExternal.id).toSupportedTheme()
                    currentThemePackMutableState.value = matchingExternal
                    isDarkThemeMutableState.value = matchingExternal.colors.isDark
                }
            }
        }
    }

    /**
     * 取得目前的深色模式設定
     * 推薦在非 Compose 環境中使用（如 AlarmService）
     */
    fun getDarkMode(): Boolean {
        return if (::settingsManager.isInitialized) {
            settingsManager.isDarkMode
        } else {
            isDarkThemeMutableState.value
        }
    }

    /**
     * 設定深色模式
     * 同時更新 Compose State 和 SharedPreferences
     */
    fun setDarkMode(isDark: Boolean) {
        if (::settingsManager.isInitialized) {
            settingsManager.isDarkMode = isDark
        }
        isDarkThemeMutableState.value = isDark
    }

    /**
     * 取得目前的語言設定
     * 推薦在非 Compose 環境中使用（如 AlarmService）
     */
    fun getLanguageEnglish(): Boolean {
        return if (::settingsManager.isInitialized) {
            settingsManager.isEnglish
        } else {
            isAppEnglishMutableState.value
        }
    }

    /**
     * 設定語言
     * 同時更新 Compose State 和 SharedPreferences
     */
    fun setLanguageEnglish(isEnglish: Boolean) {
        if (::settingsManager.isInitialized) {
            settingsManager.isEnglish = isEnglish
        }
        isAppEnglishMutableState.value = isEnglish
        if (::appContext.isInitialized) {
            WidgetPreviewPublisher.publishIfNeededAsync(appContext)
        }
    }

    /** 設定內建主題，同時更新 ThemePack、Compose State 和 SharedPreferences */
    fun setTheme(theme: AppTheme) {
        val supportedTheme = theme.toSupportedTheme()
        val pack = supportedTheme.toThemePack()
        if (::settingsManager.isInitialized) {
            settingsManager.themeId = pack.id
            // 同步深色模式標誌（給非主題感知的系統元件使用）
            settingsManager.isDarkMode = pack.colors.isDark
        }
        currentThemeMutableState.value = supportedTheme
        currentThemePackMutableState.value = pack
        isDarkThemeMutableState.value = pack.colors.isDark
    }

    /** 依 ThemePack ID 切換主題包（同時支援內建主題包與外部下載 JSON 主題包） */
    fun setThemePack(packId: String) {
        val pack = ThemePackRegistry.resolve(packId)
        val supportedTheme = AppTheme.fromId(pack.id).toSupportedTheme()
        if (::settingsManager.isInitialized) {
            settingsManager.themeId = pack.id
            settingsManager.isDarkMode = pack.colors.isDark
        }
        currentThemeMutableState.value = supportedTheme
        currentThemePackMutableState.value = pack
        isDarkThemeMutableState.value = pack.colors.isDark
    }

    fun setTimeZoneId(timeZoneId: String?) {
        if (::settingsManager.isInitialized) {
            settingsManager.timeZoneId = timeZoneId
        }
        timeZoneIdMutableState.value = timeZoneId
    }

    fun syncFromSharedPreferences() {
        if (::settingsManager.isInitialized) {
            val savedId = settingsManager.themeId
            val pack = ThemePackRegistry.resolve(savedId)
            val supportedTheme = AppTheme.fromId(savedId).toSupportedTheme()
            settingsManager.isDarkMode = pack.colors.isDark
            currentThemeMutableState.value = supportedTheme
            currentThemePackMutableState.value = pack
            isDarkThemeMutableState.value = pack.colors.isDark
            isAppEnglishMutableState.value = settingsManager.isEnglish
            timeZoneIdMutableState.value = settingsManager.timeZoneId
        }
    }
}
