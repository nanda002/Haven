package com.app.haven.domain.expense

import java.util.Calendar
import java.util.TimeZone

const val MAX_CATCH_UP = 20

//n is the position of the recurring expense
fun nextOccurrenceDay(startEpochDay: Long, repeat: ExpenseRepeat, n: Int): Long = when (repeat) {
    ExpenseRepeat.ONCE -> startEpochDay
    ExpenseRepeat.WEEKLY -> startEpochDay + 7L * n
    ExpenseRepeat.EVERY_2_WEEKS -> startEpochDay + 14L * n
    ExpenseRepeat.MONTHLY -> {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = startEpochDay * 86_400_000L
        cal.add(Calendar.MONTH, n)
        cal.timeInMillis / 86_400_000L
    }
}

fun isAllowedRecurringDay(r: DomainRecurringExpense, n: Int, day: Long): Boolean =
    !(r.repeat == ExpenseRepeat.ONCE && n > 0) && (r.endEpochDay <= 0L || day <= r.endEpochDay)

//checks which expenses need to be added when the user opens the app or is on the ledger tab
fun dueOccurrences(r: DomainRecurringExpense, today: Long): List<Pair<Int, Long>> {
    if (!r.active) return emptyList()
    val due = mutableListOf<Pair<Int, Long>>()
    var n = r.occurrence
    while (due.size < MAX_CATCH_UP) {
        val day = nextOccurrenceDay(r.startEpochDay, r.repeat, n)
        if (day > today || !isAllowedRecurringDay(r, n, day)) break
        due += n to day
        n++
    }
    return due
}

fun DomainRecurringExpense.advancedBy(created: Int): DomainRecurringExpense {
    val next = occurrence + created
    val nextDay = nextOccurrenceDay(startEpochDay, repeat, next)
    return copy(
        occurrence = next,
        dueEpochDay = nextDay,
        active = isAllowedRecurringDay(this, next, nextDay)
    )
}

// a recurring expense is only shown to the person who pays it and the people splitting it
fun DomainRecurringExpense.involves(uid: String): Boolean =
    paidByUid == uid || uid in shares
