package com.nexalarm.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.ui.theme.*

/**
 * Clean, borderless top app bar following modern Android utility design.
 * Replaces the heavy bordered pill bar so content takes visual priority.
 */
@Composable
fun NexTopBar(
    title: String,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(start = 6.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMenuClick) {
            ThemeAssetIcon(
                asset = LocalThemePack.current.icons.menu,
                contentDescription = S.menu,
                tint = TextPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = trailing
        )
    }
}

/**
 * Unified secondary-screen top bar with back navigation, optional subtitle, and trailing action.
 */
@Composable
fun NexBackTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)?,
    trailing: @Composable BoxScope.() -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = if (onBack != null) 6.dp else 20.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = S.back,
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(
            contentAlignment = Alignment.CenterEnd,
            content = trailing
        )
    }
}

/**
 * Clean, card-free empty state used consistently across Alarms, Schedule Groups, and Group Details.
 * Displays calm centered typography directly on the page canvas with zero decorative box clutter.
 */
@Composable
fun NexEmptyState(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val accent = PrimaryBlue
    val secondary = SecondaryBlue
    val border = DarkBorder
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.offset(y = (-16).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Canvas(modifier = Modifier.size(68.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension * 0.46f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.14f), Color.Transparent),
                        center = center,
                        radius = outerR * 1.15f
                    ),
                    radius = outerR * 1.15f,
                    center = center
                )
                drawCircle(
                    color = border.copy(alpha = 0.55f),
                    radius = outerR * 0.80f,
                    center = center,
                    style = Stroke(width = 1.4.dp.toPx())
                )
                drawCircle(
                    color = accent.copy(alpha = 0.25f),
                    radius = outerR * 0.62f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                // Serene 10:10 clock hands (zero emoji or text nodes)
                drawLine(
                    color = accent.copy(alpha = 0.85f),
                    start = center,
                    end = Offset(center.x - outerR * 0.28f, center.y - outerR * 0.22f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = secondary.copy(alpha = 0.85f),
                    start = center,
                    end = Offset(center.x + outerR * 0.34f, center.y - outerR * 0.26f),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = accent,
                    radius = 2.6.dp.toPx(),
                    center = center
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = TextTertiary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Reusable segmented control for 2-3 mutually exclusive view/setting modes
 * with a smoothly sliding active pill indicator and subtle haptic feedback.
 */
@Composable
fun NexSegmentedRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val haptic = LocalHapticFeedback.current
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NexCornerRadius.control))
            .background(DarkSurface.copy(alpha = CurrentThemeVisualSpec.surfaceAlpha))
            .border(1.dp, DarkBorder.copy(alpha = 0.52f), RoundedCornerShape(NexCornerRadius.control))
            .padding(3.dp)
    ) {
        val segmentWidth = maxWidth / options.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * safeIndex,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 480f),
            label = "segmentSlide"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .height(38.dp)
                .clip(RoundedCornerShape(NexCornerRadius.compact))
                .background(PrimaryBlue)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == safeIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) TextOnPrimary else TextSecondary,
                    animationSpec = tween(180),
                    label = "segmentText"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(NexCornerRadius.compact))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (index != safeIndex) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSelect(index)
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Section label used across Settings, Alarm Edit, and Account screens.
 */
@Composable
fun NexSectionHeader(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                fontSize = 12.sp,
                color = TextTertiary
            )
        }
    }
}

@Composable
fun NexIconBadge(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    selected: Boolean = true
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (selected) PrimaryBlue else AccentDim),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) TextOnPrimary else PrimaryBlue,
            modifier = Modifier.size(19.dp)
        )
    }
}

/**
 * Skin-aware Floating Action Button driven by [LocalThemePack.current.icons].
 * Adapts container geometry (PAW_BADGE soft cushion, CHAMFERED_ARCH viewfinder frame, CIRCLE,
 * or standard M3 rounded square), optional custom background image, and custom FAB icon.
 */
@Composable
fun NexThemedFab(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val themePack = LocalThemePack.current
    val palette = themePack.colors
    val icons = themePack.icons
    val fabShape = when (icons.fabStyle) {
        FabContainerStyle.CIRCLE -> CircleShape
        FabContainerStyle.PAW_BADGE -> RoundedCornerShape(22.dp)
        FabContainerStyle.CHAMFERED_ARCH -> CutCornerShape(12.dp)
        FabContainerStyle.INK_SEAL -> RoundedCornerShape(10.dp)
        FabContainerStyle.ROUNDED_SQUARE -> RoundedCornerShape(16.dp)
    }
    val frameBorder = when (icons.fabStyle) {
        FabContainerStyle.PAW_BADGE -> Modifier.border(
            width = 1.5.dp,
            color = palette.onPrimary.copy(alpha = 0.45f),
            shape = fabShape,
        )
        FabContainerStyle.CHAMFERED_ARCH -> Modifier.border(
            width = 1.2.dp,
            color = palette.textPrimary.copy(alpha = 0.35f),
            shape = fabShape,
        )
        FabContainerStyle.INK_SEAL -> Modifier.border(
            width = 1.4.dp,
            color = palette.onPrimary.copy(alpha = 0.55f),
            shape = fabShape,
        )
        else -> Modifier
    }

    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.then(frameBorder),
        containerColor = palette.primary,
        contentColor = palette.onPrimary,
        shape = fabShape,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (icons.fabBackgroundImage != null) {
                ThemeAssetImage(
                    source = icons.fabBackgroundImage,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp),
                )
            }
            ThemeAssetIcon(
                asset = icons.fabAdd,
                contentDescription = contentDescription,
                tint = palette.onPrimary,
                modifier = Modifier.size(if (themePack.isFullSkinPack) 28.dp else 24.dp),
            )
        }
    }
}

@Composable
fun NexMetricCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    elevated: Boolean = false
) {
    Box(
        modifier = modifier
            .nexGlassSurface(NexCornerRadius.card, elevated = elevated)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")
            )
            Text(
                text = label,
                fontSize = 12.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
