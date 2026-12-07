package com.app.haven.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AdaptiveColors {
    val sageInk: Color
        @Composable get() = if (LocalHavenDark.current) Color(0xFFC4DCC6) else SageInk


    val ink: Color
        @Composable get() =
            if (LocalHavenDark.current) Color(0xFFDCE7F5)
            else Color(0xFF101F46)

    val ledger: Color
        @Composable get() =
            if (LocalHavenDark.current) Color(0xFF243D60)
            else Color(0xFFDCEBFC)

    val chores: Color
        @Composable get() =
            if (LocalHavenDark.current) Color(0xFF503A2E)
            else Color(0xFFF6E6D6)

    val groceries: Color
        @Composable get() =
            if (LocalHavenDark.current) Color(0xFF304B40)
            else Color(0xFFDFE9DE)

    val brownText: Color
        @Composable get() =
            if (LocalHavenDark.current) Color(0xFFE9C4A4)
            else Color(0xFF593C2B)

    val muted: Color
        @Composable get() =
            if (LocalHavenDark.current) Color(0xFFBAC7D9)
            else Color(0xFF536F8B)

    val card: Color
        @Composable get() =
            if (LocalHavenDark.current) Color(0xFF1B2C45)
            else Color.White

    val button: Color
        @Composable get() =
            if (LocalHavenDark.current) Color(0xFFB9D3F4)
            else Color(0xFF101F46)

    val buttonText: Color
        @Composable get() =
            if (LocalHavenDark.current) Color(0xFF101F46)
            else Color.White
}
