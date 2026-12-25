package com.nexalarm.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
    val themePack = LocalThemePack.current
    val typographySpec = themePack.typography
    val active = alarm.isEnabled && groupEnabled
    val timeColor by animateColorAsState(
        targetValue = if (active) TextPrimary else TextTertiary,
        animationSpec = tween(220),
        label = "alarmTimeColor"
    )
    val metaColor by animateColorAsState(
        targetValue = if (active) TextSecondary else TextTertiary,
        animationSpec = tween(220),
        label = "alarmMetaColor"
    )
    val accentAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(220),
        label = "alarmAccentAlpha"
    )

    NexThemedCardBox(
        active = active,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        contentPaddingModifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 15.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Subtle vertical accent bar indicating active alarm presence
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlue.copy(alpha = accentAlpha))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = String.format(Locale.getDefault(), "%02d:%02d", alarm.hour, alarm.minute),
                        fontSize = 40.sp,
                        fontFamily = typographySpec.displayFontFamily,
                        fontWeight = if (active) typographySpec.clockWeightActive else FontWeight.Normal,
                        color = timeColor,
                        letterSpacing = typographySpec.clockLetterSpacingSp.sp,
                        lineHeight = 44.sp,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "lnum, tnum")
                    )
                    // Time-of-day micro-pill so 24h times read effortlessly at a glance
                    Box(
                        modifier = Modifier
                            .padding(bottom = 7.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) AccentDim else DarkCard.copy(alpha = 0.65f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = S.dayPeriodLabel(alarm.hour),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (active) PrimaryBlue else TextTertiary,
                            maxLines = 1
                        )
                    }
                }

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
                        color = metaColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (folder != null) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) AccentDim else DarkSurface)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ScheduleGroupIcon(
                                savedValue = folder.emoji,
                                contentDescription = null,
                                modifier = Modifier.size(11.dp),
                                tint = if (active) PrimaryBlue else TextTertiary
                            )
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

                // Compact 7-day visual rhythm strip (Canvas-drawn: zero extra text nodes)
                if (alarm.isRecurring && alarm.repeatDays.isNotEmpty()) {
                    WeekdayRhythmStrip(
                        repeatDays = alarm.repeatDays,
                        active = active,
                        modifier = Modifier.padding(top = 2.dp)
                    )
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

@Composable
private fun WeekdayRhythmStrip(
    repeatDays: List<Int>,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeColor = if (active) PrimaryBlue else TextTertiary.copy(alpha = 0.6f)
    val inactiveColor = DarkBorder.copy(alpha = 0.45f)
    Canvas(
        modifier = modifier
            .width(96.dp)
            .height(4.dp)
    ) {
        val gap = 4.dp.toPx()
        val barWidth = (size.width - gap * 6f) / 7f
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        for (day in 1..7) {
            val left = (day - 1) * (barWidth + gap)
            drawRoundRect(
                color = if (day in repeatDays) activeColor else inactiveColor,
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = radius,
            )
        }
    }
}

fun formatRepeatDays(alarm: AlarmEntity): String {
    val dates = alarm.effectiveScheduledDates()
    if (dates.isNotEmpty()) {
        if (dates.size == 1) return dates.first()
        val sep = if (isAppEnglish) ", " else "、"
        return if (dates.size <= 3) {
            dates.joinToString(sep) { formatShortDateLabel(it) }
        } else {
            S.multiDateSummary(formatShortDateLabel(dates.first()), dates.size)
        }
    }
    val days = alarm.repeatDays
    if (days.isEmpty()) return S.once
    val sortedDays = days.sorted()
    if (sortedDays == listOf(1, 2, 3, 4, 5, 6, 7)) return S.everyDay
    if (sortedDays == listOf(1, 2, 3, 4, 5)) return S.weekdays
    if (sortedDays == listOf(6, 7)) return S.weekend
    val separator = if (isAppEnglish) ", " else "、"
    return sortedDays.joinToString(separator) { S.weekdayName(it) }
}
