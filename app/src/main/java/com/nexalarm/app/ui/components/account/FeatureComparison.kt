package com.nexalarm.app.ui.components.account

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.FeatureFlags

@Composable
fun FeatureComparison(isPremium: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .nexGlassSurface(NexCornerRadius.card)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = S.premiumFeatures,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        FeatureRow(
            text = S.unlimitedAlarms,
            enabled = isPremium,
            freeLimit = if (!isPremium) FeatureFlags.FREE_ALARM_LIMIT else null
        )
        FeatureRow(
            text = S.unlimitedFolders,
            enabled = isPremium,
            freeLimit = if (!isPremium) FeatureFlags.FREE_FOLDER_LIMIT else null
        )
        FeatureRow(text = S.cloudBackupRestore, enabled = isPremium)
        FeatureRow(text = S.calendarPremiumBenefit, enabled = isPremium)
        FeatureRow(text = S.aiPremiumBenefit, enabled = isPremium)
    }
}

@Composable
private fun FeatureRow(text: String, enabled: Boolean, freeLimit: Int? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = if (enabled) PrimaryBlue else TextTertiary,
            modifier = Modifier.size(18.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                color = if (enabled) TextPrimary else TextSecondary,
                modifier = Modifier.weight(1f)
            )
            if (!enabled && freeLimit != null) {
                Text(
                    text = if (isAppEnglish) "Free: $freeLimit" else "免費上限 $freeLimit",
                    fontSize = 12.sp,
                    color = TextTertiary,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}
