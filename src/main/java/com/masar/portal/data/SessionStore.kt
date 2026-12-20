package com.masar.portal.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "masar_prefs")

/** الجلسة المحفوظة: الرابط، التوكن، اللغة، توكن Firebase، آخر إشعار مقروء */
class SessionStore(private val context: Context) {
    companion object {
        private val KEY_BASE_URL = stringPreferencesKey("base_url")
        private val KEY_TOKEN    = stringPreferencesKey("token")
        private val KEY_NID      = stringPreferencesKey("national_id")
        private val KEY_NAME     = stringPreferencesKey("driver_name")
        private val KEY_CID      = stringPreferencesKey("courier_id")
        private val KEY_LANG     = stringPreferencesKey("lang")
        private val KEY_FCM      = stringPreferencesKey("fcm_token")
        private val KEY_NOTIF    = intPreferencesKey("notif_seen")
    }

    val langFlow: Flow<String> = context.dataStore.data.map { it[KEY_LANG] ?: "" }
    val notifSeenFlow: Flow<Int> = context.dataStore.data.map { it[KEY_NOTIF] ?: 0 }

    suspend fun saveBaseUrl(url: String) { context.dataStore.edit { it[KEY_BASE_URL] = url } }
    suspend fun saveLang(lang: String) { context.dataStore.edit { it[KEY_LANG] = lang } }
    suspend fun saveFcmToken(t: String) { context.dataStore.edit { it[KEY_FCM] = t } }
    suspend fun fcmToken(): String? = context.dataStore.data.first()[KEY_FCM]
    suspend fun saveNotifSeen(id: Int) { context.dataStore.edit { it[KEY_NOTIF] = id } }

    suspend fun saveLogin(token: String, nid: String, name: String, cid: String) {
        context.dataStore.edit { p ->
            p[KEY_TOKEN] = token; p[KEY_NID] = nid; p[KEY_NAME] = name; p[KEY_CID] = cid
        }
    }

    suspend fun clearLogin() {
        context.dataStore.edit { p ->
            p.remove(KEY_TOKEN); p.remove(KEY_NID); p.remove(KEY_NAME); p.remove(KEY_CID); p.remove(KEY_NOTIF)
        }
    }

    suspend fun clearAll() {
        val lang = context.dataStore.data.first()[KEY_LANG]
        context.dataStore.edit { it.clear(); if (lang != null) it[KEY_LANG] = lang }
    }

    suspend fun snapshot(): Session {
        val p = context.dataStore.data.first()
        return Session(p[KEY_BASE_URL], p[KEY_TOKEN], p[KEY_NID], p[KEY_NAME], p[KEY_CID], p[KEY_LANG] ?: "")
    }
}

data class Session(
    val baseUrl: String?,
    val token: String?,
    val nid: String?,
    val name: String?,
    val cid: String?,
    val lang: String = "",
) {
    val isLoggedIn get() = !baseUrl.isNullOrBlank() && !token.isNullOrBlank() && !nid.isNullOrBlank()
}
