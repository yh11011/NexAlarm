package com.nexalarm.app.ui.theme

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.nexalarm.app.util.AppSettingsProvider
import kotlin.math.PI
import kotlin.math.abs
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
 * Defers panoramic scroll progress lookup to the draw phase (Alignment.align inside PainterNode/AsyncImage)
 * so swiping between tabs never triggers composition-phase recompositions of the root app tree.
 */
private class PanoramicParallaxAlignment(
    private val parallaxFactor: Float,
    private val scrollProgressProvider: () -> Float,
) : Alignment {
    override fun align(
        size: IntSize,
        space: IntSize,
        layoutDirection: LayoutDirection,
    ): IntOffset {
        val span = parallaxFactor.coerceIn(0.2f, 1.0f)
        val progress = scrollProgressProvider().coerceIn(0f, 1f)
        val horizontalBias = -span + 2f * span * progress
        return BiasAlignment(horizontalBias = horizontalBias, verticalBias = 0f)
            .align(size, space, layoutDirection)
    }
}

/**
 * Root app canvas driven by [LocalThemePack], supporting solid themes, Living Ambient scenes,
 * built-in illustrated/skin packs, and external local-file ThemePacks with scrim protection.
 */
@Composable
fun NexBackground(
    modifier: Modifier = Modifier,
    slot: NexBackgroundSlot = NexBackgroundSlot.MAIN_LIST,
    scrollProgressProvider: () -> Float = { 0f },
    content: @Composable BoxScope.() -> Unit
) {
    val themePack = LocalThemePack.current
    val bgSpec = themePack.background
    val ringingSpec = themePack.ringing
    val palette = themePack.colors
    val scrimBase = bgSpec.scrimColor ?: palette.background
    val accentColor = palette.primary
    val secondaryColor = palette.secondary
    val currentTheme = AppSettingsProvider.currentThemeMutableState.value
    val legacyArtStyle = remember(currentTheme) { currentTheme.visualSpec().artStyle }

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
            val isPanoramicActive = bgSpec.isPanoramicScroll && slot != NexBackgroundSlot.RINGING
            val effectiveSlotKey = if (isPanoramicActive) NexBackgroundSlot.MAIN_LIST else slot
            Crossfade(
                targetState = Triple(themePack.id, bgSpec, effectiveSlotKey),
                animationSpec = tween(durationMillis = 280),
                label = "nexThemeSlot"
            ) { (_, activeBg, activeSlot) ->
                val isRingingSlot = activeSlot == NexBackgroundSlot.RINGING
                val panActive = activeBg.isPanoramicScroll && !isRingingSlot
                val imageSource = when {
                    isRingingSlot -> ringingSpec.backdropImage ?: activeBg.heroImage ?: activeBg.mainImage
                    else -> activeBg.mainImage
                }
                if (imageSource != null) {
                    val alignment: Alignment = when {
                        panActive -> remember(activeBg.parallaxFactor, scrollProgressProvider) {
                            PanoramicParallaxAlignment(
                                parallaxFactor = activeBg.parallaxFactor,
                                scrollProgressProvider = scrollProgressProvider,
                            )
                        }
                        activeSlot == NexBackgroundSlot.GROUPS -> Alignment.TopCenter
                        isRingingSlot -> Alignment.Center
                        else -> Alignment.BottomCenter
                    }
                    val overlaySlot = if (panActive) slot else activeSlot
                    Box(modifier = Modifier.fillMaxSize()) {
                        ThemeAssetImage(
                            source = imageSource,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = alignment,
                            modifier = Modifier.fillMaxSize(),
                        )

                        if (panActive && activeBg.ambientOverlay != BackgroundAmbientOverlay.NONE) {
                            PanoramicAmbientOverlay(
                                overlay = activeBg.ambientOverlay,
                                scrollProgressProvider = scrollProgressProvider,
                                accent = accentColor,
                                paperColor = scrimBase,
                            )
                        }

                        when {
                            overlaySlot == NexBackgroundSlot.RINGING -> {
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

                            panActive -> {
                                // Unified neutral scrim across all 4 panoramic tabs: zero tint shift on Groups
                                // and zero opacity jump when swiping continuously across the handscroll/screen.
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to scrimBase.copy(alpha = activeBg.topScrimAlpha),
                                                0.50f to scrimBase.copy(alpha = activeBg.midScrimAlpha),
                                                0.85f to scrimBase.copy(alpha = activeBg.bottomScrimAlpha),
                                                1.0f to scrimBase.copy(alpha = activeBg.bottomScrimAlpha * 0.85f),
                                            )
                                        )
                                )
                            }

                            overlaySlot == NexBackgroundSlot.TIME_TOOL -> {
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

                            overlaySlot == NexBackgroundSlot.GROUPS -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to scrimBase.copy(alpha = (activeBg.topScrimAlpha + 0.12f).coerceAtMost(0.75f)),
                                                0.55f to scrimBase.copy(alpha = (activeBg.midScrimAlpha + 0.06f).coerceAtMost(0.55f)),
                                                1.0f to scrimBase.copy(alpha = activeBg.bottomScrimAlpha),
                                            )
                                        )
                                )
                            }

                            overlaySlot == NexBackgroundSlot.HOME_HERO -> {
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

                            else -> {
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

        CardBorderDecoration.INK_SCROLL_FRAME -> Modifier.drawWithContent {
            drawContent()
            // Traditional Song Dynasty scroll mounting double hairline + stepped corner frets (回紋錦邊)
            val inset = 4.dp.toPx()
            val innerCorner = (cornerDp.toPx() - inset).coerceAtLeast(4f)
            val frameColor = if (active) palette.primary.copy(alpha = 0.34f) else palette.border.copy(alpha = 0.36f)
            val fretColor = if (active) palette.primary.copy(alpha = 0.62f) else palette.border.copy(alpha = 0.48f)
            val strokeThin = 0.9.dp.toPx()
            val strokeFret = 1.3.dp.toPx()
            drawRoundRect(
                color = frameColor,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                cornerRadius = CornerRadius(innerCorner, innerCorner),
                style = Stroke(width = strokeThin),
            )
            // Stepped corner frets
            val step = 7.dp.toPx()
            val arm = 12.dp.toPx()
            val f = 7.5.dp.toPx()
            // Top-left fret
            drawLine(fretColor, Offset(f, f + arm), Offset(f, f + step * 0.5f), strokeFret)
            drawLine(fretColor, Offset(f, f + step * 0.5f), Offset(f + step * 0.5f, f + step * 0.5f), strokeFret)
            drawLine(fretColor, Offset(f + step * 0.5f, f + step * 0.5f), Offset(f + step * 0.5f, f), strokeFret)
            drawLine(fretColor, Offset(f + step * 0.5f, f), Offset(f + arm, f), strokeFret)
            // Bottom-right fret
            val rx = size.width - f
            val by = size.height - f
            drawLine(fretColor, Offset(rx, by - arm), Offset(rx, by - step * 0.5f), strokeFret)
            drawLine(fretColor, Offset(rx, by - step * 0.5f), Offset(rx - step * 0.5f, by - step * 0.5f), strokeFret)
            drawLine(fretColor, Offset(rx - step * 0.5f, by - step * 0.5f), Offset(rx - step * 0.5f, by), strokeFret)
            drawLine(fretColor, Offset(rx - step * 0.5f, by), Offset(rx - arm, by), strokeFret)
        }

        CardBorderDecoration.INK_GOLD_FRAME -> Modifier.drawWithContent {
            drawContent()
            // Nocturnal lacquer & gold folding-screen corner brackets + inlay dots + top/bottom gold filaments
            val inset = 4.dp.toPx()
            val arm = 14.dp.toPx()
            val goldColor = if (active) palette.primary.copy(alpha = 0.72f) else palette.border.copy(alpha = 0.45f)
            val filament = if (active) palette.primary.copy(alpha = 0.24f) else Color.Transparent
            val sw = 1.25.dp.toPx()
            val dotR = 1.8.dp.toPx()
            val w = size.width
            val h = size.height
            // Top & bottom subtle gold filament inlay
            drawLine(filament, Offset(inset + arm + 8.dp.toPx(), inset), Offset(w - inset - arm - 8.dp.toPx(), inset), 0.7.dp.toPx())
            drawLine(filament, Offset(inset + arm + 8.dp.toPx(), h - inset), Offset(w - inset - arm - 8.dp.toPx(), h - inset), 0.7.dp.toPx())
            // Four crisp L-corners
            drawLine(goldColor, Offset(inset, inset + arm), Offset(inset, inset), sw)
            drawLine(goldColor, Offset(inset, inset), Offset(inset + arm, inset), sw)
            drawLine(goldColor, Offset(w - inset - arm, inset), Offset(w - inset, inset), sw)
            drawLine(goldColor, Offset(w - inset, inset), Offset(w - inset, inset + arm), sw)
            drawLine(goldColor, Offset(inset, h - inset - arm), Offset(inset, h - inset), sw)
            drawLine(goldColor, Offset(inset, h - inset), Offset(inset + arm, h - inset), sw)
            drawLine(goldColor, Offset(w - inset - arm, h - inset), Offset(w - inset, h - inset), sw)
            drawLine(goldColor, Offset(w - inset, h - inset), Offset(w - inset, h - inset - arm), sw)
            // Corner pin dots when active
            if (active) {
                val p = inset + 3.5.dp.toPx()
                drawCircle(goldColor, dotR, Offset(p, p))
                drawCircle(goldColor, dotR, Offset(w - p, p))
                drawCircle(goldColor, dotR, Offset(p, h - p))
                drawCircle(goldColor, dotR, Offset(w - p, h - p))
            }
        }

        CardBorderDecoration.INK_GALLERY_RULE -> Modifier.drawWithContent {
            drawContent()
            // Kyoto contemporary gallery: bold jet-ink left bar + single restrained vermilion square seal dot
            val barW = 2.6.dp.toPx()
            val barColor = if (active) palette.primary.copy(alpha = 0.92f) else palette.border.copy(alpha = 0.55f)
            drawRect(
                color = barColor,
                topLeft = Offset.Zero,
                size = Size(barW, size.height),
            )
            if (active) {
                val sealSize = 5.dp.toPx()
                val pad = 7.dp.toPx()
                drawRect(
                    color = palette.secondary.copy(alpha = 0.90f),
                    topLeft = Offset(size.width - pad - sealSize, size.height - pad - sealSize),
                    size = Size(sealSize, sealSize),
                )
            }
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

@Composable
private fun PanoramicAmbientOverlay(
    overlay: BackgroundAmbientOverlay,
    scrollProgressProvider: () -> Float,
    accent: Color,
    paperColor: Color,
) {
    val transition = rememberInfiniteTransition(label = "panoramicAmbient")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (overlay == BackgroundAmbientOverlay.DRIFTING_MIST) 16_000 else 9_000,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ambientPhase",
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val rad = phase * 2.0 * PI

        when (overlay) {
            BackgroundAmbientOverlay.DRIFTING_MIST -> {
                // Soft translucent mountain mist veil drifting serenely across the Song handscroll
                val driftA = sin(rad).toFloat() * w * 0.14f
                val driftB = cos(rad).toFloat() * w * 0.18f
                val mistA = Offset(w * 0.36f + driftA, h * 0.62f)
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(paperColor.copy(alpha = 0.28f), Color.Transparent),
                        center = mistA,
                        radius = w * 0.68f,
                    ),
                    topLeft = Offset(mistA.x - w * 0.68f, mistA.y - h * 0.12f),
                    size = Size(w * 1.36f, h * 0.24f),
                )
                val mistB = Offset(w * 0.70f - driftB, h * 0.78f)
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(paperColor.copy(alpha = 0.22f), Color.Transparent),
                        center = mistB,
                        radius = w * 0.58f,
                    ),
                    topLeft = Offset(mistB.x - w * 0.58f, mistB.y - h * 0.10f),
                    size = Size(w * 1.16f, h * 0.20f),
                )
            }

            BackgroundAmbientOverlay.GOLD_LEAF_SHIMMER -> {
                // Breathing antique gold-leaf dust motes
                val seeds = listOf(
                    Triple(0.14f, 0.22f, 2.2f),
                    Triple(0.78f, 0.18f, 1.8f),
                    Triple(0.38f, 0.44f, 2.0f),
                    Triple(0.86f, 0.52f, 2.4f),
                    Triple(0.22f, 0.68f, 1.7f),
                    Triple(0.64f, 0.74f, 2.1f),
                    Triple(0.48f, 0.86f, 1.6f),
                )
                seeds.forEachIndexed { idx, (fx, fy, rDp) ->
                    val pulse = 0.25f + 0.75f * ((sin(rad + idx * 1.15).toFloat() + 1f) * 0.5f)
                    drawCircle(
                        color = accent.copy(alpha = 0.16f + 0.28f * pulse),
                        radius = rDp.dp.toPx(),
                        center = Offset(w * fx, h * fy),
                    )
                }
                // Whisper-thin vertical antique-gold fold sheen reacting when sliding between screen panels
                val panelPos = (scrollProgressProvider().coerceIn(0f, 1f) * 3f)
                val distFromSnap = abs(panelPos - kotlin.math.round(panelPos))
                val sheenAlpha = (distFromSnap * 2f).coerceIn(0f, 1f) * 0.16f
                if (sheenAlpha > 0.005f) {
                    val sheenX = w * (0.2f + 0.6f * (panelPos % 1f))
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, accent.copy(alpha = sheenAlpha), Color.Transparent),
                            startX = sheenX - w * 0.16f,
                            endX = sheenX + w * 0.16f,
                        ),
                        topLeft = Offset(sheenX - w * 0.16f, 0f),
                        size = Size(w * 0.32f, h),
                    )
                }
            }

            BackgroundAmbientOverlay.NONE -> Unit
        }
    }
}
