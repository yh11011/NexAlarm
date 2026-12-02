package com.nexalarm.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.theme.*
import java.util.Locale

@Composable
fun AlarmCard(
    alarm: AlarmEntity,
    folder: FolderEntity?,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    showToggle: Boolean = true,
    groupEnabled: Boolean = true
) {
    val active = alarm.isEnabled && groupEnabled

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .nexGlassSurface(NexCornerRadius.card, elevated = active)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = String.format(Locale.getDefault(), "%02d:%02d", alarm.hour, alarm.minute),
                    fontSize = 42.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (active) TextPrimary else TextTertiary,
                    letterSpacing = (-0.5).sp,
                    lineHeight = 46.sp,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (alarm.title.isNotBlank()) {
                        Text(
                            text = alarm.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (active) TextPrimary else TextTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Text(
                        text = formatRepeatDays(alarm),
                        fontSize = 13.sp,
                        color = if (active) TextSecondary else TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (folder != null) {
                        Box(
                            modifier = Modifier
                                .background(
                                    if (active) AccentDim else DarkSurface,
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = folder.name,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (active) PrimaryBlue else TextTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            if (showToggle) {
                NexToggle(
                    checked = alarm.isEnabled,
                    onCheckedChange = { onToggle() }
                )
            }
        }
    }
}

fun formatRepeatDays(alarm: AlarmEntity): String {
    alarm.scheduledDate?.let { return it }
    val days = alarm.repeatDays
    if (days.isEmpty()) return S.once
    val sortedDays = days.sorted()
    if (sortedDays == listOf(1, 2, 3, 4, 5, 6, 7)) return S.everyDay
    if (sortedDays == listOf(1, 2, 3, 4, 5)) return S.weekdays
    if (sortedDays == listOf(6, 7)) return S.weekend
    val separator = if (isAppEnglish) ", " else "、"
    return sortedDays.joinToString(separator) { S.weekdayName(it) }
}
