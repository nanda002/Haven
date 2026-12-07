package com.app.haven.view.expenseUI

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.app.haven.domain.chore.formatEpochDay
import com.app.haven.domain.chore.todayEpochDay
import com.app.haven.domain.expense.DomainRecurringExpense
import com.app.haven.domain.expense.ExpenseCategory
import com.app.haven.domain.expense.ExpenseRepeat
import com.app.haven.viewmodel.expense.RecurringExpenseViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RecurringExpenseScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val today = todayEpochDay()

    private val gas = DomainRecurringExpense(
        id = "r1",
        description = "Gas",
        amountCents = 4000,
        category = ExpenseCategory.UTILITIES,
        paidByUid = "me",
        paidByName = "Me",
        shares = mapOf("me" to 2000L, "b" to 2000L),
        startEpochDay = today + 2,
        repeat = ExpenseRepeat.WEEKLY
    )

    private fun show(actions: FakeRecurringActions, onBack: () -> Unit = {}) {
        val vm = RecurringExpenseViewModel(actions, "h1", "me")
        rule.setContent {
            MaterialTheme {
                RecurringExpenseScreen(householdId = "h1", myUid = "me", onBack = onBack, vm = vm)
            }
        }
    }

    @Test
    fun noRecurring_showsEmptyMessage() {
        show(FakeRecurringActions())

        rule.onNodeWithText("No recurring expenses. Choose a repeat option when adding an expense.").assertIsDisplayed()
    }

    @Test
    fun card_showsDetails() {
        show(FakeRecurringActions(listOf(gas)))

        rule.onNodeWithText("Gas").assertIsDisplayed()
        rule.onNodeWithText("$40.00").assertIsDisplayed()
        rule.onNodeWithText("Weekly · next ${formatEpochDay(today + 2)}").assertIsDisplayed()
        rule.onNodeWithText("No end date").assertIsDisplayed()
        rule.onNodeWithText("Paid by you · split between 2").assertIsDisplayed()
    }

    @Test
    fun skipNext_confirmSkipsThatExpense() {
        val actions = FakeRecurringActions(listOf(gas))
        show(actions)

        rule.onNodeWithText("Skip next").performClick()
        rule.onNodeWithText("Skip the ${formatEpochDay(today + 2)} payment?").assertIsDisplayed()
        rule.onNodeWithText("Skip").performClick()
        rule.waitForIdle()

        assertEquals("r1", actions.skipped)
    }

    @Test
    fun stopRepeating_confirmStopsThatExpense() {
        val actions = FakeRecurringActions(listOf(gas))
        show(actions)

        rule.onNodeWithText("Stop repeating").performClick()
        rule.onNodeWithText("Stop repeating Gas?").assertIsDisplayed()
        rule.onNodeWithText("Stop").performClick()
        rule.waitForIdle()

        assertEquals("r1", actions.stopped)
    }

    @Test
    fun cancel_closesDialogWithoutChanges() {
        val actions = FakeRecurringActions(listOf(gas))
        show(actions)

        rule.onNodeWithText("Stop repeating").performClick()
        rule.onNodeWithText("Cancel").performClick()

        rule.onNodeWithText("Stop repeating Gas?").assertDoesNotExist()
        assertNull(actions.stopped)
    }

    @Test
    fun failedSkip_showsErrorInSnackbar() {
        show(FakeRecurringActions(listOf(gas), failWith = "No connection"))

        rule.onNodeWithText("Skip next").performClick()
        rule.onNodeWithText("Skip").performClick()

        rule.waitUntil(5_000) { rule.onAllNodesWithText("No connection").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("No connection").assertIsDisplayed()
    }

    @Test
    fun backArrow_callsOnBack() {
        var back = false
        show(FakeRecurringActions(), onBack = { back = true })

        rule.onNodeWithContentDescription("Back").performClick()

        assertTrue(back)
    }
}
