package com.pfayoux.phonographe.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.pfayoux.phonographe.R

val AtkinsonHyperlegible = FontFamily(
    Font(R.font.atkinson_hyperlegible_regular, FontWeight.Normal),
    Font(R.font.atkinson_hyperlegible_bold, FontWeight.Bold),
)

private fun style(size: Int, line: Double, bold: Boolean = false) = TextStyle(
    fontFamily = AtkinsonHyperlegible,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    fontSize = size.sp,
    lineHeight = (size * line).sp,
    letterSpacing = 0.sp,
)

val AppTypography = Typography(
    /** Chronomètre. */
    displayLarge = style(52, 1.0, bold = true).copy(fontFeatureSettings = "tnum"),
    displayMedium = style(72, 1.0),
    /** Transcription : phrase en cours. */
    displaySmall = style(32, 1.3, bold = true),
    /** Titres du premier lancement. */
    headlineMedium = style(30, 1.2, bold = true),
    /** Valeur du micro utilisé, transcription plus ancienne. */
    headlineSmall = style(24, 1.25, bold = true),
    /** Barre de titre. */
    titleLarge = style(22, 1.25, bold = true),
    /** Titres de carte. */
    titleMedium = style(20, 1.25, bold = true),
    titleSmall = style(18, 1.3, bold = true),
    bodyLarge = style(18, 1.45),
    bodyMedium = style(16, 1.4),
    bodySmall = style(15, 1.35),
    labelLarge = style(17, 1.25, bold = true),
    labelMedium = style(16, 1.25, bold = true),
    labelSmall = style(14, 1.3),
)

val SectionLabelStyle = style(15, 1.3, bold = true).copy(letterSpacing = 0.033.em)
