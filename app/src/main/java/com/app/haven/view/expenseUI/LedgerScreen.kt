package com.app.haven.view.expenseUI

import com.app.haven.ui.theme.AdaptiveColors

import com.app.haven.ui.theme.FrostedGlassBackground

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.app.haven.viewmodel.home.HomeBalanceState
import com.app.haven.view.homeUI.HomeBalanceCard
import com.app.haven.ui.theme.OffWhite
import com.app.haven.ui.theme.HavenPageTitleStyle
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import com.app.haven.ui.theme.HavenBlue
import com.app.haven.ui.theme.PowderBlue
import com.app.haven.ui.theme.DashboardColors
import com.app.haven.ui.theme.Hairline
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.domain.chore.epochDayOfMillis
import com.app.haven.domain.chore.formatEpochDay
import com.app.haven.domain.chore.todayEpochDay
import com.app.haven.domain.expense.Expense
import com.app.haven.domain.expense.ExpenseCategory
import com.app.haven.viewmodel.expense.LedgerUiState
import com.app.haven.viewmodel.expense.LedgerViewModel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

// Basic ledger: balance summary, category filter and the list of expenses
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LedgerScreen(
    householdId: String,
    myUid: String,
    onAddExpense: () -> Unit,
    onEditExpense: (expenseId: String) -> Unit,
    onOpenBalances: () -> Unit,
    onOpenRecurring: () -> Unit,
    vm: LedgerViewModel = viewModel(factory = LedgerViewModel.factory(householdId, myUid))
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val deleteError by vm.deleteError.collectAsStateWithLifecycle()
    val recurring by vm.recurring.collectAsStateWithLifecycle()

    //when the ledger screen comes into view, catch up on the recurring expenses
    LifecycleResumeEffect(Unit) {
        vm.catchUpRecurring()
        onPauseOrDispose { }
    }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var pendingDelete by remember { mutableStateOf<Expense?>(null) }   // expense waiting for confirmation

    //only occurs once when a composable appears, in this case the deleteError
    LaunchedEffect(deleteError) {
        deleteError?.let { snackbar.showSnackbar(it); vm.onDeleteErrorShown() }
    }

    pendingDelete?.let { e ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete expense?") },
            text = { Text("\"${e.description.capitalized()}\" (${e.amountCents.money()}) will be removed for everyone in the household.") },
            confirmButton = {
                TextButton({ vm.onDelete(e.id); pendingDelete = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton({ pendingDelete = null }) { Text("Cancel") } }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),   // outer MainScaffold already handles insets
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            // white with a black + so it pops off the blue background
            FloatingActionButton(onAddExpense, containerColor = AdaptiveColors.button, contentColor = AdaptiveColors.buttonText) {
                Icon(Icons.Default.Add, contentDescription = "Add expense")
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val s = state) {
                LedgerUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                LedgerUiState.Empty -> Text("No expenses yet", Modifier.align(Alignment.Center))
                is LedgerUiState.Error -> Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(s.message, color = MaterialTheme.colorScheme.error)
                    Button(vm::onRetry) { Text("Retry") }
                }
                //using lazy column for displaying list
                is LedgerUiState.Success -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)   // a bit of space above the balance card
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AdaptiveColors.ledger)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "LEDGER",
                                style = HavenPageTitleStyle,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )

                            HomeBalanceCard(
                                state = HomeBalanceState.Success(s.balance),
                                showGradient = false,
                                onClick = onOpenBalances
                            )

                            TextButton(
                                onClick = onOpenBalances,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text(
                                    "View balances and settle up ›",
                                    color = AdaptiveColors.ink
                                )
                            }

                            if (recurring.isNotEmpty()) {
                                val next = recurring.first()

                                Card(
                                    onClick = onOpenRecurring,
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        contentColor = AdaptiveColors.ink
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 18.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Repeat,
                                            contentDescription = null
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "Recurring (${recurring.size})",
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                "Next: ${next.description.capitalized()}, ${next.amountCents.money()} · ${formatEpochDay(next.dueEpochDay)}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Text("›")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CategoryChip("All", s.selectedCategory == null) { vm.onCategorySelected(null) }
                            ExpenseCategory.entries.forEach { c ->
                                CategoryChip(c.name, s.selectedCategory == c) { vm.onCategorySelected(c) }
                            }
                        }
                    }
                    // total of what's shown, with the "My expenses" filter on the right
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total: ${s.categoryTotalCents.money()}", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.weight(1f))
                            FilterChip(
                                selected = s.onlyMine,
                                onClick = { vm.onOnlyMineChanged(!s.onlyMine) },
                                label = { Text("My expenses") },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = AdaptiveColors.card,
                                    selectedContainerColor = AdaptiveColors.ledger,
                                    labelColor = AdaptiveColors.ink,
                                    selectedLabelColor = AdaptiveColors.ink
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = s.onlyMine,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    selectedBorderColor = AdaptiveColors.ledger
                                )
                            )
                        }
                    }
                    val months = s.rows.groupBy { (it.expense.displayDay() ?: todayEpochDay()).monthKey() }
                    months.forEach { (monthKey, monthRows) ->
                        stickyHeader(key = "month_$monthKey") {
                            Box(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    (monthRows.first().expense.displayDay()
                                        ?: todayEpochDay()).monthLabel(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(AdaptiveColors.ledger, RoundedCornerShape(50))
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                        items(monthRows, key = { it.expense.id }) { row ->
                            // each expense in its own raised box; tap it to edit
                            // (locked ones, involving someone who left, just explain why they can't be changed)
                            ElevatedCard(
                                onClick = {
                                    if (row.locked) scope.launch { snackbar.showSnackbar(LedgerViewModel.LOCKED_MESSAGE) }
                                    else onEditExpense(row.expense.id)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest, contentColor = MaterialTheme.colorScheme.onSurface)
                            ) {
                                ListItem(
                                    // transparent so the card's white and shadow show through; dark text
                                    colors = ListItemDefaults.colors(
                                        containerColor = Color.Transparent,
                                        headlineColor = MaterialTheme.colorScheme.onSurface,
                                        supportingColor = MaterialTheme.colorScheme.onSurface,
                                        trailingIconColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    leadingContent = {
                                        Box(
                                            Modifier
                                                .width(4.dp)
                                                .height(56.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(
                                                    when (row.expense.category.name) {
                                                        "RENT" -> DashboardColors.CategoryRent
                                                        "UTILITIES" -> DashboardColors.CategoryUtilities
                                                        "GROCERIES" -> DashboardColors.CategoryGroceries
                                                        else -> DashboardColors.CategoryOther
                                                    }
                                                )
                                        )
                                    },
                                    headlineContent = { Text(row.expense.description.capitalized(), fontWeight = FontWeight.SemiBold) },
                                    supportingContent = {
                                        // payer and the user's share on separate lines
                                        Column {
                                            // "you" instead of your own name, so it's clear who paid
                                            Text("Paid by ${if (row.expense.paidByUid == myUid) "you" else row.expense.paidByName}")
                                            Text("Your share ${row.userShare.money()}")
                                        }
                                    },
                                    trailingContent = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(row.expense.amountCents.money())
                                            Spacer(Modifier.width(8.dp))
                                            //for showing the data when the expense was created
                                            Text(
                                                row.expense.displayDay()?.shortEpochDay() ?: "Pending",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (row.locked) {
                                                //locked: no delete, just a lock (same size as the button so rows line up)
                                                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Default.Lock, contentDescription = "Locked expense", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            } else {
                                                //for deleting an expense
                                                IconButton({ pendingDelete = row.expense }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete expense", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// category filter chip: the selected one gets a thick border instead of a different background
@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = AdaptiveColors.card,
            selectedContainerColor = AdaptiveColors.button,
            labelColor = AdaptiveColors.ink,
            selectedLabelColor = AdaptiveColors.buttonText
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = AdaptiveColors.button,
            borderWidth = 1.dp,
            selectedBorderWidth = 1.dp
        )
    )
}

// "shower curtains" -> "Shower curtains" (display only; the saved text isn't changed)
private fun String.capitalized(): String = replaceFirstChar { it.uppercase() }

// cents -> "$12.50" (negatives show as "-$1.50")
fun Long.money(): String {
    val a = abs(this)
    return (if (this < 0) "-$" else "$") + String.format(Locale.US, "%d.%02d", a / 100, a % 100)
}

fun Long.shortDate(): String {
    val date = java.util.Date(this)
    val thisYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    val year = java.util.Calendar.getInstance().apply { time = date }.get(java.util.Calendar.YEAR)
    //if expense was created this year, we only show the month and date, else we show all three
    //including the year
    val pattern = if (year == thisYear) "MMM d" else "MMM d, yyyy"
    return java.text.SimpleDateFormat(pattern, Locale.getDefault()).format(date)
}

private fun Expense.displayDay(): Long? =
    dateEpochDay.takeIf { it > 0L } ?: createdAtMillis?.let { epochDayOfMillis(it) }

private fun Long.monthKey(): Int {
    val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
    cal.timeInMillis = this * 86_400_000L
    return cal.get(java.util.Calendar.YEAR) * 12 + cal.get(java.util.Calendar.MONTH)
}

private fun Long.monthLabel(): String =
    java.text.SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
        .format(java.util.Date(this * 86_400_000L))

fun Long.shortEpochDay(): String {
    val utc = java.util.TimeZone.getTimeZone("UTC")
    val date = java.util.Date(this * 86_400_000L)
    val thisYear = java.util.Calendar.getInstance(utc).apply { timeInMillis = todayEpochDay() * 86_400_000L }.get(java.util.Calendar.YEAR)
    val year = java.util.Calendar.getInstance(utc).apply { time = date }.get(java.util.Calendar.YEAR)
    val pattern = if (year == thisYear) "MMM d" else "MMM d, yyyy"
    return java.text.SimpleDateFormat(pattern, Locale.getDefault()).apply { timeZone = utc }.format(date)
}

