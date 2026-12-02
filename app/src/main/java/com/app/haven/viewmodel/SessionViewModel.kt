package com.app.haven.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.app.haven.appContainer
import com.app.haven.actions.PushTokenActions
import com.app.haven.actions.UserActions
import com.app.haven.actions.expense.RecurringExpenseActions
import com.app.haven.actions.friendlyMessage
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

sealed interface SessionState {
    data object Loading : SessionState
    data object SignedOut : SessionState
    data object NeedsHousehold : SessionState
    data object InHousehold : SessionState
    data class Error(val message: String) : SessionState
}

// Decides which part of the app to show: login, household setup, or the main tabs
class SessionViewModel(
    private val users: UserActions = UserActions(),
    //clears the phone's local Room copy on logout
    private val clearLocalData: suspend () -> Unit = {},
    //this phone's push token which saved once signed in, removed on logout
    private val pushTokens: PushTokenActions? = null,
    private val recurring: RecurringExpenseActions? = null
) : ViewModel() {
    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    //for user deleting their account
    private val _deleting = MutableStateFlow(false)
    val deleting: StateFlow<Boolean> = _deleting.asStateFlow()

    private val _deleteError = MutableStateFlow<String?>(null)
    val deleteError: StateFlow<String?> = _deleteError.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _state.value = SessionState.Loading
            val signedIn = users.isSignedIn
            Log.d("SessionViewModel", "refresh: isSignedIn = $signedIn")
            _state.value = if (!signedIn) SessionState.SignedOut
            else try {
                Log.d("SessionViewModel", "refresh: loading user...")
                val user = withTimeout(10.seconds) {
                    users.loadUser()
                }
                Log.d("SessionViewModel", "refresh: user loaded, householdId = ${user?.householdId}")
                if (user != null) launch { pushTokens?.saveToken() }
                user?.householdId?.let { id -> launch { recurring?.catchUp(id) } }
                if (user?.householdId == null) SessionState.NeedsHousehold
                else SessionState.InHousehold
            } catch (_: TimeoutCancellationException) {
                Log.d("SessionViewModel", "refresh: timeout loading user")
                SessionState.Error("Connection timed out. Please check your internet connection.")
            } catch (e: Exception) {
                Log.e("SessionViewModel", "refresh error", e)
                SessionState.Error(e.friendlyMessage())
            }
        }
    }

    fun logOut() {
        viewModelScope.launch {
            _state.value = SessionState.Loading
            withTimeoutOrNull(5.seconds) { pushTokens?.removeToken() }
            users.logOut()
            _state.value = SessionState.SignedOut
            clearLocalData()
        }
    }

    // after leaving a household, wipe the old household's local copy, then recheck where the user belongs
    fun onLeftHousehold() {
        viewModelScope.launch {
            clearLocalData()
            refresh()
        }
    }

    fun deleteAccount(password: String) {
        viewModelScope.launch {
            _deleting.value = true
            _deleteError.value = null
            try {
                users.deleteAccount(password)
                _state.value = SessionState.SignedOut
                clearLocalData()
            } catch (e: Exception) {
                _deleteError.value = e.friendlyMessage()
            } finally {
                _deleting.value = false
            }
        }
    }

    fun clearDeleteError() { _deleteError.value = null }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                SessionViewModel(container.userActions, container::clearLocalData, container.pushTokenRepository, container.recurringExpenseActions)
            }
        }
    }
}
