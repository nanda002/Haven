package com.app.haven.ui.theme

import androidx.compose.runtime.Composable

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val HavenHeadingFont: FontFamily = FontFamily.Serif
val HavenBodyFont: FontFamily = FontFamily.Default

val HavenBrandStyle = TextStyle(
    fontFamily = HavenHeadingFont,
    fontWeight = FontWeight.Normal,
    fontSize = 54.sp,
    letterSpacing = 14.sp
)

val Typography = Typography(
    headlineLarge = TextStyle(
        fontFamily = HavenHeadingFont,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 1.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = HavenHeadingFont,
        fontWeight = FontWeight.Normal,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 1.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = HavenHeadingFont,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.8.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = HavenBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    labelLarge = TextStyle(
        fontFamily = HavenBodyFont,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.8.sp
    )
)

val HavenPageTitleStyle: TextStyle
    @Composable get() = HavenBrandStyle.copy(
    fontSize = 28.sp,
    letterSpacing = 5.sp,
    color = AdaptiveColors.ink
)
