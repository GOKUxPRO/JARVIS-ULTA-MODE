package com.jarvispro.stark.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.jarvispro.stark.JarvisApplication
import com.jarvispro.stark.core.designsystem.JarvisColors
import com.jarvispro.stark.feature.home.HomeScreen
import com.jarvispro.stark.feature.home.HomeViewModel
import com.jarvispro.stark.feature.settings.SettingsScreen
import com.jarvispro.stark.feature.settings.SettingsViewModel

enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME(route = "home", label = "Home", icon = Icons.Filled.Home),
    SETTINGS(route = "settings", label = "Settings", icon = Icons.Filled.Settings),
}

@Composable
fun JarvisApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val container = (LocalContext.current.applicationContext as JarvisApplication).container

    val homeFactory = remember(container) {
        viewModelFactory {
            initializer {
                HomeViewModel(
                    batteryRepository = container.batteryRepository,
                    connectivityRepository = container.connectivityRepository,
                    settingsRepository = container.settingsRepository,
                )
            }
        }
    }
    val settingsFactory = remember(container) {
        viewModelFactory {
            initializer {
                SettingsViewModel(settingsRepository = container.settingsRepository)
            }
        }
    }

    Scaffold(
        containerColor = JarvisColors.OledBlack,
        bottomBar = {
            JarvisBottomNavigation(
                currentRoute = currentRoute,
                onNavigate = { destination ->
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.HOME.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(TopLevelDestination.HOME.route) {
                HomeScreen(viewModel = viewModel(factory = homeFactory))
            }
            composable(TopLevelDestination.SETTINGS.route) {
                SettingsScreen(viewModel = viewModel(factory = settingsFactory))
            }
        }
    }
}

@Composable
fun JarvisBottomNavigation(
    currentRoute: String?,
    onNavigate: (TopLevelDestination) -> Unit,
) {
    NavigationBar(containerColor = JarvisColors.DeepNavy) {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = currentRoute == destination.route,
                onClick = { onNavigate(destination) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = destination.label,
                    )
                },
                label = {
                    Text(
                        text = destination.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = JarvisColors.Cyan,
                    selectedTextColor = JarvisColors.Cyan,
                    indicatorColor = JarvisColors.Surface,
                    unselectedIconColor = JarvisColors.TextSecondary,
                    unselectedTextColor = JarvisColors.TextSecondary,
                ),
            )
        }
    }
}
