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

private data class Svc(val key: String, val icon: String, val label: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesScreen(
    baseUrl: String, nid: String, token: String, data: MeResponse?,
    onSubmitted: () -> Unit, onOpenForms: (pdf: Boolean) -> Unit,
) {
    val ui = data?.ui ?: UiSettings()
    var open by remember { mutableStateOf<Svc?>(null) }
    val svcs = buildList {
        if (ui.svc_complaint) add(Svc("complaint", "💬", t("svc_complaint")))
        if (ui.svc_accident) add(Svc("accident", "🚗", t("svc_accident")))
        if (ui.svc_fuel) add(Svc("fuel", "🛠️", t("svc_fuel")))
        if (ui.svc_leave) add(Svc("leave", "📅", t("svc_leave")))
        if (ui.svc_advance) add(Svc("advance", "💰", t("svc_advance")))
        if (ui.svc_forms) add(Svc("forms", "📄", t("svc_forms")))
    }
    var showFormsChooser by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(t("services"), style = MaterialTheme.typography.headlineLarge, color = TxtPrimary, fontWeight = FontWeight.ExtraBold)
        Text(t("services_sub"), style = MaterialTheme.typography.bodySmall, color = TxtDim)

        svcs.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { s ->
                    Surface(
                        onClick = { if (s.key == "forms") showFormsChooser = true else open = s },
                        shape = RoundedCornerShape(20.dp), color = Ink2,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (s.key == "forms" && (data?.iforms_count ?: 0) > 0) Brand.copy(alpha = .6f) else LineDim),
                        modifier = Modifier.weight(1f).height(104.dp),
                    ) {
                        Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Brand.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                Text(s.icon, fontSize = 22.sp)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(s.label, color = TxtPrimary, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        if (ui.tab_requests) {
            val reqs = remember(data?.history) { flattenHistory(data?.history) }
            SectionCard(title = t("my_requests")) {
                if (reqs.isEmpty()) Text(t("no_requests"), color = TxtDim, style = MaterialTheme.typography.bodyMedium)
                reqs.take(40).forEachIndexed { i, r ->
                    if (i > 0) ThinDivider()
                    RequestRow(r)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showFormsChooser) {
        ModalBottomSheet(onDismissRequest = { showFormsChooser = false }, containerColor = Ink2) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(t("svc_forms"), style = MaterialTheme.typography.titleLarge, color = TxtPrimary)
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
private fun RequestRow(r: RequestItem) {
    val (stTxt, tone) = when (r.status) {
        "approved" -> t("st_approved") to Tone.Success
        "rejected" -> t("st_rejected") to Tone.Danger
        else -> t("st_pending") to Tone.Warning
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t("svc_" + r.type).let { if (it.startsWith("svc_")) r.type else it }, color = TxtPrimary, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Text("#${r.id}", color = Brand, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            StatusChip(stTxt, tone)
        }
        Text(r.created_at?.take(16) ?: "", color = TxtDim, style = MaterialTheme.typography.labelSmall)
        if (!r.details.isNullOrBlank()) Text(r.details, color = TxtSoft, style = MaterialTheme.typography.bodySmall, maxLines = 3, modifier = Modifier.padding(top = 4.dp))
        if (!r.review_note.isNullOrBlank()) Text(t("sup_reply") + " " + r.review_note, color = if (r.status == "rejected") Red else Green,
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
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

    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = MaterialTheme.typography.titleLarge, color = TxtPrimary, fontWeight = FontWeight.Bold)
        if (type == "fuel") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(true to t("m_oil"), false to t("m_tire")).forEach { (v, l) ->
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (oil == v) Brand.copy(alpha = .15f) else Ink3)
                            .border(1.dp, if (oil == v) Brand else LineDim, RoundedCornerShape(14.dp)).clickable { oil = v }.padding(12.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(l, color = if (oil == v) Brand else TxtPrimary, fontWeight = FontWeight.Bold) }
                }
            }
            if (oil) {
                OutlinedTextField(odo, { odo = it.filter(Char::isDigit) }, label = { Text(t("odometer")) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = brandFieldColors(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(odoNext, { odoNext = it.filter(Char::isDigit) }, label = { Text(t("odo_next")) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = brandFieldColors(), shape = RoundedCornerShape(14.dp))
            } else {
                OutlinedTextField(tires, { tires = it.filter(Char::isDigit).take(1) }, label = { Text(t("tires_count")) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = brandFieldColors(), shape = RoundedCornerShape(14.dp))
            }
        }
        if (type == "advance") {
            OutlinedTextField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text(t("amount")) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = brandFieldColors(), shape = RoundedCornerShape(14.dp))
        }
        if (type == "accident") {
            OutlinedTextField(odo, { odo = it.filter(Char::isDigit) }, label = { Text(t("odometer")) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = brandFieldColors(), shape = RoundedCornerShape(14.dp))
        }
        val ph = when (type) { "complaint" -> t("c_ph"); "accident" -> t("a_ph"); "leave" -> t("l_ph"); "advance" -> t("adv_ph"); else -> t("note_opt") }
        OutlinedTextField(details, { details = it }, label = { Text(if (type == "fuel") t("note_opt") else t("details")) }, placeholder = { Text(ph) },
            minLines = 3, modifier = Modifier.fillMaxWidth(), colors = brandFieldColors(), shape = RoundedCornerShape(14.dp))
        if (type == "advance") {
            val bank = maskTail(data?.driver?.iban) ?: maskTail(data?.driver?.bank_account)
            if (bank != null) Text(tf("adv_bank", "b" to bank), color = TxtDim, style = MaterialTheme.typography.bodySmall)
        }
        if (type != "advance" && type != "leave") {
            OutlinedButton(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Text(if (photo != null) t("photo_added") else t("add_photo"), color = if (photo != null) Green else TxtPrimary)
            }
        }
        msg?.let { (ok, m) -> Text(m, color = if (ok) Green else Red, style = MaterialTheme.typography.bodyMedium) }
        Button(
            onClick = {
                // الصيانة: نص منظّم بالعربية لأنه يُقرأ في لوحة الإدارة
                val det = if (type == "fuel") {
                    (if (oil) "🛢️ صيانة دورية — غيار زيت\n• قراءة العداد الحالية: ${odo.ifBlank { "—" }} كم\n• قراءة العداد القادمة: ${odoNext.ifBlank { "—" }} كم"
                     else "🛞 صيانة دورية — غيار كفر\n• عدد الكفرات المُغيَّرة: ${tires.ifBlank { "1" }}") +
                        (if (details.isNotBlank()) "\n💬 ملاحظة: ${details.trim()}" else "")
                } else details.trim()
                if (type != "fuel" && det.isBlank()) { msg = false to needDetails; return@Button }
                if (type == "advance" && amount.toDoubleOrNull() == null) { msg = false to needAmount; return@Button }
                busy = true; msg = null
                scope.launch {
                    val bytes = photo?.let { compressPhoto(ctx, it) }
                    val r = MasarApi(baseUrl, lang).submitRequestWithPhoto(nid, token, type, det,
                        amount = amount.toDoubleOrNull(), odometer = odo.toIntOrNull(), photoBytes = bytes)
                    busy = false
                    if (r.ok) { msg = true to (r.message ?: sentOk); kotlinx.coroutines.delay(1200); onDone() }
                    else msg = false to (r.error ?: "Error")
                }
            },
            enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp),
        ) { Text(if (busy) t("sending") else t("send"), fontWeight = FontWeight.Bold) }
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
