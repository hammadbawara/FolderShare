package com.hz_apps.foldershare.core.proxy

import com.hz_apps.foldershare.core.explorer.repository.createStreamingHttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.response.header
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class LocalStreamProxyTest {

    private fun startUpstreamServer(payload: String = "0123456789ABCDEF"): Pair<io.ktor.server.engine.EmbeddedServer<*, *>, Int> {
        val server = embeddedServer(Netty, host = "127.0.0.1", port = 0) {
            routing {
                get("/video.mp4") {
                    val rangeHeader = call.request.headers[HttpHeaders.Range]
                    if (rangeHeader == "bytes=4-9") {
                        call.response.header(HttpHeaders.ContentRange, "bytes 4-9/${payload.length}")
                        call.response.header(HttpHeaders.AcceptRanges, "bytes")
                        call.respondText(payload.substring(4, 10), status = HttpStatusCode.PartialContent)
                    } else {
                        call.response.header(HttpHeaders.AcceptRanges, "bytes")
                        call.respondText(payload, status = HttpStatusCode.OK)
                    }
                }
            }
        }.start(wait = false)

        val port = runBlocking { server.engine.resolvedConnectors().first().port }
        return server to port
    }

    @Test
    fun proxiesGetAndRangeRequestsAndResetsActiveCount() = runBlocking {
        val (upstream, upstreamPort) = startUpstreamServer()
        val client = createStreamingHttpClient()
        val proxy = LocalStreamProxy(client = client)

        try {
            val streamUrl = proxy.getStreamableUrl(
                downloadUrl = "http://127.0.0.1:$upstreamPort/video.mp4",
                fileName = "video.mp4"
            )
            assertTrue(proxy.isProxyRunning.value)

            val fullResponse = client.get(streamUrl)
            assertEquals(HttpStatusCode.OK, fullResponse.status)
            assertEquals("0123456789ABCDEF", fullResponse.bodyAsText())

            val rangeResponse = client.get(streamUrl) {
                header(HttpHeaders.Range, "bytes=4-9")
            }
            assertEquals(HttpStatusCode.PartialContent, rangeResponse.status)
            assertEquals("456789", rangeResponse.bodyAsText())

            // Allow finally block in proxyHandler to decrement activeStreamsCount
            delay(100)
            assertEquals(0, proxy.activeStreamsCount.value)
        } finally {
            proxy.stop()
            client.close()
            upstream.stop(200, 500)
        }
    }

    @Test
    fun fallbackPortUsesActualBoundPortWhenDefaultPortIsBusy() = runBlocking {
        val (upstream, upstreamPort) = startUpstreamServer("FALLBACK_OK")
        val client = createStreamingHttpClient()
        val proxy = LocalStreamProxy(client = client)
        val blocker = ServerSocket(34858, 1, InetAddress.getByName("127.0.0.1"))

        try {
            val boundPort = proxy.ensureStarted()
            assertTrue(boundPort > 0)
            assertNotEquals(34858, boundPort)

            val streamUrl = proxy.getStreamableUrl(
                downloadUrl = "http://127.0.0.1:$upstreamPort/video.mp4",
                fileName = "video.mp4"
            )
            assertTrue(streamUrl.contains(":$boundPort/"))

            val response = client.get(streamUrl)
            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals("FALLBACK_OK", response.bodyAsText())
        } finally {
            proxy.stop()
            blocker.close()
            client.close()
            upstream.stop(200, 500)
        }
    }

    @Test
    fun stopAndRestartUpdatesRunningStateAndServesRequests() = runBlocking {
        val (upstream, upstreamPort) = startUpstreamServer("RESTART_OK")
        val client = createStreamingHttpClient()
        val proxy = LocalStreamProxy(client = client)

        try {
            val url1 = proxy.getStreamableUrl(
                downloadUrl = "http://127.0.0.1:$upstreamPort/video.mp4",
                fileName = "video.mp4"
            )
            assertTrue(proxy.isProxyRunning.value)
            assertEquals("RESTART_OK", client.get(url1).bodyAsText())

            proxy.stop()
            assertFalse(proxy.isProxyRunning.value)
            assertEquals(0, proxy.activeStreamsCount.value)

            val url2 = proxy.getStreamableUrl(
                downloadUrl = "http://127.0.0.1:$upstreamPort/video.mp4",
                fileName = "video.mp4"
            )
            assertTrue(proxy.isProxyRunning.value)
            assertEquals("RESTART_OK", client.get(url2).bodyAsText())
        } finally {
            proxy.stop()
            client.close()
            upstream.stop(200, 500)
        }
    }

    @Test
    fun jvmStreamProxyControllerStaysActiveAfterStreamEnds() = runBlocking {
        val (upstream, upstreamPort) = startUpstreamServer("STAY_ALIVE")
        val client = createStreamingHttpClient()
        val proxy = LocalStreamProxy(client = client)
        val controller = JvmStreamProxyController(proxy)

        try {
            val streamUrl = controller.getStreamableUrl(
                downloadUrl = "http://127.0.0.1:$upstreamPort/video.mp4",
                fileName = "video.mp4"
            )
            assertEquals("STAY_ALIVE", client.get(streamUrl).bodyAsText())

            delay(300)
            assertEquals(0, controller.activeStreamsCount.value)
            assertTrue(controller.isProxyActive.value)
        } finally {
            proxy.stop()
            client.close()
            upstream.stop(200, 500)
        }
    }
}
