package com.nexalarm.app.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetRefreshPolicyTest {

    @Test
    fun previewDedupKeyChangesOnVersionOrLanguageOrSystemLocale() {
        val base = WidgetRefreshPolicy.previewDedupKey(83L, isEnglish = false, systemLocaleTag = "zh-TW")
        val bumpedVersion = WidgetRefreshPolicy.previewDedupKey(84L, isEnglish = false, systemLocaleTag = "zh-TW")
        val switchedLang = WidgetRefreshPolicy.previewDedupKey(83L, isEnglish = true, systemLocaleTag = "zh-TW")
        val switchedLocale = WidgetRefreshPolicy.previewDedupKey(83L, isEnglish = false, systemLocaleTag = "en-US")

        assertEquals("83|zh|zh-TW", base)
        assertNotEquals(base, bumpedVersion)
        assertNotEquals(base, switchedLang)
        assertNotEquals(base, switchedLocale)
    }

    @Test
    fun shouldPublishPreviewsRequiresApi35AndChangedKey() {
        val key = WidgetRefreshPolicy.previewDedupKey(83L, isEnglish = false, systemLocaleTag = "zh-TW")

        // Below API 35: never publish
        assertFalse(WidgetRefreshPolicy.shouldPublishPreviews(sdkInt = 34, lastPublishedKey = null, currentKey = key))
        // API 35+ first time: publish
        assertTrue(WidgetRefreshPolicy.shouldPublishPreviews(sdkInt = 35, lastPublishedKey = null, currentKey = key))
        // API 35+ same key: skip duplicate Binder IPC
        assertFalse(WidgetRefreshPolicy.shouldPublishPreviews(sdkInt = 35, lastPublishedKey = key, currentKey = key))
        // API 35+ upgraded version or changed language: republish
        val nextKey = WidgetRefreshPolicy.previewDedupKey(84L, isEnglish = false, systemLocaleTag = "zh-TW")
        assertTrue(WidgetRefreshPolicy.shouldPublishPreviews(sdkInt = 36, lastPublishedKey = key, currentKey = nextKey))
    }

    @Test
    fun shouldSkipRefreshAllWhenAllProvidersEmptyOrInvalidOnly() {
        val emptyProviders = List(9) { intArrayOf() }
        assertTrue(WidgetRefreshPolicy.shouldSkipRefreshAll(emptyProviders))
        assertFalse(WidgetRefreshPolicy.hasAnyActiveWidgets(emptyProviders))

        val invalidOnly = listOf(intArrayOf(WidgetRefreshPolicy.INVALID_APPWIDGET_ID), intArrayOf())
        assertTrue(WidgetRefreshPolicy.shouldSkipRefreshAll(invalidOnly))

        val oneActive = listOf(intArrayOf(), intArrayOf(42), intArrayOf())
        assertFalse(WidgetRefreshPolicy.shouldSkipRefreshAll(oneActive))
        assertTrue(WidgetRefreshPolicy.hasAnyActiveWidgets(oneActive))
    }

    @Test
    fun filterValidWidgetIdsRemovesInvalidAndDuplicatesPreservingOrder() {
        val filtered = WidgetRefreshPolicy.filterValidWidgetIds(
            intArrayOf(0, 12, 7, 12, 0, 25),
        )
        assertEquals(listOf(12, 7, 25), filtered)
    }
}
