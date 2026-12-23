package com.agon.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val TrosicDarkColorScheme = darkColorScheme(
    primary = TrosicPrimary,
    onPrimary = TrosicOnPrimary,
    secondary = TrosicSecondary,
    onSecondary = TrosicOnSecondary,
    background = TrosicBackground,
    onBackground = TrosicOnBackground,
    surface = TrosicSurface,
    onSurface = TrosicOnSurface,
    surfaceVariant = TrosicSurfaceVariant,
    onSurfaceVariant = TrosicOnSurfaceVariant,
    surfaceContainer = TrosicSurface,
    surfaceContainerHigh = TrosicSurfaceVariant,
    surfaceContainerHighest = TrosicSurfaceHigh,
    outline = TrosicOutline,
    outlineVariant = TrosicOutlineVariant,
)

private val TrosicLightColorScheme = lightColorScheme(
    primary = TrosicLightPrimary,
    onPrimary = TrosicLightOnPrimary,
    secondary = TrosicSecondary,
    onSecondary = TrosicOnSecondary,
    background = TrosicLightBackground,
    onBackground = TrosicLightOnBackground,
    surface = TrosicLightSurface,
    onSurface = TrosicLightOnBackground,
    surfaceVariant = TrosicLightSurfaceVariant,
    onSurfaceVariant = TrosicLightOnSurfaceVariant,
    outline = TrosicOutline,
    outlineVariant = TrosicOutlineVariant,
)

private val TrosicTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun AgonAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    // dynamicColor is accepted for API compatibility; the Trosic palette is always used.
    val colorScheme = if (darkTheme) TrosicDarkColorScheme else TrosicLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TrosicTypography,
        content = content,
    )
}
