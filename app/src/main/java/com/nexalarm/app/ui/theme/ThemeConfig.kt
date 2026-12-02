package com.nexalarm.app.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.nexalarm.app.R
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Complete, opaque color tokens used by the app theme. */
data class ThemeColors(
    val background: Color,
    val surface: Color,
    val card: Color,
    val border: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryVariant: Color,
    val secondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val danger: Color,
    val toggleOff: Color,
    val isDark: Boolean,
)

/** Distinct visual medium / art genre for each curated theme. */
enum class ThemeArtStyle(val labelZh: String, val labelEn: String) {
    CLASSIC("純色", "Solid"),
    GUOFENG("古風", "Guofeng"),
    REALISTIC("寫實", "Realistic"),
    HAND_DRAWN("手繪", "Hand-Drawn"),
    ARCHITECTURE("建築", "Minimal Arch"),
    STORYBOOK("繪本", "Storybook"),
    TECH("科技", "Sci-Fi Tech"),
    CYBERPUNK("賽博", "Cyberpunk"),
}

/**
 * Multi-asset visual specification for LINE-style themed layouts.
 * - [backgroundRes]: zero-occlusion ambient/edge-framed canvas for lists, timers, and settings.
 * - [heroRes]: distinct centerpiece scene for Home showcase card, Drawer banner, and Ringing screen.
 */
data class ThemeVisualSpec(
    @param:DrawableRes val backgroundRes: Int? = null,
    @param:DrawableRes val heroRes: Int? = null,
    val artStyle: ThemeArtStyle = ThemeArtStyle.CLASSIC,
    val topScrimAlpha: Float = 0f,
    val midScrimAlpha: Float = 0f,
    val bottomScrimAlpha: Float = 0f,
    val ringingScrimAlpha: Float = 0f,
    val cardAlpha: Float = 1f,
    val surfaceAlpha: Float = 1f,
    val bottomBarAlpha: Float = 1f,
    val taglineZh: String = "",
    val taglineEn: String = "",
) {
    val hasIllustration: Boolean get() = backgroundRes != null
}

enum class AppTheme(val id: String, val displayNameZh: String, val displayNameEn: String) {
    MINIMALIST           ("minimalist", "夜間模式", "Night Mode"),
    MORNING_GLOW         ("morning_glow", "晨曦漸層", "Morning Glow"),
    FOREST_MIST          ("forest_mist", "森霧自然", "Forest Mist"),
    GLASSMORPHISM        ("glassmorphism", "光霧玻璃", "Atmospheric Glass"),
    RETRO_FLIP           ("retro_flip", "復古翻頁鐘", "Retro Flip"),
    FOCUS_BLUE           ("focus_blue", "日間專注", "Focus Light"),
    CREAM_JOURNAL        ("cream_journal", "奶油手帳", "Cream Journal"),
    STARRY_UNIVERSE      ("starry_universe", "星夜宇宙", "Starry Universe"),
    CANDY_JELLY          ("candy_jelly", "糖果果凍", "Candy Jelly"),
    MATERIAL_YOU         ("material_you", "Material You", "Material You"),

    // ── 10 Diverse Art-Style Themes (5 Light + 5 Dark, Multi-Asset & Zero-Occlusion) ──
    ILLUST_GUOFENG_INK     ("illust_guofeng_ink", "水墨山嵐", "Ink Wash Peaks"),
    ILLUST_REAL_ALPINE     ("illust_real_alpine", "阿爾卑斯晨光", "Alpine Dawn"),
    ILLUST_HAND_WATERCOLOR ("illust_hand_watercolor", "手繪水彩花室", "Watercolor Botanical"),
    ILLUST_ARCH_SUNLIT     ("illust_arch_sunlit", "日光拱門建築", "Sunlit Plaster"),
    ILLUST_SAKURA_CAT      ("illust_sakura_cat", "櫻花午睡貓", "Sakura Cat"),
    ILLUST_TECH_QUANTUM    ("illust_tech_quantum", "量子矩陣", "Quantum HUD"),
    ILLUST_CYBER_NEON      ("illust_cyber_neon", "雨夜賽博都", "Neon Rain Bokeh"),
    ILLUST_GUOFENG_NIGHT   ("illust_guofeng_night", "盛唐描金夜", "Tang Gold Night"),
    ILLUST_REAL_AURORA     ("illust_real_aurora", "極光冰島夜", "Arctic Aurora"),
    ILLUST_HAND_CHARCOAL   ("illust_hand_charcoal", "炭筆星野手札", "Charcoal Starlight");

    val isIllustrated: Boolean get() = this in illustratedThemes

    companion object {
        val classicThemes = listOf(FOCUS_BLUE, MINIMALIST)

        val illustratedThemes = listOf(
            ILLUST_GUOFENG_INK,
            ILLUST_REAL_ALPINE,
            ILLUST_HAND_WATERCOLOR,
            ILLUST_ARCH_SUNLIT,
            ILLUST_SAKURA_CAT,
            ILLUST_TECH_QUANTUM,
            ILLUST_CYBER_NEON,
            ILLUST_GUOFENG_NIGHT,
            ILLUST_REAL_AURORA,
            ILLUST_HAND_CHARCOAL,
        )

        val selectableThemes = classicThemes + illustratedThemes

        fun fromId(id: String): AppTheme = entries.firstOrNull { it.id == id } ?: when (id) {
            "illust_shiba_morning" -> ILLUST_SAKURA_CAT
            "illust_forest_deer" -> ILLUST_HAND_WATERCOLOR
            "illust_cafe_bear" -> ILLUST_ARCH_SUNLIT
            "illust_ocean_breeze" -> ILLUST_REAL_ALPINE
            "illust_starry_astro" -> ILLUST_TECH_QUANTUM
            "illust_moonlit_owl" -> ILLUST_GUOFENG_NIGHT
            "illust_deep_whale" -> ILLUST_REAL_AURORA
            "illust_lofi_city" -> ILLUST_CYBER_NEON
            "illust_campfire_fox" -> ILLUST_HAND_CHARCOAL
            else -> MINIMALIST
        }
    }
}

/** Maps retained legacy stored IDs onto supported themes while preserving all selectable themes. */
fun AppTheme.toSupportedTheme(): AppTheme = when (this) {
    AppTheme.FOCUS_BLUE,
    AppTheme.MINIMALIST,
    AppTheme.ILLUST_GUOFENG_INK,
    AppTheme.ILLUST_REAL_ALPINE,
    AppTheme.ILLUST_HAND_WATERCOLOR,
    AppTheme.ILLUST_ARCH_SUNLIT,
    AppTheme.ILLUST_SAKURA_CAT,
    AppTheme.ILLUST_TECH_QUANTUM,
    AppTheme.ILLUST_CYBER_NEON,
    AppTheme.ILLUST_GUOFENG_NIGHT,
    AppTheme.ILLUST_REAL_AURORA,
    AppTheme.ILLUST_HAND_CHARCOAL -> this
    AppTheme.MORNING_GLOW,
    AppTheme.FOREST_MIST,
    AppTheme.GLASSMORPHISM,
    AppTheme.CREAM_JOURNAL,
    AppTheme.CANDY_JELLY,
    AppTheme.MATERIAL_YOU -> AppTheme.FOCUS_BLUE
    AppTheme.RETRO_FLIP,
    AppTheme.STARRY_UNIVERSE -> AppTheme.MINIMALIST
}

val focusBlueColors = ThemeColors(
    background = Color(0xFFEFF4F9),
    surface = Color(0xFFF7F9FC),
    card = Color(0xFFFFFFFF),
    border = Color(0xFFB8C7D6),
    primary = Color(0xFF0369A1),
    onPrimary = Color(0xFFFFFFFF),
    primaryVariant = Color(0xFF075985),
    secondary = Color(0xFF0F5F8B),
    textPrimary = Color(0xFF102A43),
    textSecondary = Color(0xFF405A70),
    textTertiary = Color(0xFF5E7184),
    danger = Color(0xFFB42318),
    toggleOff = Color(0xFFD3DEE8),
    isDark = false,
)

val minimalistColors = ThemeColors(
    background = Color(0xFF121417),
    surface = Color(0xFF1B1E22),
    card = Color(0xFF24282D),
    border = Color(0xFF343A40),
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF121417),
    primaryVariant = Color(0xFFCBD5E1),
    secondary = Color(0xFFCBD5E1),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFFB8C2CC),
    textTertiary = Color(0xFF89939E),
    danger = Color(0xFFFB7185),
    toggleOff = Color(0xFF30353B),
    isDark = true,
)

// ── 10 Diverse Art-Style Palettes (WCAG AAA/AA Verified) ──

val guofengInkColors = ThemeColors(
    background = Color(0xFFF6F2E8),
    surface = Color(0xFFFBF9F4),
    card = Color(0xFFFFFFFF),
    border = Color(0xFFC2BAA8),
    primary = Color(0xFF8F2D2D),
    onPrimary = Color(0xFFFFFFFF),
    primaryVariant = Color(0xFF6E2020),
    secondary = Color(0xFF6B6559),
    textPrimary = Color(0xFF1F1E1A),
    textSecondary = Color(0xFF575349),
    textTertiary = Color(0xFF696559),
    danger = Color(0xFFB42318),
    toggleOff = Color(0xFFDCD6C8),
    isDark = false,
)

val realAlpineColors = ThemeColors(
    background = Color(0xFFEBF0F5),
    surface = Color(0xFFF6F8FB),
    card = Color(0xFFFFFFFF),
    border = Color(0xFFB1BECC),
    primary = Color(0xFF1D5B8C),
    onPrimary = Color(0xFFFFFFFF),
    primaryVariant = Color(0xFF15466D),
    secondary = Color(0xFF5D7691),
    textPrimary = Color(0xFF112233),
    textSecondary = Color(0xFF44576B),
    textTertiary = Color(0xFF56697D),
    danger = Color(0xFFB42318),
    toggleOff = Color(0xFFD0DCE8),
    isDark = false,
)

val handWatercolorColors = ThemeColors(
    background = Color(0xFFF6F4E8),
    surface = Color(0xFFFCFBF5),
    card = Color(0xFFFFFFFF),
    border = Color(0xFFBCB8A4),
    primary = Color(0xFF2F6647),
    onPrimary = Color(0xFFFFFFFF),
    primaryVariant = Color(0xFF234E36),
    secondary = Color(0xFF5C826A),
    textPrimary = Color(0xFF1B261E),
    textSecondary = Color(0xFF4A594E),
    textTertiary = Color(0xFF5C6C60),
    danger = Color(0xFFB42318),
    toggleOff = Color(0xFFD8D6C6),
    isDark = false,
)

val archSunlitColors = ThemeColors(
    background = Color(0xFFECE6DC),
    surface = Color(0xFFF7F4EE),
    card = Color(0xFFFFFFFF),
    border = Color(0xFFB8AF9F),
    primary = Color(0xFF6B4C35),
    onPrimary = Color(0xFFFFFFFF),
    primaryVariant = Color(0xFF523927),
    secondary = Color(0xFF8C735B),
    textPrimary = Color(0xFF211B15),
    textSecondary = Color(0xFF54493E),
    textTertiary = Color(0xFF665B50),
    danger = Color(0xFFB42318),
    toggleOff = Color(0xFFD6CEC2),
    isDark = false,
)

val sakuraCatColors = ThemeColors(
    background = Color(0xFFFBF1EF),
    surface = Color(0xFFFFF8F7),
    card = Color(0xFFFFFFFF),
    border = Color(0xFFCBB5B2),
    primary = Color(0xFF9C3D54),
    onPrimary = Color(0xFFFFFFFF),
    primaryVariant = Color(0xFF7D2E42),
    secondary = Color(0xFFB3576C),
    textPrimary = Color(0xFF2B191E),
    textSecondary = Color(0xFF63484F),
    textTertiary = Color(0xFF735960),
    danger = Color(0xFFB42318),
    toggleOff = Color(0xFFE3D3D0),
    isDark = false,
)

val techQuantumColors = ThemeColors(
    background = Color(0xFF0B1524),
    surface = Color(0xFF112036),
    card = Color(0xFF182C47),
    border = Color(0xFF35537A),
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF061321),
    primaryVariant = Color(0xFF7DD3FC),
    secondary = Color(0xFF67E8F9),
    textPrimary = Color(0xFFEEF6FF),
    textSecondary = Color(0xFFB2C8E0),
    textTertiary = Color(0xFF95B0CF),
    danger = Color(0xFFFB7185),
    toggleOff = Color(0xFF233A5C),
    isDark = true,
)

val cyberNeonColors = ThemeColors(
    background = Color(0xFF131024),
    surface = Color(0xFF1D1936),
    card = Color(0xFF262147),
    border = Color(0xFF4A4278),
    primary = Color(0xFFE879F9),
    onPrimary = Color(0xFF1D0A24),
    primaryVariant = Color(0xFFF0ABFC),
    secondary = Color(0xFF22D3EE),
    textPrimary = Color(0xFFF7F2FF),
    textSecondary = Color(0xFFC9BFE0),
    textTertiary = Color(0xFFAFA3CC),
    danger = Color(0xFFFB7185),
    toggleOff = Color(0xFF352E5E),
    isDark = true,
)

val guofengNightColors = ThemeColors(
    background = Color(0xFF121724),
    surface = Color(0xFF1B2236),
    card = Color(0xFF242D45),
    border = Color(0xFF485575),
    primary = Color(0xFFF2C97D),
    onPrimary = Color(0xFF1C1406),
    primaryVariant = Color(0xFFFBE2B0),
    secondary = Color(0xFFD6B987),
    textPrimary = Color(0xFFF7F4EB),
    textSecondary = Color(0xFFC9C4B6),
    textTertiary = Color(0xFFB0AA9B),
    danger = Color(0xFFFB7185),
    toggleOff = Color(0xFF313D5C),
    isDark = true,
)

val realAuroraColors = ThemeColors(
    background = Color(0xFF0B1E29),
    surface = Color(0xFF112B3B),
    card = Color(0xFF17384C),
    border = Color(0xFF33627A),
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF05211D),
    primaryVariant = Color(0xFF99F6E4),
    secondary = Color(0xFF7DD3FC),
    textPrimary = Color(0xFFECFAFF),
    textSecondary = Color(0xFFAED4E0),
    textTertiary = Color(0xFF92C1CF),
    danger = Color(0xFFFB7185),
    toggleOff = Color(0xFF214B61),
    isDark = true,
)

val handCharcoalColors = ThemeColors(
    background = Color(0xFF181513),
    surface = Color(0xFF241F1C),
    card = Color(0xFF2F2925),
    border = Color(0xFF574C45),
    primary = Color(0xFFFDBA74),
    onPrimary = Color(0xFF211306),
    primaryVariant = Color(0xFFFED7AA),
    secondary = Color(0xFFE7D3BE),
    textPrimary = Color(0xFFFAF4EE),
    textSecondary = Color(0xFFCFC3B8),
    textTertiary = Color(0xFFB5A698),
    danger = Color(0xFFFB7185),
    toggleOff = Color(0xFF403731),
    isDark = true,
)

private val solidVisualSpec = ThemeVisualSpec()

private fun lightThemeSpec(
    @DrawableRes backgroundRes: Int,
    @DrawableRes heroRes: Int,
    artStyle: ThemeArtStyle,
    taglineZh: String,
    taglineEn: String,
    topScrim: Float = 0.36f,
    midScrim: Float = 0.24f,
) = ThemeVisualSpec(
    backgroundRes = backgroundRes,
    heroRes = heroRes,
    artStyle = artStyle,
    topScrimAlpha = topScrim,
    midScrimAlpha = midScrim,
    bottomScrimAlpha = 0.14f,
    ringingScrimAlpha = 0.62f,
    cardAlpha = 0.90f,
    surfaceAlpha = 0.86f,
    bottomBarAlpha = 0.92f,
    taglineZh = taglineZh,
    taglineEn = taglineEn,
)

private fun darkThemeSpec(
    @DrawableRes backgroundRes: Int,
    @DrawableRes heroRes: Int,
    artStyle: ThemeArtStyle,
    taglineZh: String,
    taglineEn: String,
    topScrim: Float = 0.40f,
    midScrim: Float = 0.26f,
) = ThemeVisualSpec(
    backgroundRes = backgroundRes,
    heroRes = heroRes,
    artStyle = artStyle,
    topScrimAlpha = topScrim,
    midScrimAlpha = midScrim,
    bottomScrimAlpha = 0.16f,
    ringingScrimAlpha = 0.64f,
    cardAlpha = 0.89f,
    surfaceAlpha = 0.85f,
    bottomBarAlpha = 0.92f,
    taglineZh = taglineZh,
    taglineEn = taglineEn,
)

/** Gets the canonical palette for a selectable theme or retained legacy ID. */
fun AppTheme.colors(): ThemeColors = when (toSupportedTheme()) {
    AppTheme.FOCUS_BLUE -> focusBlueColors
    AppTheme.MINIMALIST -> minimalistColors
    AppTheme.ILLUST_GUOFENG_INK -> guofengInkColors
    AppTheme.ILLUST_REAL_ALPINE -> realAlpineColors
    AppTheme.ILLUST_HAND_WATERCOLOR -> handWatercolorColors
    AppTheme.ILLUST_ARCH_SUNLIT -> archSunlitColors
    AppTheme.ILLUST_SAKURA_CAT -> sakuraCatColors
    AppTheme.ILLUST_TECH_QUANTUM -> techQuantumColors
    AppTheme.ILLUST_CYBER_NEON -> cyberNeonColors
    AppTheme.ILLUST_GUOFENG_NIGHT -> guofengNightColors
    AppTheme.ILLUST_REAL_AURORA -> realAuroraColors
    AppTheme.ILLUST_HAND_CHARCOAL -> handCharcoalColors
    else -> error("Unsupported canonical theme")
}

/** Gets the multi-asset visual layout & art-style specification for a theme. */
fun AppTheme.visualSpec(): ThemeVisualSpec = when (toSupportedTheme()) {
    AppTheme.ILLUST_GUOFENG_INK -> lightThemeSpec(
        R.drawable.theme_guofeng_ink,
        R.drawable.theme_guofeng_ink_hero,
        ThemeArtStyle.GUOFENG,
        "宋代宣紙淡墨山水與梅枝留白",
        "Song-dynasty ink wash & plum blossom",
        topScrim = 0.30f,
        midScrim = 0.18f,
    )
    AppTheme.ILLUST_REAL_ALPINE -> lightThemeSpec(
        R.drawable.theme_real_alpine,
        R.drawable.theme_real_alpine_hero,
        ThemeArtStyle.REALISTIC,
        "35mm 膠片質感雪山雲海晨光",
        "35mm film pastel Alpine dawn peaks",
        topScrim = 0.36f,
        midScrim = 0.22f,
    )
    AppTheme.ILLUST_HAND_WATERCOLOR -> lightThemeSpec(
        R.drawable.theme_hand_watercolor,
        R.drawable.theme_hand_watercolor_hero,
        ThemeArtStyle.HAND_DRAWN,
        "冷壓棉紙透明水彩尤加利邊飾",
        "Hand-painted botanical watercolor",
        topScrim = 0.28f,
        midScrim = 0.14f,
    )
    AppTheme.ILLUST_ARCH_SUNLIT -> lightThemeSpec(
        R.drawable.theme_arch_sunlit,
        R.drawable.theme_arch_sunlit_hero,
        ThemeArtStyle.ARCHITECTURE,
        "極簡石灰牆面與暖陽斜射拱影",
        "Minimalist plaster arch light & shadow",
        topScrim = 0.46f,
        midScrim = 0.34f,
    )
    AppTheme.ILLUST_SAKURA_CAT -> lightThemeSpec(
        R.drawable.theme_sakura_cat,
        R.drawable.theme_sakura_cat_hero,
        ThemeArtStyle.STORYBOOK,
        "零遮擋櫻花主布＋專屬午睡貓封面",
        "Airy sakura canvas & napping cat hero",
        topScrim = 0.28f,
        midScrim = 0.18f,
    )
    AppTheme.ILLUST_TECH_QUANTUM -> darkThemeSpec(
        R.drawable.theme_tech_quantum,
        R.drawable.theme_tech_quantum_hero,
        ThemeArtStyle.TECH,
        "全息軌道刻度網格與深藍光暈",
        "Holographic orbital grid & cyan glow",
        topScrim = 0.34f,
        midScrim = 0.20f,
    )
    AppTheme.ILLUST_CYBER_NEON -> darkThemeSpec(
        R.drawable.theme_cyber_neon,
        R.drawable.theme_cyber_neon_hero,
        ThemeArtStyle.CYBERPUNK,
        "大光圈雨夜玻璃霓虹散景光斑",
        "f/1.2 rain-window neon bokeh night",
        topScrim = 0.40f,
        midScrim = 0.28f,
    )
    AppTheme.ILLUST_GUOFENG_NIGHT -> darkThemeSpec(
        R.drawable.theme_guofeng_night,
        R.drawable.theme_guofeng_night_hero,
        ThemeArtStyle.GUOFENG,
        "黑宣描金梅枝月色與孔明燈夜景",
        "Indigo-gold brushwork & sky lanterns",
        topScrim = 0.34f,
        midScrim = 0.20f,
    )
    AppTheme.ILLUST_REAL_AURORA -> darkThemeSpec(
        R.drawable.theme_real_aurora,
        R.drawable.theme_real_aurora_hero,
        ThemeArtStyle.REALISTIC,
        "冰島極光光幕與靜謐峽灣倒影",
        "Northern lights curtains & fjord reflection",
        topScrim = 0.38f,
        midScrim = 0.24f,
    )
    AppTheme.ILLUST_HAND_CHARCOAL -> darkThemeSpec(
        R.drawable.theme_hand_charcoal,
        R.drawable.theme_hand_charcoal_hero,
        ThemeArtStyle.HAND_DRAWN,
        "深炭美術紙粉彩手繪星象手札",
        "Charcoal art paper & pastel constellations",
        topScrim = 0.30f,
        midScrim = 0.18f,
    )
    else -> solidVisualSpec
}

/** WCAG contrast ratio for two opaque sRGB colors. */
fun contrastRatio(foreground: Color, background: Color): Double {
    fun linear(channel: Float): Double = channel.toDouble().let {
        if (it <= 0.03928) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4)
    }

    fun luminance(color: Color): Double =
        0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)

    val foregroundLuminance = luminance(foreground)
    val backgroundLuminance = luminance(background)
    return (max(foregroundLuminance, backgroundLuminance) + 0.05) /
        (min(foregroundLuminance, backgroundLuminance) + 0.05)
}

/** Theme representative colors for a settings swatch. */
fun AppTheme.swatchColors(): List<Color> {
    val colors = colors()
    return listOf(colors.background, colors.card, colors.primary, colors.secondary)
}
