package com.nexalarm.app.ui.components.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.service.AlarmService
import com.nexalarm.app.ui.components.NexToggle
import com.nexalarm.app.ui.theme.*

@Composable
fun MeetingModeCard(settingsManager: SettingsManager) {
    val context = LocalContext.current
    var meetingMode by remember { mutableStateOf(settingsManager.isMeetingMode) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .nexGlassSurface(NexCornerRadius.card)
            .clickable {
                val next = !meetingMode
                meetingMode = next
                settingsManager.isMeetingMode = next
                AlarmService.syncMeetingMode(context)
            }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
            Text(
                text = S.meetingMode,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = S.meetingModeDesc,
                fontSize = 13.sp,
                color = TextSecondary
            )
        }
        NexToggle(
            checked = meetingMode,
            onCheckedChange = {
                meetingMode = it
                settingsManager.isMeetingMode = it
                AlarmService.syncMeetingMode(context)
            }
        )
    }
}
