package com.app.haven.view.vacationUI

import com.app.haven.ui.theme.AdaptiveColors

import com.app.haven.ui.theme.FrostedGlassBackground

// Vacation mode screen: shows whether it is on, switching on opens the setup screen, switching off ends it

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.app.haven.ui.theme.HavenBlue
import com.app.haven.ui.theme.OffWhite
import com.app.haven.ui.theme.ApricotSoft
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.domain.chore.formatEpochDay
import com.app.haven.view.common.PageHeader
import com.app.haven.view.common.profileUI.ProfileSection
import com.app.haven.viewmodel.common.profile.ProfileViewModel
import com.app.haven.viewmodel.common.profile.VacationInfo

@Composable
fun VacationModeScreen(
    onClose: () -> Unit,
    onOpenVacationSetup: () -> Unit,
    vm: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory)
) {
    val vacation by vm.vacation.collectAsStateWithLifecycle()
    val error by vm.vacationError.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PageHeader("VACATION MODE", onBack = onClose)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = AdaptiveColors.chores
        ) {
            Column(
                Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("☀", fontSize = 42.sp, color = AdaptiveColors.brownText)
                Text(
                    if (vacation.on) "Enjoy your break!"
                    else "Taking a little break?",
                    fontFamily = FontFamily.Serif,
                    fontSize = 24.sp,
                    color = AdaptiveColors.ink,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Enjoy your time away while keeping your household organized.",
                    color = AdaptiveColors.brownText,
                    textAlign = TextAlign.Center
                )
            }
        }
        VacationModeSection(vacation, error, onStart = onOpenVacationSetup, onEnd = vm::endVacation)
    }
}

// Switching on opens the Vacation setup screen, it only turns on after the chores are sorted.
@Composable
private fun VacationModeSection(
    vacation: VacationInfo,
    error: String?,
    onStart: () -> Unit,
    onEnd: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = AdaptiveColors.card
    ) {
        Column(
            Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "VACATION STATUS",
                color = AdaptiveColors.ink,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (vacation.on) "Currently on" else "Currently off", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (vacation.on)
                        "Since ${formatEpochDay(vacation.sinceEpochDay)}. You won't be given new chores automatically and your contribution is paused."
                    else
                        "Finish or hand over your open chores before starting your vacation.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Switch(checked = vacation.on, onCheckedChange = { if (it) onStart() else onEnd() })
        }
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}
}
