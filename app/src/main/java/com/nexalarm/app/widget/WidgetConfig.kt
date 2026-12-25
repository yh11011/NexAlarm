package com.nexalarm.app.widget

import android.content.Context
import android.content.SharedPreferences

enum class WidgetThemeStyle(val key: String) {
    SYSTEM("system"),
    MATERIAL_YOU("material_you"),
    GLASS_DARK("glass_dark"),
    GLASS_LIGHT("glass_light"),
    TRANSPARENT("transparent");

    companion object {
        fun fromKey(key: String?): WidgetThemeStyle =
            entries.firstOrNull { it.key == key } ?: GLASS_DARK
    }
}

enum class NapActionMode(val key: String) {
    TIMER("timer"),
    ONE_TIME_ALARM("one_time_alarm");

    companion object {
        fun fromKey(key: String?): NapActionMode =
            entries.firstOrNull { it.key == key } ?: TIMER
    }
}

enum class WidgetKind(val isClock: Boolean = false) {
    CLOCK_CLASSIC(isClock = true),
    CLOCK_VERTICAL(isClock = true),
    CLOCK_WEATHER(isClock = true),
    CLOCK_DATE(isClock = true),
    CLOCK_FLIP(isClock = true),
    NEXT_ALARM,
    ALARM_LIST,
    GROUP_FOCUS,
    TIMER_NAP;

    companion object {
        fun fromProviderClassName(className: String?): WidgetKind = when {
            className == null -> NEXT_ALARM
            className.endsWith("VerticalClockWidgetProvider") -> CLOCK_VERTICAL
            className.endsWith("WeatherClockWidgetProvider") -> CLOCK_WEATHER
            className.endsWith("DateClockWidgetProvider") -> CLOCK_DATE
            className.endsWith("FlipClockWidgetProvider") -> CLOCK_FLIP
            className.endsWith("ClockWidgetProvider") -> CLOCK_CLASSIC
            className.endsWith("NextAlarmWidgetProvider") -> NEXT_ALARM
            className.endsWith("AlarmListWidgetProvider") -> ALARM_LIST
            className.endsWith("GroupFocusWidgetProvider") -> GROUP_FOCUS
            className.endsWith("TimerNapWidgetProvider") -> TIMER_NAP
            else -> NEXT_ALARM
        }
    }
}

data class WidgetConfig(
    val style: WidgetThemeStyle = WidgetThemeStyle.GLASS_DARK,
    val backgroundAlphaPercent: Int = DEFAULT_ALPHA_PERCENT,
    val showNextAlarmOnClock: Boolean = true,
    val pinnedFolderId: Long? = null,
    val napActionMode: NapActionMode = NapActionMode.TIMER,
    val napPresetsMinutes: List<Int> = DEFAULT_NAP_PRESETS,
    val alarmListPage: Int = 0,
) {
    val clampedAlphaPercent: Int
        get() = backgroundAlphaPercent.coerceIn(0, 100)

    val effectivePresets: List<Int>
        get() = napPresetsMinutes
            .filter { it in 1..240 }
            .distinct()
            .take(3)
            .ifEmpty { DEFAULT_NAP_PRESETS }

    companion object {
        const val DEFAULT_ALPHA_PERCENT = 76
        val DEFAULT_NAP_PRESETS = listOf(15, 30, 45)
        val PRESET_BUNDLES: List<List<Int>> = listOf(
            listOf(10, 20, 30),
            listOf(15, 30, 45),
            listOf(25, 45, 60),
        )

        fun defaultFor(kind: WidgetKind): WidgetConfig = when (kind) {
            WidgetKind.CLOCK_CLASSIC,
            WidgetKind.CLOCK_VERTICAL,
            WidgetKind.CLOCK_WEATHER,
            WidgetKind.CLOCK_DATE -> WidgetConfig(
                style = WidgetThemeStyle.TRANSPARENT,
                backgroundAlphaPercent = 0,
                showNextAlarmOnClock = true,
            )
            WidgetKind.CLOCK_FLIP -> WidgetConfig(
                style = WidgetThemeStyle.GLASS_DARK,
                backgroundAlphaPercent = 82,
                showNextAlarmOnClock = true,
            )
            else -> WidgetConfig(
                style = WidgetThemeStyle.GLASS_DARK,
                backgroundAlphaPercent = DEFAULT_ALPHA_PERCENT,
                showNextAlarmOnClock = true,
            )
        }
    }
}

object WidgetStyleStore {
    private const val PREFS_NAME = "nexalarm_widget_prefs"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(context: Context, appWidgetId: Int, kind: WidgetKind): WidgetConfig {
        val sp = prefs(context)
        val defaults = WidgetConfig.defaultFor(kind)
        val prefix = keyPrefix(appWidgetId)
        if (!sp.contains("${prefix}style")) {
            return defaults.copy(
                alarmListPage = sp.getInt("${prefix}alarm_page", 0).coerceAtLeast(0),
            )
        }
        val presetsRaw = sp.getString("${prefix}nap_presets", null)
        val presets = presetsRaw
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: defaults.napPresetsMinutes
        val folderId = sp.getLong("${prefix}pinned_folder", -1L).takeIf { it >= 0L }
        return WidgetConfig(
            style = WidgetThemeStyle.fromKey(sp.getString("${prefix}style", defaults.style.key)),
            backgroundAlphaPercent = sp.getInt("${prefix}alpha", defaults.backgroundAlphaPercent).coerceIn(0, 100),
            showNextAlarmOnClock = sp.getBoolean("${prefix}show_next_alarm", defaults.showNextAlarmOnClock),
            pinnedFolderId = folderId,
            napActionMode = NapActionMode.fromKey(sp.getString("${prefix}nap_mode", defaults.napActionMode.key)),
            napPresetsMinutes = presets,
            alarmListPage = sp.getInt("${prefix}alarm_page", 0).coerceAtLeast(0),
        )
    }

    fun save(context: Context, appWidgetId: Int, config: WidgetConfig) {
        val prefix = keyPrefix(appWidgetId)
        prefs(context).edit()
            .putString("${prefix}style", config.style.key)
            .putInt("${prefix}alpha", config.clampedAlphaPercent)
            .putBoolean("${prefix}show_next_alarm", config.showNextAlarmOnClock)
            .putLong("${prefix}pinned_folder", config.pinnedFolderId ?: -1L)
            .putString("${prefix}nap_mode", config.napActionMode.key)
            .putString("${prefix}nap_presets", config.effectivePresets.joinToString(","))
            .putInt("${prefix}alarm_page", config.alarmListPage.coerceAtLeast(0))
            .apply()
    }

    fun saveAlarmListPage(context: Context, appWidgetId: Int, page: Int) {
        val prefix = keyPrefix(appWidgetId)
        prefs(context).edit()
            .putInt("${prefix}alarm_page", page.coerceAtLeast(0))
            .apply()
    }

    fun delete(context: Context, appWidgetId: Int) {
        val prefix = keyPrefix(appWidgetId)
        prefs(context).edit()
            .remove("${prefix}style")
            .remove("${prefix}alpha")
            .remove("${prefix}show_next_alarm")
            .remove("${prefix}pinned_folder")
            .remove("${prefix}nap_mode")
            .remove("${prefix}nap_presets")
            .remove("${prefix}alarm_page")
            .apply()
    }

    private fun keyPrefix(appWidgetId: Int): String = "w_${appWidgetId}_"
}
