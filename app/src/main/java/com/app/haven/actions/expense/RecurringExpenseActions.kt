package com.app.haven.actions.expense

import com.app.haven.data.model.expense.RecurringExpense as RecurringExpenseDoc
import com.app.haven.data.model.expense.toData
import com.app.haven.data.model.expense.toDomain
import com.app.haven.domain.chore.todayEpochDay
import com.app.haven.domain.expense.DomainRecurringExpense
import com.app.haven.domain.expense.Expense
import com.app.haven.domain.expense.ExpenseRepeat
import com.app.haven.domain.expense.advancedBy
import com.app.haven.domain.expense.dueOccurrences
import com.app.haven.domain.expense.validateShares
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

interface RecurringExpenseActions {
    fun observeRecurring(householdId: String): Flow<List<DomainRecurringExpense>>
    suspend fun addRecurring(householdId: String, r: DomainRecurringExpense, today: Long = todayEpochDay()): Result<String>
    suspend fun stopRecurring(householdId: String, rid: String): Result<Unit>
    suspend fun catchUp(householdId: String, today: Long = todayEpochDay())
    suspend fun skipNext(householdId: String, rid: String) : Result<Unit>
}

class RecurringExpenseRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : RecurringExpenseActions {

    private fun household(id: String) = db.collection("households").document(id)
    private fun recurring(id: String) = household(id).collection("recurringExpenses")
    private fun expenses(id: String) = household(id).collection("expenses")

    override fun observeRecurring(householdId: String): Flow<List<DomainRecurringExpense>> = callbackFlow {
        val registration = recurring(householdId)
            .whereEqualTo("active", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.toObjects(RecurringExpenseDoc::class.java)?.map { it.toDomain() } ?: emptyList())
            }
        awaitClose { registration.remove() }
    }

    override suspend fun addRecurring(householdId: String, r: DomainRecurringExpense, today: Long): Result<String> =
        runCatching {
            require(r.description.isNotBlank()) { "Enter a description" }
            require(r.repeat != ExpenseRepeat.ONCE) { "Pick how often it repeats" }
            require(r.endEpochDay <= 0L || r.endEpochDay >= r.startEpochDay) { "The end date can't be before the start date" }
            validateShares(r.amountCents, r.shares)?.let { throw IllegalArgumentException(it) }

            val ref = recurring(householdId).document()
            val template = r.copy(id = ref.id, occurrence = 0, dueEpochDay = r.startEpochDay, active = true)
            val due = dueOccurrences(template, today)

            val batch = db.batch()
            due.forEach { (n, day) -> batch.set(expenses(householdId).document("${ref.id}_$n"), occurrenceDoc(template, day)) }
            batch.set(ref, template.advancedBy(due.size).toData())
            batch.commit()
            ref.id
        }

    override suspend fun stopRecurring(householdId: String, rid: String): Result<Unit> = runCatching {
        recurring(householdId).document(rid).update("active", false)
        Unit
    }

    override suspend fun catchUp(householdId: String, today: Long) {
        val docs = runCatching { recurring(householdId).whereEqualTo("active", true).get().await() }.getOrNull() ?: return
        for (doc in docs.documents) {
            runCatching {
                db.runTransaction { tx ->
                    val r = tx.get(doc.reference).toObject(RecurringExpenseDoc::class.java)?.toDomain()
                        ?: return@runTransaction null
                    val due = dueOccurrences(r, today)
                    if (due.isEmpty()) return@runTransaction null
                    due.forEach { (n, day) -> tx.set(expenses(householdId).document("${r.id}_$n"), occurrenceDoc(r, day)) }
                    val next = r.advancedBy(due.size)
                    tx.update(doc.reference, mapOf(
                        "occurrence" to next.occurrence,
                        "dueEpochDay" to next.dueEpochDay,
                        "active" to next.active
                    ))
                    null
                }.await()
            }
        }
    }

    override suspend fun skipNext(householdId: String, rid: String): Result<Unit> = runCatching {
        val ref = recurring(householdId).document(rid)
        db.runTransaction { tx ->
            val r = tx.get(ref).toObject(RecurringExpenseDoc::class.java)?.toDomain()
                ?: throw IllegalStateException("This recurring expense no longer exists")
            check(r.active) { "This expense has already stopped repeating" }
            val next = r.advancedBy(1)
            tx.update(ref, mapOf("occurrence" to next.occurrence, "dueEpochDay" to next.dueEpochDay, "active" to next.active))
        }.await()
        Unit
    }

    private fun occurrenceDoc(r: DomainRecurringExpense, day: Long) = Expense(
        description = r.description,
        amountCents = r.amountCents,
        category = r.category,
        paidByUid = r.paidByUid,
        paidByName = r.paidByName,
        shares = r.shares,
        dateEpochDay = day,
        recurringId = r.id
    ).toData()
}
