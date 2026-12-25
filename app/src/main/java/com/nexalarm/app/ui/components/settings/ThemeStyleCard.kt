package com.nexalarm.app.ui.components.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import com.nexalarm.app.ui.components.NexBackTopBar
import com.nexalarm.app.ui.screens.AlarmRingingScreen
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.AppSettingsProvider

/**
 * Compact single-row entry card inside SettingsScreen.
 * Opens the dedicated [ThemeGalleryScreen] (or falls back to [NexThemeGallerySheet]).
 */
@Composable
fun ThemeStyleCard(
    @Suppress("UNUSED_PARAMETER") settingsManager: com.nexalarm.app.data.SettingsManager,
    onOpenThemeStudio: (() -> Unit)? = null,
) {
    val currentTheme = AppSettingsProvider.currentThemeMutableState.value.toSupportedTheme()
    val currentPack = LocalThemePack.current
    var showGallerySheet by remember { mutableStateOf(false) }
    val activeName = if (isAppEnglish) currentPack.displayNameEn else currentPack.displayNameZh

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .nexGlassSurface(NexCornerRadius.card)
            .clickable {
                if (onOpenThemeStudio != null) {
                    onOpenThemeStudio()
                } else {
                    showGallerySheet = true
                }
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ActiveThemeSwatch(
            pack = currentPack,
            modifier = Modifier.size(48.dp),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = S.themePersonalization,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = activeName,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = S.themePersonalization,
            tint = TextTertiary,
            modifier = Modifier.size(20.dp),
        )
    }

    if (showGallerySheet) {
        NexThemeGallerySheet(
            currentTheme = currentTheme,
            onSelectTheme = { AppSettingsProvider.setTheme(it) },
            onDismiss = { showGallerySheet = false },
        )
    }
}

@Composable
internal fun ActiveThemeSwatch(
    pack: ThemePack,
    modifier: Modifier = Modifier,
) {
    val palette = pack.colors
    val shape = RoundedCornerShape(NexCornerRadius.compact)
    val bgSource = pack.background.mainImage ?: pack.background.heroImage

    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.background)
            .border(1.dp, palette.border.copy(alpha = 0.75f), shape),
    ) {
        if (bgSource != null) {
            ThemeAssetImage(
                source = bgSource,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(palette.primary),
            )
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(palette.background))
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(palette.card))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(palette.primary),
            )
        }
    }
}

/**
 * Full-screen curated Theme Studio page launched from Settings.
 */
@Composable
fun ThemeGalleryScreen(
    onBack: () -> Unit,
) {
    val currentTheme = AppSettingsProvider.currentThemeMutableState.value.toSupportedTheme()
    val currentPack = LocalThemePack.current
    var ringingPreviewPack by remember { mutableStateOf<ThemePack?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        NexBackTopBar(
            title = S.themePersonalization,
            subtitle = if (isAppEnglish) currentPack.displayNameEn else currentPack.displayNameZh,
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = S.themePersonalizationDesc,
                fontSize = 13.sp,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            CuratedThemeGalleryContent(
                currentTheme = currentTheme,
                onSelectTheme = { AppSettingsProvider.setTheme(it) },
                onPreviewRinging = { ringingPreviewPack = it },
            )

            Spacer(modifier = Modifier.height(24.dp))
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
private fun CuratedThemeGalleryContent(
    currentTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
    onPreviewRinging: (ThemePack) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        // Section 1: 4 curated flagship panoramic & architectural theme packs in a balanced 2-col grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = S.themeCuratedSection,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryBlue,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            AppTheme.curatedThemePacks.chunked(2).forEach { rowThemes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowThemes.forEach { theme ->
                        val pack = remember(theme) { theme.toThemePack() }
                        SkinPackGridCard(
                            pack = pack,
                            selected = theme == currentTheme,
                            onClick = { onSelectTheme(theme) },
                            onPreviewRinging = { onPreviewRinging(pack) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowThemes.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Section 2: 2 classic solid productivity modes
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = S.themeClassicSection,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextTertiary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppTheme.classicThemes.forEach { theme ->
                    ThemeModeTile(
                        theme = theme,
                        selected = theme == currentTheme,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SkinPackGridCard(
    pack: ThemePack,
    selected: Boolean,
    onClick: () -> Unit,
    onPreviewRinging: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = pack.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(NexCornerRadius.control))
            .background(if (selected) AccentDim else DarkCard.copy(alpha = 0.94f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) PrimaryBlue else DarkBorder.copy(alpha = 0.6f),
                shape = RoundedCornerShape(NexCornerRadius.control),
            )
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
            .clickable(onClick = onClick)
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SkinPackPreviewArtwork(
            pack = pack,
            selected = selected,
            height = 168.dp,
            modifier = Modifier.fillMaxWidth(),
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
                text = if (isAppEnglish) pack.badgeEn else pack.badgeZh,
                fontSize = 11.sp,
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
                .padding(horizontal = 8.dp, vertical = 6.dp),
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
            .border(0.75.dp, palette.border.copy(alpha = 0.8f), shape),
    ) {
        val bgSource = bgSpec.mainImage ?: bgSpec.heroImage
        if (bgSource != null) {
            ThemeAssetImage(
                source = bgSource,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to palette.background.copy(alpha = bgSpec.topScrimAlpha * 0.78f),
                            0.55f to palette.background.copy(alpha = bgSpec.midScrimAlpha * 0.55f),
                            1.0f to palette.background.copy(alpha = 0.10f),
                        ),
                    ),
            )
        }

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
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "lnum, tnum"),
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
                        modifier = Modifier.size(12.dp),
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
                    .padding(6.dp)
                    .size(19.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlue),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = TextOnPrimary,
                    modifier = Modifier.size(12.dp),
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

/**
 * Streamlined quick theme switcher modal bottom sheet used from Home, Alarms, and Drawer.
 * Shares the exact same curated lineup as [ThemeGalleryScreen].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexThemeGallerySheet(
    currentTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var ringingPreviewPack by remember { mutableStateOf<ThemePack?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSurface,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = NexCornerRadius.panel, topEnd = NexCornerRadius.panel),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = S.themeGalleryTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = S.cancel,
                        tint = TextSecondary,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CuratedThemeGalleryContent(
                    currentTheme = currentTheme,
                    onSelectTheme = onSelectTheme,
                    onPreviewRinging = { ringingPreviewPack = it },
                )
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
private fun ThemeModeTile(
    theme: AppTheme,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = theme.colors()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(NexCornerRadius.control))
            .background(if (selected) AccentDim else DarkCard)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) PrimaryBlue else DarkBorder.copy(alpha = 0.6f),
                shape = RoundedCornerShape(NexCornerRadius.control),
            )
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
            .clickable { AppSettingsProvider.setTheme(theme) }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.background)
                .border(1.dp, colors.border, RoundedCornerShape(8.dp)),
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
                    .background(colors.primary),
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(18.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(PrimaryBlue),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = TextOnPrimary,
                        modifier = Modifier.size(12.dp),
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
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = themeDescription(theme),
                fontSize = 11.sp,
                color = TextSecondary,
                maxLines = 2,
                lineHeight = 15.sp,
                overflow = TextOverflow.Ellipsis,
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
