package com.traceguard.data.network.model

import com.google.gson.annotations.SerializedName

data class HealthResponse(
    val status: String,
)

data class DeviceRegistrationRequest(
    @SerializedName("device_name") val deviceName: String,
    val platform: String = "android",
    @SerializedName("device_model") val deviceModel: String,
    @SerializedName("app_version") val appVersion: String,
)

data class DeviceResponse(
    val id: String,
    @SerializedName("device_name") val deviceName: String,
    val status: String,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("last_seen_at") val lastSeenAt: String? = null,
)

data class DeviceListResponse(
    val devices: List<DeviceResponse>,
)

data class LocationSubmissionRequest(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Double,
    @SerializedName("battery_level") val batteryLevel: Int?,
    val source: String,
    @SerializedName("recorded_at") val recordedAt: String,
)

data class LocationReceiptResponse(
    val success: Boolean,
    @SerializedName("location_id") val locationId: String,
    @SerializedName("received_at") val receivedAt: String,
)

data class LatestLocationResponse(
    @SerializedName("device_id") val deviceId: String,
    val latitude: Double,
    val longitude: Double,
    val accuracy: Double,
    @SerializedName("recorded_at") val recordedAt: String,
    @SerializedName("age_seconds") val ageSeconds: Int,
    val source: String,
)

data class LocationHistoryResponse(
    val locations: List<LocationRecordResponse>,
)

data class LocationRecordResponse(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val accuracy: Double,
    @SerializedName("battery_level") val batteryLevel: Int?,
    val source: String,
    @SerializedName("recorded_at") val recordedAt: String,
    @SerializedName("received_at") val receivedAt: String,
)

data class LocationDeleteResponse(
    @SerializedName("deleted_count") val deletedCount: Int,
)

data class IncidentRequest(
    @SerializedName("incident_type") val incidentType: String = "stolen",
    val description: String?,
)

data class IncidentResponse(
    @SerializedName("incident_id") val incidentId: String,
    val status: String,
    @SerializedName("device_status") val deviceStatus: String,
    @SerializedName("reported_at") val reportedAt: String,
)

data class IncidentResolveRequest(
    val status: String = "resolved",
)

data class IncidentResolveResponse(
    @SerializedName("incident_id") val incidentId: String,
    val status: String,
    @SerializedName("device_status") val deviceStatus: String,
)

data class BackendErrorEnvelope(
    val error: BackendError? = null,
)

data class BackendError(
    val code: String? = null,
    val message: String? = null,
)
