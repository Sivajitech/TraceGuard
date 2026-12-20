package com.traceguard.presentation.dashboard

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.traceguard.domain.model.ApiFailure
import com.traceguard.domain.model.ApiResult
import com.traceguard.domain.model.Device
import com.traceguard.domain.model.DeviceRegistration
import com.traceguard.domain.repository.DeviceIdentity
import com.traceguard.domain.repository.DeviceIdentityException
import com.traceguard.domain.repository.TraceGuardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BackendConnectionState {
    CHECKING,
    CONNECTED,
    UNREACHABLE,
    CONFIGURATION_REQUIRED,
    UNAUTHORIZED,
}

data class DashboardUiState(
    val isRefreshing: Boolean = false,
    val isRegistering: Boolean = false,
    val connection: BackendConnectionState = BackendConnectionState.CHECKING,
    val devices: List<Device> = emptyList(),
    val installationId: String? = null,
    val errorMessage: String? = null,
    val deviceName: String = "My Android phone",
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: TraceGuardRepository,
    private val deviceIdentity: DeviceIdentity,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(DashboardUiState())
    val uiState = mutableUiState.asStateFlow()

    init {
        refresh()
    }

    fun setDeviceName(name: String) {
        mutableUiState.update { it.copy(deviceName = name.take(40)) }
    }

    fun refresh() {
        viewModelScope.launch {
            mutableUiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            val installationId = try {
                deviceIdentity.getOrCreateInstallationId()
            } catch (_: DeviceIdentityException) {
                null
            }
            val health = repository.health()
            val devices = repository.listDevices()
            mutableUiState.update { current ->
                current.copy(
                    isRefreshing = false,
                    installationId = installationId,
                    connection = when {
                        devices is ApiResult.Failure -> devices.error.toConnectionState()
                        health is ApiResult.Success -> BackendConnectionState.CONNECTED
                        health is ApiResult.Failure -> health.error.toConnectionState()
                        else -> BackendConnectionState.UNREACHABLE
                    },
                    devices = (devices as? ApiResult.Success)?.value.orEmpty(),
                    errorMessage = when {
                        devices is ApiResult.Failure -> devices.error.userMessage()
                        installationId == null -> "Secure installation identity could not be read."
                        else -> null
                    },
                )
            }
        }
    }

    fun registerDevice() {
        val name = mutableUiState.value.deviceName.trim()
        if (name.isEmpty()) {
            mutableUiState.update { it.copy(errorMessage = "Enter a name for this device.") }
            return
        }

        viewModelScope.launch {
            mutableUiState.update { it.copy(isRegistering = true, errorMessage = null) }
            when (
                val result = repository.registerDevice(
                    DeviceRegistration(
                        name = name,
                        model = Build.MODEL.orEmpty().ifBlank { "Android Device" },
                        appVersion = com.traceguard.BuildConfig.VERSION_NAME,
                    ),
                )
            ) {
                is ApiResult.Success -> mutableUiState.update {
                    it.copy(
                        isRegistering = false,
                        devices = listOf(result.value) + it.devices,
                    )
                }

                is ApiResult.Failure -> mutableUiState.update {
                    it.copy(isRegistering = false, errorMessage = result.error.userMessage())
                }
            }
        }
    }

    private fun ApiFailure.toConnectionState() = when (this) {
        ApiFailure.NotConfigured -> BackendConnectionState.CONFIGURATION_REQUIRED
        ApiFailure.Unauthorized -> BackendConnectionState.UNAUTHORIZED
        ApiFailure.Network -> BackendConnectionState.UNREACHABLE
        ApiFailure.InvalidResponse, is ApiFailure.Http -> BackendConnectionState.UNREACHABLE
    }

    private fun ApiFailure.userMessage(): String = when (this) {
        ApiFailure.NotConfigured -> "Backend URL is not configured. See android/README.md."
        ApiFailure.Unauthorized -> "The backend rejected the session. Sign out and sign in again."
        ApiFailure.Network -> "Could not reach the backend. Check the URL and network connection."
        ApiFailure.InvalidResponse -> "The backend returned an unexpected response."
        is ApiFailure.Http -> message ?: "Backend request failed (HTTP $status)."
    }
}
