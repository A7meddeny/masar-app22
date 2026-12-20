package com.masar.portal.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masar.portal.R
import com.masar.portal.i18n.LocalLang
import com.masar.portal.i18n.isEn
import com.masar.portal.i18n.t
import com.masar.portal.model.LoginDriver
import com.masar.portal.network.MasarApi
import com.masar.portal.ui.components.*
import com.masar.portal.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun brandFieldColors() = brandFieldColorsRound()

/** تصحيح الرابط وفحصه */
private suspend fun checkUrl(raw: String, lang: String): Pair<String?, String?> {
    var u = raw.trim().trimEnd('/')
    if (u.isBlank() || !u.contains('.')) return null to "invalid"
    if (!u.startsWith("http")) u = "https://$u"
    val (ok, e) = MasarApi(u, lang).pingWithError()
    return if (ok) u to null else null to e
}

@Composable
private fun AuthShell(onLang: () -> Unit, footer: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 24.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { LangToggle(isEn(), onLang) }
        Spacer(Modifier.height(40.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(96.dp).heroGlow(28.dp), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.hadeel_logo), contentDescription = null, modifier = Modifier.size(60.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text(t("app_name"), style = MaterialTheme.typography.headlineLarge, color = TxtPrimary)
            Text(t("app_tagline"), fontSize = 14.sp, color = Brand)
        }
        Spacer(Modifier.height(40.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
        if (footer != null) { Spacer(Modifier.height(32.dp)); Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { footer() } }
    }
}

/** أول تشغيل: رابط نظام الشركة */
@Composable
fun SetupScreen(onConfigured: (String) -> Unit, onLang: () -> Unit) {
    var url by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val lang = LocalLang.current
    val invalid = t("setup_invalid"); val unreachable = t("setup_unreachable")
    AuthShell(onLang) {
        Column { Text(t("setup_title"), style = MaterialTheme.typography.headlineMedium, color = TxtPrimary)
            Spacer(Modifier.height(4.dp)); Text(t("setup_sub"), fontSize = 14.sp, color = TxtDim) }
        HField(t("server_link"), url, { url = it.trim(); err = null }, icon = R.drawable.lc_globe, placeholder = t("setup_hint"), keyboard = KeyboardType.Uri)
        err?.let { Text(it, color = Red, fontSize = 12.sp) }
        PrimaryButton(t("continue"), enabled = url.isNotBlank(), loading = busy) {
            busy = true
            scope.launch {
                val (u, e) = checkUrl(url, lang); busy = false
                if (u != null) onConfigured(u) else err = if (e == "invalid") invalid else unreachable.replace("{e}", e ?: "")
            }
        }
    }
}

/** تسجيل الدخول — مطابق لشاشة Lovable */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(baseUrl: String, onLogin: (String, LoginDriver) -> Unit, onChangeSite: (String) -> Unit, onLang: () -> Unit) {
    var nid by remember { mutableStateOf("") }
    var pwd by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var sheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val lang = LocalLang.current
    AuthShell(onLang, footer = {
        Row(Modifier.clickable { sheet = true }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Lc(R.drawable.lc_settings, TxtDim, 14.dp); Spacer(Modifier.width(6.dp))
            Text(t("server_link"), fontSize = 12.sp, color = TxtDim)
        }
    }) {
        Column { Text(t("login_title"), style = MaterialTheme.typography.headlineMedium, color = TxtPrimary)
            Spacer(Modifier.height(4.dp)); Text(t("login_sub"), fontSize = 14.sp, color = TxtDim) }
        HField(t("iqama"), nid, { nid = it.filter(Char::isDigit); err = null }, icon = R.drawable.lc_id_card, keyboard = KeyboardType.Number)
        HField(t("password"), pwd, { pwd = it; err = null }, icon = R.drawable.lc_lock, password = true)
        err?.let { Text(it, color = Red, fontSize = 13.sp) }
        Spacer(Modifier.height(4.dp))
        PrimaryButton(t("sign_in"), enabled = nid.isNotBlank() && pwd.isNotBlank(), loading = busy) {
            busy = true
            scope.launch {
                val r = MasarApi(baseUrl, lang).login(nid, pwd); busy = false
                if (r.ok && r.token != null && r.driver != null) onLogin(r.token, r.driver) else err = r.error ?: "Error"
            }
        }
    }
    if (sheet) {
        var url by remember { mutableStateOf(baseUrl.removePrefix("https://").removePrefix("http://")) }
        var e2 by remember { mutableStateOf<String?>(null) }
        var b2 by remember { mutableStateOf(false) }
        val unreachable = t("setup_unreachable"); val invalid = t("setup_invalid")
        ModalBottomSheet(onDismissRequest = { sheet = false }, containerColor = Ink2) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(t("server_link"), style = MaterialTheme.typography.titleLarge, color = TxtPrimary)
                HField("URL", url, { url = it.trim(); e2 = null }, keyboard = KeyboardType.Uri)
                Text(t("server_hint"), fontSize = 12.sp, color = TxtDim)
                e2?.let { Text(it, color = Red, fontSize = 12.sp) }
                PrimaryButton(t("save"), loading = b2) {
                    b2 = true
                    scope.launch {
                        val (u, e) = checkUrl(url, lang); b2 = false
                        if (u != null) { sheet = false; onChangeSite(u) } else e2 = if (e == "invalid") invalid else unreachable.replace("{e}", e ?: "")
                    }
                }
            }
        }
    }
}
