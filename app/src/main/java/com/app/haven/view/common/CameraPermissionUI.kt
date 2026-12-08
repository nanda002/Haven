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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

private fun cameraPreferences(context: Context) =
    context.getSharedPreferences(
        "haven_camera_permission",
        Context.MODE_PRIVATE
    )

fun hasSystemCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

fun cameraDisabledByUser(context: Context): Boolean =
    !cameraPreferences(context).getBoolean("enabled", true)

fun setCameraPreference(context: Context, enabled: Boolean) {
    cameraPreferences(context).edit()
        .putBoolean("enabled", enabled)
        .apply()
}

fun cameraEnabled(context: Context): Boolean =
    !cameraDisabledByUser(context) &&
        hasSystemCameraPermission(context)

private fun openCameraSystemSettings(context: Context) {
    context.startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

class CameraAccessState(
    val enabled: Boolean,
    val disabledByUser: Boolean,
    val blocked: Boolean,
    val enable: () -> Unit,
    val disable: () -> Unit,
    val openSystemSettings: () -> Unit
)

@Composable
fun rememberCameraAccess(
    autoRequest: Boolean = false
): CameraAccessState {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val prefs = remember(context) {
        cameraPreferences(context)
    }

    var enabled by remember {
        mutableStateOf(cameraEnabled(context))
    }

    var disabledByUser by remember {
        mutableStateOf(cameraDisabledByUser(context))
    }

    var blocked by remember {
        mutableStateOf(false)
    }

    var autoAsked by androidx.compose.runtime.saveable.rememberSaveable {
        mutableStateOf(false)
    }

    fun refresh() {
        enabled = cameraEnabled(context)
        disabledByUser = cameraDisabledByUser(context)

        blocked = !hasSystemCameraPermission(context) &&
            prefs.getBoolean("requested", false) &&
            activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.CAMERA
            )
    }

    LifecycleResumeEffect(Unit) {
        refresh()
        onPauseOrDispose { }
    }

    DisposableEffect(prefs) {
        val listener =
            android.content.SharedPreferences.OnSharedPreferenceChangeListener {
                _, _ -> refresh()
            }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            setCameraPreference(context, true)

            prefs.edit()
                .putBoolean("requested", false)
                .apply()
        }

        refresh()
    }

    val enableCamera: () -> Unit = {
        setCameraPreference(context, true)

        if (hasSystemCameraPermission(context)) {
            refresh()
        } else {
            prefs.edit()
                .putBoolean("requested", true)
                .apply()

            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(Unit) {
        if (
            autoRequest &&
            !autoAsked &&
            !cameraDisabledByUser(context) &&
            !hasSystemCameraPermission(context)
        ) {
            autoAsked = true
            refresh()

            if (!blocked) {
                enableCamera()
            }
        }
    }

    return CameraAccessState(
        enabled = enabled,
        disabledByUser = disabledByUser,
        blocked = blocked,
        enable = enableCamera,
        disable = {
            setCameraPreference(context, false)
            refresh()
        },
        openSystemSettings = {
            setCameraPreference(context, true)
            openCameraSystemSettings(context)
        }
    )
}

@Composable
fun CameraCard() {
    val access = rememberCameraAccess()
    var showBlockedDialog by remember {
        mutableStateOf(false)
    }

    if (showBlockedDialog) {
        AlertDialog(
            onDismissRequest = {
                showBlockedDialog = false
            },
            title = {
                Text("Camera permission required")
            },
            text = {
                Text(
                    "Allow camera access in Android settings " +
                        "to scan QR codes and barcodes."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showBlockedDialog = false
                    access.openSystemSettings()
                }) {
                    Text("Open settings")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showBlockedDialog = false
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            Modifier.padding(
                horizontal = 18.dp,
                vertical = 16.dp
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Camera",
                        style = MaterialTheme.typography.bodyLarge
                    )

                    Text(
                        "Allow QR and barcode scanning",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = access.enabled,
                    onCheckedChange = { wantOn ->
                        when {
                            !wantOn -> access.disable()
                            access.blocked -> showBlockedDialog = true
                            else -> access.enable()
                        }
                    },
                    modifier = Modifier.semantics {
                        contentDescription = "Camera"
                    }
                )
            }
        }
    }
}
