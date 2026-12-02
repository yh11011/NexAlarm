package com.nexalarm.app.ui.components.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.ui.theme.*
import java.util.TimeZone

@Composable
fun TimezoneCard(
    currentTimezoneId: String?,
    onClick: () -> Unit
) {
    val displayText = if (currentTimezoneId == null) {
        S.timezoneSystem
    } else {
        formatTimezoneDisplay(currentTimezoneId)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .nexGlassSurface(NexCornerRadius.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = S.timezone,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = displayText,
                fontSize = 13.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextTertiary,
            modifier = Modifier.size(20.dp)
        )
    }
}

fun formatUtcOffset(tzId: String): String {
    val tz = TimeZone.getTimeZone(tzId)
    val offsetMs = tz.rawOffset
    val sign = if (offsetMs >= 0) "+" else "-"
    val absMs = kotlin.math.abs(offsetMs)
    val hours = absMs / 3_600_000
    val minutes = (absMs % 3_600_000) / 60_000
    return "UTC${sign}%02d:%02d".format(hours, minutes)
}

fun formatTimezoneDisplay(tzId: String): String {
    return "${formatUtcOffset(tzId)} $tzId"
}
