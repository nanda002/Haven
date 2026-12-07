package com.app.haven.notifications

// where tapping a notification takes the user, and which notification type goes where

enum class NotificationTarget { LEDGER, CHORES, ROOMMATES }

fun targetFor(type: String?): NotificationTarget? = when (type) {
    TYPE_EXPENSE -> NotificationTarget.LEDGER
    TYPE_CHORE_HANDOVER, TYPE_HANDOVER_RESPONSE, TYPE_CHORE_ADDED, TYPE_CHORE_TURN -> NotificationTarget.CHORES
    TYPE_ROOMMATE_ACCEPTED -> NotificationTarget.ROOMMATES
    else -> null
}