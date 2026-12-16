package com.hz_apps.foldershare

import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.hz_apps.foldershare.core.discovery.AndroidContextProvider
import com.hz_apps.foldershare.core.explorer.util.PlatformFileHandler
import com.hz_apps.foldershare.core.transfer.IncomingShareManager
import com.hz_apps.foldershare.core.transfer.extractSharedFiles
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.init
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val platformFileHandler: PlatformFileHandler by inject()
    private val incomingShareManager: IncomingShareManager by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        FileKit.init(this)
        AndroidContextProvider.applicationContext = applicationContext

        if (savedInstanceState == null) {
            handleIncomingShareIntent(intent)
            CoroutineScope(Dispatchers.IO).launch {
                platformFileHandler.clearTemporaryDirectory()
            }
        }

        setContent {
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        val sharedFiles = extractSharedFiles(applicationContext, intent)
        if (sharedFiles.isNotEmpty()) {
            incomingShareManager.setPendingShare(sharedFiles)
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            incomingShareManager.clearPendingShare()
            CoroutineScope(Dispatchers.IO).launch {
                platformFileHandler.clearTemporaryDirectory()
            }
        }
        super.onDestroy()
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}