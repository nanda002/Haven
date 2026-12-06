package com.app.haven.domain.expense

import com.app.haven.domain.chore.epochDayOfMillis
import java.util.Calendar
import java.util.TimeZone
import kotlin.compareTo

//getting the user's monthly shares - total + per category
fun currMonthShareStats(
    expenses: List<Expense>,
    userUid: String,
    now: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault()
) : Map<ExpenseCategory, Long> {

    //get expenses for the current month
    val monthExpenses = expenses.filter { expense ->
        val day = expense.dateEpochDay.takeIf { it > 0L }
            ?: expense.createdAtMillis?.let { epochDayOfMillis(it) }
        day != null && isSameMonthDay(day, now, timeZone)
    }

    //for each expense, filter by the user uid, and get the share amount for that user per category
    val total = monthExpenses.map{ it.category to (it.shares[userUid] ?: 0L)}

    //connect to each category and sum the amounts of each expense per category
    return ExpenseCategory.entries.associateWith { category ->
        total.filter { it.first == category }.sumOf { it.second }
    }
}

fun isSameMonthDay(epochDay: Long, now: Long, timeZone: TimeZone = TimeZone.getDefault()): Boolean {
    val a = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = epochDay * 86_400_000L }
    val b = Calendar.getInstance(timeZone).apply { timeInMillis = now }
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.MONTH) == b.get(Calendar.MONTH)
}


