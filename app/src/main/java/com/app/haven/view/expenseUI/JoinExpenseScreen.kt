package com.app.haven.view.expenseUI

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.domain.chore.epochDayOfMillis
import com.app.haven.domain.chore.formatEpochDay
import com.app.haven.viewmodel.expense.JoinExpensesViewModel

@Composable
fun JoinExpensesScreen(
    householdId: String,
    myUid: String,
    onDone: () -> Unit,
    vm: JoinExpensesViewModel = viewModel(factory = JoinExpensesViewModel.factory(householdId, myUid))
) {
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val recurring by vm.recurring.collectAsStateWithLifecycle()
    val pickedExpenses by vm.selectedExpenses.collectAsStateWithLifecycle()
    val pickedRecurring by vm.selectedRecurring.collectAsStateWithLifecycle()
    val total by vm.thisMonthTotalCents.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()

    val loading = expenses == null || recurring == null
    val nothing = !loading && expenses!!.isEmpty() && recurring!!.isEmpty()
    val anyPicked = pickedExpenses.isNotEmpty() || pickedRecurring.isNotEmpty()

    Column(Modifier.fillMaxSize().systemBarsPadding().padding(24.dp)) {
        Text("Join shared expenses?", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            "Pick what you want to split with your roommates. Only expenses from this month are shown, and you'll be added to future recurring ones.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                nothing -> Text(
                    "There's nothing to join right now.",
                    Modifier.align(Alignment.Center),
                    textAlign = TextAlign.Center
                )
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (expenses!!.isNotEmpty()) {
                        item { SectionTitle("This month") }
                        items(expenses!!, key = { "e_${it.id}" }) { e ->
                            val day = e.dateEpochDay.takeIf { it > 0L }
                                ?: e.createdAtMillis?.let { epochDayOfMillis(it) }
                            PickRow(
                                title = e.description.replaceFirstChar { it.uppercase() },
                                subtitle = "${e.amountCents.money()} total · ${day?.shortEpochDay() ?: ""} · paid by ${e.paidByName}",
                                share = vm.myShare(e.amountCents, e.shares),
                                checked = e.id in pickedExpenses,
                                onToggle = { vm.onToggleExpense(e.id) }
                            )
                        }
                    }
                    if (recurring!!.isNotEmpty()) {
                        item { SectionTitle("Upcoming recurring") }
                        items(recurring!!, key = { "r_${it.id}" }) { r ->
                            PickRow(
                                title = r.description.replaceFirstChar { it.uppercase() },
                                subtitle = "${r.amountCents.money()} · ${r.repeat.label} · next ${formatEpochDay(r.dueEpochDay)}",
                                share = vm.myShare(r.amountCents, r.shares),
                                checked = r.id in pickedRecurring,
                                onToggle = { vm.onToggleRecurring(r.id) }
                            )
                        }
                    }
                }
            }
        }

        if (total > 0L) {
            Spacer(Modifier.height(8.dp))
            Text("You'll owe ${total.money()} for this month", fontWeight = FontWeight.SemiBold)
        }
        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(12.dp))
        Button(
            { vm.onConfirm(onDone) },
            Modifier.fillMaxWidth(),
            enabled = !saving && (anyPicked || nothing)
        ) {
            when {
                saving -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                nothing -> Text("Continue")
                else -> Text("Add me")
            }
        }
        if (!nothing) {
            TextButton(onDone, Modifier.fillMaxWidth(), enabled = !saving) { Text("Skip for now") }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun PickRow(title: String, subtitle: String, share: Long, checked: Boolean, onToggle: () -> Unit) {
    ElevatedCard(
        Modifier.fillMaxWidth().clickable(onClick = onToggle),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked, { onToggle() })
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(share.money(), fontWeight = FontWeight.SemiBold)
                Text("your share", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}