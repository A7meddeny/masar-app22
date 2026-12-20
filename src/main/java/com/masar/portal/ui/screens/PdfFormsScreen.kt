package com.masar.portal.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.masar.portal.model.PdfFormItem
import com.masar.portal.network.MasarApi
import com.masar.portal.ui.components.*
import com.masar.portal.ui.theme.*

@Composable
fun PdfFormsScreen(
    baseUrl: String,
    nid: String,
    token: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var forms by remember { mutableStateOf<List<PdfFormItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        loading = true
        val resp = MasarApi(baseUrl).fetchPdfForms(nid, token)
        if (resp.ok) {
            forms = resp.forms
        } else {
            error = resp.error
        }
        loading = false
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Ink)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "رجوع", tint = TxtPrimary)
            }
            Text("📄 نماذج PDF", style = MaterialTheme.typography.titleLarge,
                color = TxtPrimary, fontWeight = FontWeight.Bold)
        }

        Text(
            "النماذج التي أرسلها لك المشرف. اضغط على نموذج لتحميله، اطبعه، عبّئه، ثم أرسله للمشرف.",
            style = MaterialTheme.typography.bodySmall, color = TxtDim,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        if (loading) {
            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BrandRed)
            }
            return@Column
        }

        if (error != null) {
            MasarCard {
                Text("❌ $error", color = Red, style = MaterialTheme.typography.bodySmall)
            }
            return@Column
        }

        if (forms.isEmpty()) {
            EmptyPdfFormsState()
            return@Column
        }

        MasarCard {
            SectionTitle("📋 النماذج المُرسلة (${forms.size})")
            Spacer(Modifier.height(10.dp))
            forms.forEach { form ->
                PdfFormCard(
                    form = form,
                    onOpen = {
                        if (!form.file_url.isNullOrBlank()) {
                            val url = if (form.file_url.startsWith("http"))
                                form.file_url
                            else "$baseUrl/${form.file_url.trimStart('/')}"
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                // ignore
                            }
                        }
                    }
                )
                if (form != forms.last()) Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun PdfFormCard(form: PdfFormItem, onOpen: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onOpen() },
        shape = RoundedCornerShape(12.dp),
        color = Ink2,
        border = androidx.compose.foundation.BorderStroke(1.dp, LineDim),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = Color(0xFFD32F2F).copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(
                        Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        tint = Color(0xFFD32F2F),
                        modifier = Modifier.padding(10.dp).size(28.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        form.title ?: "نموذج PDF",
                        style = MaterialTheme.typography.titleSmall,
                        color = TxtPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!form.sender_name.isNullOrBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text("من: ${form.sender_name}", style = MaterialTheme.typography.labelSmall, color = TxtDim)
                    }
                    if (!form.sent_at.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text("📅 ${form.sent_at}", style = MaterialTheme.typography.labelSmall, color = TxtDim)
                    }
                }
                Icon(Icons.Filled.OpenInNew, contentDescription = "فتح",
                    tint = BrandRed, modifier = Modifier.size(22.dp))
            }
            if (!form.description.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(color = Ink, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        form.description,
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = TxtPrimary,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Download, contentDescription = null,
                    tint = Green, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("اضغط لفتح/تحميل الملف",
                    style = MaterialTheme.typography.labelSmall, color = Green)
            }
        }
    }
}

@Composable
private fun EmptyPdfFormsState() {
    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null,
                tint = TxtDim, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text("لا توجد نماذج PDF بعد", style = MaterialTheme.typography.bodyMedium, color = TxtDim)
            Spacer(Modifier.height(4.dp))
            Text("عند إرسال نموذج PDF من المشرف ستظهر هنا.",
                style = MaterialTheme.typography.labelSmall, color = TxtDim,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}
