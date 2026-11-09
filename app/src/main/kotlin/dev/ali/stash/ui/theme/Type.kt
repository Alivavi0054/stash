package dev.ali.stash.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Typography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 40.sp, lineHeight = 44.sp, letterSpacing = (-1).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.5).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
)

/** Nothing style: monospace, letter-spaced labels and titles, like Nothing OS settings and widgets. */
val NothingTypography = Typography.copy(
    headlineSmall = Typography.headlineSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Normal, letterSpacing = 0.sp),
    titleMedium = Typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Normal, letterSpacing = 0.5.sp),
    labelLarge = Typography.labelLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Normal, letterSpacing = 1.sp),
    labelMedium = Typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp, letterSpacing = 0.5.sp),
    bodyMedium = Typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
)
