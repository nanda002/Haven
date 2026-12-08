package com.app.haven.view.common.householdUI

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.app.haven.view.common.BarcodeScanner
import com.app.haven.view.common.rememberCameraAccess
import com.app.haven.view.common.inviteCodeFromScan
import com.app.haven.view.groceryItemUI.CameraPermissionMessage
import com.google.mlkit.vision.barcode.common.Barcode

// UI to open camera when clicked on join household
// Opens the camera straight away to scan a household QR code. The camera closes as soon as a valid
// Haven code is read
@Composable
fun JoinScanScreen(
    onCode: (String) -> Unit,
    onEnterManually: () -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    joining: Boolean,
    error: String?
) {
    val access = rememberCameraAccess(
        autoRequest = true
    )

    // bumped after a bad scan so the scanner starts again (it stops after its first result)
    var attempt by remember { mutableIntStateOf(0) }
    var notInvite by remember { mutableStateOf(false) }
    // true once a valid Haven code was read: the camera is removed from the screen while this is true
    var scanned by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Join a household", style = MaterialTheme.typography.headlineSmall)

        if (access.enabled) {
            if (!scanned) {
                Box(
                    Modifier.fillMaxWidth().weight(1f).padding(top = 16.dp).clip(RoundedCornerShape(16.dp))
                ) {
                    key(attempt) {
                        BarcodeScanner(
                            formats = listOf(Barcode.FORMAT_QR_CODE),
                            onScanned = { raw ->
                                val code = inviteCodeFromScan(raw)
                                if (code == null) {
                                    notInvite = true
                                    attempt++
                                } else {
                                    notInvite = false
                                    // removes the camera from the screen
                                    scanned = true
                                    onCode(code)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Text(
                    if (notInvite) "That isn't a Haven invite QR code. Try again."
                    else "Point the camera at your household's QR code",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (notInvite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                )
            } else {
                // camera is closed: either joining, or the join failed
                Column(
                    Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (joining) {
                        CircularProgressIndicator()
                        Text("Joining...", style = MaterialTheme.typography.bodyLarge)
                    } else if (error != null) {
                        Text(
                            error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = {
                            notInvite = false
                            scanned = false
                            attempt++
                            onRetry()
                        }) { Text("Scan again") }
                    }
                }
            }
            if (!joining) {
                OutlinedButton(onClick = onEnterManually, Modifier.fillMaxWidth()) { Text("Enter code manually") }
                TextButton(onClick = onBack, Modifier.fillMaxWidth()) { Text("Back") }
            }
        } else {
            CameraPermissionMessage(
                blocked = access.blocked,
                disabledByUser = access.disabledByUser,
                scanningQr = true,
                onAllow = access.enable,
                onOpenSettings = access.openSystemSettings,
                onTypeInstead = onEnterManually,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onBack, Modifier.fillMaxWidth()) { Text("Back") }
        }
    }
}
