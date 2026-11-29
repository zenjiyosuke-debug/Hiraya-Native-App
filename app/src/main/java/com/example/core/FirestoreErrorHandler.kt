package com.example.core

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    GET,
    LIST,
    WRITE,
}

object FirestoreErrorHandler {
    private const val TAG = "HirayaFirestore"

    fun handle(
        error: Throwable,
        operation: OperationType,
        path: String
    ): String {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: "anonymous"
        val fsException = unwrapFirestoreException(error)
        val detail = fsException?.let { "${it.code.name}: ${it.message}" }
            ?: (error.localizedMessage ?: "Unknown error")
        Log.e(TAG, "Firestore [$operation] on '$path' (uid=$uid) failed: $detail", error)
        return toFriendlyMessage(error)
    }

    fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    fun shouldRethrowCancellation(error: Throwable): Boolean {
        return error is CancellationException && unwrapFirestoreException(error) == null
    }

    fun toFriendlyMessage(error: Throwable): String {
        val fs = unwrapFirestoreException(error)
        if (fs != null) {
            return when (fs.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "You don't have permission for this action. Make sure your account is signed in and approved."
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    "Please sign in with Google to continue."
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "Network unavailable. Changes will sync when reconnected."
                FirebaseFirestoreException.Code.ALREADY_EXISTS ->
                    "That handle or record already exists. Try another one."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "Requested record was not found."
                else -> fs.localizedMessage ?: "Firestore operation failed."
            }
        }
        return error.localizedMessage ?: "Something went wrong. Please try again."
    }
}
