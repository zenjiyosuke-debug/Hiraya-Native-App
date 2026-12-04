package com.example

import android.app.Application
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.example.core.StartupDiagnostics
import com.example.data.repository.AuthRepository
import com.example.data.repository.BackendBridgeClient
import com.example.data.repository.BackendBridgeException
import com.example.data.repository.BackendFailureCategory
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM], application = HirayaApplication::class)
class RegistrationBackendDiagnosticsTest {

    private lateinit var app: Application
    private lateinit var firebaseAuth: FirebaseAuth

    private companion object {
        const val FAKE_ID_TOKEN = "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ1aWRfMTIzIiwiZW1haWwiOiJ0ZXN0QGV4YW1wbGUuY29tIn0.fakeSig999"
        const val REGISTER_PATH = "/api/auth/register-profile"
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(app).isEmpty()) {
            FirebaseApp.initializeApp(app)
        }
        firebaseAuth = FirebaseAuth.getInstance()
        StartupDiagnostics.clearAllForTesting(app)
        StartupDiagnostics.beginSession(app)
    }

    private fun createTestBridge(
        baseUrl: String = "https://hiraya-backend.example.test",
        token: String? = FAKE_ID_TOKEN,
        handler: (Interceptor.Chain) -> Response
    ): BackendBridgeClient {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain -> handler(chain) }
            .build()
        return BackendBridgeClient(
            auth = firebaseAuth,
            httpClient = client,
            baseUrlProvider = { baseUrl },
            authTokenProvider = { token }
        )
    }

    private fun httpResponse(
        chain: Interceptor.Chain,
        code: Int,
        body: String,
        contentType: String = "application/json"
    ): Response {
        return Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("HTTP $code")
            .body(body.toResponseBody(contentType.toMediaType()))
            .build()
    }

    private fun samplePayload(): JSONObject = JSONObject().apply {
        put("displayName", "Alice Santos")
        put("username", "alice_live")
        put("allowAutoUsernameSuffix", false)
        put("gender", "Female")
        put("birthdate", "2000-05-14")
    }

    @Test
    fun http400ValidationError_preservesStatusCodeCodeAndFriendlyMessage() = runBlocking {
        val bridge = createTestBridge { chain ->
            httpResponse(
                chain,
                400,
                """{"error":"Missing required field: gender","code":"VALIDATION_ERROR"}"""
            )
        }

        val res = bridge.postJson(REGISTER_PATH, samplePayload())
        assertTrue(res.isFailure)
        val ex = res.exceptionOrNull() as? BackendBridgeException
        assertNotNull(ex)
        assertEquals(BackendFailureCategory.VALIDATION_400, ex!!.failure.category)
        assertEquals(400, ex.failure.httpStatus)
        assertEquals("VALIDATION_ERROR", ex.failure.backendErrorCode)

        val mapped = AuthRepository.recordAndMapBackendRegistrationFailure(ex, context = app)
        assertTrue(mapped.message!!.contains("check your profile details", ignoreCase = true))
        assertTrue(mapped.message!!.contains("Missing required field: gender"))
        assertFalse(mapped.message!!.contains("temporarily unavailable", ignoreCase = true))

        StartupDiagnostics.flushPendingWrites()
        val snap = StartupDiagnostics.getSnapshot(app)
        val diag = snap.currentBackendDiagnostic.orEmpty()
        assertTrue(diag.contains("[Stage 7-Backend]"))
        assertTrue(diag.contains("category=http_400_validation"))
        assertTrue(diag.contains("httpStatus=400"))
        assertTrue(diag.contains("backendCode=VALIDATION_ERROR"))
    }

    @Test
    fun http401AuthenticationError_distinguishedFromServerUnavailable() = runBlocking {
        val bridge = createTestBridge { chain ->
            httpResponse(
                chain,
                401,
                """{"error":"Firebase ID token has expired","code":"AUTH_TOKEN_EXPIRED"}"""
            )
        }

        val res = bridge.postJson(REGISTER_PATH, samplePayload())
        val ex = res.exceptionOrNull() as BackendBridgeException
        assertEquals(BackendFailureCategory.AUTHENTICATION_401, ex.failure.category)
        assertEquals(401, ex.failure.httpStatus)
        assertEquals("AUTH_TOKEN_EXPIRED", ex.failure.backendErrorCode)
        assertFalse(ex.failure.isDeploymentProtection)

        val mapped = AuthRepository.recordAndMapBackendRegistrationFailure(ex, context = app)
        assertTrue(mapped.message!!.contains("sign in again", ignoreCase = true))

        val report = StartupDiagnostics.buildDiagnosticReport(app)
        assertTrue(report.contains("Backend Diagnostic: [Stage 7-Backend]"))
        assertTrue(report.contains("category=http_401_authentication"))
        assertTrue(report.contains("httpStatus=401"))
        assertTrue(report.contains("backendCode=AUTH_TOKEN_EXPIRED"))
    }

    @Test
    fun http403DeploymentAccessAndVercelSsoHtml_recordedClearlyWithFriendlyUserMessage() = runBlocking {
        val bridge = createTestBridge { chain ->
            httpResponse(
                chain,
                403,
                "<!doctype html><html><body>Authentication Required - vercel.com/sso-api Protected deployment</body></html>",
                contentType = "text/html"
            )
        }

        val res = bridge.postJson(REGISTER_PATH, samplePayload())
        val ex = res.exceptionOrNull() as BackendBridgeException
        assertEquals(BackendFailureCategory.ACCESS_DENIED_403, ex.failure.category)
        assertEquals(403, ex.failure.httpStatus)
        assertTrue(ex.failure.isHtmlResponse)
        assertTrue(ex.failure.isDeploymentProtection)
        assertEquals("VERCEL_DEPLOYMENT_PROTECTION", ex.failure.backendErrorCode)

        val mapped = AuthRepository.recordAndMapBackendRegistrationFailure(ex, context = app)
        assertEquals(AuthRepository.REGISTRATION_SERVER_ERROR_MESSAGE, mapped.message)

        val snap = StartupDiagnostics.getSnapshot(app)
        val diag = snap.currentBackendDiagnostic.orEmpty()
        assertTrue(diag.contains("category=http_403_deployment_access"))
        assertTrue(diag.contains("httpStatus=403"))
        assertTrue(diag.contains("backendCode=VERCEL_DEPLOYMENT_PROTECTION"))
        assertTrue(diag.contains("deploymentProtection=true"))
    }

    @Test
    fun http404MissingEndpoint_recordedAsNotFoundWithFriendlyMessage() = runBlocking {
        val bridge = createTestBridge { chain ->
            httpResponse(
                chain,
                404,
                "<!DOCTYPE html><html><title>404: NOT_FOUND</title></html>",
                contentType = "text/html"
            )
        }

        val res = bridge.postJson(REGISTER_PATH, samplePayload())
        val ex = res.exceptionOrNull() as BackendBridgeException
        assertEquals(BackendFailureCategory.NOT_FOUND_404, ex.failure.category)
        assertEquals(404, ex.failure.httpStatus)
        assertTrue(ex.failure.isHtmlResponse)
        assertEquals("HTTP_404_HTML", ex.failure.backendErrorCode)

        val mapped = AuthRepository.recordAndMapBackendRegistrationFailure(ex, context = app)
        assertEquals(AuthRepository.REGISTRATION_SERVER_ERROR_MESSAGE, mapped.message)

        val snap = StartupDiagnostics.getSnapshot(app)
        assertTrue(snap.currentBackendDiagnostic.orEmpty().contains("category=http_404_not_found"))
        assertTrue(snap.currentBackendDiagnostic.orEmpty().contains("httpStatus=404"))
        assertTrue(snap.recentTraceLines.any { it.contains("[STAGE_7_BACKEND]") && it.contains("http_404_not_found") })
    }

    @Test
    fun http409ConflictError_returnsActionableFriendlyConflictMessage() = runBlocking {
        val bridge = createTestBridge { chain ->
            httpResponse(
                chain,
                409,
                """{"error":"Username is already taken","code":"USERNAME_TAKEN"}"""
            )
        }

        val res = bridge.postJson(REGISTER_PATH, samplePayload())
        val ex = res.exceptionOrNull() as BackendBridgeException
        assertEquals(BackendFailureCategory.CONFLICT_409, ex.failure.category)
        assertEquals(409, ex.failure.httpStatus)
        assertEquals("USERNAME_TAKEN", ex.failure.backendErrorCode)

        val mapped = AuthRepository.recordAndMapBackendRegistrationFailure(ex, context = app)
        assertTrue(mapped.message!!.contains("username is already taken", ignoreCase = true))

        val diag = StartupDiagnostics.getSnapshot(app).currentBackendDiagnostic.orEmpty()
        assertTrue(diag.contains("category=http_409_conflict"))
        assertTrue(diag.contains("httpStatus=409"))
        assertTrue(diag.contains("backendCode=USERNAME_TAKEN"))
    }

    @Test
    fun http5xxServerErrors_preserveStatusCodeAndFriendlyUnavailableMessage() = runBlocking {
        val bridge = createTestBridge { chain ->
            httpResponse(
                chain,
                500,
                """{"error":"5 NOT_FOUND: database (default) does not exist","code":"FIRESTORE_DB_NOT_FOUND"}"""
            )
        }

        val res = bridge.postJson(REGISTER_PATH, samplePayload())
        val ex = res.exceptionOrNull() as BackendBridgeException
        assertEquals(BackendFailureCategory.SERVER_5XX, ex.failure.category)
        assertEquals(500, ex.failure.httpStatus)
        assertEquals("FIRESTORE_DB_NOT_FOUND", ex.failure.backendErrorCode)

        val mapped = AuthRepository.recordAndMapBackendRegistrationFailure(ex, context = app)
        assertEquals(AuthRepository.REGISTRATION_SERVER_ERROR_MESSAGE, mapped.message)

        val diag = StartupDiagnostics.getSnapshot(app).currentBackendDiagnostic.orEmpty()
        assertTrue(diag.contains("category=http_5xx_server"))
        assertTrue(diag.contains("httpStatus=500"))
        assertTrue(diag.contains("backendCode=FIRESTORE_DB_NOT_FOUND"))
    }

    @Test
    fun networkAndTimeoutFailures_distinguishedClearly() = runBlocking {
        val timeoutBridge = createTestBridge { _ ->
            throw SocketTimeoutException("Read timed out after 20000ms")
        }
        val timeoutRes = timeoutBridge.postJson(REGISTER_PATH, samplePayload())
        val timeoutEx = timeoutRes.exceptionOrNull() as BackendBridgeException
        assertEquals(BackendFailureCategory.TIMEOUT, timeoutEx.failure.category)
        assertEquals("TIMEOUT", timeoutEx.failure.backendErrorCode)
        val timeoutMapped = AuthRepository.recordAndMapBackendRegistrationFailure(timeoutEx, context = app)
        assertTrue(timeoutMapped.message!!.contains("timed out", ignoreCase = true))
        assertTrue(
            StartupDiagnostics.getSnapshot(app).currentBackendDiagnostic.orEmpty()
                .contains("category=network_timeout")
        )

        val dnsBridge = createTestBridge { _ ->
            throw UnknownHostException("Unable to resolve host hiraya-backend.example.test")
        }
        val dnsRes = dnsBridge.postJson(REGISTER_PATH, samplePayload())
        val dnsEx = dnsRes.exceptionOrNull() as BackendBridgeException
        assertEquals(BackendFailureCategory.NETWORK, dnsEx.failure.category)
        assertEquals("DNS_UNRESOLVED", dnsEx.failure.backendErrorCode)
        val dnsMapped = AuthRepository.recordAndMapBackendRegistrationFailure(dnsEx, context = app)
        assertTrue(dnsMapped.message!!.contains("internet connection", ignoreCase = true))
        assertTrue(
            StartupDiagnostics.getSnapshot(app).currentBackendDiagnostic.orEmpty()
                .contains("backendCode=DNS_UNRESOLVED")
        )

        val connectBridge = createTestBridge { _ ->
            throw ConnectException("Failed to connect")
        }
        val connectEx = connectBridge.postJson(REGISTER_PATH, samplePayload()).exceptionOrNull() as BackendBridgeException
        assertEquals(BackendFailureCategory.NETWORK, connectEx.failure.category)
        assertEquals("CONNECT_FAILED", connectEx.failure.backendErrorCode)
    }

    @Test
    fun diagnosticSanitization_redactsTokensPasswordsPrivateKeysEmailsAndDataUrls() = runBlocking {
        val rawPrivateKey = "-----BEGIN PRIVATE KEY-----MIIEvQIBADANBgkqhkiG9w0BAQE-----END PRIVATE KEY-----"
        val rawSecretPayload = """
            {"error":"Auth failed for alice@example.com with Bearer $FAKE_ID_TOKEN password=\"SuperSecret99\" idToken=$FAKE_ID_TOKEN key=$rawPrivateKey avatar=data:image/png;base64,iVBORw0KGgoAAAANSUhEUg==","code":"AUTH_ERR"}
        """.trimIndent()

        val bridge = createTestBridge { chain ->
            httpResponse(chain, 500, rawSecretPayload)
        }

        val res = bridge.postJson(REGISTER_PATH, samplePayload())
        val ex = res.exceptionOrNull() as BackendBridgeException
        AuthRepository.recordAndMapBackendRegistrationFailure(ex, context = app)
        StartupDiagnostics.flushPendingWrites()

        val report = StartupDiagnostics.buildDiagnosticReport(app)
        val diag = StartupDiagnostics.getSnapshot(app).currentBackendDiagnostic.orEmpty()

        listOf(
            FAKE_ID_TOKEN,
            "SuperSecret99",
            "MIIEvQIBADANBgkqhkiG9w0BAQE",
            "alice@example.com",
            "iVBORw0KGgoAAAANSUhEUg=="
        ).forEach { sensitive ->
            assertFalse("Sensitive string leaked in BackendBridgeException message", ex.message.orEmpty().contains(sensitive))
            assertFalse("Sensitive string leaked in diagnostic snapshot", diag.contains(sensitive))
            assertFalse("Sensitive string leaked in diagnostic report", report.contains(sensitive))
        }
        assertTrue(diag.contains("[REDACTED"))
    }

    @Test
    fun successfulBackendResponse_preservesNormalJsonParsingAndNoErrorDiagnostic() = runBlocking {
        val bridge = createTestBridge { chain ->
            httpResponse(
                chain,
                200,
                """{"ok":true,"hirayaId":"HRY-48291037","username":"alice_live"}"""
            )
        }

        val res = bridge.postJson(REGISTER_PATH, samplePayload())
        assertTrue(res.isSuccess)
        val json = res.getOrThrow()
        assertEquals("HRY-48291037", json.optString("hirayaId"))
        assertEquals("alice_live", json.optString("username"))

        val snap = StartupDiagnostics.getSnapshot(app)
        assertEquals(null, snap.currentBackendDiagnostic)
    }

    @Test
    fun backendDiagnostic_rollsOverToPreviousSessionOnRestart() {
        val failure = com.example.data.repository.BackendFailureDetails(
            category = BackendFailureCategory.NOT_FOUND_404,
            path = REGISTER_PATH,
            httpStatus = 404,
            backendErrorCode = "HTTP_404_HTML",
            sanitizedDetail = "HTML error page returned instead of JSON",
            isHtmlResponse = true
        )
        AuthRepository.recordAndMapBackendRegistrationFailure(
            cause = BackendBridgeException(failure, "Server returned HTTP 404"),
            context = app
        )
        StartupDiagnostics.flushPendingWrites()

        StartupDiagnostics.beginSession(app)
        StartupDiagnostics.flushPendingWrites()

        val relaunched = StartupDiagnostics.getSnapshot(app)
        assertEquals(null, relaunched.currentBackendDiagnostic)
        assertTrue(
            relaunched.previousBackendDiagnostic.orEmpty()
                .contains("[Stage 7-Backend]")
        )
        assertTrue(
            relaunched.previousBackendDiagnostic.orEmpty()
                .contains("httpStatus=404")
        )
    }
}
