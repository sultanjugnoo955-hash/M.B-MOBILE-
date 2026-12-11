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
import androidx.compose.ui.unit.dp

@Immutable
data class MBShopColors(
    val headerNavyStart: Color,
    val headerNavyEnd: Color,
    val electricAccent: Color,
    val skyAccent: Color,
    val goldAccent: Color,
    val goldBright: Color,
    val goldSurface: Color,
    val success: Color,
    val successSurface: Color,
    val warning: Color,
    val warningSurface: Color,
    val danger: Color,
    val dangerSurface: Color,
    val cardBorder: Color,
    val repairAccent: Color,
    val repairSurface: Color
)

private val LightShopColors = MBShopColors(
    headerNavyStart = Navy900,
    headerNavyEnd = Navy800,
    electricAccent = ElectricBlue600,
    skyAccent = ElectricSky400,
    goldAccent = Gold500,
    goldBright = Gold400,
    goldSurface = Gold50,
    success = Emerald600,
    successSurface = Emerald50,
    warning = Gold600,
    warningSurface = Gold50,
    danger = Rose600,
    dangerSurface = Rose50,
    cardBorder = Slate200,
    repairAccent = Violet600,
    repairSurface = Violet50
)

private val DarkShopColors = MBShopColors(
    headerNavyStart = Navy950,
    headerNavyEnd = Navy900,
    electricAccent = ElectricBlue500,
    skyAccent = ElectricSky400,
    goldAccent = Gold400,
    goldBright = Gold400,
    goldSurface = Color(0xFF3B2F0B),
    success = Color(0xFF34D399),
    successSurface = Color(0xFF064E3B),
    warning = Gold400,
    warningSurface = Color(0xFF3B2F0B),
    danger = Color(0xFFF87171),
    dangerSurface = Color(0xFF450A0A),
    cardBorder = Navy700,
    repairAccent = Color(0xFFA78BFA),
    repairSurface = Color(0xFF2E1065)
)

val LocalMBShopColors = staticCompositionLocalOf { LightShopColors }

private val LightColorScheme = lightColorScheme(
    primary = ElectricBlue600,
    onPrimary = PureWhite,
    primaryContainer = ElectricBlue100,
    onPrimaryContainer = ElectricBlue700,
    secondary = Gold500,
    onSecondary = Navy900,
    secondaryContainer = Gold100,
    onSecondaryContainer = Gold600,
    tertiary = Navy800,
    onTertiary = PureWhite,
    background = Slate50,
    onBackground = Slate900,
    surface = PureWhite,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    outline = Slate200,
    outlineVariant = Slate200,
    error = Rose600,
    onError = PureWhite,
    errorContainer = Rose100,
    onErrorContainer = Rose700
)

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlue500,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = ElectricBlue100,
    secondary = Gold400,
    onSecondary = Navy950,
    secondaryContainer = Color(0xFF451A03),
    onSecondaryContainer = Gold100,
    tertiary = ElectricSky400,
    onTertiary = Navy950,
    background = Navy950,
    onBackground = Slate100,
    surface = Navy900,
    onSurface = Slate100,
    surfaceVariant = Navy800,
    onSurfaceVariant = Slate400,
    outline = Navy700,
    outlineVariant = Navy700,
    error = Color(0xFFF87171),
    onError = Navy950,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Rose100
)

val MBMobileShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

object MBMobileTheme {
    val shopColors: MBShopColors
        @Composable get() = LocalMBShopColors.current
}

@Composable
fun MBMobileTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val shopColors = if (darkTheme) DarkShopColors else LightShopColors

    CompositionLocalProvider(LocalMBShopColors provides shopColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MBMobileTypography,
            shapes = MBMobileShapes,
            content = content
        )
    }
}
