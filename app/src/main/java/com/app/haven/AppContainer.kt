package com.app.haven

import android.content.Context
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.app.haven.actions.expense.ExpenseActions
import com.app.haven.actions.expense.ExpenseDraftActions
import com.app.haven.actions.expense.ExpenseDraftRepository
import com.app.haven.actions.expense.ExpenseRepository
import com.app.haven.actions.grocery.GroceryItemActions
import com.app.haven.actions.grocery.GroceryItemRepository
import com.app.haven.actions.household.HouseholdActions
import com.app.haven.actions.PushTokenActions
import com.app.haven.actions.PushTokenRepository
import com.app.haven.actions.expense.SettleExpenseActions
import com.app.haven.actions.expense.SettleExpenseRepository
import com.app.haven.actions.UserActions
import com.app.haven.data.local.HavenDatabase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.app.haven.actions.chores.ChoreActions
import com.app.haven.actions.chores.ChoreRepository
import com.app.haven.actions.chores.ChoreTransferActions
import com.app.haven.actions.chores.ChoreTransferRepository
import com.app.haven.actions.chores.ChoreDraftActions
import com.app.haven.actions.chores.ChoreDraftRepository
import com.app.haven.actions.expense.RecurringExpenseActions
import com.app.haven.actions.expense.RecurringExpenseRepository
import com.app.haven.data.api.FoodSuggestionActions
import com.app.haven.data.api.FoodSuggestionRepo
import com.app.haven.data.api.ProductLookupActions
import com.app.haven.data.api.ProductLookupRepository

// Manual dependency injection: the only place that knows about Room and Firebase.
// It builds the data layer once; ViewModel factories take what they need from here,
// so screens only ever ask for their ViewModel.
class AppContainer(context: Context) {

    //creating instances of each storage type
    private val localDb = HavenDatabase.get(context)
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val storage = FirebaseStorage.getInstance()

    //creating objects for each data model
    val userActions = UserActions(auth, firestore, storage)
    val householdActions = HouseholdActions(auth, firestore)

    val expenseRepository: ExpenseActions = ExpenseRepository(localDb.expenseDao(), firestore)
    val settlementRepository: SettleExpenseActions = SettleExpenseRepository(localDb.settlementDao(), firestore)
    val expenseDraftRepository: ExpenseDraftActions = ExpenseDraftRepository(localDb.expenseDraftDao())
    val groceryItemRepository: GroceryItemActions = GroceryItemRepository(firestore)
    val pushTokenRepository: PushTokenActions = PushTokenRepository(auth, firestore)
    val productLookupRepository: ProductLookupActions = ProductLookupRepository()
    val foodSuggestionRepository: FoodSuggestionActions = FoodSuggestionRepo()

    val choreDraftRepository: ChoreDraftActions = ChoreDraftRepository(localDb.choreDraftDao())
    val choreRepository: ChoreActions = ChoreRepository(firestore)
    val choreTransferRepository: ChoreTransferActions = ChoreTransferRepository(firestore)
    val recurringExpenseActions: RecurringExpenseActions = RecurringExpenseRepository(firestore)

    // on logout: remove the household's local copy and unsaved drafts, so the next user on this phone doesn't see them
    suspend fun clearLocalData() {
        localDb.expenseDao().clearAll()
        localDb.settlementDao().clearAll()
        localDb.expenseDraftDao().clearAll()
        localDb.choreDraftDao().clearAll()
    }
}

//lets a ViewModel factory reach the container
fun CreationExtras.appContainer(): AppContainer =
    (this[APPLICATION_KEY] as HavenApplication).container
