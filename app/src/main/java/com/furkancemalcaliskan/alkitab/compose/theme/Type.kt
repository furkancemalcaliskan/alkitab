package com.furkancemalcaliskan.alkitab.compose.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.furkancemalcaliskan.alkitab.R

val readerTextFontFamily = FontFamily.Default

val translationFontFamily = FontFamily(
    Font(R.font.lora_regular, weight = FontWeight.Normal),
    Font(R.font.lora_semibold, weight = FontWeight.SemiBold),
    Font(R.font.lora_italic, weight = FontWeight.Normal, style = FontStyle.Italic),
    Font(R.font.lora_semibold_italic, weight = FontWeight.SemiBold, style = FontStyle.Italic),
)

@OptIn(ExperimentalTextApi::class)
private val appFontFamily = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    val weights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
    FontFamily(
        weights.flatMap { weight ->
            val variation = FontVariation.Settings(FontVariation.weight(weight.weight))
            listOf(
                Font(R.font.google_sans_ui_regular, weight = weight, variationSettings = variation),
                Font(
                    R.font.google_sans_ui_italic,
                    weight = weight,
                    style = FontStyle.Italic,
                    variationSettings = variation,
                ),
            )
        }
    )
} else {
    FontFamily.Default
}

val fontUrdu by lazy {
    FontFamily(
        Font(
            R.font.noto_nastaliq_urdu_regular,
            weight = FontWeight.Normal,
        ),
    )
}

val fontArabic by lazy {
    FontFamily(
        Font(
            R.font.scheherazadenew_regular,
            weight = FontWeight.Normal,
        ),
    )
}

val fontCommon by lazy {
    FontFamily(
        Font(
            R.font.quran_common,
            weight = FontWeight.Normal,
        ),
    )
}

val fontSurah by lazy {
    FontFamily(
        Font(
            R.font.suracon,
            weight = FontWeight.Normal,
        ),
    )
}

val tightTextStyle = TextStyle(
    lineHeightStyle = LineHeightStyle.Default.copy(
        mode = LineHeightStyle.Mode.Tight,
        alignment = LineHeightStyle.Alignment.Center,
    )
)

private val platformTextStyle = PlatformTextStyle(includeFontPadding = false)
private val materialTypography = Typography()

@Composable
fun getAppTypography(): Typography {
    return Typography(
        headlineLarge = materialTypography.headlineLarge.copy(fontFamily = appFontFamily),
        headlineMedium = materialTypography.headlineMedium.copy(fontFamily = appFontFamily),
        headlineSmall = materialTypography.headlineSmall.copy(fontFamily = appFontFamily),
        bodyLarge = TextStyle(
            platformStyle = platformTextStyle,
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.sp
        ),
        bodyMedium = TextStyle(
            platformStyle = platformTextStyle,
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp
        ),
        bodySmall = TextStyle(
            platformStyle = platformTextStyle,
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.sp
        ),
        titleLarge = TextStyle(
            platformStyle = platformTextStyle,
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            platformStyle = platformTextStyle,
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.sp
        ),
        titleSmall = TextStyle(
            platformStyle = platformTextStyle,
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp
        ),
        labelLarge = TextStyle(
            platformStyle = platformTextStyle,
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp
        ),
        labelMedium = TextStyle(
            platformStyle = platformTextStyle,
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.sp
        ),
        labelSmall = TextStyle(
            platformStyle = platformTextStyle,
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.sp
        ),
        displayLarge = TextStyle(
            platformStyle = platformTextStyle,
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 40.sp,
            letterSpacing = 0.sp
        ),
        displayMedium = TextStyle(
            platformStyle = platformTextStyle,
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = 36.sp,
            letterSpacing = 0.sp
        ),
        displaySmall = TextStyle(
            platformStyle = platformTextStyle,
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 32.sp,
            letterSpacing = 0.sp
        ),
    )
}

val type @Composable get() = MaterialTheme.typography
