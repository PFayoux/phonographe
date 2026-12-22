package com.pfayoux.phonographe.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Palette.Primary,
    onPrimary = Color.White,
    primaryContainer = Palette.PrimaryContainer,
    onPrimaryContainer = Palette.OnPrimaryContainer,
    secondary = Palette.Phone,
    onSecondary = Color.White,
    secondaryContainer = Palette.PhoneContainer,
    onSecondaryContainer = Palette.OnPhoneContainer,
    tertiary = Palette.Warn,
    tertiaryContainer = Palette.WarnContainer,
    onTertiaryContainer = Palette.OnWarn,
    error = Palette.Record,
    onError = Color.White,
    errorContainer = Palette.RecordContainer,
    onErrorContainer = Palette.OnRecordContainer,
    background = Palette.Paper,
    onBackground = Palette.Ink,
    surface = Palette.Paper,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.SurfaceSoft,
    onSurfaceVariant = Palette.TextTertiary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Palette.SurfaceSoft,
    surfaceContainer = Palette.SurfaceSoft,
    surfaceContainerHigh = Palette.SurfaceSoft,
    surfaceContainerHighest = Palette.TrackOff,
    outline = Palette.Outline,
    outlineVariant = Palette.Divider,
)

/** Thème unique : mode clair, comme les maquettes. */
@Composable
fun PhonographeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, typography = AppTypography, content = content)
}
