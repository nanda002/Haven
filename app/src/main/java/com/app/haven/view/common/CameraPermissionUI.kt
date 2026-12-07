package com.app.haven.view.common

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

//shows whether camera permissions are granted with a button to turn them on
@Composable
fun CameraCard() {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var enabled by remember { mutableStateOf(cameraEnabled(context)) }
    //usually Android shows the permission dialog twice before blocking the permission
    //In this case, the user has to go to the settings to switch it back on
    var blocked by remember { mutableStateOf(false) }

    //check again whenever the user navigates to the household details screen
    LifecycleResumeEffect(Unit) {
        enabled = cameraEnabled(context)
        onPauseOrDispose { }
    }

    //whenever the user clicks on the settings, launcher is activated to show android's dialog (when permissions are currently not granted)
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            enabled = granted
            blocked = !granted && activity != null &&
                    !ActivityCompat.shouldShowRequestPermissionRationale(
                        activity,
                        Manifest.permission.CAMERA
                    )
        }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            Column(Modifier.weight(1f)) {
                Text("Camera", style = MaterialTheme.typography.bodyLarge)
                Text(
                    when {
                        enabled -> "Allow barcode scanning for groceries"
                        blocked -> "Camera access is blocked. Turn it on in settings to scan barcodes"
                        else -> "Allow barcode scanning for groceries"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            //adding a switch instead of a button, similar to notifications
            Switch(
                checked = enabled,
                onCheckedChange = { wantOn ->
                    when {
                        //turning it off
                        !wantOn -> openAppSettings(context)
                        //turning it on but Android has blocked the dialog
                        blocked -> openAppSettings(context)
                        //turning it on and shows the dialog
                        else -> launcher.launch(Manifest.permission.CAMERA)
                    }
                },
                modifier = Modifier.semantics { contentDescription = "Camera" }
            )
            }
        }
    }
}

fun cameraEnabled(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

//directs the user to android's settings if the permissions are currently on
private fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}
