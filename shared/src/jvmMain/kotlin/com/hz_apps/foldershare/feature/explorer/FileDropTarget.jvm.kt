package com.hz_apps.foldershare.feature.explorer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragData
import androidx.compose.ui.draganddrop.awtTransferable
import androidx.compose.ui.draganddrop.dragData
import com.hz_apps.foldershare.core.explorer.model.LocalFileSource
import java.awt.datatransfer.DataFlavor
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.net.URI

private val URI_LIST_FLAVOR: DataFlavor? = runCatching {
    DataFlavor("text/uri-list;class=java.lang.String")
}.getOrNull()

internal class JvmFileSource(
    private val file: File
) : LocalFileSource {
    override val name: String get() = file.name
    override val size: Long get() = file.length()
    override fun openStream(): InputStream = FileInputStream(file)
}

@OptIn(ExperimentalComposeUiApi::class)
actual fun DragAndDropEvent.hasFilePayload(): Boolean {
    return runCatching {
        if (awtTransferable is RemoteFileTransferable) {
            return@runCatching false
        }
        if (dragData() is DragData.FilesList) {
            return@runCatching true
        }
        val uriFlavor = URI_LIST_FLAVOR
        uriFlavor != null && awtTransferable.isDataFlavorSupported(uriFlavor)
    }.getOrDefault(false)
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun rememberPlatformFileDropExtractor(): (DragAndDropEvent) -> FileDropResult {
    return remember {
        { event ->
            val files = runCatching {
                when (val data = event.dragData()) {
                    is DragData.FilesList -> {
                        data.readFiles().mapNotNull { parseFileUri(it) }
                    }
                    else -> {
                        val uriFlavor = URI_LIST_FLAVOR
                        if (uriFlavor != null && event.awtTransferable.isDataFlavorSupported(uriFlavor)) {
                            val raw = event.awtTransferable.getTransferData(uriFlavor) as? String
                            if (raw != null) parseUriList(raw) else emptyList()
                        } else {
                            emptyList()
                        }
                    }
                }
            }.getOrDefault(emptyList())

            buildFileDropResult(files)
        }
    }
}

internal fun parseUriList(uriList: String): List<File> {
    return uriList
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .mapNotNull { parseFileUri(it) }
        .toList()
}

internal fun parseFileUri(raw: String): File? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    return if (trimmed.startsWith("file:", ignoreCase = true)) {
        runCatching { File(URI(trimmed)) }.getOrNull()
    } else {
        File(trimmed)
    }
}

internal fun buildFileDropResult(files: List<File>): FileDropResult {
    val uniqueFiles = LinkedHashMap<String, File>()
    for (file in files) {
        val key = runCatching { file.canonicalPath }.getOrElse { file.absolutePath }
        uniqueFiles.putIfAbsent(key, file)
    }

    val sources = mutableListOf<LocalFileSource>()
    var skippedDirs = 0

    for (file in uniqueFiles.values) {
        if (!file.exists()) continue
        when {
            file.isDirectory -> skippedDirs++
            file.isFile && file.canRead() -> sources.add(JvmFileSource(file))
        }
    }

    return FileDropResult(
        files = sources,
        skippedDirectoriesCount = skippedDirs
    )
}
