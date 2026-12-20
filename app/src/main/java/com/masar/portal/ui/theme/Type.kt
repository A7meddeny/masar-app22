package com.masar.portal.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.masar.portal.R

/** خطوط تصميم Lovable: Tajawal للعناوين و IBM Plex Sans Arabic للنصوص */
val Tajawal = FontFamily(
    Font(R.font.tajawal_400, FontWeight.Normal),
    Font(R.font.tajawal_500, FontWeight.Medium),
    Font(R.font.tajawal_700, FontWeight.Bold),
    Font(R.font.tajawal_800, FontWeight.ExtraBold),
    Font(R.font.tajawal_900, FontWeight.Black),
)
val PlexArabic = FontFamily(
    Font(R.font.ibm_plex_arabic_400, FontWeight.Normal),
    Font(R.font.ibm_plex_arabic_500, FontWeight.Medium),
    Font(R.font.ibm_plex_arabic_600, FontWeight.SemiBold),
    Font(R.font.ibm_plex_arabic_700, FontWeight.Bold),
)

private fun d(size: Int, w: FontWeight) = TextStyle(fontFamily = Tajawal, fontSize = size.sp, fontWeight = w)
private fun b(size: Int, w: FontWeight, lh: Int? = null) =
    TextStyle(fontFamily = PlexArabic, fontSize = size.sp, fontWeight = w, lineHeight = (lh ?: (size * 1.55).toInt()).sp)

val MasarTypography = Typography(
    displayLarge = d(56, FontWeight.Black),
    displayMedium = d(34, FontWeight.ExtraBold),
    displaySmall = d(28, FontWeight.ExtraBold),
    headlineLarge = d(24, FontWeight.ExtraBold),
    headlineMedium = d(20, FontWeight.ExtraBold),
    headlineSmall = d(18, FontWeight.Bold),
    titleLarge = d(18, FontWeight.Bold),
    titleMedium = d(15, FontWeight.Bold),
    titleSmall = b(13, FontWeight.SemiBold),
    bodyLarge = b(15, FontWeight.Normal),
    bodyMedium = b(14, FontWeight.Normal),
    bodySmall = b(12, FontWeight.Normal),
    labelLarge = b(14, FontWeight.SemiBold),
    labelMedium = b(12, FontWeight.Medium),
    labelSmall = b(11, FontWeight.Medium, 15),
)
