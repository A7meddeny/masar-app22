package com.masar.portal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masar.portal.i18n.isEn
import com.masar.portal.i18n.t
import com.masar.portal.i18n.tf
import com.masar.portal.model.ChatMessage
import com.masar.portal.model.MeResponse
import com.masar.portal.model.UiSettings
import com.masar.portal.ui.components.*
import com.masar.portal.ui.theme.*

@Composable
fun HomeScreen(
    data: MeResponse?,
    driverName: String,
    loading: Boolean,
    lastSupMsg: ChatMessage?,
    chatUnread: Int,
    onOpenChat: () -> Unit,
    onRefresh: () -> Unit,
) {
    val ui = data?.ui ?: UiSettings()
    val en = isEn()
    val name = data?.driver?.full_name?.takeIf { it.isNotBlank() } ?: driverName

    Column(
        Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // التحية
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(name, 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t("greeting"), style = MaterialTheme.typography.labelMedium, color = TxtDim)
                Text(name, style = MaterialTheme.typography.titleLarge, color = TxtPrimary, maxLines = 1)
            }
            if (ui.home_level) {
                val lvl = data?.perf?.level_cat ?: data?.salary?.level
                Column(horizontalAlignment = Alignment.End) {
                    if (!lvl.isNullOrBlank()) Box(
                        Modifier.clip(RoundedCornerShape(50)).background(Brand.copy(alpha = 0.12f))
                            .border(1.dp, Brand.copy(alpha = 0.4f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 3.dp)
                    ) { Text("${t("level")} $lvl", color = Brand, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium) }
                    data?.perf?.city_rank?.let { Text("#$it ${t("city_rank")}", style = MaterialTheme.typography.labelSmall, color = TxtDim) }
                }
            }
            IconButton(onClick = onRefresh) {
                if (loading) CircularProgressIndicator(color = Brand, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                else Icon(Icons.Default.Refresh, contentDescription = t("refresh"), tint = TxtDim)
            }
        }

        if (data == null) {
            if (!loading) SectionCard { Text(t("load_fail"), color = TxtDim); TextButton(onClick = onRefresh) { Text(t("retry"), color = Brand) } }
            return@Column
        }

        // الإعلان من المشرف
        val ann = if (en && ui.announcement_en.isNotBlank()) ui.announcement_en else ui.announcement
        if (ui.announce && ann.isNotBlank()) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.copy(alpha = 0.12f))
                    .border(1.dp, Brand.copy(alpha = 0.35f), RoundedCornerShape(16.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("📣", fontSize = 18.sp)
                Spacer(Modifier.width(10.dp))
                Text(ann, color = TxtPrimary, style = MaterialTheme.typography.bodyMedium)
            }
        }

        // طلبات الشهر
        if (ui.home_month) {
            val total = data.total_orders ?: data.orders?.deliv ?: 0
            val days = data.sup?.vda_days ?: data.orders?.days_count ?: 0
            HeroCard {
                Text(t("month_orders") + (data.current_month?.let { " · $it" } ?: ""), color = TxtDim, style = MaterialTheme.typography.bodyMedium)
                Text(fmtNum(total), color = Brand, fontSize = 54.sp, fontWeight = FontWeight.Black)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tf("across_days", "n" to days), color = TxtPrimary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    if (days > 0) StatusChip("↗ ${total / days} ${t("per_day")}", Tone.Success)
                }
            }
        }

        // متابعة المشرف
        val f = data.followup
        if (ui.home_followup && f != null) {
            val multi = (f.days ?: 1) > 1
            SectionCard(title = tf("sup_followup", "d" to (f.date ?: "")) + if (multi) " · " + tf("sum_days", "n" to f.days) else "") {
                val ot = f.on_time
                val vdaTxt = when { f.vda == null -> "—"; multi -> "${f.vda}/${f.days}"; f.vda >= 1 -> "✓"; else -> "✗" }
                val vdaTone = when { f.vda == null -> Tone.Default; f.vda < (f.days ?: 1) -> Tone.Danger; else -> Tone.Success }
                val tiles = listOf(
                    Triple(t("m_orders"), fmtNum(f.delivered), Tone.Default) to null,
                    Triple(t("m_ontime"), (ot?.let { fmt1(it) + "%" } ?: "—"), if (ot != null && ot < 90) Tone.Danger else if (ot != null) Tone.Success else Tone.Default) to null,
                    Triple(t("m_dtime"), fmt1(f.delivery_time), Tone.Default) to t("min"),
                    Triple(t("m_accept"), fmt1(f.acceptance_sec), if ((f.acceptance_sec ?: 0.0) > 10) Tone.Warning else Tone.Default) to t("sec"),
                    Triple(if (multi) t("m_vda_days") else t("m_vda_day"), vdaTxt, vdaTone) to null,
                    Triple(t("m_score"), f.score ?: "—", when (f.score?.uppercase()) { "A" -> Tone.Success; "B" -> Tone.Brand; "C", "D" -> Tone.Danger; else -> Tone.Default }) to null,
                )
                tiles.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        row.forEach { (tr, unit) ->
                            MetricTile(tr.first, tr.second, unit, tr.third,
                                note = if (tr.first == t("m_ontime") && tr.third == Tone.Danger) t("below_target") else null,
                                modifier = Modifier.weight(1f))
                        }
                    }
                }
                if (ui.home_tips) {
                    val tips = if (en && f.tips_en.isNotEmpty()) f.tips_en else f.tips
                    Spacer(Modifier.height(4.dp))
                    if (tips.isNotEmpty()) {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Amber.copy(alpha = 0.10f))
                                .border(1.dp, Amber.copy(alpha = 0.25f), RoundedCornerShape(16.dp)).padding(12.dp)
                        ) {
                            Text("💡 " + t("tips"), color = Amber, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(6.dp))
                            tips.forEach { Text("•  $it", color = Amber, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp)) }
                        }
                    } else Text(t("great"), color = Green, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // أيام الصلاحية VDA
        if (ui.home_vda) {
            val valid = data.sup?.vda_days ?: 0
            val target = data.followup?.should_days ?: 26
            SectionCard(title = t("vda_days"), trailing = {
                Text("$valid/$target ${t("vda_unit")}", color = TxtPrimary, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
            }) {
                ProgressRow(label = "", current = valid, target = target, accent = Brand)
                Spacer(Modifier.height(6.dp))
                Text(if (valid >= target) t("vda_done") else tf("vda_left", "n" to (target - valid)), color = TxtDim, style = MaterialTheme.typography.bodySmall)
                if (data.vda_week.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(t("last7"), color = TxtDim, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        data.vda_week.forEach { d ->
                            val c = when (d.s) { 1 -> Green; 0 -> Amber; else -> Ink4 }
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(c),
                                contentAlignment = Alignment.Center,
                            ) { Text(d.d.takeLast(2), color = if (d.s == null) TxtDim else OnBrand, fontWeight = FontWeight.Bold) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        listOf(Green to t("legend_valid"), Amber to t("legend_worked"), Ink4 to t("legend_absent")).forEach { (c, l) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(c))
                                Spacer(Modifier.width(5.dp))
                                Text(l, color = TxtDim, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // ملخص آخر يوم
        val ld = data.last_day
        if (ui.home_last_day && ld != null && ld.day_date != null) {
            SectionCard(title = tf("last_day", "d" to ld.day_date)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricTile(t("delivered"), fmtNum(ld.deliv), modifier = Modifier.weight(1f))
                    MetricTile(t("accepted"), fmtNum(ld.acc), modifier = Modifier.weight(1f))
                    MetricTile(t("rejected"), fmtNum(ld.rej), tone = if ((ld.rej ?: 0) > 0) Tone.Danger else Tone.Default, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricTile(t("late"), fmtNum(ld.late_total), tone = if ((ld.late_total ?: 0) > 0) Tone.Warning else Tone.Default, modifier = Modifier.weight(1f))
                    if (ld.hours != null) MetricTile(t("hours"), fmt1(ld.hours), t("h"), modifier = Modifier.weight(1f))
                    else Spacer(Modifier.weight(1f))
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // التحقق
        val v = data.verify
        if (ui.home_verify && v?.rate != null && (v.triggered ?: 0) > 0) {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🛡️", fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t("verify"), color = TxtPrimary, fontWeight = FontWeight.Medium)
                        Text("${v.passed ?: 0} / ${v.triggered ?: 0}", color = TxtDim, style = MaterialTheme.typography.bodySmall)
                    }
                    val pct = (v.rate * 100).toInt()
                    Text("$pct%", color = if (pct >= 100) Green else Amber, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                }
            }
        }

        // آخر رسالة من المشرف
        if (ui.tab_chat && lastSupMsg != null) {
            Surface(
                onClick = onOpenChat, shape = RoundedCornerShape(20.dp), color = Ink2,
                border = androidx.compose.foundation.BorderStroke(1.dp, LineDim), modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t("last_sup_msg"), fontWeight = FontWeight.Bold, color = TxtPrimary, modifier = Modifier.weight(1f))
                        if (chatUnread > 0) Box(Modifier.clip(CircleShape).background(Brand).padding(horizontal = 7.dp, vertical = 1.dp)) {
                            Text("$chatUnread", color = OnBrand, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(hhmm(lastSupMsg.created_at), color = TxtDim, style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(lastSupMsg.body, color = TxtSoft, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        val upd = listOfNotNull(data.upload_dates?.supervisor_last, data.upload_dates?.orders_last, data.followup?.date).maxOrNull()
        if (upd != null) Text("↻ " + tf("last_update", "d" to upd), color = TxtDim, style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
    }
}
