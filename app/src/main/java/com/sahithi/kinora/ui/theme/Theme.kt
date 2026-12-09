package com.sahithi.kinora.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme

object KinoraColors {
    val Background = Color(0xFF0B0D14)
    val Surface = Color(0xFF161A24)
    val SurfaceHigh = Color(0xFF222837)
    val Accent = Color(0xFFFF5A36)   // ember orange
    val Gold = Color(0xFFFFC15E)
    val TextPrimary = Color(0xFFF4F5F8)
    val TextSecondary = Color(0xFFA8AEBD)
    val ProfileColors = listOf(
        Color(0xFFFF5A36), Color(0xFF3FA7FF), Color(0xFF3DDC97),
        Color(0xFFB57BFF), Color(0xFFFFC15E), Color(0xFFFF6FAE),
    )
}

/** Large, TV-friendly type scale (read from ~3 metres away). */
private val TvTypography = Typography(
    displayMedium = TextStyle(fontSize = 44.sp, fontWeight = FontWeight.Bold),
    headlineLarge = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 18.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    labelLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 14.sp),
)

/** The only theme in the app: dark mode is enforced, there is no light scheme. */
@Composable
fun KinoraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = KinoraColors.Accent,
            onPrimary = Color.White,
            secondary = KinoraColors.Gold,
            onSecondary = Color.Black,
            background = KinoraColors.Background,
            onBackground = KinoraColors.TextPrimary,
            surface = KinoraColors.Surface,
            onSurface = KinoraColors.TextPrimary,
            surfaceVariant = KinoraColors.SurfaceHigh,
            onSurfaceVariant = KinoraColors.TextSecondary,
            border = KinoraColors.Accent,
        ),
        typography = TvTypography,
        content = content,
    )
}
