package com.healthyfood.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Green40 = Color(0xFF1F6B45)
val GreenContainer = Color(0xFFD7EFE0)
val Orange40 = Color(0xFFB8611A)
val Blue40 = Color(0xFF2C6A9E)
val Cream = Color(0xFFF3F6F1)
val Ink = Color(0xFF18241D)

private val colors = lightColorScheme(
    primary = Green40,
    onPrimary = Color.White,
    primaryContainer = GreenContainer,
    onPrimaryContainer = Color(0xFF0C3220),
    secondary = Orange40,
    tertiary = Blue40,
    background = Cream,
    surface = Color(0xFFFBFCF9),
    onBackground = Ink,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE4ECE5),
    outline = Color(0xFF7F9486),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
)

private val typography = Typography(
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 26.sp, color = Ink, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = Ink),
    bodyLarge = TextStyle(fontSize = 16.sp, color = Ink, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, color = Ink, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp),
)

@Composable
fun HealthyFoodTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, shapes = shapes, typography = typography, content = content)
}
