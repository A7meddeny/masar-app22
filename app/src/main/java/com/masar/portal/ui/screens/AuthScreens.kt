package com.masar.portal.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.masar.portal.R
import com.masar.portal.i18n.LocalLang
import com.masar.portal.i18n.t
import com.masar.portal.i18n.tf
import com.masar.portal.model.LoginDriver
import com.masar.portal.network.MasarApi
import com.masar.portal.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun brandFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Brand, unfocusedBorderColor = Ink4, focusedLabelColor = Brand,
    cursorColor = Brand, focusedContainerColor = Ink3, unfocusedContainerColor = Ink3,
)

@Composable
private fun AuthShell(onLang: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onLang) { Text(if (LocalLang.current == "en") "🌐 عربي" else "🌐 English", color = TxtSoft) }
        }
        Spacer(Modifier.height(36.dp))
        Image(painterResource(R.drawable.hadeel_logo), contentDescription = null, modifier = Modifier.size(96.dp))
        Spacer(Modifier.height(14.dp))
        Text(t("app_name"), style = MaterialTheme.typography.headlineLarge, color = TxtPrimary, fontWeight = FontWeight.ExtraBold)
        Text(t("app_sub"), style = MaterialTheme.typography.bodyMedium, color = Brand)
        Spacer(Modifier.height(30.dp))
        content()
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
    val invalid = t("setup_invalid")
    AuthShell(onLang) {
        Text(t("setup_title"), style = MaterialTheme.typography.titleLarge, color = TxtPrimary, textAlign = TextAlign.Center)
        Text(t("setup_sub"), style = MaterialTheme.typography.bodySmall, color = TxtDim, textAlign = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(url, { url = it.trim(); err = null }, singleLine = true, label = { Text(t("server_link")) },
            placeholder = { Text(t("setup_hint")) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), colors = brandFieldColors())
        err?.let { Spacer(Modifier.height(8.dp)); Text(it, color = Red, style = MaterialTheme.typography.bodySmall) }
        Spacer(Modifier.height(18.dp))
        val unreachable = t("setup_unreachable")
        Button(
            onClick = {
                var u = url.trim().trimEnd('/')
                if (u.isBlank() || !u.contains('.')) { err = invalid; return@Button }
                if (!u.startsWith("http")) u = "https://$u"
                busy = true
                scope.launch {
                    val (ok, e) = MasarApi(u, lang).pingWithError()
                    busy = false
                    if (ok) onConfigured(u) else err = unreachable.replace("{e}", e)
                }
            },
            enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp),
        ) { if (busy) CircularProgressIndicator(color = OnBrand, modifier = Modifier.size(22.dp)) else Text(t("continue"), fontWeight = FontWeight.Bold) }
    }
}

/** تسجيل الدخول برقم الإقامة وكلمة المرور */
@Composable
fun LoginScreen(baseUrl: String, onLogin: (String, LoginDriver) -> Unit, onChangeSite: () -> Unit, onLang: () -> Unit) {
    var nid by remember { mutableStateOf("") }
    var pwd by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val lang = LocalLang.current
    val fill = t("fill_all")
    AuthShell(onLang) {
        Text(t("login_title"), style = MaterialTheme.typography.titleLarge, color = TxtPrimary)
        Text(t("login_sub"), style = MaterialTheme.typography.bodySmall, color = TxtDim, textAlign = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(nid, { nid = it.filter { c -> c.isDigit() }; err = null }, singleLine = true, label = { Text(t("iqama")) },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = brandFieldColors())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(pwd, { pwd = it; err = null }, singleLine = true, label = { Text(t("password")) },
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), colors = brandFieldColors())
        err?.let { Spacer(Modifier.height(8.dp)); Text(it, color = Red, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center) }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                if (nid.isBlank() || pwd.isBlank()) { err = fill; return@Button }
                busy = true
                scope.launch {
                    val r = MasarApi(baseUrl, lang).login(nid, pwd)
                    busy = false
                    if (r.ok && r.token != null && r.driver != null) onLogin(r.token, r.driver) else err = r.error ?: "Error"
                }
            },
            enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp),
        ) { if (busy) CircularProgressIndicator(color = OnBrand, modifier = Modifier.size(22.dp)) else Text(t("sign_in"), fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onChangeSite) { Text("⚙️ " + t("server_link") + ": " + baseUrl.removePrefix("https://").removePrefix("http://"), color = TxtDim, style = MaterialTheme.typography.bodySmall) }
    }
}
