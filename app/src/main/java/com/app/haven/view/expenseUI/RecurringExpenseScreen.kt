package com.app.haven.view.expenseUI

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.domain.chore.formatEpochDay
import com.app.haven.domain.chore.formatFullEpochDay
import com.app.haven.domain.expense.DomainRecurringExpense
import com.app.haven.domain.expense.nextOccurrenceDay
import com.app.haven.view.common.PageHeader
import com.app.haven.viewmodel.expense.RecurringExpenseViewModel

@Composable
fun RecurringExpenseScreen(
    householdId: String,
    myUid: String,
    onBack: () -> Unit,
    vm: RecurringExpenseViewModel = viewModel(factory = RecurringExpenseViewModel.factory(householdId, myUid))
) {
    val items by vm.items.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var pendingId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingStop by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(error) {
        error?.let { snackbar.showSnackbar(it); vm.onErrorShown() }
    }

    items?.firstOrNull { it.id == pendingId }?.let { r ->
        val close = { pendingId = null }
        AlertDialog(
            onDismissRequest = close,
            title = {
                Text(
                    if (pendingStop) "Stop repeating ${r.description}?"
                    else "Skip the ${formatEpochDay(r.dueEpochDay)} payment?"
                )
            },
            text = {
                Text(
                    if (pendingStop) "Past expenses stay in the Ledger. No new ones will be added."
                    else "${r.description} won't be added that time. The next one will be " +
                            "${formatEpochDay(nextOccurrenceDay(r.startEpochDay, r.repeat, r.occurrence + 1))}."
                )
            },
            confirmButton = {
                TextButton({
                    if (pendingStop) vm.onStop(r.id) else vm.onSkip(r.id)
                    close()
                }) {
                    Text(
                        if (pendingStop) "Stop" else "Skip",
                        color = if (pendingStop) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            },
            dismissButton = { TextButton(close) { Text("Cancel") } }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            PageHeader("Recurring expenses", onBack)
            Spacer(Modifier.height(12.dp))

            val list = items
            when {
                list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                list.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "No recurring expenses. Choose a repeat option when adding an expense.",
                        textAlign = TextAlign.Center
                    )
                }
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(list, key = { it.id }) { r ->
                        RecurringCard(
                            r = r,
                            myUid = myUid,
                            onSkip = { pendingId = r.id; pendingStop = false },
                            onStop = { pendingId = r.id; pendingStop = true }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecurringCard(
    r: DomainRecurringExpense,
    myUid: String,
    onSkip: () -> Unit,
    onStop: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    r.description.replaceFirstChar { it.uppercase() },
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(r.amountCents.money(), fontWeight = FontWeight.SemiBold)
            }
            Text(
                "${r.repeat.label} · next ${formatEpochDay(r.dueEpochDay)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                if (r.endEpochDay > 0L) "Ends ${formatFullEpochDay(r.endEpochDay)}" else "No end date",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Paid by ${if (r.paidByUid == myUid) "you" else r.paidByName} · split between ${r.shares.size}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onSkip) { Text("Skip next") }
                TextButton(onStop) { Text("Stop repeating", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}