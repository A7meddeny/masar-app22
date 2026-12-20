package com.masar.portal

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.masar.portal.data.Session
import com.masar.portal.i18n.t
import com.masar.portal.model.ChatMessage
import com.masar.portal.model.MeResponse
import com.masar.portal.model.UiSettings
import com.masar.portal.network.MasarApi
import com.masar.portal.push.PushManager
import com.masar.portal.ui.screens.*
import com.masar.portal.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val app get() = application as MasarApp
    /** الشاشة المطلوبة من الإشعار (chat / requests / home / notifications) */
    private val pendingScreen = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingScreen.value = intent?.getStringExtra("screen")
        setContent { AppRoot() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra("screen")?.let { pendingScreen.value = it }
    }

    @Composable
    private fun AppRoot() {
        val scope = rememberCoroutineScope()
        var session by remember { mutableStateOf<Session?>(null) }
        val storedLang by app.session.langFlow.collectAsState(initial = "")
        val sysLang = if (java.util.Locale.getDefault().language == "ar") "ar" else "en"
        val lang = storedLang.ifBlank { sysLang }

        LaunchedEffect(Unit) { session = app.session.snapshot() }
        val toggleLang: () -> Unit = { scope.launch { app.session.saveLang(if (lang == "en") "ar" else "en"); session = app.session.snapshot() } }

        MasarTheme(lang) {
            val s = session
            when {
                s == null -> Box(Modifier.fillMaxSize().background(Ink), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Brand) }
                s.baseUrl.isNullOrBlank() -> SetupScreen(onConfigured = { url ->
                    scope.launch { app.session.saveBaseUrl(url); session = app.session.snapshot() }
                }, onLang = toggleLang)
                !s.isLoggedIn -> LoginScreen(
                    baseUrl = s.baseUrl,
                    onLogin = { token, drv ->
                        scope.launch {
                            app.session.saveLogin(token, drv.national_id, drv.name, drv.courier_id)
                            if (storedLang.isBlank()) app.session.saveLang(lang)
                            session = app.session.snapshot()
                            PushManager.register(app)
                        }
                    },
                    onChangeSite = { url -> scope.launch { app.session.saveBaseUrl(url); session = app.session.snapshot() } },
                    onLang = toggleLang,
                )
                else -> MainShell(s.copy(lang = lang), lang, toggleLang, onLogout = {
                    scope.launch {
                        PushManager.unregister(app)
                        app.session.clearLogin()
                        session = app.session.snapshot()
                    }
                })
            }
        }
    }

    private enum class Tab { Home, Services, Chat, Notifications, Profile }

    @Composable
    private fun MainShell(session: Session, lang: String, onToggleLang: () -> Unit, onLogout: () -> Unit) {
        val ctx = LocalContext.current
        val scope = rememberCoroutineScope()
        val baseUrl = session.baseUrl!!; val nid = session.nid!!; val token = session.token!!
        var tab by rememberSaveable { mutableStateOf(Tab.Home) }
        var sub by remember { mutableStateOf<String?>(null) }   // شاشة فرعية: iforms / pdf
        var me by remember { mutableStateOf<MeResponse?>(null) }
        var loading by remember { mutableStateOf(true) }
        var loadError by remember { mutableStateOf<String?>(null) }
        var refresh by remember { mutableIntStateOf(0) }
        var chatUnread by remember { mutableIntStateOf(0) }
        var notifLast by remember { mutableIntStateOf(0) }
        var lastSupMsg by remember { mutableStateOf<ChatMessage?>(null) }
        val notifSeen by app.session.notifSeenFlow.collectAsState(initial = Int.MAX_VALUE)
        val api = remember(baseUrl, lang) { MasarApi(baseUrl, lang) }

        // إذن الإشعارات (Android 13+)
        fun hasNotifPerm() = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        var notifPerm by remember { mutableStateOf(hasNotifPerm()) }
        val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifPerm = it }
        val askPerm: () -> Unit = { if (Build.VERSION.SDK_INT >= 33) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }

        LaunchedEffect(Unit) {
            if (!notifPerm) askPerm()
            PushManager.register(app)
        }

        // بيانات المندوب
        LaunchedEffect(refresh) {
            loading = true
            val r = api.fetchMe(nid, token)
            if (!r.ok && ((r.error ?: "").contains("الجلسة منتهية") || (r.error ?: "").contains("Session expired"))) { onLogout(); return@LaunchedEffect }
            if (r.ok) {
                me = r; loadError = null; chatUnread = r.chat_unread ?: 0; notifLast = r.notif_last_id ?: 0
            } else loadError = r.error
            loading = false
            // آخر رسالة من المشرف للرئيسية
            val c = api.fetchChatPeek(nid, token)
            if (c != null) lastSupMsg = c
        }

        // تحديث الشارات عند العودة للتطبيق وعند وصول إشعار
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        LaunchedEffect(lifecycle) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                notifPerm = hasNotifPerm()
                while (true) {
                    api.fetchBadges(nid, token)?.let { if (it.ok) { chatUnread = if (tab == Tab.Chat) 0 else it.chat_unread; notifLast = it.notif_last_id } }
                    delay(30_000)
                }
            }
        }
        LaunchedEffect(Unit) {
            app.pushEvents.collect { kind ->
                if (kind == "upload" || kind.startsWith("request") || kind == "supervisor_action") refresh++
                api.fetchBadges(nid, token)?.let { if (it.ok) { chatUnread = if (tab == Tab.Chat) 0 else it.chat_unread; notifLast = it.notif_last_id } }
            }
        }

        // فتح الشاشة المطلوبة من الإشعار
        val ps by pendingScreen
        LaunchedEffect(ps) {
            when (ps) {
                "chat" -> tab = Tab.Chat
                "requests", "services" -> tab = Tab.Services
                "notifications" -> tab = Tab.Notifications
                "home" -> { tab = Tab.Home; refresh++ }
            }
            if (ps != null) { sub = null; pendingScreen.value = null }
        }

        val ui = me?.ui ?: UiSettings()
        if (tab == Tab.Chat && !ui.tab_chat) tab = Tab.Home
        if (tab == Tab.Notifications && !ui.tab_notifications) tab = Tab.Home

        BackHandler(enabled = sub != null || tab != Tab.Home) { if (sub != null) sub = null else tab = Tab.Home }

        if (me?.account_status == "inactive") { InactiveScreen(onLogout); return }

        Scaffold(
            containerColor = Ink,
            bottomBar = {
                if (sub == null) {
                    val items = buildList {
                        add(Triple(Tab.Home, t("tab_home"), R.drawable.lc_house))
                        add(Triple(Tab.Services, t("tab_services"), R.drawable.lc_layout_grid))
                        if (ui.tab_chat) add(Triple(Tab.Chat, t("tab_chat"), R.drawable.lc_message_circle))
                        if (ui.tab_notifications) add(Triple(Tab.Notifications, t("tab_notifications"), R.drawable.lc_bell))
                        add(Triple(Tab.Profile, t("tab_profile"), R.drawable.lc_user))
                    }
                    Column(Modifier.fillMaxWidth().background(Ink.copy(alpha = 0.97f)).navigationBarsPadding()) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(LineDim))
                        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            items.forEach { (tb, label, icon) ->
                                val badge = when (tb) {
                                    Tab.Chat -> chatUnread
                                    Tab.Notifications -> if (notifLast > notifSeen) 1 else 0
                                    Tab.Services -> me?.iforms_count ?: 0
                                    else -> 0
                                }
                                val sel = tab == tb
                                val c = if (sel) Brand else TxtDim
                                Column(
                                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp))
                                        .clickable { tab = tb; sub = null; if (tb == Tab.Chat) chatUnread = 0 },
                                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                                ) {
                                    Box {
                                        com.masar.portal.ui.components.Lc(icon, c, 22.dp)
                                        if (badge > 0) {
                                            val dot = tb == Tab.Notifications
                                            Box(Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-6).dp)
                                                .defaultMinSize(minWidth = if (dot) 8.dp else 16.dp, minHeight = if (dot) 8.dp else 16.dp)
                                                .clip(CircleShape).background(Brand).padding(horizontal = if (dot) 0.dp else 4.dp),
                                                contentAlignment = Alignment.Center) {
                                                if (!dot) Text(if (badge > 9) "9+" else "$badge", color = OnBrand, fontSize = 10.sp, fontWeight = FontWeight.Bold, lineHeight = 12.sp)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(label, color = c, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            },
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize().background(Ink)) {
                when {
                    sub == "iforms" -> SubPage(onBack = { sub = null; refresh++ }) { com.masar.portal.ui.screens.IFormsScreen(baseUrl, nid, token) }
                    sub == "pdf" -> com.masar.portal.ui.screens.PdfFormsScreen(baseUrl, nid, token, onBack = { sub = null })
                    tab == Tab.Home -> HomeScreen(me, session.name ?: "", loading, loadError, lastSupMsg, chatUnread,
                        onOpenChat = { tab = Tab.Chat; chatUnread = 0 }, onRefresh = { refresh++ })
                    tab == Tab.Services -> ServicesScreen(baseUrl, nid, token, me, onSubmitted = { refresh++ },
                        onOpenForms = { pdf -> sub = if (pdf) "pdf" else "iforms" })
                    tab == Tab.Chat -> ChatScreen(baseUrl, nid, token, onMessages = { list ->
                        list.lastOrNull { it.sender == "admin" }?.let { lastSupMsg = it }; chatUnread = 0 })
                    tab == Tab.Notifications -> NotificationsScreen(baseUrl, nid, token, notifSeen,
                        onSeen = { id -> scope.launch { if (id > notifSeen || notifSeen == Int.MAX_VALUE) app.session.saveNotifSeen(id) } },
                        needPermission = !notifPerm, onEnable = askPerm,
                        onOpen = { s -> when (s) { "chat" -> tab = Tab.Chat; "services" -> tab = Tab.Services; "home" -> tab = Tab.Home } })
                    else -> ProfileScreen(baseUrl, me, session.name ?: "", notifPerm, askPerm, onToggleLang, onLogout)
                }
            }
        }
    }

    @Composable
    private fun SubPage(onBack: () -> Unit, content: @Composable () -> Unit) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { com.masar.portal.ui.components.Lc(R.drawable.lc_arrow_right, TxtPrimary, 22.dp, mirrorRtl = true) }
                Text(t("svc_forms"), color = TxtPrimary, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.weight(1f)) { content() }
        }
    }

    @Composable
    private fun InactiveScreen(onLogout: () -> Unit) {
        Column(
            Modifier.fillMaxSize().background(Ink).padding(24.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("🚫", style = MaterialTheme.typography.displayLarge)
            Spacer(Modifier.height(16.dp))
            Text(t("acc_off_title"), style = MaterialTheme.typography.headlineSmall, color = Red, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(t("acc_off_body"), color = TxtSoft, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text(t("sign_out"), color = TxtPrimary) }
        }
    }
}
