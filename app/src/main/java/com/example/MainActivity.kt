package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.AnalyticsNavIcon
import com.example.ui.components.CommunityNavIcon
import com.example.ui.components.EditValueDialog
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.StudioBottomNavBar
import com.example.ui.components.StudioRoutes
import com.example.ui.components.StudioTopBar
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.ChannelViewerScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.ContentScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EarnScreen
import com.example.ui.theme.CreatorStudioTheme
import com.example.ui.theme.LocalStudioColors
import com.example.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: StudioViewModel = viewModel()
            val studioState by viewModel.studioState.collectAsStateWithLifecycle()
            val viewerState by viewModel.channelViewerState.collectAsStateWithLifecycle()

            CreatorStudioTheme(themeMode = studioState.themeMode) {
                CreatorStudioApp(
                    viewModel = viewModel,
                    studioState = studioState,
                    viewerState = viewerState
                )
            }
        }
    }
}

@Composable
fun CreatorStudioApp(
    viewModel: StudioViewModel,
    studioState: com.example.model.StudioState,
    viewerState: com.example.viewmodel.ChannelViewerUiState
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: StudioRoutes.DASHBOARD
    val studio = LocalStudioColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val textToolbar = LocalTextToolbar.current
    var showNotifications by remember { mutableStateOf(false) }
    var editingBrandTitle by remember { mutableStateOf(false) }
    var showContentSearch by remember { mutableStateOf(false) }

    LaunchedEffect(currentRoute) {
        runCatching { textToolbar.hide() }
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openChannelViewer: () -> Unit = {
        navController.navigate(StudioRoutes.CHANNEL_VIEWER) {
            launchSingleTop = true
        }
    }

    val isMainTab = currentRoute != StudioRoutes.CHANNEL_VIEWER
    val brandTitle = studioState.text("studio_brand", stringResource(R.string.studio_brand))

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp && isMainTab

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = studio.background,
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                if (isMainTab) {
                    StudioTopBar(
                        brandTitle = brandTitle,
                        avatarUrl = studioState.channel.thumbUrl,
                        editMode = studioState.editMode,
                        showSearchAction = currentRoute == StudioRoutes.CONTENT,
                        isSearchActive = showContentSearch,
                        onSearchClick = { showContentSearch = !showContentSearch },
                        onEditBrandTitle = { editingBrandTitle = true },
                        onToggleEditMode = { viewModel.toggleEditMode() },
                        onNotificationsClick = { showNotifications = true },
                        onThemeToggleClick = { viewModel.cycleThemeMode(studio.isDark) },
                        onChannelViewerClick = openChannelViewer
                    )
                }
            },
            bottomBar = {
                if (isMainTab && !useNavRail) {
                    StudioBottomNavBar(
                        currentRoute = currentRoute,
                        onNavigate = navigateToTopLevel
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    StudioNavigationRail(
                        currentRoute = currentRoute,
                        onNavigate = navigateToTopLevel
                    )
                }

                NavHost(
                    navController = navController,
                    startDestination = StudioRoutes.DASHBOARD,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    composable(StudioRoutes.DASHBOARD) {
                        DashboardScreen(
                            state = studioState,
                            viewModel = viewModel,
                            onOpenChannelViewer = openChannelViewer
                        )
                    }
                    composable(StudioRoutes.CONTENT) {
                        ContentScreen(
                            state = studioState,
                            viewModel = viewModel,
                            showSearch = showContentSearch,
                            onOpenChannelViewer = openChannelViewer
                        )
                    }
                    composable(StudioRoutes.ANALYTICS) {
                        AnalyticsScreen(
                            state = studioState,
                            viewModel = viewModel
                        )
                    }
                    composable(StudioRoutes.COMMUNITY) {
                        CommunityScreen(
                            state = studioState,
                            viewModel = viewModel
                        )
                    }
                    composable(StudioRoutes.EARN) {
                        EarnScreen(
                            state = studioState,
                            viewModel = viewModel
                        )
                    }
                    composable(StudioRoutes.CHANNEL_VIEWER) {
                        ChannelViewerScreen(
                            studioState = studioState,
                            viewerState = viewerState,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }

    if (showNotifications) {
        NotificationsSheet(
            channelTitle = studioState.channel.title,
            onDismiss = { showNotifications = false }
        )
    }

    if (editingBrandTitle) {
        EditValueDialog(
            title = "Header Brand",
            initialValue = brandTitle,
            isNumeric = false,
            onDismiss = { editingBrandTitle = false },
            onConfirm = { viewModel.updateCustomText("studio_brand", it) }
        )
    }
}

@Composable
private fun StudioNavigationRail(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    val studio = LocalStudioColors.current
    val items = listOf(
        StudioRoutes.DASHBOARD to stringResource(R.string.nav_dashboard),
        StudioRoutes.CONTENT to stringResource(R.string.nav_content),
        StudioRoutes.ANALYTICS to stringResource(R.string.nav_analytics),
        StudioRoutes.COMMUNITY to stringResource(R.string.nav_community),
        StudioRoutes.EARN to stringResource(R.string.nav_earn)
    )

    NavigationRail(
        containerColor = studio.background
    ) {
        items.forEach { (route, label) ->
            val selected = currentRoute == route
            val iconTint = if (selected) studio.textPrimary else studio.textMuted
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(route) },
                icon = {
                    when (route) {
                        StudioRoutes.ANALYTICS -> AnalyticsNavIcon(
                            selected = selected,
                            tint = iconTint,
                            contentDescription = label
                        )
                        StudioRoutes.COMMUNITY -> CommunityNavIcon(
                            selected = selected,
                            tint = iconTint,
                            contentDescription = label
                        )
                        StudioRoutes.DASHBOARD -> Icon(
                            imageVector = if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard,
                            contentDescription = label
                        )
                        StudioRoutes.CONTENT -> Icon(
                            imageVector = if (selected) Icons.Filled.VideoLibrary else Icons.Outlined.VideoLibrary,
                            contentDescription = label
                        )
                        else -> Icon(
                            imageVector = if (selected) Icons.Filled.MonetizationOn else Icons.Outlined.MonetizationOn,
                            contentDescription = label
                        )
                    }
                },
                label = { Text(label) }
            )
        }
    }
}
