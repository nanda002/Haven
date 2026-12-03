package com.app.haven.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Haven light blue theme
val HavenBlue = Color(0xFF1F5F96)
val HavenBlueDark = Color(0xFF123F6B)
val HavenBlueContainer = Color(0xFFD6E9FA)
val HavenBackground = Color(0xFFF2F8FD)

// Welcome screen colors. Use as HavenColors.InkNavy, HavenColors.TileGradient, and so on.
object HavenColors {
    // text
    val InkNavy = Color(0xFF0F1E33)      // near-black navy for the name
    val Slate = Color(0xFF51647A)        // softer text for taglines and hints

    // icon tile and button gradient
    val TileTop = Color(0xFF2A62A3)
    val TileBottom = Color(0xFF163F73)
    val TileGradient = Brush.verticalGradient(listOf(TileTop, TileBottom))
    val TileBorder = Color.White.copy(alpha = 0.15f)

    // background
    val SkyTop = Color(0xFFDCEBFA)
    val SkyBottom = Color(0xFFF7FAFE)
    val WelcomeBackground = Brush.verticalGradient(listOf(SkyTop, SkyBottom))
    val Glow = Color(0xFFBBD4F0)         // soft circle behind the logo

    // tinted shadow
    val BlueShadow = Color(0xFF1B4F8A).copy(alpha = 0.25f)
}