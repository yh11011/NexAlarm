package com.nexalarm.app.ui.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.theme.NexAlarmTheme
import com.nexalarm.app.ui.theme.S
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FolderDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyGroupShowsPlainTextWithoutEmojiClutter() {
        composeRule.setContent {
            NexAlarmTheme {
                FolderDetailScreen(
                    folder = FolderEntity(id = 1L, name = "Morning Shift", emoji = "briefcase"),
                    alarms = emptyList(),
                    onBack = {},
                    onToggleFolder = {},
                    onAddAlarm = {},
                    onAlarmClick = {},
                )
            }
        }

        composeRule.onNodeWithText("Morning Shift").assertIsDisplayed()
        composeRule.onNodeWithText(S.emptyFolder).assertIsDisplayed()
        composeRule.onNodeWithText(S.tapPlusToAdd).assertIsDisplayed()
        composeRule.onAllNodesWithText("🕐").assertCountEquals(0)
    }
}
