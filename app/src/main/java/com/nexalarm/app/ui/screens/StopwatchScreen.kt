package com.nexalarm.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexalarm.app.ui.components.NexTopBar
import com.nexalarm.app.ui.components.rememberNotificationPermissionAction
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.viewmodel.StopwatchViewModel

@Composable
fun StopwatchScreen(
    viewModel: StopwatchViewModel = viewModel(),
    showTopBar: Boolean = true,
) {
    val openMenu = LocalMenuAction.current
    val haptic = LocalHapticFeedback.current
    val elapsedMs by viewModel.elapsedMs.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()
    val laps by viewModel.laps.collectAsState()
    val toggleWithPermission = rememberNotificationPermissionAction { viewModel.toggle() }

    val fastestLap = remember(laps) { if (laps.size >= 2) laps.minOrNull() else null }
    val slowestLap = remember(laps) { if (laps.size >= 2) laps.maxOrNull() else null }

    Column(modifier = Modifier.fillMaxSize()) {
        if (showTopBar) {
            NexTopBar(title = S.stopwatch, onMenuClick = openMenu)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (laps.isEmpty()) Modifier.weight(1f)
                    else Modifier.padding(vertical = 12.dp)
                )
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            StopwatchTimeDisplay(
                elapsedMs = elapsedMs,
                hasLaps = laps.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (laps.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp)
                    .nexGlassSurface(NexCornerRadius.card)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = S.lap,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        modifier = Modifier.width(64.dp)
                    )
                    Text(
                        text = S.lapSplit,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = S.lapTotal,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        textAlign = TextAlign.End
                    )
                }
                HorizontalDivider(color = DarkBorder.copy(alpha = 0.5f), thickness = 0.75.dp)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(laps) { index, lap ->
                        val lapNumber = laps.size - index
                        val cumulative = laps.subList(index, laps.size).sum()
                        val lapColor = when {
                            fastestLap != null && slowestLap != fastestLap && lap == fastestLap -> LapFast
                            slowestLap != null && slowestLap != fastestLap && lap == slowestLap -> LapSlow
                            else -> TextSecondary
                        }
                        val tabularStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "%02d".format(lapNumber),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = lapColor,
                                style = tabularStyle,
                                modifier = Modifier.width(64.dp)
                            )
                            Text(
                                text = "+${formatStopwatch(lap)}",
                                fontSize = 15.sp,
                                color = lapColor,
                                style = tabularStyle,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatStopwatch(cumulative),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                style = tabularStyle
                            )
                        }
                        HorizontalDivider(color = DarkBorder.copy(alpha = 0.25f), thickness = 0.5.dp)
                    }
                }
            }
        }

        val isInitial = elapsedMs == 0L && !isRunning
        if (isInitial) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = { toggleWithPermission() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = TextOnPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = S.start,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(S.start, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 56.dp, vertical = 28.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .nexGlassSurface(34.dp, elevated = true)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isRunning) viewModel.lap() else viewModel.reset()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Default.Flag else Icons.Default.Refresh,
                        contentDescription = if (isRunning) S.lap else S.reset,
                        tint = TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(PrimaryBlue)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            toggleWithPermission()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isRunning) S.pause else S.start,
                        tint = TextOnPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun StopwatchTimeDisplay(
    elapsedMs: Long,
    hasLaps: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(vertical = if (hasLaps) 20.dp else 44.dp),
        contentAlignment = Alignment.Center,
    ) {
        val typographySpec = LocalThemePack.current.typography
        Text(
            text = formatStopwatch(elapsedMs),
            fontSize = if (hasLaps) 56.sp else 68.sp,
            fontFamily = typographySpec.displayFontFamily,
            fontWeight = typographySpec.clockWeightActive,
            color = TextPrimary,
            letterSpacing = typographySpec.clockLetterSpacingSp.sp,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "lnum, tnum")
        )
    }
}

private fun formatStopwatch(ms: Long): String {
    val minutes = (ms / 60000).toInt()
    val seconds = ((ms % 60000) / 1000).toInt()
    val centis = ((ms % 1000) / 10).toInt()
    return "%02d:%02d.%02d".format(minutes, seconds, centis)
}
