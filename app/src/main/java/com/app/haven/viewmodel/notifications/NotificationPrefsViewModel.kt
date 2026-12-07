package com.app.haven.viewmodel.notifications

// Per-notification on/off switches: reads and saves users/{uid}.notificationPrefs (a missing key means ON)

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class NotificationPrefsViewModel : ViewModel() {
    private val uid = FirebaseAuth.getInstance().currentUser?.uid
    private val userDoc = uid?.let { FirebaseFirestore.getInstance().collection("users").document(it) }

    private val _prefs = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val prefs: StateFlow<Map<String, Boolean>> = _prefs

    private val registration: ListenerRegistration? = userDoc?.addSnapshotListener { snap, _ ->
        val saved = snap?.get("notificationPrefs") as? Map<*, *> ?: return@addSnapshotListener
        _prefs.value = saved.entries.mapNotNull { (k, v) ->
            (k as? String)?.let { it to (v as? Boolean ?: true) }
        }.toMap()
    }

    fun set(key: String, on: Boolean) {
        _prefs.update { it + (key to on) }   // update the switch immediately
        userDoc?.update("notificationPrefs.$key", on)
    }

    override fun onCleared() { registration?.remove() }
}