package com.app.haven.view.common.profileUI

import com.app.haven.ui.theme.LocalHavenDark

import com.app.haven.ui.theme.AdaptiveColors

import com.app.haven.ui.theme.FrostedGlassBackground

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.app.haven.ui.theme.HavenBlue
import com.app.haven.ui.theme.OffWhite
import com.app.haven.ui.theme.PowderBlue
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
    val savingProfile by vm.savingProfile.collectAsStateWithLifecycle()
    val profileError by vm.profileError.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }

    //Android's photo picker: no storage permission needed; gives back the chosen image (or null if cancelled)
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(vm::onPhotoPicked)
    }

    val profile = (state as? ProfileUiState.Success)?.profile

    if (editing && profile != null) {
        var username by remember(profile.uid) {
            mutableStateOf(profile.username)
        }

        AlertDialog(
            onDismissRequest = {
                if (!savingProfile) editing = false
            },
            title = { Text("Edit Profile") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TextButton(
                        onClick = {
                            pickPhoto.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        },
                        enabled = !uploading
                    ) {
                        Text(if (uploading) "Uploading…" else "Change photo")
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            if (it.length <= 40) username = it
                        },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = profile.email,
                        onValueChange = {},
                        label = { Text("Email") },
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    profileError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.saveUsername(username) { editing = false }
                    },
                    enabled = !savingProfile &&
                        !uploading && username.isNotBlank()
                ) {
                    Text(if (savingProfile) "Saving…" else "Save Changes")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editing = false },
                    enabled = !savingProfile
                ) { Text("Cancel") }
            }
        )
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        PageHeader("PROFILE", onBack = onClose)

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
                    onEdit = { editing = true },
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
    onChangePhoto: () -> Unit,
    onEdit: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        //profile picture (or initials if there isn't one) + username
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
        if (LocalHavenDark.current) Color(0xFF101C32)
        else HavenBlue
    )
                .padding(vertical = 28.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(100.dp)
                    .border(3.dp, Color.White, CircleShape)
                    .padding(5.dp)
                    .clip(CircleShape)
                    .background(AdaptiveColors.ledger),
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
            Spacer(Modifier.height(16.dp))
            uploadError?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                p.username.uppercase(),
                fontFamily = FontFamily.Serif,
                fontSize = 26.sp,
                letterSpacing = 3.sp,
                color = Color.White,
                fontWeight = FontWeight.Normal
            )
        }

        //everything about the user in one card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = if (LocalHavenDark.current)
        Color(0xFF152237)
    else AdaptiveColors.card
        ) {
            Column(
                Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "PERSONAL DETAILS",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )

                    OutlinedButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(
                            horizontal = 16.dp,
                            vertical = 6.dp
                        )
                    ) {
                        Text("Edit")
                    }
                }
            InfoRow("Username", p.username)
            InfoRow("Email", p.email)
            
            InfoRow("Household", p.householdName ?: "Not joined")
            InfoRow("Member since", p.memberSinceMillis?.longDate() ?: "—")
            }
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
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            modifier = Modifier.weight(0.4f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            modifier = Modifier.weight(0.6f),
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun String.initials(): String =
    trim().split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

//millis -> "Nov 3, 2026"
private fun Long.longDate(): String =
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(this))