package com.jarvispro.stark.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jarvispro.stark.JarvisApplication
import com.jarvispro.stark.core.designsystem.JarvisColors
import com.jarvispro.stark.feature.chat.ChatScreen
import com.jarvispro.stark.feature.home.HomeScreen
import com.jarvispro.stark.feature.home.HomeViewModel
import com.jarvispro.stark.feature.model.ModelScreen
import com.jarvispro.stark.feature.settings.SettingsScreen
import com.jarvispro.stark.feature.settings.SettingsViewModel

/** The four main destinations. Every entry opens a real screen. */
enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME(route = "home", label = "Home", icon = Icons.Filled.Home),
    CHAT(route = "chat", label = "Chat", icon = Icons.AutoMirrored.Filled.Chat),
    MODEL(route = "model", label = "Model", icon = Icons.Filled.Memory),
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
                SettingsViewModel(
                    settingsRepository = container.settingsRepository,
                    aiSettingsRepository = container.aiSettingsRepository,
                    groqProvider = container.groqProvider,
                )
            }
        }
    }

    Scaffold(
        containerColor = JarvisColors.OledBlack,
        bottomBar = {
            JarvisBottomBar(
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
            composable(TopLevelDestination.CHAT.route) {
                ChatScreen()
            }
            composable(TopLevelDestination.MODEL.route) {
                ModelScreen()
            }
            composable(TopLevelDestination.SETTINGS.route) {
                SettingsScreen(viewModel = viewModel(factory = settingsFactory))
            }
        }
    }
}