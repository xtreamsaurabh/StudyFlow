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
data class StudyFlowExtendedColors(
    val cardSurface: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val accentOrange: Color,
    val accentEmerald: Color,
    val accentBlue: Color,
    val accentPurple: Color,
    val textSecondary: Color,
    val isDark: Boolean
)

val LocalStudyFlowColors = staticCompositionLocalOf {
    StudyFlowExtendedColors(
        cardSurface = SfDarkCard,
        cardElevated = SfDarkCardElevated,
        cardBorder = SfDarkBorder,
        accentOrange = SfOrangeAccent,
        accentEmerald = SfSecondaryGreen,
        accentBlue = SfInfoBlue,
        accentPurple = SfPurpleAccent,
        textSecondary = SfDarkTextSecondary,
        isDark = true
    )
}

private val StudyFlowDarkScheme = darkColorScheme(
    primary = SfPrimaryGreen,
    onPrimary = SfOnPrimaryDark,
    primaryContainer = Color(0xFF17381B),
    onPrimaryContainer = SfPrimaryGreen,
    secondary = SfSecondaryGreen,
    onSecondary = Color(0xFF041D11),
    secondaryContainer = Color(0xFF123022),
    onSecondaryContainer = SfSecondaryGreen,
    tertiary = SfOrangeAccent,
    onTertiary = SfOnOrange,
    tertiaryContainer = Color(0xFF3A1E0B),
    onTertiaryContainer = SfOrangeAccent,
    background = SfDarkBackground,
    onBackground = SfDarkTextPrimary,
    surface = SfDarkSurface,
    onSurface = SfDarkTextPrimary,
    surfaceVariant = SfDarkCard,
    onSurfaceVariant = SfDarkTextSecondary,
    outline = SfDarkBorder,
    outlineVariant = Color(0xFF1E2924),
    error = SfErrorRed,
    onError = Color.White
)

private val StudyFlowLightScheme = lightColorScheme(
    primary = SfLightPrimaryGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5F7DB),
    onPrimaryContainer = Color(0xFF0A3D17),
    secondary = SfLightSecondaryGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3F4E2),
    onSecondaryContainer = Color(0xFF0B3D24),
    tertiary = SfLightOrangeAccent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE4D1),
    onTertiaryContainer = Color(0xFF522204),
    background = SfLightBackground,
    onBackground = SfLightTextPrimary,
    surface = SfLightSurface,
    onSurface = SfLightTextPrimary,
    surfaceVariant = SfLightCardElevated,
    onSurfaceVariant = SfLightTextSecondary,
    outline = SfLightBorder,
    outlineVariant = Color(0xFFE0ECE5),
    error = Color(0xFFD32F2F),
    onError = Color.White
)

val StudyFlowShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun StudyFlowTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudyFlowDarkScheme else StudyFlowLightScheme
    val extendedColors = if (darkTheme) {
        StudyFlowExtendedColors(
            cardSurface = SfDarkCard,
            cardElevated = SfDarkCardElevated,
            cardBorder = SfDarkBorder,
            accentOrange = SfOrangeAccent,
            accentEmerald = SfSecondaryGreen,
            accentBlue = SfInfoBlue,
            accentPurple = SfPurpleAccent,
            textSecondary = SfDarkTextSecondary,
            isDark = true
        )
    } else {
        StudyFlowExtendedColors(
            cardSurface = SfLightCard,
            cardElevated = SfLightCardElevated,
            cardBorder = SfLightBorder,
            accentOrange = SfLightOrangeAccent,
            accentEmerald = SfLightSecondaryGreen,
            accentBlue = Color(0xFF1E70CC),
            accentPurple = Color(0xFF7B42D6),
            textSecondary = SfLightTextSecondary,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalStudyFlowColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StudyFlowTypography,
            shapes = StudyFlowShapes,
            content = content
        )
    }
}

object StudyFlowTokens {
    val colors: StudyFlowExtendedColors
        @Composable
        get() = LocalStudyFlowColors.current
}
