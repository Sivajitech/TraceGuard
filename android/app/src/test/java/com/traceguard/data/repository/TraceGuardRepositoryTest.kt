package com.traceguard.data.repository

import com.traceguard.core.network.ApiClientFactory
import com.traceguard.core.network.ApiConfigurationException
import com.traceguard.domain.model.ApiFailure
import com.traceguard.domain.model.ApiResult
import com.traceguard.domain.model.IncidentResolution
import com.traceguard.domain.model.LatestLocation
import com.traceguard.domain.model.Location
import com.traceguard.domain.model.LocationSubmission
import com.traceguard.domain.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TraceGuardRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: TraceGuardRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val authRepository = mockk<AuthRepository>()
        coEvery { authRepository.accessTokenOrNull() } returns "unit-test-token"
        repository = TraceGuardRepositoryImpl(
            ApiClientFactory(authRepository, server.url("/").toString()),
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun deviceListUsesBackendPathAndBearerAuthorization() = runBlocking {
        server.enqueue(
            MockResponse().setBody(
                """{"devices":[{"id":"device-1","device_name":"Phone","status":"active","created_at":"2026-01-01T00:00:00Z"}]}""",
            ),
        )

        val result = repository.listDevices()
        val request = server.takeRequest()

        assertEquals("/api/v1/devices", request.path)
        assertEquals("Bearer unit-test-token", request.getHeader("Authorization"))
        assertTrue(result is ApiResult.Success)
    }

    @Test
    fun unauthorizedResponseMapsToExplicitFailure() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":{"code":"unauthorized"}}"""))

        val result = repository.listDevices()

        assertEquals(ApiResult.Failure(ApiFailure.Unauthorized), result)
    }

    @Test
    fun unreachableBackendMapsToNetworkFailure() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

        val result = repository.listDevices()

        assertEquals(ApiResult.Failure(ApiFailure.Network), result)
    }

    @Test
    fun missingBackendUrlIsReportedAndNonEmulatorHttpIsRejected() = runBlocking {
        val authRepository = mockk<AuthRepository>()
        val unconfigured = TraceGuardRepositoryImpl(ApiClientFactory(authRepository, ""))

        assertEquals(ApiResult.Failure(ApiFailure.NotConfigured), unconfigured.health())
        try {
            ApiClientFactory(authRepository, "http://example.com/").create()
            throw AssertionError("Non-emulator HTTP should be rejected.")
        } catch (_: ApiConfigurationException) {
            // Expected: cleartext is allowed only for the local debug emulator host.
        }
    }

    @Test
    fun deviceRegistrationUsesBackendRequestFieldsAndPath() = runBlocking {
        server.enqueue(
            MockResponse().setBody(
                """{"id":"server-device-id","device_name":"My phone","status":"active","created_at":"2026-01-01T00:00:00Z"}""",
            ),
        )

        val result = repository.registerDevice(
            com.traceguard.domain.model.DeviceRegistration(
                name = "My phone",
                model = "Pixel",
                appVersion = "1.0.0",
            ),
        )
        val request = server.takeRequest()

        assertEquals("/api/v1/devices", request.path)
        assertEquals("POST", request.method)
        assertEquals(
            """{"device_name":"My phone","platform":"android","device_model":"Pixel","app_version":"1.0.0"}""",
            request.body.readUtf8(),
        )
        assertTrue(result is ApiResult.Success)
    }

    @Test
    fun locationAndIncidentCallsUseRequiredBackendPathsAndHeaders() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"success":true,"location_id":"location-1","received_at":"2026-01-01T00:00:00Z"}"""))
        server.enqueue(MockResponse().setBody("""{"deleted_count":2}"""))
        server.enqueue(MockResponse().setBody("""{"incident_id":"incident-1","status":"open","device_status":"stolen","reported_at":"2026-01-01T00:00:00Z"}"""))
        server.enqueue(MockResponse().setBody("""{"incident_id":"incident-1","status":"resolved","device_status":"active"}"""))

        val locationResult = repository.submitLocation(
            deviceId = "device-1",
            location = LocationSubmission(
                latitude = 47.6,
                longitude = -122.3,
                accuracy = 8.0,
                batteryLevel = 75,
                source = "manual",
                recordedAt = "2026-01-01T00:00:00Z",
                idempotencyKey = "f9be8f54-15b8-4ed8-bd13-4cc7ece485f4",
            ),
        )
        val locationRequest = server.takeRequest()
        val deletionResult = repository.deleteLocationHistory("device-1")
        val deletionRequest = server.takeRequest()
        val incidentResult = repository.reportStolen("device-1", "Reported missing")
        val incidentRequest = server.takeRequest()
        val resolutionResult: ApiResult<IncidentResolution> = repository.resolveIncident("incident-1")
        val resolutionRequest = server.takeRequest()

        assertTrue(locationResult is ApiResult.Success)
        assertEquals("/api/v1/devices/device-1/locations", locationRequest.path)
        assertEquals("POST", locationRequest.method)
        assertEquals("f9be8f54-15b8-4ed8-bd13-4cc7ece485f4", locationRequest.getHeader("Idempotency-Key"))
        assertTrue(locationRequest.body.readUtf8().contains("\"battery_level\":75"))
        assertTrue(deletionResult is ApiResult.Success)
        assertEquals("/api/v1/devices/device-1/locations", deletionRequest.path)
        assertEquals("DELETE", deletionRequest.method)
        assertTrue(incidentResult is ApiResult.Success)
        assertEquals("/api/v1/devices/device-1/incidents", incidentRequest.path)
        assertTrue(incidentRequest.body.readUtf8().contains("\"incident_type\":\"stolen\""))
        assertTrue(resolutionResult is ApiResult.Success)
        assertEquals("/api/v1/incidents/incident-1", resolutionRequest.path)
        assertEquals("PATCH", resolutionRequest.method)
        assertEquals("resolved", resolutionRequest.getHeader("X-Confirmation"))
        assertTrue(resolutionRequest.body.readUtf8().contains("\"status\":\"resolved\""))
    }

    @Test
    fun healthLatestLocationAndHistoryUseBackendPathsAndQuery() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"status":"ok"}"""))
        server.enqueue(
            MockResponse().setBody(
                """{"device_id":"device-1","latitude":47.6,"longitude":-122.3,"accuracy":8.0,"recorded_at":"2026-01-01T00:00:00Z","age_seconds":5,"source":"manual"}""",
            ),
        )
        server.enqueue(
            MockResponse().setBody(
                """{"locations":[{"id":"location-1","latitude":47.6,"longitude":-122.3,"accuracy":8.0,"battery_level":75,"source":"manual","recorded_at":"2026-01-01T00:00:00Z","received_at":"2026-01-01T00:00:01Z"}]}""",
            ),
        )

        val health: ApiResult<com.traceguard.domain.model.BackendHealth> = repository.health()
        val healthRequest = server.takeRequest()
        val latest: ApiResult<LatestLocation> = repository.latestLocation("device-1")
        val latestRequest = server.takeRequest()
        val history: ApiResult<List<Location>> = repository.locationHistory("device-1", 25)
        val historyRequest = server.takeRequest()

        assertTrue(health is ApiResult.Success)
        assertEquals("/health", healthRequest.path)
        assertTrue(latest is ApiResult.Success)
        assertEquals("/api/v1/devices/device-1/locations/latest", latestRequest.path)
        assertTrue(history is ApiResult.Success)
        assertEquals("/api/v1/devices/device-1/locations?limit=25", historyRequest.path)
    }
}
