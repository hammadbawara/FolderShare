package com.hz_apps.foldershare.feature.settings

import com.hz_apps.foldershare.Platform
import com.hz_apps.foldershare.core.discovery.DeviceCategory
import com.hz_apps.foldershare.core.discovery.DevicePlatformType
import com.hz_apps.foldershare.data.database.ServerConfigDao
import com.hz_apps.foldershare.data.database.ServerConfigEntity
import com.hz_apps.foldershare.getPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class FakeMutableServerConfigDao(
    initialConfig: ServerConfigEntity = ServerConfigEntity()
) : ServerConfigDao {
    private val _configFlow = MutableStateFlow<ServerConfigEntity?>(initialConfig)

    override fun getServerConfigFlow(): Flow<ServerConfigEntity?> = _configFlow.asStateFlow()

    override suspend fun getServerConfig(): ServerConfigEntity? = _configFlow.value

    override suspend fun insertOrUpdateServerConfig(config: ServerConfigEntity) {
        _configFlow.value = config
    }

    override suspend fun updateServerConfig(config: ServerConfigEntity) {
        _configFlow.value = config
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun defaultState_hasAuthenticationDisabled() = runTest(testDispatcher) {
        val dao = FakeMutableServerConfigDao()
        val viewModel = SettingsViewModel(dao)
        backgroundScope.launch { viewModel.uiState.collect() }

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isAuthRequired)
        assertFalse(dao.getServerConfig()?.isAuthRequired == true)
    }

    @Test
    fun initialState_loadsDeviceNameAndConfigFromDao() = runTest(testDispatcher) {
        val initialConfig = ServerConfigEntity(
            deviceName = "Living Room TV",
            port = 9090,
            isAuthRequired = true,
            isHttpsEnabled = false
        )
        val dao = FakeMutableServerConfigDao(initialConfig)
        val viewModel = SettingsViewModel(dao)
        backgroundScope.launch { viewModel.uiState.collect() }

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Living Room TV", state.deviceName)
        assertTrue(state.isAuthRequired)
        assertFalse(state.isHttpsEnabled)
    }

    @Test
    fun updateDeviceName_persistsTrimmedName() = runTest(testDispatcher) {
        val dao = FakeMutableServerConfigDao()
        val viewModel = SettingsViewModel(dao)
        backgroundScope.launch { viewModel.uiState.collect() }

        advanceUntilIdle()

        viewModel.updateDeviceName("  My Work Laptop  ")
        advanceUntilIdle()

        assertEquals("My Work Laptop", viewModel.uiState.value.deviceName)
        assertEquals("My Work Laptop", dao.getServerConfig()?.deviceName)
    }

    @Test
    fun updateAuthRequired_updatesStateAndDao() = runTest(testDispatcher) {
        val dao = FakeMutableServerConfigDao()
        val viewModel = SettingsViewModel(dao)
        backgroundScope.launch { viewModel.uiState.collect() }

        advanceUntilIdle()

        // By default, authentication is not enabled
        assertFalse(viewModel.uiState.value.isAuthRequired)

        // User enables it from settings
        viewModel.updateAuthRequired(true)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isAuthRequired)
        assertTrue(dao.getServerConfig()?.isAuthRequired == true)

        // User disables it again
        viewModel.updateAuthRequired(false)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isAuthRequired)
        assertFalse(dao.getServerConfig()?.isAuthRequired == true)
    }

    @Test
    fun updateCredentials_persistsCredentials() = runTest(testDispatcher) {
        val dao = FakeMutableServerConfigDao()
        val viewModel = SettingsViewModel(dao)
        backgroundScope.launch { viewModel.uiState.collect() }

        advanceUntilIdle()

        viewModel.updateCredentials(" adminUser ", "secret123")
        advanceUntilIdle()

        assertEquals("adminUser", viewModel.uiState.value.username)
        assertEquals("secret123", viewModel.uiState.value.password)
        assertEquals("adminUser", dao.getServerConfig()?.username)
        assertEquals("secret123", dao.getServerConfig()?.password)
    }

    @Test
    fun httpsToggle_showsDialogOnEnable_andDisablesDirectly() = runTest(testDispatcher) {
        val dao = FakeMutableServerConfigDao()
        val viewModel = SettingsViewModel(dao)
        backgroundScope.launch { viewModel.uiState.collect() }

        advanceUntilIdle()

        // Request enable -> shows dialog
        viewModel.onHttpsToggleRequested(true)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showHttpsWarningDialog)

        // Confirm -> enables HTTPS and dismisses dialog
        viewModel.confirmEnableHttps()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showHttpsWarningDialog)
        assertTrue(viewModel.uiState.value.isHttpsEnabled)
        assertTrue(dao.getServerConfig()?.isHttpsEnabled == true)

        // Request disable -> disables directly without dialog
        viewModel.onHttpsToggleRequested(false)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showHttpsWarningDialog)
        assertFalse(viewModel.uiState.value.isHttpsEnabled)
        assertFalse(dao.getServerConfig()?.isHttpsEnabled == true)
    }

    @Test
    fun deviceNameDialog_openDismissAndSave_updatesDialogState() = runTest(testDispatcher) {
        val dao = FakeMutableServerConfigDao()
        val viewModel = SettingsViewModel(dao)
        backgroundScope.launch { viewModel.uiState.collect() }

        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.showDeviceNameDialog)

        viewModel.openDeviceNameDialog()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showDeviceNameDialog)

        viewModel.dismissDeviceNameDialog()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.showDeviceNameDialog)

        viewModel.openDeviceNameDialog()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showDeviceNameDialog)

        viewModel.updateDeviceName("  Bedroom Shield  ")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showDeviceNameDialog)
        assertEquals("Bedroom Shield", viewModel.uiState.value.deviceName)
        assertEquals("Bedroom Shield", dao.getServerConfig()?.deviceName)
    }

    @Test
    fun authToggle_showsCredentialsDialogOnEnable_andDisablesDirectly() = runTest(testDispatcher) {
        val dao = FakeMutableServerConfigDao()
        val viewModel = SettingsViewModel(dao)
        backgroundScope.launch { viewModel.uiState.collect() }

        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isAuthRequired)

        // Request enable -> opens credentials dialog without enabling auth yet
        viewModel.onAuthToggleRequested(true)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showAuthCredentialsDialog)
        assertTrue(viewModel.uiState.value.isEnablingAuth)
        assertFalse(viewModel.uiState.value.isAuthRequired)

        // Dismiss -> auth remains disabled
        viewModel.dismissCredentialsDialog()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.showAuthCredentialsDialog)
        assertFalse(viewModel.uiState.value.isEnablingAuth)
        assertFalse(viewModel.uiState.value.isAuthRequired)

        // Request enable again and save -> enables auth, saves credentials, closes dialog
        viewModel.onAuthToggleRequested(true)
        advanceUntilIdle()
        viewModel.saveAuthCredentials(" hostUser ", "pass456")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showAuthCredentialsDialog)
        assertFalse(viewModel.uiState.value.isEnablingAuth)
        assertTrue(viewModel.uiState.value.isAuthRequired)
        assertEquals("hostUser", viewModel.uiState.value.username)
        assertEquals("pass456", viewModel.uiState.value.password)
        assertTrue(dao.getServerConfig()?.isAuthRequired == true)

        // Request disable -> disables directly without dialog
        viewModel.onAuthToggleRequested(false)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.showAuthCredentialsDialog)
        assertFalse(viewModel.uiState.value.isAuthRequired)
        assertFalse(dao.getServerConfig()?.isAuthRequired == true)
    }

    @Test
    fun openCredentialsDialog_whenAuthEnabled_updatesCredentialsWithoutEnablingFlag() = runTest(testDispatcher) {
        val dao = FakeMutableServerConfigDao(
            ServerConfigEntity(isAuthRequired = true, username = "oldUser", password = "oldPass")
        )
        val viewModel = SettingsViewModel(dao)
        backgroundScope.launch { viewModel.uiState.collect() }

        advanceUntilIdle()

        viewModel.openCredentialsDialog()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showAuthCredentialsDialog)
        assertFalse(viewModel.uiState.value.isEnablingAuth)

        viewModel.saveAuthCredentials(" newUser ", "newPass")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showAuthCredentialsDialog)
        assertTrue(viewModel.uiState.value.isAuthRequired)
        assertEquals("newUser", viewModel.uiState.value.username)
        assertEquals("newPass", viewModel.uiState.value.password)
    }

    @Test
    fun uiState_exposesPlatformAppVersion() = runTest(testDispatcher) {
        val dao = FakeMutableServerConfigDao()
        val viewModel = SettingsViewModel(dao)
        backgroundScope.launch { viewModel.uiState.collect() }

        advanceUntilIdle()

        val expectedVersion = getPlatform().appVersion
        assertTrue(expectedVersion.isNotBlank())
        assertEquals(expectedVersion, viewModel.uiState.value.version)
    }

    @Test
    fun uiState_exposesPlatformDefaultDeviceName() = runTest(testDispatcher) {
        val dao = FakeMutableServerConfigDao()
        val fakePlatform = object : Platform {
            override val name: String = "Android"
            override val category: DeviceCategory = DeviceCategory.PHONE
            override val platformType: DevicePlatformType = DevicePlatformType.ANDROID
            override val defaultDeviceName: String = "Galaxy S24 Ultra"
            override val appVersion: String = "2.0.0"
        }
        val viewModel = SettingsViewModel(dao) { fakePlatform }
        backgroundScope.launch { viewModel.uiState.collect() }

        advanceUntilIdle()

        assertEquals("Galaxy S24 Ultra", viewModel.uiState.value.defaultDeviceName)
        assertEquals("2.0.0", viewModel.uiState.value.version)
    }
}
