package com.pinquiz.lock.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Bảng màu tối giản: trung tính + xanh rêu dịu (không dùng gradient tím/xanh kiểu AI)
private val LightColors = lightColorScheme(
    primary = Color(0xFF1F6E5C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD5EFE7),
    onPrimaryContainer = Color(0xFF0A332A),
    secondary = Color(0xFF4F635B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE3EBE7),
    onSecondaryContainer = Color(0xFF1C2924),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF7F8F7),
    onBackground = Color(0xFF181C1A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF181C1A),
    surfaceVariant = Color(0xFFEBEFED),
    onSurfaceVariant = Color(0xFF46504C),
    outline = Color(0xFF727C78),
    outlineVariant = Color(0xFFD0D7D4)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF70C9B1),
    onPrimary = Color(0xFF00382C),
    primaryContainer = Color(0xFF154E40),
    onPrimaryContainer = Color(0xFFD5EFE7),
    secondary = Color(0xFFB4CCC2),
    onSecondary = Color(0xFF1F352E),
    secondaryContainer = Color(0xFF364B44),
    onSecondaryContainer = Color(0xFFE3EBE7),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF111413),
    onBackground = Color(0xFFE1E5E3),
    surface = Color(0xFF191D1B),
    onSurface = Color(0xFFE1E5E3),
    surfaceVariant = Color(0xFF28302D),
    onSurfaceVariant = Color(0xFFBFC8C4),
    outline = Color(0xFF89938F),
    outlineVariant = Color(0xFF3D4743)
)

// Chỉ khai báo lại các cấp typo tối thiểu để chữ tiếng Việt có dấu thoáng dòng
private val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 32.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    )
)

@Composable
fun PinQuizTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
