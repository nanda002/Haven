package com.app.haven.view.expenseUI

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.domain.chore.epochDayOfMillis
import com.app.haven.domain.chore.formatEpochDay
import com.app.haven.ui.theme.AdaptiveColors
import com.app.haven.ui.theme.DashboardColors
import com.app.haven.view.common.HavenNameplate
import com.app.haven.view.homeUI.DashCard
import com.app.haven.view.homeUI.DashboardSectionTitle
import com.app.haven.viewmodel.expense.JoinExpensesViewModel

// Shown after joining a household: a welcome step, then the shared expenses the new member can join.
// Styled like the dashboard (same text colours, section titles and cards).
@Composable
fun JoinExpensesScreen(
    householdId: String,
    myUid: String,
    onDone: () -> Unit,
    householdName: String = "",
    showWelcome: Boolean = true,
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

    // saveable so rotating the phone doesn't go back to the welcome step
    var welcome by rememberSaveable { mutableStateOf(showWelcome) }
    if (welcome) {
        WelcomeStep(householdName, onNext = { welcome = false })
        return
    }

    Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp, vertical = 24.dp)) {
        Text(
            "Join shared expenses?",
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = DashboardColors.Ink
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Pick what you want to split with your roommates. Only expenses from this month are shown, and you'll be added to future recurring ones.",
            fontSize = 13.sp,
            color = DashboardColors.Muted
        )
        Spacer(Modifier.height(16.dp))

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                nothing -> Text(
                    "There's nothing to join right now.",
                    Modifier.align(Alignment.Center),
                    color = DashboardColors.Muted,
                    textAlign = TextAlign.Center
                )
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (expenses!!.isNotEmpty()) {
                        item { DashboardSectionTitle("THIS MONTH", Modifier.padding(top = 8.dp)) }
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
                        item { DashboardSectionTitle("UPCOMING RECURRING", Modifier.padding(top = 8.dp)) }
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
            Text(
                "You'll owe ${total.money()} for this month",
                fontWeight = FontWeight.SemiBold,
                color = DashboardColors.Ink
            )
        }
        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(12.dp))
        Button(
            { vm.onConfirm(onDone) },
            Modifier.fillMaxWidth().height(52.dp),
            enabled = !saving && (anyPicked || nothing),
            colors = ButtonDefaults.buttonColors(
                containerColor = AdaptiveColors.button,
                contentColor = AdaptiveColors.buttonText
            )
        ) {
            when {
                saving -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                nothing -> Text("Continue")
                else -> Text("Add me")
            }
        }
        if (!nothing) {
            TextButton(onDone, Modifier.fillMaxWidth(), enabled = !saving) {
                Text("Skip for now", color = DashboardColors.Slate)
            }
        }
    }
}

// welcome step, showing the household name on the dashboard nameplate
@Composable
private fun WelcomeStep(householdName: String, onNext: () -> Unit) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Welcome to", fontSize = 15.sp, color = DashboardColors.Muted)
        // the same plaque as the top of the dashboard, without the menu button
        HavenNameplate(
            title = householdName.ifBlank { "Haven" },
            scrollState = rememberScrollState(),
            onMenu = null
        )
        Text(
            "Let's set things up for you.",
            fontSize = 15.sp,
            color = DashboardColors.Muted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onNext,
            Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AdaptiveColors.button,
                contentColor = AdaptiveColors.buttonText
            )
        ) { Text("Get started") }
    }
}

@Composable
private fun PickRow(title: String, subtitle: String, share: Long, checked: Boolean, onToggle: () -> Unit) {
    DashCard(onClick = onToggle) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked, { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = DashboardColors.Slate)
            )
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, color = DashboardColors.Ink)
                Text(subtitle, fontSize = 12.sp, color = DashboardColors.Muted)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(share.money(), fontWeight = FontWeight.SemiBold, color = DashboardColors.Ink)
                Text("your share", fontSize = 11.sp, color = DashboardColors.Muted)
            }
        }
    }
}
