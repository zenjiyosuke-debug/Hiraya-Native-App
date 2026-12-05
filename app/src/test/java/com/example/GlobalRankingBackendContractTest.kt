package com.example

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.GlobalRankCategory
import com.example.data.model.RankingPeriod
import com.example.data.repository.BackendBridgeClient
import com.example.data.repository.GlobalRankingRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM], application = HirayaApplication::class)
class GlobalRankingBackendContractTest {

    private lateinit var app: Application
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private companion object {
        const val FAKE_ID_TOKEN = "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJ1aWRfcmFuayJ9.sig"
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        if (network != null) {
            val caps = ShadowNetworkCapabilities.newInstance()
            shadowOf(caps).addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            shadowOf(cm).setNetworkCapabilities(network, caps)
        }
        if (FirebaseApp.getApps(app).isEmpty()) {
            FirebaseApp.initializeApp(app)
        }
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
    }

    private fun createRepo(
        handler: (Interceptor.Chain) -> Response
    ): GlobalRankingRepository {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain -> handler(chain) }
            .build()
        val bridge = BackendBridgeClient(
            auth = auth,
            httpClient = client,
            baseUrlProvider = { "https://hiraya-backend.example.test" },
            authTokenProvider = { FAKE_ID_TOKEN }
        )
        return GlobalRankingRepository(app, auth, firestore, bridge)
    }

    private fun jsonResponse(chain: Interceptor.Chain, code: Int, json: String): Response {
        return Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("HTTP $code")
            .body(json.toResponseBody("application/json".toMediaType()))
            .build()
    }

    @Test
    fun refreshFromBackend_sendsExactContractQueriesWithBearerAuthAndNeverMonthly() = runBlocking {
        val requestedUrls = mutableListOf<String>()
        val authHeaders = mutableListOf<String?>()

        val repo = createRepo { chain ->
            val req = chain.request()
            requestedUrls.add("${req.url.encodedPath}?${req.url.encodedQuery}")
            authHeaders.add(req.header("Authorization"))
            val cat = req.url.queryParameter("category") ?: "room"
            val per = req.url.queryParameter("period") ?: "daily"
            if (req.url.encodedPath == "/api/rankings/leaderboard") {
                jsonResponse(
                    chain,
                    200,
                    """{"ok":true,"category":"$cat","period":"$per","entries":[]}"""
                )
            } else {
                jsonResponse(
                    chain,
                    200,
                    """{"ok":true,"category":"$cat","period":"$per","snapshots":[],"totalCount":0}"""
                )
            }
        }

        for (cat in GlobalRankCategory.entries) {
            for (period in RankingPeriod.entries) {
                val res = repo.refreshFromBackendIfConfigured(cat, period)
                assertTrue(res.isSuccess)
            }
        }

        assertEquals(18, requestedUrls.size)
        for (cat in listOf("room", "popularity", "rich")) {
            for (per in listOf("hourly", "daily", "weekly")) {
                assertTrue(requestedUrls.contains("/api/rankings/leaderboard?category=$cat&period=$per"))
                assertTrue(requestedUrls.contains("/api/rankings/history?category=$cat&period=$per"))
            }
        }
        assertFalse(requestedUrls.any { it.contains("monthly") })
        assertTrue(authHeaders.all { it == "Bearer $FAKE_ID_TOKEN" })
        assertNull(repo.syncState.value.errorMessage)
        assertTrue(repo.backendSnapshots.value.isEmpty())
    }

    @Test
    fun parseSnapshotsJson_handlesEmptyBackendResponseWithoutInventingData() {
        val repo = createRepo { chain -> jsonResponse(chain, 200, "{}") }
        val emptyPayload = JSONObject(
            """{"ok":true,"category":"room","period":"hourly","snapshots":[],"totalCount":0}"""
        )

        val parsed = repo.parseSnapshotsJson(emptyPayload, GlobalRankCategory.ROOM, RankingPeriod.HOURLY)
        assertTrue(parsed.isEmpty())
    }

    @Test
    fun parseSnapshotsJson_handlesNullFieldsAndPopulatedSnapshotsSafely() {
        val repo = createRepo { chain -> jsonResponse(chain, 200, "{}") }
        val payload = JSONObject(
            """
            {
              "ok": true,
              "category": "popularity",
              "period": "weekly",
              "snapshots": [
                {
                  "id": "pop_weekly_2025-W24",
                  "category": "popularity",
                  "period": "weekly",
                  "periodKey": "2025-W24",
                  "periodLabel": null,
                  "startsAtMs": 1749427200000,
                  "endsAtMs": 1750032000000,
                  "winners": [
                    {
                      "rank": 1,
                      "entryType": "host",
                      "uid": "h_1",
                      "username": "luna",
                      "displayName": "Luna",
                      "hostUid": "h_1",
                      "hostName": "Luna",
                      "score": 1200,
                      "beansEarned": 1200
                    }
                  ],
                  "totalParticipants": 1,
                  "totalScore": 1200
                }
              ],
              "totalCount": 1
            }
            """.trimIndent()
        )

        val parsed = repo.parseSnapshotsJson(payload, GlobalRankCategory.POPULARITY, RankingPeriod.WEEKLY)
        assertEquals(1, parsed.size)
        val snap = parsed.single()
        assertEquals("pop_weekly_2025-W24", snap.id)
        assertEquals("weekly", snap.period)
        assertEquals("2025-W24", snap.periodKey)
        assertEquals("2025-W24", snap.periodLabel)
        assertEquals(1, snap.winners.size)
        assertEquals(1200, snap.winners.single().beansEarned)
    }

    @Test
    fun unsupportedTelemetryEndpoints_failGracefullyWithoutBreakingState() = runBlocking {
        val bridge = BackendBridgeClient(
            auth = auth,
            httpClient = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    jsonResponse(chain, 404, """{"error":"Not Found"}""")
                }
                .build(),
            baseUrlProvider = { "https://hiraya-backend.example.test" },
            authTokenProvider = { FAKE_ID_TOKEN }
        )
        val repo = GlobalRankingRepository(app, auth, firestore, bridge)

        // Best-effort local telemetry updates succeed even when backend endpoints return 404
        repo.emitWatchMinuteTelemetry("room_1", "uid_1")
        repo.emitHeartInteractionTelemetry("room_1", "uid_1")

        assertEquals(1, repo.roomTelemetry.value["room_1"]?.qualifiedWatchMinutes)
        assertEquals(1, repo.roomTelemetry.value["room_1"]?.genuineInteractions)
        assertNull(repo.syncState.value.errorMessage)
    }
}
