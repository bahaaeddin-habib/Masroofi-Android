package com.masroofy.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

// Note: Cairo/Inter font files do not exist in this repo, so we rely on the
// system font stack. Add res/font/cairo_*.ttf + res/font/inter_*.ttf and wire
// FontFamily here when real font binaries are provided.
val MasroofiTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp
    )
)

// Light color scheme based on premium fintech palette
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF101D35),          // Deep Navy
    onPrimary = Color(0xFFFFFFFF),         // White
    background = Color(0xFFF5F7FA),        // Soft White
    surface = Color(0xFFFFFFFF),           // White
    onSurface = Color(0xFF101D35),         // Deep Navy
    secondary = Color(0xFF16B98A),         // Emerald Green
    onSecondary = Color(0xFFFFFFFF),       // White
    error = Color(0xFFEF6474),            // Coral Red
    onError = Color(0xFFFFFFFF),          // White
    outline = Color(0xFF78869A)            // Secondary Text
)

// Dark color scheme based on premium fintech palette
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF8FAFC),           // Primary Text (off-white)
    onPrimary = Color(0xFF101D35),         // Deep Navy
    background = Color(0xFF101827),        // Very Dark Blue
    surface = Color(0xFF1B2940),           // Dark Blue
    onSurface = Color(0xFFF8FAFC),         // Primary Text (off-white)
    secondary = Color(0xFF16B98A),        // Emerald Green
    onSecondary = Color(0xFFFFFFFF),       // White
    error = Color(0xFFEF6474),            // Coral Red
    onError = Color(0xFFFFFFFF),          // White
    outline = Color(0xFFA9B5C8)            // Secondary Text (dark mode)
)

// MasroofiTheme provides the custom theming for the app
@Composable
fun MasroofiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    languageCode: String = "ar",
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val layoutDirection = if (languageCode.equals("en", ignoreCase = true)) {
        LayoutDirection.Ltr
    } else {
        LayoutDirection.Rtl
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MasroofiTypography,
            content = content
        )
    }
}
