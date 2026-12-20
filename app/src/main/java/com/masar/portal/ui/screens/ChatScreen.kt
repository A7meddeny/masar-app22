package com.masar.portal.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masar.portal.MasarApp
import com.masar.portal.R
import com.masar.portal.i18n.LocalLang
import com.masar.portal.i18n.t
import com.masar.portal.model.ChatMessage
import com.masar.portal.network.MasarApi
import com.masar.portal.ui.components.Lc
import com.masar.portal.ui.components.brandFieldColorsRound
import com.masar.portal.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

/** المحادثة مع المشرف — تتحدث كل 5 ثوانٍ وفوراً عند وصول إشعار */
@Composable
fun ChatScreen(baseUrl: String, nid: String, token: String, onMessages: (List<ChatMessage>) -> Unit) {
    val app = MasarApp.instance
    val lang = LocalLang.current
    var msgs by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var canReply by remember { mutableStateOf(true) }
    var loaded by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val api = remember(baseUrl, lang) { MasarApi(baseUrl, lang) }

    suspend fun load() {
        val r = api.fetchChat(nid, token)
        if (r.ok) { msgs = r.messages; canReply = r.can_reply; onMessages(r.messages) }
        loaded = true
    }

    DisposableEffect(Unit) { app.chatOpen = true; onDispose { app.chatOpen = false } }
    LaunchedEffect(Unit) { while (true) { load(); delay(5000) } }
    LaunchedEffect(Unit) { app.pushEvents.collect { if (it == "chat") load() } }
    LaunchedEffect(msgs.size) { if (msgs.isNotEmpty()) list.animateScrollToItem(msgs.size - 1) }

    Column(Modifier.fillMaxSize().background(Ink)) {
        // الرأس
        Row(Modifier.fillMaxWidth().background(Ink2).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                Box(Modifier.size(44.dp).clip(CircleShape).background(Ink3), contentAlignment = Alignment.Center) {
                    Image(painterResource(R.drawable.hadeel_logo), null, Modifier.size(28.dp))
                }
                Box(Modifier.align(Alignment.BottomEnd).size(12.dp).clip(CircleShape).background(Green).border(2.dp, Ink2, CircleShape))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(t("supervisor"), color = TxtPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp, fontFamily = Tajawal)
                Text(t("online"), color = Green, fontSize = 12.sp)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(LineDim))

        LazyColumn(state = list, modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (loaded && msgs.isEmpty()) item {
                Text(t("chat_empty"), color = TxtDim, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 60.dp))
            }
            var lastDay = ""
            val today = LocalDate.now().toString()
            val yest = LocalDate.now().minusDays(1).toString()
            items(msgs.map { m -> val d = dayOf(m.created_at); val sep = if (d != lastDay) d else null; lastDay = d; m to sep }, key = { it.first.id }) { (m, sep) ->
                Column(Modifier.fillMaxWidth()) {
                    if (sep != null) Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                        Text(when (sep) { today -> t("today"); yest -> t("yesterday"); else -> sep }, color = TxtDim,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(Ink3).padding(horizontal = 12.dp, vertical = 3.dp))
                    }
                    Bubble(m)
                }
            }
        }

        err?.let { Text(it, color = Red, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp)) }
        if (canReply) {
            Row(Modifier.fillMaxWidth().background(Ink2).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(draft, { draft = it; err = null }, placeholder = { Text(t("type_msg"), fontSize = 14.sp, color = TxtDim) }, maxLines = 4,
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp), shape = RoundedCornerShape(50), colors = brandFieldColorsRound(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TxtPrimary, textDirection = TextDirection.Content))
                Spacer(Modifier.width(8.dp))
                val canSend = draft.isNotBlank() && !sending
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(if (canSend) Brand else Brand.copy(alpha = .4f))
                        .clickable(enabled = canSend) {
                            val text = draft.trim()
                            sending = true
                            scope.launch {
                                val r = api.sendChat(nid, token, text)
                                sending = false
                                if (r.ok) { draft = ""; load() } else err = r.error
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) { Lc(com.masar.portal.R.drawable.lc_send_horizontal, OnBrand, 20.dp, mirrorRtl = true) }
            }
        } else if (loaded) {
            Text(t("chat_readonly"), color = TxtDim, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth().background(Ink2).padding(14.dp))
        }
    }
}

@Composable
private fun Bubble(m: ChatMessage) {
    val mine = m.mine || m.sender == "driver"
    Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(
            Modifier.fillMaxWidth(0.82f).wrapContentWidth(if (mine) Alignment.End else Alignment.Start)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = if (mine) 18.dp else 4.dp, bottomEnd = if (mine) 4.dp else 18.dp))
                .background(if (mine) Brand else Ink2)
                .then(if (mine) Modifier else Modifier.border(1.dp, LineDim, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)))
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            m.body.split("\n\n").forEach { p ->
                Text(p, color = if (mine) OnBrand else TxtPrimary, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content, lineHeight = 22.sp),
                    modifier = Modifier.padding(vertical = 1.dp))
            }
            Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                if (!mine && !m.user_name.isNullOrBlank()) Text(m.user_name + " · ", color = TxtDim, style = MaterialTheme.typography.labelSmall)
                Text(hhmm(m.created_at), color = if (mine) OnBrand.copy(alpha = .7f) else TxtDim, fontSize = 10.sp)
                if (mine) { Spacer(Modifier.width(4.dp)); Lc(if (m.read_at != null) com.masar.portal.R.drawable.lc_check_check else com.masar.portal.R.drawable.lc_check, OnBrand.copy(alpha = .7f), 14.dp) }
            }
        }
    }
}
