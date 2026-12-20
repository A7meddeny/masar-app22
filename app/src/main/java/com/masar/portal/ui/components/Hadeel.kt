package com.masar.portal.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masar.portal.R
import com.masar.portal.ui.theme.*

/* ======================================================================
   مكوّنات تصميم هديل السريع — منقولة من نموذج Lovable (Hadeel Driver Companion)
   الألوان والخطوط والأيقونات (Lucide) والأحجام مطابقة للنموذج
   ====================================================================== */

/** أيقونة Lucide (مرسومة كـ vector في res/drawable/lc_*.xml) */
@Composable
fun Lc(@DrawableRes id: Int, tint: Color = TxtDim, size: Dp = 20.dp, mirrorRtl: Boolean = false, modifier: Modifier = Modifier) {
    val m = if (mirrorRtl && LocalLayoutDirection.current == LayoutDirection.Rtl) modifier.scale(-1f, 1f) else modifier
    Icon(painterResource(id), contentDescription = null, tint = tint, modifier = m.size(size))
}

/** بطاقة قسم: rounded-[20px] border bg-card p-4 */
@Composable
fun SectionCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Ink2, border = BorderStroke(1.dp, LineDim)) {
        Column(Modifier.padding(16.dp)) {
            if (title != null || trailing != null) {
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (title != null) Text(title, style = MaterialTheme.typography.titleMedium, color = TxtPrimary, modifier = Modifier.weight(1f))
                    trailing?.invoke()
                }
            }
            content()
        }
    }
}

/** الخلفية المميزة hero-glow: توهّج أصفر من الزاوية + تدرّج سطحي + ظل أصفر */
fun Modifier.heroGlow(radius: Dp = 20.dp): Modifier = this
    .shadow(18.dp, RoundedCornerShape(radius), ambientColor = Brand.copy(alpha = .5f), spotColor = Brand.copy(alpha = .55f))
    .clip(RoundedCornerShape(radius))
    .background(Brush.linearGradient(listOf(Ink3, Ink2)))
    .drawBehind {
        drawRect(Brush.radialGradient(listOf(Brand.copy(alpha = .28f), Color.Transparent),
            center = Offset(size.width, 0f), radius = size.maxDimension * 0.75f))
    }
    .border(1.dp, Brand.copy(alpha = .25f), RoundedCornerShape(radius))

@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().heroGlow().padding(20.dp), content = content)
}

enum class Tone { Default, Success, Warning, Danger, Brand }

fun toneColor(t: Tone): Color = when (t) {
    Tone.Success -> Green; Tone.Warning -> Amber; Tone.Danger -> Red; Tone.Brand -> Brand; Tone.Default -> TxtPrimary
}

/** StatusChip: rounded-full px-2.5 py-1 text-[11px] font-semibold (لون خفيف) */
@Composable
fun StatusChip(text: String, tone: Tone) {
    val c = if (tone == Tone.Default) TxtDim else toneColor(tone)
    Box(Modifier.clip(RoundedCornerShape(50)).background(c.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(text, color = c, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = PlexArabic, maxLines = 1)
    }
}

/** مربع مؤشر: rounded-2xl border bg-secondary p-3 */
@Composable
fun MetricTile(label: String, value: String, unit: String? = null, tone: Tone = Tone.Default, note: String? = null, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(16.dp), color = Ink3,
        border = BorderStroke(1.dp, if (tone == Tone.Danger) Red.copy(alpha = 0.5f) else LineDim)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, fontSize = 11.sp, color = TxtDim, maxLines = 1, fontFamily = PlexArabic)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, fontFamily = Tajawal, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = toneColor(tone), maxLines = 1)
                if (unit != null) { Spacer(Modifier.width(4.dp)); Text(unit, fontSize = 12.sp, color = TxtDim, modifier = Modifier.padding(bottom = 2.dp)) }
            }
            if (note != null) Text(note, fontSize = 10.sp, color = Red, maxLines = 1)
        }
    }
}

/** دائرة صفراء بالحرف الأول */
@Composable
fun Avatar(name: String, size: Dp = 48.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(Brand), contentAlignment = Alignment.Center) {
        Text(name.trim().take(1).ifBlank { "؟" }, color = OnBrand, fontWeight = FontWeight.ExtraBold, fontFamily = Tajawal,
            fontSize = TextUnit(size.value * 0.42f, TextUnitType.Sp))
    }
}

/** لوحة سعودية: الأرقام يساراً، الحروف، ثم شريط KSA أصفر */
@Composable
fun SaudiPlate(letters: String?, numbers: String?) {
    val fg = OnBrand; val bg = TxtPrimary
    Row(Modifier.clip(RoundedCornerShape(12.dp)).background(bg).border(2.dp, fg, RoundedCornerShape(12.dp)).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically) {
        Text(numbers ?: "—", color = fg, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        Box(Modifier.width(2.dp).fillMaxHeight().background(fg))
        Text(letters ?: "—", color = fg, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, letterSpacing = 2.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        Box(Modifier.width(2.dp).fillMaxHeight().background(fg))
        Column(Modifier.fillMaxHeight().background(Brand).padding(horizontal = 6.dp), verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally) {
            listOf("K", "S", "A").forEach { Text(it, color = fg, fontSize = 9.sp, fontWeight = FontWeight.Bold, lineHeight = 10.sp) }
        }
    }
}

/** صف معلومات: py-2.5 مفتاح رمادي وقيمة */
@Composable
fun KeyValue(label: String, value: String?, ltr: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TxtDim, modifier = Modifier.weight(1f))
        Text(if (value.isNullOrBlank()) "—" else if (ltr) "\u2066$value\u2069" else value,
            style = MaterialTheme.typography.bodyMedium, color = TxtPrimary, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun ThinDivider() { Box(Modifier.fillMaxWidth().height(1.dp).background(LineDim)) }

/** TextField النموذج: عنوان صغير فوق حقل rounded-2xl bg-secondary h-12 مع أيقونة اختيارية */
@Composable
fun HField(
    label: String, value: String, onChange: (String) -> Unit,
    @DrawableRes icon: Int? = null, placeholder: String? = null, password: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text, multiline: Boolean = false, ltr: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TxtDim, fontFamily = PlexArabic)
        OutlinedTextField(
            value = value, onValueChange = onChange, singleLine = !multiline, minLines = if (multiline) 3 else 1,
            placeholder = placeholder?.let { { Text(it, color = TxtDim, fontSize = 14.sp) } },
            leadingIcon = icon?.let { { Lc(it, TxtDim, 18.dp) } },
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboard),
            shape = RoundedCornerShape(16.dp), textStyle = MaterialTheme.typography.bodyMedium.copy(color = TxtPrimary),
            modifier = Modifier.fillMaxWidth().then(if (!multiline) Modifier.heightIn(min = 52.dp) else Modifier),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Brand, unfocusedBorderColor = LineDim, cursorColor = Brand,
                focusedContainerColor = Ink3, unfocusedContainerColor = Ink3,
            ),
        )
    }
}

/** Segmented: مجموعة أزرار داخل rounded-2xl bg-secondary p-1 */
@Composable
fun <T> Segmented(label: String, options: List<Pair<T, String>>, value: T, onChange: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TxtDim)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink3).border(1.dp, LineDim, RoundedCornerShape(16.dp)).padding(4.dp)) {
            options.forEach { (v, l) ->
                val on = v == value
                Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Brand else Color.Transparent).clickable { onChange(v) },
                    contentAlignment = Alignment.Center) {
                    Text(l, color = if (on) OnBrand else TxtDim, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
        }
    }
}

/** PrimaryButton: h-13 rounded-2xl bg-primary font-bold */
@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, loading: Boolean = false, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled && !loading, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Brand, contentColor = OnBrand, disabledContainerColor = Brand.copy(alpha = .4f), disabledContentColor = OnBrand)) {
        if (loading) CircularProgressIndicator(color = OnBrand, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        else Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = PlexArabic)
    }
}

/** منتقي الصورة: مربع 80 بحد متقطع أصفر وأيقونة كاميرا */
@Composable
fun PhotoPickerBox(label: String, addLabel: String, hasPhoto: Boolean, onPick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TxtDim)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (hasPhoto) Box(Modifier.size(80.dp).clip(RoundedCornerShape(16.dp)).background(Ink3).border(1.dp, LineDim, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center) { Lc(R.drawable.lc_image, Green, 24.dp) }
            Box(
                Modifier.size(80.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onPick).drawBehind {
                    drawRoundRect(Brand.copy(alpha = .5f), style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx()))
                }, contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Lc(R.drawable.lc_camera, Brand, 20.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(addLabel, color = Brand, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

/** زر اللغة (pill) */
@Composable
fun LangToggle(isEn: Boolean, onClick: () -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(50)).background(Ink2).border(1.dp, LineDim, RoundedCornerShape(50)).clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Lc(R.drawable.lc_globe, TxtDim, 15.dp); Spacer(Modifier.width(6.dp))
        Text(if (isEn) "العربية" else "English", color = TxtPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** مفتاح تشغيل بشكل النموذج */
@Composable
fun HSwitch(on: Boolean, onToggle: () -> Unit) {
    Box(Modifier.size(width = 48.dp, height = 28.dp).clip(RoundedCornerShape(50)).background(if (on) Brand else InputLine).clickable(onClick = onToggle).padding(2.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(Ink))
    }
}

@Composable
fun brandFieldColorsRound() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Brand, unfocusedBorderColor = LineDim, cursorColor = Brand,
    focusedContainerColor = Ink3, unfocusedContainerColor = Ink3,
)
