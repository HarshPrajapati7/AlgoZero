package com.cryptoupi.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cryptoupi.R

val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_variable, weight = FontWeight.Light),
    Font(R.font.space_grotesk_variable, weight = FontWeight.Normal),
    Font(R.font.space_grotesk_variable, weight = FontWeight.Medium),
    Font(R.font.space_grotesk_variable, weight = FontWeight.SemiBold),
    Font(R.font.space_grotesk_variable, weight = FontWeight.Bold),
)

private val AlgoZeroTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 48.sp,
        color = Color(0xFF1A1A1A),
        fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        color = Color(0xFF1A1A1A),
    ),
    titleLarge = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        color = Color(0xFF1A1A1A),
    ),
    titleMedium = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        color = Color(0xFF1A1A1A),
    ),
    bodyLarge = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        color = Color(0xFF4A4A4A),
        fontFeatureSettings = "tnum",
    ),
    labelLarge = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 0.5.sp,
    ),
)

private val AlgoZeroColors = lightColorScheme(
    primary = Color(0xFFD8D3F4),    // Soft Lavender
    onPrimary = Color(0xFF1A1A1A),
    secondary = Color(0xFF171717),  // Deep Charcoal
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFFDDEBE8),   // Soft Mint
    onTertiary = Color(0xFF1A1A1A),
    background = Color(0xFFFBF9F7), // Neutral off-white
    onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFF2EBE3), // Warm Sand
    onSurfaceVariant = Color(0xFF4A4A4A),
    error = Color(0xFFEF4444),
)

@Composable
fun CryptoUpiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AlgoZeroColors,
        typography = AlgoZeroTypography,
        content = content,
    )
}
