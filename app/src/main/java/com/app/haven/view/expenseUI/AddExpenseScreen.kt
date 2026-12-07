package com.app.haven.view.expenseUI

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.domain.InputLimits
import com.app.haven.domain.chore.formatFullEpochDay
import com.app.haven.domain.expense.ExpenseCategory
import com.app.haven.domain.expense.ExpenseRepeat
import com.app.haven.ui.theme.AdaptiveColors
import com.app.haven.ui.theme.HavenBlue
import com.app.haven.ui.theme.HavenBlueContainer
import com.app.haven.ui.theme.LocalHavenDark
import com.app.haven.view.choreUI.ChoiceCard
import com.app.haven.view.choreUI.rememberTodayEpochDay
import com.app.haven.view.common.LimitedTextField
import com.app.haven.view.common.PageHeader
import com.app.haven.viewmodel.expense.AddExpenseViewModel
import com.app.haven.viewmodel.expense.ExpensePrefill
import com.app.haven.viewmodel.expense.SaveStatus
import com.app.haven.viewmodel.expense.SplitMode

// Add/edit expense form, styled like the add chore form
// Every field calls the matching AddExpenseViewModel event
// Pass expenseId to edit an existing expense, leave it null to add a new one
@Composable
fun AddExpenseScreen(
    householdId: String,
    myUid: String,
    onDone: () -> Unit,
    expenseId: String? = null,
    //add mode only: start with these values (e.g. groceries total) instead of the saved draft
    prefill: ExpensePrefill? = null,
    vm: AddExpenseViewModel = viewModel(factory = AddExpenseViewModel.factory(householdId, myUid, expenseId, prefill))
) {
    val s by vm.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(s.saveStatus) {
        if (s.saveStatus == SaveStatus.SAVED) { vm.onSavedHandled(); onDone() }
    }

    if (s.loadingExpense) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    // blue version of the add chore colours, so cards, checkboxes and date pickers match the Ledger
    MaterialTheme(
        colorScheme = if (LocalHavenDark.current) MaterialTheme.colorScheme.copy(
            primary = Color(0xFFA9C8F0),
            onPrimary = Color(0xFF0F2440),
            primaryContainer = Color(0xFF243D60),
            onPrimaryContainer = Color(0xFFDCE7F5),
            secondaryContainer = Color(0xFF243D60),
            onSecondaryContainer = Color(0xFFDCE7F5)
        ) else MaterialTheme.colorScheme.copy(
            primary = Color(0xFF2F5A8A),
            onPrimary = Color.White,
            primaryContainer = HavenBlueContainer,
            onPrimaryContainer = HavenBlue,
            secondaryContainer = HavenBlueContainer,
            onSecondaryContainer = HavenBlue,
            surface = Color.White,
            surfaceVariant = HavenBlueContainer,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color.White,
            onSurface = HavenBlue,
            onSurfaceVariant = Color(0xFF536F8B),
            outline = Color(0xFF9DB2C8),
            outlineVariant = Color(0xFFD6E2EF)
        )
    ) {
        ExpenseForm(vm, myUid, onDone)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseForm(vm: AddExpenseViewModel, myUid: String, onDone: () -> Unit) {
    val s by vm.uiState.collectAsStateWithLifecycle()
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var showEndPicker by rememberSaveable { mutableStateOf(false) }
    val today = rememberTodayEpochDay()
    val repeating = !s.isEditing && s.repeat != ExpenseRepeat.ONCE

    //choosing a date for the expense
    if (showPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = s.dateEpochDay * 86_400_000L,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val day = utcTimeMillis / 86_400_000L
                    return if (repeating) day >= today - 31 else day <= today
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton({
                    pickerState.selectedDateMillis?.let { vm.onDateChanged(it / 86_400_000L) }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton({ showPicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
    }

    if (showEndPicker) {
        val endPickerState = rememberDatePickerState(
            initialSelectedDateMillis = (if (s.endEpochDay > 0L) s.endEpochDay else s.dateEpochDay) * 86_400_000L,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis / 86_400_000L >= s.dateEpochDay
            }
        )
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton({
                    endPickerState.selectedDateMillis?.let { vm.onEndDateChanged(it / 86_400_000L) }
                    showEndPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton({ showEndPicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = endPickerState) }
    }

    // keep Save reachable while the form scrolls or the keyboard is open
    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // back; in add mode the unsaved draft is kept for next time
                Box(Modifier.weight(1f)) {
                    PageHeader(if (s.isEditing) "EDIT EXPENSE" else "ADD EXPENSE", onBack = onDone)
                }
                // add mode only: empty the form and delete the draft
                if (!s.isEditing) TextButton(vm::onClearClicked) { Text("Clear") }
            }
            if (s.restoredDraft) {
                Text("Restored your unsaved draft", style = MaterialTheme.typography.bodySmall)
            }

            FormSection("Expense Details") {
                LimitedTextField(
                    value = s.description,
                    onValueChange = vm::onDescriptionChanged,
                    maxLength = InputLimits.EXPENSE_DESC,
                    label = "Description",
                    error = s.descriptionError,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                LimitedTextField(
                    value = s.amountText,
                    onValueChange = vm::onAmountChanged,
                    maxLength = InputLimits.AMOUNT,
                    label = "Amount ($)",
                    showCounter = false,
                    error = s.amountError,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                FieldLabel("Category")
                ExpenseCategoryPicker(s.category, vm::onCategorySelected)
            }

            FormSection("Paid By") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    s.members.forEach { m ->
                        // "(you)" on your own card, so it's clear who paid
                        ChoiceCard(
                            if (m.uid == myUid) "${m.name} (you)" else m.name,
                            s.paidByUid == m.uid,
                            { vm.onPaidByChanged(m.uid) },
                            Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            FormSection("When") {
                FieldLabel(if (repeating) "Start date" else "Date")
                CardRow {
                    ChoiceCard("Today", s.dateEpochDay == today, { vm.onDateChanged(today) }, Modifier.weight(1f).fillMaxHeight())
                    ChoiceCard("Yesterday", s.dateEpochDay == today - 1, { vm.onDateChanged(today - 1) }, Modifier.weight(1f).fillMaxHeight())
                    ChoiceCard(
                        "Choose date",
                        s.dateEpochDay != today && s.dateEpochDay != today - 1,
                        { showPicker = true },
                        Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Text(
                    formatFullEpochDay(s.dateEpochDay),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!s.isEditing) {
                FormSection("Repeat") {
                    ExpenseRepeat.entries.chunked(2).forEach { rowItems ->
                        CardRow {
                            rowItems.forEach { r ->
                                ChoiceCard(
                                    r.label,
                                    s.repeat == r,
                                    {
                                        vm.onRepeatChanged(r)
                                        if (r == ExpenseRepeat.ONCE && s.dateEpochDay > today) vm.onDateChanged(today)
                                    },
                                    Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            if (repeating) {
                FormSection("When Should This Stop Repeating?") {
                    CardRow {
                        ChoiceCard("No end date", s.endEpochDay == 0L, { vm.onEndDateChanged(0L) }, Modifier.weight(1f).fillMaxHeight())
                        ChoiceCard("Choose an end date", s.endEpochDay > 0L, { showEndPicker = true }, Modifier.weight(1f).fillMaxHeight())
                    }
                    if (s.endEpochDay > 0L) {
                        Text(
                            formatFullEpochDay(s.endEpochDay),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (s.endEpochDay < s.dateEpochDay) {
                            Text(
                                "The end date can't be before the start date",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            FormSection("Split") {
                CardRow {
                    ChoiceCard(
                        "Even", s.splitMode == SplitMode.EVEN, { vm.onSplitModeChanged(SplitMode.EVEN) },
                        Modifier.weight(1f).fillMaxHeight(),
                        supporting = "Same share for everyone"
                    )
                    ChoiceCard(
                        "Custom", s.splitMode == SplitMode.CUSTOM, { vm.onSplitModeChanged(SplitMode.CUSTOM) },
                        Modifier.weight(1f).fillMaxHeight(),
                        supporting = "Enter each amount"
                    )
                }
                s.members.forEach { m ->
                    if (s.splitMode == SplitMode.EVEN) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(m.uid in s.includedUids, { vm.onMemberToggled(m.uid) })
                            Text(m.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            s.evenShares[m.uid]?.let { Text(it.money(), style = MaterialTheme.typography.bodyLarge) }
                        }
                    } else {
                        LimitedTextField(
                            value = s.customAmountTexts[m.uid] ?: "",
                            onValueChange = { vm.onCustomAmountChanged(m.uid, it) },
                            maxLength = InputLimits.AMOUNT,
                            label = m.name,
                            showCounter = false,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                s.remainingCents?.let {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Left to assign: ${it.money()}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                s.splitError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // edit mode: someone in this expense left the household, so it can't be saved
                s.lockedMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                s.saveError?.takeIf { it != s.lockedMessage }?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = vm::onSaveClicked,
                    enabled = s.saveStatus != SaveStatus.SAVING && s.lockedMessage == null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdaptiveColors.button,
                        contentColor = AdaptiveColors.buttonText
                    ),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text(
                        when {
                            s.saveStatus == SaveStatus.SAVING -> "Saving…"
                            s.isEditing -> "Save changes"
                            else -> "Save expense"
                        }
                    )
                }
            }
        }
    }
}

private val ExpenseCategory.icon: ImageVector
    get() = when (this) {
        ExpenseCategory.RENT -> Icons.Default.Home
        ExpenseCategory.UTILITIES -> Icons.Default.Bolt
        ExpenseCategory.GROCERIES -> Icons.Default.ShoppingCart
        ExpenseCategory.OTHER -> Icons.Default.MoreHoriz
    }

private val ExpenseCategory.label: String
    get() = name.lowercase().replaceFirstChar { it.uppercase() }

// same icon cards as the chore category picker
@Composable
private fun ExpenseCategoryPicker(selected: ExpenseCategory?, onSelect: (ExpenseCategory) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ExpenseCategory.entries.forEach { c ->
            val isSelected = c == selected
            Surface(
                modifier = Modifier.weight(1f)
                    .selectable(selected = isSelected, onClick = { onSelect(c) }, role = Role.RadioButton),
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) scheme.primaryContainer else scheme.surfaceContainerLowest,
                contentColor = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) scheme.primary else scheme.outlineVariant
                )
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(c.icon, contentDescription = null)
                    Text(c.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun FormSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = AdaptiveColors.card,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.5.sp,
                color = AdaptiveColors.ink
            )
            content()
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun CardRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}
