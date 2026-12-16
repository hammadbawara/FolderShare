package com.hz_apps.foldershare

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.hz_apps.foldershare.ui.navigation.FolderShareAppContent
import com.hz_apps.foldershare.ui.theme.FolderShareTheme

@Composable
@Preview
fun App() {
    FolderShareTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            FolderShareAppContent()
        }
    }
}