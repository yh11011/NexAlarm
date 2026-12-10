package com.nexalarm.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LivingThemeSpecTest {

    @Test
    fun `six living ambient themes include balanced light and dark options`() {
        assertEquals(6, AppTheme.livingThemes.size)
        assertEquals(3, AppTheme.livingThemes.count { !it.colors().isDark })
        assertEquals(3, AppTheme.livingThemes.count { it.colors().isDark })

        val scenes = AppTheme.livingThemes.map { it.visualSpec().livingScene }.toSet()
        assertEquals(6, scenes.size)
        assertFalse(LivingSceneType.NONE in scenes)
    }

    @Test
    fun `living themes declare valid procedural specs and legible surfaces`() {
        AppTheme.livingThemes.forEach { theme ->
            val spec = theme.visualSpec()
            assertTrue("${theme.id} should be marked living", spec.isLiving)
            assertTrue("${theme.id} should report atmospheric backdrop", spec.hasAtmosphericBackdrop)
            assertFalse("${theme.id} should not require static bitmap", spec.hasIllustration)
            assertNull("${theme.id} backgroundRes must be null", spec.backgroundRes)
            assertNull("${theme.id} heroRes must be null", spec.heroRes)
            assertNotEquals(LivingSceneType.NONE, spec.livingScene)
            assertEquals(ThemeArtStyle.LIVING, spec.artStyle)
            assertTrue("${theme.id} cardAlpha must stay legible", spec.cardAlpha >= 0.85f)
            assertTrue("${theme.id} surfaceAlpha must stay legible", spec.surfaceAlpha >= 0.82f)
            assertTrue("${theme.id} taglineZh required", spec.taglineZh.isNotBlank())
            assertTrue("${theme.id} taglineEn required", spec.taglineEn.isNotBlank())
            assertTrue("${theme.id} comfortBadgeZh required", spec.comfortBadgeZh.isNotBlank())
            assertTrue("${theme.id} comfortBadgeEn required", spec.comfortBadgeEn.isNotBlank())
            assertEquals(theme, theme.toSupportedTheme())
            assertEquals(theme, AppTheme.fromId(theme.id))
        }
    }
}
