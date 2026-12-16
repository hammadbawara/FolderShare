package com.hz_apps.foldershare.core.transfer

import com.hz_apps.foldershare.core.explorer.model.LocalFileSource
import java.io.ByteArrayInputStream
import java.io.InputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private class FakeLocalFileSource(
    override val name: String,
    override val size: Long
) : LocalFileSource {
    override fun openStream(): InputStream = ByteArrayInputStream(ByteArray(0))
}

class IncomingShareManagerTest {

    @Test
    fun testSetAndClearPendingShare() {
        val manager = IncomingShareManager()
        assertNull(manager.pendingShare.value)

        manager.setPendingShare(emptyList())
        assertNull(manager.pendingShare.value)

        val singleFile = FakeLocalFileSource("photo.jpg", 2048L)
        manager.setPendingShare(listOf(singleFile))
        val firstSession = manager.pendingShare.value
        assertNotNull(firstSession)
        assertEquals(1, firstSession.fileCount)
        assertEquals(2048L, firstSession.totalBytes)
        assertEquals("photo.jpg", firstSession.primaryFileName)
        assertEquals("photo.jpg", firstSession.summaryLabel)

        val multipleFiles = listOf(
            FakeLocalFileSource("a.pdf", 1000L),
            FakeLocalFileSource("b.mp4", 4000L)
        )
        manager.setPendingShare(multipleFiles)
        val secondSession = manager.pendingShare.value
        assertNotNull(secondSession)
        assertNotEquals(firstSession.id, secondSession.id)
        assertEquals(2, secondSession.fileCount)
        assertEquals(5000L, secondSession.totalBytes)
        assertEquals("a.pdf", secondSession.primaryFileName)
        assertEquals("2 files", secondSession.summaryLabel)

        manager.clearPendingShare()
        assertNull(manager.pendingShare.value)
    }
}
