package com.app.haven.view.expenseUI

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.app.haven.domain.chore.todayEpochDay
import com.app.haven.domain.expense.DomainRecurringExpense
import com.app.haven.domain.expense.Expense
import com.app.haven.domain.expense.ExpenseCategory
import com.app.haven.domain.expense.ExpenseRepeat
import com.app.haven.viewmodel.expense.JoinExpensesViewModel
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class JoinExpensesScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val today = todayEpochDay()

    private fun expense(id: String, desc: String, amount: Long, shares: Map<String, Long>, day: Long) = Expense(
        id = id,
        description = desc,
        amountCents = amount,
        category = ExpenseCategory.UTILITIES,
        paidByUid = "a",
        paidByName = "Alex",
        shares = shares,
        dateEpochDay = day
    )

    private val internet = expense("e1", "Internet", 6000, mapOf("a" to 3000L, "b" to 3000L), today)
    private val oldCouch = expense("e2", "Old couch", 6000, mapOf("a" to 3000L, "b" to 3000L), today - 45)
    private val customSplit = expense("e3", "Groceries", 6000, mapOf("a" to 4000L, "b" to 2000L), today)

    private val gas = DomainRecurringExpense(
        id = "r1",
        description = "Gas",
        amountCents = 4000,
        category = ExpenseCategory.UTILITIES,
        paidByUid = "a",
        paidByName = "Alex",
        shares = mapOf("a" to 2000L, "b" to 2000L),
        startEpochDay = today + 3,
        repeat = ExpenseRepeat.WEEKLY
    )

    private fun show(
        expenses: FakeExpenseActions,
        recurring: FakeRecurringActions = FakeRecurringActions(),
        onDone: () -> Unit = {}
    ) {
        val vm = JoinExpensesViewModel(expenses, recurring, flowOf(setOf("a", "b")), "h1", "me")
        rule.setContent {
            MaterialTheme {
                JoinExpensesScreen(householdId = "h1", myUid = "me", onDone = onDone, showWelcome = false, vm = vm)
            }
        }
    }

    @Test
    fun showsOnlyThisMonthsEvenSplits_andUpcomingRecurring() {
        show(FakeExpenseActions(listOf(internet, oldCouch, customSplit)), FakeRecurringActions(listOf(gas)))

        rule.onNodeWithText("This month").assertIsDisplayed()
        rule.onNodeWithText("Internet").assertIsDisplayed()
        rule.onNodeWithText("Upcoming recurring").assertIsDisplayed()
        rule.onNodeWithText("Gas").assertIsDisplayed()
        rule.onNodeWithText("Old couch").assertDoesNotExist()
        rule.onNodeWithText("Groceries").assertDoesNotExist()
    }

    @Test
    fun rowsShowTheNewMembersShare() {
        show(FakeExpenseActions(listOf(internet)), FakeRecurringActions(listOf(gas)))

        rule.onNodeWithText("$20.00").assertIsDisplayed()
        rule.onNodeWithText("$13.33").assertIsDisplayed()
    }

    @Test
    fun addMe_isDisabledUntilSomethingIsPicked_andTotalAppears() {
        show(FakeExpenseActions(listOf(internet)))

        rule.onNodeWithText("Add me").assertIsNotEnabled()
        rule.onNodeWithText("Internet").performClick()
        rule.onNodeWithText("Add me").assertIsEnabled()
        rule.onNodeWithText("You'll owe $20.00 for this month").assertIsDisplayed()
    }

    @Test
    fun addMe_joinsThePickedExpensesAndRecurring_thenFinishes() {
        val expenses = FakeExpenseActions(listOf(internet))
        var done = false
        show(expenses, FakeRecurringActions(listOf(gas)), onDone = { done = true })

        rule.onNodeWithText("Internet").performClick()
        rule.onNodeWithText("Gas").performClick()
        rule.onNodeWithText("Add me").performClick()
        rule.waitForIdle()

        assertEquals(listOf("e1"), expenses.joinedExpenseIds)
        assertEquals(listOf("r1"), expenses.joinedRecurringIds)
        assertTrue(done)
    }

    @Test
    fun skipForNow_finishesWithoutJoining() {
        val expenses = FakeExpenseActions(listOf(internet))
        var done = false
        show(expenses, onDone = { done = true })

        rule.onNodeWithText("Internet").performClick()
        rule.onNodeWithText("Skip for now").performClick()

        assertNull(expenses.joinedExpenseIds)
        assertTrue(done)
    }

    @Test
    fun nothingToJoin_showsMessageAndContinue() {
        val expenses = FakeExpenseActions(listOf(oldCouch))
        var done = false
        show(expenses, onDone = { done = true })

        rule.onNodeWithText("There's nothing to join right now.").assertIsDisplayed()
        rule.onNodeWithText("Skip for now").assertDoesNotExist()
        rule.onNodeWithText("Continue").performClick()
        rule.waitForIdle()

        assertNull(expenses.joinedExpenseIds)
        assertTrue(done)
    }
}
