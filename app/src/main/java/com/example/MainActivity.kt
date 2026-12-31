package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.components.AppHeaderBar
import com.example.ui.navigation.AppRoute
import com.example.ui.navigation.topLevelDestinations
import com.example.ui.screens.BlogDetailScreen
import com.example.ui.screens.BlogScreen
import com.example.ui.screens.BuildGraphScreen
import com.example.ui.screens.DocDetailScreen
import com.example.ui.screens.DocsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OpenApiScreen
import com.example.ui.screens.ShowcaseScreen
import com.example.ui.theme.TurborepoTheme
import com.example.viewmodel.BuildGraphSubTab
import com.example.viewmodel.TurborepoViewModel

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val useNavRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
            val viewModel: TurborepoViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as Activity).window
                    val insetsController = WindowCompat.getInsetsController(window, view)
                    insetsController.isAppearanceLightStatusBars = !uiState.isDarkTheme
                    insetsController.isAppearanceLightNavigationBars = !uiState.isDarkTheme
                }
            }

            TurborepoTheme(darkTheme = uiState.isDarkTheme) {
                TurborepoApp(
                    useNavRail = useNavRail,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
fun TurborepoApp(
    useNavRail: Boolean,
    viewModel: TurborepoViewModel = viewModel()
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val isTopLevelRoute = topLevelDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.hasRoute(dest.route::class) } == true
    }

    fun navigateTopLevel(route: AppRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            if (isTopLevelRoute) {
                AppHeaderBar(
                    recentBuilds = uiState.buildGraph.snapshot.recentBuilds,
                    isDarkTheme = uiState.isDarkTheme,
                    onToggleTheme = viewModel::toggleTheme,
                    onOpenAnalytics = {
                        viewModel.selectBuildGraphSubTab(BuildGraphSubTab.ANALYTICS)
                        navigateTopLevel(AppRoute.Devtools)
                    }
                )
            }
        },
        bottomBar = {
            if (!useNavRail && isTopLevelRoute) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    topLevelDestinations.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.hasRoute(dest.route::class)
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label) },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (useNavRail && isTopLevelRoute) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    topLevelDestinations.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.hasRoute(dest.route::class)
                        } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label) },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = AppRoute.Home,
                modifier = Modifier.weight(1f)
            ) {
                composable<AppRoute.Home> {
                    HomeScreen(
                        metrics = uiState.metrics,
                        selectedPackageManager = uiState.selectedPackageManager,
                        onSelectPackageManager = viewModel::selectPackageManager,
                        onNavigateToDocs = { navigateTopLevel(AppRoute.Docs) },
                        onNavigateToDevtools = { navigateTopLevel(AppRoute.Devtools) },
                        onNavigateToShowcase = { navController.navigate(AppRoute.Showcase) }
                    )
                }

                composable<AppRoute.Devtools> {
                    BuildGraphScreen(
                        state = uiState.buildGraph,
                        devtoolsState = uiState.devtools,
                        isDarkTheme = uiState.isDarkTheme,
                        onSelectSubTab = viewModel::selectBuildGraphSubTab,
                        onRefreshGraph = viewModel::refreshBuildGraph,
                        onSelectTask = viewModel::selectBuildTask,
                        onClearTaskSelection = viewModel::clearBuildTaskSelection,
                        onToggleDetailsExpanded = viewModel::toggleDetailsExpanded,
                        onSearchChange = viewModel::updateBuildGraphSearch,
                        onToggleStatusFilter = viewModel::toggleStatusFilter,
                        onResetStatusFilters = viewModel::resetStatusFilters,
                        onAddStickyNote = viewModel::addStickyNote,
                        onUpdateStickyNote = viewModel::updateStickyNote,
                        onMoveStickyNote = viewModel::moveStickyNote,
                        onDeleteStickyNote = viewModel::deleteStickyNote,
                        onSelectTrendTask = viewModel::selectTrendTask,
                        onSetCompareTaskA = viewModel::setCompareTaskA,
                        onSetCompareTaskB = viewModel::setCompareTaskB,
                        onSwapCompareTasks = viewModel::swapCompareTasks,
                        onSelectPreset = viewModel::selectDevtoolsPreset,
                        onSwitchGraphView = viewModel::switchGraphView,
                        onLiveNodeClick = viewModel::onGraphNodeClick,
                        onLiveSelectMode = viewModel::setSelectionMode,
                        onLiveClearSelection = viewModel::clearGraphSelection,
                        onLiveSearchChange = viewModel::updateDevtoolsSearch,
                        onToggleDisconnected = viewModel::toggleShowDisconnected,
                        onConnectWebSocket = viewModel::connectLiveDevtools,
                        onDisconnectWebSocket = { viewModel.disconnectWebSocket(resetToPreset = true) }
                    )
                }

                composable<AppRoute.Docs> {
                    DocsScreen(
                        state = uiState.docs,
                        onSelectCategory = viewModel::selectDocCategory,
                        onSearchChange = viewModel::updateDocsSearch,
                        onOpenArticle = { articleId ->
                            navController.navigate(AppRoute.DocDetail(articleId))
                        }
                    )
                }

                composable<AppRoute.DocDetail> { backStackEntry ->
                    val route = backStackEntry.toRoute<AppRoute.DocDetail>()
                    DocDetailScreen(
                        article = viewModel.getDocArticle(route.articleId),
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<AppRoute.OpenApi> {
                    OpenApiScreen(
                        state = uiState.openApi,
                        onSelectEndpoint = viewModel::selectOpenApiEndpoint,
                        onUpdateBaseUrl = { viewModel.updateOpenApiConfig(baseUrl = it) },
                        onUpdateToken = { viewModel.updateOpenApiConfig(bearerToken = it) },
                        onUpdateTeamId = { viewModel.updateOpenApiConfig(teamId = it) },
                        onUpdateHash = { viewModel.updateOpenApiConfig(artifactHash = it) },
                        onUpdateBody = { viewModel.updateOpenApiConfig(customBody = it) },
                        onExecuteRequest = viewModel::executeSelectedEndpoint
                    )
                }

                composable<AppRoute.Blog> {
                    BlogScreen(
                        posts = uiState.blogPosts,
                        onOpenPost = { postId ->
                            navController.navigate(AppRoute.BlogDetail(postId))
                        }
                    )
                }

                composable<AppRoute.BlogDetail> { backStackEntry ->
                    val route = backStackEntry.toRoute<AppRoute.BlogDetail>()
                    BlogDetailScreen(
                        post = viewModel.getBlogPost(route.postId),
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<AppRoute.Showcase> {
                    ShowcaseScreen(
                        companies = uiState.showcaseCompanies,
                        searchQuery = uiState.showcaseSearchQuery,
                        onSearchChange = viewModel::updateShowcaseSearch,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
