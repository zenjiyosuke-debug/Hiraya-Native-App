package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.core.ActionPermissionResult
import com.example.core.AuthGender
import com.example.core.AuthValidation
import com.example.core.FirestoreErrorHandler
import com.example.core.FirestoreRestClient
import com.example.core.FirestoreRestWrite
import com.example.core.HirayaIdFormat
import com.example.core.NetworkAppState
import com.example.core.OnlineActionGuard
import com.example.core.OperationType
import com.example.core.PendingSignupDraft
import com.example.core.StartupDiagnostics
import com.example.data.model.NotificationPrefs
import com.example.data.model.PrivacyPrefs
import com.example.data.model.SocialLinks
import com.example.data.model.UserAccount
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

sealed interface AuthResult {
    data class Success(val user: FirebaseUser) : AuthResult
    data class Cancelled(val type: String = "", val reason: String? = null) : AuthResult
    data class Error(val message: String) : AuthResult
}

sealed interface AccountStreamState {
    data object Loading : AccountStreamState
    data object Unauthenticated : AccountStreamState
    data class NeedsEmailVerification(val firebaseUser: FirebaseUser) : AccountStreamState
    data class NeedsProfile(val firebaseUser: FirebaseUser) : AccountStreamState
    data class Ready(val account: UserAccount) : AccountStreamState
    data class Error(val message: String) : AccountStreamState
}

class AuthRepository(
    private val context: Context,
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val restClient: FirestoreRestClient? = null,
    private val backendBridge: BackendBridgeClient? = null,
    private val networkStateProvider: (() -> NetworkAppState)? = null
) {
    private val credentialManager by lazy { CredentialManager.create(context) }
    private val accountCachePrefs by lazy {
        context.getSharedPreferences("hiraya_account_cache", Context.MODE_PRIVATE)
    }

    companion object {
        private const val TAG = "HirayaAuthRepo"
        const val DIAG_TAG = "HirayaAuthDiag"
        const val BOOTSTRAPPED_ADMIN_EMAIL = "markanthonydelmundo20@gmail.com"
        private const val KEY_CACHED_UID = "cached_uid"
        private const val KEY_CACHED_JSON = "cached_account_json"
        private const val KEY_PENDING_SIGNUP_DRAFT = "pending_signup_draft"
        private const val PASSWORD_PROVIDER_ID = "password"
        private const val BACKEND_REGISTER_PROFILE_PATH = "/api/auth/register-profile"
        const val REGISTRATION_UNAVAILABLE_MESSAGE =
            "New account registration is temporarily unavailable while the HIRAYA registration server is being configured. Existing users can still sign in normally."
        const val REGISTRATION_SERVER_ERROR_MESSAGE =
            "Account registration could not be completed because the HIRAYA registration server is temporarily unavailable. Please try again shortly."
        const val REGISTRATION_SYNC_PENDING_MESSAGE =
            "Your registration request was received, but your profile is still syncing. Please wait a moment and try again."
        private val USERNAME_RE = Regex("^[a-z0-9_.]{3,32}$")
        private val BIGO_ID_RE = Regex("^[a-z0-9_.\\-]{2,64}$")

        fun formatBackendDiagnosticSummary(failure: BackendFailureDetails): String {
            val statusPart = failure.httpStatus?.toString() ?: "none"
            val codePart = failure.backendErrorCode ?: "none"
            val detailPart = StartupDiagnostics.sanitizeDiagnosticText(failure.sanitizedDetail, maxLength = 160)
                .ifBlank { "none" }
            return "path=${failure.path} category=${failure.category.code} httpStatus=$statusPart " +
                "backendCode=$codePart isHtml=${failure.isHtmlResponse} " +
                "deploymentProtection=${failure.isDeploymentProtection} detail=$detailPart"
        }

        fun mapBackendRegistrationUserMessage(failure: BackendFailureDetails): String {
            return when (failure.category) {
                BackendFailureCategory.CONFIG_MISSING -> REGISTRATION_UNAVAILABLE_MESSAGE
                BackendFailureCategory.AUTH_REQUIRED ->
                    "Your sign-in session is missing or expired. Please sign in again and retry registration."
                BackendFailureCategory.VALIDATION_400 -> {
                    val hint = failure.sanitizedDetail
                        .takeIf {
                            it.isNotBlank() &&
                                !failure.isHtmlResponse &&
                                !it.startsWith("Empty response", ignoreCase = true) &&
                                !it.startsWith("Server returned HTTP", ignoreCase = true)
                        }
                    if (hint != null) {
                        "Please check your profile details and try again ($hint)."
                    } else {
                        "Please check your profile details and try again."
                    }
                }
                BackendFailureCategory.AUTHENTICATION_401 -> {
                    if (failure.isDeploymentProtection) {
                        REGISTRATION_SERVER_ERROR_MESSAGE
                    } else {
                        "Your sign-in session could not be verified. Please sign in again and retry registration."
                    }
                }
                BackendFailureCategory.ACCESS_DENIED_403,
                BackendFailureCategory.NOT_FOUND_404,
                BackendFailureCategory.SERVER_5XX,
                BackendFailureCategory.CLIENT_4XX,
                BackendFailureCategory.RESPONSE_PARSE -> REGISTRATION_SERVER_ERROR_MESSAGE
                BackendFailureCategory.CONFLICT_409 -> {
                    val combined = "${failure.backendErrorCode.orEmpty()} ${failure.sanitizedDetail}"
                    when {
                        combined.contains("username", ignoreCase = true) ->
                            "That username is already taken. Please choose a different username and try again."
                        combined.contains("already", ignoreCase = true) ||
                            combined.contains("exists", ignoreCase = true) ||
                            combined.contains("duplicate", ignoreCase = true) ->
                            "An account with these details already exists. Please sign in or choose a different username."
                        else ->
                            "This username or profile conflicts with an existing account. Please choose another username and try again."
                    }
                }
                BackendFailureCategory.TIMEOUT ->
                    "The registration request timed out. Please check your internet connection and try again."
                BackendFailureCategory.NETWORK ->
                    "Unable to reach the HIRAYA registration server. Please check your internet connection and try again."
            }
        }

        internal fun recordAndMapBackendRegistrationFailure(
            cause: Throwable?,
            context: Context? = null,
            path: String = BACKEND_REGISTER_PROFILE_PATH
        ): IllegalStateException {
            val failure = (cause as? BackendBridgeException)?.failure
                ?: BackendBridgeClient.classifyException(cause, path).failure
            val summary = formatBackendDiagnosticSummary(failure)
            StartupDiagnostics.recordBackendDiagnostic(
                stage = "Stage 7-Backend",
                detail = summary,
                context = context
            )
            return IllegalStateException(mapBackendRegistrationUserMessage(failure), cause)
        }
    }

    val isBackendRegistrationConfigured: Boolean
        get() = backendBridge?.isConfigured == true

    fun requiresEmailVerification(user: FirebaseUser): Boolean {
        if (user.isEmailVerified) return false
        val providers = user.providerData.map { it.providerId }
        val hasPassword = providers.contains(PASSWORD_PROVIDER_ID)
        val hasGoogle = providers.contains(GoogleAuthProvider.PROVIDER_ID)
        return hasPassword && !hasGoogle
    }

    private fun unprofiledStateFor(user: FirebaseUser): AccountStreamState =
        if (requiresEmailVerification(user)) {
            AccountStreamState.NeedsEmailVerification(user)
        } else {
            AccountStreamState.NeedsProfile(user)
        }

    fun savePendingSignupDraft(draft: PendingSignupDraft) {
        if (draft.uid.isBlank()) return
        runCatching {
            accountCachePrefs.edit()
                .putString(KEY_PENDING_SIGNUP_DRAFT, draft.toJsonString())
                .apply()
        }
    }

    fun readPendingSignupDraft(uid: String): PendingSignupDraft? {
        if (uid.isBlank()) return null
        val raw = runCatching {
            accountCachePrefs.getString(KEY_PENDING_SIGNUP_DRAFT, null)
        }.getOrNull()
        return PendingSignupDraft.fromJsonString(raw)?.takeIf { it.uid == uid }
    }

    fun clearPendingSignupDraft() {
        runCatching {
            accountCachePrefs.edit()
                .remove(KEY_PENDING_SIGNUP_DRAFT)
                .apply()
        }
    }

    private fun checkNetworkOnlineError(): String? {
        val provider = networkStateProvider ?: return null
        return when (val perm = OnlineActionGuard.evaluateStandardAction(provider())) {
            is ActionPermissionResult.Allowed -> null
            is ActionPermissionResult.BlockedOffline -> perm.message
            is ActionPermissionResult.BlockedReconnecting -> perm.message
            is ActionPermissionResult.BlockedWeakConnection -> perm.message
        }
    }

    fun observeAuthUser(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            Log.i(
                DIAG_TAG,
                "[Stage 5] AuthStateListener fired: hasUser=${user != null}, uid=${user?.uid}, email=${user?.email}, emailVerified=${user?.isEmailVerified}, providers=${user?.providerData?.map { it.providerId }}"
            )
            trySend(user)
        }
        auth.addAuthStateListener(listener)
        val initialUser = auth.currentUser
        Log.i(
            DIAG_TAG,
            "[Stage 5] observeAuthUser initial: hasUser=${initialUser != null}, uid=${initialUser?.uid}, email=${initialUser?.email}"
        )
        trySend(initialUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun observeAccount(uid: String): Flow<AccountStreamState> = callbackFlow {
        if (uid.isBlank()) {
            Log.w(DIAG_TAG, "[Stage 6] observeAccount called with blank uid -> Unauthenticated")
            trySend(AccountStreamState.Unauthenticated)
            close()
            return@callbackFlow
        }
        val cachedAccount = readCachedAccount(uid)
        if (cachedAccount != null) {
            Log.i(DIAG_TAG, "[Stage 6-Cache] Instant cache hit for users/$uid -> emitting Ready(username=${cachedAccount.username})")
            trySend(AccountStreamState.Ready(cachedAccount))
        } else {
            val currentForPending = auth.currentUser?.takeIf { it.uid == uid }
            if (currentForPending != null && requiresEmailVerification(currentForPending)) {
                Log.i(DIAG_TAG, "[Stage 6] Password user uid=$uid awaiting email verification")
                trySend(AccountStreamState.NeedsEmailVerification(currentForPending))
            }
        }
        Log.i(
            DIAG_TAG,
            "[Stage 6] observeAccount starting Firestore lookup for users/$uid (projectId=${firestore.app.options.projectId}, cached=${cachedAccount != null})"
        )
        launch {
            runCatching { firestore.enableNetwork().await() }
                .onSuccess { Log.d(DIAG_TAG, "[Stage 6] firestore.enableNetwork() succeeded for users/$uid") }
                .onFailure { err ->
                    Log.w(DIAG_TAG, "[Stage 6] firestore.enableNetwork() warning for users/$uid: ${err.javaClass.name}: ${err.message}", err)
                }
        }

        var loadedFromServer = false
        val rest = restClient

        // Proactively verify server account via REST only on cache miss (e.g. fresh APK install)
        // so returning users avoid redundant HTTPS traffic at launch while fresh installs load fast.
        val initialRestJob = if (rest != null && cachedAccount == null) {
            launch {
                val res = rest.getDocument("users/$uid")
                val doc = res.getOrNull()
                if (doc != null && auth.currentUser?.uid == uid) {
                    runCatching { mapUserData(uid, doc) }.onSuccess { account ->
                        loadedFromServer = true
                        saveCachedAccount(account)
                        Log.i(
                            DIAG_TAG,
                            "[Stage 6-REST] users/$uid loaded via REST -> Ready(username=${account.username})"
                        )
                        trySend(AccountStreamState.Ready(account))
                    }
                }
            }
        } else {
            null
        }

        val docRef = firestore.collection("users").document(uid)
        val reg = docRef.addSnapshotListener { snap, error ->
            if (error != null) {
                Log.e(
                    DIAG_TAG,
                    "[Stage 6] Firestore users/$uid snapshot error: class=${error.javaClass.name}, code=${error.code.name}, msg=${error.message}",
                    error
                )
                val msg = FirestoreErrorHandler.handle(error, OperationType.GET, "users/$uid")
                if (rest != null) {
                    launch {
                        val restRes = rest.getDocument("users/$uid")
                        val currentUser = auth.currentUser
                        if (currentUser == null) {
                            trySend(AccountStreamState.Unauthenticated)
                            return@launch
                        }
                        if (restRes.isSuccess) {
                            val restDoc = restRes.getOrNull()
                            if (restDoc != null) {
                                runCatching { mapUserData(uid, restDoc) }
                                    .onSuccess { account ->
                                        loadedFromServer = true
                                        saveCachedAccount(account)
                                        trySend(AccountStreamState.Ready(account))
                                    }
                                    .onFailure { parseErr ->
                                        if (cachedAccount == null) {
                                            trySend(AccountStreamState.Error("Failed to read user profile: ${parseErr.message}"))
                                        }
                                    }
                            } else {
                                clearCachedAccount()
                                trySend(unprofiledStateFor(currentUser))
                            }
                        } else if (!loadedFromServer && cachedAccount == null) {
                            trySend(AccountStreamState.Error(restRes.exceptionOrNull()?.message ?: msg))
                        }
                    }
                } else if (!loadedFromServer && cachedAccount == null) {
                    trySend(AccountStreamState.Error(msg))
                }
                return@addSnapshotListener
            }
            val currentUser = auth.currentUser
            Log.i(
                DIAG_TAG,
                "[Stage 6] Firestore users/$uid snapshot: currentUserUid=${currentUser?.uid}, snapNull=${snap == null}, exists=${snap?.exists()}, isFromCache=${snap?.metadata?.isFromCache}, hasPendingWrites=${snap?.metadata?.hasPendingWrites()}"
            )
            if (currentUser == null) {
                Log.w(DIAG_TAG, "[Stage 6] auth.currentUser became null during users/$uid lookup -> emitting Unauthenticated")
                clearCachedAccount()
                trySend(AccountStreamState.Unauthenticated)
                return@addSnapshotListener
            }
            if (snap == null || !snap.exists()) {
                if (snap?.metadata?.isFromCache == true && rest != null) {
                    launch {
                        val restRes = rest.getDocument("users/$uid")
                        val latestUser = auth.currentUser ?: return@launch
                        if (restRes.isSuccess) {
                            val restDoc = restRes.getOrNull()
                            if (restDoc != null) {
                                runCatching { mapUserData(uid, restDoc) }.onSuccess { account ->
                                    loadedFromServer = true
                                    saveCachedAccount(account)
                                    trySend(AccountStreamState.Ready(account))
                                }
                            } else if (!loadedFromServer) {
                                val next = unprofiledStateFor(latestUser)
                                Log.i(DIAG_TAG, "[Stage 6-REST] users/$uid confirmed missing on server -> emitting ${next::class.simpleName}(uid=${latestUser.uid})")
                                clearCachedAccount()
                                trySend(next)
                            }
                        }
                    }
                    return@addSnapshotListener
                }
                if (loadedFromServer && snap?.metadata?.isFromCache == true) {
                    return@addSnapshotListener
                }
                if (snap?.metadata?.isFromCache == true && cachedAccount != null) {
                    return@addSnapshotListener
                }
                val next = unprofiledStateFor(currentUser)
                Log.i(DIAG_TAG, "[Stage 6] users/$uid does not exist -> emitting ${next::class.simpleName}(uid=${currentUser.uid})")
                clearCachedAccount()
                trySend(next)
                return@addSnapshotListener
            }
            try {
                val account = mapUserDoc(uid, snap)
                if (!snap.metadata.isFromCache) {
                    loadedFromServer = true
                }
                saveCachedAccount(account)
                Log.i(
                    DIAG_TAG,
                    "[Stage 6] users/$uid loaded successfully -> emitting Ready(username=${account.username}, status=${account.accountStatus})"
                )
                trySend(AccountStreamState.Ready(account))
            } catch (e: Exception) {
                Log.e(
                    DIAG_TAG,
                    "[Stage 6] Failed to parse users/$uid document: class=${e.javaClass.name}, msg=${e.message}",
                    e
                )
                trySend(AccountStreamState.Error("Failed to read user profile (${e.javaClass.simpleName}): ${e.message}"))
            }
        }
        awaitClose {
            initialRestJob?.cancel()
            reg.remove()
        }
    }.catch { error ->
        Log.e(
            DIAG_TAG,
            "[Stage 6] observeAccount flow exception for users/$uid: class=${error.javaClass.name}, msg=${error.message}",
            error
        )
        if (FirestoreErrorHandler.shouldRethrowCancellation(error)) throw error
        emit(AccountStreamState.Error(FirestoreErrorHandler.toFriendlyMessage(error, OperationType.GET, "users/$uid")))
    }

    suspend fun signInWithGoogleInteractive(activityContext: Context): AuthResult {
        val activity = activityContext.findActivity()
        return try {
            val serverClientId = context.getString(R.string.default_web_client_id)
            if (activity == null || activity.isFinishing || activity.isDestroyed) {
                Log.e(
                    DIAG_TAG,
                    "[Stage 1] Invalid Activity for CredentialManager: activity=$activity, finishing=${activity?.isFinishing}, destroyed=${activity?.isDestroyed}"
                )
                return AuthResult.Error("Cannot start Google Sign-In because the screen is no longer active. Please try again.")
            }
            Log.i(
                DIAG_TAG,
                "[Stage 1] Starting interactive Google Sign-In: activity=${activity.javaClass.name}, finishing=${activity.isFinishing}, destroyed=${activity.isDestroyed}, webClientIdConfigured=${serverClientId.isNotBlank()}, webClientIdLength=${serverClientId.length}"
            )
            val googleOption = GetSignInWithGoogleOption.Builder(serverClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()
            val result = credentialManager.getCredential(
                context = activity,
                request = request
            )
            Log.i(
                DIAG_TAG,
                "[Stage 1] Google account selection returned credential: class=${result.credential.javaClass.name}, type=${result.credential.type}, activityFinishing=${activity.isFinishing}, activityDestroyed=${activity.isDestroyed}"
            )
            handleGoogleCredential(result.credential)
        } catch (e: GetCredentialCancellationException) {
            Log.e(
                DIAG_TAG,
                "[Stage 1] GetCredentialCancellationException: class=${e.javaClass.name}, type=${e.type}, errorMessage=${e.errorMessage}, msg=${e.message}, activityFinishing=${activity?.isFinishing}, activityDestroyed=${activity?.isDestroyed}",
                e
            )
            AuthResult.Cancelled(
                type = e.type,
                reason = e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: e.message
            )
        } catch (e: NoCredentialException) {
            Log.e(
                DIAG_TAG,
                "[Stage 1] NoCredentialException: class=${e.javaClass.name}, type=${e.type}, errorMessage=${e.errorMessage}, msg=${e.message}",
                e
            )
            AuthResult.Error(
                "No Google credential available (${e.type}): ${e.errorMessage ?: e.message ?: "Add a Google account in device Settings."}"
            )
        } catch (e: GetCredentialException) {
            Log.e(
                DIAG_TAG,
                "[Stage 1] GetCredentialException: class=${e.javaClass.name}, type=${e.type}, errorMessage=${e.errorMessage}, msg=${e.message}",
                e
            )
            AuthResult.Error(
                "Google credential error (${e.javaClass.simpleName} / ${e.type}): ${e.errorMessage ?: e.message ?: "Unknown CredentialManager error"}"
            )
        } catch (e: CancellationException) {
            Log.w(DIAG_TAG, "[Stage 1] Coroutine CancellationException during signInWithGoogleInteractive: ${e.message}", e)
            throw e
        } catch (e: Exception) {
            Log.e(
                DIAG_TAG,
                "[Stage 1] Unexpected exception during Google account selection: class=${e.javaClass.name}, msg=${e.message}",
                e
            )
            AuthResult.Error("Google Sign-In failed (${e.javaClass.simpleName}): ${e.message ?: e.localizedMessage ?: "Unexpected error"}")
        }
    }

    suspend fun attemptSilentGoogleSignIn(activityContext: Context): AuthResult? {
        val existingUser = auth.currentUser
        if (existingUser != null) {
            Log.d(DIAG_TAG, "[Stage 1-Silent] Skipping silent sign-in; FirebaseAuth.currentUser already present (uid=${existingUser.uid})")
            return null
        }
        val activity = activityContext.findActivity()
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            Log.d(DIAG_TAG, "[Stage 1-Silent] Skipping silent sign-in; Activity unavailable or finishing")
            return null
        }
        return try {
            val serverClientId = context.getString(R.string.default_web_client_id)
            Log.d(
                DIAG_TAG,
                "[Stage 1-Silent] Attempting silent Google Sign-In: activity=${activity.javaClass.name}, webClientIdConfigured=${serverClientId.isNotBlank()}"
            )
            val option = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(serverClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val result = credentialManager.getCredential(
                context = activity,
                request = request
            )
            Log.i(
                DIAG_TAG,
                "[Stage 1-Silent] Silent credential returned: class=${result.credential.javaClass.name}, type=${result.credential.type}"
            )
            handleGoogleCredential(result.credential)
        } catch (e: GetCredentialCancellationException) {
            Log.d(DIAG_TAG, "[Stage 1-Silent] Cancelled: type=${e.type}, msg=${e.message}")
            null
        } catch (e: NoCredentialException) {
            Log.d(DIAG_TAG, "[Stage 1-Silent] No authorized silent credential: type=${e.type}, msg=${e.message}")
            null
        } catch (e: GetCredentialException) {
            Log.w(DIAG_TAG, "[Stage 1-Silent] GetCredentialException: class=${e.javaClass.name}, type=${e.type}, msg=${e.message}", e)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(DIAG_TAG, "[Stage 1-Silent] Unexpected silent sign-in failure: class=${e.javaClass.name}, msg=${e.message}", e)
            null
        }
    }

    private suspend fun handleGoogleCredential(credential: androidx.credentials.Credential): AuthResult {
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            Log.e(
                DIAG_TAG,
                "[Stage 2] Unsupported credential returned: class=${credential.javaClass.name}, type=${credential.type}"
            )
            return AuthResult.Error("Unsupported credential type returned (${credential.javaClass.simpleName}: ${credential.type}).")
        }

        val googleCred = try {
            GoogleIdTokenCredential.createFrom(credential.data)
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(
                DIAG_TAG,
                "[Stage 2] GoogleIdTokenParsingException while extracting Google ID token: class=${e.javaClass.name}, msg=${e.message}",
                e
            )
            return AuthResult.Error("Google ID token parsing failed (${e.javaClass.simpleName}): ${e.message ?: "Invalid Google ID token payload."}")
        } catch (e: Exception) {
            Log.e(
                DIAG_TAG,
                "[Stage 2] Exception while extracting Google ID token: class=${e.javaClass.name}, msg=${e.message}",
                e
            )
            return AuthResult.Error("Google ID token retrieval failed (${e.javaClass.simpleName}): ${e.message ?: "Unknown error"}")
        }

        val tokenLen = googleCred.idToken.length
        Log.i(
            DIAG_TAG,
            "[Stage 2] Google ID token retrieved: accountId=${googleCred.id}, hasDisplayName=${!googleCred.displayName.isNullOrBlank()}, idTokenPresent=${tokenLen > 0}, idTokenLength=$tokenLen"
        )
        if (googleCred.idToken.isBlank()) {
            Log.e(DIAG_TAG, "[Stage 2] Retrieved GoogleIdTokenCredential has blank idToken for accountId=${googleCred.id}")
            return AuthResult.Error("Google returned an empty ID token.")
        }

        val firebaseCred = try {
            GoogleAuthProvider.getCredential(googleCred.idToken, null).also { cred ->
                Log.i(
                    DIAG_TAG,
                    "[Stage 3] Firebase credential created: provider=${cred.provider}, signInMethod=${cred.signInMethod}"
                )
            }
        } catch (e: Exception) {
            Log.e(
                DIAG_TAG,
                "[Stage 3] Failed creating Firebase GoogleAuthProvider credential: class=${e.javaClass.name}, msg=${e.message}",
                e
            )
            return AuthResult.Error("Firebase credential creation failed (${e.javaClass.simpleName}): ${e.message}")
        }

        return try {
            val authResult = auth.signInWithCredential(firebaseCred).await()
            val signedInUser = authResult.user
            val currentUser = auth.currentUser
            Log.i(
                DIAG_TAG,
                "[Stage 4] Firebase signInWithCredential succeeded: resultUid=${signedInUser?.uid}, isNewUser=${authResult.additionalUserInfo?.isNewUser}, providerId=${authResult.additionalUserInfo?.providerId}"
            )
            Log.i(
                DIAG_TAG,
                "[Stage 5] FirebaseAuth.currentUser after signInWithCredential: hasUser=${currentUser != null}, uid=${currentUser?.uid}, email=${currentUser?.email}, emailVerified=${currentUser?.isEmailVerified}, providers=${currentUser?.providerData?.map { it.providerId }}"
            )
            if (signedInUser == null) {
                Log.e(DIAG_TAG, "[Stage 4] signInWithCredential returned null user!")
                return AuthResult.Error("Firebase sign-in returned no user.")
            }
            AuthResult.Success(signedInUser)
        } catch (e: FirebaseAuthException) {
            Log.e(
                DIAG_TAG,
                "[Stage 4] FirebaseAuthException in signInWithCredential: class=${e.javaClass.name}, errorCode=${e.errorCode}, msg=${e.message}",
                e
            )
            AuthResult.Error(
                AuthValidation.mapFirebaseAuthError(
                    errorCode = e.errorCode,
                    fallbackMessage = e.message ?: e.localizedMessage,
                    isSignUp = false,
                    isGoogleSignIn = true
                )
            )
        } catch (e: FirebaseException) {
            Log.e(
                DIAG_TAG,
                "[Stage 4] FirebaseException in signInWithCredential: class=${e.javaClass.name}, msg=${e.message}",
                e
            )
            AuthResult.Error("Firebase error (${e.javaClass.simpleName}): ${e.message ?: e.localizedMessage}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(
                DIAG_TAG,
                "[Stage 4] Unexpected exception in signInWithCredential: class=${e.javaClass.name}, msg=${e.message}",
                e
            )
            AuthResult.Error("Firebase sign-in failed (${e.javaClass.simpleName}): ${e.message ?: e.localizedMessage}")
        }
    }

    suspend fun signInWithEmail(email: String, password: String): AuthResult {
        AuthValidation.validateEmail(email)?.let { return AuthResult.Error(it) }
        AuthValidation.validateSignInPassword(password)?.let { return AuthResult.Error(it) }
        checkNetworkOnlineError()?.let { return AuthResult.Error(it) }

        val cleanEmail = email.trim()
        return try {
            Log.i(DIAG_TAG, "[Stage 1-Email] Starting Email/Password sign-in")
            val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user ?: return AuthResult.Error("Sign-in returned no user.")
            Log.i(DIAG_TAG, "[Stage 4-Email] Email/Password sign-in succeeded: uid=${user.uid}, verified=${user.isEmailVerified}")
            AuthResult.Success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            Log.w(DIAG_TAG, "[Stage 4-Email] FirebaseAuthException during sign-in: code=${e.errorCode}")
            AuthResult.Error(AuthValidation.mapFirebaseAuthError(e.errorCode, e.message, isSignUp = false))
        } catch (e: Exception) {
            Log.e(DIAG_TAG, "[Stage 4-Email] Exception during sign-in: ${e.javaClass.simpleName}", e)
            AuthResult.Error(AuthValidation.mapFirebaseAuthError(null, e.message, isSignUp = false))
        }
    }

    suspend fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String,
        gender: AuthGender,
        birthdateIso: String
    ): AuthResult {
        AuthValidation.validateEmail(email)?.let { return AuthResult.Error(it) }
        AuthValidation.validateNewPassword(password)?.let { return AuthResult.Error(it) }
        AuthValidation.validateDisplayName(displayName)?.let { return AuthResult.Error(it) }
        val parsedBirthdate = AuthValidation.parseBirthdateIso(birthdateIso)
        AuthValidation.validateBirthdate(parsedBirthdate)?.let { return AuthResult.Error(it) }
        checkNetworkOnlineError()?.let { return AuthResult.Error(it) }
        if (!isBackendRegistrationConfigured) {
            Log.w(
                DIAG_TAG,
                "[Stage 1-SignUp] Registration blocked: trusted backend (HIRAYA_API_BASE_URL) is not configured."
            )
            return AuthResult.Error(REGISTRATION_UNAVAILABLE_MESSAGE)
        }

        val cleanEmail = email.trim()
        val cleanName = displayName.trim().take(AuthValidation.MAX_DISPLAY_NAME_LENGTH)
        val cleanBirthdateIso = AuthValidation.formatBirthdateIso(parsedBirthdate!!)
        return try {
            Log.i(DIAG_TAG, "[Stage 1-SignUp] Starting Email/Password registration")
            val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user ?: return AuthResult.Error("Account creation returned no user.")

            // Save non-secret profile draft BEFORE verification so restart preserves user input (never password).
            savePendingSignupDraft(
                PendingSignupDraft(
                    uid = user.uid,
                    displayName = cleanName,
                    gender = gender.storageValue,
                    birthdateIso = cleanBirthdateIso
                )
            )

            runCatching {
                user.updateProfile(
                    UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanName)
                        .build()
                ).await()
            }.onFailure { err ->
                Log.w(DIAG_TAG, "[Stage 4-SignUp] Non-fatal updateProfile warning: ${err.message}")
            }

            runCatching {
                user.sendEmailVerification().await()
            }.onSuccess {
                Log.i(DIAG_TAG, "[Stage 4-SignUp] Verification email sent for uid=${user.uid}")
            }.onFailure { err ->
                Log.w(DIAG_TAG, "[Stage 4-SignUp] sendEmailVerification warning: ${err.message}")
            }

            AuthResult.Success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            Log.w(DIAG_TAG, "[Stage 4-SignUp] FirebaseAuthException during sign-up: code=${e.errorCode}")
            AuthResult.Error(AuthValidation.mapFirebaseAuthError(e.errorCode, e.message, isSignUp = true))
        } catch (e: Exception) {
            Log.e(DIAG_TAG, "[Stage 4-SignUp] Exception during sign-up: ${e.javaClass.simpleName}", e)
            AuthResult.Error(AuthValidation.mapFirebaseAuthError(null, e.message, isSignUp = true))
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        AuthValidation.validateEmail(email)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        checkNetworkOnlineError()?.let {
            return Result.failure(IllegalStateException(it))
        }
        val cleanEmail = email.trim()
        return try {
            auth.sendPasswordResetEmail(cleanEmail).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            // Avoid leaking account existence on password reset requests.
            if (e.errorCode.equals("ERROR_USER_NOT_FOUND", ignoreCase = true) ||
                e.errorCode.equals("USER_NOT_FOUND", ignoreCase = true)
            ) {
                Result.success(Unit)
            } else {
                Result.failure(
                    IllegalStateException(
                        AuthValidation.mapFirebaseAuthError(e.errorCode, e.message, isSignUp = false),
                        e
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    AuthValidation.mapFirebaseAuthError(null, e.message, isSignUp = false),
                    e
                )
            )
        }
    }

    suspend fun resendVerificationEmail(): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        checkNetworkOnlineError()?.let {
            return Result.failure(IllegalStateException(it))
        }
        return try {
            runCatching { user.reload().await() }
            if (auth.currentUser?.isEmailVerified == true) {
                return Result.success(Unit)
            }
            user.sendEmailVerification().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            Result.failure(
                IllegalStateException(
                    AuthValidation.mapFirebaseAuthError(e.errorCode, e.message, isSignUp = false),
                    e
                )
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    AuthValidation.mapFirebaseAuthError(null, e.message, isSignUp = false),
                    e
                )
            )
        }
    }

    suspend fun reloadAndCheckEmailVerified(): Result<Boolean> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        checkNetworkOnlineError()?.let {
            return Result.failure(IllegalStateException(it))
        }
        return try {
            user.reload().await()
            val refreshed = auth.currentUser
            Result.success(refreshed?.isEmailVerified == true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            Result.failure(
                IllegalStateException(
                    AuthValidation.mapFirebaseAuthError(e.errorCode, e.message, isSignUp = false),
                    e
                )
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    AuthValidation.mapFirebaseAuthError(null, e.message, isSignUp = false),
                    e
                )
            )
        }
    }

    suspend fun completeProfile(
        displayName: String,
        rawUsername: String,
        rawBigoId: String = "",
        profilePictureDataUrl: String = "",
        bio: String = "Official HIRAYA community member.",
        country: String = "Philippines",
        city: String = "Metro Manila",
        gender: String = "",
        birthdateIso: String = "",
        age: Int? = null,
        allowAutoUsernameSuffix: Boolean = false
    ): Result<UserAccount> {
        val fbUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        val uid = fbUser.uid
        val email = (fbUser.email?.trim().takeIf { !it.isNullOrBlank() && it.length >= 3 }
            ?: "${uid.take(12)}@hiraya.app").take(160)

        val cleanDisplayName = displayName.trim().take(60)
        if (cleanDisplayName.length < 2) {
            return Result.failure(IllegalArgumentException("Display name must be at least 2 characters."))
        }
        if (requiresEmailVerification(fbUser)) {
            return Result.failure(IllegalStateException("Please verify your email address before completing your profile."))
        }
        checkNetworkOnlineError()?.let {
            return Result.failure(IllegalStateException(it))
        }

        var cleanUsername = rawUsername.trim().take(32)
        var usernameLower = cleanUsername.lowercase()
        if (!USERNAME_RE.matches(usernameLower)) {
            if (allowAutoUsernameSuffix) {
                cleanUsername = AuthValidation.deriveUsernameBase(cleanDisplayName, email, uid)
                usernameLower = cleanUsername.lowercase()
            } else {
                return Result.failure(
                    IllegalArgumentException("Username must be 3–32 chars using letters, numbers, '_' or '.'.")
                )
            }
        }

        // Client-chosen HIRAYA IDs / custom IDs are intentionally ignored.
        // Permanent HRY-XXXXXXXX IDs are minted strictly on the trusted backend (POST /api/auth/register-profile).
        val cleanGender = gender.trim().take(32)
        val parsedBirthdate = if (birthdateIso.isNotBlank()) {
            AuthValidation.parseBirthdateIso(birthdateIso)
                ?: return Result.failure(IllegalArgumentException("Birthdate must use YYYY-MM-DD format."))
        } else {
            null
        }
        if (parsedBirthdate != null) {
            AuthValidation.validateBirthdate(parsedBirthdate)?.let {
                return Result.failure(IllegalArgumentException(it))
            }
        }
        val cleanBirthdateIso = parsedBirthdate?.let { AuthValidation.formatBirthdateIso(it) }.orEmpty()
        val resolvedAge = (parsedBirthdate?.let { AuthValidation.calculateAge(it) } ?: age)
            ?.takeIf { it in 0..AuthValidation.MAX_AGE_YEARS }

        val cleanAvatar = sanitizeImage(profilePictureDataUrl.ifBlank { fbUser.photoUrl?.toString().orEmpty() }, 65536)
        val cleanBio = bio.trim().take(500)
        val cleanCountry = country.trim().ifBlank { "Philippines" }.take(80)
        val cleanCity = city.trim().take(80)

        var currentStepPath = "auth/idToken"
        var currentOp = OperationType.CREATE
        Log.i(
            DIAG_TAG,
            "[Stage 7] Starting completeProfile: uid=$uid, username=$usernameLower, hasAvatar=${cleanAvatar.isNotBlank()}, hasBirthdate=${cleanBirthdateIso.isNotBlank()}"
        )
        return try {
            // Verify Firebase ID token is active before touching backend/Firestore
            val tokenResult = fbUser.getIdToken(true).await()
            val tokenLen = tokenResult.token?.length ?: 0
            Log.i(DIAG_TAG, "[Stage 7] Firebase ID token refreshed for uid=$uid: tokenPresent=${tokenLen > 0}, tokenLength=$tokenLen")
            if (tokenResult.token.isNullOrBlank()) {
                return Result.failure(IllegalStateException("Authentication token is missing. Please sign in again."))
            }

            // Ensure Firestore transport is online
            runCatching { firestore.enableNetwork().await() }
                .onSuccess { Log.d(DIAG_TAG, "[Stage 7] firestore.enableNetwork() succeeded before registration") }
                .onFailure { Log.w(DIAG_TAG, "[Stage 7] enableNetwork() warning before registration: ${it.javaClass.name}: ${it.message}", it) }

            // If this UID already has a saved profile on the server, load and return it instead of creating a duplicate.
            currentOp = OperationType.GET
            currentStepPath = "users/$uid"
            val existingServerUser = runCatching {
                withTimeoutOrNull(3_500L) {
                    firestore.collection("users").document(uid).get(Source.SERVER).await()
                }
            }.getOrNull()
            if (existingServerUser != null && existingServerUser.exists()) {
                Log.i(DIAG_TAG, "[Stage 7] Existing account found on server for users/$uid — restoring saved profile.")
                val existingAccount = mapUserDoc(uid, existingServerUser)
                saveCachedAccount(existingAccount)
                clearPendingSignupDraft()
                return Result.success(existingAccount)
            }
            val existingRestUser = restClient?.getDocument("users/$uid")?.getOrNull()
            if (existingRestUser != null) {
                Log.i(DIAG_TAG, "[Stage 7-REST] Existing account found on server for users/$uid — restoring saved profile.")
                val existingAccount = mapUserData(uid, existingRestUser)
                saveCachedAccount(existingAccount)
                clearPendingSignupDraft()
                return Result.success(existingAccount)
            }

            // Require trusted backend for HRY-XXXXXXXX minting & atomic profile creation.
            // Never silently fall back to insecure client-side ID creation.
            val bridge = backendBridge
            if (bridge == null || !bridge.isConfigured) {
                val missingDetails = BackendFailureDetails(
                    category = BackendFailureCategory.CONFIG_MISSING,
                    path = BACKEND_REGISTER_PROFILE_PATH,
                    backendErrorCode = "HIRAYA_API_BASE_URL_MISSING",
                    sanitizedDetail = "HIRAYA_API_BASE_URL is not configured"
                )
                StartupDiagnostics.recordBackendDiagnostic(
                    stage = "Stage 7-Backend",
                    detail = formatBackendDiagnosticSummary(missingDetails),
                    context = context
                )
                Log.w(
                    DIAG_TAG,
                    "[Stage 7-Backend] Profile creation blocked for uid=$uid: trusted backend (HIRAYA_API_BASE_URL) is not configured."
                )
                return Result.failure(IllegalStateException(REGISTRATION_UNAVAILABLE_MESSAGE))
            }

            currentOp = OperationType.CREATE
            currentStepPath = BACKEND_REGISTER_PROFILE_PATH
            val payload = JSONObject().apply {
                put("displayName", cleanDisplayName)
                put("username", cleanUsername)
                put("allowAutoUsernameSuffix", allowAutoUsernameSuffix)
                if (cleanGender.isNotBlank()) put("gender", cleanGender)
                if (cleanBirthdateIso.isNotBlank()) put("birthdate", cleanBirthdateIso)
                if (resolvedAge != null) put("age", resolvedAge)
                put("bio", cleanBio)
                put("country", cleanCountry)
                put("city", cleanCity)
                if (cleanAvatar.isNotBlank()) put("profilePicture", cleanAvatar)
            }
            val backendRes = bridge.postJson(BACKEND_REGISTER_PROFILE_PATH, payload)
            if (backendRes.isFailure) {
                val cause = backendRes.exceptionOrNull()
                val mappedError = recordAndMapBackendRegistrationFailure(
                    cause = cause,
                    context = context,
                    path = BACKEND_REGISTER_PROFILE_PATH
                )
                val failure = (cause as? BackendBridgeException)?.failure
                    ?: BackendBridgeClient.classifyException(cause, BACKEND_REGISTER_PROFILE_PATH).failure
                Log.w(
                    DIAG_TAG,
                    "[Stage 7-Backend] Trusted backend registration failed for uid=$uid: ${formatBackendDiagnosticSummary(failure)}"
                )
                return Result.failure(mappedError)
            }

            val body = backendRes.getOrNull()
            val mintedId = body?.optString("hirayaId", "")?.trim().orEmpty()
            Log.i(
                DIAG_TAG,
                "[Stage 7-Backend] Trusted backend registered profile for uid=$uid, hirayaId=${mintedId.ifBlank { "server-assigned" }}"
            )
            val serverSnap = runCatching {
                withTimeoutOrNull(4_000L) {
                    firestore.collection("users").document(uid).get(Source.SERVER).await()
                }
            }.getOrNull()
            if (serverSnap != null && serverSnap.exists()) {
                val created = mapUserDoc(uid, serverSnap)
                saveCachedAccount(created)
                clearPendingSignupDraft()
                return Result.success(created)
            }
            val restSnap = restClient?.getDocument("users/$uid")?.getOrNull()
            if (restSnap != null) {
                val created = mapUserData(uid, restSnap)
                saveCachedAccount(created)
                clearPendingSignupDraft()
                return Result.success(created)
            }
            Result.failure(IllegalStateException(REGISTRATION_SYNC_PENDING_MESSAGE))
        } catch (e: CancellationException) {
            Log.w(DIAG_TAG, "[Stage 7] completeProfile cancelled at step=$currentStepPath: ${e.message}", e)
            throw e
        } catch (e: Exception) {
            val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
            val authEx = FirestoreErrorHandler.unwrapAuthException(e)
            Log.e(
                DIAG_TAG,
                "[Stage 7] completeProfile failed at op=${currentOp.value} path=$currentStepPath: class=${e.javaClass.name}, fsCode=${fs?.code?.name}, authCode=${authEx?.errorCode}, msg=${e.message}",
                e
            )
            val msg = FirestoreErrorHandler.handle(e, currentOp, currentStepPath)
            Result.failure(IllegalStateException(msg, e))
        }
    }

    private suspend fun fetchServerDocOrNullOnTransientOffline(
        docRef: DocumentReference,
        path: String
    ): DocumentSnapshot? {
        try {
            return withTimeoutOrNull(4_000L) {
                docRef.get(Source.SERVER).await()
            } ?: throw FirebaseFirestoreException(
                "Timed out reading $path",
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
            val isTransient = fs?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                fs?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
            if (!isTransient) throw e
            Log.w(TAG, "Transient Firestore read failure on '$path': ${fs?.code?.name}: ${fs?.message}", e)
            runCatching { firestore.enableNetwork().await() }
        }
        Log.w(TAG, "Proceeding to atomic batch registration after transient read failure on '$path'")
        return null
    }

    private suspend fun commitBatchWithRetry(
        uid: String,
        restWrites: List<FirestoreRestWrite>,
        buildBatch: () -> WriteBatch
    ) {
        try {
            val batch = buildBatch()
            val committed = withTimeoutOrNull(6_000L) {
                batch.commit().await()
                true
            }
            if (committed == true) return
            Log.w(TAG, "gRPC batch commit timed out for users/$uid after 6s — attempting Firestore REST API commit.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
            val isTransient = fs?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                fs?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
            if (!isTransient) throw e
            Log.w(TAG, "Transient Firestore commit failure for users/$uid: ${fs?.code?.name}: ${fs?.message} — attempting REST fallback.", e)
            runCatching { firestore.enableNetwork().await() }
        }

        val rest = restClient
        if (rest != null) {
            val restRes = rest.commit(restWrites)
            if (restRes.isSuccess) return
            throw restRes.exceptionOrNull() ?: FirebaseFirestoreException(
                "Registration commit failed over REST API.",
                FirebaseFirestoreException.Code.UNAVAILABLE
            )
        }
        throw FirebaseFirestoreException(
            "Registration write timed out (Firestore gRPC stream did not respond).",
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
        )
    }

    suspend fun updatePresence(uid: String, isOnline: Boolean) {
        if (uid.isBlank()) return
        try {
            val dirRef = firestore.collection("memberDirectory").document(uid)
            val dirSnap = dirRef.get().await()
            if (dirSnap.exists()) {
                dirRef.update(
                    mapOf(
                        "isOnline" to isOnline,
                        "lastActive" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (_: Exception) {
            // Non-fatal presence update
        }
    }

    suspend fun syncFcmToken(uid: String, pushEnabled: Boolean? = null): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Sign in required."))
        return try {
            val token = runCatching {
                withTimeoutOrNull(4_000L) {
                    FirebaseMessaging.getInstance().token.await().trim()
                }
            }.getOrNull().orEmpty()

            val userRef = firestore.collection("users").document(uid)
            val grpcSnap = withTimeoutOrNull(4_000L) {
                runCatching { userRef.get().await() }.getOrNull()
            }

            val existingTokensRaw: List<*>?
            val existingPrefsRaw: Map<*, *>?
            if (grpcSnap != null) {
                if (!grpcSnap.exists()) return Result.success(Unit)
                existingTokensRaw = grpcSnap.get("fcmTokens") as? List<*>
                existingPrefsRaw = grpcSnap.get("notificationPrefs") as? Map<*, *>
            } else {
                val restDoc = restClient?.getDocument("users/$uid")?.getOrNull()
                    ?: return Result.success(Unit)
                existingTokensRaw = restDoc["fcmTokens"] as? List<*>
                existingPrefsRaw = restDoc["notificationPrefs"] as? Map<*, *>
            }

            val existingTokens = existingTokensRaw
                ?.mapNotNull { it as? String }
                ?.filter { it.isNotBlank() && it != token }
                .orEmpty()
            val nextTokens = if (token.isNotBlank()) {
                (listOf(token) + existingTokens).take(5)
            } else {
                existingTokens.take(5)
            }

            val existingPrefs = existingPrefsRaw ?: emptyMap<Any, Any>()
            val nextPrefs = mapOf(
                "groupChat" to (existingPrefs["groupChat"] as? Boolean ?: true),
                "directMessages" to (existingPrefs["directMessages"] as? Boolean ?: true),
                "announcements" to (existingPrefs["announcements"] as? Boolean ?: true),
                "pushEnabled" to (pushEnabled ?: (existingPrefs["pushEnabled"] as? Boolean ?: true))
            )

            val ts = FieldValue.serverTimestamp()
            val updateFields = mapOf(
                "fcmTokens" to nextTokens,
                "notificationPrefs" to nextPrefs,
                "updatedAt" to ts,
                "lastActive" to ts
            )
            val acked = try {
                withTimeoutOrNull(4_000L) {
                    userRef.update(updateFields).await()
                    true
                } ?: false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
                val isTransient = fs?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                    fs?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                if (!isTransient) throw e
                false
            }
            if (!acked && restClient != null) {
                val restRes = restClient.commit(
                    listOf(
                        FirestoreRestWrite(
                            documentPath = "users/$uid",
                            fields = updateFields,
                            serverTimestampFields = listOf("updatedAt", "lastActive"),
                            requireExists = true,
                            updateMaskFields = listOf("fcmTokens", "notificationPrefs", "updatedAt", "lastActive")
                        )
                    )
                )
                if (restRes.isFailure) {
                    return Result.failure(
                        restRes.exceptionOrNull() ?: IllegalStateException("Unable to sync notification settings.")
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to sync FCM token", e)
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "users/$uid"), e))
        }
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            clearCachedAccount()
            clearPendingSignupDraft()
            val uid = auth.currentUser?.uid
            if (!uid.isNullOrBlank()) {
                updatePresence(uid, isOnline = false)
            }
            auth.signOut()
            runCatching {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }

    private fun readCachedAccount(uid: String): UserAccount? {
        if (uid.isBlank()) return null
        return runCatching {
            val savedUid = accountCachePrefs.getString(KEY_CACHED_UID, null) ?: return null
            if (savedUid != uid) return null
            val raw = accountCachePrefs.getString(KEY_CACHED_JSON, null) ?: return null
            val json = JSONObject(raw)
            val hobbies = mutableListOf<String>()
            json.optJSONArray("hobbies")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { hobbies.add(it) }
                }
            }
            UserAccount(
                uid = uid,
                email = json.optString("email", ""),
                username = json.optString("username", ""),
                usernameLower = json.optString("usernameLower", ""),
                displayName = json.optString("displayName", ""),
                bigoId = json.optString("bigoId", ""),
                bigoIdLower = json.optString("bigoIdLower", ""),
                hirayaId = json.optString("hirayaId", ""),
                profilePicture = json.optString("profilePicture", ""),
                coverPhoto = json.optString("coverPhoto", ""),
                bio = json.optString("bio", ""),
                familyRole = json.optString("familyRole", "Member"),
                accountStatus = json.optString("accountStatus", "approved"),
                isMuted = json.optBoolean("isMuted", false),
                socialLinks = SocialLinks(
                    facebook = json.optString("sl_fb", ""),
                    tiktok = json.optString("sl_tt", ""),
                    instagram = json.optString("sl_ig", ""),
                    bigo = json.optString("sl_bg", "")
                ),
                notificationPrefs = NotificationPrefs(
                    groupChat = json.optBoolean("np_group", true),
                    directMessages = json.optBoolean("np_dm", true),
                    announcements = json.optBoolean("np_ann", true),
                    pushEnabled = json.optBoolean("np_push", false)
                ),
                vipLevel = json.optInt("vipLevel", 0),
                userLevel = json.optInt("userLevel", 1),
                xp = json.optInt("xp", 0),
                isVerifiedBadge = json.optBoolean("isVerifiedBadge", false),
                isCreatorBadge = json.optBoolean("isCreatorBadge", false),
                country = json.optString("country", "Philippines"),
                city = json.optString("city", ""),
                familyName = json.optString("familyName", ""),
                gender = json.optString("gender", ""),
                birthdate = json.optString("birthdate", ""),
                age = if (json.has("age") && !json.isNull("age")) json.optInt("age") else null,
                height = json.optString("height", ""),
                weight = json.optString("weight", ""),
                hobbies = hobbies,
                privacyPrefs = PrivacyPrefs(
                    showOnlineStatus = json.optBoolean("pp_online", true),
                    allowDmsFromEveryone = json.optBoolean("pp_dm", true),
                    showGiftsReceived = json.optBoolean("pp_gifts", true)
                )
            ).takeIf { it.username.isNotBlank() || it.displayName.isNotBlank() }
        }.getOrNull()
    }

    private fun saveCachedAccount(account: UserAccount) {
        if (account.uid.isBlank()) return
        runCatching {
            val avatarToCache = if (account.profilePicture.length <= 65536) account.profilePicture else ""
            val coverToCache = if (account.coverPhoto.length <= 65536) account.coverPhoto else ""
            val json = JSONObject().apply {
                put("email", account.email)
                put("username", account.username)
                put("usernameLower", account.usernameLower)
                put("displayName", account.displayName)
                put("bigoId", account.bigoId)
                put("bigoIdLower", account.bigoIdLower)
                put("hirayaId", account.hirayaId)
                put("profilePicture", avatarToCache)
                put("coverPhoto", coverToCache)
                put("bio", account.bio)
                put("familyRole", account.familyRole)
                put("accountStatus", account.accountStatus)
                put("isMuted", account.isMuted)
                put("sl_fb", account.socialLinks.facebook)
                put("sl_tt", account.socialLinks.tiktok)
                put("sl_ig", account.socialLinks.instagram)
                put("sl_bg", account.socialLinks.bigo)
                put("np_group", account.notificationPrefs.groupChat)
                put("np_dm", account.notificationPrefs.directMessages)
                put("np_ann", account.notificationPrefs.announcements)
                put("np_push", account.notificationPrefs.pushEnabled)
                put("vipLevel", account.vipLevel)
                put("userLevel", account.userLevel)
                put("xp", account.xp)
                put("isVerifiedBadge", account.isVerifiedBadge)
                put("isCreatorBadge", account.isCreatorBadge)
                put("country", account.country)
                put("city", account.city)
                put("familyName", account.familyName)
                put("gender", account.gender)
                put("birthdate", account.birthdate)
                if (account.age != null) put("age", account.age)
                put("height", account.height)
                put("weight", account.weight)
                put("hobbies", JSONArray(account.hobbies))
                put("pp_online", account.privacyPrefs.showOnlineStatus)
                put("pp_dm", account.privacyPrefs.allowDmsFromEveryone)
                put("pp_gifts", account.privacyPrefs.showGiftsReceived)
            }
            accountCachePrefs.edit()
                .putString(KEY_CACHED_UID, account.uid)
                .putString(KEY_CACHED_JSON, json.toString())
                .apply()
        }
    }

    private fun clearCachedAccount() {
        runCatching {
            accountCachePrefs.edit()
                .remove(KEY_CACHED_UID)
                .remove(KEY_CACHED_JSON)
                .apply()
        }
    }

    private fun sanitizeImage(raw: String, maxLen: Int): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("https://") && trimmed.length <= maxLen) return trimmed
        if (trimmed.startsWith("data:image/") && trimmed.length >= 22 && trimmed.length <= maxLen) {
            return trimmed
        }
        return ""
    }

    private fun mapUserDoc(uid: String, snap: DocumentSnapshot): UserAccount {
        return mapUserData(uid, snap.data.orEmpty())
    }

    private fun mapUserData(uid: String, data: Map<String, Any?>): UserAccount {
        val socialMap = data["socialLinks"] as? Map<*, *> ?: emptyMap<Any, Any>()
        val notifMap = data["notificationPrefs"] as? Map<*, *> ?: emptyMap<Any, Any>()
        val privMap = data["privacyPrefs"] as? Map<*, *> ?: emptyMap<Any, Any>()
        val hobbiesList = (data["hobbies"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val blockedList = (data["blockedUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val fcmList = (data["fcmTokens"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        return UserAccount(
            uid = uid,
            email = data["email"] as? String ?: "",
            username = data["username"] as? String ?: "",
            usernameLower = data["usernameLower"] as? String ?: "",
            displayName = data["displayName"] as? String ?: "",
            bigoId = data["bigoId"] as? String ?: "",
            bigoIdLower = data["bigoIdLower"] as? String ?: "",
            hirayaId = data["hirayaId"] as? String ?: "",
            profilePicture = data["profilePicture"] as? String ?: "",
            coverPhoto = data["coverPhoto"] as? String ?: "",
            bio = data["bio"] as? String ?: "",
            familyRole = data["familyRole"] as? String ?: "Member",
            accountStatus = data["accountStatus"] as? String ?: "approved",
            isMuted = data["isMuted"] as? Boolean ?: false,
            socialLinks = SocialLinks(
                facebook = socialMap["facebook"] as? String ?: "",
                tiktok = socialMap["tiktok"] as? String ?: "",
                instagram = socialMap["instagram"] as? String ?: "",
                bigo = socialMap["bigo"] as? String ?: ""
            ),
            notificationPrefs = NotificationPrefs(
                groupChat = notifMap["groupChat"] as? Boolean ?: true,
                directMessages = notifMap["directMessages"] as? Boolean ?: true,
                announcements = notifMap["announcements"] as? Boolean ?: true,
                pushEnabled = notifMap["pushEnabled"] as? Boolean ?: false
            ),
            fcmTokens = fcmList,
            blockedUids = blockedList,
            vipLevel = (data["vipLevel"] as? Number)?.toInt() ?: 0,
            userLevel = (data["userLevel"] as? Number)?.toInt() ?: 1,
            xp = (data["xp"] as? Number)?.toInt() ?: 0,
            isVerifiedBadge = data["isVerifiedBadge"] as? Boolean ?: false,
            isCreatorBadge = data["isCreatorBadge"] as? Boolean ?: false,
            country = data["country"] as? String ?: "Philippines",
            city = data["city"] as? String ?: "",
            familyName = data["familyName"] as? String ?: "",
            gender = data["gender"] as? String ?: "",
            birthdate = data["birthdate"] as? String ?: "",
            age = (data["age"] as? Number)?.toInt(),
            height = data["height"] as? String ?: "",
            weight = data["weight"] as? String ?: "",
            hobbies = hobbiesList,
            privacyPrefs = PrivacyPrefs(
                showOnlineStatus = privMap["showOnlineStatus"] as? Boolean ?: true,
                allowDmsFromEveryone = privMap["allowDmsFromEveryone"] as? Boolean ?: true,
                showGiftsReceived = privMap["showGiftsReceived"] as? Boolean ?: true
            ),
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp,
            lastActive = data["lastActive"] as? Timestamp
        )
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
