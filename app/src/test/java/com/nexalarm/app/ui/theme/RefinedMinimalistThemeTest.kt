package com.nexalarm.app.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RefinedMinimalistThemeTest {

    @Test
    fun `classic modes remain focus light and night mode`() {
        assertEquals(
            listOf(AppTheme.FOCUS_BLUE, AppTheme.MINIMALIST),
            AppTheme.classicThemes
        )
    }

    @Test
    fun `ten diverse art-style themes are selectable alongside classic modes`() {
        assertEquals(10, AppTheme.illustratedThemes.size)
        assertEquals(5, AppTheme.illustratedThemes.count { !it.colors().isDark })
        assertEquals(5, AppTheme.illustratedThemes.count { it.colors().isDark })
        assertEquals(
            AppTheme.classicThemes + AppTheme.themePackThemes + AppTheme.livingThemes + AppTheme.illustratedThemes,
            AppTheme.selectableThemes
        )

        val styles = AppTheme.illustratedThemes.map { it.visualSpec().artStyle }.toSet()
        assertTrue("Expected diverse art styles including guofeng, realistic, tech, hand-drawn", styles.size >= 7)
        assertTrue(ThemeArtStyle.GUOFENG in styles)
        assertTrue(ThemeArtStyle.REALISTIC in styles)
        assertTrue(ThemeArtStyle.TECH in styles)
        assertTrue(ThemeArtStyle.HAND_DRAWN in styles)
    }

    @Test
    fun `illustrated themes declare distinct main and hero drawables with legible opacity`() {
        AppTheme.classicThemes.forEach { theme ->
            val spec = theme.visualSpec()
            assertNull("${theme.id} should not have artwork", spec.backgroundRes)
            assertNull("${theme.id} should not have hero artwork", spec.heroRes)
            assertEquals(1f, spec.cardAlpha)
            assertEquals(1f, spec.surfaceAlpha)
        }

        AppTheme.illustratedThemes.forEach { theme ->
            val spec = theme.visualSpec()
            assertNotNull("${theme.id} missing main drawable", spec.backgroundRes)
            assertNotNull("${theme.id} missing hero drawable", spec.heroRes)
            assertNotEquals("${theme.id} main and hero should differ", spec.backgroundRes, spec.heroRes)
            assertTrue("${theme.id} cardAlpha must stay legible", spec.cardAlpha >= 0.85f)
            assertTrue("${theme.id} surfaceAlpha must stay legible", spec.surfaceAlpha >= 0.82f)
            assertTrue("${theme.id} topScrimAlpha must protect text", spec.topScrimAlpha in 0.25f..0.8f)
            assertTrue("${theme.id} taglineZh required", spec.taglineZh.isNotBlank())
            assertTrue("${theme.id} taglineEn required", spec.taglineEn.isNotBlank())
            assertEquals(theme, theme.toSupportedTheme())
            assertEquals(theme, AppTheme.fromId(theme.id))
        }
    }

    @Test
    fun `selectable classic modes use focus and night display names`() {
        assertEquals("日間專注", AppTheme.FOCUS_BLUE.displayNameZh)
        assertEquals("Focus Light", AppTheme.FOCUS_BLUE.displayNameEn)
        assertEquals("夜間模式", AppTheme.MINIMALIST.displayNameZh)
        assertEquals("Night Mode", AppTheme.MINIMALIST.displayNameEn)
    }

    @Test
    fun `focus light palette uses the specified opaque tokens`() {
        assertPalette(
            AppTheme.FOCUS_BLUE,
            background = Color(0xFFEFF4F9),
            surface = Color(0xFFF7F9FC),
            card = Color(0xFFFFFFFF),
            primary = Color(0xFF0369A1)
        )
    }

    @Test
    fun `quiet minimal palette uses the specified opaque tokens`() {
        assertPalette(
            AppTheme.MINIMALIST,
            background = Color(0xFF121417),
            surface = Color(0xFF1B1E22),
            card = Color(0xFF24282D),
            primary = Color(0xFF38BDF8)
        )
    }

    @Test
    fun `legacy IDs resolve to their supported palettes`() {
        listOf(
            AppTheme.MORNING_GLOW,
            AppTheme.FOREST_MIST,
            AppTheme.GLASSMORPHISM,
            AppTheme.CREAM_JOURNAL,
            AppTheme.CANDY_JELLY,
            AppTheme.MATERIAL_YOU
        ).forEach { theme -> assertEquals(focusBlueColors, theme.colors()) }

        listOf(AppTheme.RETRO_FLIP, AppTheme.STARRY_UNIVERSE).forEach { theme ->
            assertEquals(minimalistColors, theme.colors())
        }
    }

    @Test
    fun `legacy IDs resolve to the expected canonical themes`() {
        listOf(
            AppTheme.MORNING_GLOW,
            AppTheme.FOREST_MIST,
            AppTheme.GLASSMORPHISM,
            AppTheme.CREAM_JOURNAL,
            AppTheme.CANDY_JELLY,
            AppTheme.MATERIAL_YOU
        ).forEach { theme -> assertEquals(AppTheme.FOCUS_BLUE, theme.toSupportedTheme()) }

        listOf(AppTheme.RETRO_FLIP, AppTheme.STARRY_UNIVERSE).forEach { theme ->
            assertEquals(AppTheme.MINIMALIST, theme.toSupportedTheme())
        }
        assertEquals(AppTheme.MINIMALIST, AppTheme.fromId("night_neon"))
        assertEquals(AppTheme.ILLUST_SAKURA_CAT, AppTheme.fromId("illust_shiba_morning"))
        assertEquals(AppTheme.ILLUST_TECH_QUANTUM, AppTheme.fromId("illust_starry_astro"))
    }

    private fun assertPalette(
        theme: AppTheme,
        background: Color,
        surface: Color,
        card: Color,
        primary: Color
    ) {
        val colors = theme.colors()
        assertEquals(background, colors.background)
        assertEquals(surface, colors.surface)
        assertEquals(card, colors.card)
        assertEquals(primary, colors.primary)
        assertEquals(1f, colors.background.alpha)
        assertEquals(1f, colors.surface.alpha)
        assertEquals(1f, colors.card.alpha)
    }
}
