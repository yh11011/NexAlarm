package com.nexalarm.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nexalarm.app.ui.theme.DarkBorder
import com.nexalarm.app.ui.theme.PrimaryBlue
import com.nexalarm.app.ui.theme.TextOnPrimary
import com.nexalarm.app.ui.theme.TextSecondary
import com.nexalarm.app.ui.theme.ToggleOff
import com.nexalarm.app.ui.theme.isDarkTheme

@Composable
fun NexToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(200),
        label = "thumbOffset"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (checked) 22.dp else 18.dp,
        animationSpec = tween(200),
        label = "thumbSize"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) PrimaryBlue else ToggleOff,
        animationSpec = tween(200),
        label = "trackColor"
    )
    val thumbColor = when {
        checked -> TextOnPrimary
        isDarkTheme -> TextSecondary
        else -> Color.White
    }

    Box(
        modifier = modifier
            .width(50.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .then(
                if (!checked) Modifier.border(1.dp, DarkBorder, CircleShape)
                else Modifier
            )
            .clickable(
                role = Role.Switch,
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        val startPad = if (checked) 6.dp else 6.dp
        Box(
            modifier = Modifier
                .offset { IntOffset(x = (startPad + thumbOffset - if (checked) 2.dp else 0.dp).roundToPx(), y = 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}
