package com.poolamko.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.poolamko.app.di.AppContainer
import com.poolamko.app.ui.addedit.AddEditScreen
import com.poolamko.app.ui.cards.CardsScreen
import com.poolamko.app.ui.categories.CategoriesScreen
import com.poolamko.app.ui.dashboard.DashboardScreen
import com.poolamko.app.ui.history.HistoryScreen
import com.poolamko.app.ui.reports.ReportsScreen
import com.poolamko.app.ui.settings.SettingsScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.DASHBOARD, "داشبورد", Icons.Rounded.Dashboard),
    Tab(Routes.HISTORY, "تاریخچه", Icons.AutoMirrored.Rounded.ReceiptLong),
    Tab(Routes.REPORTS, "گزارش‌ها", Icons.Rounded.BarChart),
    Tab(Routes.CATEGORIES, "دسته‌بندی‌ها", Icons.Rounded.Category),
    Tab(Routes.SETTINGS, "تنظیمات", Icons.Rounded.Settings),
)

fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun PoolamBottomBar(navController: NavHostController, modifier: Modifier = Modifier) {
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    NavigationBar(modifier) {
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { navController.navigateToTab(tab.route) },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label) },
            )
        }
    }
}

@Composable
fun PoolamNavHost(
    navController: NavHostController,
    container: AppContainer,
    modifier: Modifier = Modifier,
) {
    NavHost(navController, startDestination = Routes.DASHBOARD, modifier = modifier) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                container = container,
                onAdd = { navController.navigate(Routes.addEdit()) },
                onEdit = { id -> navController.navigate(Routes.addEdit(id)) },
                onSeeAll = { navController.navigateToTab(Routes.HISTORY) },
            )
        }
        composable(Routes.HISTORY) {
            HistoryScreen(
                container = container,
                onEdit = { id -> navController.navigate(Routes.addEdit(id)) },
                onAdd = { navController.navigate(Routes.addEdit()) },
            )
        }
        composable(Routes.REPORTS) { ReportsScreen(container = container) }
        composable(Routes.CATEGORIES) { CategoriesScreen(container = container) }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                container = container,
                onManageCategories = { navController.navigateToTab(Routes.CATEGORIES) },
                onManageCards = { navController.navigate(Routes.CARDS) },
            )
        }
        composable(Routes.CARDS) {
            CardsScreen(container = container, onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.ADD_EDIT,
            arguments = listOf(navArgument("transactionId") { type = NavType.LongType; defaultValue = -1L }),
        ) {
            AddEditScreen(container = container, onDone = { navController.popBackStack() })
        }
    }
}