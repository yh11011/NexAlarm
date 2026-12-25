package com.nexalarm.app.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.theme.NexAlarmTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setResult(RESULT_CANCELED)
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)
        val kind = WidgetKind.fromProviderClassName(info?.provider?.className)
        val initialConfig = WidgetStyleStore.load(this, appWidgetId, kind)

        setContent {
            NexAlarmTheme {
                var folders by remember { mutableStateOf<List<FolderEntity>>(emptyList()) }
                LaunchedEffect(kind) {
                    if (kind == WidgetKind.GROUP_FOCUS) {
                        folders = withContext(Dispatchers.IO) {
                            NexAlarmDatabase.getDatabase(applicationContext)
                                .folderDao()
                                .getAllFoldersList()
                                .filter { !it.isDeleted }
                        }
                    }
                }

                WidgetConfigScreen(
                    kind = kind,
                    initialConfig = initialConfig,
                    folders = folders,
                    onCancel = { finish() },
                    onSave = { updated ->
                        saveAndFinish(updated)
                    },
                )
            }
        }
    }

    private fun saveAndFinish(config: WidgetConfig) {
        WidgetStyleStore.save(this, appWidgetId, config)
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                WidgetRefreshCoordinator.refreshWidgetBlocking(applicationContext, appWidgetId)
            }
            withContext(Dispatchers.Main) {
                val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                setResult(RESULT_OK, resultValue)
                finish()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WidgetConfigScreen(
    kind: WidgetKind,
    initialConfig: WidgetConfig,
    folders: List<FolderEntity>,
    onCancel: () -> Unit,
    onSave: (WidgetConfig) -> Unit,
) {
    var style by remember { mutableStateOf(initialConfig.style) }
    var alphaPercent by remember { mutableIntStateOf(initialConfig.clampedAlphaPercent) }
    var showNextAlarm by remember { mutableStateOf(initialConfig.showNextAlarmOnClock) }
    var pinnedFolderId by remember { mutableStateOf(initialConfig.pinnedFolderId) }
    var napMode by remember { mutableStateOf(initialConfig.napActionMode) }
    var napPresets by remember { mutableStateOf(initialConfig.effectivePresets) }

    val availableStyles = remember {
        buildList {
            add(WidgetThemeStyle.GLASS_DARK)
            add(WidgetThemeStyle.GLASS_LIGHT)
            add(WidgetThemeStyle.SYSTEM)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(WidgetThemeStyle.MATERIAL_YOU)
            }
            add(WidgetThemeStyle.TRANSPARENT)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(
                text = "桌面小卡設定",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = kindDisplayName(kind),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(16.dp))

            WidgetPreviewCard(
                kind = kind,
                style = style,
                alphaPercent = alphaPercent,
                showNextAlarm = showNextAlarm,
                napMode = napMode,
                presets = napPresets,
            )

            Spacer(modifier = Modifier.height(18.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "卡片風格",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        availableStyles.forEach { candidate ->
                            FilterChip(
                                selected = style == candidate,
                                onClick = {
                                    style = candidate
                                    if (candidate == WidgetThemeStyle.TRANSPARENT) {
                                        alphaPercent = 0
                                    } else if (alphaPercent == 0) {
                                        alphaPercent = WidgetConfig.DEFAULT_ALPHA_PERCENT
                                    }
                                },
                                label = { Text(styleDisplayName(candidate)) },
                            )
                        }
                    }
                }

                if (style != WidgetThemeStyle.TRANSPARENT) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "毛玻璃背景不透明度",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "$alphaPercent%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = alphaPercent.toFloat(),
                            onValueChange = { alphaPercent = it.roundToInt().coerceIn(20, 100) },
                            valueRange = 20f..100f,
                        )
                    }
                }

                if (kind.isClock) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "顯示下一個鬧鐘提示",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "在時鐘小卡上同步顯示最近即將響鈴的鬧鐘",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = showNextAlarm,
                            onCheckedChange = { showNextAlarm = it },
                        )
                    }
                }

                if (kind == WidgetKind.GROUP_FOCUS) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "釘選群組（優先顯示）",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = pinnedFolderId == null,
                                onClick = { pinnedFolderId = null },
                                label = { Text("自動顯示前 3 組") },
                            )
                            folders.forEach { folder ->
                                FilterChip(
                                    selected = pinnedFolderId == folder.id,
                                    onClick = { pinnedFolderId = folder.id },
                                    label = { Text(folder.name) },
                                )
                            }
                        }
                    }
                }

                if (kind == WidgetKind.TIMER_NAP) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "快捷按鈕行為",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = napMode == NapActionMode.TIMER,
                                onClick = { napMode = NapActionMode.TIMER },
                                label = { Text("啟動計時器（聯動實況窗）") },
                            )
                            FilterChip(
                                selected = napMode == NapActionMode.ONE_TIME_ALARM,
                                onClick = { napMode = NapActionMode.ONE_TIME_ALARM },
                                label = { Text("建立一次性午休鬧鐘") },
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "常用時長組合（分鐘）",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            WidgetConfig.PRESET_BUNDLES.forEach { bundle ->
                                FilterChip(
                                    selected = napPresets == bundle,
                                    onClick = { napPresets = bundle },
                                    label = { Text(bundle.joinToString(" / ") + " 分") },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("取消")
                }
                Button(
                    onClick = {
                        onSave(
                            initialConfig.copy(
                                style = style,
                                backgroundAlphaPercent = if (style == WidgetThemeStyle.TRANSPARENT) 0 else alphaPercent,
                                showNextAlarmOnClock = showNextAlarm,
                                pinnedFolderId = pinnedFolderId,
                                napActionMode = napMode,
                                napPresetsMinutes = napPresets,
                            ),
                        )
                    },
                    modifier = Modifier.weight(1.4f),
                ) {
                    Text("套用到小卡")
                }
            }
        }
    }
}

@Composable
private fun WidgetPreviewCard(
    kind: WidgetKind,
    style: WidgetThemeStyle,
    alphaPercent: Int,
    showNextAlarm: Boolean,
    napMode: NapActionMode,
    presets: List<Int>,
) {
    val isLight = style == WidgetThemeStyle.GLASS_LIGHT
    val cardAlpha = if (style == WidgetThemeStyle.TRANSPARENT) 0f else (alphaPercent / 100f).coerceIn(0.15f, 1f)
    val bgColor = when (style) {
        WidgetThemeStyle.GLASS_LIGHT -> Color(0xFFF4F7FC).copy(alpha = cardAlpha)
        WidgetThemeStyle.TRANSPARENT -> Color.Transparent
        WidgetThemeStyle.MATERIAL_YOU -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = cardAlpha)
        else -> Color(0xFF101828).copy(alpha = cardAlpha)
    }
    val primaryText = if (isLight) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val secondaryText = if (isLight) Color(0xFF475569) else Color(0xFFB8C4D8)
    val accent = if (isLight) Color(0xFF2563EB) else Color(0xFF60A5FA)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF1D4ED8)),
                ),
            )
            .padding(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(22.dp),
            color = bgColor,
            border = if (style == WidgetThemeStyle.TRANSPARENT) {
                BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
            } else {
                BorderStroke(1.dp, (if (isLight) Color.Black else Color.White).copy(alpha = 0.22f))
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                when {
                    kind.isClock -> {
                        Text(
                            text = "07:30",
                            color = primaryText,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (showNextAlarm) {
                            Text(
                                text = "⏰ 07:30 · 7 小時 15 分後",
                                color = accent,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    kind == WidgetKind.TIMER_NAP -> {
                        Text(
                            text = if (napMode == NapActionMode.TIMER) "快速計時 · 聯動實況窗" else "一鍵午休鬧鐘",
                            color = secondaryText,
                            fontSize = 12.sp,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = presets.joinToString("   ·   ") { "${it} 分" },
                            color = primaryText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    kind == WidgetKind.GROUP_FOCUS -> {
                        Text(
                            text = "群組與專注",
                            color = secondaryText,
                            fontSize = 12.sp,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "上班日 (開)  ·  休假日 (關)  ·  專注模式",
                            color = primaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    else -> {
                        Text(
                            text = "下一個鬧鐘",
                            color = secondaryText,
                            fontSize = 12.sp,
                        )
                        Text(
                            text = "07:30  晨間鬧鐘",
                            color = primaryText,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "7 小時 15 分後",
                            color = accent,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}

private fun kindDisplayName(kind: WidgetKind): String = when (kind) {
    WidgetKind.CLOCK_CLASSIC -> "經典時鐘小卡"
    WidgetKind.CLOCK_VERTICAL -> "直式時鐘小卡"
    WidgetKind.CLOCK_WEATHER -> "時鐘＋鬧鐘狀態小卡"
    WidgetKind.CLOCK_DATE -> "日期時鐘小卡"
    WidgetKind.CLOCK_FLIP -> "翻頁時鐘小卡"
    WidgetKind.NEXT_ALARM -> "下一個鬧鐘小卡"
    WidgetKind.ALARM_LIST -> "鬧鐘列表小卡"
    WidgetKind.GROUP_FOCUS -> "群組與專注開關小卡"
    WidgetKind.TIMER_NAP -> "計時器／午休快捷小卡"
}

private fun styleDisplayName(style: WidgetThemeStyle): String = when (style) {
    WidgetThemeStyle.GLASS_DARK -> "深色毛玻璃"
    WidgetThemeStyle.GLASS_LIGHT -> "淺色毛玻璃"
    WidgetThemeStyle.SYSTEM -> "跟隨系統"
    WidgetThemeStyle.MATERIAL_YOU -> "Material You 動態色"
    WidgetThemeStyle.TRANSPARENT -> "透明無底"
}
