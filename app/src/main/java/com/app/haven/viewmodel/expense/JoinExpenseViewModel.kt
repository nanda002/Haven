package com.app.haven.viewmodel.expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.app.haven.actions.expense.ExpenseActions
import com.app.haven.actions.expense.RecurringExpenseActions
import com.app.haven.actions.friendlyMessage
import com.app.haven.appContainer
import com.app.haven.domain.chore.todayEpochDay
import com.app.haven.domain.expense.DomainRecurringExpense
import com.app.haven.domain.expense.Expense
import com.app.haven.domain.expense.joinableThisMonth
import com.app.haven.domain.expense.sharesWith
import com.app.haven.domain.expense.splitExpenseLogic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
class JoinExpensesViewModel(
    private val expenseActions: ExpenseActions,
    recurringActions: RecurringExpenseActions,
    activeMemberUids: Flow<Set<String>>,
    private val householdId: String,
    private val myUid: String
) : ViewModel() {

    //get expenses from the current month
    val expenses: StateFlow<List<Expense>?> =
        combine(expenseActions.getExpenses(householdId), activeMemberUids) { list, active ->
            joinableThisMonth(list, myUid, active, todayEpochDay())
                .sortedByDescending { it.dateEpochDay }
        }
            .map<List<Expense>, List<Expense>?> { it }
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    //get the expenses set as recurring
    val recurring: StateFlow<List<DomainRecurringExpense>?> =
        recurringActions.observeRecurring(householdId)
            .map<List<DomainRecurringExpense>, List<DomainRecurringExpense>?> { list ->
                list.filter { r ->
                    myUid !in r.shares && r.shares.isNotEmpty() &&
                            r.shares == splitExpenseLogic(r.amountCents, r.shares.keys.toList())
                }.sortedBy { it.dueEpochDay }
            }
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _selectedExpenses = MutableStateFlow<Set<String>>(emptySet())
    val selectedExpenses: StateFlow<Set<String>> = _selectedExpenses.asStateFlow()

    private val _selectedRecurring = MutableStateFlow<Set<String>>(emptySet())
    val selectedRecurring: StateFlow<Set<String>> = _selectedRecurring.asStateFlow()

    val thisMonthTotalCents: StateFlow<Long> =
        combine(expenses, _selectedExpenses) { list, picked ->
            list.orEmpty().filter { it.id in picked }.sumOf { myShare(it.amountCents, it.shares) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun myShare(amountCents: Long, shares: Map<String, Long>): Long =
        sharesWith(amountCents, shares, myUid)[myUid] ?: 0L

    fun onToggleExpense(id: String) = _selectedExpenses.update { if (id in it) it - id else it + id }

    fun onToggleRecurring(id: String) = _selectedRecurring.update { if (id in it) it - id else it + id }

    fun onConfirm(onDone: () -> Unit) {
        val expenseIds = _selectedExpenses.value.toList()
        val recurringIds = _selectedRecurring.value.toList()
        if (expenseIds.isEmpty() && recurringIds.isEmpty()) { onDone(); return }
        viewModelScope.launch {
            _saving.value = true
            _error.value = null
            expenseActions.joinExpenses(householdId, myUid, expenseIds, recurringIds)
                .onSuccess { onDone() }
                .onFailure { _error.value = it.friendlyMessage() }
            _saving.value = false
        }
    }

    fun onErrorShown() { _error.value = null }

    companion object {
        fun factory(householdId: String, myUid: String) = viewModelFactory {
            initializer {
                val c = appContainer()
                JoinExpensesViewModel(
                    c.expenseRepository,
                    c.recurringExpenseActions,
                    c.householdActions.observeMembers(householdId).map { list -> list.map { it.uid }.toSet() },
                    householdId,
                    myUid
                )
            }
        }
    }
}