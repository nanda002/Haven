package com.app.haven.view.common.profileUI

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.app.haven.view.common.PageHeader
import com.app.haven.viewmodel.common.profile.ProfileInfo
import com.app.haven.viewmodel.common.profile.ProfileUiState
import com.app.haven.viewmodel.common.profile.ProfileViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

//Profile: who the user is and their household details
//(notifications and camera moved to Settings, vacation moved to the Vacation mode screen)
@Composable
fun ProfileScreen(
    onClose: () -> Unit,
    vm: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory)
) {
    val state by vm.ioState.collectAsStateWithLifecycle()
    val uploading by vm.uploading.collectAsStateWithLifecycle()
    val uploadError by vm.uploadError.collectAsStateWithLifecycle()

    //Android's photo picker: no storage permission needed; gives back the chosen image (or null if cancelled)
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(vm::onPhotoPicked)
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        PageHeader("Profile", onBack = onClose)

        Box(Modifier.fillMaxSize()) {
            when (val s = state) {
                ProfileUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is ProfileUiState.Error -> Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(s.message, color = MaterialTheme.colorScheme.error)
                    Button(vm::load) { Text("Retry") }
                }
                is ProfileUiState.Success -> ProfileContent(
                    s.profile, uploading, uploadError,
                    onChangePhoto = {
                        pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
            }
        }
    }
}

@Composable
private fun ProfileContent(
    p: ProfileInfo,
    uploading: Boolean,
    uploadError: String?,
    onChangePhoto: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        //profile picture (or initials if there isn't one) + username
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(88.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (p.photoUrl != null) {
                    //downloads and shows the picture from its link, cropped to fill the circle
                    AsyncImage(
                        model = p.photoUrl,
                        contentDescription = "Profile picture",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    //default:show the user's initials
                    Text(
                        p.username.initials(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (uploading) CircularProgressIndicator()
            }
            TextButton(onChangePhoto, enabled = !uploading) {
                Text(if (uploading) "Uploading…" else "Change photo")
            }
            uploadError?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                p.username,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        //everything about the user in one card
        ProfileSection("Details") {
            InfoRow("Username", p.username)
            InfoRow("Email", p.email)
            p.joinedAtMillis?.let { InfoRow("Joined", it.longDate()) }
            InfoRow("Household", p.householdName ?: "Couldn't load")
            if (p.householdName != null) InfoRow("Members", "${p.memberCount}")
        }
    }
}

//a titled white card for each section (public: the Vacation mode screen uses it too)
@Composable
fun ProfileSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

//one label on the left, its value on the right
@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

private fun String.initials(): String =
    trim().split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

//millis -> "Nov 3, 2026"
private fun Long.longDate(): String =
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(this))