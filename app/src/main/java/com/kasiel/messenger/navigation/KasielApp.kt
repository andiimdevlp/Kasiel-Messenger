package com.kasiel.messenger.navigation

import android.net.Uri
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kasiel.messenger.chat.ChatScreen
import com.kasiel.messenger.core.designsystem.theme.ThemeMode
import com.kasiel.messenger.feature.contacts.ContactsRoute
import com.kasiel.messenger.feature.conversations.ConversationsRoute
import com.kasiel.messenger.feature.settings.SettingsRoute

object Routes {
    const val CONVERSATIONS = "conversations"
    const val CONTACTS = "contacts"
    const val SETTINGS = "settings"
    const val CHAT = "chat/{id}/{name}"

    fun chat(id: String, name: String): String = "chat/$id/${Uri.encode(name)}"
}

private enum class Tab(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    Conversations(Routes.CONVERSATIONS, "Conversas", Icons.Filled.MailOutline),
    Contacts(Routes.CONTACTS, "Contatos", Icons.Filled.Person),
    Settings(Routes.SETTINGS, "Ajustes", Icons.Filled.Settings),
}

@Composable
fun KasielRoot(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    versionName: String,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = currentDestination?.hierarchy?.any { destination ->
        Tab.entries.any { it.route == destination.route }
    } == true

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                KasielBottomBar(
                    navController = navController,
                    currentDestination = currentDestination,
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.CONVERSATIONS,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            composable(Routes.CONVERSATIONS) {
                ConversationsRoute(
                    onOpenChat = { id, name -> navController.navigate(Routes.chat(id, name)) },
                )
            }
            composable(Routes.CONTACTS) {
                ContactsRoute(
                    onOpenChat = { id, name -> navController.navigate(Routes.chat(id, name)) },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsRoute(
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    versionName = versionName,
                )
            }
            composable(
                route = Routes.CHAT,
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType },
                    navArgument("name") { type = NavType.StringType },
                ),
            ) { entry ->
                ChatScreen(
                    name = entry.arguments?.getString("name").orEmpty(),
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun KasielBottomBar(
    navController: NavHostController,
    currentDestination: androidx.navigation.NavDestination?,
) {
    val colors = MaterialTheme.colorScheme
    NavigationBar(
        containerColor = colors.surface,
        tonalElevation = 0.dp,
    ) {
        Tab.entries.forEach { tab ->
            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.primary,
                    selectedTextColor = colors.primary,
                    indicatorColor = colors.primaryContainer,
                    unselectedIconColor = colors.onSurfaceVariant,
                    unselectedTextColor = colors.onSurfaceVariant,
                ),
            )
        }
    }
}
