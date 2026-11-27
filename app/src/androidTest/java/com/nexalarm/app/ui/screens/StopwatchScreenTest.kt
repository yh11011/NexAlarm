package com.nexalarm.app.ui.screens

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nexalarm.app.ui.theme.DarkBackground
import com.nexalarm.app.ui.theme.NexAlarmTheme
import com.nexalarm.app.ui.theme.NexBackground
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StopwatchScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun timeDisplayUsesPageBackground() {
        composeRule.setContent {
            NexAlarmTheme {
                NexBackground {
                    StopwatchTimeDisplay(
                        elapsedMs = 0L,
                        hasLaps = false,
                        modifier = Modifier.width(320.dp),
                    )
                }
            }
        }

        val image = composeRule.onNodeWithText("00:00.00").captureToImage()
        val backgroundPixel = image.toPixelMap()[0, 0]

        assertEquals(DarkBackground.toArgb(), backgroundPixel.toArgb())
    }
}
