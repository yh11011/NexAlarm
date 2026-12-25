package com.nexalarm.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nexalarm.app.ui.components.NexSegmentedRow
import com.nexalarm.app.ui.components.NexTopBar
import com.nexalarm.app.ui.theme.LocalMenuAction
import com.nexalarm.app.ui.theme.S

/**
 * Pro 專用合併時間工具頁（碼錶｜計時器），沿用鬧鐘頁的分段切換互動，
 * 讓底部導覽在加入「日曆」後仍維持清爽 4 格佈局。
 */
@Composable
fun TimeToolsScreen(
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
) {
    val openMenu = LocalMenuAction.current
    val options = listOf(S.stopwatch, S.timer)

    Column(modifier = Modifier.fillMaxSize()) {
        NexTopBar(title = S.timeTools, onMenuClick = openMenu)

        NexSegmentedRow(
            options = options,
            selectedIndex = selectedSubTab.coerceIn(0, 1),
            onSelect = onSelectSubTab,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )

        Box(modifier = Modifier.weight(1f)) {
            if (selectedSubTab == 1) {
                TimerScreen(showTopBar = false)
            } else {
                StopwatchScreen(showTopBar = false)
            }
        }
    }
}
