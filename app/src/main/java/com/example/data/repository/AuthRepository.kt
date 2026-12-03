package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.MutableContextWrapper
import android.util.Base64
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.core.FirestoreErrorHandler
import com.example.core.FirestoreRestClient
import com.example.core.FirestoreRestWrite
import com.example.core.OperationType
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
import java.security.SecureRandom
import kotlin.random.Random

sealed interface AuthResult {
    data class Success(val user: FirebaseUser) : AuthResult
    data class Cancelled(val type: String = "", val reason: String? = null) : AuthResult
    data class Error(val message: String) : AuthResult
}

sealed interface AccountStreamState {
    data object Loading : AccountStreamState
    data object Unauthenticated : AccountStreamState
    data class NeedsProfile(val firebaseUser: FirebaseUser) : AccountStreamState
    data class Ready(val account: UserAccount) : AccountStreamState
    data class Error(val message: String) : AccountStreamState
}

class AuthRepository(
    private val context: Context,
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val restClient: FirestoreRestClient? = null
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
        private val USERNAME_RE = Regex("^[a-z0-9_.]{3,32}$")
        private val BIGO_ID_RE = Regex("^[a-z0-9_.\\-]{2,64}$")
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
                                trySend(AccountStreamState.NeedsProfile(currentUser))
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
                                Log.i(DIAG_TAG, "[Stage 6-REST] users/$uid confirmed missing on server -> emitting NeedsProfile(uid=${latestUser.uid})")
                                clearCachedAccount()
                                trySend(AccountStreamState.NeedsProfile(latestUser))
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
                Log.i(DIAG_TAG, "[Stage 6] users/$uid does not exist -> emitting NeedsProfile(uid=${currentUser.uid})")
                clearCachedAccount()
                trySend(AccountStreamState.NeedsProfile(currentUser))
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
            val wrappedContext = MutableContextWrapper(activity)
            val activeCredentialManager = CredentialManager.create(wrappedContext)
            val nonce = generateSecureNonce()
            Log.i(
                DIAG_TAG,
                "[Stage 1] Starting interactive Google Sign-In: activity=${activity.javaClass.name}, finishing=${activity.isFinishing}, destroyed=${activity.isDestroyed}, webClientIdConfigured=${serverClientId.isNotBlank()}, webClientIdLength=${serverClientId.length}"
            )
            val googleOption = GetSignInWithGoogleOption.Builder(serverClientId)
                .setNonce(nonce)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()
            val result = activeCredentialManager.getCredential(
                context = wrappedContext,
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
            val wrappedContext = MutableContextWrapper(activity)
            val activeCredentialManager = CredentialManager.create(wrappedContext)
            Log.d(
                DIAG_TAG,
                "[Stage 1-Silent] Attempting silent Google Sign-In: activity=${activity.javaClass.name}, webClientIdConfigured=${serverClientId.isNotBlank()}"
            )
            val option = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(serverClientId)
                .setNonce(generateSecureNonce())
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val result = activeCredentialManager.getCredential(
                context = wrappedContext,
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
            AuthResult.Error("Firebase Auth failed [${e.errorCode}] (${e.javaClass.simpleName}): ${e.message ?: e.localizedMessage}")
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

    suspend fun completeProfile(
        displayName: String,
        rawUsername: String,
        rawBigoId: String,
        profilePictureDataUrl: String,
        bio: String,
        country: String,
        city: String
    ): Result<UserAccount> {
        val fbUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Sign in with Google first."))
        val uid = fbUser.uid
        val email = (fbUser.email?.trim().takeIf { !it.isNullOrBlank() && it.length >= 3 }
            ?: "${uid.take(12)}@hiraya.app").take(160)

        val cleanDisplayName = displayName.trim().take(60)
        if (cleanDisplayName.length < 2) {
            return Result.failure(IllegalArgumentException("Display name must be at least 2 characters."))
        }
        val cleanUsername = rawUsername.trim().take(32)
        val usernameLower = cleanUsername.lowercase()
        if (!USERNAME_RE.matches(usernameLower)) {
            return Result.failure(
                IllegalArgumentException("Username must be 3–32 chars using letters, numbers, '_' or '.'.")
            )
        }

        val hasExplicitBigoId = rawBigoId.trim().isNotBlank()
        var cleanBigoId = rawBigoId.trim().ifBlank { "100${Random.nextInt(100000, 999999)}" }.take(64)
        var bigoIdLower = cleanBigoId.lowercase()
        if (!BIGO_ID_RE.matches(bigoIdLower)) {
            return Result.failure(
                IllegalArgumentException("User ID must be 2–64 chars using letters, numbers, '_', '-', or '.'.")
            )
        }

        val cleanAvatar = sanitizeImage(profilePictureDataUrl.ifBlank { fbUser.photoUrl?.toString().orEmpty() }, 65536)
        val cleanBio = bio.trim().take(500)
        val cleanCountry = country.trim().ifBlank { "Philippines" }.take(80)
        val cleanCity = city.trim().take(80)
        val isBootstrapped = fbUser.isEmailVerified &&
            email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
        val assignedRole = if (isBootstrapped) "Owner" else "Member"

        var currentStepPath = "auth/idToken"
        var currentOp = OperationType.CREATE
        Log.i(
            DIAG_TAG,
            "[Stage 7] Starting completeProfile: uid=$uid, username=$usernameLower, bigoId=$bigoIdLower, hasAvatar=${cleanAvatar.isNotBlank()}"
        )
        return try {
            // Verify Google/Firebase ID token is active before touching Firestore
            val tokenResult = fbUser.getIdToken(true).await()
            val tokenLen = tokenResult.token?.length ?: 0
            Log.i(DIAG_TAG, "[Stage 7] Firebase ID token refreshed for uid=$uid: tokenPresent=${tokenLen > 0}, tokenLength=$tokenLen")
            if (tokenResult.token.isNullOrBlank()) {
                return Result.failure(IllegalStateException("Google authentication token is missing. Please sign in again."))
            }

            // Ensure Firestore transport is online after returning from Google Sign-In UI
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
                return Result.success(mapUserDoc(uid, existingServerUser))
            }
            val existingRestUser = restClient?.getDocument("users/$uid")?.getOrNull()
            if (existingRestUser != null) {
                Log.i(DIAG_TAG, "[Stage 7-REST] Existing account found on server for users/$uid — restoring saved profile.")
                return Result.success(mapUserData(uid, existingRestUser))
            }

            currentOp = OperationType.GET
            currentStepPath = "usernames/$usernameLower"
            val usernameSnap = fetchServerDocOrNullOnTransientOffline(
                firestore.collection("usernames").document(usernameLower),
                currentStepPath
            )
            if (usernameSnap != null && usernameSnap.exists()) {
                val existingOwner = usernameSnap.getString("uid")
                if (existingOwner != uid) {
                    return Result.failure(IllegalStateException("That @username is already taken."))
                }
                // users/{uid} create rules require !exists(usernames/{usernameLower}) && existsAfter(...).
                // Clear any orphaned reservation belonging to this UID before committing the atomic batch.
                runCatching {
                    firestore.collection("usernames").document(usernameLower).delete().await()
                }.onFailure {
                    Log.w(DIAG_TAG, "[Stage 7] Could not clear orphaned username reservation for $usernameLower", it)
                }
            }

            var bigoSnap: DocumentSnapshot? = null
            val maxBigoAttempts = if (hasExplicitBigoId) 1 else 5
            for (attempt in 0 until maxBigoAttempts) {
                currentStepPath = "bigoIds/$bigoIdLower"
                bigoSnap = fetchServerDocOrNullOnTransientOffline(
                    firestore.collection("bigoIds").document(bigoIdLower),
                    currentStepPath
                )
                if (bigoSnap == null || !bigoSnap.exists()) break
                if (hasExplicitBigoId) {
                    return Result.failure(IllegalStateException("That HIRAYA ID is already registered."))
                }
                cleanBigoId = "100${Random.nextInt(100000, 999999)}"
                bigoIdLower = cleanBigoId.lowercase()
            }
            if (bigoSnap != null && bigoSnap.exists()) {
                return Result.failure(IllegalStateException("That HIRAYA ID is already registered."))
            }

            val ts = FieldValue.serverTimestamp()
            val emptySocial = emptyMap<String, Any>()
            val defaultNotif = NotificationPrefs().toMap()
            val defaultPrivacy = PrivacyPrefs().toMap()

            val userPayload = mapOf(
                "uid" to uid,
                "email" to email,
                "username" to cleanUsername,
                "usernameLower" to usernameLower,
                "displayName" to cleanDisplayName,
                "bigoId" to cleanBigoId,
                "bigoIdLower" to bigoIdLower,
                "profilePicture" to cleanAvatar,
                "coverPhoto" to "",
                "bio" to cleanBio,
                "familyRole" to assignedRole,
                "accountStatus" to "approved",
                "isMuted" to false,
                "socialLinks" to emptySocial,
                "notificationPrefs" to defaultNotif,
                "fcmTokens" to emptyList<String>(),
                "blockedUids" to emptyList<String>(),
                "vipLevel" to 0,
                "userLevel" to 1,
                "xp" to 0,
                "isVerifiedBadge" to isBootstrapped,
                "isCreatorBadge" to isBootstrapped,
                "country" to cleanCountry,
                "city" to cleanCity,
                "familyName" to "HIRAYA",
                "privacyPrefs" to defaultPrivacy,
                "createdAt" to ts,
                "updatedAt" to ts,
                "lastActive" to ts
            )

            val directoryPayload = mapOf(
                "uid" to uid,
                "username" to cleanUsername,
                "usernameLower" to usernameLower,
                "displayName" to cleanDisplayName,
                "bigoId" to cleanBigoId,
                "bigoIdLower" to bigoIdLower,
                "profilePicture" to cleanAvatar,
                "coverPhoto" to "",
                "bio" to cleanBio,
                "familyRole" to assignedRole,
                "accountStatus" to "approved",
                "isMuted" to false,
                "socialLinks" to emptySocial,
                "isOnline" to true,
                "vipLevel" to 0,
                "userLevel" to 1,
                "xp" to 0,
                "isVerifiedBadge" to isBootstrapped,
                "isCreatorBadge" to isBootstrapped,
                "country" to cleanCountry,
                "city" to cleanCity,
                "familyName" to "HIRAYA",
                "createdAt" to ts,
                "updatedAt" to ts,
                "lastActive" to ts
            )

            currentOp = OperationType.CREATE
            currentStepPath = "users/$uid"
            val walletsPayload = mapOf(
                "uid" to uid,
                "diamondBalance" to 0,
                "earningsDiamonds" to 0,
                "totalRecharged" to 0,
                "totalSpent" to 0
            )
            val usernamePayload = mapOf("uid" to uid, "username" to cleanUsername, "createdAt" to ts)
            val bigoIdPayload = mapOf("uid" to uid, "bigoId" to cleanBigoId, "createdAt" to ts, "updatedAt" to ts)
            val restWrites = listOf(
                FirestoreRestWrite(
                    documentPath = "usernames/$usernameLower",
                    fields = usernamePayload,
                    serverTimestampFields = listOf("createdAt"),
                    requireExists = false
                ),
                FirestoreRestWrite(
                    documentPath = "bigoIds/$bigoIdLower",
                    fields = bigoIdPayload,
                    serverTimestampFields = listOf("createdAt", "updatedAt"),
                    requireExists = false
                ),
                FirestoreRestWrite(
                    documentPath = "users/$uid",
                    fields = userPayload,
                    serverTimestampFields = listOf("createdAt", "updatedAt", "lastActive"),
                    requireExists = false
                ),
                FirestoreRestWrite(
                    documentPath = "memberDirectory/$uid",
                    fields = directoryPayload,
                    serverTimestampFields = listOf("createdAt", "updatedAt", "lastActive"),
                    requireExists = false
                ),
                FirestoreRestWrite(
                    documentPath = "wallets/$uid",
                    fields = walletsPayload,
                    requireExists = false
                )
            )
            commitBatchWithRetry(uid, restWrites) {
                firestore.batch().apply {
                    set(firestore.collection("usernames").document(usernameLower), usernamePayload)
                    set(firestore.collection("bigoIds").document(bigoIdLower), bigoIdPayload)
                    set(firestore.collection("users").document(uid), userPayload)
                    set(firestore.collection("memberDirectory").document(uid), directoryPayload)
                    set(firestore.collection("wallets").document(uid), walletsPayload)
                }
            }

            Log.i(DIAG_TAG, "[Stage 7] Batch registration committed successfully for users/$uid")
            val snap = runCatching {
                withTimeoutOrNull(3_000L) {
                    firestore.collection("users").document(uid).get(Source.SERVER).await()
                }
            }.getOrNull() ?: runCatching {
                firestore.collection("users").document(uid).get(Source.CACHE).await()
            }.getOrNull()

            if (snap != null && snap.exists()) {
                Log.i(DIAG_TAG, "[Stage 7] Registration complete; verified users/$uid from Firestore (fromCache=${snap.metadata.isFromCache})")
                Result.success(mapUserDoc(uid, snap))
            } else {
                Log.w(DIAG_TAG, "[Stage 7] Registration batch committed for users/$uid, returning in-memory UserAccount fallback")
                Result.success(
                    UserAccount(
                        uid = uid,
                        email = email,
                        username = cleanUsername,
                        usernameLower = usernameLower,
                        displayName = cleanDisplayName,
                        bigoId = cleanBigoId,
                        bigoIdLower = bigoIdLower,
                        profilePicture = cleanAvatar,
                        bio = cleanBio,
                        familyRole = assignedRole,
                        accountStatus = "approved",
                        isMuted = false,
                        vipLevel = 0,
                        userLevel = 1,
                        xp = 0,
                        isVerifiedBadge = isBootstrapped,
                        isCreatorBadge = isBootstrapped,
                        country = cleanCountry,
                        city = cleanCity,
                        familyName = "HIRAYA"
                    )
                )
            }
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
            if (fs?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                val takenUsername = runCatching {
                    val s = firestore.collection("usernames").document(usernameLower).get(Source.SERVER).await()
                    s.exists() && s.getString("uid") != uid
                }.getOrDefault(false)
                if (takenUsername) {
                    return Result.failure(IllegalStateException("That @username is already taken."))
                }
                val takenBigoId = runCatching {
                    val s = firestore.collection("bigoIds").document(bigoIdLower).get(Source.SERVER).await()
                    s.exists() && s.getString("uid") != uid
                }.getOrDefault(false)
                if (takenBigoId) {
                    return Result.failure(IllegalStateException("That HIRAYA ID is already registered."))
                }
            }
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

    private fun generateSecureNonce(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
