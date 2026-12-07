package bd.info.saif.store

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import bd.info.saif.store.data.SaifPrefs
import bd.info.saif.store.design.SaifStoreTheme
import bd.info.saif.store.design.StoreTokens
import bd.info.saif.store.ui.StoreViewModel
import bd.info.saif.store.ui.ThemeState
import bd.info.saif.store.ui.screens.AboutScreen
import bd.info.saif.store.ui.screens.AccountsScreen
import bd.info.saif.store.ui.screens.AppDetailsScreen
import bd.info.saif.store.ui.screens.BlacklistScreen
import bd.info.saif.store.ui.screens.CategoriesScreen
import bd.info.saif.store.ui.screens.CategoryListScreen
import bd.info.saif.store.ui.screens.ChartsScreen
import bd.info.saif.store.ui.screens.DownloadsScreen
import bd.info.saif.store.ui.screens.HomeScreen
import bd.info.saif.store.ui.screens.HomeTab
import bd.info.saif.store.ui.screens.LibraryScreen
import bd.info.saif.store.ui.screens.LoginScreen
import bd.info.saif.store.ui.screens.OnboardingScreen
import bd.info.saif.store.ui.screens.PermissionsScreen
import bd.info.saif.store.ui.screens.SearchScreen
import bd.info.saif.store.ui.screens.SettingsScreen
import bd.info.saif.store.ui.screens.SpoofScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as SaifStoreApp
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                StoreViewModel(applicationContext, app.repository, app.playRepository) as T
        }
        setContent {
            val vm: StoreViewModel = viewModel(factory = factory)
            SaifStoreRoot(vm)
        }
    }
}

@Composable
fun SaifStoreRoot(viewModel: StoreViewModel) {
    val context = LocalContext.current
    val theme by ThemeState.theme.collectAsState()
    val isDark = theme == "dark" || (theme == "system" && isSystemInDarkTheme())
    val nav = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val message by viewModel.message.collectAsState()
    var homeTab by remember { mutableStateOf(HomeTab.APPS) }

    // Theme + first-run data.
    LaunchedEffect(Unit) {
        ThemeState.init(context)
        viewModel.refreshInstalled()
    }
    SideEffect { StoreTokens.applyTheme(isDark) }

    // One-time notification-permission ask (SaifNote BUG-008 pattern).
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { SaifPrefs.setNotificationPermissionAsked(context) }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !SaifPrefs.isNotificationPermissionAsked(context) &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Snackbar for view-model messages.
    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val navBackStack by nav.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route
    val onHome = currentRoute == "home"

    SaifStoreTheme(darkTheme = isDark) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    Text(
                        "SaifStore",
                        style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                        color = StoreTokens.Text,
                        modifier = Modifier.padding(16.dp)
                    )
                    Text(
                        "Play apps, without the Play Store app.",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = StoreTokens.TextMuted,
                        modifier = Modifier.padding(start = 16.dp, bottom = 16.dp)
                    )
                    val drawerItems = listOf(
                        "My apps & games" to "library",
                        "Apps on sale" to "library",
                        "Downloads" to "downloads",
                        "Blacklist manager" to "blacklist",
                        "Spoof manager" to "spoof",
                        "Accounts" to "accounts",
                        "Settings" to "settings",
                        "About" to "about"
                    )
                    drawerItems.forEach { (label, route) ->
                        NavigationDrawerItem(
                            label = { Text(label, color = StoreTokens.Text) },
                            selected = currentRoute == route,
                            onClick = {
                                scope.launch { drawerState.close() }
                                nav.navigate(route) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }
            }
        ) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (onHome) {
                        NavigationBar(containerColor = StoreTokens.Surface) {
                            val items = listOf(
                                Triple("Apps", HomeTab.APPS, Icons.Filled.Apps),
                                Triple("Games", HomeTab.GAMES, Icons.Filled.Games),
                                Triple("Updates", HomeTab.UPDATES, Icons.Filled.SystemUpdate)
                            )
                            items.forEach { (label, tab, icon) ->
                                NavigationBarItem(
                                    selected = homeTab == tab,
                                    onClick = {
                                        homeTab = tab
                                        nav.navigate("home") {
                                            popUpTo("home") { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = StoreTokens.Accent,
                                        selectedTextColor = StoreTokens.Accent,
                                        unselectedIconColor = StoreTokens.TextMuted,
                                        unselectedTextColor = StoreTokens.TextMuted,
                                        indicatorColor = StoreTokens.SurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = nav,
                    startDestination = if (SaifPrefs.isOnboardingDone(context)) "home" else "onboarding",
                    modifier = Modifier.padding(innerPadding)
                ) {
                    composable("onboarding") {
                        OnboardingScreen(onDone = { nav.navigate("login") })
                    }
                    composable("login") {
                        LoginScreen(viewModel, nav)
                    }
                    composable("permissions") {
                        PermissionsScreen(nav, onDone = {
                            SaifPrefs.setOnboardingDone(context)
                            nav.navigate("home") {
                                popUpTo("onboarding") { inclusive = true }
                            }
                        })
                    }
                    composable("home") {
                        HomeScreen(
                            viewModel = viewModel,
                            nav = nav,
                            tab = homeTab,
                            onTabChange = { homeTab = it },
                            onOpenDrawer = { scope.launch { drawerState.open() } }
                        )
                    }
                    composable("charts") { ChartsScreen(viewModel, nav) }
                    composable("categories") { CategoriesScreen(viewModel, nav) }
                    composable(
                        "category/{name}",
                        arguments = listOf(navArgument("name") { type = NavType.StringType })
                    ) { entry ->
                        CategoryListScreen(
                            viewModel, nav,
                            entry.arguments?.getString("name").orEmpty()
                        )
                    }
                    composable("search") { SearchScreen(viewModel, nav) }
                    composable(
                        "details/{pkg}",
                        arguments = listOf(navArgument("pkg") { type = NavType.StringType })
                    ) { entry ->
                        AppDetailsScreen(
                            viewModel, nav,
                            entry.arguments?.getString("pkg").orEmpty()
                        )
                    }
                    composable("downloads") { DownloadsScreen(viewModel, nav) }
                    composable("library") { LibraryScreen(viewModel, nav) }
                    composable("accounts") { AccountsScreen(viewModel, nav) }
                    composable("blacklist") { BlacklistScreen(viewModel, nav) }
                    composable("spoof") { SpoofScreen(viewModel, nav) }
                    composable("settings") { SettingsScreen(viewModel, nav) }
                    composable("about") { AboutScreen(viewModel, nav) }
                }
            }
        }
    }
}
