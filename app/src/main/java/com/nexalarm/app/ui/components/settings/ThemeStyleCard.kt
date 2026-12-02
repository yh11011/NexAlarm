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
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.AppSettingsProvider

@Composable
fun ThemeStyleCard(@Suppress("UNUSED_PARAMETER") settingsManager: com.nexalarm.app.data.SettingsManager) {
    val currentTheme = AppSettingsProvider.currentThemeMutableState.value.toSupportedTheme()
    var showGallerySheet by remember { mutableStateOf(false) }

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
                text = if (isAppEnglish) currentTheme.displayNameEn else currentTheme.displayNameZh,
                fontSize = 13.sp,
                color = PrimaryBlue,
                fontWeight = FontWeight.SemiBold
            )
        }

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

        // ── Section 2: LINE-style Illustrated Themes Shelf ──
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
        ThemeGallerySheet(
            currentTheme = currentTheme,
            onSelectTheme = { AppSettingsProvider.setTheme(it) },
            onDismiss = { showGallerySheet = false }
        )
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
        if (resId != null) {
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

        // Art style pill badge tucked neatly at bottom-left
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
                text = if (isAppEnglish) spec.artStyle.labelEn else spec.artStyle.labelZh,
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
private fun ThemeGallerySheet(
    currentTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val lightThemes = remember { AppTheme.illustratedThemes.filter { !it.colors().isDark } }
    val darkThemes = remember { AppTheme.illustratedThemes.filter { it.colors().isDark } }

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
                .padding(horizontal = 20.dp)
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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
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
