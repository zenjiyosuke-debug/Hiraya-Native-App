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
import com.example.core.FirestoreErrorHandler
import com.example.core.OperationType
import com.example.data.model.NotificationPrefs
import com.example.data.model.PrivacyPrefs
import com.example.data.model.SocialLinks
import com.example.data.model.UserAccount
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlin.random.Random

sealed interface AuthResult {
    data class Success(val user: FirebaseUser) : AuthResult
    data object Cancelled : AuthResult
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
    private val firestore: FirebaseFirestore
) {
    private val credentialManager by lazy { CredentialManager.create(context) }

    companion object {
        private const val TAG = "HirayaAuthRepo"
        const val BOOTSTRAPPED_ADMIN_EMAIL = "markanthonydelmundo20@gmail.com"
        private val USERNAME_RE = Regex("^[a-z0-9_.]{3,32}$")
        private val BIGO_ID_RE = Regex("^[a-z0-9_.\\-]{2,64}$")
    }

    fun observeAuthUser(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun observeAccount(uid: String): Flow<AccountStreamState> = callbackFlow {
        if (uid.isBlank()) {
            trySend(AccountStreamState.Unauthenticated)
            close()
            return@callbackFlow
        }
        val docRef = firestore.collection("users").document(uid)
        val reg = docRef.addSnapshotListener { snap, error ->
            if (error != null) {
                val msg = FirestoreErrorHandler.handle(error, OperationType.GET, "users/$uid")
                trySend(AccountStreamState.Error(msg))
                return@addSnapshotListener
            }
            val currentUser = auth.currentUser
            if (currentUser == null) {
                trySend(AccountStreamState.Unauthenticated)
                return@addSnapshotListener
            }
            if (snap == null || !snap.exists()) {
                trySend(AccountStreamState.NeedsProfile(currentUser))
                return@addSnapshotListener
            }
            val account = mapUserDoc(uid, snap)
            trySend(AccountStreamState.Ready(account))
        }
        awaitClose { reg.remove() }
    }.catch { error ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(error)) throw error
        emit(AccountStreamState.Error(FirestoreErrorHandler.toFriendlyMessage(error)))
    }

    suspend fun signInWithGoogleInteractive(activityContext: Context): AuthResult {
        return try {
            val serverClientId = context.getString(R.string.default_web_client_id)
            val googleOption = GetSignInWithGoogleOption.Builder(serverClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()
            val promptContext = activityContext.findActivity() ?: activityContext
            val result = credentialManager.getCredential(
                context = promptContext,
                request = request
            )
            handleGoogleCredential(result.credential)
        } catch (e: GetCredentialCancellationException) {
            Log.w(
                "Auth",
                "Google Sign-In cancelled or dismissed (check SHA-1 registration): type=${e.type}, msg=${e.message}",
                e
            )
            AuthResult.Cancelled
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credential available on device", e)
            AuthResult.Error("No Google account found on this device. Add a Google account in device Settings.")
        } catch (e: GetCredentialException) {
            Log.e(TAG, "CredentialManager error during Google Sign-In: type=${e.type}, msg=${e.message}", e)
            AuthResult.Error(e.localizedMessage ?: "Unable to sign in with Google.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected sign-in error", e)
            AuthResult.Error(e.localizedMessage ?: "Sign-in failed. Please try again.")
        }
    }

    suspend fun attemptSilentGoogleSignIn(activityContext: Context): AuthResult? {
        if (auth.currentUser != null) return null
        return try {
            val serverClientId = context.getString(R.string.default_web_client_id)
            val option = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(serverClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val promptContext = activityContext.findActivity() ?: activityContext
            val result = credentialManager.getCredential(
                context = promptContext,
                request = request
            )
            handleGoogleCredential(result.credential)
        } catch (_: GetCredentialCancellationException) {
            null
        } catch (_: NoCredentialException) {
            null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun handleGoogleCredential(credential: androidx.credentials.Credential): AuthResult {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = auth.signInWithCredential(firebaseCred).await()
            val fbUser = authResult.user
                ?: return AuthResult.Error("Firebase sign-in returned no user.")
            return AuthResult.Success(fbUser)
        }
        return AuthResult.Error("Unsupported credential type returned.")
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
        val email = fbUser.email?.trim().takeIf { !it.isNullOrBlank() && it.length >= 3 }
            ?: "${uid.take(12)}@hiraya.app"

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

        val generatedBigoId = "100${Random.nextInt(100000, 999999)}"
        val cleanBigoId = rawBigoId.trim().ifBlank { generatedBigoId }.take(64)
        val bigoIdLower = cleanBigoId.lowercase()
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

        return try {
            val usernameSnap = firestore.collection("usernames").document(usernameLower).get().await()
            if (usernameSnap.exists() && usernameSnap.getString("uid") != uid) {
                return Result.failure(IllegalStateException("That @username is already taken."))
            }
            val bigoSnap = firestore.collection("bigoIds").document(bigoIdLower).get().await()
            if (bigoSnap.exists() && bigoSnap.getString("uid") != uid) {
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

            val batch = firestore.batch()
            if (!usernameSnap.exists()) {
                batch.set(
                    firestore.collection("usernames").document(usernameLower),
                    mapOf("uid" to uid, "username" to cleanUsername, "createdAt" to ts)
                )
            }
            if (!bigoSnap.exists()) {
                batch.set(
                    firestore.collection("bigoIds").document(bigoIdLower),
                    mapOf("uid" to uid, "bigoId" to cleanBigoId, "createdAt" to ts, "updatedAt" to ts)
                )
            }
            batch.set(firestore.collection("users").document(uid), userPayload)
            batch.set(firestore.collection("memberDirectory").document(uid), directoryPayload)
            batch.set(
                firestore.collection("wallets").document(uid),
                mapOf(
                    "uid" to uid,
                    "diamondBalance" to 0,
                    "earningsDiamonds" to 0,
                    "totalRecharged" to 0,
                    "totalSpent" to 0
                )
            )
            batch.commit().await()

            val snap = firestore.collection("users").document(uid).get().await()
            Result.success(mapUserDoc(uid, snap))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handle(e, OperationType.CREATE, "users/$uid")
            Result.failure(IllegalStateException(msg, e))
        }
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
            val token = FirebaseMessaging.getInstance().token.await().trim()
            val userRef = firestore.collection("users").document(uid)
            val snap = userRef.get().await()
            if (!snap.exists()) return Result.success(Unit)

            val existingTokens = (snap.get("fcmTokens") as? List<*>)
                ?.mapNotNull { it as? String }
                ?.filter { it.isNotBlank() && it != token }
                .orEmpty()
            val nextTokens = if (token.isNotBlank()) {
                (listOf(token) + existingTokens).take(5)
            } else {
                existingTokens.take(5)
            }

            val existingPrefs = snap.get("notificationPrefs") as? Map<*, *> ?: emptyMap<Any, Any>()
            val nextPrefs = mapOf(
                "groupChat" to (existingPrefs["groupChat"] as? Boolean ?: true),
                "directMessages" to (existingPrefs["directMessages"] as? Boolean ?: true),
                "announcements" to (existingPrefs["announcements"] as? Boolean ?: true),
                "pushEnabled" to (pushEnabled ?: (existingPrefs["pushEnabled"] as? Boolean ?: true))
            )

            val ts = FieldValue.serverTimestamp()
            userRef.update(
                mapOf(
                    "fcmTokens" to nextTokens,
                    "notificationPrefs" to nextPrefs,
                    "updatedAt" to ts,
                    "lastActive" to ts
                )
            ).await()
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
        val data = snap.data.orEmpty()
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

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
