package com.traceguard.data.repository

import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.traceguard.core.network.ApiClientFactory
import com.traceguard.core.network.ApiConfigurationException
import com.traceguard.data.network.TraceGuardApi
import com.traceguard.data.network.model.BackendErrorEnvelope
import com.traceguard.data.network.model.DeviceRegistrationRequest
import com.traceguard.data.network.model.IncidentRequest
import com.traceguard.data.network.model.IncidentResolveRequest
import com.traceguard.data.network.model.LocationSubmissionRequest
import com.traceguard.domain.model.ApiFailure
import com.traceguard.domain.model.ApiResult
import com.traceguard.domain.model.BackendHealth
import com.traceguard.domain.model.Device
import com.traceguard.domain.model.DeviceRegistration
import com.traceguard.domain.model.Incident
import com.traceguard.domain.model.IncidentResolution
import com.traceguard.domain.model.LatestLocation
import com.traceguard.domain.model.Location
import com.traceguard.domain.model.LocationReceipt
import com.traceguard.domain.model.LocationSubmission
import com.traceguard.domain.repository.TraceGuardRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import retrofit2.Response

@Singleton
class TraceGuardRepositoryImpl @Inject constructor(
    private val apiClientFactory: ApiClientFactory,
) : TraceGuardRepository {
    private val gson = Gson()

    override suspend fun health() = execute({ it.health() }) { BackendHealth(it.status) }

    override suspend fun listDevices() = execute({ it.listDevices() }) { response ->
        response.devices.map { device ->
            Device(device.id, device.deviceName, device.status, device.lastSeenAt)
        }
    }

    override suspend fun registerDevice(device: DeviceRegistration) = execute(
        request = {
            it.registerDevice(
                DeviceRegistrationRequest(
                    deviceName = device.name,
                    deviceModel = device.model,
                    appVersion = device.appVersion,
                ),
            )
        },
        transform = {
            Device(it.id, it.deviceName, it.status, it.lastSeenAt)
        },
    )

    override suspend fun submitLocation(deviceId: String, location: LocationSubmission) = execute(
        request = {
            it.submitLocation(
                deviceId = deviceId,
                idempotencyKey = location.idempotencyKey,
                request = LocationSubmissionRequest(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    accuracy = location.accuracy,
                    batteryLevel = location.batteryLevel,
                    source = location.source,
                    recordedAt = location.recordedAt,
                ),
            )
        },
        transform = { LocationReceipt(it.locationId, it.receivedAt) },
    )

    override suspend fun latestLocation(deviceId: String) = execute(
        request = { it.latestLocation(deviceId) },
        transform = {
            LatestLocation(
                it.deviceId,
                it.latitude,
                it.longitude,
                it.accuracy,
                it.recordedAt,
                it.ageSeconds,
                it.source,
            )
        },
    )

    override suspend fun locationHistory(deviceId: String, limit: Int) = execute(
        request = { it.locationHistory(deviceId, limit) },
        transform = { response ->
            response.locations.map {
                Location(
                    it.id,
                    it.latitude,
                    it.longitude,
                    it.accuracy,
                    it.batteryLevel,
                    it.source,
                    it.recordedAt,
                    it.receivedAt,
                )
            }
        },
    )

    override suspend fun deleteLocationHistory(deviceId: String) = execute(
        request = { it.deleteLocationHistory(deviceId) },
        transform = { it.deletedCount },
    )

    override suspend fun reportStolen(deviceId: String, description: String?) = execute(
        request = { it.reportStolen(deviceId, IncidentRequest(description = description)) },
        transform = { Incident(it.incidentId, it.status, it.deviceStatus, it.reportedAt) },
    )

    override suspend fun resolveIncident(incidentId: String) = execute(
        request = { it.resolveIncident(incidentId, "resolved", IncidentResolveRequest()) },
        transform = { IncidentResolution(it.incidentId, it.status, it.deviceStatus) },
    )

    private suspend fun <Wire, Domain> execute(
        request: suspend (TraceGuardApi) -> Response<Wire>,
        transform: (Wire) -> Domain,
    ): ApiResult<Domain> {
        val api = try {
            apiClientFactory.create()
        } catch (_: ApiConfigurationException) {
            return ApiResult.Failure(ApiFailure.NotConfigured)
        }

        return try {
            val response = request(api)
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(transform(it)) }
                    ?: ApiResult.Failure(ApiFailure.InvalidResponse)
            } else {
                errorResult(response)
            }
        } catch (_: IOException) {
            ApiResult.Failure(ApiFailure.Network)
        } catch (_: JsonParseException) {
            ApiResult.Failure(ApiFailure.InvalidResponse)
        }
    }

    private fun <T> errorResult(response: Response<T>): ApiResult.Failure {
        val backendError = try {
            response.errorBody()?.string()?.let {
                gson.fromJson(it, BackendErrorEnvelope::class.java)?.error
            }
        } catch (_: IOException) {
            null
        } catch (_: JsonParseException) {
            null
        }

        val failure = if (response.code() == 401) {
            ApiFailure.Unauthorized
        } else {
            ApiFailure.Http(response.code(), backendError?.code, backendError?.message)
        }
        return ApiResult.Failure(failure)
    }
}
