package com.northfield.stoichlab.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Precision Scientific Glassware Palette (verified >= 4.5:1 WCAG AA contrast)
val LabTealLight = Color(0xFF007266)
val LabTealBrand = Color(0xFF00897B)
val LabTealDark = Color(0xFF4DB6AC)

val LabVioletLight = Color(0xFF5E35B1)
val LabVioletDark = Color(0xFFB39DDB)

val LabAmberLight = Color(0xFFB45309)
val LabAmberDark = Color(0xFFFBBF24)

val LightLabColorScheme = lightColorScheme(
    primary = LabTealLight,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCBECE7),
    onPrimaryContainer = Color(0xFF003B34),
    secondary = LabVioletLight,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8DFF8),
    onSecondaryContainer = Color(0xFF2D1168),
    tertiary = LabAmberLight,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    background = Color(0xFFF3F7F9),
    onBackground = Color(0xFF0F1D26),
    surface = Color(0xFFF3F7F9),
    onSurface = Color(0xFF0F1D26),
    surfaceVariant = Color(0xFFE3EDF2),
    onSurfaceVariant = Color(0xFF3D5260),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEAF1F5),
    surfaceContainerHigh = Color(0xFFDCE6EC),
    surfaceContainerHighest = Color(0xFFD0DCE4),
    outline = Color(0xFF6B808E),
    outlineVariant = Color(0xFFC5D4DD),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
)

val DarkLabColorScheme = darkColorScheme(
    primary = LabTealDark,
    onPrimary = Color(0xFF002520),
    primaryContainer = Color(0xFF004D44),
    onPrimaryContainer = Color(0xFFB2DFDB),
    secondary = LabVioletDark,
    onSecondary = Color(0xFF260D59),
    secondaryContainer = Color(0xFF3E2278),
    onSecondaryContainer = Color(0xFFEDE7F6),
    tertiary = LabAmberDark,
    onTertiary = Color(0xFF3A2000),
    tertiaryContainer = Color(0xFF5C3400),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = Color(0xFF0B151E),
    onBackground = Color(0xFFE6F0F5),
    surface = Color(0xFF0B151E),
    onSurface = Color(0xFFE6F0F5),
    surfaceVariant = Color(0xFF1A2D3D),
    onSurfaceVariant = Color(0xFF9EB4C2),
    surfaceContainerLowest = Color(0xFF081017),
    surfaceContainerLow = Color(0xFF101E2B),
    surfaceContainer = Color(0xFF152635),
    surfaceContainerHigh = Color(0xFF1E3447),
    surfaceContainerHighest = Color(0xFF274259),
    outline = Color(0xFF677E8F),
    outlineVariant = Color(0xFF253B4E),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
)
