package com.app.haven.view.groceryItemUI

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.app.haven.view.common.BarcodeScanner
import com.app.haven.view.common.rememberCameraAccess
import com.app.haven.view.common.PageHeader

@Composable
fun ScanProductScreen(
    onScanned: (String) -> Unit,
    onClose: () -> Unit
) {
    val access = rememberCameraAccess(
        autoRequest = true
    )

    Column(Modifier
        .fillMaxSize()
        .padding(16.dp)) {
        PageHeader(title = "Scan a barcode", onBack = onClose)

        if (access.enabled) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                BarcodeScanner(
                    formats = emptyList(),
                    onScanned = onScanned,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text(
                "Point the camera at a product's barcode",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            )
        } else {
            CameraPermissionMessage(
                blocked = access.blocked,
                disabledByUser = access.disabledByUser,
                onAllow = access.enable,
                onOpenSettings = access.openSystemSettings,
                onTypeInstead = onClose,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun CameraPermissionMessage(
    blocked: Boolean,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    onTypeInstead: () -> Unit,
    modifier: Modifier = Modifier,
    disabledByUser: Boolean = false,
    scanningQr: Boolean = false
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            if (disabledByUser) "Camera access disabled"
            else "Camera permission required",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )

        Text(
            when {
                disabledByUser ->
                    "Camera access is turned off in Haven. Enable it to continue scanning."

                blocked ->
                    "Camera permission is denied. Allow access in Android settings."

                scanningQr ->
                    "Allow camera access to scan your household invitation."

                else ->
                    "Allow camera access to scan product barcodes."
            },
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )

        when {
            blocked -> {
                Button(onClick = onOpenSettings) {
                    Text("Open settings")
                }
            }

            disabledByUser -> {
                Button(onClick = onAllow) {
                    Text("Enable camera")
                }
            }

            else -> {
                Button(onClick = onAllow) {
                    Text("Allow camera")
                }
            }
        }

        OutlinedButton(onClick = onTypeInstead) { Text("Type it instead") }
    }
}
