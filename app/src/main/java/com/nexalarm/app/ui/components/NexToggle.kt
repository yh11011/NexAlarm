package com.nexalarm.app.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nexalarm.app.ui.theme.LocalThemePack
import com.nexalarm.app.ui.theme.ThemeAssetImage

@Composable
fun NexToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val themePack = LocalThemePack.current
    val palette = themePack.colors
    val switchSpec = themePack.cardAndSwitch.switchSkin

    val trackWidth = if (switchSpec.hasCustomArtwork) switchSpec.trackWidthDp.dp else 52.dp
    val trackHeight = if (switchSpec.hasCustomArtwork) switchSpec.trackHeightDp.dp else 30.dp
    val thumbOnSize = if (switchSpec.hasCustomArtwork) switchSpec.thumbSizeOnDp.dp else 22.dp
    val thumbOffSize = if (switchSpec.hasCustomArtwork) switchSpec.thumbSizeOffDp.dp else 18.dp

    val paddingEnd = (trackHeight - thumbOnSize) / 2f
    val paddingStart = (trackHeight - thumbOffSize) / 2f
    val targetOffset = if (checked) trackWidth - thumbOnSize - paddingEnd else paddingStart

    val thumbOffset by animateDpAsState(
        targetValue = targetOffset,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 520f),
        label = "thumbOffset"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (checked) thumbOnSize else thumbOffSize,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "thumbSize"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.primary else palette.toggleOff,
        animationSpec = tween(180),
        label = "trackColor"
    )
    val thumbColor = when {
        checked -> palette.onPrimary
        palette.isDark -> palette.textSecondary
        else -> Color.White
    }

    val activeTrackImage = if (checked) switchSpec.trackOnImage else switchSpec.trackOffImage
    val activeThumbImage = if (checked) switchSpec.thumbOnImage else switchSpec.thumbOffImage

    Box(
        modifier = modifier
            .width(trackWidth)
            .height(trackHeight)
            .clip(CircleShape)
            .then(
                if (activeTrackImage == null) {
                    Modifier
                        .background(trackColor)
                        .then(
                            if (!checked) Modifier.border(1.dp, palette.border.copy(alpha = 0.85f), CircleShape)
                            else Modifier
                        )
                } else {
                    Modifier
                }
            )
            .clickable(
                role = Role.Switch,
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        if (switchSpec.trackOnImage != null || switchSpec.trackOffImage != null) {
            Crossfade(
                targetState = checked,
                animationSpec = tween(180),
                label = "switchTrackArtwork",
                modifier = Modifier.fillMaxSize(),
            ) { isOn ->
                val src = if (isOn) switchSpec.trackOnImage else switchSpec.trackOffImage
                if (src != null) {
                    ThemeAssetImage(
                        source = src,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(trackColor))
                }
            }
        }

        if (activeThumbImage != null) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(x = thumbOffset.roundToPx(), y = 0) }
                    .size(thumbSize),
                contentAlignment = Alignment.Center,
            ) {
                Crossfade(
                    targetState = checked,
                    animationSpec = tween(150),
                    label = "switchThumbArtwork",
                ) { isOn ->
                    val thumbSrc = if (isOn) switchSpec.thumbOnImage else switchSpec.thumbOffImage
                    if (thumbSrc != null) {
                        ThemeAssetImage(
                            source = thumbSrc,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(thumbSize),
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .offset { IntOffset(x = thumbOffset.roundToPx(), y = 0) }
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}
