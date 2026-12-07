package com.app.haven.view.common.settingsUI

// Settings: notification preferences (device permission plus one switch per alert) and app permissions

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.app.haven.ui.theme.HavenAppearance
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.notifications.*
import com.app.haven.view.common.CameraCard
import com.app.haven.view.common.NotificationsAllRow
import com.app.haven.view.common.PageHeader
import com.app.haven.viewmodel.notifications.NotificationPrefsViewModel

private data class PrefItem(val key: String, val title: String, val subtitle: String)

private val choreItems = listOf(
    PrefItem(PREF_CHORE_REQUESTED, "Hand-over requests", "When a roommate asks you to take over a chore"),
    PrefItem(PREF_CHORE_ACCEPTED, "Hand-over accepted", "When a roommate accepts a chore you handed over"),
    PrefItem(PREF_CHORE_DECLINED, "Hand-over declined", "When a roommate declines a chore you handed over"),
    PrefItem(PREF_CHORE_ADDED, "New chore assignments", "When a shared chore is assigned to you"),
    PrefItem(PREF_CHORE_TURN, "Daily chore reminder", "A morning reminder on the day a chore is due for you")
)
private val expenseItems = listOf(
    PrefItem(PREF_EXPENSE_ADDED, "Expenses and payments", "When an expense or payment involves you")
)
private val householdItems = listOf(
    PrefItem(PREF_ROOMMATE_JOINED, "New roommates", "When someone joins your household")
)

@Composable
fun SettingsScreen(onClose: () -> Unit, vm: NotificationPrefsViewModel = viewModel()) {
    val context = LocalContext.current
    val prefs by vm.prefs.collectAsStateWithLifecycle()

    // the phone's permission; re-read when coming back from the system settings page
    var allowed by remember { mutableStateOf(notificationsEnabled(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowed = notificationsEnabled(context) }

    Column(Modifier.fillMaxSize().padding(start = 16.dp, top = 16.dp, end = 16.dp)) {
        PageHeader("Settings", onBack = onClose)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(30.dp)
        ) {
            SettingsGroup("Appearance") {
                Column(
                    Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        "App theme",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        "Choose your preferred appearance",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Light", "Dark", "System").forEach { mode ->
                            FilterChip(
                                selected = HavenAppearance.mode == mode,
                                onClick = {
                                    HavenAppearance.select(context, mode)
                                },
                                label = { Text(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            SettingsGroup("Notifications") {
                NotificationsAllRow(
                    enabled = allowed,
                    title = "Push notifications",
                    subtitle = "Allow Haven to send alerts to this device",
                    onPermissionResult = { allowed = notificationsEnabled(context) },
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
                )
                if (!allowed) {
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = dividerColor())
                    Text(
                        "Notifications are turned off for Haven on this device. Turn them on to manage the alerts below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            SettingsGroup("Chores") { PrefRows(choreItems, prefs, allowed, vm) }
            SettingsGroup("Expenses") { PrefRows(expenseItems, prefs, allowed, vm) }
            SettingsGroup("Household") { PrefRows(householdItems, prefs, allowed, vm) }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionLabel("Permissions")
                CameraCard()
            }
        }
    }
}

// a small grey label above a white rounded card
@Composable
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel(title)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth()
        ) { Column(content = content) }
    }
}

@Composable
private fun SectionLabel(text: String) =
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        letterSpacing = androidx.compose.ui.unit.TextUnit.Unspecified,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp)
    )

@Composable
private fun dividerColor() = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

@Composable
private fun PrefRows(items: List<PrefItem>, prefs: Map<String, Boolean>, allowed: Boolean, vm: NotificationPrefsViewModel) {
    items.forEachIndexed { index, item ->
        if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = dividerColor())
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.bodyLarge)
                Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = prefs[item.key] ?: true,
                onCheckedChange = { vm.set(item.key, it) },
                enabled = allowed
            )
        }
    }
}