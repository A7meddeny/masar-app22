package com.masar.portal.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masar.portal.R
import com.masar.portal.i18n.isEn
import com.masar.portal.i18n.t
import com.masar.portal.i18n.tf
import com.masar.portal.model.ChatMessage
import com.masar.portal.model.MeResponse
import com.masar.portal.model.UiSettings
import com.masar.portal.ui.components.*
import com.masar.portal.ui.theme.*
import java.time.LocalDate

@Composable
fun HomeScreen(
    data: MeResponse?,
    driverName: String,
    loading: Boolean,
    error: String?,
    lastSupMsg: ChatMessage?,
    chatUnread: Int,
    onOpenChat: () -> Unit,
    onRefresh: () -> Unit,
) {
    val ui = data?.ui ?: UiSettings()
    val en = isEn()
    val name = data?.driver?.full_name?.takeIf { it.isNotBlank() } ?: driverName

    Column(
        Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // التحية
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(name, 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t("greeting"), fontSize = 12.sp, color = TxtDim)
                Text(name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TxtPrimary, maxLines = 1, fontFamily = PlexArabic)
            }
            if (ui.home_level) {
                val lvl = data?.perf?.level_cat ?: data?.salary?.level
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!lvl.isNullOrBlank()) Box(
                        Modifier.clip(RoundedCornerShape(50)).background(Brand.copy(alpha = 0.10f))
                            .border(1.dp, Brand.copy(alpha = 0.4f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 2.dp)
                    ) { Text("${t("level")} $lvl", color = Brand, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    data?.perf?.city_rank?.let { Text("\u2066#$it\u2069 ${t("city_rank")}", fontSize = 11.sp, color = TxtDim) }
                }
            }
        }

        if (data == null) {
            if (loading) Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Brand) }
            else SectionCard {
                Text(t("load_fail"), color = TxtPrimary, fontWeight = FontWeight.Bold)
                if (!error.isNullOrBlank()) Text(error, color = TxtDim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(10.dp))
                PrimaryButton(t("retry"), onClick = onRefresh)
            }
            return@Column
        }

        // إعلان المشرف
        val ann = if (en && ui.announcement_en.isNotBlank()) ui.announcement_en else ui.announcement
        if (ui.announce && ann.isNotBlank()) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brand.copy(alpha = 0.10f))
                .border(1.dp, Brand.copy(alpha = 0.30f), RoundedCornerShape(20.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Lc(R.drawable.lc_megaphone, Brand, 20.dp, mirrorRtl = true)
                Spacer(Modifier.width(10.dp))
                Text(ann, color = TxtPrimary, fontSize = 14.sp)
            }
        }

        // طلبات الشهر (hero)
        if (ui.home_month) {
            val total = data.total_orders ?: data.orders?.deliv ?: 0
            val days = data.sup?.vda_days ?: data.orders?.days_count ?: 0
            HeroCard {
                Text(t("month_orders") + (data.current_month?.let { " · $it" } ?: ""), fontSize = 14.sp, color = TxtDim)
                Text(fmtNum(total), color = Brand, style = MaterialTheme.typography.displayLarge, modifier = Modifier.padding(top = 2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tf("across_days", "n" to days), fontSize = 14.sp, color = TxtPrimary, modifier = Modifier.weight(1f))
                    if (days > 0) Row(Modifier.clip(RoundedCornerShape(50)).background(Green.copy(alpha = .15f)).padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Lc(R.drawable.lc_trending_up, Green, 14.dp); Spacer(Modifier.width(4.dp))
                        Text("${total / days} ${t("per_day")}", color = Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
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
                val otTone = if (ot != null && ot < 90) Tone.Danger else if (ot != null) Tone.Success else Tone.Default
                val tiles = listOf(
                    MetricSpec(t("m_orders"), fmtNum(f.delivered)),
                    MetricSpec(t("m_ontime"), ot?.let { fmt1(it) + "%" } ?: "—", null, otTone, if (otTone == Tone.Danger) t("below_target") else null),
                    MetricSpec(t("m_dtime"), fmt1(f.delivery_time), t("min")),
                    MetricSpec(t("m_accept"), fmt1(f.acceptance_sec), t("sec"), if ((f.acceptance_sec ?: 0.0) > 10) Tone.Warning else Tone.Default),
                    MetricSpec(if (multi) t("m_vda_days") else t("m_vda_day"), vdaTxt, null, vdaTone),
                    MetricSpec(t("m_score"), f.score ?: "—", null, when (f.score?.uppercase()) { "A" -> Tone.Success; "B" -> Tone.Brand; "C", "D" -> Tone.Danger; else -> Tone.Default }),
                )
                tiles.chunked(3).forEachIndexed { i, row ->
                    if (i > 0) Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        row.forEach { m -> MetricTile(m.label, m.value, m.unit, m.tone, m.note, Modifier.weight(1f).fillMaxHeight()) }
                    }
                }
                if (ui.home_tips) {
                    val tips = if (en && f.tips_en.isNotEmpty()) f.tips_en else f.tips
                    Spacer(Modifier.height(16.dp))
                    if (tips.isNotEmpty()) {
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Amber.copy(alpha = 0.10f))
                            .border(1.dp, Amber.copy(alpha = 0.25f), RoundedCornerShape(16.dp)).padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Lc(R.drawable.lc_lightbulb, Amber, 16.dp); Spacer(Modifier.width(6.dp))
                                Text(t("tips"), color = Amber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(8.dp))
                            tips.forEach { tip ->
                                Row(Modifier.padding(vertical = 3.dp)) {
                                    Box(Modifier.padding(top = 8.dp).size(4.dp).clip(CircleShape).background(Amber))
                                    Spacer(Modifier.width(8.dp))
                                    Text(tip, color = Amber, fontSize = 13.sp, lineHeight = 20.sp)
                                }
                            }
                        }
                    } else Text(t("great"), color = Green, fontSize = 13.sp)
                }
            }
        }

        // أيام الصلاحية VDA
        if (ui.home_vda) {
            val valid = data.sup?.vda_days ?: 0
            val target = data.followup?.should_days ?: 26
            SectionCard(title = t("vda_days"), trailing = {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$valid/$target", color = TxtPrimary, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    Spacer(Modifier.width(4.dp)); Text(t("vda_unit"), color = TxtDim, fontSize = 14.sp, modifier = Modifier.padding(bottom = 2.dp))
                }
            }) {
                val ratio = if (target > 0) (valid.toFloat() / target).coerceIn(0f, 1f) else 0f
                Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(Ink3)) {
                    Box(Modifier.fillMaxWidth(ratio).fillMaxHeight().clip(RoundedCornerShape(50)).background(Brand))
                }
                Spacer(Modifier.height(8.dp))
                Text(if (valid >= target) t("vda_done") else tf("vda_left", "n" to (target - valid)), color = TxtDim, fontSize = 12.sp)
                if (data.vda_week.isNotEmpty()) {
                    val wd = t("wd").split(",")
                    Spacer(Modifier.height(16.dp))
                    Text(t("last7"), color = TxtDim, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        data.vda_week.forEach { d ->
                            val c = when (d.s) { 1 -> Green; 0 -> Amber; else -> Ink3 }
                            val dow = runCatching { LocalDate.parse(d.d).dayOfWeek.value % 7 }.getOrNull()
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(c), contentAlignment = Alignment.Center) {
                                    Text(d.d.takeLast(2).trimStart('0'), color = if (d.s == null) TxtDim else OnBrand, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(dow?.let { wd.getOrNull(it) } ?: "", color = TxtDim, fontSize = 9.sp, maxLines = 1)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        listOf(Green to t("legend_valid"), Amber to t("legend_worked"), TxtDim.copy(alpha = .5f) to t("legend_absent")).forEach { (c, l) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(c)); Spacer(Modifier.width(6.dp))
                                Text(l, color = TxtDim, fontSize = 11.sp)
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
                    if (ld.hours != null) MetricTile(t("hours"), fmt1(ld.hours), t("h"), modifier = Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // التحقق (السيلفي)
        val v = data.verify
        if (ui.home_verify && v?.rate != null && (v.triggered ?: 0) > 0) {
            SectionCard(title = t("verify")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(16.dp)).background(Green.copy(alpha = .15f)), contentAlignment = Alignment.Center) {
                        Lc(R.drawable.lc_shield_check, Green, 20.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${v.passed ?: 0} / ${v.triggered ?: 0}", color = TxtPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(t("selfie_detail"), color = TxtDim, fontSize = 12.sp)
                    }
                    val pct = (v.rate * 100).toInt()
                    Text("$pct%", color = if (pct >= 100) Green else Amber, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                }
            }
        }

        // آخر رسالة من المشرف
        if (ui.tab_chat && lastSupMsg != null) {
            Surface(onClick = onOpenChat, shape = RoundedCornerShape(20.dp), color = Ink2, border = BorderStroke(1.dp, LineDim), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t("last_sup_msg"), style = MaterialTheme.typography.titleMedium, color = TxtPrimary, modifier = Modifier.weight(1f))
                        if (chatUnread > 0) {
                            Box(Modifier.defaultMinSize(minWidth = 20.dp, minHeight = 20.dp).clip(CircleShape).background(Brand).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                                Text("$chatUnread", color = OnBrand, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(hhmm(lastSupMsg.created_at), color = TxtDim, fontSize = 12.sp)
                        Spacer(Modifier.width(4.dp))
                        Lc(R.drawable.lc_chevron_right, TxtDim, 16.dp, mirrorRtl = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(lastSupMsg.body, color = TxtDim, maxLines = 2, fontSize = 14.sp, lineHeight = 22.sp)
                }
            }
        }

        val upd = listOfNotNull(data.upload_dates?.supervisor_last, data.upload_dates?.orders_last, data.followup?.date).maxOrNull()
        Row(Modifier.fillMaxWidth().clickable(onClick = onRefresh).padding(4.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            if (loading) CircularProgressIndicator(color = TxtDim, strokeWidth = 1.5.dp, modifier = Modifier.size(12.dp)) else Lc(R.drawable.lc_refresh_cw, TxtDim, 12.dp)
            Spacer(Modifier.width(6.dp))
            Text(if (upd != null) tf("last_update", "d" to upd) else t("refresh"), color = TxtDim, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}

private data class MetricSpec(val label: String, val value: String, val unit: String? = null, val tone: Tone = Tone.Default, val note: String? = null)
