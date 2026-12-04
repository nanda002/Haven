package com.app.haven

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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.app.haven.ui.theme.HavenTheme
import com.app.haven.view.authUI.AuthScreen
import com.app.haven.view.authUI.WelcomeScreen
import com.app.haven.view.common.householdUI.HouseholdSetupScreen
import com.app.haven.viewmodel.SessionState
import com.app.haven.viewmodel.SessionViewModel

class MainActivity : ComponentActivity() {

    // set after tapping a notification, cleared once MainScaffold has navigated
    private var pendingTarget by mutableStateOf<NotificationTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // checks if the app was opened by tapping a notification
        if (savedInstanceState == null) pendingTarget = targetFor(intent.getStringExtra(EXTRA_NOTIFICATION_TYPE))
        setContent {
            HavenTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    HavenApp(
                        pendingTarget = pendingTarget,
                        onTargetHandled = { pendingTarget = null }
                    )
                }
            }
        }
    }

    // app was already open when the notification was tapped
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        targetFor(intent.getStringExtra(EXTRA_NOTIFICATION_TYPE))?.let { pendingTarget = it }
    }
}

@Composable
fun HavenApp(
    // from tapping a notification: go to the matching screen once the main app shows
    pendingTarget: NotificationTarget? = null,
    onTargetHandled: () -> Unit = {},
    vm: SessionViewModel = viewModel(factory = SessionViewModel.Factory)
) {
    val state by vm.state.collectAsStateWithLifecycle()

    when (val s = state) {
        SessionState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        SessionState.SignedOut -> {
            // false = welcome screen, true = login/sign-up form
            var showAuth by rememberSaveable { mutableStateOf(false) }
            if (showAuth) {
                AuthScreen(
                    onAuthenticated = vm::refresh,
                    onBack = { showAuth = false }
                )
            } else {
                WelcomeScreen(onGetStarted = { showAuth = true })
            }
        }
        SessionState.NeedsHousehold -> HouseholdSetupScreen(onDone = vm::refresh, onLogout = vm::logOut)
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