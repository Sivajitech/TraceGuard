package com.traceguard.domain.model

data class Device(
    val id: String,
    val name: String,
    val status: String,
    val lastSeenAt: String?,
)

data class DeviceRegistration(
    val name: String,
    val model: String,
    val appVersion: String,
)

data class BackendHealth(
    val status: String,
)

data class LocationSubmission(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Double,
    val batteryLevel: Int?,
    val source: String,
    val recordedAt: String,
    val idempotencyKey: String,
)

data class LocationReceipt(
    val locationId: String,
    val receivedAt: String,
)

data class Location(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val accuracy: Double,
    val batteryLevel: Int?,
    val source: String,
    val recordedAt: String,
    val receivedAt: String,
)

data class LatestLocation(
    val deviceId: String,
    val latitude: Double,
    val longitude: Double,
    val accuracy: Double,
    val recordedAt: String,
    val ageSeconds: Int,
    val source: String,
)

data class Incident(
    val id: String,
    val status: String,
    val deviceStatus: String,
    val reportedAt: String,
)

data class IncidentResolution(
    val id: String,
    val status: String,
    val deviceStatus: String,
)
