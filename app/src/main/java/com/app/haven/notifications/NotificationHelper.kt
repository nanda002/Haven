package com.app.haven.notifications

// Helper functions: choosing the channel for a notification and building and showing it

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.app.haven.MainActivity
import com.app.haven.R

private const val TAG = "HavenNotification"

// each notification type goes to its own channel
fun channelFor(type: String?): Int = when (type) {
    TYPE_CHORE_HANDOVER, TYPE_HANDOVER_RESPONSE, TYPE_CHORE_ADDED, TYPE_CHORE_TURN -> R.string.channel_chores_id
    TYPE_ROOMMATE_ACCEPTED -> R.string.channel_roommates_id
    else -> R.string.channel_expenses_id
}

fun showNotification(context: Context, title: String, body: String, type: String?, targetId: String?) {
    val manager = NotificationManagerCompat.from(context)
    // user turned notifications off
    if (!manager.areNotificationsEnabled()) return

    // different id each time, so a second notification doesn't replace the first
    val notificationId = System.currentTimeMillis().toInt()

    // tapping the notification opens MainActivity, reusing it if it is already open
    val intent = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .putExtra(EXTRA_NOTIFICATION_TYPE, type)
        .putExtra(EXTRA_TARGET_ID, targetId)

    // unique request code so two notifications don't share (and overwrite) one PendingIntent
    val openApp = PendingIntent.getActivity(
        context, notificationId, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, context.getString(channelFor(type)))
        .setSmallIcon(R.drawable.ic_notification)
        .setColor(
            if (
                context.resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
            ) android.graphics.Color.parseColor("#DCE7F5")
            else android.graphics.Color.parseColor("#101F46")
        )
        .setColorized(false)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setContentIntent(openApp)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .build()

    try {
        manager.notify(notificationId, notification)
    } catch (e: SecurityException) {
        // permission was taken away between the check above and now
        Log.w(TAG, "notification permission missing", e)
    }
}