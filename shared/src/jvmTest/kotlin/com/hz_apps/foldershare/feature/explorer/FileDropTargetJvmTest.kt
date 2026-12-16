package com.hz_apps.foldershare.feature.explorer

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class FileDropTargetJvmTest {

    @Test
    fun testParseUriListHandlesFileUrisCommentsAndEncodedSpaces() {
        val tempDir = Files.createTempDirectory("drop_uri_test").toFile()
        try {
            val fileA = File(tempDir, "hello world.txt").apply { writeText("abc") }
            val fileB = File(tempDir, "image.png").apply { writeText("12345") }

            val uriList = buildString {
                append("# comment line\r\n")
                append(fileA.toURI().toString()).append("\r\n")
                append("\r\n")
                append(fileB.toURI().toString()).append("\n")
            }

            val parsed = parseUriList(uriList)
            assertEquals(listOf(fileA.canonicalPath, fileB.canonicalPath), parsed.map { it.canonicalPath })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testBuildFileDropResultFiltersDirectoriesAndDeduplicates() {
        val tempDir = Files.createTempDirectory("drop_result_test").toFile()
        try {
            val fileA = File(tempDir, "doc.txt").apply { writeText("content") }
            val subDir = File(tempDir, "nested").apply { mkdirs() }
            val missing = File(tempDir, "missing.txt")

            val result = buildFileDropResult(
                listOf(fileA, File(fileA.absolutePath), subDir, missing)
            )

            assertEquals(1, result.files.size)
            assertEquals("doc.txt", result.files.first().name)
            assertEquals(7L, result.files.first().size)
            assertEquals(1, result.skippedDirectoriesCount)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testBuildFileDropResultExcludesFilesInsideDragOutDirectory() {
        val tempDir = Files.createTempDirectory("drop_exclude_test").toFile()
        try {
            val dragOutDir = File(tempDir, "drag-out").apply { mkdirs() }
            val internalFile = File(dragOutDir, "self.pdf").apply { writeText("internal") }
            val externalFile = File(tempDir, "external.txt").apply { writeText("external") }

            val result = buildFileDropResult(
                files = listOf(internalFile, externalFile),
                excludedDirectory = dragOutDir
            )

            assertEquals(1, result.files.size)
            assertEquals("external.txt", result.files.first().name)
            assertEquals(0, result.skippedDirectoriesCount)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
