package com.masar.portal.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.masar.portal.i18n.LocalLang

private val HadeelColors = darkColorScheme(
    primary = Brand,
    onPrimary = OnBrand,
    primaryContainer = BrandDim,
    onPrimaryContainer = OnBrand,
    secondary = BrandRedSoft,
    onSecondary = OnBrand,
    background = Ink,
    onBackground = TxtPrimary,
    surface = Ink2,
    onSurface = TxtPrimary,
    surfaceVariant = Ink3,
    onSurfaceVariant = TxtSoft,
    outline = Ink4,
    error = Red,
    onError = TxtPrimary,
)

/** الثيم + الاتجاه حسب اللغة (عربي RTL / English LTR) */
@Composable
fun MasarTheme(lang: String = "ar", content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalLang provides lang,
        LocalLayoutDirection provides if (lang == "en") LayoutDirection.Ltr else LayoutDirection.Rtl,
    ) {
        MaterialTheme(colorScheme = HadeelColors, typography = MasarTypography, content = content)
    }
}
