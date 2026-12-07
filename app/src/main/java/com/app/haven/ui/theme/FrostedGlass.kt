package com.app.haven.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val FrostedGlassBackground: Brush
    @Composable get() = Brush.linearGradient(
        colors = if (LocalHavenDark.current) {
            listOf(
                Color(0xFF101827),
                Color(0xFF152747),
                Color(0xFF1B2C45),
                Color(0xFF101827)
            )
        } else {
            listOf(
                Color(0xFFFFFFFF),
                Color(0xFFF3F7FC),
                Color(0xFFE6EEF9),
                Color(0xFFF9FBFE)
            )
        }
    )
