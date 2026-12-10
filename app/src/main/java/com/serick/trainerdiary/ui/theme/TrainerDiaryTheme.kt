package com.serick.trainerdiary.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val TrainerDiaryDarkColorScheme = darkColorScheme(
    primary = Color(0xFF722F37),
    onPrimary = Color(0xFFFFF7F8),
    primaryContainer = Color(0xFF3B2026),
    onPrimaryContainer = Color(0xFFF4EEEE),
    secondary = Color(0xFFB9ADB1),
    onSecondary = Color(0xFF100E0F),
    secondaryContainer = Color(0xFF20191A),
    onSecondaryContainer = Color(0xFFF4EEEE),
    tertiary = Color(0xFF8F8387),
    onTertiary = Color(0xFF100E0F),
    background = Color(0xFF100E0F),
    onBackground = Color(0xFFF4EEEE),
    surface = Color(0xFF181416),
    onSurface = Color(0xFFF4EEEE),
    surfaceVariant = Color(0xFF20191A),
    onSurfaceVariant = Color(0xFFB9ADB1),
    outline = Color(0xFF403238),
    outlineVariant = Color(0xFF403238),
    error = Color(0xFFD87070),
    onError = Color(0xFF100E0F),
    errorContainer = Color(0xFF3B2026),
    onErrorContainer = Color(0xFFF4EEEE),
)

private val TrainerDiaryTypography = Typography(
    headlineMedium = Typography().headlineMedium.copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = Typography().titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = Typography().titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
    bodyLarge = Typography().bodyLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Normal),
    bodyMedium = Typography().bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelLarge = Typography().labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
)

private val TrainerDiaryShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
)

object TrainerDiarySemanticColors {
    val completedContainer = Color(0xFF202820)
    val completedAccent = Color(0xFF8FA58B)
}

@Composable
fun TrainerDiaryTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TrainerDiaryDarkColorScheme,
        typography = TrainerDiaryTypography,
        shapes = TrainerDiaryShapes,
        content = content,
    )
}
