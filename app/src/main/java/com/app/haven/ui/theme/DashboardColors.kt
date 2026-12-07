package com.app.haven.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable

object DashboardColors {
    val Slate: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFFB9D3F4) else HavenBlue
    val SlateSoft: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFF607EA4) else PowderBlue
    val Ink: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFFF1F4FA) else PlumInk
    val Muted: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFFBAC7D9) else MutedText
    val ChoreBar: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFFE9C4A4) else Apricot

    val CategoryRent: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFFA9C9F5) else HavenBlue
    val CategoryUtilities: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFFE9C4A4) else Apricot
    val CategoryGroceries: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFF80A6B8) else SlateBlue
    val CategoryOther: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFFC7B9DF) else Hairline

    val OwedBox: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFF142640) else HavenBlue
    val OweBox: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFF45382C) else Color(0xFFFCF6EC)
    val FrameStart: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFF7892B4) else PowderBlue
    val FrameEnd: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFF506987) else Color(0xFFF1DFCF)

    val ChoreSoonBg: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFF503A2E) else ApricotSoft
    val ChoreSoonIcon: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFFE9C4A4) else Apricot
    val ChoreLaterBg: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFF243D60) else PowderBlue
    val ChoreLaterIcon: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFFB9D3F4) else SlateBlue
    val Line: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFF405673) else Hairline
}