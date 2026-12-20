package com.masar.portal.push

import android.os.Build
import com.google.firebase.messaging.FirebaseMessaging
import com.masar.portal.BuildConfig
import com.masar.portal.MasarApp
import com.masar.portal.network.MasarApi
import kotlinx.coroutines.tasks.await

/** تسجيل جهاز المندوب في Firebase والخادم */
object PushManager {

    /** بعد الدخول وعند كل فتح للتطبيق: احصل على التوكن، سجّله في الخادم، واشترك في موضوع كل المناديب */
    suspend fun register(app: MasarApp) {
        val s = app.session.snapshot()
        if (!s.isLoggedIn) return
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            app.session.saveFcmToken(token)
            MasarApi(s.baseUrl!!, s.lang.ifBlank { "ar" }).registerDevice(
                s.nid!!, s.token!!, token, BuildConfig.VERSION_NAME,
                "${Build.MANUFACTURER} ${Build.MODEL}".take(80), s.lang.ifBlank { "ar" })
            FirebaseMessaging.getInstance().subscribeToTopic(MasarApp.TOPIC_ALL).await()
        } catch (_: Exception) { /* Firebase غير متاح مؤقتاً — يُعاد عند الفتح التالي */ }
    }

    /** عند تسجيل الخروج: لا تصل إشعارات هذا المندوب لهذا الجهاز */
    suspend fun unregister(app: MasarApp) {
        val s = app.session.snapshot()
        try {
            val token = app.session.fcmToken()
            if (s.isLoggedIn && token != null) MasarApi(s.baseUrl!!).unregisterDevice(s.nid!!, s.token!!, token)
            FirebaseMessaging.getInstance().unsubscribeFromTopic(MasarApp.TOPIC_ALL).await()
        } catch (_: Exception) {}
    }
}
