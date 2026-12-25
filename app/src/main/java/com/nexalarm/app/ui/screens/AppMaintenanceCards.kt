package com.nexalarm.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexalarm.app.BuildConfig
import com.nexalarm.app.data.AiDeviceRepository
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.SyncDiagnostics
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.update.AppUpdateViewModel
import com.nexalarm.app.update.UpdatePolicy
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay

@Composable
internal fun SyncStatusRow(
    expanded: Boolean,
    onToggleExpand: () -> Unit,
) {
    val context = LocalContext.current
    val settings = remember { SettingsManager(context) }
    val prefs = remember {
        context.getSharedPreferences("sync_diagnostics", android.content.Context.MODE_PRIVATE)
    }
    var phase by remember { mutableStateOf(prefs.getString("phase", "idle") ?: "idle") }
    var success by remember { mutableLongStateOf(prefs.getLong("success_at", 0)) }

    LaunchedEffect(Unit) {
        while (true) {
            phase = prefs.getString("phase", "idle") ?: "idle"
            success = prefs.getLong("success_at", 0)
            delay(1000)
        }
    }

    val isBusy = phase in setOf("queued", "syncing", "registered")
    val isError = phase in setOf("login_required", "registration_conflict", "network_error")
    val statusColor = when {
        phase == "success" -> PrimaryBlue
        isError -> DangerRed
        else -> TextSecondary
    }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(180),
        label = "syncExpandArrow",
    )
    val accountLabel = settings.authUsername ?: settings.authDisplayName ?: S.notLoggedIn

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(statusColor.copy(alpha = 0.14f), RoundedCornerShape(NexCornerRadius.compact)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Sync,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = S.syncStatus,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = S.syncPhase(phase),
                    fontSize = 12.sp,
                    color = statusColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                tint = TextTertiary,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(arrowRotation),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 62.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = accountLabel,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = S.lastSync,
                            fontSize = 11.sp,
                            color = TextTertiary,
                        )
                        Text(
                            text = if (success == 0L) S.notConfirmed else DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(success)),
                            fontSize = 12.sp,
                            color = TextSecondary,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        )
                    }
                    OutlinedButton(
                        enabled = settings.authToken != null && !isBusy,
                        onClick = {
                            SyncDiagnostics.save(context, "queued")
                            AiDeviceRepository.refreshPushToken(context)
                            AiDeviceRepository.enqueue(context)
                        },
                        shape = RoundedCornerShape(NexCornerRadius.control),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp),
                        border = BorderStroke(1.dp, DarkBorder.copy(alpha = 0.8f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = DarkCard,
                            contentColor = PrimaryBlue,
                            disabledContentColor = TextTertiary,
                        ),
                    ) {
                        Text(S.syncNow, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AppUpdateRow(
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    updates: AppUpdateViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by updates.state.collectAsState()
    var notesVisible by remember { mutableStateOf(false) }
    val isError = state.phase in setOf("download_failed", "install_failed", "check_failed", "incompatible")
    val hasUpdate = state.phase in setOf("available", "ready", "permission_required", "downloading")
    val tint = when {
        isError -> DangerRed
        hasUpdate -> PrimaryBlue
        else -> TextSecondary
    }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(180),
        label = "updateExpandArrow",
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(tint.copy(alpha = 0.14f), RoundedCornerShape(NexCornerRadius.compact)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = S.appUpdates,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME} · ${S.updatePhase(state.phase)}",
                    fontSize = 12.sp,
                    color = if (isError) DangerRed else if (hasUpdate) PrimaryBlue else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                tint = TextTertiary,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(arrowRotation),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 62.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${S.currentVersion}: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    fontSize = 12.sp,
                    color = TextTertiary,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                )
                state.release?.let { release ->
                    Text(
                        text = "${S.latestVersion}: ${release.versionName}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = PrimaryBlue,
                    )
                }
                if (state.phase == "downloading") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier.fillMaxWidth().height(5.dp),
                            color = PrimaryBlue,
                            trackColor = DarkCard,
                        )
                        Text(
                            text = "${(state.progress * 100).toInt()}%",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        enabled = state.phase !in setOf("checking", "downloading"),
                        onClick = { updates.check() },
                        shape = RoundedCornerShape(NexCornerRadius.control),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp),
                        border = BorderStroke(1.dp, DarkBorder.copy(alpha = 0.8f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = DarkCard,
                            contentColor = PrimaryBlue,
                            disabledContentColor = TextTertiary,
                        ),
                    ) {
                        Text(S.checkUpdates, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (state.phase in setOf("available", "download_failed")) {
                        Button(
                            onClick = { updates.download(context) },
                            shape = RoundedCornerShape(NexCornerRadius.control),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryBlue,
                                contentColor = TextOnPrimary,
                            ),
                        ) {
                            Text(S.downloadUpdate, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (state.phase in setOf("ready", "permission_required", "install_failed")) {
                        Button(
                            onClick = { updates.install(context) },
                            shape = RoundedCornerShape(NexCornerRadius.control),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryBlue,
                                contentColor = TextOnPrimary,
                            ),
                        ) {
                            Text(S.installUpdate, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = S.downloadSource,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier = Modifier.clickable {
                            val sourceUrl = state.release?.releaseUrl?.takeIf { it.startsWith("https://") } ?: UpdatePolicy.SOURCE
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(sourceUrl))) }
                        },
                    )
                    if (!state.release?.notes.isNullOrBlank()) {
                        Text(
                            text = S.releaseNotes,
                            fontSize = 12.sp,
                            color = PrimaryBlue,
                            modifier = Modifier.clickable { notesVisible = !notesVisible },
                        )
                    }
                }
                if (notesVisible && !state.release?.notes.isNullOrBlank()) {
                    Text(
                        text = state.release!!.notes,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 18.sp,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SyncStatusCard() {
    val context = LocalContext.current
    val settings = remember { SettingsManager(context) }
    val prefs = remember {
        context.getSharedPreferences("sync_diagnostics", android.content.Context.MODE_PRIVATE)
    }
    var phase by remember { mutableStateOf(prefs.getString("phase", "idle") ?: "idle") }
    var success by remember { mutableLongStateOf(prefs.getLong("success_at", 0)) }

    LaunchedEffect(Unit) {
        while (true) {
            phase = prefs.getString("phase", "idle") ?: "idle"
            success = prefs.getLong("success_at", 0)
            delay(1000)
        }
    }

    val isBusy = phase in setOf("queued", "syncing", "registered")
    val isError = phase in setOf("login_required", "registration_conflict", "network_error")
    val statusColor = when {
        phase == "success" -> PrimaryBlue
        isError -> DangerRed
        else -> TextSecondary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .nexGlassSurface(NexCornerRadius.card)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = S.syncStatus,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
            Text(
                text = settings.authUsername ?: settings.authDisplayName ?: S.notLoggedIn,
                fontSize = 12.sp,
                color = TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = S.syncPhase(phase),
            fontSize = 13.sp,
            color = statusColor
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = S.lastSync,
                    fontSize = 11.sp,
                    color = TextTertiary
                )
                Text(
                    text = if (success == 0L) S.notConfirmed else DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(success)),
                    fontSize = 13.sp,
                    color = TextSecondary,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }

            OutlinedButton(
                enabled = settings.authToken != null && !isBusy,
                onClick = {
                    SyncDiagnostics.save(context, "queued")
                    AiDeviceRepository.refreshPushToken(context)
                    AiDeviceRepository.enqueue(context)
                },
                shape = RoundedCornerShape(NexCornerRadius.control),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp),
                border = BorderStroke(1.dp, DarkBorder.copy(alpha = 0.8f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = DarkCard,
                    contentColor = PrimaryBlue,
                    disabledContentColor = TextTertiary
                )
            ) {
                Text(S.syncNow, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun AppUpdateCard(updates: AppUpdateViewModel = viewModel()) {
    val context = LocalContext.current
    val state by updates.state.collectAsState()
    var notesVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .nexGlassSurface(NexCornerRadius.card)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = S.appUpdates,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
            Text(
                text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                fontSize = 12.sp,
                color = TextTertiary,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
        }

        Text(
            text = S.updatePhase(state.phase),
            fontSize = 13.sp,
            color = if (state.phase in setOf("download_failed", "install_failed", "check_failed", "incompatible")) DangerRed else TextSecondary
        )

        state.release?.let { release ->
            Text(
                text = "${S.latestVersion}: ${release.versionName}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = PrimaryBlue
            )
        }

        if (state.phase == "downloading") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { state.progress },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = PrimaryBlue,
                    trackColor = DarkCard
                )
                Text(
                    text = "${(state.progress * 100).toInt()}%",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                enabled = state.phase !in setOf("checking", "downloading"),
                onClick = { updates.check() },
                shape = RoundedCornerShape(NexCornerRadius.control),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp),
                border = BorderStroke(1.dp, DarkBorder.copy(alpha = 0.8f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = DarkCard,
                    contentColor = PrimaryBlue,
                    disabledContentColor = TextTertiary
                )
            ) {
                Text(S.checkUpdates, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            if (state.phase in setOf("available", "download_failed")) {
                Button(
                    onClick = { updates.download(context) },
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = TextOnPrimary
                    )
                ) {
                    Text(S.downloadUpdate, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (state.phase in setOf("ready", "permission_required", "install_failed")) {
                Button(
                    onClick = { updates.install(context) },
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = TextOnPrimary
                    )
                ) {
                    Text(S.installUpdate, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            TextButton(
                onClick = {
                    val sourceUrl = state.release?.releaseUrl?.takeIf { it.startsWith("https://") } ?: UpdatePolicy.SOURCE
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(sourceUrl))) }
                },
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Text(S.downloadSource, fontSize = 12.sp, color = TextSecondary)
            }
        }

        if (!state.release?.notes.isNullOrBlank()) {
            TextButton(
                onClick = { notesVisible = !notesVisible },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(S.releaseNotes, fontSize = 12.sp, color = PrimaryBlue)
            }
            if (notesVisible) {
                Text(
                    text = state.release!!.notes,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )
            }
        }
    }
}
