package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppLanguage

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold)
)

val PlusJakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

fun retourCargoTypography(language: AppLanguage): Typography {
    val activeFont = when (language) {
        AppLanguage.ARABIC -> CairoFontFamily
        AppLanguage.FRENCH -> PlusJakartaFontFamily
    }
    return if (language == AppLanguage.ARABIC) {
        Typography(
            displaySmall = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Bold,
                fontSize = 35.sp,
                lineHeight = 44.sp
            ),
            headlineMedium = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                lineHeight = 39.sp
            ),
            headlineSmall = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 34.sp
            ),
            titleLarge = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 31.sp
            ),
            titleMedium = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                lineHeight = 29.sp
            ),
            titleSmall = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 19.5.sp,
                lineHeight = 26.sp
            ),
            bodyLarge = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Normal,
                fontSize = 20.5.sp,
                lineHeight = 28.sp
            ),
            bodyMedium = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Normal,
                fontSize = 19.sp,
                lineHeight = 26.sp
            ),
            bodySmall = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Normal,
                fontSize = 17.sp,
                lineHeight = 23.sp
            ),
            labelLarge = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 19.sp,
                lineHeight = 24.sp
            ),
            labelMedium = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Medium,
                fontSize = 16.5.sp,
                lineHeight = 21.sp
            ),
            labelSmall = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                lineHeight = 18.sp
            )
        )
    } else {
        Typography(
            displaySmall = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Bold,
                fontSize = 29.sp,
                lineHeight = 36.sp
            ),
            headlineMedium = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Bold,
                fontSize = 25.sp,
                lineHeight = 32.sp
            ),
            headlineSmall = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                lineHeight = 28.sp
            ),
            titleLarge = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                lineHeight = 26.sp
            ),
            titleMedium = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                lineHeight = 22.sp
            ),
            titleSmall = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.5.sp,
                lineHeight = 20.sp
            ),
            bodyLarge = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Normal,
                fontSize = 16.5.sp,
                lineHeight = 22.sp
            ),
            bodyMedium = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Normal,
                fontSize = 15.5.sp,
                lineHeight = 21.sp
            ),
            bodySmall = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Normal,
                fontSize = 13.5.sp,
                lineHeight = 17.sp
            ),
            labelLarge = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                lineHeight = 20.sp
            ),
            labelMedium = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp,
                lineHeight = 17.sp
            ),
            labelSmall = TextStyle(
                fontFamily = activeFont,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                lineHeight = 15.sp
            )
        )
    }
}

val Typography = retourCargoTypography(AppLanguage.ARABIC)
