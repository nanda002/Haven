package com.app.haven.tests.expense

import com.app.haven.domain.expense.DomainRecurringExpense
import com.app.haven.domain.expense.ExpenseCategory
import com.app.haven.domain.expense.ExpenseRepeat
import com.app.haven.domain.expense.MAX_CATCH_UP
import com.app.haven.domain.expense.advancedBy
import com.app.haven.domain.expense.dueOccurrences
import com.app.haven.domain.expense.nextOccurrenceDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecurringExpenseLogicTest {

    private fun day(y: Int, m: Int, d: Int): Long = LocalDate.of(y, m, d).toEpochDay()

    private fun recurring(
        start: Long,
        repeat: ExpenseRepeat,
        end: Long = 0L,
        occurrence: Int = 0,
        active: Boolean = true
    ) = DomainRecurringExpense(
        id = "r1",
        description = "rent",
        amountCents = 120000,
        category = ExpenseCategory.RENT,
        paidByUid = "a",
        shares = mapOf("a" to 60000L, "b" to 60000L),
        startEpochDay = start,
        repeat = repeat,
        endEpochDay = end,
        occurrence = occurrence,
        dueEpochDay = nextOccurrenceDay(start, repeat, occurrence),
        active = active
    )

    // nextOccurrenceDay

    @Test fun weeklyAddsSevenDaysEachTime() {
        val start = day(2026, 12, 1)
        assertEquals(start, nextOccurrenceDay(start, ExpenseRepeat.WEEKLY, 0))
        assertEquals(start + 7, nextOccurrenceDay(start, ExpenseRepeat.WEEKLY, 1))
        assertEquals(start + 21, nextOccurrenceDay(start, ExpenseRepeat.WEEKLY, 3))
    }

    @Test fun everyTwoWeeksAddsFourteenDaysEachTime() {
        val start = day(2026, 12, 1)
        assertEquals(start + 14, nextOccurrenceDay(start, ExpenseRepeat.EVERY_2_WEEKS, 1))
        assertEquals(start + 28, nextOccurrenceDay(start, ExpenseRepeat.EVERY_2_WEEKS, 2))
    }

    @Test fun monthlyKeepsTheSameDayOfMonth() {
        val start = day(2026, 12, 5)
        assertEquals(day(2027, 1, 5), nextOccurrenceDay(start, ExpenseRepeat.MONTHLY, 1))
        assertEquals(day(2027, 6, 5), nextOccurrenceDay(start, ExpenseRepeat.MONTHLY, 6))
    }

    @Test fun monthlyOnThe31stUsesTheLastDayOfShorterMonths() {
        val start = day(2027, 1, 31)
        assertEquals(day(2027, 2, 28), nextOccurrenceDay(start, ExpenseRepeat.MONTHLY, 1))
        assertEquals(day(2027, 4, 30), nextOccurrenceDay(start, ExpenseRepeat.MONTHLY, 3))
    }

    @Test fun monthlyGoesBackToThe31stAfterAShortMonth() {
        // each date is counted from the start, so February's 28th does not carry into March
        val start = day(2027, 1, 31)
        assertEquals(day(2027, 3, 31), nextOccurrenceDay(start, ExpenseRepeat.MONTHLY, 2))
    }

    @Test fun monthlyHandlesLeapYears() {
        val start = day(2028, 1, 31)
        assertEquals(day(2028, 2, 29), nextOccurrenceDay(start, ExpenseRepeat.MONTHLY, 1))
    }

    @Test fun onceAlwaysReturnsTheStartDay() {
        val start = day(2026, 12, 1)
        assertEquals(start, nextOccurrenceDay(start, ExpenseRepeat.ONCE, 5))
    }

    // dueOccurrences

    @Test fun nothingIsDueBeforeTheStartDay() {
        val start = day(2026, 12, 10)
        assertTrue(dueOccurrences(recurring(start, ExpenseRepeat.WEEKLY), start - 1).isEmpty())
    }

    @Test fun firstOccurrenceIsDueOnTheStartDay() {
        val start = day(2026, 12, 10)
        assertEquals(listOf(0 to start), dueOccurrences(recurring(start, ExpenseRepeat.WEEKLY), start))
    }

    @Test fun missedWeeksAreAllCaughtUp() {
        // nobody opened the app for three weeks: the start week plus three more are due
        val start = day(2026, 11, 1)
        val due = dueOccurrences(recurring(start, ExpenseRepeat.WEEKLY), start + 21)
        assertEquals(listOf(0 to start, 1 to start + 7, 2 to start + 14, 3 to start + 21), due)
    }

    @Test fun alreadyCreatedOccurrencesAreNotRepeated() {
        val start = day(2026, 11, 1)
        val due = dueOccurrences(recurring(start, ExpenseRepeat.WEEKLY, occurrence = 2), start + 21)
        assertEquals(listOf(2 to start + 14, 3 to start + 21), due)
    }

    @Test fun onceIsDueOnlyOneTime() {
        val start = day(2026, 11, 1)
        assertEquals(listOf(0 to start), dueOccurrences(recurring(start, ExpenseRepeat.ONCE), start + 100))
    }

    @Test fun endDayIsIncludedButNothingAfterIt() {
        val start = day(2026, 11, 1)
        val end = start + 14
        val due = dueOccurrences(recurring(start, ExpenseRepeat.WEEKLY, end = end), start + 60)
        assertEquals(listOf(0 to start, 1 to start + 7, 2 to end), due)
    }

    @Test fun stoppedRecurringExpenseCreatesNothing() {
        val start = day(2026, 11, 1)
        assertTrue(dueOccurrences(recurring(start, ExpenseRepeat.WEEKLY, active = false), start + 60).isEmpty())
    }

    @Test fun catchUpIsCappedSoAnOldExpenseCannotFloodTheLedger() {
        val start = day(2020, 1, 1)
        val due = dueOccurrences(recurring(start, ExpenseRepeat.WEEKLY), day(2026, 12, 1))
        assertEquals(MAX_CATCH_UP, due.size)
    }

    // advancedBy

    @Test fun advancingMovesToTheNextDueDate() {
        val start = day(2026, 11, 1)
        val next = recurring(start, ExpenseRepeat.WEEKLY).advancedBy(3)
        assertEquals(3, next.occurrence)
        assertEquals(start + 21, next.dueEpochDay)
        assertTrue(next.active)
    }

    @Test fun onceStopsAfterItIsCreated() {
        val next = recurring(day(2026, 11, 1), ExpenseRepeat.ONCE).advancedBy(1)
        assertFalse(next.active)
    }

    @Test fun recurringStopsOncePastTheEndDay() {
        val start = day(2026, 11, 1)
        val next = recurring(start, ExpenseRepeat.WEEKLY, end = start + 14).advancedBy(3)
        assertFalse(next.active)
    }

    // catch-up as a whole

    @Test fun runningCatchUpTwiceOnTheSameDayCreatesNothingTheSecondTime() {
        // what happens when two roommates open the app on the same day
        val start = day(2026, 11, 1)
        val today = start + 21
        val r = recurring(start, ExpenseRepeat.WEEKLY)
        val first = dueOccurrences(r, today)
        val afterFirst = r.advancedBy(first.size)
        assertTrue(dueOccurrences(afterFirst, today).isEmpty())
    }

    @Test fun occurrenceNumbersAreUniqueAcrossRuns() {
        // the numbers become document ids ({recurringId}_{n}), so they must never repeat
        val start = day(2026, 11, 1)
        var r = recurring(start, ExpenseRepeat.WEEKLY)
        val seen = mutableListOf<Int>()
        for (today in listOf(start, start + 10, start + 30)) {
            val due = dueOccurrences(r, today)
            seen += due.map { it.first }
            r = r.advancedBy(due.size)
        }
        assertEquals(seen.distinct(), seen)
        assertEquals((0 until seen.size).toList(), seen)
    }
}
