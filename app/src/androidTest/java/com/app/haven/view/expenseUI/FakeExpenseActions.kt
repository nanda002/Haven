package com.app.haven.view.expenseUI

import com.app.haven.actions.expense.ExpenseActions
import com.app.haven.actions.expense.RecurringExpenseActions
import com.app.haven.domain.expense.DomainRecurringExpense
import com.app.haven.domain.expense.Expense
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakeExpenseActions(private val expenses: List<Expense> = emptyList()) : ExpenseActions {
    var joinedExpenseIds: List<String>? = null
    var joinedRecurringIds: List<String>? = null

    override fun getExpenses(householdId: String): Flow<List<Expense>> = flowOf(expenses)
    override suspend fun addExpense(householdId: String, expense: Expense) = Result.success(Unit)
    override suspend fun updateExpense(householdId: String, expense: Expense) = Result.success(Unit)
    override suspend fun deleteExpense(householdId: String, expenseId: String) = Result.success(Unit)
    override suspend fun joinExpenses(
        householdId: String,
        uid: String,
        expenseIds: List<String>,
        recurringIds: List<String>
    ): Result<Unit> {
        joinedExpenseIds = expenseIds
        joinedRecurringIds = recurringIds
        return Result.success(Unit)
    }
}

class FakeRecurringActions(
    private val items: List<DomainRecurringExpense> = emptyList(),
    private val failWith: String? = null
) : RecurringExpenseActions {
    var skipped: String? = null
    var stopped: String? = null

    override fun observeRecurring(householdId: String): Flow<List<DomainRecurringExpense>> = flowOf(items)
    override suspend fun addRecurring(householdId: String, r: DomainRecurringExpense, today: Long) = Result.success("new")
    override suspend fun catchUp(householdId: String, today: Long) {}

    override suspend fun skipNext(householdId: String, rid: String): Result<Unit> {
        if (failWith != null) return Result.failure(Exception(failWith))
        skipped = rid
        return Result.success(Unit)
    }

    override suspend fun stopRecurring(householdId: String, rid: String): Result<Unit> {
        if (failWith != null) return Result.failure(Exception(failWith))
        stopped = rid
        return Result.success(Unit)
    }
}
