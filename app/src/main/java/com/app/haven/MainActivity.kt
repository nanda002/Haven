package com.app.haven

import com.app.haven.ui.theme.FrostedGlassBackground

import androidx.compose.foundation.background

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.navigation.MainScaffold
import com.app.haven.notifications.EXTRA_NOTIFICATION_TYPE
import com.app.haven.notifications.NotificationTarget
import com.app.haven.notifications.targetFor
import com.app.haven.ui.theme.HavenAppearance
import androidx.compose.foundation.isSystemInDarkTheme
import com.app.haven.ui.theme.HavenTheme
import com.app.haven.view.authUI.AuthScreen
import com.app.haven.view.authUI.WelcomeScreen
import com.app.haven.view.common.householdUI.HouseholdSetupScreen
import com.app.haven.viewmodel.SessionState
import com.app.haven.viewmodel.SessionViewModel

class MainActivity : ComponentActivity() {

    private var pendingTarget by mutableStateOf<NotificationTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) pendingTarget = targetFor(intent.getStringExtra(EXTRA_NOTIFICATION_TYPE))
        HavenAppearance.load(this)
        setContent {
            val dark = when (HavenAppearance.mode) {
                "Dark" -> true
                "System" -> isSystemInDarkTheme()
                else -> false
            }

            androidx.compose.runtime.SideEffect {
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            HavenTheme(darkTheme = dark) {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalContentColor provides MaterialTheme.colorScheme.onBackground
                ) {
                Box(Modifier.fillMaxSize().background(FrostedGlassBackground)) {
                    HavenApp(
                        pendingTarget = pendingTarget,
                        onTargetHandled = { pendingTarget = null }
                    )
                }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        targetFor(intent.getStringExtra(EXTRA_NOTIFICATION_TYPE))?.let { pendingTarget = it }
    }
}

@Composable
fun HavenApp(
    pendingTarget: NotificationTarget? = null,
    onTargetHandled: () -> Unit = {},
    vm: SessionViewModel = viewModel(factory = SessionViewModel.Factory)
) {
    val state by vm.state.collectAsStateWithLifecycle()

    when (val s = state) {
        SessionState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        SessionState.SignedOut -> WelcomeScreen(
            onGetStarted = {},
            authContent = { onBack ->
                AuthScreen(onAuthenticated = vm::refresh, onBack = onBack)
            }
        )
        SessionState.NeedsHousehold -> {
            val deleting by vm.deleting.collectAsStateWithLifecycle()
            val deleteError by vm.deleteError.collectAsStateWithLifecycle()

            HouseholdSetupScreen(
                onDone = vm::refresh,
                onLogout = vm::logOut,
                onDeleteAccount = vm::deleteAccount,
                deleting = deleting,
                deleteError = deleteError,
                onDeleteDialogClosed = vm::clearDeleteError
            )
        }
        SessionState.InHousehold -> MainScaffold(
            onLogout = vm::logOut,
            onLeftHousehold = vm::onLeftHousehold,
            pendingTarget = pendingTarget,
            onTargetHandled = onTargetHandled
        )
        is SessionState.Error -> Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(s.message, color = MaterialTheme.colorScheme.error)
            Button(onClick = vm::refresh) { Text("Retry") }
        }
    }
}