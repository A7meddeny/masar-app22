package com.masar.portal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.masar.portal.BuildConfig
import com.masar.portal.i18n.isEn
import com.masar.portal.i18n.t
import com.masar.portal.i18n.tf
import com.masar.portal.model.MeResponse
import com.masar.portal.model.UiSettings
import com.masar.portal.ui.components.*
import com.masar.portal.ui.theme.*

/** حسابي — تفاصيل المندوب الكاملة */
@Composable
fun ProfileScreen(
    baseUrl: String, data: MeResponse?, driverName: String,
    notifEnabled: Boolean, onEnableNotif: () -> Unit,
    onToggleLang: () -> Unit, onLogout: () -> Unit,
) {
    val ui = data?.ui ?: UiSettings()
    val d = data?.driver
    val name = d?.full_name?.takeIf { it.isNotBlank() } ?: driverName
    var confirm by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(t("driver_details"), style = MaterialTheme.typography.headlineLarge, color = TxtPrimary, fontWeight = FontWeight.ExtraBold)

        HeroCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val photo = d?.driver_photo
                if (!photo.isNullOrBlank()) {
                    AsyncImage(model = if (photo.startsWith("http")) photo else "$baseUrl/$photo", contentDescription = null,
                        contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(50)))
                } else Avatar(name, 64.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, color = TxtPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                    Text("${t("courier_id")}: \u2066${d?.courier_id ?: "—"}\u2069", color = TxtDim, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    when (data?.account_status ?: d?.status ?: "active") {
                        "on_leave" -> StatusChip("● " + t("on_leave"), Tone.Warning)
                        "inactive" -> StatusChip("● " + t("inactive"), Tone.Danger)
                        else -> StatusChip("● " + t("active"), Tone.Success)
                    }
                }
            }
        }

        if (ui.prof_personal) SectionCard(title = t("personal")) {
            KeyValue(t("iqama"), maskTail(d?.national_id), ltr = true); ThinDivider()
            KeyValue(t("mobile"), d?.phone, ltr = true)
        }

        if (ui.prof_car && (d?.plate_numbers != null || d?.plate_letters != null)) SectionCard(title = t("vehicle")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("plate"), color = TxtDim, modifier = Modifier.weight(1f))
                SaudiPlate(d?.plate_letters, d?.plate_numbers)
            }
        }

        if (ui.prof_documents) {
            val docs = listOf(
                t("doc_iqama") to d?.iqama_expiry, t("doc_iqama_next") to d?.iqama_next_expiry,
                t("doc_driver_card") to d?.driver_card_expiry, t("doc_work_card") to (d?.work_card_expiry ?: d?.car_op_expiry),
                t("doc_car_auth") to d?.car_auth_expiry, t("doc_car_reg") to d?.car_reg_expiry,
            ).filter { !it.second.isNullOrBlank() && !it.second!!.startsWith("0000") }
            if (docs.isNotEmpty()) SectionCard(title = t("documents")) {
                docs.forEachIndexed { i, (lbl, date) ->
                    if (i > 0) ThinDivider()
                    val left = daysUntil(date)
                    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(lbl, color = TxtPrimary, fontWeight = FontWeight.Medium)
                            Text("${t("expires")} ${date!!.take(10)}", color = TxtDim, style = MaterialTheme.typography.labelSmall)
                        }
                        if (left != null) StatusChip(if (left < 0) t("expired") else tf("days_left", "n" to left),
                            when { left < 0 -> Tone.Danger; left <= 30 -> Tone.Danger; left <= 90 -> Tone.Warning; else -> Tone.Success })
                    }
                }
            }
        }

        if (ui.prof_bank && (d?.iban != null || d?.bank_account != null)) SectionCard(title = t("bank")) {
            if (!d?.bank_account.isNullOrBlank()) { KeyValue(t("account"), maskTail(d?.bank_account), ltr = true); ThinDivider() }
            KeyValue(t("iban"), maskTail(d?.iban, 6), ltr = true)
        }

        val s = data?.salary
        if (ui.prof_salary && s != null) SectionCard(title = t("expected_salary")) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink3).padding(16.dp)) {
                Text(t("net"), color = TxtDim, style = MaterialTheme.typography.labelMedium)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(fmtNum(s.net.toLong()), color = Brand, fontWeight = FontWeight.Black, fontSize = 32.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(t("sar"), color = TxtDim, modifier = Modifier.padding(bottom = 6.dp))
                }
            }
            s.bonuses.forEach { line ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(line.t, color = TxtSoft, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    if (line.a != 0.0) Text("+${fmtNum(line.a.toLong())}", color = Green, fontWeight = FontWeight.SemiBold)
                }
            }
            s.deductions.forEach { line ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(line.t, color = TxtSoft, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    if (line.a != 0.0) Text("−${fmtNum(line.a.toLong())}", color = Red, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        SectionCard(title = t("settings")) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Language, null, tint = TxtDim); Spacer(Modifier.width(12.dp))
                Text(t("language"), color = TxtPrimary, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = onToggleLang, shape = RoundedCornerShape(50)) { Text(if (isEn()) "عربي" else "English", color = Brand) }
            }
            ThinDivider()
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Notifications, null, tint = TxtDim); Spacer(Modifier.width(12.dp))
                Text(t("notif_setting"), color = TxtPrimary, modifier = Modifier.weight(1f))
                Switch(checked = notifEnabled, onCheckedChange = { if (!notifEnabled) onEnableNotif() },
                    colors = SwitchDefaults.colors(checkedTrackColor = Brand, checkedThumbColor = OnBrand))
            }
            ThinDivider()
            TextButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Red); Spacer(Modifier.width(10.dp))
                Text(t("sign_out"), color = Red, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
        }
        Text("${t("app_version")} ${BuildConfig.VERSION_NAME}", color = TxtDim, style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(8.dp))
    }

    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false }, containerColor = Ink2,
        title = { Text(t("confirm_out"), color = TxtPrimary) },
        confirmButton = { TextButton(onClick = { confirm = false; onLogout() }) { Text(t("yes"), color = Red) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(t("no"), color = TxtPrimary) } },
    )
}
