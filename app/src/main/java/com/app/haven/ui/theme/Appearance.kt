package com.app.haven.ui.theme

import android.content.Context
import androidx.compose.runtime.*

object HavenAppearance {
    var mode by mutableStateOf("Light")
        private set

    fun load(context: Context) {
        mode = context.getSharedPreferences(
            "haven_appearance", Context.MODE_PRIVATE
        ).getString("theme", "Light") ?: "Light"
    }

    fun select(context: Context, value: String) {
        mode = value
        context.getSharedPreferences(
            "haven_appearance", Context.MODE_PRIVATE
        ).edit().putString("theme", value).apply()
    }
}

val LocalHavenDark = compositionLocalOf { false }
