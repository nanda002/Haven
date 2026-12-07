package com.app.haven.actions

import android.net.Uri
import com.app.haven.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import com.google.firebase.auth.EmailAuthProvider

import com.google.firebase.firestore.Source
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

// User login and signup logic (backnd)
class UserActions(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    val isSignedIn: Boolean get() = auth.currentUser != null

    suspend fun signUp(username: String, email: String, password: String) {
        val uid = auth.createUserWithEmailAndPassword(email, password).await().user!!.uid
        db.collection("users").document(uid).set(
            mapOf(
                "username" to username,
                "email" to email,
                "householdId" to null,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun logIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    fun logOut() = auth.signOut()

    suspend fun loadUser(): User? {
        val uid = auth.currentUser?.uid ?: return null
        val ref = db.collection("users").document(uid)

        val snapshot = withTimeoutOrNull(3.seconds) {ref.get().await()}
            //if the above returns null, the try-catch block is executed to access the cache
            ?: try{
                ref.get(Source.CACHE).await()
            } catch (e: Exception) {
                throw IllegalStateException("You're offline and this phone has no saved data yet. Connect to the internet and try again.")
            }
        return snapshot.toObject(User::class.java)
    }

    suspend fun uploadProfilePhoto(uri: Uri): String {
        val uid = auth.currentUser?.uid ?: throw IllegalStateException("Not signed in")
        //one file per user, so a new picture replaces the old one
        val ref = storage.reference.child("profile_photos/$uid/avatar.jpg")
        ref.putFile(uri).await()
        val url = ref.downloadUrl.await().toString()
        val userRef = db.collection("users").document(uid)
        userRef.update("photoUrl", url).await()

// copy onto the member doc so household screens don't need to read other users' docs
        val householdId = userRef.get().await().getString("householdId")
        if (householdId != null) {
            db.collection("households").document(householdId)
                .collection("members").document(uid)
                .update("photoUrl", url).await()
        }
        return url
    }

    suspend fun updateUsername(username: String) {
        val clean = username.trim()
        require(clean.isNotEmpty()) { "Enter a username" }
        require(clean.length <= 40) { "Username is too long" }

        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Not signed in")

        val userRef = db.collection("users").document(uid)
        val householdId = userRef.get().await().getString("householdId")

        val batch = db.batch()
        batch.update(userRef, "username", clean)

        if (householdId != null) {
            val memberRef = db.collection("households")
                .document(householdId)
                .collection("members")
                .document(uid)

            batch.update(memberRef, "displayName", clean)
        }

        batch.commit().await()
    }

    suspend fun deleteAccount(password: String) {
        val user = auth.currentUser ?: throw IllegalStateException("Not signed in")
        val email = user.email ?: throw IllegalStateException("This account has no email")
        val ref = db.collection("users").document(user.uid)

        //user should not be part of a household
        check(ref.get().await().getString("householdId") == null) {
            "Leave your household before deleting your account"
        }
        user.reauthenticate(EmailAuthProvider.getCredential(email, password)).await()
        runCatching { storage.reference.child("profile_photos/${user.uid}/avatar.jpg").delete().await() }
        ref.delete().await()
        user.delete().await()
    }
}