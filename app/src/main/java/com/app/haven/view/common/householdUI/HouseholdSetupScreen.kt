package com.app.haven.view.common.householdUI

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.font.FontWeight
import com.app.haven.ui.theme.AdaptiveColors
import com.app.haven.ui.theme.DashboardColors
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.app.haven.ui.theme.FrostedGlassBackground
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
    var joined by rememberSaveable { mutableStateOf<Triple<String, String, String>?>(null) }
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
        JoinExpensesScreen(householdId = j.first, myUid = j.second, householdName = j.third, onDone = onDone)
        return
    }

    if (mode == SetupMode.JOIN && !manual) {
        Box(Modifier.fillMaxSize().systemBarsPadding()) {
            JoinScanScreen(
                onCode = { scanned -> code = scanned; vm.join(scanned) {hid, uid, name -> joined = Triple(hid, uid, name); mode = SetupMode.JOIN_EXPENSES }},
                onEnterManually = { manual = true; vm.clearError() },
                onBack = { manual = true; vm.clearError() },
                onRetry = { vm.clearError() },
                joining = ui.loading,
                error = ui.error
            )
        }
    } else {
        Column(
            Modifier.fillMaxSize()
                
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (mode != SetupMode.JOIN) {
                Text("Welcome! Let's set up your Haven.",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DashboardColors.Ink,
                    textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
            }

            when (mode) {
                SetupMode.CHOOSE -> {
                    Button(
                        { mode = SetupMode.JOIN; manual = true },
                        Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdaptiveColors.button,
                            contentColor = AdaptiveColors.buttonText
                        )
                    ) { Text("Join an existing household") }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        { mode = SetupMode.CREATE },
                        Modifier.fillMaxWidth().height(52.dp),
                        border = BorderStroke(1.dp, DashboardColors.Line),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DashboardColors.Ink)
                    ) { Text("Create a new household") }
                    Spacer(Modifier.height(40.dp))

                    // who is signed in, so it's clear which account is joining or creating
                    username?.let {
                        Text("Logged in as", fontSize = 13.sp, color = DashboardColors.Muted)
                        Text(it, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = DashboardColors.Ink)
                        Spacer(Modifier.height(12.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onLogout,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, DashboardColors.Line),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DashboardColors.Ink)
                        ) { Text("Log out") }
                        OutlinedButton(
                            { showDelete = true },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("Delete account") }
                    }
                }

                SetupMode.CREATE -> {
                    OutlinedTextField(name, { name = it }, label = { Text("Household name") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    FormFooter(ui.error, ui.loading, "Create",
                        onSubmit = { vm.create(name, onDone) },
                        onBack = { mode = SetupMode.CHOOSE; vm.clearError() })
                }

                SetupMode.JOIN -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        color = Color(0xFF101F46)
                    ) {
                        Column(
                            Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                Icons.Default.Home,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(46.dp)
                            )
                            Text(
                                "Welcome home.",
                                fontFamily = FontFamily.Serif,
                                fontSize = 30.sp,
                                color = Color.White
                            )
                            Text(
                                "Your shared space awaits.",
                                color = Color(0xFFDCE7F5),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(Modifier.height(30.dp))

                    Text(
                        "JOIN YOUR HOUSEHOLD",
                        letterSpacing = 2.sp,
                        style = MaterialTheme.typography.labelLarge
                    )

                    Spacer(Modifier.height(16.dp))

                    Card(
                        onClick = {
                            manual = false
                            vm.clearError()
                        },
                        enabled = !ui.loading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor =
                                MaterialTheme.colorScheme.surfaceContainerLowest
                        )
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(52.dp)
                            )
                            Text(
                                "Scan QR Code",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Scan your roommate's invitation",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    Text(
                        "OR ENTER YOUR CODE",
                        letterSpacing = 1.sp,
                        style = MaterialTheme.typography.labelMedium
                    )

                    Spacer(Modifier.height(16.dp))

                    LimitedTextField(
                        value = code,
                        onValueChange = {
                            code = it.uppercase().filter { c -> c.isLetterOrDigit() }
                        },
                        maxLength = InputLimits.INVITE_CODE,
                        label = "Household code",
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    FormFooter(
                        ui.error,
                        ui.loading,
                        "Join Household",
                        enabled = code.length == InputLimits.INVITE_CODE,
                        onSubmit = {
                            vm.join(code) { hid, uid, name ->
                                joined = Triple(hid, uid, name)
                                mode = SetupMode.JOIN_EXPENSES
                            }
                        },
                        onBack = {
                            mode = SetupMode.CHOOSE
                            vm.clearError()
                        }
                    )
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