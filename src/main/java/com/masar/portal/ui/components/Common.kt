package com.masar.portal.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.masar.portal.ui.theme.*

@Composable
fun MasarCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Ink2,
        border = androidx.compose.foundation.BorderStroke(1.dp, LineDim),
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

/** بطاقة ملوّنة بتدرّج */
@Composable
fun GradientCard(
    gradient: List<Color>,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(gradient))
    ) {
        Column(Modifier.padding(18.dp), content = content)
    }
}

/** بطاقة إحصائية صغيرة */
@Composable
fun StatCard(
    label: String,
    value: String,
    accent: Color = BrandRed,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Ink2,
        border = androidx.compose.foundation.BorderStroke(1.dp, LineDim),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TxtDim)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TxtDim)
            }
        }
    }
}

/** شارة دائرية صغيرة (للفئة A/B/C/D) */
@Composable
fun CategoryBadge(level: String, modifier: Modifier = Modifier) {
    val (bg, fg) = when (level.uppercase()) {
        "A" -> Green to Color.White
        "B" -> Amber to Color.White
        "C" -> Color(0xFFE8745A) to Color.White
        "D" -> Red to Color.White
        else -> TxtDim to Color.White
    }
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(level.ifBlank { "-" }, color = fg, fontWeight = FontWeight.Bold, fontSize = androidx.compose.ui.unit.TextUnit.Unspecified)
    }
}

/** شريط تقدم أفقي */
@Composable
fun ProgressRow(
    label: String,
    current: Int,
    target: Int,
    accent: Color = BrandRed,
) {
    val ratio = if (target > 0) (current.toFloat() / target).coerceIn(0f, 1f) else 0f
    val animated by animateFloatAsState(targetValue = ratio, label = "progress")
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = TxtSoft, modifier = Modifier.weight(1f))
            Text("$current / $target", style = MaterialTheme.typography.titleSmall, color = TxtPrimary)
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Ink4)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(animated)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )
        }
    }
}

/** صف بيانات بسيط (مفتاح-قيمة) */
@Composable
fun InfoRow(label: String, value: String?, valueColor: Color = TxtPrimary) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TxtDim)
        Text(value ?: "—", style = MaterialTheme.typography.titleSmall, color = valueColor)
    }
}

/** عنوان قسم */
@Composable
fun SectionTitle(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(3.dp)
                .height(18.dp)
                .background(BrandRed, RoundedCornerShape(2.dp))
        )
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = TxtPrimary, fontWeight = FontWeight.Bold)
    }
}

/* ======================================================================
   مكوّنات تصميم هديل السريع (مأخوذة من نموذج Lovable)
   ====================================================================== */

/** بطاقة قسم بعنوان اختياري وعنصر جانبي */
@Composable
fun SectionCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Ink2,
        border = androidx.compose.foundation.BorderStroke(1.dp, LineDim),
    ) {
        Column(Modifier.padding(16.dp)) {
            if (title != null || trailing != null) {
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (title != null) Text(title, style = MaterialTheme.typography.titleMedium, color = TxtPrimary,
                        fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    trailing?.invoke()
                }
            }
            content()
        }
    }
}

/** بطاقة مميزة بتوهّج أصفر خفيف */
@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Brand.copy(alpha = 0.20f), Ink2, Ink2)))
            .border(1.dp, Brand.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
    ) { Column(Modifier.padding(18.dp), content = content) }
}

enum class Tone { Default, Success, Warning, Danger, Brand }

fun toneColor(t: Tone): Color = when (t) {
    Tone.Success -> Green
    Tone.Warning -> Amber
    Tone.Danger -> Red
    Tone.Brand -> Brand
    Tone.Default -> TxtPrimary
}

/** شارة حالة ملوّنة */
@Composable
fun StatusChip(text: String, tone: Tone) {
    val c = if (tone == Tone.Default) TxtDim else toneColor(tone)
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(c.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) { Text(text, color = c, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
}

/** مربع مؤشر صغير (متابعة المشرف) */
@Composable
fun MetricTile(label: String, value: String, unit: String? = null, tone: Tone = Tone.Default, note: String? = null, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Ink3,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (tone == Tone.Danger) Red.copy(alpha = 0.5f) else LineDim),
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TxtDim, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, style = MaterialTheme.typography.headlineMedium, color = toneColor(tone), fontWeight = FontWeight.ExtraBold, maxLines = 1)
                if (unit != null) {
                    Spacer(Modifier.width(3.dp))
                    Text(unit, style = MaterialTheme.typography.labelSmall, color = TxtDim, modifier = Modifier.padding(bottom = 3.dp))
                }
            }
            if (note != null) Text(note, style = MaterialTheme.typography.labelSmall, color = Red, maxLines = 1)
        }
    }
}

/** دائرة بالحرف الأول من الاسم */
@Composable
fun Avatar(name: String, size: androidx.compose.ui.unit.Dp = 48.dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Brand),
        contentAlignment = Alignment.Center,
    ) {
        Text(name.trim().take(1).ifBlank { "؟" }, color = OnBrand, fontWeight = FontWeight.ExtraBold,
            fontSize = androidx.compose.ui.unit.TextUnit(size.value * 0.42f, androidx.compose.ui.unit.TextUnitType.Sp))
    }
}

/** لوحة سيارة بشكل اللوحة السعودية */
@Composable
fun SaudiPlate(letters: String?, numbers: String?) {
    Row(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFF4F2EE))
            .border(2.dp, Color(0xFF111010), RoundedCornerShape(8.dp))
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text((numbers ?: "—"), color = Color(0xFF111010), fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
        Box(Modifier.width(2.dp).fillMaxHeight().background(Color(0xFF111010)))
        Text((letters ?: "—"), color = Color(0xFF111010), fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
        Box(Modifier.fillMaxHeight().width(14.dp).background(Color(0xFF0E7C47)))
    }
}

/** صف معلومات بفاصل */
@Composable
fun KeyValue(label: String, value: String?, ltr: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TxtDim, modifier = Modifier.weight(1f))
        Text(
            if (value.isNullOrBlank()) "—" else if (ltr) "\u2066$value\u2069" else value,
            style = MaterialTheme.typography.bodyMedium, color = TxtPrimary, fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun ThinDivider() { Box(Modifier.fillMaxWidth().height(1.dp).background(LineDim)) }

@Composable
fun brandFieldColorsRound() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Brand, unfocusedBorderColor = Ink4, cursorColor = Brand,
    focusedContainerColor = Ink3, unfocusedContainerColor = Ink3,
)
