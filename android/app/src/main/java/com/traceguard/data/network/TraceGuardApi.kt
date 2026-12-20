package com.traceguard.data.network

import com.traceguard.data.network.model.DeviceListResponse
import com.traceguard.data.network.model.DeviceRegistrationRequest
import com.traceguard.data.network.model.DeviceResponse
import com.traceguard.data.network.model.HealthResponse
import com.traceguard.data.network.model.IncidentRequest
import com.traceguard.data.network.model.IncidentResolveRequest
import com.traceguard.data.network.model.IncidentResolveResponse
import com.traceguard.data.network.model.IncidentResponse
import com.traceguard.data.network.model.LatestLocationResponse
import com.traceguard.data.network.model.LocationDeleteResponse
import com.traceguard.data.network.model.LocationHistoryResponse
import com.traceguard.data.network.model.LocationReceiptResponse
import com.traceguard.data.network.model.LocationSubmissionRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface TraceGuardApi {
    @GET("health")
    suspend fun health(): Response<HealthResponse>

    @POST("api/v1/devices")
    suspend fun registerDevice(@Body request: DeviceRegistrationRequest): Response<DeviceResponse>

    @GET("api/v1/devices")
    suspend fun listDevices(): Response<DeviceListResponse>

    @POST("api/v1/devices/{device_id}/locations")
    suspend fun submitLocation(
        @Path("device_id") deviceId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: LocationSubmissionRequest,
    ): Response<LocationReceiptResponse>

    @GET("api/v1/devices/{device_id}/locations/latest")
    suspend fun latestLocation(@Path("device_id") deviceId: String): Response<LatestLocationResponse>

    @GET("api/v1/devices/{device_id}/locations")
    suspend fun locationHistory(
        @Path("device_id") deviceId: String,
        @Query("limit") limit: Int,
    ): Response<LocationHistoryResponse>

    @DELETE("api/v1/devices/{device_id}/locations")
    suspend fun deleteLocationHistory(@Path("device_id") deviceId: String): Response<LocationDeleteResponse>

    @POST("api/v1/devices/{device_id}/incidents")
    suspend fun reportStolen(
        @Path("device_id") deviceId: String,
        @Body request: IncidentRequest,
    ): Response<IncidentResponse>

    @PATCH("api/v1/incidents/{incident_id}")
    suspend fun resolveIncident(
        @Path("incident_id") incidentId: String,
        @Header("X-Confirmation") confirmation: String,
        @Body request: IncidentResolveRequest,
    ): Response<IncidentResolveResponse>
}
