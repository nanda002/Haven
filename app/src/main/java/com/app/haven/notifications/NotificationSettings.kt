//*AI assistance was used in coding the notification settings

package com.app.haven.notifications

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit

//true when Haven is allowed to show notifications
fun hasSystemNotificationPermission(context: Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled()

fun notificationsEnabled(context: Context): Boolean =
    NotificationPrefs.masterEnabled(context) &&
        hasSystemNotificationPermission(context)

//opens Haven's notification page in the phone's Settings
fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    }
    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

//flags kept per device
object NotificationPrefs {
    private const val FILE = "notification_prefs"
    //if the user was shown the permission dialog
    private const val ASKED_ON_HOME = "asked_on_home"
    private const val REQUESTED_BEFORE = "requested_before"

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun masterEnabled(context: Context): Boolean =
        prefs(context).getBoolean("master_enabled", true)

    fun setMasterEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit {
            putBoolean("master_enabled", enabled)
        }

        if (!enabled) {
            NotificationManagerCompat.from(context).cancelAll()
        }
    }

    fun askedOnHome(context: Context) = prefs(context).getBoolean(ASKED_ON_HOME, false)
    fun markAskedOnHome(context: Context) = prefs(context).edit { putBoolean(ASKED_ON_HOME, true) }

    fun requestedBefore(context: Context) = prefs(context).getBoolean(REQUESTED_BEFORE, false)
    fun markRequested(context: Context) = prefs(context).edit { putBoolean(REQUESTED_BEFORE, true) }
}
