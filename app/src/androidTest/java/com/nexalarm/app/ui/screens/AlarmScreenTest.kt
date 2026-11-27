package com.nexalarm.app.ui.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.ui.theme.NexAlarmTheme
import com.nexalarm.app.ui.theme.S
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlarmScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyTabsShowTextOnlyAndHideSummary() {
        composeRule.setContent {
            NexAlarmTheme {
                AlarmScreen(
                    alarms = emptyList(),
                    folders = emptyList(),
                    onAlarmClick = {},
                    onAlarmToggle = {},
                )
            }
        }

        composeRule.onNodeWithText(S.noSingleAlarms).assertIsDisplayed()
        composeRule.onNodeWithText(S.tapPlusToAdd).assertIsDisplayed()
        composeRule.onAllNodesWithText(S.nextAlarmShort).assertCountEquals(0)
        composeRule.onAllNodesWithText("🔔").assertCountEquals(0)

        composeRule.onNodeWithText(S.repeat).performClick()

        composeRule.onNodeWithText(S.noRepeatAlarms).assertIsDisplayed()
        composeRule.onNodeWithText(S.tapPlusToAdd).assertIsDisplayed()
        composeRule.onAllNodesWithText(S.nextAlarmShort).assertCountEquals(0)
        composeRule.onAllNodesWithText("🔁").assertCountEquals(0)
    }

    @Test
    fun summaryVisibilityFollowsSelectedTabAlarmPresence() {
        composeRule.setContent {
            NexAlarmTheme {
                AlarmScreen(
                    alarms = listOf(
                        AlarmEntity(
                            id = 1,
                            hour = 7,
                            minute = 30,
                            isEnabled = false,
                        ),
                    ),
                    folders = emptyList(),
                    onAlarmClick = {},
                    onAlarmToggle = {},
                )
            }
        }

        composeRule.onNodeWithText(S.nextAlarmShort).assertIsDisplayed()
        composeRule.onAllNodesWithText(S.noSingleAlarms).assertCountEquals(0)

        composeRule.onNodeWithText(S.repeat).performClick()

        composeRule.onAllNodesWithText(S.nextAlarmShort).assertCountEquals(0)
        composeRule.onNodeWithText(S.noRepeatAlarms).assertIsDisplayed()
    }
}
