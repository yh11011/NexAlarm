package com.nexalarm.app.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val TWO_PI = (2.0 * PI).toFloat()

private data class AmbientSeed(
    val x: Float,
    val y: Float,
    val radius: Float,
    val speedX: Float,
    val speedY: Float,
    val phase: Float,
    val warmTint: Boolean,
)

private val fireflySeeds = listOf(
    AmbientSeed(0.14f, 0.24f, 1.0f, 0.04f, 0.03f, 0.0f, true),
    AmbientSeed(0.82f, 0.18f, 0.85f, -0.03f, 0.04f, 0.9f, false),
    AmbientSeed(0.28f, 0.42f, 0.75f, 0.03f, -0.02f, 1.8f, true),
    AmbientSeed(0.72f, 0.36f, 1.15f, -0.04f, -0.03f, 2.4f, true),
    AmbientSeed(0.18f, 0.68f, 0.95f, 0.05f, -0.04f, 3.1f, false),
    AmbientSeed(0.86f, 0.62f, 1.25f, -0.03f, -0.02f, 3.8f, true),
    AmbientSeed(0.46f, 0.74f, 0.90f, 0.03f, 0.03f, 4.5f, false),
    AmbientSeed(0.62f, 0.82f, 1.10f, -0.04f, 0.02f, 5.1f, true),
    AmbientSeed(0.10f, 0.86f, 0.80f, 0.02f, -0.03f, 0.6f, true),
    AmbientSeed(0.90f, 0.84f, 0.95f, -0.03f, -0.04f, 1.5f, false),
    AmbientSeed(0.36f, 0.88f, 1.05f, 0.04f, -0.02f, 2.9f, true),
    AmbientSeed(0.76f, 0.72f, 0.75f, -0.02f, 0.03f, 4.1f, false),
    AmbientSeed(0.54f, 0.28f, 0.70f, 0.02f, 0.02f, 5.6f, true),
    AmbientSeed(0.22f, 0.56f, 0.85f, -0.03f, 0.03f, 1.1f, false),
    AmbientSeed(0.66f, 0.52f, 0.92f, 0.03f, -0.03f, 2.0f, true),
    AmbientSeed(0.40f, 0.60f, 0.80f, -0.02f, 0.02f, 4.9f, false),
)

private val bokehSeeds = listOf(
    AmbientSeed(0.18f, 0.20f, 0.24f, 0.03f, 0.02f, 0.2f, false),
    AmbientSeed(0.84f, 0.26f, 0.30f, -0.03f, 0.02f, 1.4f, true),
    AmbientSeed(0.76f, 0.72f, 0.28f, -0.02f, -0.03f, 2.7f, false),
    AmbientSeed(0.22f, 0.78f, 0.26f, 0.03f, -0.02f, 3.9f, true),
    AmbientSeed(0.52f, 0.88f, 0.34f, 0.02f, -0.02f, 5.0f, false),
    AmbientSeed(0.12f, 0.50f, 0.16f, 0.02f, 0.03f, 0.8f, true),
    AmbientSeed(0.88f, 0.52f, 0.18f, -0.02f, -0.02f, 2.1f, false),
)

private val emberSeeds = listOf(
    AmbientSeed(0.16f, 0.85f, 1.0f, 0.02f, 0.36f, 0.00f, true),
    AmbientSeed(0.30f, 0.92f, 0.8f, -0.02f, 0.42f, 0.14f, false),
    AmbientSeed(0.45f, 0.88f, 1.2f, 0.03f, 0.38f, 0.27f, true),
    AmbientSeed(0.58f, 0.94f, 0.9f, -0.02f, 0.45f, 0.39f, true),
    AmbientSeed(0.72f, 0.86f, 1.1f, 0.02f, 0.34f, 0.52f, false),
    AmbientSeed(0.84f, 0.91f, 0.85f, -0.03f, 0.40f, 0.65f, true),
    AmbientSeed(0.24f, 0.78f, 0.75f, 0.02f, 0.30f, 0.77f, true),
    AmbientSeed(0.65f, 0.80f, 0.95f, -0.02f, 0.35f, 0.89f, false),
    AmbientSeed(0.38f, 0.96f, 0.70f, 0.03f, 0.44f, 0.46f, true),
    AmbientSeed(0.52f, 0.82f, 1.05f, -0.02f, 0.32f, 0.19f, true),
    AmbientSeed(0.20f, 0.90f, 0.82f, -0.02f, 0.38f, 0.61f, false),
    AmbientSeed(0.78f, 0.93f, 0.92f, 0.02f, 0.41f, 0.83f, true),
)

private val starSeeds = listOf(
    AmbientSeed(0.12f, 0.12f, 1.2f, 0f, 0f, 0.3f, false),
    AmbientSeed(0.28f, 0.08f, 1.0f, 0f, 0f, 1.7f, true),
    AmbientSeed(0.44f, 0.16f, 1.4f, 0f, 0f, 2.9f, false),
    AmbientSeed(0.68f, 0.10f, 1.1f, 0f, 0f, 4.1f, false),
    AmbientSeed(0.84f, 0.18f, 1.5f, 0f, 0f, 5.2f, true),
    AmbientSeed(0.20f, 0.26f, 0.9f, 0f, 0f, 0.9f, false),
    AmbientSeed(0.58f, 0.24f, 1.2f, 0f, 0f, 3.4f, false),
    AmbientSeed(0.90f, 0.32f, 1.0f, 0f, 0f, 2.2f, true),
    AmbientSeed(0.08f, 0.34f, 1.1f, 0f, 0f, 4.7f, false),
    AmbientSeed(0.76f, 0.28f, 0.95f, 0f, 0f, 1.2f, false),
)

/**
 * Procedural breathing ambient backdrop for Living Themes.
 * Respects system reduced-motion settings (ANIMATOR_DURATION_SCALE == 0f renders a calm static frame).
 */
@Composable
fun LivingAmbientBackdrop(
    scene: LivingSceneType,
    colors: ThemeColors,
    slot: NexBackgroundSlot = NexBackgroundSlot.MAIN_LIST,
    isPreview: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (scene == LivingSceneType.NONE) return

    val context = LocalContext.current
    val animationsEnabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) > 0f
        }.getOrDefault(true)
    }

    val phase = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "livingAmbientPhase")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isPreview) 14_000 else 20_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "phase",
        )
        animated
    } else {
        0.32f
    }

    val primaryPath = remember { Path() }
    val secondaryPath = remember { Path() }
    val intensity = when {
        isPreview -> 1.18f
        slot == NexBackgroundSlot.RINGING -> 1.24f
        slot == NexBackgroundSlot.HOME_HERO -> 1.12f
        slot == NexBackgroundSlot.TIME_TOOL -> 0.96f
        else -> 1.0f
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        when (scene) {
            LivingSceneType.DAWN_HORIZON -> drawDawnHorizon(colors, phase, intensity, primaryPath)
            LivingSceneType.MATCHA_BREEZE -> drawMatchaBreeze(colors, phase, intensity, primaryPath, secondaryPath)
            LivingSceneType.SUNLIT_WASHI -> drawSunlitWashi(colors, phase, intensity, primaryPath, secondaryPath)
            LivingSceneType.FIREFLY_WOODS -> drawFireflyWoods(colors, phase, intensity, primaryPath)
            LivingSceneType.TIDAL_MOON -> drawTidalMoon(colors, phase, intensity, primaryPath)
            LivingSceneType.COZY_HEARTH -> drawCozyHearth(colors, phase, intensity, primaryPath)
            LivingSceneType.NONE -> Unit
        }
    }
}

private fun DrawScope.drawDawnHorizon(
    colors: ThemeColors,
    phase: Float,
    intensity: Float,
    path: Path,
) {
    val angle = phase * TWO_PI
    val skyTop = Color(0xFFD5E8FA)
    val skyMid = colors.background
    val horizonWarm = Color(0xFFFDE3C6)

    drawRect(
        brush = Brush.verticalGradient(
            0.0f to skyTop,
            0.50f to skyMid,
            0.80f to horizonWarm.copy(alpha = 0.88f),
            1.0f to Color(0xFFF9CFA8).copy(alpha = 0.80f),
        )
    )

    // Atmospheric morning sun halo + crisp warm sun disc
    val sunX = size.width * (0.76f + 0.025f * sin(angle))
    val sunY = size.height * (0.73f + 0.015f * cos(angle))
    val sunHaloR = size.minDimension * (0.62f + 0.04f * sin(angle))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFD69E).copy(alpha = (0.56f * intensity).coerceAtMost(0.72f)),
                Color(0xFFFEC391).copy(alpha = 0.22f * intensity),
                Color.Transparent,
            ),
            center = Offset(sunX, sunY),
            radius = sunHaloR,
        ),
        radius = sunHaloR,
        center = Offset(sunX, sunY),
    )
    drawCircle(
        color = Color(0xFFFFF6E5).copy(alpha = (0.85f * intensity).coerceAtMost(0.95f)),
        radius = size.minDimension * 0.085f,
        center = Offset(sunX, sunY),
    )

    // Distant layered pastel mountain ridges beneath the drifting cloud sea
    drawGradientRibbon(
        path = path,
        baseY = size.height * 0.77f,
        amp = size.height * 0.036f,
        freq = 1.15f,
        phaseRad = 0.7f,
        topColor = Color(0xFF9DBBD4).copy(alpha = 0.26f * intensity),
        bottomColor = Color(0xFFC9DCEA).copy(alpha = 0.14f * intensity),
    )
    drawGradientRibbon(
        path = path,
        baseY = size.height * 0.82f,
        amp = size.height * 0.026f,
        freq = 1.65f,
        phaseRad = 2.4f,
        topColor = Color(0xFF7FA6C4).copy(alpha = 0.22f * intensity),
        bottomColor = Color(0xFFBED3E3).copy(alpha = 0.12f * intensity),
    )

    // 3 soft drifting pastel mist-cloud bands
    drawCloudRibbon(
        path = path,
        baseY = size.height * 0.81f,
        amp = size.height * 0.020f,
        freq = 1.6f,
        phaseRad = angle,
        color = Color.White.copy(alpha = (0.46f * intensity).coerceAtMost(0.58f)),
    )
    drawCloudRibbon(
        path = path,
        baseY = size.height * 0.87f,
        amp = size.height * 0.017f,
        freq = 2.1f,
        phaseRad = -angle + 1.5f,
        color = colors.primary.copy(alpha = 0.07f * intensity),
    )
    drawCloudRibbon(
        path = path,
        baseY = size.height * 0.92f,
        amp = size.height * 0.014f,
        freq = 1.3f,
        phaseRad = angle + 3.1f,
        color = Color.White.copy(alpha = (0.62f * intensity).coerceAtMost(0.74f)),
    )
}

private fun DrawScope.drawMatchaBreeze(
    colors: ThemeColors,
    phase: Float,
    intensity: Float,
    hillPath: Path,
    leafPath: Path,
) {
    val angle = phase * TWO_PI
    drawRect(
        brush = Brush.verticalGradient(
            0.0f to Color(0xFFE5EFE5),
            0.52f to colors.background,
            1.0f to Color(0xFFD9E8D9),
        )
    )

    // Warm leaf-dappled sunlight bokeh orbs
    bokehSeeds.forEach { seed ->
        val cx = size.width * (seed.x + seed.speedX * sin(angle + seed.phase))
        val cy = size.height * (seed.y + seed.speedY * cos(angle + seed.phase))
        val breath = 0.88f + 0.14f * sin(angle + seed.phase * 1.4f)
        val r = size.minDimension * seed.radius * breath
        val orbColor = if (seed.warmTint) Color(0xFFEAF3C4) else colors.primary.copy(alpha = 0.55f)
        val maxAlpha = (if (seed.warmTint) 0.38f else 0.12f) * intensity
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orbColor.copy(alpha = maxAlpha.coerceAtMost(0.46f)), Color.Transparent),
                center = Offset(cx, cy),
                radius = r,
            ),
            radius = r,
            center = Offset(cx, cy),
        )
    }

    // Undulating soft celadon tea-terrace hills at bottom 22%
    drawGradientRibbon(
        path = hillPath,
        baseY = size.height * 0.80f,
        amp = size.height * 0.028f,
        freq = 1.25f,
        phaseRad = 0.4f + 0.15f * sin(angle),
        topColor = colors.primary.copy(alpha = 0.13f * intensity),
        bottomColor = colors.primary.copy(alpha = 0.05f * intensity),
    )
    drawGradientRibbon(
        path = hillPath,
        baseY = size.height * 0.88f,
        amp = size.height * 0.020f,
        freq = 1.7f,
        phaseRad = 2.1f - 0.12f * cos(angle),
        topColor = colors.secondary.copy(alpha = 0.16f * intensity),
        bottomColor = colors.secondary.copy(alpha = 0.08f * intensity),
    )

    // Gently swaying botanical leaves tucked in upper-right & lower-right periphery (top-left stays clear)
    val swayDeg = 3.5f * sin(angle)
    drawBotanicalLeaf(
        path = leafPath,
        anchor = Offset(size.width * 0.98f, size.height * 0.16f),
        length = size.minDimension * 0.24f,
        width = size.minDimension * 0.085f,
        rotationDeg = -132f + swayDeg,
        color = colors.primary.copy(alpha = (0.14f * intensity).coerceAtMost(0.20f)),
    )
    drawBotanicalLeaf(
        path = leafPath,
        anchor = Offset(size.width * 0.99f, size.height * 0.22f),
        length = size.minDimension * 0.18f,
        width = size.minDimension * 0.065f,
        rotationDeg = -156f - swayDeg * 0.8f,
        color = colors.secondary.copy(alpha = (0.15f * intensity).coerceAtMost(0.22f)),
    )
    drawBotanicalLeaf(
        path = leafPath,
        anchor = Offset(size.width * 0.94f, size.height * 0.94f),
        length = size.minDimension * 0.28f,
        width = size.minDimension * 0.10f,
        rotationDeg = -118f + swayDeg * 0.9f,
        color = colors.primary.copy(alpha = (0.16f * intensity).coerceAtMost(0.24f)),
    )
    drawBotanicalLeaf(
        path = leafPath,
        anchor = Offset(size.width * 0.06f, size.height * 0.93f),
        length = size.minDimension * 0.22f,
        width = size.minDimension * 0.08f,
        rotationDeg = -58f - swayDeg,
        color = colors.secondary.copy(alpha = (0.14f * intensity).coerceAtMost(0.20f)),
    )

    // Floating tea-dew sparkles
    fireflySeeds.take(8).forEach { seed ->
        val cx = size.width * (seed.x + seed.speedX * sin(angle + seed.phase))
        val cy = size.height * (seed.y + seed.speedY * cos(angle + seed.phase))
        val pulse = 0.4f + 0.6f * (0.5f + 0.5f * sin(angle * 2f + seed.phase))
        drawCircle(
            color = Color.White.copy(alpha = 0.55f * pulse * intensity),
            radius = 2.2.dp.toPx() * seed.radius,
            center = Offset(cx, cy),
        )
    }
}

private fun DrawScope.drawSunlitWashi(
    colors: ThemeColors,
    phase: Float,
    intensity: Float,
    beamPath: Path,
    leafPath: Path,
) {
    val angle = phase * TWO_PI
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFAF5EC),
                colors.background,
                Color(0xFFECE2D2),
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        )
    )

    // Fine cross-woven kozo/washi paper texture lines
    val stepY = (size.height / 30f).coerceAtLeast(18f)
    var y = stepY * 0.5f
    while (y < size.height) {
        drawLine(
            color = colors.border.copy(alpha = 0.10f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 0.6.dp.toPx(),
        )
        y += stepY
    }
    val stepX = (size.width / 16f).coerceAtLeast(24f)
    var x = stepX * 0.5f
    while (x < size.width) {
        drawLine(
            color = colors.border.copy(alpha = 0.05f),
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 0.5.dp.toPx(),
        )
        x += stepX
    }

    // Two gently breathing diagonal warm window-slat sunbeams
    val drift = size.width * 0.03f * sin(angle)
    val beamAlpha = (0.28f * (0.86f + 0.14f * cos(angle)) * intensity).coerceAtMost(0.38f)
    beamPath.reset()
    beamPath.moveTo(size.width * 0.14f + drift, 0f)
    beamPath.lineTo(size.width * 0.54f + drift, 0f)
    beamPath.lineTo(size.width, size.height * 0.54f)
    beamPath.lineTo(size.width, size.height * 0.86f)
    beamPath.close()
    drawPath(
        path = beamPath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFFAEC).copy(alpha = beamAlpha),
                Color(0xFFF5D5AC).copy(alpha = beamAlpha * 0.58f),
                Color.Transparent,
            ),
            start = Offset(size.width * 0.2f, 0f),
            end = Offset(size.width, size.height * 0.8f),
        ),
    )

    // Soft swaying window-side branch leaf shadows cast on the warm washi paper
    val shadowSway = 2.8f * sin(angle)
    val shadowColor = colors.secondary.copy(alpha = (0.09f * intensity).coerceAtMost(0.14f))
    drawBotanicalLeaf(
        path = leafPath,
        anchor = Offset(size.width * 0.88f, size.height * 0.30f),
        length = size.minDimension * 0.24f,
        width = size.minDimension * 0.085f,
        rotationDeg = -140f + shadowSway,
        color = shadowColor,
    )
    drawBotanicalLeaf(
        path = leafPath,
        anchor = Offset(size.width * 0.94f, size.height * 0.38f),
        length = size.minDimension * 0.19f,
        width = size.minDimension * 0.07f,
        rotationDeg = -165f - shadowSway * 0.8f,
        color = shadowColor,
    )

    // Floating warm golden dust motes
    fireflySeeds.take(10).forEach { seed ->
        val cx = size.width * (seed.x + seed.speedX * sin(angle + seed.phase))
        val cy = size.height * (seed.y + seed.speedY * cos(angle + seed.phase))
        val pulse = 0.45f + 0.55f * (0.5f + 0.5f * sin(angle * 2f + seed.phase))
        drawCircle(
            color = Color(0xFFD99B52).copy(alpha = 0.24f * pulse * intensity),
            radius = (2.6.dp.toPx() * seed.radius).coerceAtLeast(1.5f),
            center = Offset(cx, cy),
        )
    }
}

private fun DrawScope.drawFireflyWoods(
    colors: ThemeColors,
    phase: Float,
    intensity: Float,
    path: Path,
) {
    val angle = phase * TWO_PI
    drawRect(
        brush = Brush.verticalGradient(
            0.0f to Color(0xFF06100D),
            0.52f to colors.background,
            1.0f to Color(0xFF142D25),
        )
    )

    // Peripheral deep-canopy vertical depth washes on left/right edges
    drawRect(
        brush = Brush.horizontalGradient(
            0.0f to Color(0xFF050D0B).copy(alpha = 0.55f),
            0.22f to Color.Transparent,
            0.78f to Color.Transparent,
            1.0f to Color(0xFF050D0B).copy(alpha = 0.55f),
        )
    )

    // Soft forest canopy emerald mist glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                colors.primary.copy(alpha = 0.13f * intensity),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.5f, size.height * 0.78f),
            radius = size.minDimension * 0.82f,
        ),
        radius = size.minDimension * 0.82f,
        center = Offset(size.width * 0.5f, size.height * 0.78f),
    )

    // Layered misty pine ridges along bottom edge
    drawGradientRibbon(
        path = path,
        baseY = size.height * 0.82f,
        amp = size.height * 0.028f,
        freq = 2.4f,
        phaseRad = 0.6f,
        topColor = Color(0xFF10261F).copy(alpha = 0.88f),
        bottomColor = Color(0xFF0A1914).copy(alpha = 0.94f),
    )
    drawGradientRibbon(
        path = path,
        baseY = size.height * 0.90f,
        amp = size.height * 0.020f,
        freq = 3.2f,
        phaseRad = 2.1f,
        topColor = Color(0xFF081511).copy(alpha = 0.94f),
        bottomColor = Color(0xFF050E0B),
    )

    // 16 organically wandering bioluminescent fireflies
    fireflySeeds.forEach { seed ->
        val cx = size.width * (seed.x + seed.speedX * sin(angle + seed.phase))
        val cy = size.height * (seed.y + seed.speedY * cos(angle * 2f + seed.phase))
        val pulse = 0.25f + 0.75f * (0.5f + 0.5f * sin(angle * 2f + seed.phase * 1.7f))
        val glowColor = if (seed.warmTint) colors.secondary else colors.primary
        val haloR = 16.dp.toPx() * seed.radius * (0.85f + 0.3f * pulse)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = (0.38f * pulse * intensity).coerceAtMost(0.54f)),
                    glowColor.copy(alpha = 0.10f * pulse * intensity),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = haloR,
            ),
            radius = haloR,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = glowColor.copy(alpha = (0.90f * pulse).coerceIn(0.22f, 0.96f)),
            radius = 2.2.dp.toPx() * seed.radius,
            center = Offset(cx, cy),
        )
    }
}

private fun DrawScope.drawTidalMoon(
    colors: ThemeColors,
    phase: Float,
    intensity: Float,
    path: Path,
) {
    val angle = phase * TWO_PI
    drawRect(
        brush = Brush.verticalGradient(
            0.0f to Color(0xFF060E1B),
            0.54f to colors.background,
            1.0f to Color(0xFF102744),
        )
    )

    // Luminous moon disc + soft atmospheric halo in upper-right sky
    val moonCenter = Offset(size.width * 0.80f, size.height * 0.16f)
    val moonGlowR = size.minDimension * (0.40f + 0.02f * sin(angle))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                colors.primary.copy(alpha = 0.22f * intensity),
                colors.secondary.copy(alpha = 0.08f * intensity),
                Color.Transparent,
            ),
            center = moonCenter,
            radius = moonGlowR,
        ),
        radius = moonGlowR,
        center = moonCenter,
    )
    drawCircle(
        color = Color(0xFFEFF8FF).copy(alpha = (0.86f * intensity).coerceAtMost(0.94f)),
        radius = size.minDimension * 0.048f,
        center = moonCenter,
    )

    // Gentle twinkling night stars
    starSeeds.forEach { star ->
        val twinkle = 0.35f + 0.65f * (0.5f + 0.5f * sin(angle * 2f + star.phase))
        drawCircle(
            color = Color(0xFFE0F2FE).copy(alpha = 0.56f * twinkle),
            radius = 1.25.dp.toPx() * star.radius,
            center = Offset(size.width * star.x, size.height * star.y),
        )
    }

    // Three rhythmic breathing midnight ocean tidal swells
    drawGradientRibbon(
        path = path,
        baseY = size.height * 0.75f,
        amp = size.height * 0.022f,
        freq = 1.8f,
        phaseRad = angle,
        topColor = colors.primary.copy(alpha = 0.14f * intensity),
        bottomColor = colors.primary.copy(alpha = 0.04f * intensity),
    )
    drawGradientRibbon(
        path = path,
        baseY = size.height * 0.82f,
        amp = size.height * 0.018f,
        freq = 2.4f,
        phaseRad = -angle + 1.4f,
        topColor = colors.secondary.copy(alpha = 0.15f * intensity),
        bottomColor = colors.secondary.copy(alpha = 0.05f * intensity),
    )
    drawGradientRibbon(
        path = path,
        baseY = size.height * 0.89f,
        amp = size.height * 0.015f,
        freq = 1.5f,
        phaseRad = angle * 2f + 2.6f,
        topColor = colors.primary.copy(alpha = 0.19f * intensity),
        bottomColor = Color(0xFF0A1D35).copy(alpha = 0.85f),
    )

    // Shimmering horizontal moon-path reflection bars dancing on the midnight swells
    for (i in 0 until 6) {
        val ratio = i / 5f
        val barY = size.height * (0.78f + ratio * 0.16f)
        val barWidth = size.width * (0.18f - ratio * 0.08f) * (0.85f + 0.15f * sin(angle * 2f + i))
        val barX = size.width * 0.76f - barWidth / 2f + size.width * 0.015f * cos(angle + i * 1.3f)
        val shimmer = 0.35f + 0.65f * (0.5f + 0.5f * sin(angle * 2f + i * 1.1f))
        drawRoundRect(
            color = Color(0xFFE0F2FE).copy(alpha = 0.24f * shimmer * intensity),
            topLeft = Offset(barX, barY),
            size = Size(barWidth, 2.2.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
        )
    }
}

private fun DrawScope.drawCozyHearth(
    colors: ThemeColors,
    phase: Float,
    intensity: Float,
    path: Path,
) {
    val angle = phase * TWO_PI
    drawRect(
        brush = Brush.verticalGradient(
            0.0f to Color(0xFF100C0A),
            0.52f to colors.background,
            1.0f to Color(0xFF261811),
        )
    )

    // Warm low-blue-light hearth radiance pulsing softly from below
    val pulse = 0.90f + 0.10f * sin(angle * 2f)
    val hearthCenter = Offset(size.width * 0.5f, size.height * 0.96f)
    val hearthR = size.minDimension * 0.96f * pulse
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFF59E0B).copy(alpha = (0.28f * intensity).coerceAtMost(0.36f)),
                Color(0xFFEA580C).copy(alpha = 0.13f * intensity),
                Color.Transparent,
            ),
            center = hearthCenter,
            radius = hearthR,
        ),
        radius = hearthR,
        center = hearthCenter,
    )

    // Layered warm hearth-light undulations at bottom edge
    drawGradientRibbon(
        path = path,
        baseY = size.height * 0.86f,
        amp = size.height * 0.018f,
        freq = 1.6f,
        phaseRad = angle,
        topColor = Color(0xFFF59E0B).copy(alpha = 0.11f * intensity),
        bottomColor = Color.Transparent,
    )

    // Slow-rising warm ember bokeh sparks
    emberSeeds.forEach { seed ->
        val progress = (phase + seed.phase) % 1f
        val cy = size.height * (0.98f - progress * seed.speedY)
        val cx = size.width * (seed.x + seed.speedX * sin(progress * TWO_PI + seed.phase * 6f))
        val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
        val sparkColor = if (seed.warmTint) colors.primary else colors.secondary
        val haloR = 12.dp.toPx() * seed.radius
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    sparkColor.copy(alpha = 0.32f * fade * intensity),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = haloR,
            ),
            radius = haloR,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = sparkColor.copy(alpha = 0.78f * fade),
            radius = 1.9.dp.toPx() * seed.radius,
            center = Offset(cx, cy),
        )
    }
}

private fun DrawScope.drawBotanicalLeaf(
    path: Path,
    anchor: Offset,
    length: Float,
    width: Float,
    rotationDeg: Float,
    color: Color,
) {
    rotate(degrees = rotationDeg, pivot = anchor) {
        path.reset()
        path.moveTo(anchor.x, anchor.y)
        path.quadraticTo(
            anchor.x + length * 0.5f,
            anchor.y - width,
            anchor.x + length,
            anchor.y,
        )
        path.quadraticTo(
            anchor.x + length * 0.5f,
            anchor.y + width,
            anchor.x,
            anchor.y,
        )
        path.close()
        drawPath(path = path, color = color)
        drawLine(
            color = color.copy(alpha = (color.alpha * 1.45f).coerceAtMost(0.35f)),
            start = anchor,
            end = Offset(anchor.x + length * 0.88f, anchor.y),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawGradientRibbon(
    path: Path,
    baseY: Float,
    amp: Float,
    freq: Float,
    phaseRad: Float,
    topColor: Color,
    bottomColor: Color,
) {
    path.reset()
    val steps = 32
    val dx = size.width / steps
    path.moveTo(0f, size.height)
    for (i in 0..steps) {
        val x = i * dx
        val ratio = i.toFloat() / steps
        val y = baseY + amp * sin(ratio * freq * TWO_PI + phaseRad)
        path.lineTo(x, y)
    }
    path.lineTo(size.width, size.height)
    path.close()
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(topColor, bottomColor),
            startY = baseY - amp,
            endY = size.height,
        ),
    )
}

private fun DrawScope.drawCloudRibbon(
    path: Path,
    baseY: Float,
    amp: Float,
    freq: Float,
    phaseRad: Float,
    color: Color,
) {
    path.reset()
    val steps = 32
    val dx = size.width / steps
    path.moveTo(0f, size.height)
    for (i in 0..steps) {
        val x = i * dx
        val ratio = i.toFloat() / steps
        val y = baseY + amp * sin(ratio * freq * TWO_PI + phaseRad)
        path.lineTo(x, y)
    }
    path.lineTo(size.width, size.height)
    path.close()
    drawPath(path = path, color = color)
}
