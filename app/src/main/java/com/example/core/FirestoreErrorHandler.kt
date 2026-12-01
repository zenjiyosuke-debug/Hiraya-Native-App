package com.example.core

import android.util.Log
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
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
        path: String,
        extraContext: Map<String, Any?> = emptyMap()
    ): String {
        val currentUser = FirebaseAuth.getInstance().currentUser
        val fsException = unwrapFirestoreException(error)
        val authException = unwrapAuthException(error)
        val rootError = fsException
            ?: authException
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

        val resolvedCode = fsException?.code?.name
            ?: authException?.errorCode
            ?: rootError.javaClass.simpleName

        val errorInfoJson = JSONObject().apply {
            put("exceptionClass", rootError.javaClass.name)
            put("error", rootError.message ?: rootError.toString())
            put("code", resolvedCode)
            put("operationType", operation.value)
            put("path", path)
            put("authInfo", authInfoJson)
            if (extraContext.isNotEmpty()) {
                val ctxJson = JSONObject()
                extraContext.forEach { (k, v) ->
                    if (v != null) ctxJson.put(k, v)
                }
                put("context", ctxJson)
            }
        }

        Log.e(TAG, "Firestore Error: $errorInfoJson", error)
        return toFriendlyMessage(error, operation, path)
    }

    fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    fun unwrapAuthException(error: Throwable): FirebaseAuthException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseAuthException>()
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
        val location = listOfNotNull(operation?.value, path?.takeIf { it.isNotBlank() })
            .joinToString(" ")
            .takeIf { it.isNotBlank() }
            ?.let { " [$it]" }
            .orEmpty()
        if (fs != null) {
            val detail = fs.message?.trim().orEmpty()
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
        val authEx = unwrapAuthException(error)
        if (authEx != null) {
            return "Firebase Auth error (${authEx.errorCode})$location: ${authEx.message ?: authEx.localizedMessage ?: "unknown auth failure"}"
        }
        val fbEx = generateSequence(error) { it.cause }.filterIsInstance<FirebaseException>().firstOrNull()
        if (fbEx != null) {
            return "Firebase error (${fbEx.javaClass.simpleName})$location: ${fbEx.message ?: fbEx.localizedMessage ?: "unknown Firebase failure"}"
        }
        val msg = error.message ?: error.localizedMessage ?: error.toString()
        return "${error.javaClass.simpleName}$location: $msg"
    }
}

