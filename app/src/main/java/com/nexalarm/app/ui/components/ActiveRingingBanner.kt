package com.nexalarm.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.service.RingingAlarmState
import com.nexalarm.app.ui.theme.*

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
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clickable { onOpenFullScreen(state) },
            shape = RoundedCornerShape(NexCornerRadius.card),
            color = DarkCard,
            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.55f)),
            shadowElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Alarm,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )

                Text(
                    text = state.displayLabel,
                    modifier = Modifier.weight(1f),
                    fontSize = if (isShowingTime) 22.sp else 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )

                if (state.snoozeEnabled) {
                    OutlinedButton(
                        onClick = { onSnooze(state) },
                        modifier = Modifier.heightIn(min = 36.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, DarkBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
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
