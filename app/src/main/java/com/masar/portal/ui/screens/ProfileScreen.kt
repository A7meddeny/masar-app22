package com.masar.portal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.masar.portal.R
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
        Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(t("driver_details"), style = MaterialTheme.typography.headlineLarge, color = TxtPrimary)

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
                Text(t("net"), color = TxtDim, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(fmtNum(s.net.toLong()), color = Brand, fontFamily = Tajawal, fontWeight = FontWeight.Black, fontSize = 32.sp)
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

        // التحقق
        val v = data?.verify
        if (v?.rate != null && (v.triggered ?: 0) > 0) SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Green.copy(alpha = .15f)), contentAlignment = Alignment.Center) { Lc(R.drawable.lc_shield_check, Green, 20.dp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(t("verify"), color = TxtPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("${v.passed ?: 0} / ${v.triggered ?: 0}", color = TxtDim, fontSize = 12.sp)
                }
                Text("${(v.rate * 100).toInt()}%", color = Green, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            }
        }

        SectionCard(title = t("settings")) {
            SettingRow(R.drawable.lc_globe, t("language")) {
                Box(Modifier.clip(RoundedCornerShape(50)).border(1.dp, Brand.copy(alpha = .5f), RoundedCornerShape(50)).clickable(onClick = onToggleLang)
                    .padding(horizontal = 14.dp, vertical = 6.dp)) { Text(if (isEn()) "عربي" else "English", color = Brand, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
            }
            ThinDivider()
            SettingRow(R.drawable.lc_bell, t("notif_setting")) { HSwitch(notifEnabled) { if (!notifEnabled) onEnableNotif() } }
            ThinDivider()
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { confirm = true }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Red.copy(alpha = .12f)), contentAlignment = Alignment.Center) { Lc(R.drawable.lc_log_out, Red, 18.dp, mirrorRtl = true) }
                Spacer(Modifier.width(12.dp))
                Text(t("sign_out"), color = Red, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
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

@Composable
private fun SettingRow(icon: Int, label: String, trailing: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Ink3), contentAlignment = Alignment.Center) { Lc(icon, TxtDim, 18.dp) }
        Spacer(Modifier.width(12.dp))
        Text(label, color = TxtPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        trailing()
    }
}
