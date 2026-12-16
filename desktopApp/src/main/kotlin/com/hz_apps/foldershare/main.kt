package com.hz_apps.foldershare

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.hz_apps.foldershare.core.discovery.DeviceDiscoveryEngine
import com.hz_apps.foldershare.core.discovery.JvmDeviceDiscoveryEngine
import com.hz_apps.foldershare.core.explorer.util.PlatformFileHandler
import com.hz_apps.foldershare.core.proxy.LocalStreamProxy
import com.hz_apps.foldershare.core.server.ServerManager
import com.hz_apps.foldershare.di.initKoin
import com.hz_apps.foldershare.ui.components.ActionProgressDialog
import com.hz_apps.foldershare.ui.theme.FolderShareTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

fun main() {
    val koinApp = initKoin()
    val serverManager = koinApp.koin.get<ServerManager>()
    val localStreamProxy = koinApp.koin.get<LocalStreamProxy>()
    val discoveryEngine = koinApp.koin.get<DeviceDiscoveryEngine>()
    val platformFileHandler = koinApp.koin.get<PlatformFileHandler>()

    CoroutineScope(Dispatchers.IO).launch {
        runCatching { platformFileHandler.clearTemporaryDirectory() }
    }

    Runtime.getRuntime().addShutdownHook(
        Thread {
            runBlocking {
                runCatching { localStreamProxy.stop() }
            }
            runCatching { platformFileHandler.clearTemporaryDirectory() }
        }
    )

    application {
        var isShuttingDown by remember { mutableStateOf(false) }
        var shutdownProgressText by remember { mutableStateOf("Preparing to shut down...") }
        val scope = rememberCoroutineScope()

        val isAlpha = System.getProperty("foldershare.alpha")?.toBoolean() == true

        Window(
            onCloseRequest = {
                if (!isShuttingDown) {
                    isShuttingDown = true
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            shutdownProgressText = "Stopping server..."
                            runCatching { serverManager.stopServer() }
                            runCatching { localStreamProxy.stop() }
                            shutdownProgressText = "Unregistering services..."
                            runCatching { discoveryEngine.unregisterService() }
                            if (discoveryEngine is JvmDeviceDiscoveryEngine) {
                                shutdownProgressText = "Disposing discovery engine..."
                                runCatching { discoveryEngine.dispose() }
                            }
                            shutdownProgressText = "Clearing temporary cache..."
                            runCatching { platformFileHandler.clearTemporaryDirectory() }
                        }
                        exitApplication()
                    }
                }
            },
            title = if (isAlpha) "Folder Share Alpha" else "Folder Share",
            icon = painterResource(if (isAlpha) "icons/icon-alpha.png" else "icons/icon.png"),
        ) {
            App()
            
            if (isShuttingDown) {
                FolderShareTheme {
                    ActionProgressDialog(
                        title = "Shutting Down",
                        message = shutdownProgressText,
                        onCancel = { },
                        isCancellable = false
                    )
                }
            }
        }
    }
}