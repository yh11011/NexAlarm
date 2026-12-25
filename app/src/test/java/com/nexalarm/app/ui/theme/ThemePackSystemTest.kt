package com.nexalarm.app.ui.theme

import com.nexalarm.app.util.AppSettingsProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ThemePackSystemTest {

    @After
    fun tearDown() {
        ThemePackRegistry.registerExternalPacks(emptyList())
        AppSettingsProvider.setTheme(AppTheme.MINIMALIST)
    }

    @Test
    fun `flagship skin packs provide complete assets across all five visual layers`() {
        assertEquals(6, AppTheme.themePackThemes.size)

        AppTheme.themePackThemes.forEach { theme ->
            assertTrue("${theme.id} should be marked full skin pack", theme.isFullSkinPack)
            val pack = theme.toThemePack()
            assertEquals(theme.id, pack.id)
            assertTrue("${theme.id} ThemePack.isFullSkinPack should be true", pack.isFullSkinPack)

            // 1. Main screen background + scrim protection
            assertTrue("${theme.id} requires background image", pack.background.mainImage is ThemeImageSource.DrawableResource)
            assertTrue("${theme.id} requires hero image", pack.background.heroImage is ThemeImageSource.DrawableResource)
            assertTrue("${theme.id} topScrimAlpha must protect text", pack.background.topScrimAlpha in 0.25f..0.75f)
            assertTrue("${theme.id} bottomBarAlpha must stay legible", pack.background.bottomBarAlpha >= 0.85f)

            // 2. Custom icons (Bottom nav 4 tabs selected/unselected, FAB, delete, settings, menu, palette, snooze)
            val navPairs = listOf(
                pack.icons.navAlarm,
                pack.icons.navFolders,
                pack.icons.navStopwatch,
                pack.icons.navTimer,
            )
            navPairs.forEach { pair ->
                assertTrue(pair.selected.source is ThemeImageSource.DrawableResource)
                assertTrue(pair.unselected.source is ThemeImageSource.DrawableResource)
                assertNotEquals(pair.selected.source, pair.unselected.source)
            }
            assertTrue(pack.icons.fabAdd.source is ThemeImageSource.DrawableResource)
            assertNotEquals(FabContainerStyle.ROUNDED_SQUARE, pack.icons.fabStyle)
            assertTrue(pack.icons.delete.source is ThemeImageSource.DrawableResource)
            assertTrue(pack.icons.settings.source is ThemeImageSource.DrawableResource)
            assertTrue(pack.icons.menu.source is ThemeImageSource.DrawableResource)
            assertTrue(pack.icons.themePalette.source is ThemeImageSource.DrawableResource)
            assertTrue(pack.icons.snooze.source is ThemeImageSource.DrawableResource)

            // 3. Card ornament/border decoration + custom switch artwork
            assertNotNull("${theme.id} card corner ornament required", pack.cardAndSwitch.card.cornerOrnament)
            assertNotEquals(CardBorderDecoration.GLASS_HAIRLINE, pack.cardAndSwitch.card.borderDecoration)
            assertTrue("${theme.id} cardAlpha must stay legible", pack.cardAndSwitch.card.cardAlpha >= 0.85f)
            val sw = pack.cardAndSwitch.switchSkin
            assertTrue("${theme.id} switch must define custom artwork", sw.hasCustomArtwork)
            assertNotNull(sw.trackOnImage)
            assertNotNull(sw.trackOffImage)
            assertNotNull(sw.thumbOnImage)
            assertNotNull(sw.thumbOffImage)

            // 4. Ringing screen backdrop + Lottie animation
            assertNotNull("${theme.id} ringing backdrop required", pack.ringing.backdropImage)
            val lottie = pack.ringing.centerMedia as? RingingMediaSpec.LottieAnimation
            assertNotNull("${theme.id} should configure Lottie ringing animation", lottie)
            assertNotNull("${theme.id} Lottie rawResId required", lottie?.rawResId)

            // 5. Coordinated bespoke typography
            assertNotEquals(ThemeFontPreset.SYSTEM_CLEAN, pack.typography.preset)
        }
    }

    @Test
    fun `classic and illustrated themes adapt cleanly with default fallback icons and switch`() {
        val classicPack = AppTheme.FOCUS_BLUE.toThemePack()
        assertFalse(classicPack.isFullSkinPack)
        assertNull(classicPack.background.mainImage)
        assertFalse(classicPack.cardAndSwitch.switchSkin.hasCustomArtwork)
        assertEquals(RingingMediaSpec.None, classicPack.ringing.centerMedia)
        assertEquals(ThemeFontPreset.SYSTEM_CLEAN, classicPack.typography.preset)

        val livingPack = AppTheme.LIVING_DAWN_HORIZON.toThemePack()
        assertTrue(livingPack.background.isLiving)
        assertFalse(livingPack.cardAndSwitch.switchSkin.hasCustomArtwork)
    }

    @Test
    fun `json manifest round-trip resolves external ThemePack and rejects path traversal`() {
        val manifest = ThemePackManifest(
            id = "custom_corgi_pack",
            version = 2,
            displayNameZh = "柯基短腿晨光",
            displayNameEn = "Corgi Morning",
            descriptionZh = "外部下載測試主題包",
            descriptionEn = "External downloaded test pack",
            isDark = false,
            colors = ManifestColors(
                background = "#FAF3E3",
                surface = "#FEFBF3",
                card = "#FFFFFF",
                border = "#C2B295",
                primary = "#9E4718",
                onPrimary = "#FFFFFF",
                primaryVariant = "#7D3610",
                secondary = "#4A6B4E",
                textPrimary = "#241A0E",
                textSecondary = "#594834",
                textTertiary = "#6B5943",
                danger = "#B42318",
                toggleOff = "#E4D8C3",
            ),
            background = ManifestBackground(
                mainImage = "bg.webp",
                heroImage = "hero.webp",
                topScrimAlpha = 0.32f,
            ),
            icons = ManifestIcons(
                navAlarmSelected = "icons/alarm_on.png",
                fabAdd = "../outside_forbidden.png", // must be rejected by traversal guard
                fabStyle = "PAW_BADGE",
            ),
            card = ManifestCard(
                cornerOrnament = "card/paw.png",
                borderDecoration = "STITCHED_WARM",
            ),
            switchSkin = ManifestSwitch(
                trackOn = "switch/on.png",
                thumbOn = "switch/thumb_on.png",
            ),
            ringing = ManifestRinging(
                backdropImage = "ringing.webp",
                animatedImageFile = "ringing/corgi.gif",
            ),
            typography = ManifestTypography(
                preset = "PLAYFUL_BOUNCE",
            ),
        )

        val encoded = ThemePackLoader.encodeManifest(manifest)
        val decoded = ThemePackLoader.parseManifest(encoded)
        assertEquals("custom_corgi_pack", decoded.id)
        assertEquals(2, decoded.version)

        val packDir = File(System.getProperty("java.io.tmpdir"), "nexalarm_test_pack_corgi")
        val resolvedPack = ThemePackLoader.toThemePack(decoded, packDir)

        assertTrue(resolvedPack.background.mainImage is ThemeImageSource.LocalFile)
        assertTrue(resolvedPack.icons.navAlarm.selected.source is ThemeImageSource.LocalFile)
        // Traversal path falls back safely to default Vector icon rather than escaping packDir
        assertTrue(resolvedPack.icons.fabAdd.source is ThemeImageSource.Vector)
        assertEquals(FabContainerStyle.PAW_BADGE, resolvedPack.icons.fabStyle)
        assertEquals(CardBorderDecoration.STITCHED_WARM, resolvedPack.cardAndSwitch.card.borderDecoration)
        assertTrue(resolvedPack.cardAndSwitch.switchSkin.hasCustomArtwork)
        assertTrue(resolvedPack.ringing.centerMedia is RingingMediaSpec.AnimatedImage)
        assertEquals(ThemeFontPreset.PLAYFUL_BOUNCE, resolvedPack.typography.preset)

        // Switching mechanism resolves and applies external ThemePack cleanly
        ThemePackRegistry.registerExternalPacks(listOf(resolvedPack))
        AppSettingsProvider.setThemePack("custom_corgi_pack")
        assertEquals("custom_corgi_pack", AppSettingsProvider.currentThemePackMutableState.value.id)
        assertFalse(AppSettingsProvider.isDarkThemeMutableState.value)

        // Switching to a built-in dark flagship pack updates state immediately
        AppSettingsProvider.setThemePack(AppTheme.PACK_ARCH_PHOTO.id)
        assertEquals(AppTheme.PACK_ARCH_PHOTO.id, AppSettingsProvider.currentThemePackMutableState.value.id)
        assertTrue(AppSettingsProvider.isDarkThemeMutableState.value)

        // Three differentiated ink wash panoramic packs
        val inkPacks = listOf(AppTheme.PACK_INK_SONG, AppTheme.PACK_INK_NIGHT, AppTheme.PACK_INK_GALLERY)
            .map { it.toThemePack() }
        inkPacks.forEach { pack ->
            assertTrue("${pack.id} must enable panoramic scroll", pack.background.isPanoramicScroll)
        }
        assertEquals(3, inkPacks.map { it.background.parallaxFactor }.toSet().size)
        assertEquals(3, inkPacks.map { it.background.ambientOverlay }.toSet().size)
        assertEquals(3, inkPacks.map { it.icons.fabStyle }.toSet().size)
        assertEquals(3, inkPacks.map { it.icons.fabAdd.source }.toSet().size)
        assertEquals(3, inkPacks.map { it.cardAndSwitch.card.borderDecoration }.toSet().size)

        AppSettingsProvider.setThemePack(AppTheme.PACK_INK_SONG.id)
        assertEquals(AppTheme.PACK_INK_SONG.id, AppSettingsProvider.currentThemePackMutableState.value.id)
        assertFalse(AppSettingsProvider.isDarkThemeMutableState.value)

        AppSettingsProvider.setThemePack(AppTheme.PACK_INK_NIGHT.id)
        assertEquals(AppTheme.PACK_INK_NIGHT.id, AppSettingsProvider.currentThemePackMutableState.value.id)
        assertTrue(AppSettingsProvider.isDarkThemeMutableState.value)

        AppSettingsProvider.setThemePack(AppTheme.PACK_INK_GALLERY.id)
        assertEquals(AppTheme.PACK_INK_GALLERY.id, AppSettingsProvider.currentThemePackMutableState.value.id)
        assertFalse(AppSettingsProvider.isDarkThemeMutableState.value)
    }
}
