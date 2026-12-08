package com.zune.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Paleta oficial editorial Zune fiel a las pantallas de referencia.
 */
object ZuneColors {
    val Background = Color(0xFFFFFFFF)
    val SurfaceSubtle = Color(0xFFF8F8FA)
    val ActiveTint = Color(0xFFFFF0F5)

    val Magenta = Color(0xFFE91E63)
    val MagentaDeep = Color(0xFFC20E60)
    val MagentaMid = Color(0xFFD81B60)
    val Coral = Color(0xFFF0475A)
    val Orange = Color(0xFFFF7043)
    val OrangeWarm = Color(0xFFFF8A00)

    val TextPrimary = Color(0xFF18181B)
    val TextSecondary = Color(0xFF71717A)
    val TextMuted = Color(0xFFA1A1AA)
    val Divider = Color(0xFFF1F1F4)
}

/**
 * Gradientes característicos de Zune (botón Play central, slider, indicador de carrusel y visualizador).
 */
object ZuneBrushes {
    val PrimaryDiagonal: Brush = Brush.linearGradient(
        colors = listOf(ZuneColors.Magenta, ZuneColors.Coral, ZuneColors.OrangeWarm),
        start = Offset(0f, 0f),
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )

    val HorizontalProgress: Brush = Brush.horizontalGradient(
        colors = listOf(ZuneColors.Magenta, ZuneColors.Orange, ZuneColors.OrangeWarm)
    )
}

private val ZuneLightColorScheme = lightColorScheme(
    primary = ZuneColors.MagentaDeep,
    onPrimary = Color.White,
    primaryContainer = ZuneColors.ActiveTint,
    onPrimaryContainer = ZuneColors.MagentaDeep,
    secondary = ZuneColors.Orange,
    onSecondary = Color.White,
    secondaryContainer = ZuneColors.SurfaceSubtle,
    onSecondaryContainer = ZuneColors.TextPrimary,
    background = ZuneColors.Background,
    onBackground = ZuneColors.TextPrimary,
    surface = ZuneColors.Background,
    onSurface = ZuneColors.TextPrimary,
    surfaceVariant = ZuneColors.SurfaceSubtle,
    onSurfaceVariant = ZuneColors.TextSecondary,
    outline = ZuneColors.Divider
)

/**
 * Tipografía editorial Zune:
 * - Display / Headlines ("en rotación", "Pulso Solar"): Sans-Serif Thin/ExtraLight de gran tamaño.
 * - Body / Títulos de lista: Sans-Serif nítido y balanceado.
 * - Label / Tiempos (`01:28`, `03:42`, `12 pistas`): Monospace tabular.
 */
val ZuneTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraLight,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp,
        color = ZuneColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Thin,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp,
        color = ZuneColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 26.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
        color = ZuneColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
        color = ZuneColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        color = ZuneColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        color = ZuneColors.TextSecondary
    ),
    // Reservado para tiempos de reproducción (01:28, 03:42) y contadores (12 pistas)
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.sp,
        color = ZuneColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        color = ZuneColors.TextMuted
    )
)

@Composable
fun ZuneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZuneLightColorScheme,
        typography = ZuneTypography,
        content = content
    )
}
