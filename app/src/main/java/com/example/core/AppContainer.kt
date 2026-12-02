package com.example.core

import android.content.Context
import com.example.R
import com.example.data.repository.AdminRepository
import com.example.data.repository.AiModerationRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.BackendBridgeClient
import com.example.data.repository.CommunityRepository
import com.example.data.repository.DiscoveryLiveRepository
import com.example.data.repository.EconomyRepository
import com.example.data.repository.GlobalRankingRepository
import com.example.data.repository.MediaUploadRepository
import com.example.data.repository.RoomDailyTaskRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val auth: FirebaseAuth = FirebaseAuth.getInstance()

    // Always bind to the named Firestore database ID from firebase_applet_config.xml
    val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
        appContext.getString(R.string.firestore_database_id)
    ).apply {
        runCatching {
            val cacheBytes = if (DevicePerformance.isLowEndDevice(appContext)) {
                25L * 1024L * 1024L
            } else {
                50L * 1024L * 1024L
            }
            firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(
                    PersistentCacheSettings.newBuilder()
                        .setSizeBytes(cacheBytes)
                        .build()
                )
                .build()
        }
    }

    val backendBridge = BackendBridgeClient(auth = auth)
    val firestoreRestClient = FirestoreRestClient(
        context = appContext,
        auth = auth,
        firestore = firestore,
        httpClient = backendBridge.httpClient
    )
    val mediaUploadRepository = MediaUploadRepository(
        context = appContext,
        backendBridge = backendBridge
    )
    val liveKitController = LiveKitRoomController(
        appContext = appContext,
        backendBridge = backendBridge
    )
    val authRepository = AuthRepository(
        context = appContext,
        auth = auth,
        firestore = firestore,
        restClient = firestoreRestClient
    )
    val communityRepository = CommunityRepository(
        auth = auth,
        firestore = firestore,
        restClient = firestoreRestClient
    )
    val discoveryLiveRepository = DiscoveryLiveRepository(
        context = appContext,
        auth = auth,
        firestore = firestore,
        backendBridge = backendBridge,
        restClient = firestoreRestClient
    )
    val economyRepository = EconomyRepository(
        context = appContext,
        auth = auth,
        firestore = firestore,
        backendBridge = backendBridge
    )
    val aiModerationRepository = AiModerationRepository(
        auth = auth,
        firestore = firestore,
        backendBridge = backendBridge
    )
    val adminRepository = AdminRepository(
        auth = auth,
        firestore = firestore
    )
    val roomDailyTaskRepository = RoomDailyTaskRepository(
        auth = auth,
        firestore = firestore,
        backendBridge = backendBridge
    )
    val globalRankingRepository = GlobalRankingRepository(
        context = appContext,
        auth = auth,
        firestore = firestore,
        backendBridge = backendBridge
    )
}
