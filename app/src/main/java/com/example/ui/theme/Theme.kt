package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.local.AppUiAppearance

val LocalAaishaAppearance = staticCompositionLocalOf { AppUiAppearance() }

private fun buildDarkColorScheme(primary: Color, secondary: Color) = darkColorScheme(
    primary = primary,
    onPrimary = NavyMidnight,
    primaryContainer = primary.copy(alpha = 0.25f),
    onPrimaryContainer = RoyalBlueContainer,
    secondary = secondary,
    onSecondary = NavyMidnight,
    secondaryContainer = Color(0xFF451A03),
    onSecondaryContainer = AmberGoldLight,
    tertiary = EmeraldProfit,
    onTertiary = NavyMidnight,
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = EmeraldContainer,
    background = NavyMidnight,
    onBackground = Color(0xFFF8FAFC),
    surface = NavyCard,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = NavyElevated,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF334155),
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = CrimsonContainer
)

private fun buildLightColorScheme(primary: Color, secondary: Color) = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryContainer = primary.copy(alpha = 0.14f),
    onPrimaryContainer = OnRoyalBlueContainer,
    secondary = secondary,
    onSecondary = NavyMidnight,
    secondaryContainer = secondary.copy(alpha = 0.18f),
    onSecondaryContainer = OnAmberContainer,
    tertiary = EmeraldDark,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    background = SurfaceIce,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSoft,
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = OnCrimsonContainer
)

private fun scaledTypography(scale: Float): Typography {
    if (scale == 1.0f) return AaishaTypography
    return Typography(
        displaySmall = AaishaTypography.displaySmall.copy(fontSize = AaishaTypography.displaySmall.fontSize * scale),
        headlineMedium = AaishaTypography.headlineMedium.copy(fontSize = AaishaTypography.headlineMedium.fontSize * scale),
        headlineSmall = AaishaTypography.headlineSmall.copy(fontSize = AaishaTypography.headlineSmall.fontSize * scale),
        titleLarge = AaishaTypography.titleLarge.copy(fontSize = AaishaTypography.titleLarge.fontSize * scale),
        titleMedium = AaishaTypography.titleMedium.copy(fontSize = AaishaTypography.titleMedium.fontSize * scale),
        titleSmall = AaishaTypography.titleSmall.copy(fontSize = AaishaTypography.titleSmall.fontSize * scale),
        bodyLarge = AaishaTypography.bodyLarge.copy(fontSize = AaishaTypography.bodyLarge.fontSize * scale),
        bodyMedium = AaishaTypography.bodyMedium.copy(fontSize = AaishaTypography.bodyMedium.fontSize * scale),
        bodySmall = AaishaTypography.bodySmall.copy(fontSize = AaishaTypography.bodySmall.fontSize * scale),
        labelLarge = AaishaTypography.labelLarge.copy(fontSize = AaishaTypography.labelLarge.fontSize * scale),
        labelMedium = AaishaTypography.labelMedium.copy(fontSize = AaishaTypography.labelMedium.fontSize * scale),
        labelSmall = AaishaTypography.labelSmall.copy(fontSize = AaishaTypography.labelSmall.fontSize * scale)
    )
}

@Composable
fun AaishaSoftTheme(
    appearance: AppUiAppearance = AppUiAppearance(),
    darkTheme: Boolean = appearance.darkTheme || isSystemInDarkTheme() && appearance.presetId == "system",
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val primaryColor = Color(appearance.primaryHex)
    val accentColor = Color(appearance.accentHex)
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> buildDarkColorScheme(primary = primaryColor, secondary = accentColor)
        else -> buildLightColorScheme(primary = primaryColor, secondary = accentColor)
    }

    val radius = appearance.cornerRadiusDp.dp
    val shapes = Shapes(
        small = RoundedCornerShape((appearance.cornerRadiusDp * 0.6f).dp),
        medium = RoundedCornerShape(radius),
        large = RoundedCornerShape((appearance.cornerRadiusDp * 1.35f).dp),
        extraLarge = RoundedCornerShape((appearance.cornerRadiusDp * 1.7f).dp)
    )

    CompositionLocalProvider(LocalAaishaAppearance provides appearance) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography(appearance.fontScale),
            shapes = shapes,
            content = content
        )
    }
}
