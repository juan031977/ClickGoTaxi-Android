package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ClickGoColorScheme = darkColorScheme(
    primary = TaxiCyan,
    onPrimary = OnCyan,
    primaryContainer = TaxiCyanDark,
    onPrimaryContainer = TextPrimary,
    secondary = TaxiGold,
    onSecondary = OnGold,
    secondaryContainer = WarningTintBg,
    onSecondaryContainer = TaxiGold,
    tertiary = TaxiGreen,
    onTertiary = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = TextSecondary,
    outline = SubtleBorder,
    outlineVariant = ActiveBorder,
    error = TaxiRed,
    onError = TextPrimary,
    errorContainer = DangerTintBg,
    onErrorContainer = TaxiRedSoft
)

val ClickGoShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ClickGoTaxiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ClickGoColorScheme,
        typography = Typography,
        shapes = ClickGoShapes,
        content = content
    )
}
