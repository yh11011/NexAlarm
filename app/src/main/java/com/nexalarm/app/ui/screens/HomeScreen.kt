package com.nexalarm.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.components.AlarmReliabilityCard
import com.nexalarm.app.ui.components.NexMetricCard
import com.nexalarm.app.ui.components.NexTopBar
import com.nexalarm.app.ui.components.rememberNotificationPermissionAction
import com.nexalarm.app.ui.components.settings.NexThemeGallerySheet
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.AlarmReliabilityChecker
import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.util.AppSettingsProvider
import com.nexalarm.app.util.ScheduleGroupPlanner
import com.nexalarm.app.util.TestAlarmScheduler
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeScreen(
    alarms: List<AlarmEntity>,
    groups: List<FolderEntity>,
    onGoToAlarms: () -> Unit,
    onGoToGroups: () -> Unit = {}
) {
    val openMenu = LocalMenuAction.current
    val context = LocalContext.current
    val scheduler = remember(context) { AlarmScheduler(context) }
    var showThemeGallery by remember { mutableStateOf(false) }
    val currentTheme = AppSettingsProvider.currentThemeMutableState.value.toSupportedTheme()

    val enabledAlarms = ScheduleGroupPlanner.activeAlarms(alarms, groups)
        .filter { scheduler.getNextTriggerTime(it) > System.currentTimeMillis() }
    val nextAlarm = enabledAlarms.minByOrNull { scheduler.getNextTriggerTime(it) }
    val timeUntil = nextAlarm?.let { scheduler.getTimeUntilText(it, isAppEnglish) } ?: ""
    val activeUserGroups = remember(groups) { groups.count { !it.isSystem && it.isEnabled } }
    val nowCalendar = remember { Calendar.getInstance() }
    val greeting = S.circadianGreeting(nowCalendar.get(Calendar.HOUR_OF_DAY))
    val dateLine = S.ringingDate(
        nowCalendar.get(Calendar.MONTH) + 1,
        nowCalendar.get(Calendar.DAY_OF_MONTH),
        nowCalendar.get(Calendar.DAY_OF_WEEK),
    )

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
    val themePack = LocalThemePack.current
    val bgSpec = themePack.background

    Column(modifier = Modifier.fillMaxSize()) {
        NexTopBar(
            title = S.home,
            onMenuClick = openMenu,
            trailing = {
                IconButton(onClick = { showThemeGallery = true }) {
                    ThemeAssetIcon(
                        asset = themePack.icons.themePalette,
                        contentDescription = S.quickThemeSwitch,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = greeting,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = dateLine,
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }

            val heroSource = bgSpec.heroImage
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
                            fontSize = 58.sp,
                            fontFamily = themePack.typography.displayFontFamily,
                            fontWeight = themePack.typography.clockWeightActive,
                            color = TextPrimary,
                            letterSpacing = (themePack.typography.clockLetterSpacingSp * 1.5f).sp,
                            lineHeight = 62.sp,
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
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary,
                            lineHeight = 32.sp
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

            if (bgSpec.isLiving) {
                val shape = RoundedCornerShape(NexCornerRadius.panel)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .border(1.dp, DarkBorder.copy(alpha = 0.72f), shape)
                ) {
                    LivingAmbientBackdrop(
                        scene = bgSpec.livingScene,
                        colors = themePack.colors,
                        slot = NexBackgroundSlot.HOME_HERO,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to DarkCard.copy(alpha = 0.84f),
                                    0.65f to DarkCard.copy(alpha = 0.64f),
                                    1.0f to DarkCard.copy(alpha = 0.24f),
                                )
                            )
                    )
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                        heroContent()
                    }
                }
            } else if (heroSource != null) {
                // Dedicated non-occluded Hero Showcase card displaying the theme's centerpiece artwork
                val shape = RoundedCornerShape(NexCornerRadius.panel)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .border(1.dp, DarkBorder.copy(alpha = 0.72f), shape)
                ) {
                    ThemeAssetImage(
                        source = heroSource,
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
                // Classic solid mode: structured high-legibility hero card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .nexGlassSurface(NexCornerRadius.panel, elevated = true)
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    heroContent()
                }
            }

            // Balanced 2-column quick overview metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NexMetricCard(
                    value = enabledAlarms.size.toString(),
                    label = S.homeActiveAlarmsLabel,
                    elevated = enabledAlarms.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onGoToAlarms)
                )
                NexMetricCard(
                    value = activeUserGroups.toString(),
                    label = S.homeActiveGroupsLabel,
                    elevated = activeUserGroups > 0,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onGoToGroups)
                )
            }

            AlarmReliabilityCard(
                state = reliabilityState,
                onTestAlarm = scheduleTestAlarmWithPermission,
                onFixItem = { key -> AlarmReliabilityChecker.openFixSettings(context, key) },
            )

            Spacer(modifier = Modifier.height(88.dp))
        }
    }

    if (showThemeGallery) {
        NexThemeGallerySheet(
            currentTheme = currentTheme,
            onSelectTheme = { AppSettingsProvider.setTheme(it) },
            onDismiss = { showThemeGallery = false }
        )
    }
}
