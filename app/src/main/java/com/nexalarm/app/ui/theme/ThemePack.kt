package com.nexalarm.app.ui.theme

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import java.io.File

/**
 * Unified image/icon asset descriptor supporting:
 * - Built-in Android drawable resources (`R.drawable.*`)
 * - Compose Material `ImageVector`s
 * - External downloaded theme pack files (`<filesDir>/theme_packs/<id>/...`)
 * - Bundled `assets/` paths
 */
sealed interface ThemeImageSource {
    data class DrawableResource(@param:DrawableRes val resId: Int) : ThemeImageSource
    data class Vector(val imageVector: ImageVector) : ThemeImageSource
    data class LocalFile(val filePath: String) : ThemeImageSource
    data class AssetPath(val assetPath: String) : ThemeImageSource
}

/**
 * 1. Main Screen Background specification: full-bleed artwork + multi-stop semi-transparent scrim
 * protecting clock digits and text contrast on busy illustrations or photographs.
 */
enum class BackgroundAmbientOverlay {
    NONE,
    DRIFTING_MIST,
    GOLD_LEAF_SHIMMER,
}

data class BackgroundSkinSpec(
    val mainImage: ThemeImageSource? = null,
    val heroImage: ThemeImageSource? = null,
    val livingScene: LivingSceneType = LivingSceneType.NONE,
    val scrimColor: Color? = null,
    val topScrimAlpha: Float = 0f,
    val midScrimAlpha: Float = 0f,
    val bottomScrimAlpha: Float = 0f,
    val bottomBarAlpha: Float = 1f,
    val timeTextShadowAlpha: Float = 0f,
    val isPanoramicScroll: Boolean = false,
    val parallaxFactor: Float = 0.72f,
    val ambientOverlay: BackgroundAmbientOverlay = BackgroundAmbientOverlay.NONE,
) {
    val hasImage: Boolean get() = mainImage != null
    val isLiving: Boolean get() = livingScene != LivingSceneType.NONE
    val hasAtmosphericBackdrop: Boolean get() = hasImage || isLiving
}

/**
 * Single icon asset inside a ThemePack.
 * Set [preserveOriginalColors] = true for multi-tone LINE-style illustrated icons
 * (e.g. pink cat paw pads, Shiba face, warm brass arch dial) so tint does not flatten them.
 */
data class ThemeIconAsset(
    val source: ThemeImageSource,
    val preserveOriginalColors: Boolean = false,
)

data class NavTabIconPair(
    val selected: ThemeIconAsset,
    val unselected: ThemeIconAsset,
)

enum class FabContainerStyle {
    ROUNDED_SQUARE,
    CIRCLE,
    PAW_BADGE,
    CHAMFERED_ARCH,
    INK_SEAL,
}

/**
 * 2. Custom Icons specification: Bottom navigation bar (4 tabs), FAB, Delete, Settings, Menu,
 * Theme Palette, and Ringing Snooze icons.
 */
data class CustomIconPackSpec(
    val navAlarm: NavTabIconPair,
    val navFolders: NavTabIconPair,
    val navStopwatch: NavTabIconPair,
    val navTimer: NavTabIconPair,
    val navCalendar: NavTabIconPair = NavTabIconPair(
        selected = ThemeIconAsset(ThemeImageSource.Vector(Icons.Filled.CalendarMonth)),
        unselected = ThemeIconAsset(ThemeImageSource.Vector(Icons.Outlined.CalendarMonth)),
    ),
    val fabAdd: ThemeIconAsset,
    val fabBackgroundImage: ThemeImageSource? = null,
    val fabStyle: FabContainerStyle = FabContainerStyle.ROUNDED_SQUARE,
    val delete: ThemeIconAsset,
    val settings: ThemeIconAsset,
    val menu: ThemeIconAsset,
    val themePalette: ThemeIconAsset,
    val snooze: ThemeIconAsset,
) {
    companion object {
        fun defaultMaterialIcons(): CustomIconPackSpec = CustomIconPackSpec(
            navAlarm = NavTabIconPair(
                selected = ThemeIconAsset(ThemeImageSource.Vector(Icons.Filled.Alarm)),
                unselected = ThemeIconAsset(ThemeImageSource.Vector(Icons.Outlined.Alarm)),
            ),
            navFolders = NavTabIconPair(
                selected = ThemeIconAsset(ThemeImageSource.Vector(Icons.Filled.Folder)),
                unselected = ThemeIconAsset(ThemeImageSource.Vector(Icons.Outlined.Folder)),
            ),
            navStopwatch = NavTabIconPair(
                selected = ThemeIconAsset(ThemeImageSource.Vector(Icons.Filled.Timer)),
                unselected = ThemeIconAsset(ThemeImageSource.Vector(Icons.Outlined.Timer)),
            ),
            navTimer = NavTabIconPair(
                selected = ThemeIconAsset(ThemeImageSource.Vector(Icons.Filled.HourglassBottom)),
                unselected = ThemeIconAsset(ThemeImageSource.Vector(Icons.Outlined.HourglassEmpty)),
            ),
            fabAdd = ThemeIconAsset(ThemeImageSource.Vector(Icons.Default.Add)),
            fabStyle = FabContainerStyle.ROUNDED_SQUARE,
            delete = ThemeIconAsset(ThemeImageSource.Vector(Icons.Default.DeleteOutline)),
            settings = ThemeIconAsset(ThemeImageSource.Vector(Icons.Default.Settings)),
            menu = ThemeIconAsset(ThemeImageSource.Vector(Icons.Default.Menu)),
            themePalette = ThemeIconAsset(ThemeImageSource.Vector(Icons.Outlined.Palette)),
            snooze = ThemeIconAsset(ThemeImageSource.Vector(Icons.Default.Snooze)),
        )
    }
}

/**
 * 3. Alarm Card & Switch specification: decorative borders, subtle corner watermark/texture,
 * and custom illustrated Switch track/thumb artwork.
 */
enum class CardBorderDecoration {
    GLASS_HAIRLINE,
    SOFT_CREAM_DOUBLE,
    STITCHED_WARM,
    ARCHITECTURAL_FRAME,
    INK_SCROLL_FRAME,
    INK_GOLD_FRAME,
    INK_GALLERY_RULE,
}

data class CardSkinSpec(
    val cardAlpha: Float = 1f,
    val surfaceAlpha: Float = 1f,
    val cornerRadiusDp: Float = 20f,
    val backgroundTexture: ThemeImageSource? = null,
    val backgroundTextureAlpha: Float = 0.12f,
    val cornerOrnament: ThemeImageSource? = null,
    val cornerOrnamentAlpha: Float = 0.22f,
    val cornerOrnamentWidthDp: Float = 84f,
    val cornerOrnamentHeightDp: Float = 64f,
    val borderDecoration: CardBorderDecoration = CardBorderDecoration.GLASS_HAIRLINE,
)

data class SwitchSkinSpec(
    val trackWidthDp: Float = 56f,
    val trackHeightDp: Float = 32f,
    val thumbSizeOnDp: Float = 26f,
    val thumbSizeOffDp: Float = 24f,
    val trackOnImage: ThemeImageSource? = null,
    val trackOffImage: ThemeImageSource? = null,
    val thumbOnImage: ThemeImageSource? = null,
    val thumbOffImage: ThemeImageSource? = null,
) {
    val hasCustomArtwork: Boolean
        get() = trackOnImage != null || trackOffImage != null || thumbOnImage != null || thumbOffImage != null
}

data class CardAndSwitchSkinSpec(
    val card: CardSkinSpec = CardSkinSpec(),
    val switchSkin: SwitchSkinSpec = SwitchSkinSpec(),
)

/**
 * 4. Ringing Screen media specification: supports static/animated Illustration,
 * Lottie JSON animations (raw resource, asset, or local file), and Animated GIF / WebP.
 */
sealed interface RingingMediaSpec {
    data object None : RingingMediaSpec

    data class Illustration(
        val image: ThemeImageSource,
        val enableGentleMotion: Boolean = true,
    ) : RingingMediaSpec

    data class LottieAnimation(
        @param:RawRes val rawResId: Int? = null,
        val assetName: String? = null,
        val filePath: String? = null,
        val speed: Float = 1.0f,
    ) : RingingMediaSpec

    data class AnimatedImage(
        @param:DrawableRes val drawableResId: Int? = null,
        val filePath: String? = null,
    ) : RingingMediaSpec
}

data class RingingSkinSpec(
    val backdropImage: ThemeImageSource? = null,
    val centerMedia: RingingMediaSpec = RingingMediaSpec.None,
    val centerMediaSizeDp: Float = 200f,
    val scrimAlpha: Float = 0.62f,
)

/**
 * 5. Coordinated Typography specification pairing each ThemePack's mood with a bespoke font.
 */
enum class ThemeFontPreset(val id: String, val labelZh: String, val labelEn: String) {
    SYSTEM_CLEAN("system_clean", "現代無襯線", "Modern Sans"),
    ROUNDED_CUTE("rounded_cute", "圓潤療癒體", "Soft Rounded"),
    PLAYFUL_BOUNCE("playful_bounce", "元氣手繪圓體", "Playful Rounded"),
    EDITORIAL_ARCH("editorial_arch", "建築人文襯線", "Editorial Serif"),
}

data class ThemeTypographySpec(
    val preset: ThemeFontPreset = ThemeFontPreset.SYSTEM_CLEAN,
    val displayFontFamily: FontFamily = FontFamily.SansSerif,
    val bodyFontFamily: FontFamily = FontFamily.SansSerif,
    val clockLetterSpacingSp: Float = -0.8f,
    val useTabularFigures: Boolean = true,
    val clockWeightActive: FontWeight = FontWeight.SemiBold,
) {
    fun toMaterialTypography(): Typography {
        val tnum = if (useTabularFigures) "lnum, tnum" else "lnum"
        return Typography(
            displayLarge = TextStyle(
                fontFamily = displayFontFamily,
                fontWeight = clockWeightActive,
                fontSize = 56.sp,
                lineHeight = 62.sp,
                letterSpacing = (-1).sp,
                fontFeatureSettings = tnum,
            ),
            headlineLarge = TextStyle(
                fontFamily = displayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 30.sp,
                lineHeight = 38.sp,
                letterSpacing = (-0.5).sp,
            ),
            headlineMedium = TextStyle(
                fontFamily = displayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                letterSpacing = (-0.2).sp,
            ),
            titleLarge = TextStyle(
                fontFamily = displayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                letterSpacing = 0.sp,
            ),
            titleMedium = TextStyle(
                fontFamily = bodyFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                letterSpacing = 0.sp,
            ),
            bodyLarge = TextStyle(
                fontFamily = bodyFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.sp,
            ),
            bodyMedium = TextStyle(
                fontFamily = bodyFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.sp,
            ),
            bodySmall = TextStyle(
                fontFamily = bodyFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.1.sp,
            ),
            labelLarge = TextStyle(
                fontFamily = bodyFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
            ),
            labelSmall = TextStyle(
                fontFamily = bodyFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.sp,
            ),
        )
    }
}

/**
 * Complete LINE-style Theme Pack (主題資源包) encapsulating all 5 replaceable visual layers.
 */
data class ThemePack(
    val id: String,
    val version: Int = 1,
    val displayNameZh: String,
    val displayNameEn: String,
    val descriptionZh: String,
    val descriptionEn: String,
    val badgeZh: String = "",
    val badgeEn: String = "",
    val isFullSkinPack: Boolean = false,
    val background: BackgroundSkinSpec,
    val icons: CustomIconPackSpec,
    val cardAndSwitch: CardAndSwitchSkinSpec,
    val ringing: RingingSkinSpec,
    val colors: ThemeColors,
    val typography: ThemeTypographySpec = ThemeTypographySpec(),
)

/** Active ThemePack provided at the root of NexAlarmTheme for zero-prop-drilling skin access. */
val LocalThemePack = compositionLocalOf<ThemePack> { ThemePackRegistry.defaultPack }

/**
 * Renders any [ThemeImageSource] (built-in DrawableRes, Compose Vector, LocalFile, or AssetPath).
 */
@Composable
fun ThemeAssetImage(
    source: ThemeImageSource,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
) {
    when (source) {
        is ThemeImageSource.DrawableResource -> Image(
            painter = painterResource(id = source.resId),
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            alpha = alpha,
            colorFilter = colorFilter,
            modifier = modifier,
        )

        is ThemeImageSource.Vector -> Image(
            imageVector = source.imageVector,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            alpha = alpha,
            colorFilter = colorFilter,
            modifier = modifier,
        )

        is ThemeImageSource.LocalFile -> {
            val context = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(File(source.filePath))
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                alignment = alignment,
                alpha = alpha,
                colorFilter = colorFilter,
                modifier = modifier,
            )
        }

        is ThemeImageSource.AssetPath -> {
            val context = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data("file:///android_asset/${source.assetPath.trimStart('/')}")
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                alignment = alignment,
                alpha = alpha,
                colorFilter = colorFilter,
                modifier = modifier,
            )
        }
    }
}

/**
 * Renders a [ThemeIconAsset] with automatic tint handling:
 * - Monochrome/outline icons receive [tint].
 * - Multi-tone illustrated icons ([ThemeIconAsset.preserveOriginalColors] == true) render in full color.
 */
@Composable
fun ThemeAssetIcon(
    asset: ThemeIconAsset,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    val effectiveTint = if (asset.preserveOriginalColors) Color.Unspecified else tint
    when (val src = asset.source) {
        is ThemeImageSource.Vector -> Icon(
            imageVector = src.imageVector,
            contentDescription = contentDescription,
            tint = effectiveTint,
            modifier = modifier,
        )

        is ThemeImageSource.DrawableResource -> Icon(
            painter = painterResource(id = src.resId),
            contentDescription = contentDescription,
            tint = effectiveTint,
            modifier = modifier,
        )

        is ThemeImageSource.LocalFile,
        is ThemeImageSource.AssetPath -> ThemeAssetImage(
            source = src,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            colorFilter = if (effectiveTint != Color.Unspecified) ColorFilter.tint(effectiveTint) else null,
            modifier = modifier,
        )
    }
}
