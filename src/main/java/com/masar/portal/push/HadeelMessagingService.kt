package com.masar.portal.push

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.masar.portal.MainActivity
import com.masar.portal.MasarApp
import com.masar.portal.R
import com.masar.portal.network.MasarApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * استقبال إشعارات Firebase:
 *  • رفع المشرف لملف جديد (لكل المناديب)
 *  • رسالة من المشرف في المحادثة
 *  • اعتماد/رفض طلب المندوب
 * عندما يكون التطبيق في الخلفية يعرض النظام الإشعار تلقائياً، وعند فتحه نعرضه نحن.
 */
class HadeelMessagingService : FirebaseMessagingService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        val app = application as MasarApp
        scope.launch {
            app.session.saveFcmToken(token)
            val s = app.session.snapshot()
            if (s.isLoggedIn) MasarApi(s.baseUrl!!).registerDevice(
                s.nid!!, s.token!!, token, com.masar.portal.BuildConfig.VERSION_NAME,
                "${Build.MANUFACTURER} ${Build.MODEL}".take(80), s.lang.ifBlank { "ar" })
        }
    }

    override fun onMessageReceived(msg: RemoteMessage) {
        val app = application as MasarApp
        val data = msg.data
        val kind = data["kind"] ?: "general"
        app.emitPush(kind)
        // المحادثة مفتوحة أمام المندوب → لا داعي لإشعار
        if (kind == "chat" && app.chatOpen) return
        val title = msg.notification?.title ?: data["title"] ?: getString(R.string.app_name)
        val body = msg.notification?.body ?: data["body"] ?: ""
        show(title, body, data["screen"] ?: screenFor(kind))
    }

    private fun screenFor(kind: String) = when (kind) {
        "chat" -> "chat"
        "request_approved", "request_rejected", "supervisor_action" -> "requests"
        "upload" -> "home"
        else -> "notifications"
    }

    private fun show(title: String, body: String, screen: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("screen", screen)
        }
        val pi = PendingIntent.getActivity(this, screen.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(this, MasarApp.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_hadeel)
            .setColor(0xFFF5C518.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try { NotificationManagerCompat.from(this).notify((System.currentTimeMillis() % 100000).toInt(), n) } catch (_: SecurityException) {}
    }
}
