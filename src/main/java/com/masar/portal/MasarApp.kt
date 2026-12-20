package com.masar.portal

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.masar.portal.data.SessionStore
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class MasarApp : Application() {
    lateinit var session: SessionStore
        private set

    /** حدث وصول إشعار أثناء فتح التطبيق → تحديث الشارات/المحادثة فوراً */
    private val _pushEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val pushEvents = _pushEvents.asSharedFlow()
    fun emitPush(kind: String) { _pushEvents.tryEmit(kind) }

    /** هل الواجهة ظاهرة الآن؟ (لعدم تكرار إشعار المحادثة وهي مفتوحة) */
    @Volatile var chatOpen: Boolean = false

    override fun onCreate() {
        super.onCreate()
        instance = this
        session = SessionStore(this)
        createChannel()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel(CHANNEL_ID, getString(R.string.channel_main), NotificationManager.IMPORTANCE_HIGH).apply {
                description = "رسائل المشرف، قرارات الطلبات، وتحديثات البيانات"
                enableVibration(true)
            }
            nm.createNotificationChannel(ch)
        }
    }

    companion object {
        const val CHANNEL_ID = "hadeel_main"
        const val TOPIC_ALL = "hadeel_drivers"
        lateinit var instance: MasarApp
            private set
    }
}
