package com.app.haven.view.common.householdUI

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.domain.InputLimits
import com.app.haven.view.common.LimitedTextField
import com.app.haven.viewmodel.household.HouseholdViewModel
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.saveable.rememberSaveable
import com.app.haven.view.common.deleteAccountUI.DeleteAccountDialog
import com.app.haven.view.expenseUI.JoinExpensesScreen


private enum class SetupMode { CHOOSE, CREATE, JOIN, JOIN_EXPENSES }

@Composable
fun HouseholdSetupScreen(
    onDone: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: (String) -> Unit,
    deleting: Boolean,
    deleteError: String?,
    onDeleteDialogClosed: () -> Unit,
    vm: HouseholdViewModel = viewModel()
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val username by vm.username.collectAsStateWithLifecycle()
    var mode by remember { mutableStateOf(SetupMode.CHOOSE) }
    var joined by rememberSaveable { mutableStateOf<Pair<String, String>?>(null) }
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    // JOIN starts on the camera; true once the user chose to type the code instead
    var manual by remember { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }

    //reload who's signed in every time this screen is shown (the account may have changed since last time)
    LaunchedEffect(Unit) { vm.loadUsername() }

    if (showDelete) {
        DeleteAccountDialog(
            blocked = false,
            deleting = deleting,
            error = deleteError,
            onConfirm = onDeleteAccount,
            onDismiss = { showDelete = false; onDeleteDialogClosed() }
        )
    }

    val j = joined
    if (mode == SetupMode.JOIN_EXPENSES && j != null) {
        JoinExpensesScreen(householdId = j.first, myUid = j.second, onDone = onDone)
        return
    }

    if (mode == SetupMode.JOIN && !manual) {
        Box(Modifier.fillMaxSize().systemBarsPadding()) {
            JoinScanScreen(
                onCode = { scanned -> code = scanned; vm.join(scanned) {hid, uid -> joined = hid to uid; mode = SetupMode.JOIN_EXPENSES }},
                onEnterManually = { manual = true; vm.clearError() },
                onBack = { mode = SetupMode.CHOOSE; vm.clearError() },
                onRetry = { vm.clearError() },
                joining = ui.loading,
                error = ui.error
            )
        }
    } else {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().imePadding().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Welcome! Let's set up your Haven.", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(24.dp))

            when (mode) {
                SetupMode.CHOOSE -> {
                    Button({ mode = SetupMode.JOIN; manual = false }, Modifier.fillMaxWidth()) { Text("Join an existing household") }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton({ mode = SetupMode.CREATE }, Modifier.fillMaxWidth()) { Text("Create a new household") }
                    Spacer(Modifier.height(24.dp))
                    // who is signed in, so it's clear which account is joining or creating
                    username?.let {
                        Text("Logged in as $it", style = MaterialTheme.typography.bodyMedium)
                    }
                    TextButton(onLogout) { Text("Log out") }
                    TextButton({ showDelete = true }) { Text("Delete account", color = MaterialTheme.colorScheme.error) }
                }

                SetupMode.CREATE -> {
                    OutlinedTextField(name, { name = it }, label = { Text("Household name") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    FormFooter(ui.error, ui.loading, "Create",
                        onSubmit = { vm.create(name, onDone) },
                        onBack = { mode = SetupMode.CHOOSE; vm.clearError() })
                }

                SetupMode.JOIN -> {
                    LimitedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase().filter { c -> c.isLetterOrDigit() } },
                        maxLength = InputLimits.INVITE_CODE,
                        label = "Invite code",
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth()
                    )
                    FormFooter(ui.error, ui.loading, "Join",
                        enabled = code.length == InputLimits.INVITE_CODE,
                        onSubmit = { vm.join(code) {hid, uid -> joined = hid to uid; mode = SetupMode.JOIN_EXPENSES } },
                        onBack = { manual = false; vm.clearError() })
                }

                SetupMode.JOIN_EXPENSES -> {}
            }
        }
    }
}

@Composable
private fun FormFooter(
    error: String?,
    loading: Boolean,
    label: String,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    enabled: Boolean = true
) {
    error?.let {
        Spacer(Modifier.height(8.dp))
        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
    Spacer(Modifier.height(16.dp))
    Button(onSubmit, Modifier.fillMaxWidth(), enabled = !loading && enabled) {
        if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text(label)
    }
    TextButton(onBack) { Text("Back") }
}