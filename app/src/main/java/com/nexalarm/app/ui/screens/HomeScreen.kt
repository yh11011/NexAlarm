package com.nexalarm.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.components.AlarmReliabilityCard
import com.nexalarm.app.ui.components.NexTopBar
import com.nexalarm.app.ui.components.rememberNotificationPermissionAction
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.AlarmReliabilityChecker
import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.util.ScheduleGroupPlanner
import com.nexalarm.app.util.TestAlarmScheduler
import java.util.Locale

@Composable
fun HomeScreen(
    alarms: List<AlarmEntity>,
    groups: List<FolderEntity>,
    onGoToAlarms: () -> Unit
) {
    val openMenu = LocalMenuAction.current
    val context = LocalContext.current
    val scheduler = AlarmScheduler(context)

    val enabledAlarms = ScheduleGroupPlanner.activeAlarms(alarms, groups)
        .filter { scheduler.getNextTriggerTime(it) > System.currentTimeMillis() }
    val nextAlarm = enabledAlarms.minByOrNull { scheduler.getNextTriggerTime(it) }
    val timeUntil = nextAlarm?.let { scheduler.getTimeUntilText(it, isAppEnglish) } ?: ""
    val lifecycleOwner = LocalLifecycleOwner.current
    var reliabilityState by remember { mutableStateOf(AlarmReliabilityChecker.evaluate(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reliabilityState = AlarmReliabilityChecker.evaluate(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val scheduleTestAlarmWithPermission = rememberNotificationPermissionAction {
        TestAlarmScheduler.schedule(context)
        Toast.makeText(context, S.testAlarmScheduled, Toast.LENGTH_LONG).show()
    }
    val tabularStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
    val visualSpec = CurrentThemeVisualSpec

    Column(modifier = Modifier.fillMaxSize()) {
        NexTopBar(title = S.home, onMenuClick = openMenu)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            val heroRes = visualSpec.heroRes
            val heroContent: @Composable () -> Unit = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = S.homeNextAlarm,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                        Text(
                            text = S.homeActiveCount(enabledAlarms.size),
                            fontSize = 13.sp,
                            color = TextTertiary,
                            style = tabularStyle
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (nextAlarm != null) {
                        Text(
                            text = String.format(Locale.getDefault(), "%02d:%02d", nextAlarm.hour, nextAlarm.minute),
                            fontSize = 60.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            letterSpacing = (-1.5).sp,
                            lineHeight = 64.sp,
                            style = tabularStyle
                        )
                        if (nextAlarm.title.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = nextAlarm.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = timeUntil,
                            fontSize = 14.sp,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Text(
                            text = S.homeNoActiveAlarm,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary,
                            lineHeight = 34.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onGoToAlarms,
                        shape = RoundedCornerShape(NexCornerRadius.control),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryBlue,
                            contentColor = TextOnPrimary
                        )
                    ) {
                        Text(
                            text = S.goToAlarms,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (heroRes != null) {
                // Dedicated non-occluded Hero Showcase card displaying the theme's centerpiece artwork
                val shape = RoundedCornerShape(NexCornerRadius.panel)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(shape)
                        .border(1.dp, DarkBorder.copy(alpha = 0.72f), shape)
                ) {
                    Image(
                        painter = painterResource(id = heroRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.Center,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to DarkCard.copy(alpha = 0.88f),
                                    0.62f to DarkCard.copy(alpha = 0.72f),
                                    1.0f to DarkCard.copy(alpha = 0.32f),
                                )
                            )
                    )
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                        heroContent()
                    }
                }
            } else {
                // Classic solid mode: clean editorial hero directly on canvas
                Box(modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) {
                    heroContent()
                }
            }

            HorizontalDivider(color = DarkBorder.copy(alpha = 0.5f), thickness = 0.75.dp)

            AlarmReliabilityCard(
                state = reliabilityState,
                onTestAlarm = scheduleTestAlarmWithPermission,
                onFixItem = { key -> AlarmReliabilityChecker.openFixSettings(context, key) },
            )

            Spacer(modifier = Modifier.height(88.dp))
        }
    }
}
