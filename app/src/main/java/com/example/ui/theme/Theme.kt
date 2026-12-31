package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class MaritimeExtraColors(
    val isDark: Boolean,
    val deepBackground: Color,
    val elevatedCard: Color,
    val border: Color,
    val gold: Color,
    val goldHighlight: Color,
    val goldSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val alertRed: Color,
    val alertRedSoft: Color,
    val verifiedGreen: Color,
    val verifiedGreenSoft: Color,
    val pendingAmber: Color,
    val mapOcean: Color,
    val mapLand: Color,
    val mapGrid: Color,
    val mapCoast: Color,
    val ctaStart: Color,
    val ctaEnd: Color,
    val skyPillBg: Color
)

private val DarkExtra = MaritimeExtraColors(
    isDark = true,
    deepBackground = NavyDeep,
    elevatedCard = NavyElevated,
    border = NavyBorder,
    gold = BrassGold,
    goldHighlight = BrassGoldLight,
    goldSoft = BrassGoldSoftDark,
    textPrimary = SlateInk,
    textSecondary = SlateMuted,
    textMuted = SlateSubtle,
    alertRed = Color(0xFFFF5468),
    alertRedSoft = Color(0xFF3E2235),
    verifiedGreen = Color(0xFF2EE2A8),
    verifiedGreenSoft = Color(0xFF084B52),
    pendingAmber = Color(0xFFF5B841),
    mapOcean = Color(0xFF052248),
    mapLand = Color(0xFF0D3B70),
    mapGrid = Color(0xFF1B5694),
    mapCoast = Color(0xFF56A0E0),
    ctaStart = Color(0xFFF8DF6B),
    ctaEnd = Color(0xFFDF9E26),
    skyPillBg = Color(0xFF123F73)
)

private val LightExtra = MaritimeExtraColors(
    isDark = false,
    deepBackground = LightCanvasBottom,
    elevatedCard = LightElevated,
    border = LightBorder,
    gold = LightNavyPrimary,
    goldHighlight = LightAzureDeep,
    goldSoft = BrassGoldSoftLight,
    textPrimary = LightNavyInk,
    textSecondary = LightMuted,
    textMuted = LightSubtle,
    alertRed = AlertCrimson,
    alertRedSoft = AlertCrimsonSoftLight,
    verifiedGreen = VerifiedEmerald,
    verifiedGreenSoft = VerifiedEmeraldSoftLight,
    pendingAmber = PendingAmber,
    mapOcean = Color(0xFFD5E9FB),
    mapLand = Color(0xFFFFFFFF),
    mapGrid = Color(0xFFB3D0EC),
    mapCoast = Color(0xFF4E7DAE),
    ctaStart = LightAzureBright,
    ctaEnd = LightAzureDeep,
    skyPillBg = LightSkyChip
)

val LocalMaritimeColors = staticCompositionLocalOf { LightExtra }

private val DarkColorScheme = darkColorScheme(
    primary = BrassGold,
    onPrimary = NavyDeep,
    primaryContainer = BrassGoldSoftDark,
    onPrimaryContainer = BrassGoldLight,
    secondary = InfoCyan,
    onSecondary = NavyDeep,
    secondaryContainer = NavyElevated,
    onSecondaryContainer = SlateInk,
    tertiary = Vol02Regional,
    onTertiary = NavyDeep,
    background = NavyCanvas,
    onBackground = SlateInk,
    surface = NavySurface,
    onSurface = SlateInk,
    surfaceVariant = NavyElevated,
    onSurfaceVariant = SlateMuted,
    outline = NavyBorder,
    outlineVariant = Color(0xFF162338),
    error = AlertCrimson,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = LightNavyPrimary,
    onPrimary = Color.White,
    primaryContainer = LightSkyChip,
    onPrimaryContainer = LightNavyInk,
    secondary = LightAzureBright,
    onSecondary = Color.White,
    secondaryContainer = LightElevated,
    onSecondaryContainer = LightNavyInk,
    tertiary = VerifiedEmerald,
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = LightNavyInk,
    surface = LightSurfacePure,
    onSurface = LightNavyInk,
    surfaceVariant = LightElevated,
    onSurfaceVariant = LightMuted,
    outline = LightBorder,
    outlineVariant = Color(0xFFE1EDFB),
    error = AlertCrimson,
    onError = Color.White
)

private val MaritimeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VeilleMaritimeTheme(
    darkTheme: Boolean = false,
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) DarkExtra else LightExtra
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalMaritimeColors provides extraColors,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildMaritimeTypography(isArabic),
            shapes = MaritimeShapes,
            content = content
        )
    }
}

object MaritimeTheme {
    val colors: MaritimeExtraColors
        @Composable get() = LocalMaritimeColors.current
}
