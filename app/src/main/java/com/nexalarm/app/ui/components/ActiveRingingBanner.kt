package com.nexalarm.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.service.RingingAlarmState
import com.nexalarm.app.ui.theme.DangerRed
import com.nexalarm.app.ui.theme.DarkCard
import com.nexalarm.app.ui.theme.NexCornerRadius
import com.nexalarm.app.ui.theme.PrimaryBlue
import com.nexalarm.app.ui.theme.S
import com.nexalarm.app.ui.theme.TextOnPrimary
import com.nexalarm.app.ui.theme.TextPrimary

/**
 * 應用內頂部常駐極簡響鈴橫幅：
 * 左側顯示鬧鐘標題／行程群組名稱（無標題時顯示時間 HH:mm），右側維持「延後／關閉」兩顆按鈕。
 */
@Composable
fun ActiveRingingBanner(
    ringingState: RingingAlarmState?,
    onOpenFullScreen: (RingingAlarmState) -> Unit,
    onSnooze: (RingingAlarmState) -> Unit,
    onDismiss: (RingingAlarmState) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = ringingState != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier,
    ) {
        val state = ringingState ?: return@AnimatedVisibility
        val isShowingTime = state.customLabel == null
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clickable { onOpenFullScreen(state) },
            shape = RoundedCornerShape(NexCornerRadius.card),
            color = DarkCard,
            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.55f)),
            shadowElevation = 4.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = state.displayLabel,
                    modifier = Modifier.weight(1f),
                    fontSize = if (isShowingTime) 24.sp else 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (state.snoozeEnabled) {
                    OutlinedButton(
                        onClick = { onSnooze(state) },
                        modifier = Modifier.heightIn(min = 36.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryBlue),
                        shape = RoundedCornerShape(NexCornerRadius.control),
                    ) {
                        Text(
                            text = S.snoozeAction,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                Button(
                    onClick = { onDismiss(state) },
                    modifier = Modifier.heightIn(min = 36.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerRed,
                        contentColor = TextOnPrimary,
                    ),
                    shape = RoundedCornerShape(NexCornerRadius.control),
                ) {
                    Spacer(modifier = Modifier.width(0.dp))
                    Text(
                        text = S.dismissAction,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
