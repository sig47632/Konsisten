package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.repository.InstalledApp
import com.example.ui.apps.AppActionSheetContent
import com.example.ui.apps.AppDrawerScreen
import com.example.ui.files.FileManagerScreen
import com.example.ui.files.FilesViewModel
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.limits.LimitsScreen
import com.example.ui.limits.LimitsViewModel
import com.example.ui.navigation.Screen
import com.example.ui.permissions.PermissionGuideScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.KonsistenTheme
import com.example.ui.theme.SurfaceElevated
import com.example.ui.todos.TodoStreakScreen
import com.example.ui.todos.TodoViewModel
import com.example.util.PermissionUtils

class MainActivity : ComponentActivity() {
    private var openScreenState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openScreenState.value = intent?.getStringExtra("open_screen")
        val container = (application as KonsistenApp).container
        setContent {
            KonsistenTheme {
                val pendingRoute by openScreenState
                KonsistenLauncherRoot(
                    container = container,
                    pendingRoute = pendingRoute,
                    onConsumePendingRoute = { openScreenState.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val target = intent.getStringExtra("open_screen")
        if (target != null) {
            openScreenState.value = target
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KonsistenLauncherRoot(
    container: AppContainer,
    pendingRoute: String?,
    onConsumePendingRoute: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory(container))
    val todoViewModel: TodoViewModel = viewModel(factory = TodoViewModel.Factory(container))
    val limitsViewModel: LimitsViewModel = viewModel(factory = LimitsViewModel.Factory(container))
    val filesViewModel: FilesViewModel = viewModel(factory = FilesViewModel.Factory(container))

    val dockPackages by homeViewModel.dockPackages.collectAsStateWithLifecycle()
    val allApps by homeViewModel.allApps.collectAsStateWithLifecycle()
    val todayTodos by todoViewModel.todayTodos.collectAsStateWithLifecycle()
    val streakState by todoViewModel.streakState.collectAsStateWithLifecycle()
    val limitsMap by limitsViewModel.limitsMap.collectAsStateWithLifecycle()

    var currentScreen by remember { mutableStateOf(Screen.HOME) }
    var permSnapshot by remember { mutableStateOf(PermissionUtils.snapshot(context)) }
    var dockMenuApp by remember { mutableStateOf<InstalledApp?>(null) }
    var initialLimitTarget by remember { mutableStateOf<InstalledApp?>(null) }

    LaunchedEffect(pendingRoute) {
        when (pendingRoute) {
            "TODOS" -> {
                currentScreen = Screen.TODOS
                onConsumePendingRoute()
            }
            "LIMITS" -> {
                currentScreen = Screen.LIMITS
                onConsumePendingRoute()
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permSnapshot = PermissionUtils.snapshot(context)
                homeViewModel.refreshApps()
                homeViewModel.refreshWeather(forceRefresh = false)
                todoViewModel.evaluateNow()
                limitsViewModel.refresh(allApps)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Crossfade(
        targetState = currentScreen,
        animationSpec = tween(durationMillis = 180),
        label = "screen_transition"
    ) { screen ->
        when (screen) {
            Screen.HOME -> HomeScreen(
                homeViewModel = homeViewModel,
                todos = todayTodos,
                streakState = streakState,
                missingCorePermissions = permSnapshot.coreMissingCount,
                onToggleTodo = { todoViewModel.toggleTodo(it) },
                onOpenApps = { currentScreen = Screen.APPS },
                onOpenTodos = { currentScreen = Screen.TODOS },
                onOpenLimits = { currentScreen = Screen.LIMITS },
                onOpenFiles = { currentScreen = Screen.FILES },
                onOpenPermissions = { currentScreen = Screen.PERMISSIONS },
                onOpenSettings = { currentScreen = Screen.SETTINGS },
                onDockAppLongPress = { dockMenuApp = it }
            )

            Screen.APPS -> AppDrawerScreen(
                homeViewModel = homeViewModel,
                limitedPackages = limitsMap,
                onBack = { currentScreen = Screen.HOME },
                onOpenLimitForApp = { app ->
                    initialLimitTarget = app
                    currentScreen = Screen.LIMITS
                }
            )

            Screen.TODOS -> TodoStreakScreen(
                todoViewModel = todoViewModel,
                onBack = { currentScreen = Screen.HOME }
            )

            Screen.LIMITS -> LimitsScreen(
                limitsViewModel = limitsViewModel,
                installedApps = allApps,
                permSnapshot = permSnapshot,
                initialLimitTarget = initialLimitTarget,
                onClearInitialTarget = { initialLimitTarget = null },
                onBack = { currentScreen = Screen.HOME }
            )

            Screen.FILES -> FileManagerScreen(
                filesViewModel = filesViewModel,
                hasStorageAccess = permSnapshot.hasStorageAccess,
                onRefreshPermissions = { permSnapshot = PermissionUtils.snapshot(context) },
                onBack = { currentScreen = Screen.HOME }
            )

            Screen.PERMISSIONS -> PermissionGuideScreen(
                permSnapshot = permSnapshot,
                onRefreshPermissions = { permSnapshot = PermissionUtils.snapshot(context) },
                onBack = { currentScreen = Screen.HOME }
            )

            Screen.SETTINGS -> SettingsScreen(
                homeViewModel = homeViewModel,
                onOpenPermissions = { currentScreen = Screen.PERMISSIONS },
                onBack = { currentScreen = Screen.HOME }
            )
        }
    }

    val menuApp = dockMenuApp
    if (menuApp != null) {
        ModalBottomSheet(
            onDismissRequest = { dockMenuApp = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfaceElevated
        ) {
            AppActionSheetContent(
                app = menuApp,
                isPinned = dockPackages.contains(menuApp.packageName),
                iconLoader = { homeViewModel.loadIcon(it) },
                onOpen = {
                    dockMenuApp = null
                    homeViewModel.launchApp(menuApp.packageName)
                },
                onToggleDock = {
                    homeViewModel.toggleDock(menuApp.packageName)
                    dockMenuApp = null
                },
                onSetLimit = {
                    dockMenuApp = null
                    initialLimitTarget = menuApp
                    currentScreen = Screen.LIMITS
                },
                onHide = {
                    homeViewModel.hideApp(menuApp.packageName)
                    dockMenuApp = null
                },
                onInfo = {
                    dockMenuApp = null
                    PermissionUtils.openAppDetails(context, menuApp.packageName)
                },
                onUninstall = {
                    dockMenuApp = null
                    PermissionUtils.requestUninstall(context, menuApp.packageName)
                }
            )
        }
    }
}
