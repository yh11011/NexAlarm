package com.nexalarm.app.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Serializable JSON manifest schema for external / downloadable LINE-style Theme Packs.
 *
 * Expected directory structure for an external pack:
 * ```
 * <filesDir>/theme_packs/<pack_id>/
 * ├── manifest.json
 * ├── background.webp
 * ├── ringing_backdrop.webp
 * ├── ringing_anim.json          (or ringing_anim.gif)
 * ├── font_display.ttf           (optional)
 * ├── icons/
 * │   ├── nav_alarm_on.png / nav_alarm_off.png
 * │   ├── fab_add.png
 * │   └── ...
 * └── switch/
 *     ├── track_on.png / track_off.png
 *     └── thumb_on.png / thumb_off.png
 * ```
 */
@Serializable
data class ThemePackManifest(
    val id: String,
    val version: Int = 1,
    val displayNameZh: String,
    val displayNameEn: String,
    val descriptionZh: String = "",
    val descriptionEn: String = "",
    val badgeZh: String = "自訂主題包",
    val badgeEn: String = "Custom Pack",
    val isDark: Boolean = false,
    val colors: ManifestColors,
    val background: ManifestBackground = ManifestBackground(),
    val icons: ManifestIcons = ManifestIcons(),
    val card: ManifestCard = ManifestCard(),
    val switchSkin: ManifestSwitch = ManifestSwitch(),
    val ringing: ManifestRinging = ManifestRinging(),
    val typography: ManifestTypography = ManifestTypography(),
)

@Serializable
data class ManifestColors(
    val background: String,
    val surface: String,
    val card: String,
    val border: String,
    val primary: String,
    val onPrimary: String,
    val primaryVariant: String,
    val secondary: String,
    val textPrimary: String,
    val textSecondary: String,
    val textTertiary: String,
    val danger: String,
    val toggleOff: String,
)

@Serializable
data class ManifestBackground(
    val mainImage: String? = null,
    val heroImage: String? = null,
    val scrimColor: String? = null,
    val topScrimAlpha: Float = 0.34f,
    val midScrimAlpha: Float = 0.22f,
    val bottomScrimAlpha: Float = 0.14f,
    val bottomBarAlpha: Float = 0.92f,
    val timeTextShadowAlpha: Float = 0.35f,
)

@Serializable
data class ManifestIcons(
    val preserveOriginalColors: Boolean = true,
    val navAlarmSelected: String? = null,
    val navAlarmUnselected: String? = null,
    val navFoldersSelected: String? = null,
    val navFoldersUnselected: String? = null,
    val navStopwatchSelected: String? = null,
    val navStopwatchUnselected: String? = null,
    val navTimerSelected: String? = null,
    val navTimerUnselected: String? = null,
    val fabAdd: String? = null,
    val fabStyle: String = "ROUNDED_SQUARE",
    val delete: String? = null,
    val settings: String? = null,
    val menu: String? = null,
    val themePalette: String? = null,
    val snooze: String? = null,
)

@Serializable
data class ManifestCard(
    val cardAlpha: Float = 0.90f,
    val surfaceAlpha: Float = 0.86f,
    val cornerRadiusDp: Float = 20f,
    val backgroundTexture: String? = null,
    val backgroundTextureAlpha: Float = 0.12f,
    val cornerOrnament: String? = null,
    val cornerOrnamentAlpha: Float = 0.22f,
    val borderDecoration: String = "GLASS_HAIRLINE",
)

@Serializable
data class ManifestSwitch(
    val trackOn: String? = null,
    val trackOff: String? = null,
    val thumbOn: String? = null,
    val thumbOff: String? = null,
)

@Serializable
data class ManifestRinging(
    val backdropImage: String? = null,
    val lottieFile: String? = null,
    val animatedImageFile: String? = null,
    val illustrationFile: String? = null,
    val scrimAlpha: Float = 0.62f,
    val centerMediaSizeDp: Float = 200f,
)

@Serializable
data class ManifestTypography(
    val preset: String = "SYSTEM_CLEAN",
    val displayFontFile: String? = null,
    val bodyFontFile: String? = null,
    val clockLetterSpacingSp: Float = -0.8f,
)

/**
 * Parses JSON manifests and resolves relative file assets inside an unpacked ThemePack folder.
 */
object ThemePackLoader {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun parseManifest(rawJson: String): ThemePackManifest =
        json.decodeFromString(ThemePackManifest.serializer(), rawJson)

    fun encodeManifest(manifest: ThemePackManifest): String =
        json.encodeToString(ThemePackManifest.serializer(), manifest)

    fun loadInstalledExternalPacks(context: Context): List<ThemePack> {
        val rootDir = File(context.filesDir, "theme_packs")
        if (!rootDir.isDirectory) return emptyList()
        return rootDir.listFiles()
            ?.filter { it.isDirectory }
            ?.mapNotNull { packDir ->
                val manifestFile = File(packDir, "manifest.json")
                if (!manifestFile.isFile) return@mapNotNull null
                runCatching {
                    val manifest = parseManifest(manifestFile.readText(Charsets.UTF_8))
                    toThemePack(manifest, packDir)
                }.getOrNull()
            }
            .orEmpty()
    }

    fun toThemePack(manifest: ThemePackManifest, packDir: File): ThemePack {
        val defaults = CustomIconPackSpec.defaultMaterialIcons()

        fun resolveFile(relativePath: String?): ThemeImageSource.LocalFile? {
            if (relativePath.isNullOrBlank()) return null
            val candidate = File(packDir, relativePath)
            // Guard against path traversal outside packDir
            val canonicalRoot = runCatching { packDir.canonicalPath }.getOrDefault(packDir.absolutePath)
            val canonicalFile = runCatching { candidate.canonicalPath }.getOrDefault(candidate.absolutePath)
            if (!canonicalFile.startsWith(canonicalRoot)) return null
            return ThemeImageSource.LocalFile(canonicalFile)
        }

        fun iconOrDefault(relativePath: String?, fallback: ThemeIconAsset): ThemeIconAsset =
            resolveFile(relativePath)?.let {
                ThemeIconAsset(it, preserveOriginalColors = manifest.icons.preserveOriginalColors)
            } ?: fallback

        val themeColors = ThemeColors(
            background = parseHexColor(manifest.colors.background),
            surface = parseHexColor(manifest.colors.surface),
            card = parseHexColor(manifest.colors.card),
            border = parseHexColor(manifest.colors.border),
            primary = parseHexColor(manifest.colors.primary),
            onPrimary = parseHexColor(manifest.colors.onPrimary),
            primaryVariant = parseHexColor(manifest.colors.primaryVariant),
            secondary = parseHexColor(manifest.colors.secondary),
            textPrimary = parseHexColor(manifest.colors.textPrimary),
            textSecondary = parseHexColor(manifest.colors.textSecondary),
            textTertiary = parseHexColor(manifest.colors.textTertiary),
            danger = parseHexColor(manifest.colors.danger),
            toggleOff = parseHexColor(manifest.colors.toggleOff),
            isDark = manifest.isDark,
        )

        val fabStyle = runCatching { FabContainerStyle.valueOf(manifest.icons.fabStyle) }
            .getOrDefault(FabContainerStyle.ROUNDED_SQUARE)

        val borderDecoration = runCatching { CardBorderDecoration.valueOf(manifest.card.borderDecoration) }
            .getOrDefault(CardBorderDecoration.GLASS_HAIRLINE)

        val fontPreset = ThemeFontPreset.entries.firstOrNull {
            it.name.equals(manifest.typography.preset, ignoreCase = true) ||
                it.id.equals(manifest.typography.preset, ignoreCase = true)
        } ?: ThemeFontPreset.SYSTEM_CLEAN

        val displayFont = loadLocalFontFamily(packDir, manifest.typography.displayFontFile)
            ?: ThemePackRegistry.fontFamilyForPreset(fontPreset)
        val bodyFont = loadLocalFontFamily(packDir, manifest.typography.bodyFontFile)
            ?: displayFont

        val ringingMedia: RingingMediaSpec = when {
            !manifest.ringing.lottieFile.isNullOrBlank() -> resolveFile(manifest.ringing.lottieFile)?.let {
                RingingMediaSpec.LottieAnimation(filePath = it.filePath)
            } ?: RingingMediaSpec.None

            !manifest.ringing.animatedImageFile.isNullOrBlank() -> resolveFile(manifest.ringing.animatedImageFile)?.let {
                RingingMediaSpec.AnimatedImage(filePath = it.filePath)
            } ?: RingingMediaSpec.None

            !manifest.ringing.illustrationFile.isNullOrBlank() -> resolveFile(manifest.ringing.illustrationFile)?.let {
                RingingMediaSpec.Illustration(image = it)
            } ?: RingingMediaSpec.None

            else -> RingingMediaSpec.None
        }

        return ThemePack(
            id = manifest.id,
            version = manifest.version,
            displayNameZh = manifest.displayNameZh,
            displayNameEn = manifest.displayNameEn,
            descriptionZh = manifest.descriptionZh,
            descriptionEn = manifest.descriptionEn,
            badgeZh = manifest.badgeZh,
            badgeEn = manifest.badgeEn,
            isFullSkinPack = true,
            background = BackgroundSkinSpec(
                mainImage = resolveFile(manifest.background.mainImage),
                heroImage = resolveFile(manifest.background.heroImage),
                scrimColor = manifest.background.scrimColor?.let(::parseHexColor),
                topScrimAlpha = manifest.background.topScrimAlpha,
                midScrimAlpha = manifest.background.midScrimAlpha,
                bottomScrimAlpha = manifest.background.bottomScrimAlpha,
                bottomBarAlpha = manifest.background.bottomBarAlpha,
                timeTextShadowAlpha = manifest.background.timeTextShadowAlpha,
            ),
            icons = CustomIconPackSpec(
                navAlarm = NavTabIconPair(
                    selected = iconOrDefault(manifest.icons.navAlarmSelected, defaults.navAlarm.selected),
                    unselected = iconOrDefault(manifest.icons.navAlarmUnselected, defaults.navAlarm.unselected),
                ),
                navFolders = NavTabIconPair(
                    selected = iconOrDefault(manifest.icons.navFoldersSelected, defaults.navFolders.selected),
                    unselected = iconOrDefault(manifest.icons.navFoldersUnselected, defaults.navFolders.unselected),
                ),
                navStopwatch = NavTabIconPair(
                    selected = iconOrDefault(manifest.icons.navStopwatchSelected, defaults.navStopwatch.selected),
                    unselected = iconOrDefault(manifest.icons.navStopwatchUnselected, defaults.navStopwatch.unselected),
                ),
                navTimer = NavTabIconPair(
                    selected = iconOrDefault(manifest.icons.navTimerSelected, defaults.navTimer.selected),
                    unselected = iconOrDefault(manifest.icons.navTimerUnselected, defaults.navTimer.unselected),
                ),
                fabAdd = iconOrDefault(manifest.icons.fabAdd, defaults.fabAdd),
                fabStyle = fabStyle,
                delete = iconOrDefault(manifest.icons.delete, defaults.delete),
                settings = iconOrDefault(manifest.icons.settings, defaults.settings),
                menu = iconOrDefault(manifest.icons.menu, defaults.menu),
                themePalette = iconOrDefault(manifest.icons.themePalette, defaults.themePalette),
                snooze = iconOrDefault(manifest.icons.snooze, defaults.snooze),
            ),
            cardAndSwitch = CardAndSwitchSkinSpec(
                card = CardSkinSpec(
                    cardAlpha = manifest.card.cardAlpha,
                    surfaceAlpha = manifest.card.surfaceAlpha,
                    cornerRadiusDp = manifest.card.cornerRadiusDp,
                    backgroundTexture = resolveFile(manifest.card.backgroundTexture),
                    backgroundTextureAlpha = manifest.card.backgroundTextureAlpha,
                    cornerOrnament = resolveFile(manifest.card.cornerOrnament),
                    cornerOrnamentAlpha = manifest.card.cornerOrnamentAlpha,
                    borderDecoration = borderDecoration,
                ),
                switchSkin = SwitchSkinSpec(
                    trackOnImage = resolveFile(manifest.switchSkin.trackOn),
                    trackOffImage = resolveFile(manifest.switchSkin.trackOff),
                    thumbOnImage = resolveFile(manifest.switchSkin.thumbOn),
                    thumbOffImage = resolveFile(manifest.switchSkin.thumbOff),
                ),
            ),
            ringing = RingingSkinSpec(
                backdropImage = resolveFile(manifest.ringing.backdropImage)
                    ?: resolveFile(manifest.background.heroImage),
                centerMedia = ringingMedia,
                centerMediaSizeDp = manifest.ringing.centerMediaSizeDp,
                scrimAlpha = manifest.ringing.scrimAlpha,
            ),
            colors = themeColors,
            typography = ThemeTypographySpec(
                preset = fontPreset,
                displayFontFamily = displayFont,
                bodyFontFamily = bodyFont,
                clockLetterSpacingSp = manifest.typography.clockLetterSpacingSp,
            ),
        )
    }

    private fun loadLocalFontFamily(packDir: File, relativePath: String?): FontFamily? {
        if (relativePath.isNullOrBlank()) return null
        val file = File(packDir, relativePath)
        if (!file.isFile) return null
        return runCatching { FontFamily(Typeface.createFromFile(file)) }.getOrNull()
    }

    internal fun parseHexColor(hex: String): Color {
        val cleaned = hex.trim().removePrefix("#")
        val value = cleaned.toLong(16)
        return when (cleaned.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> error("Invalid hex color: $hex")
        }
    }
}
