package com.nexalarm.app.widget

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class WidgetResourceContractTest {

    private val mainDirectory = sequenceOf(File("src/main"), File("app/src/main"))
        .first { it.isDirectory }

    @Test
    fun manifestDeclaresAllNineStackableWidgetsAndSecureActionReceiver() {
        val manifest = xml(File(mainDirectory, "AndroidManifest.xml"))
        val receivers = manifest.getElementsByTagName("receiver")
        val widgetProviders = buildList {
            repeat(receivers.length) { index ->
                val receiver = receivers.item(index) as Element
                val metadata = receiver.getElementsByTagName("meta-data")
                if ((0 until metadata.length).any {
                        (metadata.item(it) as Element).androidAttribute("name") ==
                            "android.appwidget.provider"
                    }
                ) {
                    add(receiver.androidAttribute("name"))
                }
            }
        }

        assertEquals(
            setOf(
                ".widget.ClockWidgetProvider",
                ".widget.VerticalClockWidgetProvider",
                ".widget.WeatherClockWidgetProvider",
                ".widget.DateClockWidgetProvider",
                ".widget.FlipClockWidgetProvider",
                ".widget.NextAlarmWidgetProvider",
                ".widget.AlarmListWidgetProvider",
                ".widget.GroupFocusWidgetProvider",
                ".widget.TimerNapWidgetProvider",
            ),
            widgetProviders.toSet(),
        )
        assertEquals(9, widgetProviders.size)

        val actionReceiver = (0 until receivers.length)
            .map { receivers.item(it) as Element }
            .firstOrNull { it.androidAttribute("name") == ".widget.WidgetActionReceiver" }
        assertTrue("WidgetActionReceiver must be declared", actionReceiver != null)
        assertEquals("false", actionReceiver!!.androidAttribute("exported"))

        assertTrue(File(mainDirectory, "java/com/nexalarm/app/widget/WidgetConfigActivity.kt").isFile)
        val actions = manifest.getElementsByTagName("action")
        assertTrue(
            (0 until actions.length).any {
                (actions.item(it) as Element).androidAttribute("name") ==
                    "android.appwidget.action.APPWIDGET_CONFIGURE"
            },
        )
    }

    @Test
    fun everyWidgetConformsToHyperOsStackable4x2CardStandardAndReconfigurableConfig() {
        val expected = mapOf(
            "clock_widget_info.xml" to "@layout/widget_clock",
            "widget_vertical_info.xml" to "@layout/widget_clock_vertical",
            "widget_weather_info.xml" to "@layout/widget_clock_weather",
            "widget_date_info.xml" to "@layout/widget_clock_date",
            "widget_flip_clock_info.xml" to "@layout/widget_clock_flip",
            "widget_next_alarm_info.xml" to "@layout/widget_next_alarm_expanded",
            "widget_alarm_list_info.xml" to "@layout/widget_alarm_list_card",
            "widget_group_focus_info.xml" to "@layout/widget_group_focus_expanded",
            "widget_timer_nap_info.xml" to "@layout/widget_timer_nap_idle",
        )

        expected.forEach { (fileName, layoutRef) ->
            val provider = xml(File(mainDirectory, "res/xml/$fileName")).documentElement
            assertEquals("$fileName targetCellWidth", "4", provider.androidAttribute("targetCellWidth"))
            assertEquals("$fileName targetCellHeight", "2", provider.androidAttribute("targetCellHeight"))
            assertEquals("$fileName resizeMode", "horizontal|vertical", provider.androidAttribute("resizeMode"))
            assertEquals("$fileName initialLayout", layoutRef, provider.androidAttribute("initialLayout"))
            assertEquals("$fileName previewLayout", layoutRef, provider.androidAttribute("previewLayout"))
            assertEquals(
                "$fileName configure",
                "com.nexalarm.app.widget.WidgetConfigActivity",
                provider.androidAttribute("configure"),
            )
            assertEquals(
                "$fileName widgetFeatures",
                "reconfigurable|configuration_optional",
                provider.androidAttribute("widgetFeatures"),
            )
        }
    }

    @Test
    fun allCardLayoutsExposeUnifiedGlassBackgroundAndAccessibility() {
        val layouts = listOf(
            "widget_clock.xml",
            "widget_clock_vertical.xml",
            "widget_clock_weather.xml",
            "widget_clock_date.xml",
            "widget_clock_flip.xml",
            "widget_next_alarm_compact.xml",
            "widget_next_alarm_expanded.xml",
            "widget_alarm_list_card.xml",
            "widget_alarm_list.xml",
            "widget_group_focus_compact.xml",
            "widget_group_focus_expanded.xml",
            "widget_timer_nap_idle.xml",
            "widget_timer_nap_running.xml",
        )

        layouts.forEach { fileName ->
            val document = xml(File(mainDirectory, "res/layout/$fileName"))
            val root = document.documentElement
            assertEquals("$fileName root id", "@+id/widget_root", root.androidAttribute("id"))
            assertTrue(
                "$fileName must have contentDescription on root",
                root.androidAttribute("contentDescription").isNotBlank(),
            )
            assertFalse("$fileName must keep transparent root for glass fill", root.hasAttributeNS(ANDROID_NS, "background"))

            val allElements = document.getElementsByTagName("*")
            val ids = (0 until allElements.length).map { (allElements.item(it) as Element).androidAttribute("id") }.toSet()
            assertTrue("$fileName must include widget_bg_fill", "@+id/widget_bg_fill" in ids)
            assertTrue("$fileName must include widget_bg_stroke", "@+id/widget_bg_stroke" in ids)
        }
    }

    private fun xml(file: File) = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
    }.newDocumentBuilder().parse(file)

    private fun Element.androidAttribute(name: String): String = getAttributeNS(ANDROID_NS, name)

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}
