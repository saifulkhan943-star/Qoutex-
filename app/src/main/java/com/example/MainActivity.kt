package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.DashboardScreen
import com.example.ui.GuideScreen
import com.example.ui.MainViewModel
import com.example.ui.TerminalTopBar
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.QuotexPanelTheme
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.LocaleHelper
import com.example.util.PermissionHelper

private enum class AppDestination {
    PANEL,
    GUIDE
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            QuotexPanelTheme {
                QuotexPanelApp()
            }
        }
    }
}

@Composable
fun QuotexPanelApp(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.PANEL) }

    val localizedContext = remember(context, uiState.settings.languageCode) {
        LocaleHelper.localizedContext(context, uiState.settings.languageCode)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions()
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        if (!granted) {
            PermissionHelper.openNotificationSettings(context)
        }
    }

    BackHandler(enabled = currentDestination != AppDestination.PANEL) {
        currentDestination = AppDestination.PANEL
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = SlateSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NavigationBarItem(
                            selected = currentDestination == AppDestination.PANEL,
                            onClick = { currentDestination = AppDestination.PANEL },
                            modifier = Modifier.testTag("nav_panel_tab"),
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == AppDestination.PANEL) {
                                        Icons.Rounded.Dashboard
                                    } else {
                                        Icons.Outlined.Dashboard
                                    },
                                    contentDescription = localizedContext.getString(R.string.nav_panel)
                                )
                            },
                            label = { Text(localizedContext.getString(R.string.nav_panel)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = EmeraldPrimary,
                                selectedTextColor = EmeraldPrimary,
                                indicatorColor = EmeraldContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                        NavigationBarItem(
                            selected = currentDestination == AppDestination.GUIDE,
                            onClick = { currentDestination = AppDestination.GUIDE },
                            modifier = Modifier.testTag("nav_guide_tab"),
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == AppDestination.GUIDE) {
                                        Icons.Rounded.MenuBook
                                    } else {
                                        Icons.Outlined.MenuBook
                                    },
                                    contentDescription = localizedContext.getString(R.string.nav_guide)
                                )
                            },
                            label = { Text(localizedContext.getString(R.string.nav_guide)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = EmeraldPrimary,
                                selectedTextColor = EmeraldPrimary,
                                indicatorColor = EmeraldContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = SlateSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NavigationRailItem(
                            selected = currentDestination == AppDestination.PANEL,
                            onClick = { currentDestination = AppDestination.PANEL },
                            modifier = Modifier.testTag("nav_rail_panel_tab"),
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == AppDestination.PANEL) {
                                        Icons.Rounded.Dashboard
                                    } else {
                                        Icons.Outlined.Dashboard
                                    },
                                    contentDescription = localizedContext.getString(R.string.nav_panel)
                                )
                            },
                            label = { Text(localizedContext.getString(R.string.nav_panel)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = EmeraldPrimary,
                                selectedTextColor = EmeraldPrimary,
                                indicatorColor = EmeraldContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                        NavigationRailItem(
                            selected = currentDestination == AppDestination.GUIDE,
                            onClick = { currentDestination = AppDestination.GUIDE },
                            modifier = Modifier.testTag("nav_rail_guide_tab"),
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == AppDestination.GUIDE) {
                                        Icons.Rounded.MenuBook
                                    } else {
                                        Icons.Outlined.MenuBook
                                    },
                                    contentDescription = localizedContext.getString(R.string.nav_guide)
                                )
                            },
                            label = { Text(localizedContext.getString(R.string.nav_guide)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = EmeraldPrimary,
                                selectedTextColor = EmeraldPrimary,
                                indicatorColor = EmeraldContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                    ) {
                        TerminalTopBar(
                            localizedContext = localizedContext,
                            languageCode = uiState.settings.languageCode,
                            onToggleLanguage = viewModel::toggleLanguage
                        )

                        when (currentDestination) {
                            AppDestination.PANEL -> {
                                DashboardScreen(
                                    uiState = uiState,
                                    localizedContext = localizedContext,
                                    onRequestOverlayPermission = {
                                        PermissionHelper.openOverlaySettings(context)
                                    },
                                    onRequestUsageAccess = {
                                        PermissionHelper.openUsageAccessSettings(context)
                                    },
                                    onRequestNotificationPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !uiState.permissions.hasNotifications
                                        ) {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            PermissionHelper.openNotificationSettings(context)
                                        }
                                    },
                                    onPackageInputChanged = viewModel::onPackageInputChanged,
                                    onSavePackage = { viewModel.savePackageName() },
                                    onClearPackage = viewModel::clearPackageName,
                                    onAutoRepeatChanged = viewModel::setAutoRepeatTimer,
                                    onPreviewModeChanged = viewModel::setPreviewEverywhere,
                                    onStartPanel = viewModel::startFloatingPanel,
                                    onStopPanel = viewModel::stopFloatingPanel,
                                    onResetTimer = viewModel::resetTimer,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            AppDestination.GUIDE -> {
                                GuideScreen(
                                    localizedContext = localizedContext,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
