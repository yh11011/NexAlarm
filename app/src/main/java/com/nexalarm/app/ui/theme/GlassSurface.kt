package com.nexalarm.app.ui.theme

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Screen-aware background slots so each functional area of NexAlarm presents a tailored,
 * non-monotonous visual treatment with zero UI occlusion.
 */
enum class NexBackgroundSlot {
    /** Alarm list, edit, settings, account: zero-occlusion main canvas + calm reading wash. */
    MAIN_LIST,
    /** Schedule groups: shifted framing + soft secondary ambient tint for visual rhythm. */
    GROUPS,
    /** Stopwatch & Timer: focused radial studio scrim + art-style ornamental halo behind center tool. */
    TIME_TOOL,
    /** Home overview: airy backdrop that frames the dedicated Hero Showcase card. */
    HOME_HERO,
    /** Full-screen Alarm Ringing: dedicated heroRes with dual top/bottom protection & unobstructed center band. */
    RINGING,
}

/**
 * Root app canvas supporting both solid productivity themes and multi-asset art-style themes.
 */
@Composable
fun NexBackground(
    modifier: Modifier = Modifier,
    slot: NexBackgroundSlot = NexBackgroundSlot.MAIN_LIST,
    content: @Composable BoxScope.() -> Unit
) {
    val spec = CurrentThemeVisualSpec
    val bgColor = DarkBackground
    val accentColor = PrimaryBlue
    val secondaryColor = SecondaryBlue

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        if (spec.hasIllustration) {
            Crossfade(
                targetState = Pair(spec, slot),
                animationSpec = tween(durationMillis = 280),
                label = "nexThemeSlot"
            ) { (activeSpec, activeSlot) ->
                val resId = when (activeSlot) {
                    NexBackgroundSlot.RINGING -> activeSpec.heroRes ?: activeSpec.backgroundRes
                    else -> activeSpec.backgroundRes
                }
                if (resId != null) {
                    val alignment = when (activeSlot) {
                        NexBackgroundSlot.GROUPS -> Alignment.TopCenter
                        NexBackgroundSlot.RINGING -> Alignment.Center
                        else -> Alignment.BottomCenter
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = alignment,
                            modifier = Modifier.fillMaxSize()
                        )

                        when (activeSlot) {
                            NexBackgroundSlot.RINGING -> {
                                // Dual top & bottom edge scrim: protects 84sp clock (top) and Snooze/Dismiss buttons (bottom)
                                // while keeping the middle centerpiece band (42%..72%) vivid and completely unobstructed!
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to bgColor.copy(alpha = activeSpec.ringingScrimAlpha),
                                                0.36f to bgColor.copy(alpha = activeSpec.ringingScrimAlpha * 0.72f),
                                                0.50f to bgColor.copy(alpha = 0.06f),
                                                0.70f to bgColor.copy(alpha = 0.08f),
                                                0.82f to bgColor.copy(alpha = activeSpec.ringingScrimAlpha * 0.80f),
                                                1.0f to bgColor.copy(alpha = activeSpec.ringingScrimAlpha * 0.96f),
                                            )
                                        )
                                )
                            }

                            NexBackgroundSlot.TIME_TOOL -> {
                                // Studio radial focus + art-style ornamental halo centered behind timer/stopwatch
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to bgColor.copy(alpha = (activeSpec.topScrimAlpha + 0.14f).coerceAtMost(0.76f)),
                                                0.52f to bgColor.copy(alpha = (activeSpec.midScrimAlpha + 0.10f).coerceAtMost(0.65f)),
                                                1.0f to bgColor.copy(alpha = (activeSpec.bottomScrimAlpha + 0.18f).coerceAtMost(0.65f)),
                                            )
                                        )
                                )
                                TimeToolStyleOrnament(
                                    artStyle = activeSpec.artStyle,
                                    accent = accentColor,
                                    secondary = secondaryColor,
                                )
                            }

                            NexBackgroundSlot.GROUPS -> {
                                // Distinct soft ambient corner tint so Schedule Groups feels like a companion room
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    bgColor.copy(alpha = (activeSpec.topScrimAlpha + 0.16f).coerceAtMost(0.75f)),
                                                    secondaryColor.copy(alpha = 0.07f),
                                                    bgColor.copy(alpha = (activeSpec.midScrimAlpha + 0.12f).coerceAtMost(0.65f)),
                                                )
                                            )
                                        )
                                )
                            }

                            NexBackgroundSlot.HOME_HERO -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to bgColor.copy(alpha = (activeSpec.topScrimAlpha + 0.18f).coerceAtMost(0.78f)),
                                                0.55f to bgColor.copy(alpha = (activeSpec.midScrimAlpha + 0.14f).coerceAtMost(0.68f)),
                                                1.0f to bgColor.copy(alpha = activeSpec.bottomScrimAlpha),
                                            )
                                        )
                                )
                            }

                            NexBackgroundSlot.MAIN_LIST -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to bgColor.copy(alpha = activeSpec.topScrimAlpha),
                                                0.55f to bgColor.copy(alpha = activeSpec.midScrimAlpha),
                                                0.82f to bgColor.copy(alpha = activeSpec.bottomScrimAlpha),
                                                1.0f to bgColor.copy(alpha = activeSpec.bottomScrimAlpha * 0.85f),
                                            )
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
        content()
    }
}

/**
 * Subtle, art-style-specific ornamental ring drawn behind the Stopwatch / Timer focal zone
 * so tool pages feel bespoke to each theme without cluttering or occluding controls.
 */
@Composable
private fun TimeToolStyleOrnament(
    artStyle: ThemeArtStyle,
    accent: Color,
    secondary: Color,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width * 0.5f, size.height * 0.44f)
        val baseRadius = size.minDimension * 0.40f

        when (artStyle) {
            ThemeArtStyle.TECH -> {
                // Precision holographic telemetry ring + degree ticks
                drawCircle(
                    color = accent.copy(alpha = 0.12f),
                    radius = baseRadius * 1.12f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawArc(
                    color = accent.copy(alpha = 0.22f),
                    startAngle = -30f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius * 1.05f, center.y - baseRadius * 1.05f),
                    size = Size(baseRadius * 2.1f, baseRadius * 2.1f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = secondary.copy(alpha = 0.20f),
                    startAngle = 150f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius * 1.05f, center.y - baseRadius * 1.05f),
                    size = Size(baseRadius * 2.1f, baseRadius * 2.1f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                for (deg in 0 until 360 step 15) {
                    val rad = Math.toRadians(deg.toDouble())
                    val r1 = baseRadius * 1.12f
                    val r2 = baseRadius * (if (deg % 45 == 0) 1.19f else 1.15f)
                    drawLine(
                        color = accent.copy(alpha = if (deg % 45 == 0) 0.22f else 0.11f),
                        start = Offset(center.x + r1 * cos(rad).toFloat(), center.y + r1 * sin(rad).toFloat()),
                        end = Offset(center.x + r2 * cos(rad).toFloat(), center.y + r2 * sin(rad).toFloat()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }

            ThemeArtStyle.GUOFENG -> {
                // Delicate traditional Zen Enso / brushed circular halo
                drawArc(
                    color = accent.copy(alpha = 0.14f),
                    startAngle = -65f,
                    sweepAngle = 310f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius * 1.08f, center.y - baseRadius * 1.08f),
                    size = Size(baseRadius * 2.16f, baseRadius * 2.16f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(
                    color = secondary.copy(alpha = 0.10f),
                    radius = baseRadius * 1.16f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            ThemeArtStyle.HAND_DRAWN -> {
                // Hand-sketched dashed journal compass circle
                val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f)
                drawCircle(
                    color = accent.copy(alpha = 0.16f),
                    radius = baseRadius * 1.08f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = dash)
                )
                drawCircle(
                    color = secondary.copy(alpha = 0.10f),
                    radius = baseRadius * 1.16f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx(), pathEffect = dash)
                )
            }

            else -> {
                // Soft calm atmospheric aura halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.08f), Color.Transparent),
                        center = center,
                        radius = baseRadius * 1.25f
                    ),
                    radius = baseRadius * 1.25f,
                    center = center
                )
            }
        }
    }
}

/**
 * Clean surface modifier with subtle hairline border for structured cards.
 * Solid themes use opaque surfaces; art themes use high-legibility frosted surfaces
 * so text remains crisp while harmonizing with the underlying artwork.
 */
fun Modifier.nexGlassSurface(
    cornerRadius: Dp = NexCornerRadius.card,
    elevated: Boolean = false
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val spec = CurrentThemeVisualSpec
    val surfaceColor = if (elevated) {
        DarkCard.copy(alpha = spec.cardAlpha)
    } else {
        DarkSurface.copy(alpha = spec.surfaceAlpha)
    }
    val borderAlpha = when {
        spec.hasIllustration && elevated -> 0.82f
        spec.hasIllustration -> 0.62f
        elevated -> 0.7f
        else -> 0.45f
    }
    return clip(shape)
        .background(surfaceColor, shape)
        .border(1.dp, DarkBorder.copy(alpha = borderAlpha), shape)
}
