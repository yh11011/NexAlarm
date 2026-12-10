package com.nexalarm.app.ui.components

import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.nexalarm.app.ui.theme.RingingMediaSpec
import com.nexalarm.app.ui.theme.RingingSkinSpec
import com.nexalarm.app.ui.theme.ThemeAssetImage
import java.io.File

/**
 * Renders the active ThemePack's Ringing Screen centerpiece media:
 * - Lottie JSON animation (raw resources, assets JSON, or external file path)
 * - Animated GIF / WebP via Coil GIF/ImageDecoder
 * - Bespoke ringing illustration with gentle breathing motion
 *
 * Automatically respects Android's reduced-motion accessibility setting (`ANIMATOR_DURATION_SCALE`).
 */
@Composable
fun RingingMediaPlayer(
    ringingSpec: RingingSkinSpec,
    modifier: Modifier = Modifier,
) {
    val media = ringingSpec.centerMedia
    if (media is RingingMediaSpec.None) return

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

    Box(
        modifier = modifier.size(ringingSpec.centerMediaSizeDp.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (media) {
            is RingingMediaSpec.LottieAnimation -> {
                val spec = remember(media) {
                    when {
                        media.rawResId != null -> LottieCompositionSpec.RawRes(media.rawResId)
                        !media.assetName.isNullOrBlank() -> LottieCompositionSpec.Asset(media.assetName)
                        !media.filePath.isNullOrBlank() -> LottieCompositionSpec.File(media.filePath)
                        else -> null
                    }
                }
                if (spec != null) {
                    val composition by rememberLottieComposition(spec)
                    if (animationsEnabled) {
                        val progress by animateLottieCompositionAsState(
                            composition = composition,
                            iterations = LottieConstants.IterateForever,
                            speed = media.speed,
                        )
                        LottieAnimation(
                            composition = composition,
                            progress = { progress },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        LottieAnimation(
                            composition = composition,
                            progress = { 0.5f },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            is RingingMediaSpec.AnimatedImage -> {
                val imageLoader = remember(context) {
                    ImageLoader.Builder(context)
                        .components {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                add(ImageDecoderDecoder.Factory())
                            } else {
                                add(GifDecoder.Factory())
                            }
                        }
                        .build()
                }
                val data: Any? = media.drawableResId ?: media.filePath?.let(::File)
                if (data != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(data)
                            .build(),
                        imageLoader = imageLoader,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            is RingingMediaSpec.Illustration -> {
                val motionScale = if (media.enableGentleMotion && animationsEnabled) {
                    val transition = rememberInfiniteTransition(label = "ringingIllustrationBreath")
                    val scale by transition.animateFloat(
                        initialValue = 0.96f,
                        targetValue = 1.05f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse,
                        ),
                        label = "scale",
                    )
                    scale
                } else {
                    1f
                }
                ThemeAssetImage(
                    source = media.image,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = motionScale
                            scaleY = motionScale
                        },
                )
            }

            RingingMediaSpec.None -> Unit
        }
    }
}
