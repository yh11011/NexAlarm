package com.nexalarm.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.ui.theme.AccentDim
import com.nexalarm.app.ui.theme.CurrentThemeVisualSpec
import com.nexalarm.app.ui.theme.DarkBorder
import com.nexalarm.app.ui.theme.DarkSurface
import com.nexalarm.app.ui.theme.PrimaryBlue
import com.nexalarm.app.ui.theme.S
import com.nexalarm.app.ui.theme.TextSecondary

enum class BottomTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val route: String
) {
    ALARM(Icons.Filled.Alarm, Icons.Outlined.Alarm, "alarm"),
    FOLDERS(Icons.Filled.Folder, Icons.Outlined.Folder, "folders"),
    STOPWATCH(Icons.Filled.Timer, Icons.Outlined.Timer, "stopwatch"),
    TIMER(Icons.Filled.HourglassBottom, Icons.Outlined.HourglassEmpty, "timer")
}

/**
 * Industry-standard Material 3 bottom navigation bar with active tonal pill indicator,
 * distinct filled/outlined iconography, and proper gesture navigation bar inset handling.
 */
@Composable
fun PagerBottomBar(
    tabs: List<BottomTab>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    currentRoute: String?,
    onTabClick: (Int) -> Unit
) {
    val onTabs = currentRoute == "tabs"
    val barAlpha = CurrentThemeVisualSpec.bottomBarAlpha

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkSurface.copy(alpha = barAlpha))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = DarkBorder.copy(alpha = 0.5f), thickness = 0.75.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = onTabs && pagerState.currentPage == index
                val label = when (tab) {
                    BottomTab.ALARM -> S.alarm
                    BottomTab.FOLDERS -> S.folders
                    BottomTab.STOPWATCH -> S.stopwatch
                    BottomTab.TIMER -> S.timer
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onTabClick(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(30.dp)
                            .clip(CircleShape)
                            .background(if (selected) AccentDim else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = label,
                            modifier = Modifier.size(22.dp),
                            tint = if (selected) PrimaryBlue else TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) PrimaryBlue else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
