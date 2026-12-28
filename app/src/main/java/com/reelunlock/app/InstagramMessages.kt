package com.reelunlock.app

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class InstagramMessages : NotificationListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != "com.instagram.android" || sbn.notification.category != Notification.CATEGORY_MESSAGE ||
            sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        scope.launch {
            if (settings.data.first()[monitorKey] != true) return@launch
            val extras = sbn.notification.extras
            val sender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.removePrefix("@") ?: return@launch
            if (!Regex("[A-Za-z0-9._]{1,30}").matches(sender)) return@launch
            val dao = Library.get(this@InstagramMessages).requests()
            val match = dao.pending(sender).singleOrNull() ?: return@launch
            val preview = extras.getCharSequence(Notification.EXTRA_TEXT)?.take(320)?.toString().orEmpty()
            if (preview.isNotBlank()) dao.suggest(match.id, preview)
        }
    }
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}
