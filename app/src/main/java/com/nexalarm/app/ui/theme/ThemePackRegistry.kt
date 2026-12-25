package com.nexalarm.app.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.nexalarm.app.R

/**
 * Central registry of built-in LINE-style Theme Packs (主題資源包) and dynamically loaded
 * external packs. Resolves any theme ID or [AppTheme] into a complete [ThemePack].
 */
object ThemePackRegistry {
    private val externalPacks = mutableMapOf<String, ThemePack>()

    private val roundedCuteFont: FontFamily by lazy {
        FontFamily(
            Font(R.font.quicksand_medium, FontWeight.Normal),
            Font(R.font.quicksand_medium, FontWeight.Medium),
            Font(R.font.quicksand_bold, FontWeight.SemiBold),
            Font(R.font.quicksand_bold, FontWeight.Bold),
        )
    }

    private val playfulBounceFont: FontFamily by lazy {
        FontFamily(
            Font(R.font.fredoka_medium, FontWeight.Normal),
            Font(R.font.fredoka_medium, FontWeight.Medium),
            Font(R.font.fredoka_semibold, FontWeight.SemiBold),
            Font(R.font.fredoka_semibold, FontWeight.Bold),
        )
    }

    private val editorialArchFont: FontFamily by lazy {
        FontFamily(
            Font(R.font.lora_regular, FontWeight.Normal),
            Font(R.font.lora_regular, FontWeight.Medium),
            Font(R.font.lora_semibold, FontWeight.SemiBold),
            Font(R.font.lora_semibold, FontWeight.Bold),
        )
    }

    fun fontFamilyForPreset(preset: ThemeFontPreset): FontFamily = when (preset) {
        ThemeFontPreset.SYSTEM_CLEAN -> FontFamily.SansSerif
        ThemeFontPreset.ROUNDED_CUTE -> roundedCuteFont
        ThemeFontPreset.PLAYFUL_BOUNCE -> playfulBounceFont
        ThemeFontPreset.EDITORIAL_ARCH -> editorialArchFont
    }

    /** Flagship Pack 1: 貓咪主題 — 橘貓肉球日記 (Mochi Cat Diary) */
    val catPawPack: ThemePack by lazy {
        ThemePack(
            id = AppTheme.PACK_CAT_PAW.id,
            displayNameZh = AppTheme.PACK_CAT_PAW.displayNameZh,
            displayNameEn = AppTheme.PACK_CAT_PAW.displayNameEn,
            descriptionZh = "貓掌圖示、貓臉開關、響鈴搖掌動畫與圓潤字體",
            descriptionEn = "Cat-paw icons, cat-face switch, waving Lottie & rounded font",
            badgeZh = "貓咪全套造型",
            badgeEn = "Cat Skin Pack",
            isFullSkinPack = true,
            background = BackgroundSkinSpec(
                mainImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_cat_bg),
                heroImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_cat_ringing),
                topScrimAlpha = 0.30f,
                midScrimAlpha = 0.18f,
                bottomScrimAlpha = 0.12f,
                bottomBarAlpha = 0.94f,
                timeTextShadowAlpha = 0.20f,
            ),
            icons = CustomIconPackSpec(
                navAlarm = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_alarm_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_alarm_outline)),
                ),
                navFolders = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_folder_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_folder_outline)),
                ),
                navStopwatch = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_stopwatch_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_stopwatch_outline)),
                ),
                navTimer = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_timer_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_timer_outline)),
                ),
                fabAdd = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_fab), preserveOriginalColors = true),
                fabStyle = FabContainerStyle.PAW_BADGE,
                delete = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_delete)),
                settings = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_settings)),
                menu = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_menu)),
                themePalette = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_palette)),
                snooze = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_snooze)),
            ),
            cardAndSwitch = CardAndSwitchSkinSpec(
                card = CardSkinSpec(
                    cardAlpha = 0.91f,
                    surfaceAlpha = 0.88f,
                    cornerRadiusDp = 22f,
                    cornerOrnament = ThemeImageSource.DrawableResource(R.drawable.bg_pack_cat_card_ornament),
                    cornerOrnamentAlpha = 0.24f,
                    borderDecoration = CardBorderDecoration.SOFT_CREAM_DOUBLE,
                ),
                switchSkin = SwitchSkinSpec(
                    trackOnImage = ThemeImageSource.DrawableResource(R.drawable.bg_pack_cat_switch_on),
                    trackOffImage = ThemeImageSource.DrawableResource(R.drawable.bg_pack_cat_switch_off),
                    thumbOnImage = ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_thumb_on),
                    thumbOffImage = ThemeImageSource.DrawableResource(R.drawable.ic_pack_cat_thumb_off),
                ),
            ),
            ringing = RingingSkinSpec(
                backdropImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_cat_ringing),
                centerMedia = RingingMediaSpec.LottieAnimation(rawResId = R.raw.lottie_ringing_cat),
                centerMediaSizeDp = 200f,
                scrimAlpha = 0.58f,
            ),
            colors = catPawPackColors,
            typography = ThemeTypographySpec(
                preset = ThemeFontPreset.ROUNDED_CUTE,
                displayFontFamily = roundedCuteFont,
                bodyFontFamily = roundedCuteFont,
                clockLetterSpacingSp = -0.4f,
                clockWeightActive = FontWeight.Bold,
            ),
        )
    }

    /** Flagship Pack 2: 狗狗主題 — 柴犬暖陽散步 (Sunny Shiba Walk) */
    val shibaDogPack: ThemePack by lazy {
        ThemePack(
            id = AppTheme.PACK_SHIBA_DOG.id,
            displayNameZh = AppTheme.PACK_SHIBA_DOG.displayNameZh,
            displayNameEn = AppTheme.PACK_SHIBA_DOG.displayNameEn,
            descriptionZh = "柴犬狗屋圖示、骨頭縫線卡片、柴犬開關與晨光動畫",
            descriptionEn = "Shiba & doghouse icons, stitched card, Shiba switch & playful font",
            badgeZh = "狗狗全套造型",
            badgeEn = "Dog Skin Pack",
            isFullSkinPack = true,
            background = BackgroundSkinSpec(
                mainImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_dog_bg),
                heroImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_dog_ringing),
                topScrimAlpha = 0.30f,
                midScrimAlpha = 0.18f,
                bottomScrimAlpha = 0.12f,
                bottomBarAlpha = 0.94f,
                timeTextShadowAlpha = 0.20f,
            ),
            icons = CustomIconPackSpec(
                navAlarm = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_alarm_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_alarm_outline)),
                ),
                navFolders = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_folder_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_folder_outline)),
                ),
                navStopwatch = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_stopwatch_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_stopwatch_outline)),
                ),
                navTimer = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_timer_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_timer_outline)),
                ),
                fabAdd = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_fab), preserveOriginalColors = true),
                fabStyle = FabContainerStyle.PAW_BADGE,
                delete = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_delete)),
                settings = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_settings)),
                menu = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_menu)),
                themePalette = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_palette)),
                snooze = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_snooze)),
            ),
            cardAndSwitch = CardAndSwitchSkinSpec(
                card = CardSkinSpec(
                    cardAlpha = 0.91f,
                    surfaceAlpha = 0.88f,
                    cornerRadiusDp = 20f,
                    cornerOrnament = ThemeImageSource.DrawableResource(R.drawable.bg_pack_dog_card_ornament),
                    cornerOrnamentAlpha = 0.24f,
                    borderDecoration = CardBorderDecoration.STITCHED_WARM,
                ),
                switchSkin = SwitchSkinSpec(
                    trackOnImage = ThemeImageSource.DrawableResource(R.drawable.bg_pack_dog_switch_on),
                    trackOffImage = ThemeImageSource.DrawableResource(R.drawable.bg_pack_dog_switch_off),
                    thumbOnImage = ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_thumb_on),
                    thumbOffImage = ThemeImageSource.DrawableResource(R.drawable.ic_pack_dog_thumb_off),
                ),
            ),
            ringing = RingingSkinSpec(
                backdropImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_dog_ringing),
                centerMedia = RingingMediaSpec.LottieAnimation(rawResId = R.raw.lottie_ringing_dog),
                centerMediaSizeDp = 200f,
                scrimAlpha = 0.58f,
            ),
            colors = shibaDogPackColors,
            typography = ThemeTypographySpec(
                preset = ThemeFontPreset.PLAYFUL_BOUNCE,
                displayFontFamily = playfulBounceFont,
                bodyFontFamily = playfulBounceFont,
                clockLetterSpacingSp = -0.3f,
                clockWeightActive = FontWeight.SemiBold,
            ),
        )
    }

    /** Flagship Pack 3: 建築攝影主題 — 光影建築紀實 (Architectural Monograph) */
    val archPhotoPack: ThemePack by lazy {
        ThemePack(
            id = AppTheme.PACK_ARCH_PHOTO.id,
            displayNameZh = AppTheme.PACK_ARCH_PHOTO.displayNameZh,
            displayNameEn = AppTheme.PACK_ARCH_PHOTO.displayNameEn,
            descriptionZh = "光影清水模攝影、取景框卡片、黃銅刻度開關與襯線字體",
            descriptionEn = "Architectural photo, viewfinder card, brass dial switch & serif font",
            badgeZh = "建築攝影造型",
            badgeEn = "Arch Skin Pack",
            isFullSkinPack = true,
            background = BackgroundSkinSpec(
                mainImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_arch_bg),
                heroImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_arch_ringing),
                topScrimAlpha = 0.36f,
                midScrimAlpha = 0.24f,
                bottomScrimAlpha = 0.16f,
                bottomBarAlpha = 0.93f,
                timeTextShadowAlpha = 0.45f,
            ),
            icons = CustomIconPackSpec(
                navAlarm = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_alarm_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_alarm_outline)),
                ),
                navFolders = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_folder_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_folder_outline)),
                ),
                navStopwatch = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_stopwatch_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_stopwatch_outline)),
                ),
                navTimer = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_timer_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_timer_outline)),
                ),
                fabAdd = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_fab), preserveOriginalColors = true),
                fabStyle = FabContainerStyle.CHAMFERED_ARCH,
                delete = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_delete)),
                settings = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_settings)),
                menu = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_menu)),
                themePalette = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_palette)),
                snooze = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_snooze)),
            ),
            cardAndSwitch = CardAndSwitchSkinSpec(
                card = CardSkinSpec(
                    cardAlpha = 0.89f,
                    surfaceAlpha = 0.85f,
                    cornerRadiusDp = 12f,
                    cornerOrnament = ThemeImageSource.DrawableResource(R.drawable.bg_pack_arch_card_ornament),
                    cornerOrnamentAlpha = 0.28f,
                    borderDecoration = CardBorderDecoration.ARCHITECTURAL_FRAME,
                ),
                switchSkin = SwitchSkinSpec(
                    trackOnImage = ThemeImageSource.DrawableResource(R.drawable.bg_pack_arch_switch_on),
                    trackOffImage = ThemeImageSource.DrawableResource(R.drawable.bg_pack_arch_switch_off),
                    thumbOnImage = ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_thumb_on),
                    thumbOffImage = ThemeImageSource.DrawableResource(R.drawable.ic_pack_arch_thumb_off),
                ),
            ),
            ringing = RingingSkinSpec(
                backdropImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_arch_ringing),
                centerMedia = RingingMediaSpec.LottieAnimation(rawResId = R.raw.lottie_ringing_arch),
                centerMediaSizeDp = 210f,
                scrimAlpha = 0.62f,
            ),
            colors = archPhotoPackColors,
            typography = ThemeTypographySpec(
                preset = ThemeFontPreset.EDITORIAL_ARCH,
                displayFontFamily = editorialArchFont,
                bodyFontFamily = editorialArchFont,
                clockLetterSpacingSp = 0.4f,
                clockWeightActive = FontWeight.SemiBold,
            ),
        )
    }

    /** Flagship Pack 4: 墨韻一 — 宋畫宣紙・山嵐 (Song Xuan Paper Handscroll) */
    val inkSongPack: ThemePack by lazy {
        ThemePack(
            id = AppTheme.PACK_INK_SONG.id,
            displayNameZh = AppTheme.PACK_INK_SONG.displayNameZh,
            displayNameEn = AppTheme.PACK_INK_SONG.displayNameEn,
            descriptionZh = "宋畫橫幅手卷同步展開、綾錦回紋角框、朱印方章與晨嵐微霧",
            descriptionEn = "Song handscroll panorama, corner-fret frame, cinnabar seal & drifting mist",
            badgeZh = "手卷長軸造型",
            badgeEn = "Handscroll Pack",
            isFullSkinPack = true,
            background = BackgroundSkinSpec(
                mainImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_ink_song_bg),
                heroImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_ink_song_ringing),
                topScrimAlpha = 0.26f,
                midScrimAlpha = 0.12f,
                bottomScrimAlpha = 0.08f,
                bottomBarAlpha = 0.92f,
                timeTextShadowAlpha = 0.12f,
                isPanoramicScroll = true,
                parallaxFactor = 0.72f,
                ambientOverlay = BackgroundAmbientOverlay.DRIFTING_MIST,
            ),
            icons = CustomIconPackSpec(
                navAlarm = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_song_alarm_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_alarm_outline)),
                ),
                navFolders = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_song_folder_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_folder_outline)),
                ),
                navStopwatch = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_song_stopwatch_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_stopwatch_outline)),
                ),
                navTimer = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_song_timer_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_timer_outline)),
                ),
                fabAdd = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_song_fab)),
                fabStyle = FabContainerStyle.INK_SEAL,
                delete = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_delete)),
                settings = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_settings)),
                menu = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_menu)),
                themePalette = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_palette)),
                snooze = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_snooze)),
            ),
            cardAndSwitch = CardAndSwitchSkinSpec(
                card = CardSkinSpec(
                    cardAlpha = 0.88f,
                    surfaceAlpha = 0.85f,
                    cornerRadiusDp = 14f,
                    cornerOrnament = ThemeImageSource.DrawableResource(R.drawable.bg_pack_ink_song_card_ornament),
                    cornerOrnamentAlpha = 0.30f,
                    borderDecoration = CardBorderDecoration.INK_SCROLL_FRAME,
                ),
                switchSkin = SwitchSkinSpec(
                    trackOnImage = ThemeImageSource.DrawableResource(R.drawable.bg_pack_ink_song_switch_on),
                    trackOffImage = ThemeImageSource.DrawableResource(R.drawable.bg_pack_ink_song_switch_off),
                    thumbOnImage = ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_song_thumb_on),
                    thumbOffImage = ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_song_thumb_off),
                ),
            ),
            ringing = RingingSkinSpec(
                backdropImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_ink_song_ringing),
                centerMedia = RingingMediaSpec.LottieAnimation(rawResId = R.raw.lottie_ringing_ink_song),
                centerMediaSizeDp = 210f,
                scrimAlpha = 0.38f,
            ),
            colors = inkSongPackColors,
            typography = ThemeTypographySpec(
                preset = ThemeFontPreset.EDITORIAL_ARCH,
                displayFontFamily = editorialArchFont,
                bodyFontFamily = editorialArchFont,
                clockLetterSpacingSp = 0.4f,
                clockWeightActive = FontWeight.SemiBold,
            ),
        )
    }

    /** Flagship Pack 5: 墨韻二 — 玄墨灑金・夜嵐 (Obsidian Lacquer Folding Screen) */
    val inkNightPack: ThemePack by lazy {
        ThemePack(
            id = AppTheme.PACK_INK_NIGHT.id,
            displayNameZh = AppTheme.PACK_INK_NIGHT.displayNameZh,
            displayNameEn = AppTheme.PACK_INK_NIGHT.displayNameEn,
            descriptionZh = "瀟湘夜色屏風 1:1 展開、漆金嵌角光絲、灑金微光與月暈動畫",
            descriptionEn = "Nocturnal folding screen, gold inlay frame, gold dust shimmer & moon orbit",
            badgeZh = "漆金屏風造型",
            badgeEn = "Folding Screen Pack",
            isFullSkinPack = true,
            background = BackgroundSkinSpec(
                mainImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_ink_night_bg),
                heroImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_ink_night_ringing),
                topScrimAlpha = 0.25f,
                midScrimAlpha = 0.06f,
                bottomScrimAlpha = 0.05f,
                bottomBarAlpha = 0.90f,
                timeTextShadowAlpha = 0.42f,
                isPanoramicScroll = true,
                parallaxFactor = 1.0f,
                ambientOverlay = BackgroundAmbientOverlay.GOLD_LEAF_SHIMMER,
            ),
            icons = CustomIconPackSpec(
                navAlarm = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_night_alarm_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_alarm_outline)),
                ),
                navFolders = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_night_folder_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_folder_outline)),
                ),
                navStopwatch = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_night_stopwatch_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_stopwatch_outline)),
                ),
                navTimer = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_night_timer_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_timer_outline)),
                ),
                fabAdd = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_night_fab)),
                fabStyle = FabContainerStyle.CHAMFERED_ARCH,
                delete = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_delete)),
                settings = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_settings)),
                menu = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_menu)),
                themePalette = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_palette)),
                snooze = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_snooze)),
            ),
            cardAndSwitch = CardAndSwitchSkinSpec(
                card = CardSkinSpec(
                    cardAlpha = 0.85f,
                    surfaceAlpha = 0.82f,
                    cornerRadiusDp = 8f,
                    cornerOrnament = ThemeImageSource.DrawableResource(R.drawable.bg_pack_ink_night_card_ornament),
                    cornerOrnamentAlpha = 0.36f,
                    borderDecoration = CardBorderDecoration.INK_GOLD_FRAME,
                ),
                switchSkin = SwitchSkinSpec(
                    trackOnImage = ThemeImageSource.DrawableResource(R.drawable.bg_pack_ink_night_switch_on),
                    trackOffImage = ThemeImageSource.DrawableResource(R.drawable.bg_pack_ink_night_switch_off),
                    thumbOnImage = ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_night_thumb_on),
                    thumbOffImage = ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_night_thumb_off),
                ),
            ),
            ringing = RingingSkinSpec(
                backdropImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_ink_night_ringing),
                centerMedia = RingingMediaSpec.LottieAnimation(rawResId = R.raw.lottie_ringing_ink_night),
                centerMediaSizeDp = 210f,
                scrimAlpha = 0.56f,
            ),
            colors = inkNightPackColors,
            typography = ThemeTypographySpec(
                preset = ThemeFontPreset.EDITORIAL_ARCH,
                displayFontFamily = editorialArchFont,
                bodyFontFamily = editorialArchFont,
                clockLetterSpacingSp = 0.5f,
                clockWeightActive = FontWeight.SemiBold,
            ),
        )
    }

    /** Flagship Pack 6: 墨韻三 — 飛白寫意・留白 (Kyoto Gallery Bamboo Wall) */
    val inkGalleryPack: ThemePack by lazy {
        ThemePack(
            id = AppTheme.PACK_INK_GALLERY.id,
            displayNameZh = AppTheme.PACK_INK_GALLERY.displayNameZh,
            displayNameEn = AppTheme.PACK_INK_GALLERY.displayNameEn,
            descriptionZh = "宋代《墨竹》白牆視差長卷、銳角策展卡、一點硃砂開關與純粹留白",
            descriptionEn = "Gallery bamboo panorama, sharp editorial rule & quiet vermilion accent",
            badgeZh = "當代藝廊造型",
            badgeEn = "Gallery Ink Pack",
            isFullSkinPack = true,
            background = BackgroundSkinSpec(
                mainImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_ink_gallery_bg),
                heroImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_ink_gallery_ringing),
                topScrimAlpha = 0.25f,
                midScrimAlpha = 0.10f,
                bottomScrimAlpha = 0.06f,
                bottomBarAlpha = 0.94f,
                timeTextShadowAlpha = 0.08f,
                isPanoramicScroll = true,
                parallaxFactor = 0.50f,
                ambientOverlay = BackgroundAmbientOverlay.NONE,
            ),
            icons = CustomIconPackSpec(
                navAlarm = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_gallery_alarm_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_alarm_outline)),
                ),
                navFolders = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_gallery_folder_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_folder_outline)),
                ),
                navStopwatch = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_gallery_stopwatch_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_stopwatch_outline)),
                ),
                navTimer = NavTabIconPair(
                    selected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_gallery_timer_filled), preserveOriginalColors = true),
                    unselected = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_timer_outline)),
                ),
                fabAdd = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_gallery_fab)),
                fabStyle = FabContainerStyle.CIRCLE,
                delete = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_delete)),
                settings = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_settings)),
                menu = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_menu)),
                themePalette = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_palette)),
                snooze = ThemeIconAsset(ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_snooze)),
            ),
            cardAndSwitch = CardAndSwitchSkinSpec(
                card = CardSkinSpec(
                    cardAlpha = 0.94f,
                    surfaceAlpha = 0.90f,
                    cornerRadiusDp = 4f,
                    cornerOrnament = ThemeImageSource.DrawableResource(R.drawable.bg_pack_ink_gallery_card_ornament),
                    cornerOrnamentAlpha = 0.24f,
                    borderDecoration = CardBorderDecoration.INK_GALLERY_RULE,
                ),
                switchSkin = SwitchSkinSpec(
                    trackOnImage = ThemeImageSource.DrawableResource(R.drawable.bg_pack_ink_gallery_switch_on),
                    trackOffImage = ThemeImageSource.DrawableResource(R.drawable.bg_pack_ink_gallery_switch_off),
                    thumbOnImage = ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_gallery_thumb_on),
                    thumbOffImage = ThemeImageSource.DrawableResource(R.drawable.ic_pack_ink_gallery_thumb_off),
                ),
            ),
            ringing = RingingSkinSpec(
                backdropImage = ThemeImageSource.DrawableResource(R.drawable.theme_pack_ink_gallery_ringing),
                centerMedia = RingingMediaSpec.LottieAnimation(rawResId = R.raw.lottie_ringing_ink_gallery),
                centerMediaSizeDp = 210f,
                scrimAlpha = 0.34f,
            ),
            colors = inkGalleryPackColors,
            typography = ThemeTypographySpec(
                preset = ThemeFontPreset.EDITORIAL_ARCH,
                displayFontFamily = editorialArchFont,
                bodyFontFamily = editorialArchFont,
                clockLetterSpacingSp = 0.2f,
                clockWeightActive = FontWeight.SemiBold,
            ),
        )
    }

    val flagshipPacks: List<ThemePack> by lazy {
        listOf(archPhotoPack, inkSongPack, inkNightPack, inkGalleryPack, catPawPack, shibaDogPack)
    }

    val defaultPack: ThemePack by lazy {
        AppTheme.MINIMALIST.toThemePack()
    }

    fun registerExternalPacks(packs: List<ThemePack>) {
        externalPacks.clear()
        packs.forEach { externalPacks[it.id] = it }
    }

    fun externalPacks(): List<ThemePack> = externalPacks.values.toList()

    fun resolve(themeId: String): ThemePack {
        externalPacks[themeId]?.let { return it }
        return AppTheme.fromId(themeId).toThemePack()
    }
}

/**
 * Adapts any [AppTheme] (Classic Solid, Living Ambient, Illustrated, or Full Skin Pack)
 * into a unified [ThemePack].
 */
fun AppTheme.toThemePack(): ThemePack = when (toSupportedTheme()) {
    AppTheme.PACK_CAT_PAW -> ThemePackRegistry.catPawPack
    AppTheme.PACK_SHIBA_DOG -> ThemePackRegistry.shibaDogPack
    AppTheme.PACK_ARCH_PHOTO -> ThemePackRegistry.archPhotoPack
    AppTheme.PACK_INK_SONG -> ThemePackRegistry.inkSongPack
    AppTheme.PACK_INK_NIGHT -> ThemePackRegistry.inkNightPack
    AppTheme.PACK_INK_GALLERY -> ThemePackRegistry.inkGalleryPack
    else -> {
        val canonical = toSupportedTheme()
        val spec = canonical.visualSpec()
        ThemePack(
            id = canonical.id,
            displayNameZh = canonical.displayNameZh,
            displayNameEn = canonical.displayNameEn,
            descriptionZh = spec.taglineZh,
            descriptionEn = spec.taglineEn,
            badgeZh = spec.comfortBadgeZh.ifBlank { spec.artStyle.labelZh },
            badgeEn = spec.comfortBadgeEn.ifBlank { spec.artStyle.labelEn },
            isFullSkinPack = false,
            background = BackgroundSkinSpec(
                mainImage = spec.backgroundRes?.let { ThemeImageSource.DrawableResource(it) },
                heroImage = spec.heroRes?.let { ThemeImageSource.DrawableResource(it) },
                livingScene = spec.livingScene,
                topScrimAlpha = spec.topScrimAlpha,
                midScrimAlpha = spec.midScrimAlpha,
                bottomScrimAlpha = spec.bottomScrimAlpha,
                bottomBarAlpha = spec.bottomBarAlpha,
            ),
            icons = CustomIconPackSpec.defaultMaterialIcons(),
            cardAndSwitch = CardAndSwitchSkinSpec(
                card = CardSkinSpec(
                    cardAlpha = spec.cardAlpha,
                    surfaceAlpha = spec.surfaceAlpha,
                ),
                switchSkin = SwitchSkinSpec(),
            ),
            ringing = RingingSkinSpec(
                backdropImage = (spec.heroRes ?: spec.backgroundRes)?.let { ThemeImageSource.DrawableResource(it) },
                centerMedia = RingingMediaSpec.None,
                scrimAlpha = spec.ringingScrimAlpha,
            ),
            colors = canonical.colors(),
            typography = ThemeTypographySpec(),
        )
    }
}
