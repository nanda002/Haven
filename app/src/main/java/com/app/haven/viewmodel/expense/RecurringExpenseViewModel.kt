package com.app.haven.viewmodel.expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.app.haven.actions.expense.RecurringExpenseActions
import com.app.haven.actions.friendlyMessage
import com.app.haven.appContainer
import com.app.haven.domain.expense.DomainRecurringExpense
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.app.haven.domain.expense.involves
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RecurringExpenseViewModel(
    private val recurring: RecurringExpenseActions,
    private val householdId: String,
    private val myUid: String
) : ViewModel() {

    val items: StateFlow<List<DomainRecurringExpense>?> = recurring.observeRecurring(householdId)
        .map<List<DomainRecurringExpense>, List<DomainRecurringExpense>?> { list ->
            list.filter { it.involves(myUid) }.sortedBy { it.dueEpochDay }
        }
        .catch { e ->
            _error.value = (e as? Exception)?.friendlyMessage() ?: "Couldn't load recurring expenses"
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun onSkip(rid: String) {
        viewModelScope.launch {
            recurring.skipNext(householdId, rid)
                .onFailure { _error.value = (it as? Exception)?.friendlyMessage() ?: "Couldn't skip" }
        }
    }

    fun onStop(rid: String) {
        viewModelScope.launch {
            recurring.stopRecurring(householdId, rid)
                .onFailure { _error.value = (it as? Exception)?.friendlyMessage() ?: "Couldn't stop" }
        }
    }

    fun onErrorShown() { _error.value = null }

    companion object {
        fun factory(householdId: String, myUid: String) = viewModelFactory {
            initializer {
                RecurringExpenseViewModel(appContainer().recurringExpenseActions, householdId, myUid)
            }
        }
    }
}