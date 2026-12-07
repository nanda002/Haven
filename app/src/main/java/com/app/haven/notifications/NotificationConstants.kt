package com.app.haven.notifications

// the keys and type names for the push notifications
const val EXTRA_NOTIFICATION_TYPE = "type"
const val EXTRA_TARGET_ID = "targetId"

// every kind of notification the app can receive
const val TYPE_EXPENSE = "expense"
const val TYPE_CHORE_HANDOVER = "chore_handover"
const val TYPE_HANDOVER_RESPONSE = "handover_response"
const val TYPE_ROOMMATE_ACCEPTED = "roommate_accepted"
// two new notification types
const val TYPE_CHORE_ADDED = "chore_added"
const val TYPE_CHORE_TURN = "chore_turn"

// keys saved in users/{uid}.notificationPrefs, one per toggle on the Settings screen
const val PREF_CHORE_REQUESTED = "choreRequested"
const val PREF_CHORE_ACCEPTED = "choreAccepted"
const val PREF_CHORE_DECLINED = "choreDeclined"
const val PREF_CHORE_ADDED = "choreAdded"
const val PREF_CHORE_TURN = "choreTurn"
const val PREF_EXPENSE_ADDED = "expenseAdded"
const val PREF_ROOMMATE_JOINED = "roommateJoined"