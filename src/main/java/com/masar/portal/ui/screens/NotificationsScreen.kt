package com.masar.portal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masar.portal.MasarApp
import com.masar.portal.i18n.LocalLang
import com.masar.portal.i18n.t
import com.masar.portal.model.NotificationItem
import com.masar.portal.network.MasarApi
import com.masar.portal.ui.theme.*
import java.time.LocalDate

/** صندوق الإشعارات: رفع ملفات المشرف، قرارات الطلبات، رسائل، إعلانات */
@Composable
fun NotificationsScreen(baseUrl: String, nid: String, token: String, seenId: Int, onSeen: (Int) -> Unit,
                        needPermission: Boolean, onEnable: () -> Unit, onOpen: (String) -> Unit) {
    val lang = LocalLang.current
    var items by remember { mutableStateOf<List<NotificationItem>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    val firstSeen = remember { seenId }
    val api = remember(baseUrl, lang) { MasarApi(baseUrl, lang) }
    suspend fun load() {
        val r = api.fetchNotifications(nid, token)
        if (r.ok) { items = r.notifications; r.notifications.maxOfOrNull { it.id }?.let(onSeen) }
        loaded = true
    }
    LaunchedEffect(Unit) { load() }
    LaunchedEffect(Unit) { MasarApp.instance.pushEvents.collect { load() } }

    val today = LocalDate.now().toString()
    val lblToday = t("today"); val lblEarlier = t("earlier")
    LazyColumn(Modifier.fillMaxSize().background(Ink), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text(t("notifications"), style = MaterialTheme.typography.headlineLarge, color = TxtPrimary, fontWeight = FontWeight.ExtraBold) }
        if (needPermission) item {
            Surface(shape = RoundedCornerShape(16.dp), color = Brand.copy(alpha = .12f)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t("notif_perm"), color = TxtPrimary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = onEnable, contentPadding = PaddingValues(horizontal = 14.dp)) { Text(t("enable")) }
                }
            }
        }
        if (loaded && items.isEmpty()) item {
            Text("🔔\n" + t("notif_empty"), color = TxtDim, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 60.dp))
        }
        val (todays, older) = items.partition { (it.created_at ?: "").startsWith(today) }
        listOf(lblToday to todays, lblEarlier to older).forEach { (title, list) ->
            if (list.isNotEmpty()) {
                item { Text(title, color = TxtDim, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp)) }
                items(list, key = { it.id }) { n -> NotifRow(n, unread = n.id > firstSeen, onClick = {
                    onOpen(when (n.kind) { "chat" -> "chat"; "request_approved", "request_rejected", "supervisor_action" -> "services"; "upload" -> "home"; else -> "" })
                }) }
            }
        }
    }
}

@Composable
private fun NotifRow(n: NotificationItem, unread: Boolean, onClick: () -> Unit) {
    val icon = when (n.kind) {
        "upload" -> "📋"; "request_approved" -> "✅"; "request_rejected" -> "❌"; "chat" -> "💬"
        "supervisor_action" -> "📩"; "announcement", "broadcast" -> "📣"; "test" -> "🔔"; else -> "🔔"
    }
    Surface(onClick = onClick, shape = RoundedCornerShape(18.dp), color = Ink2,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (unread) Brand.copy(alpha = .35f) else LineDim)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Ink3), contentAlignment = Alignment.Center) { Text(icon, fontSize = 18.sp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(n.title, color = TxtPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                if (!n.body.isNullOrBlank()) Text(n.body, color = TxtSoft, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp))
                Text(n.created_at?.take(16) ?: "", color = TxtDim, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
            }
            if (unread) Box(Modifier.padding(top = 4.dp).size(9.dp).clip(CircleShape).background(Brand))
        }
    }
}
