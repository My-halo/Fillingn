package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Api
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable
    data object Home : AppRoute

    @Serializable
    data object Devtools : AppRoute

    @Serializable
    data object Docs : AppRoute

    @Serializable
    data class DocDetail(val articleId: String) : AppRoute

    @Serializable
    data object OpenApi : AppRoute

    @Serializable
    data object Blog : AppRoute

    @Serializable
    data class BlogDetail(val postId: String) : AppRoute

    @Serializable
    data object Showcase : AppRoute
}

data class TopLevelDestination(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

val topLevelDestinations = listOf(
    TopLevelDestination(
        route = AppRoute.Home,
        label = "Home",
        selectedIcon = Icons.Filled.Bolt,
        unselectedIcon = Icons.Outlined.Bolt,
        testTag = "nav_home"
    ),
    TopLevelDestination(
        route = AppRoute.Devtools,
        label = "Devtools",
        selectedIcon = Icons.Filled.AccountTree,
        unselectedIcon = Icons.Outlined.AccountTree,
        testTag = "nav_devtools"
    ),
    TopLevelDestination(
        route = AppRoute.Docs,
        label = "Docs",
        selectedIcon = Icons.Filled.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        testTag = "nav_docs"
    ),
    TopLevelDestination(
        route = AppRoute.OpenApi,
        label = "API",
        selectedIcon = Icons.Filled.Api,
        unselectedIcon = Icons.Outlined.Api,
        testTag = "nav_api"
    ),
    TopLevelDestination(
        route = AppRoute.Blog,
        label = "Blog",
        selectedIcon = Icons.AutoMirrored.Filled.Article,
        unselectedIcon = Icons.AutoMirrored.Outlined.Article,
        testTag = "nav_blog"
    )
)
