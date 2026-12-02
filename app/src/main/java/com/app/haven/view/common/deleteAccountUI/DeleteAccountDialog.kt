package com.app.haven.view.common.deleteAccountUI

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun DeleteAccountDialog(
    blocked: Boolean,
    deleting: Boolean = false,
    error: String? = null,
    onConfirm: (password: String) -> Unit = {},
    onDismiss: () -> Unit
) {
    if (blocked) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Leave your household first!") },
            text = { Text("Seems like you're a part of shared expenses/chores. Settle up and leave your household in Household details, then you can delete your account.") },
            confirmButton = { TextButton(onDismiss) { Text("OK") } }
        )
        return
    }

    var password by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!deleting) onDismiss() },
        title = { Text("Delete your account?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("This permanently deletes your account and profile. You can't undo this.")
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton({ onConfirm(password) }, enabled = password.isNotEmpty() && !deleting) {
                Text(if (deleting) "Deleting…" else "Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onDismiss, enabled = !deleting) { Text("Cancel") } }
    )
}