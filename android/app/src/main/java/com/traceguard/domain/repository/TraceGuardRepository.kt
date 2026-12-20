package com.traceguard.domain.repository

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

interface TraceGuardRepository {
    suspend fun health(): ApiResult<BackendHealth>
    suspend fun listDevices(): ApiResult<List<Device>>
    suspend fun registerDevice(device: DeviceRegistration): ApiResult<Device>
    suspend fun submitLocation(deviceId: String, location: LocationSubmission): ApiResult<LocationReceipt>
    suspend fun latestLocation(deviceId: String): ApiResult<LatestLocation>
    suspend fun locationHistory(deviceId: String, limit: Int = 50): ApiResult<List<Location>>
    suspend fun deleteLocationHistory(deviceId: String): ApiResult<Int>
    suspend fun reportStolen(deviceId: String, description: String?): ApiResult<Incident>
    suspend fun resolveIncident(incidentId: String): ApiResult<IncidentResolution>
}
