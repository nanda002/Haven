package com.app.haven.notifications

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

//Handles Firebase messaging service
//Receives push messages from FCM
//Android starts it when a push arrives or the phone's push token changes, even if the app isn't open
//Google play services stores shared connection to firebase

class HavenMessagingService : FirebaseMessagingService() {

    // when the device gets a new push token
    override fun onNewToken(token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance().collection("users").document(uid)
            .update("fcmTokens", FieldValue.arrayUnion(token))
            .addOnFailureListener { Log.e(TAG, "saving the push token failed", it) }
    }

    // a push arrived
    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: return
        val body = message.notification?.body ?: message.data["body"].orEmpty()
        showNotification(
            this, title, body,
            message.data[EXTRA_NOTIFICATION_TYPE],
            message.data[EXTRA_TARGET_ID]
        )
    }

    private companion object {
        const val TAG = "HavenMessaging"
    }
}