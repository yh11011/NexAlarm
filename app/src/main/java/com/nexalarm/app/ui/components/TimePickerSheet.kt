package com.nexalarm.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.ui.theme.*
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun TimePickerSheet(
    visible: Boolean,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    if (!visible) return

    var selectedHour by remember(visible) { mutableIntStateOf(initialHour) }
    var selectedMinute by remember(visible) { mutableIntStateOf(initialMinute) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onDismiss() }
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    DarkSurface,
                    RoundedCornerShape(
                        topStart = NexCornerRadius.card,
                        topEnd = NexCornerRadius.card
                    )
                )
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {}
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .background(DarkBorder, RoundedCornerShape(2.dp))
                    .align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = S.setTime,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WheelPicker(
                    items = (0..23).toList(),
                    selectedItem = selectedHour,
                    onItemSelected = { selectedHour = it },
                    label = S.hourFullLabel,
                    selectedFontSize = 40.sp,
                    otherFontSize = 20.sp,
                    pickerWidth = 90.dp
                )
                Text(
                    text = ":",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Light,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 22.dp)
                )
                WheelPicker(
                    items = (0..59).toList(),
                    selectedItem = selectedMinute,
                    onItemSelected = { selectedMinute = it },
                    label = S.minuteFullLabel,
                    selectedFontSize = 40.sp,
                    otherFontSize = 20.sp,
                    pickerWidth = 90.dp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { onConfirm(selectedHour, selectedMinute) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(NexCornerRadius.control),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryBlue,
                    contentColor = TextOnPrimary
                )
            ) {
                Text(S.confirm, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun WheelPicker(
    items: List<Int>,
    selectedItem: Int,
    onItemSelected: (Int) -> Unit,
    label: String = "",
    @Suppress("UNUSED_PARAMETER") backgroundColor: Color = DarkSurface,
    itemHeightDp: Dp = 46.dp,
    visibleItemCount: Int = 5,
    selectedFontSize: TextUnit = 34.sp,
    otherFontSize: TextUnit = 22.sp,
    @Suppress("UNUSED_PARAMETER") showDividers: Boolean = false,
    pickerWidth: Dp = 84.dp
) {
    val itemHeight = itemHeightDp
    val visibleItems = visibleItemCount
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val itemHeightPx = with(LocalDensity.current) { itemHeight.toPx() }

    val itemCount = items.size
    val multiplier = 1000
    val totalCount = itemCount * multiplier
    val middleBase = (multiplier / 2) * itemCount
    val initialIndex = middleBase + items.indexOf(selectedItem).coerceAtLeast(0)

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val centeredItem by remember(itemCount) {
        derivedStateOf {
            val firstIndex = listState.firstVisibleItemIndex
            val offset = listState.firstVisibleItemScrollOffset
            val centerIndex = if (offset > itemHeightPx / 2f) firstIndex + 1 else firstIndex
            val realIndex = ((centerIndex % itemCount) + itemCount) % itemCount
            items[realIndex]
        }
    }

    val centerFractional by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex.toFloat() +
                listState.firstVisibleItemScrollOffset.toFloat() / itemHeightPx
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .collect { scrolling ->
                if (!scrolling) {
                    val firstIndex = listState.firstVisibleItemIndex
                    val offset = listState.firstVisibleItemScrollOffset
                    val targetVirtualIndex =
                        if (offset > itemHeightPx / 2f) firstIndex + 1 else firstIndex
                    val targetRealIndex =
                        ((targetVirtualIndex % itemCount) + itemCount) % itemCount
                    onItemSelected(items[targetRealIndex])
                    if (offset != 0) {
                        listState.animateScrollToItem(targetVirtualIndex, scrollOffset = 0)
                    }
                }
            }
    }

    LaunchedEffect(centeredItem) {
        if (listState.isScrollInProgress) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LaunchedEffect(selectedItem) {
        if (centeredItem != selectedItem) {
            val targetIndex = middleBase + items.indexOf(selectedItem).coerceAtLeast(0)
            listState.animateScrollToItem(targetIndex, scrollOffset = 0)
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextTertiary,
                letterSpacing = 0.3.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        Box(
            modifier = Modifier
                .height(itemHeight * visibleItems)
                .width(pickerWidth),
            contentAlignment = Alignment.Center
        ) {
            // Soft focal selection lens behind the centered value
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(NexCornerRadius.compact))
                    .background(AccentDim.copy(alpha = 0.42f))
                    .border(
                        width = 1.dp,
                        color = PrimaryBlue.copy(alpha = 0.24f),
                        shape = RoundedCornerShape(NexCornerRadius.compact)
                    )
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        val fadeFraction = ((visibleItems / 2f - 0.2f) / visibleItems).coerceIn(0.15f, 0.42f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Transparent,
                                fadeFraction to Color.Black,
                                1f - fadeFraction to Color.Black,
                                1f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    flingBehavior = snapFlingBehavior,
                    contentPadding = PaddingValues(vertical = itemHeight * (visibleItems / 2))
                ) {
                items(totalCount) { virtualIndex ->
                    val realIndex = ((virtualIndex % itemCount) + itemCount) % itemCount
                    val item = items[realIndex]

                    val distanceFromCenter = kotlin.math.abs(virtualIndex.toFloat() - centerFractional)
                    val t = (distanceFromCenter / 2f).coerceIn(0f, 1f)
                    val selectedSp = selectedFontSize.value
                    val otherSp = otherFontSize.value
                    val fontSize = (selectedSp + (otherSp - selectedSp) * t).sp
                    val textAlpha = 1f - t * 0.78f
                    val fontWeight = if (t < 0.35f) FontWeight.SemiBold else FontWeight.Normal

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeight)
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) {
                                onItemSelected(item)
                                scope.launch {
                                    listState.animateScrollToItem(
                                        virtualIndex.coerceAtLeast(0),
                                        scrollOffset = 0
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = String.format(Locale.getDefault(), "%02d", item),
                            fontSize = fontSize,
                            fontWeight = fontWeight,
                            color = TextPrimary.copy(alpha = textAlpha),
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }
    }
    }
}
