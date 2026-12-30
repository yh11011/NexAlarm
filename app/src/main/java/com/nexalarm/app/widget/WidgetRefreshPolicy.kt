package com.nexalarm.app.widget

/**
 * Pure Kotlin decision policy for widget preview deduplication and refresh short-circuiting.
 */
object WidgetRefreshPolicy {
    const val MIN_PREVIEW_API_LEVEL = 35
    const val INVALID_APPWIDGET_ID = 0

    fun previewDedupKey(
        versionCode: Long,
        isEnglish: Boolean,
        systemLocaleTag: String,
    ): String {
        val normalizedLocale = systemLocaleTag.trim().ifBlank { "und" }
        val appLang = if (isEnglish) "en" else "zh"
        return "$versionCode|$appLang|$normalizedLocale"
    }

    fun shouldPublishPreviews(
        sdkInt: Int,
        lastPublishedKey: String?,
        currentKey: String,
    ): Boolean = sdkInt >= MIN_PREVIEW_API_LEVEL && lastPublishedKey != currentKey

    fun hasAnyActiveWidgets(providerWidgetIds: Collection<IntArray>): Boolean =
        providerWidgetIds.any { ids -> ids.any { it != INVALID_APPWIDGET_ID } }

    fun shouldSkipRefreshAll(providerWidgetIds: Collection<IntArray>): Boolean =
        !hasAnyActiveWidgets(providerWidgetIds)

    fun filterValidWidgetIds(appWidgetIds: IntArray): List<Int> =
        appWidgetIds
            .asSequence()
            .filter { it != INVALID_APPWIDGET_ID }
            .distinct()
            .toList()
}
