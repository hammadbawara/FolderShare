package com.hz_apps.foldershare.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Shared top-level screen container providing centered `768.dp` max-width layout,
 * consistent padding, status bar insets, TV focus handling, [ScreenHeader], and optional scrollbar.
 */
@Composable
fun AppScreenContainer(
    title: String,
    modifier: Modifier = Modifier,
    headerActions: @Composable RowScope.() -> Unit = {},
    scrollState: ScrollState? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 768.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .tvFocusContainer()
                .then(if (scrollState != null) Modifier.verticalScroll(scrollState) else Modifier)
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            ScreenHeader(
                title = title,
                actions = headerActions
            )
            content()
        }

        if (scrollState != null) {
            VerticalScrollbar(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(),
                adapter = rememberScrollbarAdapter(scrollState)
            )
        }
    }
}
