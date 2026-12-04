package com.app.haven.view.vacationUI

// Vacation mode screen: shows whether it is on, switching on opens the setup screen, switching off ends it

import androidx.compose.foundation.layout.*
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
        PageHeader("Vacation mode", onBack = onClose)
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
    ProfileSection("Vacation Mode") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (vacation.on) "On" else "Off", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (vacation.on)
                        "Since ${formatEpochDay(vacation.sinceEpochDay)}. You won't be given new chores automatically and your contribution is paused."
                    else
                        "Turn it on when you are away. You will hand over or finish your open chores first.",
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