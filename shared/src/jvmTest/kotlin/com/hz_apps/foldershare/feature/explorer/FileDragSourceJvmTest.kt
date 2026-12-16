package com.hz_apps.foldershare.feature.explorer

import com.hz_apps.foldershare.core.explorer.model.RemoteFile
import okio.Path.Companion.toPath
import java.awt.datatransfer.DataFlavor
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FileDragSourceJvmTest {

    private val sampleFile = RemoteFile(
        name = "report.pdf",
        path = "/Docs/report.pdf",
        isDirectory = false,
        size = 128L
    )

    @Test
    fun testTransferableDownloadsOnceAcrossFileListAndUriListFlavors() {
        val tempDir = Files.createTempDirectory("drag_out_test").toFile()
        try {
            val localFile = File(tempDir, "report.pdf").apply { writeText("pdf-data") }
            var downloadCalls = 0

            val transferable = RemoteFileTransferable(
                file = sampleFile,
                downloadForDragOut = {
                    downloadCalls++
                    Result.success(localFile.absolutePath.toPath())
                },
                getDownloadUrl = { "http://192.168.1.5:8080/Docs/report.pdf" },
                useHttpUriListOnly = false
            )

            assertTrue(transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor))
            assertTrue(transferable.isDataFlavorSupported(DataFlavor.stringFlavor))
            val uriFlavor = DRAG_OUT_URI_LIST_FLAVOR
            assertTrue(uriFlavor != null && transferable.isDataFlavorSupported(uriFlavor))

            @Suppress("UNCHECKED_CAST")
            val fileList = transferable.getTransferData(DataFlavor.javaFileListFlavor) as List<File>
            assertEquals(listOf(localFile), fileList)

            val uriList = transferable.getTransferData(uriFlavor) as String
            assertEquals("${localFile.toURI()}\r\n", uriList)

            assertEquals(1, downloadCalls)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testStringFlavorReturnsDownloadUrlWithoutDownloadingFile() {
        var downloadCalls = 0
        val expectedUrl = "http://192.168.1.5:8080/Docs/report.pdf"

        val transferable = RemoteFileTransferable(
            file = sampleFile,
            downloadForDragOut = {
                downloadCalls++
                Result.failure(IOException("Should not download for stringFlavor"))
            },
            getDownloadUrl = { expectedUrl }
        )

        val value = transferable.getTransferData(DataFlavor.stringFlavor) as String
        assertEquals(expectedUrl, value)
        assertEquals(0, downloadCalls)
    }

    @Test
    fun testFailedDownloadThrowsIOException() {
        val transferable = RemoteFileTransferable(
            file = sampleFile,
            downloadForDragOut = { Result.failure(RuntimeException("Network offline")) },
            getDownloadUrl = { "" },
            useHttpUriListOnly = false
        )

        assertFailsWith<IOException> {
            transferable.getTransferData(DataFlavor.javaFileListFlavor)
        }
    }

    @Test
    fun testLinuxHttpUriListModeDoesNotDownloadOnHover() {
        var downloadCalls = 0
        val proxyUrl = "http://127.0.0.1:34858/drag/token-123/report.pdf"

        val transferable = RemoteFileTransferable(
            file = sampleFile,
            downloadForDragOut = {
                downloadCalls++
                Result.failure(IOException("Should not download into temp on Linux"))
            },
            getDownloadUrl = { proxyUrl },
            useHttpUriListOnly = true
        )

        assertFalse(transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor))
        val uriFlavor = DRAG_OUT_URI_LIST_FLAVOR
        assertTrue(uriFlavor != null && transferable.isDataFlavorSupported(uriFlavor))
        assertEquals("$proxyUrl\r\n", transferable.getTransferData(uriFlavor))
        assertEquals(proxyUrl, transferable.getTransferData(DataFlavor.stringFlavor))
        assertEquals(0, downloadCalls)
    }

    @Test
    fun testInternalDragFlavorAndTracker() {
        val transferable = RemoteFileTransferable(
            file = sampleFile,
            downloadForDragOut = { Result.failure(IOException("Should not download")) },
            getDownloadUrl = { "" }
        )

        val internalFlavor = INTERNAL_DRAG_OUT_FLAVOR
        assertTrue(internalFlavor != null && transferable.isDataFlavorSupported(internalFlavor))
        assertEquals(sampleFile.path, transferable.getTransferData(internalFlavor))

        assertEquals(false, InternalDragOutTracker.isDraggingOut)
        InternalDragOutTracker.onDragStarted()
        assertEquals(true, InternalDragOutTracker.isDraggingOut)
        InternalDragOutTracker.onDragEnded()
        assertEquals(false, InternalDragOutTracker.isDraggingOut)
    }
}
