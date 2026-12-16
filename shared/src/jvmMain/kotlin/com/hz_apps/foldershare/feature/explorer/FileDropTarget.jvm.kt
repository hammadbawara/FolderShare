package com.hz_apps.foldershare.feature.explorer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragData
import androidx.compose.ui.draganddrop.awtTransferable
import androidx.compose.ui.draganddrop.dragData
import com.hz_apps.foldershare.core.explorer.model.LocalFileSource
import com.hz_apps.foldershare.core.explorer.util.getPlatformFileHandler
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
private fun DragAndDropEvent.isInternalDragOutEvent(): Boolean {
    if (InternalDragOutTracker.isDraggingOut) {
        return true
    }
    return runCatching {
        val transferable = awtTransferable
        if (transferable is RemoteFileTransferable) {
            return@runCatching true
        }
        val internalFlavor = INTERNAL_DRAG_OUT_FLAVOR
        internalFlavor != null && transferable.isDataFlavorSupported(internalFlavor)
    }.getOrDefault(false)
}

@OptIn(ExperimentalComposeUiApi::class)
actual fun DragAndDropEvent.hasFilePayload(): Boolean {
    if (isInternalDragOutEvent()) {
        return false
    }
    return runCatching {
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
            if (event.isInternalDragOutEvent()) {
                FileDropResult()
            } else {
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

                val dragOutDir = runCatching {
                    File((getPlatformFileHandler().getTemporaryDirectory() / "drag-out").toString())
                }.getOrNull()

                buildFileDropResult(files, excludedDirectory = dragOutDir)
            }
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

internal fun buildFileDropResult(
    files: List<File>,
    excludedDirectory: File? = null
): FileDropResult {
    val excludedCanonicalPrefix = excludedDirectory?.let { dir ->
        val path = runCatching { dir.canonicalPath }.getOrElse { dir.absolutePath }
        if (path.endsWith(File.separator)) path else path + File.separator
    }

    val uniqueFiles = LinkedHashMap<String, File>()
    for (file in files) {
        val key = runCatching { file.canonicalPath }.getOrElse { file.absolutePath }
        if (excludedCanonicalPrefix != null && key.startsWith(excludedCanonicalPrefix)) {
            continue
        }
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
