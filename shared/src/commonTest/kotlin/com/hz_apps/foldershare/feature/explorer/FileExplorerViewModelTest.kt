package com.hz_apps.foldershare.feature.explorer

import com.hz_apps.foldershare.core.discovery.DeviceResolver
import com.hz_apps.foldershare.core.explorer.model.RemoteFile
import com.hz_apps.foldershare.core.explorer.model.RemoteTargetDevice
import com.hz_apps.foldershare.core.explorer.model.WebDavException
import com.hz_apps.foldershare.core.explorer.util.PlatformFileHandler
import com.hz_apps.foldershare.core.transfer.FakeFileTransferController
import com.hz_apps.foldershare.core.transfer.FakeRemoteFileRepository
import com.hz_apps.foldershare.core.transfer.FileTransferManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.Path
import okio.Path.Companion.toPath
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RecordingPlatformFileHandler : PlatformFileHandler {
    var openedUrl: String? = null
    var openedMimeType: String? = null
    var openedTitle: String? = null
    var openedLocalPath: Path? = null
    var openedLocalMimeType: String? = null
    var openedLocalTitle: String? = null

    override fun getDefaultDownloadDirectory(): Path = "/downloads".toPath()
    override fun getTemporaryDirectory(): Path = "/temp".toPath()
    override fun getDownloadDestinationPath(fileName: String, customDirectory: Path?): Path =
        (customDirectory ?: getDefaultDownloadDirectory()) / fileName

    override fun openFile(downloadUrl: String, mimeType: String?, title: String?, fileSize: Long?, rawUrl: String?) {
        openedUrl = downloadUrl
        openedMimeType = mimeType
        openedTitle = title
    }

    override fun openLocalFile(filePath: Path, mimeType: String?, title: String?) {
        openedLocalPath = filePath
        openedLocalMimeType = mimeType
        openedLocalTitle = title
    }

    override fun shareFile(downloadUrl: String, title: String) {}
    override fun copyToClipboard(text: String) {}
}

class TestDeviceResolver : DeviceResolver {
    private val _deviceFlow = MutableStateFlow<RemoteTargetDevice?>(null)
    override fun observeDeviceEndpoint(deviceId: String): StateFlow<RemoteTargetDevice?> = _deviceFlow.asStateFlow()
    override fun resolveEndpoint(deviceId: String, fallback: RemoteTargetDevice?): RemoteTargetDevice? = fallback
    override fun resolveDevice(deviceId: String): com.hz_apps.foldershare.core.discovery.DiscoveredDevice? = null
    override fun observeDevice(deviceId: String): kotlinx.coroutines.flow.Flow<com.hz_apps.foldershare.core.discovery.DiscoveredDevice?> = kotlinx.coroutines.flow.emptyFlow()
    override fun registerManualDevice(device: RemoteTargetDevice) {
        _deviceFlow.value = device
    }
    override fun refresh() {}
}

@OptIn(ExperimentalCoroutinesApi::class)
class FileExplorerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val testDevice = RemoteTargetDevice(
        id = "dev-1",
        name = "Test Laptop",
        hostAddress = "192.168.1.100",
        port = 8080,
        isHttps = false
    )

    private val testFolder = RemoteFile(
        name = "Documents",
        path = "/Documents",
        isDirectory = true,
        size = 0L,
        lastModifiedTimestamp = 0L
    )

    private val testFile = RemoteFile(
        name = "report.pdf",
        path = "/Documents/report.pdf",
        isDirectory = false,
        size = 1024L,
        lastModifiedTimestamp = 0L
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testOnFileClickOnDirectoryNavigatesToFolder() = runTest(testDispatcher) {
        val repo = FakeRemoteFileRepository()
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        viewModel.onFileClick(testFolder)
        advanceUntilIdle()

        assertEquals("/Documents", viewModel.uiState.value.currentPath)
        assertNull(viewModel.uiState.value.selectedFileForOpenOptions)
    }

    @Test
    fun testOnFileClickOnFileShowsOpenOptionsDialog() = runTest(testDispatcher) {
        val repo = FakeRemoteFileRepository()
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        viewModel.onFileClick(testFile)
        advanceUntilIdle()

        assertEquals(testFile, viewModel.uiState.value.selectedFileForOpenOptions)

        viewModel.dismissOpenFileOptionsDialog()
        assertNull(viewModel.uiState.value.selectedFileForOpenOptions)
    }

    @Test
    fun testDirectOpenFileExecutesPlatformOpen() = runTest(testDispatcher) {
        val repo = object : FakeRemoteFileRepository() {
            override suspend fun getDownloadUrl(deviceId: String, path: String, fallbackDevice: RemoteTargetDevice?): String {
                return "http://192.168.1.100:8080/Documents/report.pdf"
            }
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        viewModel.showOpenFileOptionsDialog(testFile)
        assertEquals(testFile, viewModel.uiState.value.selectedFileForOpenOptions)

        viewModel.directOpenFile(testFile)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.selectedFileForOpenOptions)
        assertEquals("http://192.168.1.100:8080/Documents/report.pdf", platformHandler.openedUrl)
        assertEquals("report.pdf", platformHandler.openedTitle)
        assertEquals("application/pdf", platformHandler.openedMimeType)
    }

    @Test
    fun testTempSaveAndOpenFileDownloadsToTempAndOpensLocalFile() = runTest(testDispatcher) {
        val repo = FakeRemoteFileRepository().apply {
            downloadResultToReturn = Result.success("/temp/report.pdf")
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        viewModel.showOpenFileOptionsDialog(testFile)
        assertEquals(testFile, viewModel.uiState.value.selectedFileForOpenOptions)

        viewModel.tempSaveAndOpenFile(testFile)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.selectedFileForOpenOptions)
        assertEquals("/temp/report.pdf".toPath(), platformHandler.openedLocalPath)
        assertEquals("report.pdf", platformHandler.openedLocalTitle)
        assertEquals("application/pdf", platformHandler.openedLocalMimeType)
    }

    @Test
    fun testUploadFilesRefreshesListAndSetsUserMessageOnSuccess() = runTest(testDispatcher) {
        var listFilesCallCount = 0
        val initialListing = com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
            files = emptyList(),
            isWriteAllowed = true
        )
        val refreshedListing = com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
            files = listOf(testFile),
            isWriteAllowed = true
        )

        val repo = object : FakeRemoteFileRepository() {
            override suspend fun listFiles(
                deviceId: String,
                path: String,
                fallbackDevice: RemoteTargetDevice?
            ): Result<com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult> {
                listFilesCallCount++
                return Result.success(if (listFilesCallCount == 1) initialListing else refreshedListing)
            }
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        assertEquals(1, listFilesCallCount)
        assertEquals(emptyList(), viewModel.uiState.value.files)

        val localSource = object : com.hz_apps.foldershare.core.explorer.model.LocalFileSource {
            override val name: String = "report.pdf"
            override val size: Long = 1024L
            override fun openStream(): java.io.InputStream = java.io.ByteArrayInputStream(ByteArray(1024))
        }

        viewModel.uploadFiles(listOf(localSource))
        advanceUntilIdle()

        assertEquals(2, listFilesCallCount)
        assertEquals(listOf(testFile), viewModel.uiState.value.files)
        assertEquals("Uploaded 'report.pdf'", viewModel.uiState.value.userMessage)
    }

    @Test
    fun testNavigateToFolderAndNavigateUpRestoresTargetFocusPath() = runTest(testDispatcher) {
        val repo = FakeRemoteFileRepository()
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        assertEquals("/", viewModel.uiState.value.currentPath)

        // Navigate into /Documents
        viewModel.navigateToFolder(testFolder)
        advanceUntilIdle()
        assertEquals("/Documents", viewModel.uiState.value.currentPath)

        // Navigate up back to "/"
        val canNavigateUp = viewModel.navigateUp()
        advanceUntilIdle()

        assertEquals(true, canNavigateUp)
        assertEquals("/", viewModel.uiState.value.currentPath)
        // Verify target focus path points to the subfolder we just left
        assertEquals("/Documents", viewModel.uiState.value.targetFocusPath)
    }

    @Test
    fun testSetFocusedPathRetainsFocusAcrossRefresh() = runTest(testDispatcher) {
        val repo = FakeRemoteFileRepository()
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        val initialFocusPath = viewModel.uiState.value.targetFocusPath
        viewModel.setFocusedPath("/Documents/report.pdf")
        assertEquals(initialFocusPath, viewModel.uiState.value.targetFocusPath)

        viewModel.refresh()
        advanceUntilIdle()
        assertEquals("/Documents/report.pdf", viewModel.uiState.value.targetFocusPath)
    }

    @Test
    fun testSaveToDeviceSetsTickmarkSuccessUserMessageWithPath() = runTest(testDispatcher) {
        val repo = FakeRemoteFileRepository()
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        viewModel.saveToDevice(testFile)
        advanceUntilIdle()

        assertEquals(
            "✓ report.pdf is downloaded to /downloads/report.pdf successfully",
            viewModel.uiState.value.userMessage
        )
    }

    @Test
    fun testSetTransferShowMoreExpandedPersistsInClientPreferenceDao() = runTest(testDispatcher) {
        val repo = FakeRemoteFileRepository()
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val prefFlow = MutableStateFlow<com.hz_apps.foldershare.data.database.ClientPreferenceEntity?>(
            com.hz_apps.foldershare.data.database.ClientPreferenceEntity(isTransferShowMoreExpanded = false)
        )
        val fakeClientPreferenceDao = object : com.hz_apps.foldershare.data.database.ClientPreferenceDao {
            override fun getClientPreferenceFlow() = prefFlow.asStateFlow()
            override suspend fun getClientPreference() = prefFlow.value
            override suspend fun insertOrUpdateClientPreference(
                preference: com.hz_apps.foldershare.data.database.ClientPreferenceEntity
            ) {
                prefFlow.value = preference
            }
        }

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager,
            clientPreferenceDao = fakeClientPreferenceDao
        )
        advanceUntilIdle()

        assertEquals(false, viewModel.uiState.value.isTransferShowMoreExpanded)

        viewModel.setTransferShowMoreExpanded(true)
        advanceUntilIdle()

        assertEquals(true, viewModel.uiState.value.isTransferShowMoreExpanded)
        assertEquals(true, fakeClientPreferenceDao.getClientPreference()?.isTransferShowMoreExpanded)
    }

    @Test
    fun testLoadDirectoryFailureSetsErrorMessageAndClearsOnRetry() = runTest(testDispatcher) {
        var shouldFail = true
        val repo = object : FakeRemoteFileRepository() {
            override suspend fun listFiles(
                deviceId: String,
                path: String,
                fallbackDevice: RemoteTargetDevice?
            ): Result<com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult> {
                return if (shouldFail) {
                    Result.failure(WebDavException.NetworkError("Connection refused. Make sure Folder Share is running on the device."))
                } else {
                    Result.success(
                        com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
                            files = listOf(testFile),
                            isWriteAllowed = true
                        )
                    )
                }
            }
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        val errorMsg = viewModel.uiState.value.errorMessage
        kotlin.test.assertNotNull(errorMsg)
        kotlin.test.assertFalse(errorMsg.contains("http://"))

        shouldFail = false
        viewModel.refresh()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.errorMessage)
        assertEquals(listOf(testFile), viewModel.uiState.value.files)
    }

    @Test
    fun testActionFailureSetsErrorUserMessageAndClearResetsFlag() = runTest(testDispatcher) {
        val repo = object : FakeRemoteFileRepository() {
            override suspend fun listFiles(
                deviceId: String,
                path: String,
                fallbackDevice: RemoteTargetDevice?
            ) = Result.success(
                com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
                    files = emptyList(),
                    isWriteAllowed = true
                )
            )

            override suspend fun createFolder(
                deviceId: String,
                parentPath: String,
                folderName: String,
                fallbackDevice: RemoteTargetDevice?
            ): Result<Unit> = Result.failure(
                WebDavException.MethodNotAllowed(
                    serverReason = "Resource already exists",
                    message = "A file or folder with that name already exists"
                )
            )
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        viewModel.createFolder("Photos")
        advanceUntilIdle()

        assertEquals("A file or folder with that name already exists", viewModel.uiState.value.userMessage)
        assertEquals(true, viewModel.uiState.value.isUserMessageError)

        viewModel.clearUserMessage()
        assertNull(viewModel.uiState.value.userMessage)
        assertEquals(false, viewModel.uiState.value.isUserMessageError)
    }

    @Test
    fun testUploadInReadOnlyFolderShowsErrorMessageWithoutTransferDialog() = runTest(testDispatcher) {
        val repo = object : FakeRemoteFileRepository() {
            override suspend fun listFiles(
                deviceId: String,
                path: String,
                fallbackDevice: RemoteTargetDevice?
            ) = Result.success(
                com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
                    files = emptyList(),
                    isWriteAllowed = false
                )
            )
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        val localSource = object : com.hz_apps.foldershare.core.explorer.model.LocalFileSource {
            override val name: String = "report.pdf"
            override val size: Long = 1024L
            override fun openStream(): java.io.InputStream = java.io.ByteArrayInputStream(ByteArray(1024))
        }

        viewModel.uploadFiles(listOf(localSource))

        assertNull(viewModel.uiState.value.transferProgress)
        assertEquals("This folder is read-only. You can't upload files here.", viewModel.uiState.value.userMessage)
        assertEquals(true, viewModel.uiState.value.isUserMessageError)
    }

    @Test
    fun testOnFilesDroppedInWritableFolderUploadsFiles() = runTest(testDispatcher) {
        val uploadedNames = mutableListOf<String>()
        val repo = object : FakeRemoteFileRepository() {
            override suspend fun listFiles(
                deviceId: String,
                path: String,
                fallbackDevice: RemoteTargetDevice?
            ) = Result.success(
                com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
                    files = emptyList(),
                    isWriteAllowed = true
                )
            )

            override suspend fun uploadFile(
                deviceId: String,
                parentPath: String,
                localFileSource: com.hz_apps.foldershare.core.explorer.model.LocalFileSource,
                onProgress: ((bytesUploaded: Long, totalBytes: Long?) -> Unit)?,
                fallbackDevice: RemoteTargetDevice?
            ): Result<Unit> {
                uploadedNames.add("$parentPath:${localFileSource.name}")
                return Result.success(Unit)
            }
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice, initialPath = "/Uploads")
        advanceUntilIdle()

        val localSource = object : com.hz_apps.foldershare.core.explorer.model.LocalFileSource {
            override val name: String = "photo.jpg"
            override val size: Long = 512L
            override fun openStream(): java.io.InputStream = java.io.ByteArrayInputStream(ByteArray(512))
        }

        viewModel.onFilesDropped(listOf(localSource))
        advanceUntilIdle()

        assertEquals(listOf("/Uploads:photo.jpg"), uploadedNames)
        assertEquals("Uploaded 'photo.jpg'", viewModel.uiState.value.userMessage)
        assertEquals(false, viewModel.uiState.value.isUserMessageError)
    }

    @Test
    fun testOnFilesDroppedInReadOnlyFolderShowsErrorWithoutUploading() = runTest(testDispatcher) {
        var uploadCalled = false
        val repo = object : FakeRemoteFileRepository() {
            override suspend fun listFiles(
                deviceId: String,
                path: String,
                fallbackDevice: RemoteTargetDevice?
            ) = Result.success(
                com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
                    files = emptyList(),
                    isWriteAllowed = false
                )
            )

            override suspend fun uploadFile(
                deviceId: String,
                parentPath: String,
                localFileSource: com.hz_apps.foldershare.core.explorer.model.LocalFileSource,
                onProgress: ((bytesUploaded: Long, totalBytes: Long?) -> Unit)?,
                fallbackDevice: RemoteTargetDevice?
            ): Result<Unit> {
                uploadCalled = true
                return Result.success(Unit)
            }
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice, initialPath = "/ReadOnly")
        advanceUntilIdle()

        val localSource = object : com.hz_apps.foldershare.core.explorer.model.LocalFileSource {
            override val name: String = "notes.txt"
            override val size: Long = 16L
            override fun openStream(): java.io.InputStream = java.io.ByteArrayInputStream(ByteArray(16))
        }

        viewModel.onFilesDropped(listOf(localSource))
        advanceUntilIdle()

        assertEquals(false, uploadCalled)
        assertNull(viewModel.uiState.value.transferProgress)
        assertEquals("This folder is read-only. You can't upload files here.", viewModel.uiState.value.userMessage)
        assertEquals(true, viewModel.uiState.value.isUserMessageError)
    }

    @Test
    fun testOnFilesDroppedWhileTransferInProgressShowsErrorAndPreservesTransfer() = runTest(testDispatcher) {
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        val uploadedNames = mutableListOf<String>()
        val repo = object : FakeRemoteFileRepository() {
            override suspend fun listFiles(
                deviceId: String,
                path: String,
                fallbackDevice: RemoteTargetDevice?
            ) = Result.success(
                com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
                    files = emptyList(),
                    isWriteAllowed = true
                )
            )

            override suspend fun uploadFile(
                deviceId: String,
                parentPath: String,
                localFileSource: com.hz_apps.foldershare.core.explorer.model.LocalFileSource,
                onProgress: ((bytesUploaded: Long, totalBytes: Long?) -> Unit)?,
                fallbackDevice: RemoteTargetDevice?
            ): Result<Unit> {
                uploadedNames.add(localFileSource.name)
                gate.await()
                return Result.success(Unit)
            }
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        val firstFile = object : com.hz_apps.foldershare.core.explorer.model.LocalFileSource {
            override val name: String = "first.bin"
            override val size: Long = 100L
            override fun openStream(): java.io.InputStream = java.io.ByteArrayInputStream(ByteArray(100))
        }
        val secondFile = object : com.hz_apps.foldershare.core.explorer.model.LocalFileSource {
            override val name: String = "second.bin"
            override val size: Long = 100L
            override fun openStream(): java.io.InputStream = java.io.ByteArrayInputStream(ByteArray(100))
        }

        viewModel.onFilesDropped(listOf(firstFile))
        testScheduler.runCurrent()

        viewModel.onFilesDropped(listOf(secondFile))
        testScheduler.runCurrent()

        assertEquals("A file transfer is already in progress.", viewModel.uiState.value.userMessage)
        assertEquals(true, viewModel.uiState.value.isUserMessageError)
        assertEquals("first.bin", viewModel.uiState.value.transferProgress?.fileName)

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("first.bin"), uploadedNames)
    }

    @Test
    fun testOnFilesDroppedOnlyDirectoriesShowsUnsupportedMessage() = runTest(testDispatcher) {
        val repo = object : FakeRemoteFileRepository() {
            override suspend fun listFiles(
                deviceId: String,
                path: String,
                fallbackDevice: RemoteTargetDevice?
            ) = Result.success(
                com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
                    files = emptyList(),
                    isWriteAllowed = true
                )
            )
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        viewModel.onFilesDropped(emptyList(), skippedDirectoriesCount = 2)

        assertEquals(
            "Uploading folders via drag and drop is not supported. Please drop files instead.",
            viewModel.uiState.value.userMessage
        )
        assertEquals(true, viewModel.uiState.value.isUserMessageError)
    }

    @Test
    fun testDownloadFileForDragOutDownloadsIntoTempDragOutDir() = runTest(testDispatcher) {
        val repo = object : FakeRemoteFileRepository() {
            override suspend fun listFiles(
                deviceId: String,
                path: String,
                fallbackDevice: RemoteTargetDevice?
            ) = Result.success(
                com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
                    files = listOf(testFile),
                    isWriteAllowed = true
                )
            )
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        val result = viewModel.downloadFileForDragOut(testFile)
        assertEquals(true, result.isSuccess)
        val savedPath = result.getOrNull()
        assertEquals("report.pdf", savedPath?.name)
        assertEquals(true, savedPath?.toString()?.startsWith("/temp/drag-out/"))
        assertEquals(savedPath, repo.lastDownloadDestinationPath)
    }

    @Test
    fun testDownloadFileForDragOutCancelsCleanlyViaTransferManager() = runTest(testDispatcher) {
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        val repo = object : FakeRemoteFileRepository() {
            override suspend fun listFiles(
                deviceId: String,
                path: String,
                fallbackDevice: RemoteTargetDevice?
            ) = Result.success(
                com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
                    files = listOf(testFile),
                    isWriteAllowed = true
                )
            )
        }.apply {
            downloadGate = gate
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        val deferredResult = async { viewModel.downloadFileForDragOut(testFile) }
        testScheduler.runCurrent()

        assertEquals("report.pdf", viewModel.uiState.value.transferProgress?.fileName)

        viewModel.cancelTransfer()
        advanceUntilIdle()

        val result = deferredResult.await()
        assertEquals(true, result.isFailure)
        assertNull(viewModel.uiState.value.transferProgress)
    }

    @Test
    fun testDownloadFileForDragOutRejectsDirectory() = runTest(testDispatcher) {
        val repo = object : FakeRemoteFileRepository() {
            override suspend fun listFiles(
                deviceId: String,
                path: String,
                fallbackDevice: RemoteTargetDevice?
            ) = Result.success(
                com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
                    files = listOf(testFolder),
                    isWriteAllowed = true
                )
            )
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        val result = viewModel.downloadFileForDragOut(testFolder)
        assertEquals(true, result.isFailure)
        assertNull(repo.lastDownloadDestinationPath)
    }

    @Test
    fun testSearchQueryFilteringClearsOnNavigationAndComputesCounts() = runTest(testDispatcher) {
        val hiddenFile = RemoteFile(".secret", "/.secret", isDirectory = false, size = 500L)
        val photoFile = RemoteFile("vacation.jpg", "/vacation.jpg", isDirectory = false, size = 2048L)
        val repo = object : FakeRemoteFileRepository() {
            override suspend fun listFiles(
                deviceId: String,
                path: String,
                fallbackDevice: RemoteTargetDevice?
            ) = Result.success(
                com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
                    files = if (path == "/") {
                        listOf(testFolder, testFile, photoFile, hiddenFile)
                    } else {
                        listOf(photoFile)
                    },
                    isWriteAllowed = true
                )
            )
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        // Hidden file excluded by default
        assertEquals(3, viewModel.uiState.value.files.size)

        // Filter case-insensitively
        viewModel.updateSearchQuery("REPORT")
        assertEquals(listOf(testFile), viewModel.uiState.value.files)
        assertEquals(true, viewModel.uiState.value.isFiltered)

        // Clear search restores all visible items
        viewModel.clearSearchQuery()
        assertEquals(3, viewModel.uiState.value.files.size)
        assertEquals(false, viewModel.uiState.value.isFiltered)

        // Navigating to a different directory clears active searchQuery
        viewModel.updateSearchQuery("vac")
        viewModel.loadDirectory("/Documents")
        advanceUntilIdle()
        assertEquals("", viewModel.uiState.value.searchQuery)
        assertEquals(listOf(photoFile), viewModel.uiState.value.files)
    }

    @Test
    fun testToggleSortByFieldFlipsDirectionAndSwitchesField() = runTest(testDispatcher) {
        val smallFile = RemoteFile("a.txt", "/a.txt", isDirectory = false, size = 100L)
        val largeFile = RemoteFile("b.txt", "/b.txt", isDirectory = false, size = 5000L)
        val repo = object : FakeRemoteFileRepository() {
            override suspend fun listFiles(
                deviceId: String,
                path: String,
                fallbackDevice: RemoteTargetDevice?
            ) = Result.success(
                com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
                    files = listOf(smallFile, largeFile),
                    isWriteAllowed = true
                )
            )
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        // Default is NAME ASCENDING -> flip to DESCENDING
        viewModel.toggleSortByField(com.hz_apps.foldershare.core.explorer.model.SortField.NAME)
        assertEquals(com.hz_apps.foldershare.core.explorer.model.SortDirection.DESCENDING, viewModel.uiState.value.sortOption.direction)
        assertEquals(listOf(largeFile, smallFile), viewModel.uiState.value.files)

        // Switch to SIZE -> starts at ASCENDING
        viewModel.toggleSortByField(com.hz_apps.foldershare.core.explorer.model.SortField.SIZE)
        assertEquals(com.hz_apps.foldershare.core.explorer.model.SortField.SIZE, viewModel.uiState.value.sortOption.field)
        assertEquals(com.hz_apps.foldershare.core.explorer.model.SortDirection.ASCENDING, viewModel.uiState.value.sortOption.direction)
        assertEquals(listOf(smallFile, largeFile), viewModel.uiState.value.files)
    }

    @Test
    fun testUploadFilesInvokesOnUploadSuccessOnlyWhenWritable() = runTest(testDispatcher) {
        var isWritable = true
        val repo = object : FakeRemoteFileRepository() {
            override suspend fun listFiles(
                deviceId: String,
                path: String,
                fallbackDevice: RemoteTargetDevice?
            ) = Result.success(
                com.hz_apps.foldershare.core.explorer.repository.DirectoryListingResult(
                    files = emptyList(),
                    isWriteAllowed = isWritable
                )
            )
        }
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )

        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()

        val source = object : com.hz_apps.foldershare.core.explorer.model.LocalFileSource {
            override val name = "shared.txt"
            override val size = 5L
            override fun openStream() = java.io.ByteArrayInputStream("hello".toByteArray())
        }

        var successCalls = 0
        viewModel.uploadFiles(listOf(source), onUploadSuccess = { successCalls++ })
        advanceUntilIdle()
        assertEquals(1, successCalls)

        isWritable = false
        viewModel.refresh()
        advanceUntilIdle()

        viewModel.uploadFiles(listOf(source), onUploadSuccess = { successCalls++ })
        advanceUntilIdle()
        assertEquals(1, successCalls)
    }

    @Test
    fun testExplorerViewAndSortPreferencesPersist() = runTest(testDispatcher) {
        val repo = FakeRemoteFileRepository()
        val platformHandler = RecordingPlatformFileHandler()
        val resolver = TestDeviceResolver()
        val transferController = FakeFileTransferController()
        val transferManager = FileTransferManager(repo, transferController, resolver, platformHandler, testDispatcher)

        val prefFlow = MutableStateFlow<com.hz_apps.foldershare.data.database.ClientPreferenceEntity?>(
            com.hz_apps.foldershare.data.database.ClientPreferenceEntity(
                explorerItemSize = "SMALL",
                explorerViewMode = "DETAILED",
                explorerSortField = "SIZE",
                explorerSortDirection = "DESCENDING",
                explorerDirectoriesFirst = false,
                explorerShowHiddenFiles = true
            )
        )
        val fakeClientPreferenceDao = object : com.hz_apps.foldershare.data.database.ClientPreferenceDao {
            override fun getClientPreferenceFlow() = prefFlow
            override suspend fun getClientPreference() = prefFlow.value
            override suspend fun insertOrUpdateClientPreference(
                preference: com.hz_apps.foldershare.data.database.ClientPreferenceEntity
            ) {
                prefFlow.value = preference
            }
        }

        val defaultViewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager
        )
        assertEquals(com.hz_apps.foldershare.core.explorer.model.FileItemSize.MEDIUM, defaultViewModel.uiState.value.fileItemSize)
        assertEquals(com.hz_apps.foldershare.core.explorer.model.FileViewMode.COMPACT, defaultViewModel.uiState.value.fileViewMode)
        assertEquals(com.hz_apps.foldershare.core.explorer.model.FileSortOption(), defaultViewModel.uiState.value.sortOption)

        val viewModel = FileExplorerViewModel(
            repository = repo,
            platformFileHandler = platformHandler,
            deviceResolver = resolver,
            fileTransferManager = transferManager,
            clientPreferenceDao = fakeClientPreferenceDao
        )
        advanceUntilIdle()

        // Restored from DAO
        assertEquals(com.hz_apps.foldershare.core.explorer.model.FileItemSize.SMALL, viewModel.uiState.value.fileItemSize)
        assertEquals(com.hz_apps.foldershare.core.explorer.model.FileViewMode.DETAILED, viewModel.uiState.value.fileViewMode)
        assertEquals(
            com.hz_apps.foldershare.core.explorer.model.FileSortOption(
                field = com.hz_apps.foldershare.core.explorer.model.SortField.SIZE,
                direction = com.hz_apps.foldershare.core.explorer.model.SortDirection.DESCENDING,
                directoriesFirst = false,
                showHiddenFiles = true
            ),
            viewModel.uiState.value.sortOption
        )

        // Updated and persisted
        viewModel.updateFileItemSize(com.hz_apps.foldershare.core.explorer.model.FileItemSize.LARGE)
        viewModel.updateFileViewMode(com.hz_apps.foldershare.core.explorer.model.FileViewMode.COMPACT)
        viewModel.toggleShowHiddenFiles()
        advanceUntilIdle()

        assertEquals(com.hz_apps.foldershare.core.explorer.model.FileItemSize.LARGE, viewModel.uiState.value.fileItemSize)
        assertEquals(com.hz_apps.foldershare.core.explorer.model.FileViewMode.COMPACT, viewModel.uiState.value.fileViewMode)
        assertEquals(false, viewModel.uiState.value.sortOption.showHiddenFiles)
        assertEquals("LARGE", fakeClientPreferenceDao.getClientPreference()?.explorerItemSize)
        assertEquals("COMPACT", fakeClientPreferenceDao.getClientPreference()?.explorerViewMode)
        assertEquals("SIZE", fakeClientPreferenceDao.getClientPreference()?.explorerSortField)
        assertEquals("DESCENDING", fakeClientPreferenceDao.getClientPreference()?.explorerSortDirection)
        assertEquals(false, fakeClientPreferenceDao.getClientPreference()?.explorerDirectoriesFirst)
        assertEquals(false, fakeClientPreferenceDao.getClientPreference()?.explorerShowHiddenFiles)

        // Preserved across setTargetDevice
        viewModel.setTargetDevice(testDevice)
        advanceUntilIdle()
        assertEquals(com.hz_apps.foldershare.core.explorer.model.FileItemSize.LARGE, viewModel.uiState.value.fileItemSize)
        assertEquals(com.hz_apps.foldershare.core.explorer.model.FileViewMode.COMPACT, viewModel.uiState.value.fileViewMode)
        assertEquals(com.hz_apps.foldershare.core.explorer.model.SortField.SIZE, viewModel.uiState.value.sortOption.field)
    }
}
