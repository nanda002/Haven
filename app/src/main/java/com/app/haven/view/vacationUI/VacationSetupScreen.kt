package com.app.haven.view.vacationUI

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.domain.chore.ChoreTransferRequest
import com.app.haven.domain.chore.TransferStatus
import com.app.haven.domain.chore.offerFor
import com.app.haven.ui.theme.LocalHavenDark
import com.app.haven.viewmodel.common.profile.ProfileViewModel
import com.app.haven.viewmodel.vacation.VacationSetupViewModel

@Composable
fun VacationSetupScreen(
    householdId: String,
    myUid: String,
    onClose: () -> Unit,
    onOpenChores: () -> Unit,
    onActivated: () -> Unit,
    vm: VacationSetupViewModel = viewModel(factory = VacationSetupViewModel.factory(householdId, myUid)),
    profile: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory)
) {
    val resending by vm.resending.collectAsStateWithLifecycle()
    val reminderTimes by vm.reminderTimes.collectAsStateWithLifecycle()
    val reminderMessage by vm.reminderMessage.collectAsStateWithLifecycle()

    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000L)
        }
    }

    val pending by vm.pending.collectAsStateWithLifecycle()
    val offers by vm.offers.collectAsStateWithLifecycle()
    val roommates by vm.roommates.collectAsStateWithLifecycle()
    val exhausted by vm.exhausted.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val vacation by profile.vacation.collectAsStateWithLifecycle()
    val vacationError by profile.vacationError.collectAsStateWithLifecycle()
    val history by profile.vacationHistory.collectAsStateWithLifecycle()
    var showHistory by remember { mutableStateOf(false) }
    var confirmEndVacation by remember { mutableStateOf(false) }

    val elapsedMillis = vacation.startedAtMillis?.let {
        (now - it).coerceAtLeast(0L)
    }

    val vacationDays = elapsedMillis?.div(86_400_000L)

    if (confirmEndVacation && vacation.on) {
        AlertDialog(
            onDismissRequest = { confirmEndVacation = false },
            title = { Text("End Vacation Mode?") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (elapsedMillis != null) {
                        Text("Days on vacation: $vacationDays")
                    }

                    Text(
                        when {
                            elapsedMillis == null ->
                                "The exact start time is unavailable for this vacation."

                            elapsedMillis < 86_400_000L ->
                                "Vacation periods are only recorded if they last at least 24 hours. Ending now will not add this period to your Vacation History."

                            else ->
                                "Your vacation period will be recorded in your Vacation History."
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmEndVacation = false
                    profile.endVacation()
                }) {
                    Text("End Vacation")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirmEndVacation = false
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            title = {
                Text(
                    "VACATION HISTORY",
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.sp
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (history.isEmpty()) {
                        item { Text("No previous vacations yet.") }
                    }

                    items(history.size) { index ->
                        val period = history[index]
                        val formatter = java.time.format.DateTimeFormatter
                            .ofPattern("MMM d, yyyy")
                        val start = java.time.LocalDate
                            .ofEpochDay(period.startEpochDay)
                        val end = java.time.LocalDate
                            .ofEpochDay(period.endEpochDay)

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    start.format(formatter),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text("Until " + end.format(formatter))
                                Text(
                                    "\${period.endEpochDay - period.startEpochDay + 1} days",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistory = false }) {
                    Text("Close")
                }
            }
        )
    }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(reminderMessage) {
        reminderMessage?.let {
            vm.clearReminderMessage()
            snackbar.showSnackbar(it)
        }
    }
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("vacation_journey", 0) }
    val key = "${householdId}:${myUid}"
    var since by remember(key) { mutableStateOf(prefs.getLong(key, 0L)) }
    var wasActive by remember(key) { mutableStateOf(vacation.on) }
    LaunchedEffect(vacation.on) {
        if (wasActive && !vacation.on) {
            since = 0L
            prefs.edit().remove(key).apply()
        }
        wasActive = vacation.on
    }
    LaunchedEffect(error) { error?.let { vm.onErrorShown(); snackbar.showSnackbar(it) } }
    LaunchedEffect(vacationError) { vacationError?.let { snackbar.showSnackbar(it) } }
    val open = pending.orEmpty()
    val journey = offers.filter { request ->
        (since > 0L && (request.createdAtMillis ?: Long.MAX_VALUE) >= since) ||
            open.any { it.id == request.choreId && it.dueEpochDay == request.dueEpochDay }
    }.sortedBy { it.createdAtMillis ?: Long.MAX_VALUE }
    LaunchedEffect(pending, offers, vacation.on, since) {
        if (!vacation.on && since > 0L) vm.resumeRequests()
    }
    val dark = LocalHavenDark.current
    val warm = if (dark) Color(0xFF503A2E) else Color(0xFFF6E6D6)
    val warmInk = if (dark) Color(0xFFE9C4A4) else Color(0xFF79553E)
    val card = MaterialTheme.colorScheme.surfaceContainerLowest
    val canSend = !busy && roommates.isNotEmpty() && open.any {
        it.id !in exhausted && offerFor(offers, it)?.status != TransferStatus.PENDING
    }
    Scaffold(containerColor = Color.Transparent, snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Column(Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (!vacation.on && open.isNotEmpty()) {
                    TextButton(onClick = onOpenChores) { Text("Finish chores myself") }
                }
                Button(
                    onClick = {
                        if (vacation.on) confirmEndVacation = true
                        else vm.startVacation(onActivated)
                    },
                    enabled = !busy && (vacation.on || pending?.isEmpty() == true),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text(if (vacation.on) "End Vacation Mode" else "Start Vacation Mode") }
                if (!vacation.on && open.isNotEmpty()) {
                    Text("Available once your chores are sorted.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Close") }
                    Text(
                        "VACATION",
                        modifier = Modifier.weight(1f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 25.sp,
                        letterSpacing = 3.sp
                    )
                    OutlinedButton(
                        onClick = { showHistory = true },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("History")
                    }
                }
            }
            if (!vacation.on) item {
                Surface(
                    color = warm,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("☀", fontSize = 44.sp, color = warmInk)

                        Text(
                            "Taking a little break?",
                            fontFamily = FontFamily.Serif,
                            fontSize = 25.sp,
                            color = warmInk
                        )

                        Text(
                            "A little time away, a little peace of mind.",
                            color = warmInk
                        )
                    }
                }
            }

            if (vacation.on) item {
                Surface(
                    color = warm,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("☀", fontSize = 28.sp, color = warmInk)

                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "Vacation Mode",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = warmInk
                            )
                            Text(
                                if (vacation.on) "Active"
                                else "Hand over or finish your open chores.",
                                style = MaterialTheme.typography.bodySmall,
                                color = warmInk
                            )
                        }
                    }
                }
            }
            if (vacation.on) item {
                Surface(
                    color = card,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Days on vacation",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            vacationDays?.toString() ?: "—",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (!vacation.on) item {
                Surface(color = card, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Open household chores", fontWeight = FontWeight.SemiBold)
                                Text(if (pending == null) "Loading…" else "${open.size} remaining", style = MaterialTheme.typography.bodySmall)
                            }
                            FilledIconButton(enabled = canSend, onClick = {
                                if (since == 0L) {
                                    since = System.currentTimeMillis()
                                    prefs.edit().putLong(key, since).apply()
                                }
                                vm.sendRequests()
                            }) { Icon(Icons.Default.Send, "Hand over chores") }
                        }
                        if (pending == null) CircularProgressIndicator()
                        else if (open.isEmpty()) Text("All sorted! You're ready to go.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        open.forEach { chore ->
                            HorizontalDivider()
                            val offer = offerFor(offers, chore)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    chore.title,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )

                                if (offer != null &&
                                    offer.status == TransferStatus.PENDING
                                ) {
                                    val lastSent = maxOf(
                                        offer.createdAtMillis ?: 0L,
                                        reminderTimes[offer.id] ?: 0L
                                    )

                                    val remaining = (
                                        (lastSent + 300_000L - now + 999L) / 1000L
                                    ).coerceAtLeast(0L)

                                    val sending = offer.id in resending

                                    OutlinedButton(
                                        enabled = !sending && remaining == 0L,
                                        onClick = {
                                            vm.resendNotification(offer)
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            when {
                                                sending -> "Sending..."
                                                remaining > 0L ->
                                                    "%d:%02d".format(
                                                        remaining / 60,
                                                        remaining % 60
                                                    )
                                                else -> "Resend"
                                            }
                                        )
                                    }
                                }
                            }
                            Text(when {
                                chore.id in exhausted -> "No eligible roommate left — finish this chore yourself."
                                offer?.status == TransferStatus.PENDING -> "Requested to ${offer.toName}"
                                offer?.status == TransferStatus.DECLINED -> "${offer.toName} declined — waiting for next offer"
                                roommates.isEmpty() -> "No available roommates"
                                else -> "Not handed over yet"
                            }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(TransferStatus.PENDING, TransferStatus.ACCEPTED, TransferStatus.DECLINED).forEach { status ->
                        val (bg, ink) = vacationStatusColors(status, dark)
                        Surface(Modifier.weight(1f), shape = RoundedCornerShape(16.dp), color = bg) {
                            Column(Modifier.padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    journey.count { it.status == status }.toString(),
                                    fontSize = if (vacation.on) 20.sp else 25.sp,
                                    color = ink
                                )
                                Text(when(status) { TransferStatus.ACCEPTED -> "Accepted"; TransferStatus.DECLINED -> "Declined"; else -> "Pending" }, color = ink, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            item { VacationJourneyCard(journey, dark) }
        }
    }
}

private fun vacationStatusColors(status: String, dark: Boolean): Pair<Color, Color> = when(status) {
    TransferStatus.ACCEPTED -> if (dark) Color(0xFF304B40) to Color(0xFFC4DCC6) else Color(0xFFDFE9DE) to Color(0xFF49624E)
    TransferStatus.DECLINED -> if (dark) Color(0xFF502B30) to Color(0xFFFFB4AB) else Color(0xFFF6E6E6) to Color(0xFF985C5C)
    else -> if (dark) Color(0xFF503A2E) to Color(0xFFE9C4A4) else Color(0xFFF6E6D6) to Color(0xFF79553E)
}

@Composable
private fun VacationJourneyCard(journey: List<ChoreTransferRequest>, dark: Boolean) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("HANDOVER JOURNEY", letterSpacing = 2.sp, fontWeight = FontWeight.Medium)
            if (journey.isEmpty()) Text("Your handover requests will appear here.", style = MaterialTheme.typography.bodySmall)
            journey.forEachIndexed { index, request ->
                val (bg, ink) = vacationStatusColors(request.status, dark)
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(32.dp).fillMaxHeight()) {
                        Box(Modifier.size(32.dp).background(bg, CircleShape), contentAlignment = Alignment.Center) {
                            Text(when(request.status) { TransferStatus.ACCEPTED -> "✓"; TransferStatus.DECLINED -> "×"; else -> "…" }, color = ink, fontSize = 20.sp)
                        }
                        if (index < journey.lastIndex) Box(Modifier.weight(1f).width(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                    }
                    Column(Modifier.weight(1f).padding(bottom = 12.dp)) {
                        Text(when(request.status) {
                            TransferStatus.ACCEPTED -> "${request.toName} accepted"
                            TransferStatus.DECLINED -> "${request.toName} declined"
                            else -> "Waiting for ${request.toName}"
                        }, color = ink, fontWeight = FontWeight.Medium)
                        Text(request.choreTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
