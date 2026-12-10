package com.nexalarm.app.ui.components.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.ui.screens.AlarmRingingScreen
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.AppSettingsProvider

@Composable
fun ThemeStyleCard(@Suppress("UNUSED_PARAMETER") settingsManager: com.nexalarm.app.data.SettingsManager) {
    val currentTheme = AppSettingsProvider.currentThemeMutableState.value.toSupportedTheme()
    val currentPack = LocalThemePack.current
    var showGallerySheet by remember { mutableStateOf(false) }
    var ringingPreviewPack by remember { mutableStateOf<ThemePack?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .nexGlassSurface(NexCornerRadius.card)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = S.themeStyle,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
            Text(
                text = if (isAppEnglish) currentPack.displayNameEn else currentPack.displayNameZh,
                fontSize = 13.sp,
                color = PrimaryBlue,
                fontWeight = FontWeight.SemiBold
            )
        }

        // ── Section 0: Featured LINE-Style Full Theme Skin Packs ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = S.themeSkinPackSection,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryBlue
            )
            Text(
                text = "${S.themeViewAll} (${AppTheme.themePackThemes.size + AppTheme.livingThemes.size + AppTheme.illustratedThemes.size})",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryBlue,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { showGallerySheet = true }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(AppTheme.themePackThemes, key = { it.id }) { theme ->
                val pack = remember(theme) { theme.toThemePack() }
                SkinPackShelfCard(
                    pack = pack,
                    selected = currentPack.id == pack.id,
                    onClick = { AppSettingsProvider.setTheme(theme) },
                    onPreviewRinging = { ringingPreviewPack = pack },
                )
            }
        }

        HorizontalDivider(
            color = DarkBorder.copy(alpha = 0.4f),
            thickness = 0.75.dp,
            modifier = Modifier.padding(vertical = 2.dp)
        )

        // ── Section 1: Classic Solid Productivity Modes ──
        Text(
            text = S.themeClassicSection,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = TextTertiary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppTheme.classicThemes.forEach { theme ->
                ThemeModeTile(
                    theme = theme,
                    selected = theme == currentTheme,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        HorizontalDivider(
            color = DarkBorder.copy(alpha = 0.4f),
            thickness = 0.75.dp,
            modifier = Modifier.padding(vertical = 2.dp)
        )

        // ── Section 2: Featured Living Ambient Themes Shelf ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = S.themeLivingSection,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextTertiary
            )
            Text(
                text = "${S.themeViewAll} (${AppTheme.livingThemes.size + AppTheme.illustratedThemes.size})",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryBlue,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { showGallerySheet = true }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(AppTheme.livingThemes, key = { it.id }) { theme ->
                IllustratedThemeShelfCard(
                    theme = theme,
                    selected = theme == currentTheme,
                    onClick = { AppSettingsProvider.setTheme(theme) }
                )
            }
        }

        HorizontalDivider(
            color = DarkBorder.copy(alpha = 0.4f),
            thickness = 0.75.dp,
            modifier = Modifier.padding(vertical = 2.dp)
        )

        // ── Section 3: LINE-style Illustrated Themes Shelf ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = S.themeIllustratedSection,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextTertiary
            )
            Text(
                text = "${S.themeViewAll} (${AppTheme.illustratedThemes.size})",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryBlue,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { showGallerySheet = true }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(AppTheme.illustratedThemes, key = { it.id }) { theme ->
                IllustratedThemeShelfCard(
                    theme = theme,
                    selected = theme == currentTheme,
                    onClick = { AppSettingsProvider.setTheme(theme) }
                )
            }
        }
    }

    if (showGallerySheet) {
        NexThemeGallerySheet(
            currentTheme = currentTheme,
            onSelectTheme = { AppSettingsProvider.setTheme(it) },
            onDismiss = { showGallerySheet = false }
        )
    }

    ringingPreviewPack?.let { previewPack ->
        ThemePackRingingPreviewDialog(
            pack = previewPack,
            onDismiss = { ringingPreviewPack = null },
        )
    }
}

@Composable
private fun SkinPackShelfCard(
    pack: ThemePack,
    selected: Boolean,
    onClick: () -> Unit,
    onPreviewRinging: () -> Unit,
) {
    val palette = pack.colors
    Column(
        modifier = Modifier
            .width(152.dp)
            .clip(RoundedCornerShape(NexCornerRadius.control))
            .background(if (selected) AccentDim else DarkCard.copy(alpha = 0.94f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) PrimaryBlue else DarkBorder.copy(alpha = 0.6f),
                shape = RoundedCornerShape(NexCornerRadius.control)
            )
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        SkinPackPreviewArtwork(
            pack = pack,
            selected = selected,
            height = 144.dp,
            modifier = Modifier.fillMaxWidth()
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = if (isAppEnglish) pack.displayNameEn else pack.displayNameZh,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) PrimaryBlue else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (isAppEnglish) pack.typography.preset.labelEn else pack.typography.preset.labelZh,
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(palette.primary.copy(alpha = 0.14f))
                .clickable(onClick = onPreviewRinging)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = if (selected) PrimaryBlue else TextPrimary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = S.themePreviewRinging,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) PrimaryBlue else TextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SkinPackPreviewArtwork(
    pack: ThemePack,
    selected: Boolean,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = pack.colors
    val bgSpec = pack.background
    val cardSpec = pack.cardAndSwitch.card
    val switchSpec = pack.cardAndSwitch.switchSkin
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(palette.background)
            .border(0.75.dp, palette.border.copy(alpha = 0.8f), shape)
    ) {
        val bgSource = bgSpec.mainImage ?: bgSpec.heroImage
        if (bgSource != null) {
            ThemeAssetImage(
                source = bgSource,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.BottomCenter,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to palette.background.copy(alpha = bgSpec.topScrimAlpha * 0.85f),
                            0.55f to palette.background.copy(alpha = bgSpec.midScrimAlpha * 0.60f),
                            1.0f to palette.background.copy(alpha = 0.12f),
                        )
                    )
            )
        }

        // Simulated themed clock + alarm card with custom switch + custom icon row
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "07:30",
                    fontSize = 19.sp,
                    fontFamily = pack.typography.displayFontFamily,
                    fontWeight = pack.typography.clockWeightActive,
                    color = palette.textPrimary,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card.copy(alpha = cardSpec.cardAlpha))
                        .border(0.75.dp, palette.border.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "08:00",
                        fontSize = 11.sp,
                        fontFamily = pack.typography.displayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                    )
                    // Mini preview of custom switch artwork
                    Box(
                        modifier = Modifier.size(width = 24.dp, height = 14.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        if (switchSpec.trackOnImage != null) {
                            ThemeAssetImage(
                                source = switchSpec.trackOnImage,
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        if (switchSpec.thumbOnImage != null) {
                            ThemeAssetImage(
                                source = switchSpec.thumbOnImage,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.padding(end = 1.dp).size(12.dp),
                            )
                        }
                    }
                }
            }

            // Mini custom icon bar showcasing the ThemePack's bespoke icon set
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surface.copy(alpha = 0.92f))
                    .border(0.5.dp, palette.border.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ThemeAssetIcon(
                    asset = pack.icons.navAlarm.selected,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(14.dp),
                )
                ThemeAssetIcon(
                    asset = pack.icons.navFolders.selected,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(14.dp),
                )
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(palette.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    ThemeAssetIcon(
                        asset = pack.icons.fabAdd,
                        contentDescription = null,
                        tint = palette.onPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
                ThemeAssetIcon(
                    asset = pack.icons.settings,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(13.dp),
                )
            }
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = TextOnPrimary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
fun ThemePackRingingPreviewDialog(
    pack: ThemePack,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        NexAlarmTheme(themePackOverride = pack) {
            val sampleAlarm = remember(pack.id) {
                AlarmEntity(
                    id = 0L,
                    hour = 7,
                    minute = 30,
                    title = if (isAppEnglish) pack.displayNameEn else pack.displayNameZh,
                    snoozeEnabled = true,
                    snoozeDelay = 10,
                )
            }
            AlarmRingingScreen(
                alarm = sampleAlarm,
                fallbackTitle = if (isAppEnglish) pack.displayNameEn else pack.displayNameZh,
                onDismiss = onDismiss,
                onSnooze = onDismiss,
                onSave = onDismiss,
            )
        }
    }
}

@Composable
private fun IllustratedThemeShelfCard(
    theme: AppTheme,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(104.dp)
            .clip(RoundedCornerShape(NexCornerRadius.control))
            .background(if (selected) AccentDim else DarkCard.copy(alpha = 0.92f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) PrimaryBlue else DarkBorder.copy(alpha = 0.6f),
                shape = RoundedCornerShape(NexCornerRadius.control)
            )
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
            .clickable(onClick = onClick)
            .padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        IllustratedThemePreviewArtwork(
            theme = theme,
            selected = selected,
            height = 124.dp,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = if (isAppEnglish) theme.displayNameEn else theme.displayNameZh,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) PrimaryBlue else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun IllustratedThemePreviewArtwork(
    theme: AppTheme,
    selected: Boolean,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = theme.colors()
    val spec = theme.visualSpec()
    val shape = RoundedCornerShape(8.dp)

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(colors.background)
            .border(0.75.dp, colors.border.copy(alpha = 0.8f), shape)
    ) {
        val resId = spec.heroRes ?: spec.backgroundRes
        if (spec.isLiving) {
            LivingAmbientBackdrop(
                scene = spec.livingScene,
                colors = colors,
                isPreview = true,
                modifier = Modifier.fillMaxSize()
            )
        } else if (resId != null) {
            Image(
                painter = painterResource(id = resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to colors.background.copy(alpha = spec.topScrimAlpha * 0.9f),
                            0.46f to colors.background.copy(alpha = spec.midScrimAlpha * 0.65f),
                            0.74f to colors.background.copy(alpha = 0.06f),
                            1.0f to colors.background.copy(alpha = 0.14f),
                        )
                    )
            )
        }

        // Mini simulated UI card in the upper safe reading zone
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "07:30",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.card.copy(alpha = spec.cardAlpha))
                    .border(0.5.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.textSecondary.copy(alpha = 0.75f))
                )
                Box(
                    modifier = Modifier
                        .size(width = 14.dp, height = 8.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                )
            }
        }

        // Art style / comfort mood pill badge tucked neatly at bottom-left
        val badgeText = if (spec.isLiving) {
            if (isAppEnglish) spec.comfortBadgeEn.ifBlank { spec.artStyle.labelEn }
            else spec.comfortBadgeZh.ifBlank { spec.artStyle.labelZh }
        } else {
            if (isAppEnglish) spec.artStyle.labelEn else spec.artStyle.labelZh
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(colors.card.copy(alpha = 0.88f))
                .border(0.5.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = badgeText,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1
            )
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = TextOnPrimary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexThemeGallerySheet(
    currentTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Skin Packs, 2 = Living, 3 = Illustrated
    var ringingPreviewPack by remember { mutableStateOf<ThemePack?>(null) }
    val filterOptions = listOf(
        S.themeFilterAll,
        S.themeFilterSkinPacks,
        S.themeFilterLiving,
        S.themeFilterIllustrated,
    )
    val pool = remember(selectedFilter) {
        when (selectedFilter) {
            1 -> AppTheme.themePackThemes
            2 -> AppTheme.livingThemes
            3 -> AppTheme.illustratedThemes
            else -> AppTheme.livingThemes + AppTheme.illustratedThemes
        }
    }
    val lightThemes = remember(pool) { pool.filter { !it.colors().isDark } }
    val darkThemes = remember(pool) { pool.filter { it.colors().isDark } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSurface,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = NexCornerRadius.panel, topEnd = NexCornerRadius.panel)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = S.themeGalleryTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = S.cancel,
                        tint = TextSecondary
                    )
                }
            }

            // Filter chips for quick browsing
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filterOptions.forEachIndexed { index, label ->
                    val active = selectedFilter == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) PrimaryBlue else DarkCard)
                            .border(
                                width = 1.dp,
                                color = if (active) PrimaryBlue else DarkBorder.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { selectedFilter = index }
                            .padding(vertical = 8.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) TextOnPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (selectedFilter == 0 || selectedFilter == 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = S.themeSkinPackSection,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryBlue
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            items(AppTheme.themePackThemes, key = { it.id }) { theme ->
                                val pack = remember(theme) { theme.toThemePack() }
                                SkinPackShelfCard(
                                    pack = pack,
                                    selected = theme == currentTheme,
                                    onClick = { onSelectTheme(theme) },
                                    onPreviewRinging = { ringingPreviewPack = pack },
                                )
                            }
                        }
                    }
                }

                if (selectedFilter == 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = S.themeClassicSection,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextTertiary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppTheme.classicThemes.forEach { theme ->
                                ThemeModeTile(
                                    theme = theme,
                                    selected = theme == currentTheme,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (selectedFilter != 1) {
                    ThemeGallerySection(
                        title = S.themeLightGroup,
                        themes = lightThemes,
                        currentTheme = currentTheme,
                        onSelectTheme = onSelectTheme
                    )
                    ThemeGallerySection(
                        title = S.themeDarkGroup,
                        themes = darkThemes,
                        currentTheme = currentTheme,
                        onSelectTheme = onSelectTheme
                    )
                }
            }
        }
    }

    ringingPreviewPack?.let { previewPack ->
        ThemePackRingingPreviewDialog(
            pack = previewPack,
            onDismiss = { ringingPreviewPack = null },
        )
    }
}

@Composable
private fun ThemeGallerySection(
    title: String,
    themes: List<AppTheme>,
    currentTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextTertiary
        )
        themes.chunked(2).forEach { rowThemes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowThemes.forEach { theme ->
                    val selected = theme == currentTheme
                    val spec = theme.visualSpec()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(NexCornerRadius.control))
                            .background(if (selected) AccentDim else DarkCard)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) PrimaryBlue else DarkBorder.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(NexCornerRadius.control)
                            )
                            .semantics {
                                role = Role.RadioButton
                                this.selected = selected
                            }
                            .clickable { onSelectTheme(theme) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IllustratedThemePreviewArtwork(
                            theme = theme,
                            selected = selected,
                            height = 148.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isAppEnglish) theme.displayNameEn else theme.displayNameZh,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) PrimaryBlue else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isAppEnglish) spec.taglineEn else spec.taglineZh,
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (rowThemes.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ThemeModeTile(
    theme: AppTheme,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = theme.colors()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(NexCornerRadius.control))
            .background(if (selected) AccentDim else DarkCard)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) PrimaryBlue else DarkBorder.copy(alpha = 0.6f),
                shape = RoundedCornerShape(NexCornerRadius.control)
            )
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
            .clickable { AppSettingsProvider.setTheme(theme) }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.background)
                .border(1.dp, colors.border, RoundedCornerShape(8.dp))
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.background))
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.card))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(colors.primary)
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(18.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(PrimaryBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = TextOnPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = if (isAppEnglish) theme.displayNameEn else theme.displayNameZh,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) PrimaryBlue else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = themeDescription(theme),
                fontSize = 11.sp,
                color = TextSecondary,
                maxLines = 2,
                lineHeight = 15.sp,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun themeDescription(theme: AppTheme): String = if (isAppEnglish) {
    when (theme) {
        AppTheme.FOCUS_BLUE -> "Bright, calm daytime clarity"
        AppTheme.MINIMALIST -> "Low-glare dark focus"
        else -> ""
    }
} else {
    when (theme) {
        AppTheme.FOCUS_BLUE -> "明亮清晰，適合日間規劃"
        AppTheme.MINIMALIST -> "低眩光深色，適合夜間專注"
        else -> ""
    }
}
