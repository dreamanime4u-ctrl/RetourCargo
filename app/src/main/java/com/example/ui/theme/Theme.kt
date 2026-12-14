package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage

private val LightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyContainer,
    onPrimaryContainer = OnNavyContainer,
    secondary = OrangeAccentDark,
    onSecondary = Color.White,
    secondaryContainer = OrangeContainer,
    onSecondaryContainer = OnOrangeContainer,
    tertiary = SuccessGreen,
    onTertiary = Color.White,
    tertiaryContainer = SuccessGreenContainer,
    onTertiaryContainer = OnSuccessGreenContainer,
    background = BackgroundLight,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    outlineVariant = OutlineSubtle,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ErrorRed
)

private val DarkColorScheme = darkColorScheme(
    primary = NavyPrimaryNight,
    onPrimary = Color(0xFF174C63),
    primaryContainer = NavyPrimaryLight,
    onPrimaryContainer = OnNavyContainer,
    secondary = OrangeAccentNight,
    onSecondary = Color(0xFF4A2600),
    secondaryContainer = Color(0xFFB96820),
    onSecondaryContainer = OrangeContainer,
    tertiary = Color(0xFF5AD48A),
    onTertiary = Color(0xFF00391B),
    tertiaryContainer = Color(0xFF287348),
    onTertiaryContainer = SuccessGreenContainer,
    background = DarkBackground,
    onBackground = Color(0xFFEBF0F7),
    surface = DarkSurface,
    onSurface = Color(0xFFEBF0F7),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFADBBD0),
    outline = DarkOutline,
    error = Color(0xFFFF8A80),
    onError = Color(0xFF600000)
)

val RetourCargoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RetourCargoTheme(
    language: AppLanguage = AppLanguage.ARABIC,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val layoutDirection = when (language) {
        AppLanguage.ARABIC -> LayoutDirection.Rtl
        AppLanguage.FRENCH -> LayoutDirection.Ltr
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = retourCargoTypography(language),
            shapes = RetourCargoShapes,
            content = content
        )
    }
}
