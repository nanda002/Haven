package com.app.haven.view.common.settingsUI

// Settings: notification switches (all + per type) and the camera permission

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.notifications.*
import com.app.haven.view.common.CameraCard
import com.app.haven.view.common.PageHeader
import com.app.haven.viewmodel.notifications.NotificationPrefsViewModel
import com.app.haven.view.common.NotificationsAllRow

private data class PrefItem(val key: String, val title: String)

private val choreItems = listOf(
    PrefItem(PREF_CHORE_REQUESTED, "A roommate hands a chore over to you"),
    PrefItem(PREF_CHORE_ACCEPTED, "Your hand-over is accepted"),
    PrefItem(PREF_CHORE_DECLINED, "Your hand-over is declined"),
    PrefItem(PREF_CHORE_ADDED, "A shared chore is added for you"),
    PrefItem(PREF_CHORE_TURN, "It's your turn: a chore is due for you")
)
private val expenseItems = listOf(PrefItem(PREF_EXPENSE_ADDED, "An expense is added that includes you"))
private val roommateItems = listOf(PrefItem(PREF_ROOMMATE_JOINED, "A new roommate joins"))

@Composable
fun SettingsScreen(onClose: () -> Unit, vm: NotificationPrefsViewModel = viewModel()) {
    val context = LocalContext.current
    val prefs by vm.prefs.collectAsStateWithLifecycle()

    // the phone's permission; re-read when coming back from the system settings page
    var allowed by remember { mutableStateOf(notificationsEnabled(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowed = notificationsEnabled(context) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        PageHeader("Settings", onBack = onClose)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SectionLabel("Notifications")
            // Android decides this one, so tapping opens the phone's settings for Haven
            NotificationsAllRow(enabled = allowed, onPermissionResult = { allowed = notificationsEnabled(context) })

            Spacer(Modifier.height(8.dp))
            SectionLabel("Chores")
            choreItems.forEach { item -> PrefRow(item, prefs, allowed, vm) }

            Spacer(Modifier.height(8.dp))
            SectionLabel("Expenses")
            expenseItems.forEach { item -> PrefRow(item, prefs, allowed, vm) }

            Spacer(Modifier.height(8.dp))
            SectionLabel("Roommates")
            roommateItems.forEach { item -> PrefRow(item, prefs, allowed, vm) }

            Spacer(Modifier.height(16.dp))
            SectionLabel("Permissions")
            CameraCard()
        }
    }
}

// small grey heading
@Composable
private fun SectionLabel(text: String) =
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun PrefRow(item: PrefItem, prefs: Map<String, Boolean>, allowed: Boolean, vm: NotificationPrefsViewModel) =
    ToggleRow(item.title, checked = prefs[item.key] ?: true, enabled = allowed) { vm.set(item.key, it) }

@Composable
private fun ToggleRow(title: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}