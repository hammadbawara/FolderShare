package com.hz_apps.foldershare.core.proxy

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * JVM actual implementation of StreamProxyController.
 * Keeps the local stream proxy running on Linux desktop until explicitly stopped or app exit.
 */
class JvmStreamProxyController(
    private val localStreamProxy: LocalStreamProxy
) : StreamProxyController {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override val isProxyActive: StateFlow<Boolean>
        get() = localStreamProxy.isProxyRunning

    override val activeStreamsCount: StateFlow<Int>
        get() = localStreamProxy.activeStreamsCount

    override suspend fun getStreamableUrl(
        downloadUrl: String,
        fileName: String,
        deviceId: String?,
        path: String?
    ): String {
        return localStreamProxy.getStreamableUrl(downloadUrl, fileName, deviceId, path)
    }

    override suspend fun getDragOutUrl(
        downloadUrl: String,
        fileName: String,
        deviceId: String?,
        path: String?
    ): String {
        return localStreamProxy.getDragOutUrl(downloadUrl, fileName, deviceId, path)
    }

    override fun startProxy() {
        // Automatically handled on demand
    }

    override fun stopProxy() {
        scope.launch {
            localStreamProxy.stop()
        }
    }
}

actual fun createStreamProxyController(
    localStreamProxy: LocalStreamProxy
): StreamProxyController = JvmStreamProxyController(localStreamProxy)
