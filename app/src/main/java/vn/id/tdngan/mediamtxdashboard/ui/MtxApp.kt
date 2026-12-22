package vn.id.tdngan.mediamtxdashboard.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import vn.id.tdngan.mediamtxdashboard.ui.components.ServerProfileSheet
import vn.id.tdngan.mediamtxdashboard.ui.screens.AuthScreen
import vn.id.tdngan.mediamtxdashboard.ui.screens.ConfigScreen
import vn.id.tdngan.mediamtxdashboard.ui.screens.DashboardScreen
import vn.id.tdngan.mediamtxdashboard.ui.screens.PathsScreen
import vn.id.tdngan.mediamtxdashboard.ui.screens.RecordingsScreen
import vn.id.tdngan.mediamtxdashboard.ui.screens.SessionsScreen
import vn.id.tdngan.mediamtxdashboard.ui.state.MainViewModel
import vn.id.tdngan.mediamtxdashboard.ui.theme.MtxDashboardTheme
import kotlinx.coroutines.launch

enum class AppDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    DASHBOARD("dashboard", "Trang chủ", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    PATHS("paths", "Paths", Icons.Rounded.Route, Icons.Outlined.Route),
    SESSIONS("sessions", "Phiên", Icons.Rounded.People, Icons.Outlined.PeopleOutline),
    AUTH("auth", "Tài khoản", Icons.Rounded.VerifiedUser, Icons.Outlined.VerifiedUser),
    RECORDINGS("recordings", "Bản ghi", Icons.Rounded.Videocam, Icons.Outlined.Videocam),
    CONFIG("config", "Cấu hình", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

@Composable
fun MtxDashboardApp(viewModel: MainViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.DASHBOARD.route

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    MtxDashboardTheme(darkTheme = uiState.darkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(AppDestination.DASHBOARD.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = {
                                        // labelSmall (10sp) + nhãn ngắn: 6 mục menu chia đều
                                        // chiều ngang, chữ 11sp cũ khiến "Tổng quan"/"Người dùng"
                                        // (nay là "Trang chủ"/"Tài khoản") dễ bị cắt không đều.
                                        Text(
                                            dest.label,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${dest.route}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets(0.dp)),
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(AppDestination.DASHBOARD.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            dest.label,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    modifier = Modifier.testTag("rail_${dest.route}"),
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = AppDestination.DASHBOARD.route,
                        ) {
                            composable(AppDestination.DASHBOARD.route) {
                                DashboardScreen(
                                    state = uiState,
                                    onOpenServerSheet = { viewModel.openServerSheet(uiState.activeProfile) },
                                    onRefresh = viewModel::refreshNow,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onFilterChange = viewModel::setPathFilter,
                                    onSelectPreviewPath = viewModel::selectPreviewPath,
                                    onSelectPreviewProtocol = viewModel::setPreviewProtocol,
                                    onCustomPreviewUrl = viewModel::setCustomPreviewUrl,
                                    onReloadPreview = viewModel::reloadPreview,
                                    onTogglePreviewExpanded = viewModel::togglePreviewExpanded,
                                    onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                )
                            }
                            composable(AppDestination.PATHS.route) {
                                PathsScreen(
                                    state = uiState,
                                    onAddPath = viewModel::addPathConfig,
                                    onUpdatePath = viewModel::updatePathConfig,
                                    onDeletePath = viewModel::deletePathConfig,
                                    onPreviewPath = { pathName ->
                                        viewModel.selectPreviewPath(pathName)
                                        navController.navigate(AppDestination.DASHBOARD.route) {
                                            popUpTo(AppDestination.DASHBOARD.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenDetail = viewModel::openPathDetail,
                                    onCloseDetail = viewModel::closePathDetail,
                                    onRefreshDetail = { uiState.pathDetailName?.let { viewModel.openPathDetail(it) } },
                                    onOpenServerSheet = { viewModel.openServerSheet(uiState.activeProfile) },
                                )
                            }
                            composable(AppDestination.SESSIONS.route) {
                                SessionsScreen(
                                    state = uiState,
                                    onRefresh = viewModel::refreshNow,
                                    onKickSession = viewModel::kickSession,
                                    onKickConn = viewModel::kickConn,
                                    onOpenServerSheet = { viewModel.openServerSheet(uiState.activeProfile) },
                                )
                            }
                            composable(AppDestination.AUTH.route) {
                                AuthScreen(
                                    state = uiState,
                                    onLoad = viewModel::loadInternalUsers,
                                    onSaveUser = viewModel::saveInternalUser,
                                    onDeleteUser = viewModel::deleteInternalUser,
                                    onOpenServerSheet = { viewModel.openServerSheet(uiState.activeProfile) },
                                )
                            }
                            composable(AppDestination.RECORDINGS.route) {
                                RecordingsScreen(
                                    state = uiState,
                                    onLoad = viewModel::loadRecordings,
                                    onDeleteSegment = viewModel::deleteRecordingSegment,
                                    onOpenServerSheet = { viewModel.openServerSheet(uiState.activeProfile) },
                                )
                            }
                            composable(AppDestination.CONFIG.route) {
                                ConfigScreen(
                                    state = uiState,
                                    onAddServer = { viewModel.openServerSheet(null) },
                                    onEditServer = { profile -> viewModel.openServerSheet(profile) },
                                    onSelectServer = viewModel::selectProfile,
                                    onDeleteServer = viewModel::deleteProfile,
                                    onToggleDarkTheme = viewModel::toggleDarkTheme,
                                    onToggleAutoPoll = viewModel::toggleAutoPoll,
                                    onReloadGlobalConfig = viewModel::reloadGlobalConfig,
                                    onPatchGlobalConfig = viewModel::patchGlobalConfig,
                                    onPatchPathDefaults = viewModel::patchPathDefaults,
                                    onReloadPathDefaults = viewModel::refreshNow,
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.serverSheetVisible) {
                ServerProfileSheet(
                    editing = uiState.editingProfile,
                    isTesting = uiState.isTestingConnection,
                    testMessage = uiState.testResultMessage,
                    onDismiss = viewModel::closeServerSheet,
                    onTest = viewModel::testServerConnection,
                    onSave = viewModel::saveAndConnectProfile,
                )
            }
        }
    }
}
