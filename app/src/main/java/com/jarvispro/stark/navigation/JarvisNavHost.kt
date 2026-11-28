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
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.jarvispro.stark.JarvisApplication
import com.jarvispro.stark.core.designsystem.JarvisColors
import com.jarvispro.stark.core.domain.ProviderType
import com.jarvispro.stark.feature.chat.ChatScreen
import com.jarvispro.stark.feature.chat.ChatViewModel
import com.jarvispro.stark.feature.home.HomeScreen
import com.jarvispro.stark.feature.home.HomeViewModel
import com.jarvispro.stark.feature.model.AccountFormScreen
import com.jarvispro.stark.feature.model.AccountFormViewModel
import com.jarvispro.stark.feature.model.ModelScreen
import com.jarvispro.stark.feature.model.ModelViewModel
import com.jarvispro.stark.feature.settings.SettingsScreen
import com.jarvispro.stark.feature.settings.SettingsViewModel

const val NEW_ACCOUNT = "new"
const val ACCOUNT_ROUTE = "account/{type}/{accountId}"

fun accountRoute(type: ProviderType, accountId: String?): String =
    "account/${type.name}/${accountId ?: NEW_ACCOUNT}"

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
    // The bottom bar is hidden on sub-screens such as the account form.
    val showBottomBar = TopLevelDestination.entries.any { it.route == currentRoute }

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
    val chatFactory = remember(container) {
        viewModelFactory {
            initializer {
                ChatViewModel(
                    accounts = container.providerAccountRepository,
                    providers = container.providerFactory,
                )
            }
        }
    }
    val modelFactory = remember(container) {
        viewModelFactory {
            initializer {
                ModelViewModel(repository = container.providerAccountRepository)
            }
        }
    }

    Scaffold(
        containerColor = JarvisColors.OledBlack,
        bottomBar = {
            if (showBottomBar) {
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
            }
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
                ChatScreen(viewModel = viewModel(factory = chatFactory))
            }
            composable(TopLevelDestination.MODEL.route) {
                ModelScreen(
                    viewModel = viewModel(factory = modelFactory),
                    onAddProvider = { type -> navController.navigate(accountRoute(type, null)) },
                    onEditAccount = { account -> navController.navigate(accountRoute(account.type, account.id)) },
                )
            }
            composable(TopLevelDestination.SETTINGS.route) {
                SettingsScreen(viewModel = viewModel(factory = settingsFactory))
            }
            composable(
                route = ACCOUNT_ROUTE,
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType },
                    navArgument("accountId") { type = NavType.StringType },
                ),
            ) { entry ->
                val type = ProviderType.entries
                    .firstOrNull { it.name == entry.arguments?.getString("type") }
                    ?: ProviderType.CUSTOM
                val rawId = entry.arguments?.getString("accountId") ?: NEW_ACCOUNT
                val accountId = rawId.takeIf { it != NEW_ACCOUNT }
                val accountFactory = remember(container, type, accountId) {
                    viewModelFactory {
                        initializer {
                            AccountFormViewModel(
                                repository = container.providerAccountRepository,
                                providers = container.providerFactory,
                                accountId = accountId,
                                initialType = type,
                            )
                        }
                    }
                }
                val accountViewModel: AccountFormViewModel = viewModel(
                    key = "account-$rawId-${type.name}",
                    factory = accountFactory,
                )
                AccountFormScreen(
                    viewModel = accountViewModel,
                    onFinished = { navController.popBackStack() },
                )
            }
        }
    }
}