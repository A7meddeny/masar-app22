package com.masar.portal.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masar.portal.R
import com.masar.portal.i18n.LocalLang
import com.masar.portal.i18n.t
import com.masar.portal.i18n.tf
import com.masar.portal.model.MeResponse
import com.masar.portal.model.RequestItem
import com.masar.portal.model.UiSettings
import com.masar.portal.network.MasarApi
import com.masar.portal.ui.components.*
import com.masar.portal.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import java.io.ByteArrayOutputStream

private data class Svc(val key: String, val icon: Int, val label: String)

fun svcIcon(key: String): Int = when (key) {
    "complaint" -> R.drawable.lc_message_square_warning; "accident" -> R.drawable.lc_triangle_alert
    "fuel" -> R.drawable.lc_wrench; "leave" -> R.drawable.lc_calendar_days; "advance" -> R.drawable.lc_banknote
    else -> R.drawable.lc_file_text
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesScreen(
    baseUrl: String, nid: String, token: String, data: MeResponse?,
    onSubmitted: () -> Unit, onOpenForms: (pdf: Boolean) -> Unit,
) {
    val ui = data?.ui ?: UiSettings()
    var open by remember { mutableStateOf<Svc?>(null) }
    val svcs = buildList {
        if (ui.svc_complaint) add(Svc("complaint", svcIcon("complaint"), t("svc_complaint")))
        if (ui.svc_accident) add(Svc("accident", svcIcon("accident"), t("svc_accident")))
        if (ui.svc_fuel) add(Svc("fuel", svcIcon("fuel"), t("svc_fuel")))
        if (ui.svc_leave) add(Svc("leave", svcIcon("leave"), t("svc_leave")))
        if (ui.svc_advance) add(Svc("advance", svcIcon("advance"), t("svc_advance")))
        if (ui.svc_forms) add(Svc("forms", svcIcon("forms"), t("svc_forms")))
    }
    var showFormsChooser by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(t("services"), style = MaterialTheme.typography.headlineLarge, color = TxtPrimary)
        Text(t("services_sub"), fontSize = 14.sp, color = TxtDim, modifier = Modifier.padding(top = 0.dp))

        svcs.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { s ->
                    val hot = s.key == "forms" && (data?.iforms_count ?: 0) > 0
                    Surface(
                        onClick = { if (s.key == "forms") showFormsChooser = true else open = s },
                        shape = RoundedCornerShape(20.dp), color = Ink2,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (hot) Brand.copy(alpha = .6f) else LineDim),
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                    ) {
                        Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Brand.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                                Lc(s.icon, Brand, 24.dp)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(s.label, color = TxtPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        if (ui.tab_requests) {
            val reqs = remember(data?.history) { flattenHistory(data?.history) }
            Text(t("my_requests"), fontFamily = Tajawal, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TxtPrimary, modifier = Modifier.padding(top = 12.dp))
            if (reqs.isEmpty()) SectionCard { Text(t("no_requests"), color = TxtDim, fontSize = 14.sp) }
            reqs.take(40).forEach { r -> RequestCard(r) }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showFormsChooser) {
        ModalBottomSheet(onDismissRequest = { showFormsChooser = false }, containerColor = Ink2) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(t("svc_forms"), style = MaterialTheme.typography.titleLarge, color = TxtPrimary)
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = { showFormsChooser = false; onOpenForms(false) }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
                    Text(t("forms_sign") + ((data?.iforms_count ?: 0).takeIf { it > 0 }?.let { " ($it)" } ?: ""), color = TxtPrimary)
                }
                OutlinedButton(onClick = { showFormsChooser = false; onOpenForms(true) }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
                    Text(t("forms_pdf"), color = TxtPrimary)
                }
            }
        }
    }

    open?.let { s ->
        ModalBottomSheet(onDismissRequest = { open = null }, containerColor = Ink2) {
            ServiceForm(s.key, s.label, baseUrl, nid, token, data, onDone = { open = null; onSubmitted() })
        }
    }
}

@Composable
private fun RequestCard(r: RequestItem) {
    val (stTxt, tone) = when (r.status) {
        "approved" -> t("st_approved") to Tone.Success
        "rejected" -> t("st_rejected") to Tone.Danger
        else -> t("st_pending") to Tone.Warning
    }
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Ink3), contentAlignment = Alignment.Center) { Lc(svcIcon(r.type), TxtDim, 20.dp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t("svc_" + r.type).let { if (it.startsWith("svc_")) r.type else it }, color = TxtPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.width(6.dp))
                    Text("\u2066#${r.id}\u2069", color = TxtDim, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Text(r.created_at?.take(16) ?: "", color = TxtDim, fontSize = 12.sp)
            }
            StatusChip(stTxt, tone)
        }
        if (!r.details.isNullOrBlank()) Text(r.details, color = TxtPrimary, fontSize = 14.sp, lineHeight = 22.sp, maxLines = 4, modifier = Modifier.padding(top = 12.dp))
        if (!r.review_note.isNullOrBlank()) {
            Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink3).padding(12.dp)) {
                Text(t("sup_reply"), color = TxtDim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(r.review_note, color = TxtPrimary, fontSize = 13.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

/** history يأتي Map<نوع, قائمة> → قائمة واحدة مرتبة بالأحدث */
fun flattenHistory(je: JsonElement?): List<RequestItem> {
    if (je == null) return emptyList()
    val js = Json { ignoreUnknownKeys = true; explicitNulls = false; isLenient = true; coerceInputValues = true }
    val out = mutableListOf<RequestItem>()
    try {
        val arrays = when (je) { is JsonObject -> je.values.toList(); is JsonArray -> listOf(je); else -> emptyList() }
        arrays.forEach { v -> if (v is JsonArray) v.forEach { runCatching { out += js.decodeFromJsonElement(RequestItem.serializer(), it) } } }
    } catch (_: Exception) {}
    return out.filter { it.is_supervisor_action != 1 }.sortedByDescending { it.id }
}

@Composable
private fun ServiceForm(type: String, label: String, baseUrl: String, nid: String, token: String, data: MeResponse?, onDone: () -> Unit) {
    var details by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var odo by remember { mutableStateOf("") }
    var odoNext by remember { mutableStateOf("") }
    var oil by remember { mutableStateOf(true) }
    var tires by remember { mutableStateOf("1") }
    var photo by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = LocalLang.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { if (it != null) photo = it }
    val needDetails = t("need_details"); val needAmount = t("need_amount"); val sentOk = t("sent_ok")

    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(label, style = MaterialTheme.typography.titleLarge, color = TxtPrimary)
        if (type == "fuel") {
            Segmented(t("svc_fuel"), listOf(true to t("m_oil"), false to t("m_tire")), oil) { oil = it }
            if (oil) {
                HField(t("odometer"), odo, { odo = it.filter(Char::isDigit) }, keyboard = KeyboardType.Number)
                HField(t("odo_next"), odoNext, { odoNext = it.filter(Char::isDigit) }, keyboard = KeyboardType.Number)
            } else HField(t("tires_count"), tires, { tires = it.filter(Char::isDigit).take(1) }, keyboard = KeyboardType.Number)
        }
        if (type == "advance") HField(t("amount"), amount, { amount = it.filter { c -> c.isDigit() || c == '.' } }, keyboard = KeyboardType.Decimal)
        if (type == "accident") HField(t("odometer"), odo, { odo = it.filter(Char::isDigit) }, keyboard = KeyboardType.Number)
        val ph = when (type) { "complaint" -> t("c_ph"); "accident" -> t("a_ph"); "leave" -> t("l_ph"); "advance" -> t("adv_ph"); else -> t("note_opt") }
        HField(if (type == "fuel") t("note_opt") else t("details"), details, { details = it }, placeholder = ph, multiline = true)
        if (type == "advance") {
            val bank = maskTail(data?.driver?.iban) ?: maskTail(data?.driver?.bank_account)
            if (bank != null) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink3).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Lc(R.drawable.lc_landmark, TxtDim, 18.dp); Spacer(Modifier.width(10.dp))
                Text(tf("adv_bank", "b" to bank), color = TxtDim, fontSize = 12.sp)
            }
        }
        if (type != "advance" && type != "leave") PhotoPickerBox(t("photos"), t("add_photo_s"), photo != null) { picker.launch("image/*") }
        msg?.let { (ok, m) -> Text(m, color = if (ok) Green else Red, style = MaterialTheme.typography.bodyMedium) }
        PrimaryButton(if (busy) t("sending") else t("send"), loading = busy) {
                // الصيانة: نص منظّم بالعربية لأنه يُقرأ في لوحة الإدارة
                val det = if (type == "fuel") {
                    (if (oil) "🛢️ صيانة دورية — غيار زيت\n• قراءة العداد الحالية: ${odo.ifBlank { "—" }} كم\n• قراءة العداد القادمة: ${odoNext.ifBlank { "—" }} كم"
                     else "🛞 صيانة دورية — غيار كفر\n• عدد الكفرات المُغيَّرة: ${tires.ifBlank { "1" }}") +
                        (if (details.isNotBlank()) "\n💬 ملاحظة: ${details.trim()}" else "")
                } else details.trim()
                if (type != "fuel" && det.isBlank()) { msg = false to needDetails; return@PrimaryButton }
                if (type == "advance" && amount.toDoubleOrNull() == null) { msg = false to needAmount; return@PrimaryButton }
                busy = true; msg = null
                scope.launch {
                    val bytes = photo?.let { compressPhoto(ctx, it) }
                    val r = MasarApi(baseUrl, lang).submitRequestWithPhoto(nid, token, type, det,
                        amount = amount.toDoubleOrNull(), odometer = odo.toIntOrNull(), photoBytes = bytes)
                    busy = false
                    if (r.ok) { msg = true to (r.message ?: sentOk); kotlinx.coroutines.delay(1200); onDone() }
                    else msg = false to (r.error ?: "Error")
                }
        }
    }
}

/** ضغط الصورة قبل الرفع (أقصى 1600 بكسل، JPEG 80%) */
suspend fun compressPhoto(ctx: Context, uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
    try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (opts.outWidth / sample > 3200 || opts.outHeight / sample > 3200) sample *= 2
        val bmp = ctx.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@withContext null
        val scale = minOf(1f, 1600f / maxOf(bmp.width, bmp.height))
        val out = if (scale < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true) else bmp
        ByteArrayOutputStream().also { out.compress(Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray()
    } catch (_: Exception) { null }
}
