package com.nexalarm.app.service

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.nexalarm.app.data.AiDeviceRepository
import com.nexalarm.app.data.SyncLifecyclePolicy

class AiMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        if (message.data["type"] == "alarm_sync") AiDeviceRepository.enqueue(applicationContext)
    }

    override fun onNewToken(token: String) {
        val prefs = getSharedPreferences("ai_device", MODE_PRIVATE)
        val previousToken = prefs.getString("fcm_token", null)
        if (SyncLifecyclePolicy.shouldEnqueueForFcmToken(previousToken, token)) {
            prefs.edit().putString("fcm_token", token).apply()
            AiDeviceRepository.enqueue(applicationContext)
        }
    }
}
