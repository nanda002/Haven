package com.app.haven.view.common

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.app.haven.notifications.NotificationPrefs
import com.app.haven.notifications.notificationsEnabled
import com.app.haven.notifications.hasSystemNotificationPermission
import com.app.haven.notifications.openNotificationSettings

//shows the system "Allow notifications?" popup the first time dashboard opens
@Composable
fun AskForNotificationsOnce() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(Unit) {
        if (
            NotificationPrefs.masterEnabled(context) &&
            !hasSystemNotificationPermission(context) &&
            !NotificationPrefs.askedOnHome(context)
        ) {
            NotificationPrefs.markAskedOnHome(context)
            NotificationPrefs.markRequested(context)
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}


private fun canShowPermissionDialog(context: android.content.Context, activity: android.app.Activity?): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false   //no dialog before Android 13
    val permission = Manifest.permission.POST_NOTIFICATIONS
    if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) return false
    return !NotificationPrefs.requestedBefore(context) ||
        (activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, permission))
}

// "Push notifications" row for Settings: shows the phone's permission; turning on asks for it
// (or opens the phone's settings if the popup can't be shown any more)
@Composable
fun NotificationsAllRow(
    enabled: Boolean,
    title: String,
    subtitle: String,
    onPermissionResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        onPermissionResult()
    }
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = enabled,
            onCheckedChange = { wantOn ->
                when {
                    !wantOn -> {
                        // Disable notifications within Haven.
                        NotificationPrefs.setMasterEnabled(context, false)
                        onPermissionResult()
                    }

                    hasSystemNotificationPermission(context) -> {
                        // Android permission already exists.
                        NotificationPrefs.setMasterEnabled(context, true)
                        onPermissionResult()
                    }

                    canShowPermissionDialog(context, activity) -> {
                        NotificationPrefs.setMasterEnabled(context, true)
                        NotificationPrefs.markAskedOnHome(context)
                        NotificationPrefs.markRequested(context)
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }

                    else -> {
                        // Android no longer permits a native request.
                        NotificationPrefs.setMasterEnabled(context, true)
                        openNotificationSettings(context)
                    }
                }
            },
            modifier = Modifier.semantics { contentDescription = title }
        )
    }
}