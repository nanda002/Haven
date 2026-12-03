package com.app.haven.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.app.haven.R

fun createNotificationChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    // registers the channel with notif manager
    val manager = context.getSystemService(NotificationManager::class.java)

    // high priority to display the notification banner
    fun channel(id: Int, name: Int, desc: Int) = NotificationChannel(
        context.getString(id),
        context.getString(name),
        NotificationManager.IMPORTANCE_HIGH
    ).apply { description = context.getString(desc) }

    manager.createNotificationChannels(
        listOf(
            channel(R.string.channel_expenses_id, R.string.channel_expenses_name, R.string.channel_expenses_description),
            channel(R.string.channel_chores_id, R.string.channel_chores_name, R.string.channel_chores_description),
            channel(R.string.channel_roommates_id, R.string.channel_roommates_name, R.string.channel_roommates_description)
        )
    )
}