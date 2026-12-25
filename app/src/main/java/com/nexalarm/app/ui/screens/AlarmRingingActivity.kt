package com.nexalarm.app.ui.screens

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.receiver.AlarmReceiver
import com.nexalarm.app.service.AlarmService
import com.nexalarm.app.ui.components.RingingMediaPlayer
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.AlarmPresentationPolicy
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AlarmRingingActivity : ComponentActivity() {

    companion object {
        fun createIntent(context: Context, alarmId: Long, title: String): Intent =
            Intent(context, AlarmRingingActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmReceiver.EXTRA_ALARM_TITLE, title)
            }
    }

    private val activeAlarmId = mutableLongStateOf(-1L)
    private val activeAlarmTitle = mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(KeyguardManager::class.java)
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val locked = getSystemService(KeyguardManager::class.java)?.isKeyguardLocked ?: false
                    if (!AlarmPresentationPolicy.shouldInterceptBackOnRingingScreen(locked)) {
                        finish()
                    }
                }
            }
        )

        updateFromIntent(intent)

        lifecycleScope.launch {
            var observedActiveRinging = false
            AlarmService.ringingState.collect { state ->
                if (state != null) {
                    observedActiveRinging = true
                    activeAlarmId.longValue = state.alarmId
                    activeAlarmTitle.value = state.customLabel.orEmpty()
                } else if (observedActiveRinging) {
                    finish()
                }
            }
        }

        setContent {
            NexAlarmTheme {
                val alarmId = activeAlarmId.longValue
                val fallbackTitle = activeAlarmTitle.value

                var alarm by remember(alarmId) { mutableStateOf<AlarmEntity?>(null) }

                LaunchedEffect(alarmId) {
                    if (alarmId != -1L) {
                        alarm = withContext(Dispatchers.IO) {
                            NexAlarmDatabase.getDatabase(this@AlarmRingingActivity)
                                .alarmDao().getAlarmById(alarmId)
                        }
                    }
                }

                AlarmRingingScreen(
                    alarm = alarm,
                    fallbackTitle = fallbackTitle,
                    onDismiss = {
                        AlarmReceiver.dismissAlarm(this@AlarmRingingActivity, activeAlarmId.longValue)
                        finish()
                    },
                    onSnooze = {
                        AlarmReceiver.snoozeAlarm(this@AlarmRingingActivity, activeAlarmId.longValue)
                        finish()
                    },
                    onSave = {
                        AlarmReceiver.dismissAndSaveAlarm(this@AlarmRingingActivity, activeAlarmId.longValue)
                        finish()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        updateFromIntent(intent)
    }

    private fun updateFromIntent(intent: Intent) {
        val idFromIntent = intent.getLongExtra(AlarmReceiver.EXTRA_ALARM_ID, -1L)
        if (idFromIntent != -1L) {
            activeAlarmId.longValue = idFromIntent
        }
        intent.getStringExtra(AlarmReceiver.EXTRA_ALARM_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?.let { activeAlarmTitle.value = it }
    }
}

@Composable
fun AlarmRingingScreen(
    alarm: AlarmEntity?,
    fallbackTitle: String = S.alarmDefaultTitle,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit,
    onSave: () -> Unit
) {
    val density = LocalDensity.current

    var now by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            now = Calendar.getInstance()
        }
    }

    val snoozeMin = alarm?.snoozeDelay ?: 10
    val snoozeEnabled = alarm?.snoozeEnabled ?: false
    val dismissThresholdPx = with(density) { 100.dp.toPx() }
    var swipeDelta by remember { mutableFloatStateOf(0f) }

    val themePack = LocalThemePack.current
    val palette = themePack.colors
    val hasBackdrop = themePack.background.hasAtmosphericBackdrop || themePack.ringing.backdropImage != null
    val hasCenterMedia = themePack.ringing.centerMedia !is RingingMediaSpec.None
    val heroTextShadow = if (hasBackdrop) {
        Shadow(
            color = palette.background.copy(alpha = 0.62f),
            offset = Offset(0f, 2f),
            blurRadius = 10f
        )
    } else null

    NexBackground(
        slot = NexBackgroundSlot.RINGING,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (swipeDelta < -dismissThresholdPx) onDismiss()
                        swipeDelta = 0f
                    },
                    onDragCancel = { swipeDelta = 0f }
                ) { _, dragAmount -> swipeDelta += dragAmount }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(if (hasCenterMedia) 0.22f else 0.32f))

            val month = now.get(Calendar.MONTH) + 1
            val day = now.get(Calendar.DAY_OF_MONTH)
            val dow = now.get(Calendar.DAY_OF_WEEK)
            Text(
                text = S.ringingDate(month, day, dow),
                fontSize = 15.sp,
                color = palette.textSecondary,
                style = LocalTextStyle.current.copy(shadow = heroTextShadow)
            )

            Spacer(modifier = Modifier.height(8.dp))

            val hour = now.get(Calendar.HOUR_OF_DAY)
            val minute = now.get(Calendar.MINUTE)
            Text(
                text = String.format(Locale.getDefault(), "%02d:%02d", hour, minute),
                fontSize = 84.sp,
                fontFamily = themePack.typography.displayFontFamily,
                fontWeight = themePack.typography.clockWeightActive,
                color = palette.textPrimary,
                letterSpacing = (themePack.typography.clockLetterSpacingSp * 2f).sp,
                style = LocalTextStyle.current.copy(
                    fontFeatureSettings = "lnum, tnum",
                    shadow = heroTextShadow
                )
            )

            val displayTitle = alarm?.title?.takeIf { it.isNotBlank() }
                ?: fallbackTitle.takeIf { it.isNotBlank() }
            if (displayTitle != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = displayTitle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                    style = LocalTextStyle.current.copy(shadow = heroTextShadow)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                RingingMediaPlayer(ringingSpec = themePack.ringing)
            }

            // Accessible tap controls (paired with vertical swipe gesture)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (snoozeEnabled) {
                    OutlinedButton(
                        onClick = onSnooze,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp),
                        shape = RoundedCornerShape(themePack.cardAndSwitch.card.cornerRadiusDp.dp),
                        border = BorderStroke(1.dp, palette.border),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = palette.card.copy(alpha = 0.94f),
                            contentColor = palette.textPrimary
                        )
                    ) {
                        ThemeAssetIcon(
                            asset = themePack.icons.snooze,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = S.snoozeReminder(snoozeMin),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    shape = RoundedCornerShape(themePack.cardAndSwitch.card.cornerRadiusDp.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary
                    )
                ) {
                    Text(
                        text = S.dismissAction,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (alarm != null && alarm.folderId == null && !alarm.isRecurring && !alarm.keepAfterRinging) {
                    TextButton(onClick = onSave) {
                        Text(
                            text = S.dismissAndKeep,
                            color = palette.textSecondary,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
