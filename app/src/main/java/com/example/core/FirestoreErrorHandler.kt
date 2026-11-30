package com.example.core

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    GET("get"),
    LIST("list"),
    WRITE("write"),
}

object FirestoreErrorHandler {
    private const val TAG = "FirestoreError"

    fun handle(
        error: Throwable,
        operation: OperationType,
        path: String
    ): String {
        val currentUser = FirebaseAuth.getInstance().currentUser
        val fsException = unwrapFirestoreException(error)
        val rootError = fsException
            ?: generateSequence(error) { it.cause }.firstOrNull { it !is CancellationException }
            ?: error

        val providerInfoList = currentUser?.providerData?.map { provider ->
            JSONObject().apply {
                put("providerId", provider.providerId)
                put("email", provider.email)
            }
        } ?: emptyList()

        val authInfoJson = JSONObject().apply {
            put("userId", currentUser?.uid)
            put("email", currentUser?.email)
            put("emailVerified", currentUser?.isEmailVerified)
            put("tenantId", currentUser?.tenantId)
            put("providerInfo", JSONArray(providerInfoList))
        }

        val errorInfoJson = JSONObject().apply {
            put("error", rootError.message ?: rootError.toString())
            put("code", fsException?.code?.name ?: rootError.javaClass.simpleName)
            put("operationType", operation.value)
            put("path", path)
            put("authInfo", authInfoJson)
        }

        Log.e(TAG, "Firestore Error: $errorInfoJson", error)
        return toFriendlyMessage(error, operation, path)
    }

    fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    fun shouldRethrowCancellation(error: Throwable): Boolean {
        return error is CancellationException && unwrapFirestoreException(error) == null
    }

    fun toFriendlyMessage(
        error: Throwable,
        operation: OperationType? = null,
        path: String? = null
    ): String {
        val fs = unwrapFirestoreException(error)
        if (fs != null) {
            val detail = fs.message?.trim().orEmpty()
            val location = listOfNotNull(operation?.value, path?.takeIf { it.isNotBlank() })
                .joinToString(" ")
                .takeIf { it.isNotBlank() }
                ?.let { " [$it]" }
                .orEmpty()
            return when (fs.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Database permission denied$location: ${detail.ifBlank { "check account sign-in or Firestore rules." }}"
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    "Google authentication expired or unverified$location. Please sign in with Google again."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Unable to reach HIRAYA database$location (${detail.ifBlank { "service unavailable or client offline" }}). Please tap retry."
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "Database request timed out$location (${detail.ifBlank { "connection took too long" }}). Please retry."
                FirebaseFirestoreException.Code.ALREADY_EXISTS ->
                    "That handle or record already exists. Try another one."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "Database or record not found$location (${detail.ifBlank { "check Firestore database ID" }})."
                else ->
                    "Firestore error (${fs.code.name})$location: ${detail.ifBlank { "operation failed" }}"
            }
        }
        return error.localizedMessage ?: "Registration failed (${error.javaClass.simpleName}). Please try again."
    }
}

