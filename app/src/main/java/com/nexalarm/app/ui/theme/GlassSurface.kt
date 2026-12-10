package com.nexalarm.app.ui.theme

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nexalarm.app.util.AppSettingsProvider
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
    /** Full-screen Alarm Ringing: dedicated ringing backdrop with dual top/bottom protection & unobstructed center band. */
    RINGING,
}

/**
 * Root app canvas driven by [LocalThemePack], supporting solid themes, Living Ambient scenes,
 * built-in illustrated/skin packs, and external local-file ThemePacks with scrim protection.
 */
@Composable
fun NexBackground(
    modifier: Modifier = Modifier,
    slot: NexBackgroundSlot = NexBackgroundSlot.MAIN_LIST,
    content: @Composable BoxScope.() -> Unit
) {
    val themePack = LocalThemePack.current
    val bgSpec = themePack.background
    val ringingSpec = themePack.ringing
    val palette = themePack.colors
    val scrimBase = bgSpec.scrimColor ?: palette.background
    val accentColor = palette.primary
    val secondaryColor = palette.secondary
    val legacyArtStyle = AppSettingsProvider.currentThemeMutableState.value.visualSpec().artStyle

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        if (bgSpec.isLiving) {
            Crossfade(
                targetState = Triple(themePack.id, bgSpec.livingScene, slot),
                animationSpec = tween(durationMillis = 320),
                label = "nexLivingThemeSlot"
            ) { (_, scene, activeSlot) ->
                Box(modifier = Modifier.fillMaxSize()) {
                    LivingAmbientBackdrop(
                        scene = scene,
                        colors = palette,
                        slot = activeSlot,
                    )
                    val topAlpha = when (activeSlot) {
                        NexBackgroundSlot.RINGING -> ringingSpec.scrimAlpha
                        NexBackgroundSlot.TIME_TOOL -> (bgSpec.topScrimAlpha + 0.08f).coerceAtMost(0.50f)
                        else -> bgSpec.topScrimAlpha
                    }
                    val midAlpha = when (activeSlot) {
                        NexBackgroundSlot.RINGING -> 0.08f
                        else -> bgSpec.midScrimAlpha
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to scrimBase.copy(alpha = topAlpha),
                                    0.48f to scrimBase.copy(alpha = midAlpha),
                                    0.85f to scrimBase.copy(alpha = bgSpec.bottomScrimAlpha),
                                    1.0f to scrimBase.copy(alpha = bgSpec.bottomScrimAlpha * 0.7f),
                                )
                            )
                    )
                    if (activeSlot == NexBackgroundSlot.TIME_TOOL) {
                        TimeToolStyleOrnament(
                            artStyle = legacyArtStyle,
                            accent = accentColor,
                            secondary = secondaryColor,
                        )
                    }
                }
            }
        } else if (bgSpec.hasImage || (slot == NexBackgroundSlot.RINGING && ringingSpec.backdropImage != null)) {
            Crossfade(
                targetState = Triple(themePack.id, bgSpec, slot),
                animationSpec = tween(durationMillis = 280),
                label = "nexThemeSlot"
            ) { (_, activeBg, activeSlot) ->
                val imageSource = when (activeSlot) {
                    NexBackgroundSlot.RINGING -> ringingSpec.backdropImage ?: activeBg.heroImage ?: activeBg.mainImage
                    else -> activeBg.mainImage
                }
                if (imageSource != null) {
                    val alignment = when (activeSlot) {
                        NexBackgroundSlot.GROUPS -> Alignment.TopCenter
                        NexBackgroundSlot.RINGING -> Alignment.Center
                        else -> Alignment.BottomCenter
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        ThemeAssetImage(
                            source = imageSource,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = alignment,
                            modifier = Modifier.fillMaxSize(),
                        )

                        when (activeSlot) {
                            NexBackgroundSlot.RINGING -> {
                                // Dual top & bottom edge scrim: protects 84sp clock (top) and Snooze/Dismiss buttons (bottom)
                                // while keeping the middle centerpiece band (42%..72%) vivid and unobstructed.
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to scrimBase.copy(alpha = ringingSpec.scrimAlpha),
                                                0.36f to scrimBase.copy(alpha = ringingSpec.scrimAlpha * 0.72f),
                                                0.50f to scrimBase.copy(alpha = 0.08f),
                                                0.70f to scrimBase.copy(alpha = 0.10f),
                                                0.82f to scrimBase.copy(alpha = ringingSpec.scrimAlpha * 0.80f),
                                                1.0f to scrimBase.copy(alpha = ringingSpec.scrimAlpha * 0.96f),
                                            )
                                        )
                                )
                            }

                            NexBackgroundSlot.TIME_TOOL -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to scrimBase.copy(alpha = (activeBg.topScrimAlpha + 0.14f).coerceAtMost(0.76f)),
                                                0.52f to scrimBase.copy(alpha = (activeBg.midScrimAlpha + 0.10f).coerceAtMost(0.65f)),
                                                1.0f to scrimBase.copy(alpha = (activeBg.bottomScrimAlpha + 0.18f).coerceAtMost(0.65f)),
                                            )
                                        )
                                )
                                TimeToolStyleOrnament(
                                    artStyle = legacyArtStyle,
                                    accent = accentColor,
                                    secondary = secondaryColor,
                                )
                            }

                            NexBackgroundSlot.GROUPS -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    scrimBase.copy(alpha = (activeBg.topScrimAlpha + 0.16f).coerceAtMost(0.75f)),
                                                    secondaryColor.copy(alpha = 0.07f),
                                                    scrimBase.copy(alpha = (activeBg.midScrimAlpha + 0.12f).coerceAtMost(0.65f)),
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
                                                0.0f to scrimBase.copy(alpha = (activeBg.topScrimAlpha + 0.18f).coerceAtMost(0.78f)),
                                                0.55f to scrimBase.copy(alpha = (activeBg.midScrimAlpha + 0.14f).coerceAtMost(0.68f)),
                                                1.0f to scrimBase.copy(alpha = activeBg.bottomScrimAlpha),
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
                                                0.0f to scrimBase.copy(alpha = activeBg.topScrimAlpha),
                                                0.55f to scrimBase.copy(alpha = activeBg.midScrimAlpha),
                                                0.82f to scrimBase.copy(alpha = activeBg.bottomScrimAlpha),
                                                1.0f to scrimBase.copy(alpha = activeBg.bottomScrimAlpha * 0.85f),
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
 * Themed card container for Alarm cards and Schedule Group cards.
 * Applies the active ThemePack's card background texture, subtle bottom-end corner ornament
 * (never obstructing left-side clock text), and bespoke decorative border framing.
 */
@Composable
fun NexThemedCardBox(
    active: Boolean,
    modifier: Modifier = Modifier,
    contentPaddingModifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val themePack = LocalThemePack.current
    val palette = themePack.colors
    val cardSpec = themePack.cardAndSwitch.card
    val hasBackdrop = themePack.background.hasAtmosphericBackdrop
    val cornerDp = cardSpec.cornerRadiusDp.dp
    val shape = RoundedCornerShape(cornerDp)

    val surfaceColor = if (active) {
        palette.card.copy(alpha = cardSpec.cardAlpha)
    } else {
        palette.surface.copy(alpha = cardSpec.surfaceAlpha)
    }

    val borderAlpha = when {
        hasBackdrop && active -> 0.82f
        hasBackdrop -> 0.58f
        active -> 0.72f
        else -> 0.45f
    }

    val decorationModifier = when (cardSpec.borderDecoration) {
        CardBorderDecoration.SOFT_CREAM_DOUBLE -> Modifier.drawWithContent {
            drawContent()
            val inset = 3.5.dp.toPx()
            val innerCorner = (cornerDp.toPx() - inset).coerceAtLeast(4f)
            drawRoundRect(
                color = if (active) palette.primary.copy(alpha = 0.24f) else palette.border.copy(alpha = 0.24f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                cornerRadius = CornerRadius(innerCorner, innerCorner),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        CardBorderDecoration.STITCHED_WARM -> Modifier.drawWithContent {
            drawContent()
            val inset = 4.dp.toPx()
            val innerCorner = (cornerDp.toPx() - inset).coerceAtLeast(4f)
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            drawRoundRect(
                color = if (active) palette.primary.copy(alpha = 0.30f) else palette.border.copy(alpha = 0.28f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                cornerRadius = CornerRadius(innerCorner, innerCorner),
                style = Stroke(width = 1.1.dp.toPx(), pathEffect = dash),
            )
        }

        CardBorderDecoration.ARCHITECTURAL_FRAME -> Modifier.drawWithContent {
            drawContent()
            // Precision Leica / architectural viewfinder corner brackets
            val arm = 12.dp.toPx()
            val inset = 4.5.dp.toPx()
            val bracketColor = if (active) palette.primary.copy(alpha = 0.72f) else palette.border.copy(alpha = 0.48f)
            val strokeW = 1.4.dp.toPx()
            // Top-left
            drawLine(bracketColor, Offset(inset, inset + arm), Offset(inset, inset), strokeW)
            drawLine(bracketColor, Offset(inset, inset), Offset(inset + arm, inset), strokeW)
            // Top-right
            drawLine(bracketColor, Offset(size.width - inset - arm, inset), Offset(size.width - inset, inset), strokeW)
            drawLine(bracketColor, Offset(size.width - inset, inset), Offset(size.width - inset, inset + arm), strokeW)
            // Bottom-left
            drawLine(bracketColor, Offset(inset, size.height - inset - arm), Offset(inset, size.height - inset), strokeW)
            drawLine(bracketColor, Offset(inset, size.height - inset), Offset(inset + arm, size.height - inset), strokeW)
            // Bottom-right
            drawLine(bracketColor, Offset(size.width - inset - arm, size.height - inset), Offset(size.width - inset, size.height - inset), strokeW)
            drawLine(bracketColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - arm), strokeW)
        }

        CardBorderDecoration.GLASS_HAIRLINE -> Modifier
    }

    val outerBorderModifier = if (active) {
        val topHighlight = if (palette.isDark) {
            Color.White.copy(alpha = 0.16f)
        } else {
            Color.White.copy(alpha = 0.85f)
        }
        Modifier.border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                0.0f to topHighlight,
                0.35f to palette.border.copy(alpha = borderAlpha),
                1.0f to palette.border.copy(alpha = borderAlpha * 0.85f),
            ),
            shape = shape,
        )
    } else {
        Modifier.border(1.dp, palette.border.copy(alpha = borderAlpha), shape)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(surfaceColor, shape)
            .then(outerBorderModifier)
            .then(decorationModifier)
    ) {
        if (cardSpec.backgroundTexture != null) {
            ThemeAssetImage(
                source = cardSpec.backgroundTexture,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (active) cardSpec.backgroundTextureAlpha else cardSpec.backgroundTextureAlpha * 0.5f,
                modifier = Modifier.matchParentSize(),
            )
        }

        if (cardSpec.cornerOrnament != null) {
            ThemeAssetImage(
                source = cardSpec.cornerOrnament,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                alpha = if (active) cardSpec.cornerOrnamentAlpha else cardSpec.cornerOrnamentAlpha * 0.45f,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 2.dp)
                    .size(
                        width = cardSpec.cornerOrnamentWidthDp.dp,
                        height = cardSpec.cornerOrnamentHeightDp.dp,
                    ),
            )
        }

        Box(modifier = contentPaddingModifier, content = content)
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
 * Solid themes use opaque surfaces; art/skin themes use high-legibility frosted surfaces
 * so text remains crisp while harmonizing with the underlying artwork.
 */
fun Modifier.nexGlassSurface(
    cornerRadius: Dp = NexCornerRadius.card,
    elevated: Boolean = false
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val pack = AppSettingsProvider.currentThemePackMutableState.value
    val cardSpec = pack.cardAndSwitch.card
    val hasBackdrop = pack.background.hasAtmosphericBackdrop
    val surfaceColor = if (elevated) {
        DarkCard.copy(alpha = cardSpec.cardAlpha)
    } else {
        DarkSurface.copy(alpha = cardSpec.surfaceAlpha)
    }
    val borderAlpha = when {
        hasBackdrop && elevated -> 0.80f
        hasBackdrop -> 0.58f
        elevated -> 0.72f
        else -> 0.45f
    }
    val borderModifier = if (elevated) {
        val topHighlight = if (isDarkTheme) {
            Color.White.copy(alpha = 0.16f)
        } else {
            Color.White.copy(alpha = 0.85f)
        }
        Modifier.border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                0.0f to topHighlight,
                0.35f to DarkBorder.copy(alpha = borderAlpha),
                1.0f to DarkBorder.copy(alpha = borderAlpha * 0.85f),
            ),
            shape = shape,
        )
    } else {
        Modifier.border(1.dp, DarkBorder.copy(alpha = borderAlpha), shape)
    }
    return clip(shape)
        .background(surfaceColor, shape)
        .then(borderModifier)
}
