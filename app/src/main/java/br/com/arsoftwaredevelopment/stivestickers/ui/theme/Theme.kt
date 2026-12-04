package br.com.arsoftwaredevelopment.stivestickers.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Brand {
    val Violet = Color(0xFF7C3AED)
    val VioletDeep = Color(0xFF6D28D9)
    val Pink = Color(0xFFDB2777)
    val Orange = Color(0xFFF97316)
    val Cyan = Color(0xFF22D3EE)
    val Lime = Color(0xFFA3E635)

    val gradient = Brush.linearGradient(listOf(VioletDeep, Pink, Orange))
    val gradientSoft = Brush.linearGradient(listOf(Violet.copy(alpha = 0.22f), Pink.copy(alpha = 0.16f), Orange.copy(alpha = 0.10f)))
}

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB794FF),
    onPrimary = Color(0xFF250059),
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Color(0xFFEBDDFF),
    secondary = Color(0xFFFF8CC6),
    onSecondary = Color(0xFF5B0034),
    secondaryContainer = Color(0xFF831843),
    onSecondaryContainer = Color(0xFFFFD8E8),
    tertiary = Brand.Cyan,
    onTertiary = Color(0xFF00363F),
    background = Color(0xFF0F0B1A),
    onBackground = Color(0xFFEDE7F6),
    surface = Color(0xFF0F0B1A),
    onSurface = Color(0xFFEDE7F6),
    surfaceVariant = Color(0xFF2A2140),
    onSurfaceVariant = Color(0xFFCBC0DD),
    surfaceContainerLowest = Color(0xFF0B0814),
    surfaceContainerLow = Color(0xFF161126),
    surfaceContainer = Color(0xFF1B152D),
    surfaceContainerHigh = Color(0xFF241C3A),
    surfaceContainerHighest = Color(0xFF2E2547),
    outline = Color(0xFF8B80A0),
    outlineVariant = Color(0xFF3B3152),
    error = Color(0xFFFFB4AB),
)

private val LightColors = lightColorScheme(
    primary = Brand.VioletDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEBDDFF),
    onPrimaryContainer = Color(0xFF250059),
    secondary = Brand.Pink,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD8E8),
    onSecondaryContainer = Color(0xFF3E0021),
    tertiary = Color(0xFF0E7490),
    background = Color(0xFFFBF8FF),
    onBackground = Color(0xFF1C1726),
    surface = Color(0xFFFBF8FF),
    onSurface = Color(0xFF1C1726),
    surfaceVariant = Color(0xFFEDE5F7),
    onSurfaceVariant = Color(0xFF4A4458),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F1FC),
    surfaceContainer = Color(0xFFF1EBF8),
    surfaceContainerHigh = Color(0xFFEBE4F4),
    surfaceContainerHighest = Color(0xFFE5DEEF),
    outline = Color(0xFF7B7389),
    outlineVariant = Color(0xFFD5CCE2),
)

private val AppTypography = Typography().run {
    copy(
        displaySmall = displaySmall.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.25).sp),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun StiveTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}

val GradientTitle = TextStyle(brush = Brand.gradient, fontWeight = FontWeight.Black)
