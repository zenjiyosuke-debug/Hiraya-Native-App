package com.example.core

import android.content.Context
import com.example.R
import com.example.data.repository.AdminRepository
import com.example.data.repository.AiModerationRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.BackendBridgeClient
import com.example.data.repository.BackendFailureCategory
import com.example.data.repository.CommunityRepository
import com.example.data.repository.DiscoveryLiveRepository
import com.example.data.repository.EconomyRepository
import com.example.data.repository.GlobalRankingRepository
import com.example.data.repository.MediaUploadRepository
import com.example.data.repository.RoomDailyTaskRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    companion object {
        @Volatile
        private var instance: AppContainer? = null

        fun getOrCreate(context: Context): AppContainer {
            return instance ?: synchronized(this) {
                instance ?: AppContainer(context.applicationContext).also { instance = it }
            }
        }
    }

    val appContext: Context = context.applicationContext

    init {
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            runCatching { FirebaseApp.initializeApp(appContext) }
        }
    }

    val sharedHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
        .dispatcher(
            Dispatcher().apply {
                maxRequests = 48
                maxRequestsPerHost = 16
            }
        )
        .eventListenerFactory(
            HirayaHttpEventListenerFactory { sample ->
                connectionManager.recordHttpTimingSample(sample)
                if (sample.bucket == ApiServiceBucket.CORE_BACKEND &&
                    (sample.totalMs >= 1_200L || !sample.succeeded)
                ) {
                    PerformanceMetricTracker.record(
                        category = "HTTP",
                        name = sample.path,
                        durationMs = sample.totalMs,
                        detail = "dns=${sample.dnsMs}ms conn=${sample.connectMs}ms tls=${sample.tlsMs}ms ttfb=${sample.ttfbMs}ms status=${sample.httpStatus ?: 0} ok=${sample.succeeded}",
                        context = appContext
                    )
                }
            }
        )
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun newSharedHttpClientBuilder(): OkHttpClient.Builder = sharedHttpClient.newBuilder()

    val networkMonitor: NetworkConnectivityMonitor by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        NetworkConnectivityMonitor.createAndroidMonitor(
            appContext = appContext,
            sharedHttpClient = sharedHttpClient
        )
    }

    val connectionManager: RealtimeConnectionManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        RealtimeConnectionManager()
    }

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

    val backendBridge = BackendBridgeClient(
        auth = auth,
        httpClient = sharedHttpClient,
        onApiTelemetry = { event ->
            val bucket = ServiceBucketClassifier.classifyBackendPath(event.path)
            if (event.succeeded) {
                connectionManager.recordApiSuccess(
                    latencyMs = event.latencyMs,
                    httpStatus = event.httpStatus,
                    serviceBucket = bucket
                )
            } else {
                val cat = event.failureCategory
                if (bucket == ApiServiceBucket.CORE_BACKEND && cat == BackendFailureCategory.NETWORK) {
                    networkMonitor.reportObservedNetworkFailure()
                }
                connectionManager.recordApiFailure(
                    latencyMs = event.latencyMs,
                    httpStatus = event.httpStatus,
                    isServerError = cat == BackendFailureCategory.SERVER_5XX,
                    isTimeout = cat == BackendFailureCategory.TIMEOUT,
                    isTransportError = cat == BackendFailureCategory.NETWORK,
                    reason = event.reason,
                    serviceBucket = bucket
                )
            }
        }
    )
    val firestoreRestClient = FirestoreRestClient(
        context = appContext,
        auth = auth,
        firestore = firestore,
        httpClient = sharedHttpClient,
        onTelemetry = { event ->
            if (event.succeeded) {
                connectionManager.recordApiSuccess(
                    latencyMs = event.latencyMs,
                    httpStatus = event.httpStatus,
                    serviceBucket = ApiServiceBucket.FIRESTORE_REST
                )
            } else {
                connectionManager.recordApiFailure(
                    latencyMs = event.latencyMs,
                    httpStatus = event.httpStatus,
                    isServerError = event.isServerError,
                    isTimeout = event.isTimeout,
                    isTransportError = event.isTransportError,
                    reason = event.reason,
                    serviceBucket = ApiServiceBucket.FIRESTORE_REST
                )
            }
        }
    )
    val authRepository = AuthRepository(
        context = appContext,
        auth = auth,
        firestore = firestore,
        restClient = firestoreRestClient,
        backendBridge = backendBridge,
        networkStateProvider = { networkMonitor.currentState }
    )
    val giftTransactionCoordinator: GiftTransactionCoordinator by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        GiftTransactionCoordinator(
            networkStateProvider = { networkMonitor.currentState }
        )
    }

    val messageDeliveryCoordinator: MessageDeliveryCoordinator by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        MessageDeliveryCoordinator()
    }

    val communityRepository: CommunityRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        CommunityRepository(
            auth = auth,
            firestore = firestore,
            restClient = firestoreRestClient,
            networkStateProvider = { networkMonitor.currentState }
        )
    }
    val discoveryLiveRepository: DiscoveryLiveRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DiscoveryLiveRepository(
            context = appContext,
            auth = auth,
            firestore = firestore,
            backendBridge = backendBridge,
            restClient = firestoreRestClient,
            networkStateProvider = { networkMonitor.currentState },
            connectionManager = connectionManager
        )
    }
    val economyRepository: EconomyRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        EconomyRepository(
            context = appContext,
            auth = auth,
            firestore = firestore,
            backendBridge = backendBridge,
            networkStateProvider = { networkMonitor.currentState }
        )
    }
    val globalRankingRepository: GlobalRankingRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        GlobalRankingRepository(
            context = appContext,
            auth = auth,
            firestore = firestore,
            backendBridge = backendBridge
        )
    }

    // Defer heavy WebRTC/LiveKit, Firebase AI, upload, and admin/task graphs until actually needed
    @Volatile
    private var liveKitInitialized = false

    val liveKitController: LiveKitRoomController by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        liveKitInitialized = true
        LiveKitRoomController(
            appContext = appContext,
            backendBridge = backendBridge,
            connectionManager = connectionManager,
            networkStateProvider = { networkMonitor.currentState }
        )
    }

    fun isLiveKitInitialized(): Boolean = liveKitInitialized

    val mediaUploadRepository: MediaUploadRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        MediaUploadRepository(
            context = appContext,
            backendBridge = backendBridge
        )
    }
    val aiModerationRepository: AiModerationRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AiModerationRepository(
            auth = auth,
            firestore = firestore,
            backendBridge = backendBridge
        )
    }
    val adminRepository: AdminRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AdminRepository(
            auth = auth,
            firestore = firestore
        )
    }
    val roomDailyTaskRepository: RoomDailyTaskRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        RoomDailyTaskRepository(
            auth = auth,
            firestore = firestore,
            backendBridge = backendBridge
        )
    }
}
