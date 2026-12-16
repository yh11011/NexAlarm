package com.nexalarm.app.ui.components

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.ui.theme.isAppEnglish
import kotlinx.coroutines.delay

@Composable
fun rememberCountdownText(alarms: List<AlarmEntity>, folders: List<FolderEntity> = emptyList()): String {
    val context = LocalContext.current
    val scheduler = remember(context) { AlarmScheduler(context) }
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) { delay(30_000L); tick++ }
    }
    val english = isAppEnglish
    return remember(alarms, folders, tick, english) {
        val now = System.currentTimeMillis()
        val disabledFolderIds = folders.filter { !it.isEnabled }.map { it.id }.toSet()
        val next = alarms
            .filter { it.isEnabled && (it.folderId == null || it.folderId !in disabledFolderIds) }
            .mapNotNull { alarm ->
                val trigger = scheduler.getNextTriggerTime(alarm)
                if (trigger > now) alarm to trigger else null
            }
            .minByOrNull { it.second }
            ?.first
        if (next == null) "" else scheduler.getTimeUntilText(next, english)
    }
}
