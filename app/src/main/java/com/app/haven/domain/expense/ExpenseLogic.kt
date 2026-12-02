package com.app.haven.domain.expense

import com.app.haven.domain.chore.epochDayOfMillis
import java.math.BigDecimal

//*the domain is for pure business logic, it does not touch upon the firebase, compose, view, view models, etc

//this is to split the expense evenly among the specified members of the household
fun splitExpenseLogic(total: Long, uids: List<String>): Map<String, Long> {
    require(total >= 0) {"No Negative Amounts allowed!"}
    val includedMembers = uids.distinct().sorted()

    if (includedMembers.isEmpty())
    {
        return emptyMap()
    }

    //first, we'll calculate the minimum that everyone has to pay, which is the base.
    val base = total / includedMembers.size

    //then we calculate the leftover with remains
    val remains = (total % includedMembers.size)

    //returning a map of user: their owed amount
    return includedMembers.mapIndexed {i, uid -> uid to base + if (i < remains) 1L else 0L}.toMap()
}

//converting the user entered amount (which is in dollars) to cents
fun parseDollarsToCents(input: String): Long? {
    val text = input.trim()
    if (!Regex("""\d+(\.\d{1,2})?""").matches(text)) return null
    return BigDecimal(text).movePointRight(2).toLong()
}

fun remainingCents(amountCents: Long, shares: Map<String, Long>): Long =
    amountCents - shares.values.sum()

fun validateShares(amountCents: Long, shares: Map<String, Long>): String? = when {
    amountCents <= 0 -> "Enter an amount greater than 0"
    shares.isEmpty() -> "Pick at least one person"
    shares.values.any { it < 0 } -> "Amounts can't be negative"
    remainingCents(amountCents, shares) != 0L -> "Amounts must add up to the total"
    else -> null
}

//an expense is locked once anyone in it (the payer or anyone in the split) has left the household:
//they left settled up, so changing or deleting it would create a debt nobody can settle.
//activeUids null or empty means the member list isn't known yet (e.g. offline), so nothing is locked
fun involvesFormerMember(expense: Expense, activeUids: Set<String>?): Boolean =
    !activeUids.isNullOrEmpty() && (expense.shares.keys + expense.paidByUid).any { it !in activeUids }

//for new members
fun isEvenSplit(e: Expense): Boolean =
    e.shares.isNotEmpty() && e.shares == splitExpenseLogic(e.amountCents, e.shares.keys.toList())

fun sharesWith(amountCents: Long, shares: Map<String, Long>, newUid: String): Map<String, Long> =
    splitExpenseLogic(amountCents, (shares.keys + newUid).toList())

fun joinableThisMonth(expenses: List<Expense>, newUid: String, activeUids: Set<String>, today: Long): List<Expense> =
    expenses.filter { e ->
        val day = e.dateEpochDay.takeIf { it > 0L } ?: e.createdAtMillis?.let { epochDayOfMillis(it) }
        day != null && sameMonth(day, today) &&
                newUid !in e.shares && isEvenSplit(e) && !involvesFormerMember(e, activeUids)
    }

private fun sameMonth(a: Long, b: Long): Boolean {
    val utc = java.util.TimeZone.getTimeZone("UTC")
    val ca = java.util.Calendar.getInstance(utc).apply { timeInMillis = a * 86_400_000L }
    val cb = java.util.Calendar.getInstance(utc).apply { timeInMillis = b * 86_400_000L }
    return ca.get(java.util.Calendar.YEAR) == cb.get(java.util.Calendar.YEAR) &&
            ca.get(java.util.Calendar.MONTH) == cb.get(java.util.Calendar.MONTH)
}


