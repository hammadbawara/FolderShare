package com.hz_apps.foldershare.ui.navigation

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.hz_apps.foldershare.core.explorer.model.RemoteTargetDevice
import com.hz_apps.foldershare.core.transfer.IncomingShareManager
import com.hz_apps.foldershare.feature.devices.DevicesScreen
import com.hz_apps.foldershare.feature.devices.DevicesViewModel
import com.hz_apps.foldershare.feature.explorer.FileExplorerScreen
import com.hz_apps.foldershare.feature.explorer.FileExplorerViewModel
import com.hz_apps.foldershare.feature.onboarding.GetOnOtherDevicesDialog
import com.hz_apps.foldershare.feature.onboarding.OnboardingScreen
import com.hz_apps.foldershare.feature.onboarding.OnboardingViewModel
import com.hz_apps.foldershare.feature.settings.AboutScreen
import com.hz_apps.foldershare.feature.settings.SettingsScreen
import com.hz_apps.foldershare.feature.settings.SettingsViewModel
import com.hz_apps.foldershare.feature.share.ShareScreen
import com.hz_apps.foldershare.feature.share.ShareViewModel
import com.hz_apps.foldershare.getPlatform
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun FolderShareAppContent() {
    val isTv = remember { getPlatform().isTv }
    val onboardingViewModel: OnboardingViewModel = koinViewModel()
    val onboardingState by onboardingViewModel.uiState.collectAsStateWithLifecycle()
    val incomingShareManager: IncomingShareManager = koinInject()
    val pendingShare by incomingShareManager.pendingShare.collectAsStateWithLifecycle()

    val topLevelRoutes = remember(isTv) {
        if (isTv) {
            setOf(DevicesRoute)
        } else {
            setOf(DevicesRoute, ShareRoute, SettingsRoute)
        }
    }
    val navState = rememberNavState(
        startRoute = DevicesRoute,
        topLevelRoutes = topLevelRoutes
    )
    val navigator = remember(navState) { Navigator(navState) }

    LaunchedEffect(pendingShare?.id) {
        if (pendingShare != null) {
            navigator.resetTo(DevicesRoute)
        }
    }

    if (!onboardingState.isLoaded) {
        return
    }

    if (onboardingState.showOnboarding) {
        OnboardingScreen(
            onFinishToDevices = {
                onboardingViewModel.completeOnboarding()
                navigator.activate(DevicesRoute)
            },
            onFinishToShare = {
                onboardingViewModel.completeOnboarding()
                if (!isTv) {
                    navigator.activate(ShareRoute)
                } else {
                    navigator.activate(DevicesRoute)
                }
            }
        )
        return
    }

    val currentRoute = navState.currentBackstack.lastOrNull()
    val topLevelRoute = navState.topLevelRoute

    val selectedDestination = when (topLevelRoute) {
        is DevicesRoute -> NavDestination.DEVICES
        is ShareRoute -> NavDestination.SHARE
        is SettingsRoute -> NavDestination.SETTINGS
        else -> NavDestination.DEVICES
    }

    val entryProvider = entryProvider {
        entry<DevicesRoute> {
            val viewModel: DevicesViewModel = koinViewModel()
            val navigateToFileExplorer: (RemoteTargetDevice, String?, String?) -> Unit = { targetDevice, username, password ->
                navigator.add(
                    FileExplorerRoute(
                        device = targetDevice,
                        username = username,
                        password = password,
                        path = "/"
                    )
                )
            }
            DevicesScreen(
                viewModel = viewModel,
                pendingShare = pendingShare,
                onCancelPendingShare = { incomingShareManager.clearPendingShare() },
                onDeviceClick = { device ->
                    viewModel.connectToDevice(
                        device = device,
                        onNavigateToFileExplorer = navigateToFileExplorer
                    )
                },
                onNavigateToFileExplorer = navigateToFileExplorer,
                onGetOnOtherDevicesClick = { onboardingViewModel.openDownloadDialog() },
                modifier = Modifier.fillMaxSize()
            )
        }
        entry<ShareRoute> {
            val viewModel: ShareViewModel = koinViewModel()
            ShareScreen(
                viewModel = viewModel,
                modifier = Modifier.fillMaxSize()
            )
        }
        entry<SettingsRoute> {
            val viewModel: SettingsViewModel = koinViewModel()
            SettingsScreen(
                viewModel = viewModel,
                onBackClick = { navigator.goBack() },
                onShowDownloadDevicesClick = { onboardingViewModel.openDownloadDialog() },
                onAboutClick = { navigator.add(AboutRoute) },
                modifier = Modifier.fillMaxSize()
            )
        }
        entry<AboutRoute> {
            AboutScreen(
                onBackClick = { navigator.goBack() },
                onShowDownloadDevicesClick = { onboardingViewModel.openDownloadDialog() },
                modifier = Modifier.fillMaxSize()
            )
        }
        entry<FileExplorerRoute> { route ->
            val viewModel: FileExplorerViewModel = koinViewModel(key = "${route.device.id}:${route.path}")
            LaunchedEffect(route) {
                if (viewModel.uiState.value.device == null) {
                    viewModel.setTargetDevice(
                        device = route.device,
                        username = route.username,
                        password = route.password,
                        initialPath = route.path
                    )
                }
            }
            FileExplorerScreen(
                viewModel = viewModel,
                pendingShare = pendingShare,
                onCancelPendingShare = { incomingShareManager.clearPendingShare() },
                onPendingShareUploaded = { incomingShareManager.clearPendingShare() },
                onBackClick = { navigator.goBack() },
                onNavigateToFolder = { newPath ->
                    navigator.add(
                        FileExplorerRoute(
                            device = route.device,
                            username = route.username,
                            password = route.password,
                            path = newPath
                        )
                    )
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    val defaultTransitionSpec = remember {
        fadeIn(
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        ) + scaleIn(
            initialScale = 0.97f,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        ) togetherWith fadeOut(
            animationSpec = tween(durationMillis = 180, easing = FastOutLinearInEasing)
        )
    }

    val defaultPopTransitionSpec = remember {
        fadeIn(
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        ) togetherWith (
            fadeOut(
                animationSpec = tween(durationMillis = 180, easing = FastOutLinearInEasing)
            ) + scaleOut(
                targetScale = 0.97f,
                animationSpec = tween(durationMillis = 180, easing = FastOutLinearInEasing)
            )
        )
    }

    if (!isTv && pendingShare == null && currentRoute in topLevelRoutes) {
        NavigationSuiteScaffold(
            navigationSuiteColors = NavigationSuiteDefaults.colors(
                navigationRailContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                navigationBarContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            navigationSuiteItems = {
                NavDestination.entries.forEach { destination ->
                    val isSelected = selectedDestination == destination
                    item(
                        selected = isSelected,
                        onClick = {
                            val newRoute = when (destination) {
                                NavDestination.DEVICES -> DevicesRoute
                                NavDestination.SHARE -> ShareRoute
                                NavDestination.SETTINGS -> SettingsRoute
                            }
                            navigator.activate(newRoute)
                        },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                                contentDescription = destination.title
                            )
                        },
                        label = { Text(destination.title) }
                    )
                }
            }
        ) {
            val entries = navState.toDecoratedEntries(entryProvider)
            NavDisplay(
                entries = entries,
                onBack = { navigator.goBack() },
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                transitionSpec = { defaultTransitionSpec },
                popTransitionSpec = { defaultPopTransitionSpec }
            )
        }
    } else {
        val entries = navState.toDecoratedEntries(entryProvider)
        NavDisplay(
            entries = entries,
            onBack = { navigator.goBack() },
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            transitionSpec = { defaultTransitionSpec },
            popTransitionSpec = { defaultPopTransitionSpec }
        )
    }

    if (onboardingState.isDownloadDialogOpen) {
        GetOnOtherDevicesDialog(
            onDismiss = { onboardingViewModel.closeDownloadDialog() }
        )
    }
}
