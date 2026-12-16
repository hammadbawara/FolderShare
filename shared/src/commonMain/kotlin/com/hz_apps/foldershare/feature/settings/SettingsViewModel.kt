package com.hz_apps.foldershare.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hz_apps.foldershare.Platform
import com.hz_apps.foldershare.core.server.ServerConstants
import com.hz_apps.foldershare.data.database.ServerConfigDao
import com.hz_apps.foldershare.data.database.ServerConfigEntity
import com.hz_apps.foldershare.getPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isLoaded: Boolean = false,
    val deviceName: String = "",
    val defaultDeviceName: String = getPlatform().defaultDeviceName,
    val isAuthRequired: Boolean = false,
    val username: String = ServerConstants.DEFAULT_USERNAME,
    val password: String = ServerConstants.DEFAULT_PASSWORD,
    val isHttpsEnabled: Boolean = false,
    val showHttpsWarningDialog: Boolean = false,
    val showDeviceNameDialog: Boolean = false,
    val showAuthCredentialsDialog: Boolean = false,
    val isEnablingAuth: Boolean = false,
    val autoStartOnBoot: Boolean = false,
    val version: String = getPlatform().appVersion
)

private data class SettingsDialogState(
    val showHttpsWarningDialog: Boolean = false,
    val showDeviceNameDialog: Boolean = false,
    val showAuthCredentialsDialog: Boolean = false,
    val isEnablingAuth: Boolean = false
)

class SettingsViewModel(
    private val serverConfigDao: ServerConfigDao,
    platformProvider: () -> Platform = { getPlatform() }
) : ViewModel() {
    private val platform = platformProvider()
    private val resolvedDefaultDeviceName = platform.defaultDeviceName
    private val resolvedAppVersion = platform.appVersion
    private val _dialogState = MutableStateFlow(SettingsDialogState())

    val uiState: StateFlow<SettingsUiState> = combine(
        serverConfigDao.getServerConfigFlow(),
        _dialogState
    ) { config, dialogs ->
        val effective = config ?: ServerConfigEntity()
        SettingsUiState(
            isLoaded = config != null,
            deviceName = effective.deviceName,
            defaultDeviceName = resolvedDefaultDeviceName,
            isAuthRequired = effective.isAuthRequired,
            username = effective.username,
            password = effective.password,
            isHttpsEnabled = effective.isHttpsEnabled,
            showHttpsWarningDialog = dialogs.showHttpsWarningDialog,
            showDeviceNameDialog = dialogs.showDeviceNameDialog,
            showAuthCredentialsDialog = dialogs.showAuthCredentialsDialog,
            isEnablingAuth = dialogs.isEnablingAuth,
            version = resolvedAppVersion
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState(
            isLoaded = false,
            defaultDeviceName = resolvedDefaultDeviceName,
            version = resolvedAppVersion
        )
    )

    init {
        viewModelScope.launch {
            if (serverConfigDao.getServerConfig() == null) {
                serverConfigDao.insertOrUpdateServerConfig(ServerConfigEntity())
            }
        }
    }

    fun openDeviceNameDialog() {
        _dialogState.update { it.copy(showDeviceNameDialog = true) }
    }

    fun dismissDeviceNameDialog() {
        _dialogState.update { it.copy(showDeviceNameDialog = false) }
    }

    fun updateDeviceName(name: String) {
        viewModelScope.launch {
            val current = serverConfigDao.getServerConfig() ?: ServerConfigEntity()
            serverConfigDao.insertOrUpdateServerConfig(current.copy(deviceName = name.trim()))
            _dialogState.update { it.copy(showDeviceNameDialog = false) }
        }
    }

    fun onAuthToggleRequested(enabled: Boolean) {
        if (enabled) {
            _dialogState.update {
                it.copy(
                    showAuthCredentialsDialog = true,
                    isEnablingAuth = true
                )
            }
        } else {
            updateAuthRequired(false)
        }
    }

    fun openCredentialsDialog() {
        _dialogState.update {
            it.copy(
                showAuthCredentialsDialog = true,
                isEnablingAuth = false
            )
        }
    }

    fun dismissCredentialsDialog() {
        _dialogState.update {
            it.copy(
                showAuthCredentialsDialog = false,
                isEnablingAuth = false
            )
        }
    }

    fun saveAuthCredentials(username: String, password: String) {
        val enablingAuth = _dialogState.value.isEnablingAuth
        viewModelScope.launch {
            val current = serverConfigDao.getServerConfig() ?: ServerConfigEntity()
            serverConfigDao.insertOrUpdateServerConfig(
                current.copy(
                    username = username.trim(),
                    password = password,
                    isAuthRequired = if (enablingAuth) true else current.isAuthRequired
                )
            )
            _dialogState.update {
                it.copy(
                    showAuthCredentialsDialog = false,
                    isEnablingAuth = false
                )
            }
        }
    }

    fun updateAuthRequired(isAuthRequired: Boolean) {
        viewModelScope.launch {
            val current = serverConfigDao.getServerConfig() ?: ServerConfigEntity()
            serverConfigDao.insertOrUpdateServerConfig(current.copy(isAuthRequired = isAuthRequired))
        }
    }

    fun onHttpsToggleRequested(enabled: Boolean) {
        if (enabled) {
            _dialogState.update { it.copy(showHttpsWarningDialog = true) }
        } else {
            updateHttpsEnabled(false)
        }
    }

    fun confirmEnableHttps() {
        _dialogState.update { it.copy(showHttpsWarningDialog = false) }
        updateHttpsEnabled(true)
    }

    fun dismissHttpsWarningDialog() {
        _dialogState.update { it.copy(showHttpsWarningDialog = false) }
    }

    private fun updateHttpsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val current = serverConfigDao.getServerConfig() ?: ServerConfigEntity()
            serverConfigDao.insertOrUpdateServerConfig(current.copy(isHttpsEnabled = enabled))
        }
    }

    fun updateCredentials(username: String, pass: String) {
        viewModelScope.launch {
            val current = serverConfigDao.getServerConfig() ?: ServerConfigEntity()
            serverConfigDao.insertOrUpdateServerConfig(
                current.copy(
                    username = username.trim(),
                    password = pass
                )
            )
        }
    }
}
