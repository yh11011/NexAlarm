package com.nexalarm.app.ui.components.account

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.FeatureFlags

@Composable
fun CurrentPlanCard(
    isPremium: Boolean,
    alarmUsed: Int,
    folderUsed: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .nexGlassSurface(NexCornerRadius.card, elevated = isPremium)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (isPremium) S.premiumPlan else S.freePlan,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isPremium) PrimaryBlue else TextPrimary
            )
            if (isPremium) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (isPremium) {
            Text(
                text = S.premiumUnlocked,
                fontSize = 13.sp,
                color = TextSecondary
            )
        } else {
            Text(
                text = S.usageLimits,
                fontSize = 12.sp,
                color = TextTertiary
            )

            UsageProgress(
                label = S.alarm,
                used = alarmUsed,
                limit = FeatureFlags.FREE_ALARM_LIMIT
            )

            UsageProgress(
                label = S.folders,
                used = folderUsed,
                limit = FeatureFlags.FREE_FOLDER_LIMIT
            )
        }
    }
}

@Composable
private fun UsageProgress(
    label: String,
    used: Int,
    limit: Int
) {
    val isFull = used >= limit
    val tabularStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 13.sp, color = TextPrimary)
            Text(
                text = "$used / $limit",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isFull) DangerRed else TextSecondary,
                style = tabularStyle
            )
        }
        LinearProgressIndicator(
            progress = { (used.toFloat() / limit).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = if (isFull) DangerRed else PrimaryBlue,
            trackColor = DarkCard,
            drawStopIndicator = {}
        )
    }
}
