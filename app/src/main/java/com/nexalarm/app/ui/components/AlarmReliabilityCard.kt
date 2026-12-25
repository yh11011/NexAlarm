package com.nexalarm.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.ReliabilityLevel
import com.nexalarm.app.util.ReliabilityState

@Composable
fun AlarmReliabilityCard(
    state: ReliabilityState,
    modifier: Modifier = Modifier,
    showDetails: Boolean = false,
    onTestAlarm: (() -> Unit)? = null,
    onFixItem: ((String) -> Unit)? = null,
) {
    val ready = state.level == ReliabilityLevel.READY
    val accent = if (ready) PrimaryBlue else DangerRed

    Column(
        modifier = modifier
            .fillMaxWidth()
            .nexGlassSurface(NexCornerRadius.card, elevated = !ready)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        accent.copy(alpha = 0.14f),
                        RoundedCornerShape(NexCornerRadius.compact)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (ready) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = S.reliabilityTitle,
                    fontSize = 12.sp,
                    color = TextTertiary
                )
                Text(
                    text = if (ready) S.reliabilityReady else S.reliabilityNeedsAttention,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accent.copy(alpha = 0.12f)
            ) {
                Text(
                    text = state.scoreText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }

        Text(
            text = if (ready) S.reliabilityReadyDesc else S.reliabilityNeedsAttentionDesc,
            color = TextSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )

        if (showDetails) {
            HorizontalDivider(color = DarkBorder.copy(alpha = 0.45f), thickness = 0.75.dp)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ReliabilityCheckRow(S.reliabilityNotifications, "notifications", state, onFixItem)
                ReliabilityCheckRow(S.reliabilityExactAlarm, "exact_alarm", state, onFixItem)
                ReliabilityCheckRow(S.reliabilityFullScreen, "full_screen", state, onFixItem)
                ReliabilityCheckRow(S.reliabilityBattery, "battery", state, onFixItem)
                ReliabilityCheckRow(S.reliabilityBoot, "boot_reschedule", state, onFixItem)
            }
        }

        if (onTestAlarm != null) {
            OutlinedButton(
                onClick = onTestAlarm,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                border = BorderStroke(1.dp, DarkBorder.copy(alpha = 0.8f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = DarkCard,
                    contentColor = PrimaryBlue
                ),
                shape = RoundedCornerShape(NexCornerRadius.control)
            ) {
                Icon(
                    imageVector = if (ready) Icons.Default.PlayArrow else Icons.Default.Alarm,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(S.testAlarm, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun ReliabilityCheckRow(
    label: String,
    key: String,
    state: ReliabilityState,
    onFixItem: ((String) -> Unit)? = null,
) {
    val ok = key !in state.blockingKeys
    val tint = if (ok) PrimaryBlue else DangerRed
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!ok && onFixItem != null) {
                    Modifier.clickable { onFixItem(key) }
                } else {
                    Modifier
                }
            ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            fontSize = 13.sp,
            color = TextPrimary
        )
        Text(
            text = if (ok) S.reliabilityOk else S.reliabilityCheck,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = tint
        )
    }
}
