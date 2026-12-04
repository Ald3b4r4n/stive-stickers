package br.com.arsoftwaredevelopment.stivestickers.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Identidade visual "álbum de figurinhas": papel creme, contorno preto grosso,
 * sombra chapada deslocada e cores vivas e lisas (sem degradês).
 */
object Brand {
    /** Tinta: contornos, sombras e texto principal no tema claro. */
    val Ink = Color(0xFF17150F)
    /** Papel: fundo do tema claro. */
    val Paper = Color(0xFFFFF8EC)
    /** Creme: contornos e texto no tema escuro. */
    val Cream = Color(0xFFF6EBD3)
    val Lemon = Color(0xFFFFD23F)
    val Mint = Color(0xFF2EC4A0)
    val Sky = Color(0xFF5AA9FF)
    val Coral = Color(0xFFFF5D5D)
    val White = Color(0xFFFFFFFF)
}

// Primária em tinta: controles monocromáticos, e a cor fica nos destaques (limão, menta, coral).
private val LightColors = lightColorScheme(
    primary = Brand.Ink,
    onPrimary = Brand.Paper,
    primaryContainer = Color(0xFFFFE9A3),
    onPrimaryContainer = Brand.Ink,
    secondary = Color(0xFF0B7A66),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFBDF3E2),
    onSecondaryContainer = Color(0xFF00382D),
    tertiary = Color(0xFF7A5E00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE9A3),
    onTertiaryContainer = Color(0xFF261A00),
    background = Brand.Paper,
    onBackground = Brand.Ink,
    surface = Brand.Paper,
    onSurface = Brand.Ink,
    surfaceVariant = Color(0xFFF1E4CC),
    onSurfaceVariant = Color(0xFF524A3A),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFF3DF),
    surfaceContainer = Color(0xFFFBEED6),
    surfaceContainerHigh = Color(0xFFF5E6CB),
    surfaceContainerHighest = Color(0xFFEFDEC0),
    outline = Color(0xFF3A3528),
    outlineVariant = Color(0xFFDCCDB0),
)

private val DarkColors = darkColorScheme(
    primary = Brand.Cream,
    onPrimary = Brand.Ink,
    primaryContainer = Color(0xFF4A3C00),
    onPrimaryContainer = Color(0xFFFFE9A3),
    secondary = Color(0xFF55E3BD),
    onSecondary = Color(0xFF00382D),
    secondaryContainer = Color(0xFF0B5C4C),
    onSecondaryContainer = Color(0xFFBDF3E2),
    tertiary = Brand.Lemon,
    onTertiary = Color(0xFF3D2F00),
    tertiaryContainer = Color(0xFF4A3C00),
    onTertiaryContainer = Color(0xFFFFE9A3),
    background = Color(0xFF15130E),
    onBackground = Brand.Cream,
    surface = Color(0xFF15130E),
    onSurface = Brand.Cream,
    surfaceVariant = Color(0xFF2E2A20),
    onSurfaceVariant = Color(0xFFD3C7AE),
    surfaceContainerLowest = Color(0xFF0F0D09),
    surfaceContainerLow = Color(0xFF1B1912),
    surfaceContainer = Color(0xFF221F17),
    surfaceContainerHigh = Color(0xFF2B271D),
    surfaceContainerHighest = Color(0xFF353024),
    outline = Color(0xFFC9BDA3),
    outlineVariant = Color(0xFF443E30),
)

private val AppTypography = Typography().run {
    copy(
        displaySmall = displaySmall.copy(fontWeight = FontWeight.Black, letterSpacing = (-1).sp),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.75).sp),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.25).sp),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.Bold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.Bold),
        labelMedium = labelMedium.copy(fontWeight = FontWeight.Bold),
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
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
