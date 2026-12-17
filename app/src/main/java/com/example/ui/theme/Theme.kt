package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val HighContrastIndustrialScheme = darkColorScheme(
    primary = ElectricGreen,
    onPrimary = AsphaltBlack,
    primaryContainer = ElectricGreenDim,
    onPrimaryContainer = ElectricGreen,
    secondary = ElectricCyan,
    onSecondary = AsphaltBlack,
    secondaryContainer = ElectricCyanDim,
    onSecondaryContainer = ElectricCyan,
    tertiary = IndustrialAmber,
    onTertiary = AsphaltBlack,
    tertiaryContainer = IndustrialAmberDim,
    onTertiaryContainer = IndustrialAmber,
    error = AlertRed,
    onError = PureWhite,
    errorContainer = AlertRedDim,
    onErrorContainer = AlertRed,
    background = AsphaltBlack,
    onBackground = PureWhite,
    surface = CarbonSurface,
    onSurface = PureWhite,
    surfaceVariant = SlateElevated,
    onSurfaceVariant = CrispSilver,
    outline = GridStroke,
    outlineVariant = GridStrokeStrong
)

@Composable
fun SayacKontrolTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HighContrastIndustrialScheme,
        typography = AppTypography,
        content = content
    )
}
