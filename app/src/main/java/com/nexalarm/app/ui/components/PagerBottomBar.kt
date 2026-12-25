package com.nexalarm.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.ui.theme.LocalThemePack
import com.nexalarm.app.ui.theme.S
import com.nexalarm.app.ui.theme.ThemeAssetIcon

enum class BottomTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val route: String
) {
    ALARM(Icons.Filled.Alarm, Icons.Outlined.Alarm, "alarm"),
    CALENDAR(Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "calendar"),
    FOLDERS(Icons.Filled.Folder, Icons.Outlined.Folder, "folders"),
    STOPWATCH(Icons.Filled.Timer, Icons.Outlined.Timer, "stopwatch"),
    TIMER(Icons.Filled.HourglassBottom, Icons.Outlined.HourglassEmpty, "timer"),
    TIME_TOOLS(Icons.Filled.Timer, Icons.Outlined.Timer, "time_tools");

    companion object {
        fun tabsFor(isPremium: Boolean): List<BottomTab> =
            if (isPremium) {
                listOf(ALARM, CALENDAR, FOLDERS, TIME_TOOLS)
            } else {
                listOf(ALARM, FOLDERS, STOPWATCH, TIMER)
            }
    }
}

/**
 * Material 3 / LINE-skin-aware bottom navigation bar with animated tonal pill indicator,
 * custom ThemePack nav icons (preserving multi-tone colors when selected), subtle haptics,
 * and proper gesture bar inset handling.
 */
@Composable
fun PagerBottomBar(
    tabs: List<BottomTab>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    currentRoute: String?,
    onTabClick: (Int) -> Unit
) {
    val onTabs = currentRoute == "tabs"
    val themePack = LocalThemePack.current
    val palette = themePack.colors
    val iconPack = themePack.icons
    val barAlpha = themePack.background.bottomBarAlpha
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface.copy(alpha = barAlpha))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = palette.border.copy(alpha = 0.5f), thickness = 0.75.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = onTabs && pagerState.currentPage == index
                val pillWidth by animateDpAsState(
                    targetValue = if (selected) 58.dp else 32.dp,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 500f),
                    label = "tabPillWidth"
                )
                val pillColor by animateColorAsState(
                    targetValue = if (selected) palette.primary.copy(alpha = 0.15f) else Color.Transparent,
                    animationSpec = tween(180),
                    label = "tabPillColor"
                )
                val contentTint by animateColorAsState(
                    targetValue = if (selected) palette.primary else palette.textSecondary,
                    animationSpec = tween(180),
                    label = "tabContentTint"
                )
                val label = when (tab) {
                    BottomTab.ALARM -> S.alarm
                    BottomTab.CALENDAR -> S.calendar
                    BottomTab.FOLDERS -> S.folders
                    BottomTab.STOPWATCH -> S.stopwatch
                    BottomTab.TIMER -> S.timer
                    BottomTab.TIME_TOOLS -> S.timeTools
                }
                val tabIcons = when (tab) {
                    BottomTab.ALARM -> iconPack.navAlarm
                    BottomTab.CALENDAR -> iconPack.navCalendar
                    BottomTab.FOLDERS -> iconPack.navFolders
                    BottomTab.STOPWATCH -> iconPack.navStopwatch
                    BottomTab.TIMER -> iconPack.navTimer
                    BottomTab.TIME_TOOLS -> iconPack.navTimer
                }
                val iconAsset = if (selected) tabIcons.selected else tabIcons.unselected

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!selected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onTabClick(index)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(pillWidth)
                            .height(30.dp)
                            .clip(CircleShape)
                            .background(pillColor),
                        contentAlignment = Alignment.Center
                    ) {
                        ThemeAssetIcon(
                            asset = iconAsset,
                            contentDescription = label,
                            modifier = Modifier.size(23.dp),
                            tint = contentTint,
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = contentTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
