package com.kasiel.messenger.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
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
import com.kasiel.messenger.feature.chat.ChatRoute
import com.kasiel.messenger.core.data.auth.SessionState
import com.kasiel.messenger.core.data.model.User
import com.kasiel.messenger.core.designsystem.component.StatusBarIcons
import com.kasiel.messenger.core.designsystem.theme.ThemeMode
import com.kasiel.messenger.feature.auth.AuthRoute
import com.kasiel.messenger.feature.contacts.ContactsRoute
import com.kasiel.messenger.feature.conversations.ConversationsRoute
import com.kasiel.messenger.feature.conversations.NewGroupRoute
import com.kasiel.messenger.feature.settings.ProfileRoute
import com.kasiel.messenger.feature.settings.SettingsRoute
import com.kasiel.messenger.notifications.DeepLinkBus

object Routes {
    const val CONVERSATIONS = "conversations"
    const val CONTACTS = "contacts"
    const val SETTINGS = "settings"
    const val PROFILE = "profile"
    const val CHAT = "chat/{conversationId}"
    const val NEW_GROUP = "new-group"

    fun chat(id: String): String = "chat/$id"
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
    session: SessionState,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    versionName: String,
    notificationsEnabled: Boolean,
    onNotificationsChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
) {
    when (session) {
        SessionState.Loading -> LoadingScreen()
        SessionState.SignedOut -> AuthRoute()
        is SessionState.SignedIn -> MainScaffold(
            user = session.user,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            versionName = versionName,
            notificationsEnabled = notificationsEnabled,
            onNotificationsChange = onNotificationsChange,
            onSignOut = onSignOut,
        )
    }
}

@Composable
private fun LoadingScreen() {
    val colors = MaterialTheme.colorScheme
    StatusBarIcons(background = colors.background)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = colors.primary)
    }
}

@Composable
private fun MainScaffold(
    user: User,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    versionName: String,
    notificationsEnabled: Boolean,
    onNotificationsChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
) {
    val navController = rememberNavController()
    val pendingChat by DeepLinkBus.pending.collectAsStateWithLifecycle()

    LaunchedEffect(pendingChat) {
        val conversationId = pendingChat ?: return@LaunchedEffect
        navController.navigate(Routes.chat(conversationId)) { launchSingleTop = true }
        DeepLinkBus.consume()
    }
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
                    userName = user.name,
                    onOpenChat = { id -> navController.navigate(Routes.chat(id)) },
                onNewGroup = { navController.navigate(Routes.NEW_GROUP) },
                )
            }
            composable(Routes.CONTACTS) {
                ContactsRoute(
                    onOpenChat = { id -> navController.navigate(Routes.chat(id)) },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsRoute(
                    user = user,
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    versionName = versionName,
                    notificationsEnabled = notificationsEnabled,
                    onNotificationsChange = onNotificationsChange,
                    onOpenProfile = { navController.navigate(Routes.PROFILE) },
                    onSignOut = onSignOut,
                )
            }
            composable(Routes.PROFILE) {
                ProfileRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.NEW_GROUP) {
                NewGroupRoute(
                    onBack = { navController.popBackStack() },
                    onCreated = { id ->
                        navController.navigate(Routes.chat(id)) {
                            popUpTo(Routes.NEW_GROUP) { inclusive = true }
                        }
                    },
                )
            }

            composable(
                route = Routes.CHAT,
                arguments = listOf(
                    navArgument("conversationId") { type = NavType.StringType },
                ),
            ) {
                ChatRoute(onBack = { navController.popBackStack() })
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
