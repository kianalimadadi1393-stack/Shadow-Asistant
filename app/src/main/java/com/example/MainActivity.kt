package com.example

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.ShadowStrings
import com.example.core.configureAppCheck
import com.example.ui.components.ShadowAtmosphericBackground
import com.example.ui.navigation.ShadowRouteNames
import com.example.ui.screens.AiProvidersEvalScreen
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.AutonomousScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CodeWorkspaceScreen
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemoryAliasesScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.SearchCenterScreen
import com.example.ui.screens.SecurityHistoryScreen
import com.example.ui.screens.SettingsAboutScreen
import com.example.ui.screens.StudyFocusScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ShadowAssistantTheme
import com.example.ui.theme.ShadowDeepNavy
import com.example.ui.theme.ShadowGraphiteElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.ShadowViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize Firebase App Check with launch intent before UI or ViewModel creation.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            ShadowAssistantTheme {
                ShadowAssistantApp()
            }
        }
    }
}

private data class NavTab(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
)

@Composable
fun ShadowAssistantApp(vm: ShadowViewModel = viewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val navigateEvent by vm.navigateTo.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()

    val strings = remember(settings.language) {
        ShadowStrings(isPersian = settings.language.isRtl)
    }
    val layoutDir = if (settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val backStack = remember { mutableStateListOf(ShadowRouteNames.HOME) }
    val currentRoute = backStack.lastOrNull() ?: ShadowRouteNames.HOME
    val snackbarHostState = remember { SnackbarHostState() }

    val topLevelRoutes = remember {
        setOf(
            ShadowRouteNames.HOME,
            ShadowRouteNames.APPS,
            ShadowRouteNames.FILES,
            ShadowRouteNames.AUTONOMOUS,
            ShadowRouteNames.MORE
        )
    }

    fun navigateTo(route: String) {
        if (route in topLevelRoutes) {
            backStack.clear()
            backStack.add(route)
        } else if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    fun navigateBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else if (currentRoute != ShadowRouteNames.HOME) {
            backStack.clear()
            backStack.add(ShadowRouteNames.HOME)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        vm.refreshDeviceAndPermissions()
        if (granted) {
            vm.toggleVoiceListening()
        } else {
            vm.showMessage(
                strings.pick(
                    "برای دستیار صوتی، اجازه میکروفون لازم است.",
                    "Microphone permission is required for voice commands."
                )
            )
        }
    }

    val requestMicAndListen: () -> Unit = {
        if (vm.voiceManager.hasMicPermission()) {
            vm.toggleVoiceListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(navigateEvent) {
        navigateEvent?.let { target ->
            navigateTo(target)
            vm.consumeNavigation()
        }
    }

    LaunchedEffect(toastMsg) {
        toastMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.consumeToast()
        }
    }

    BackHandler(enabled = currentRoute != ShadowRouteNames.HOME) {
        navigateBack()
    }

    val navTabs = listOf(
        NavTab(ShadowRouteNames.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home),
        NavTab(ShadowRouteNames.APPS, strings.navApps, Icons.Rounded.Apps, Icons.Outlined.Apps),
        NavTab(ShadowRouteNames.FILES, strings.navFiles, Icons.Rounded.Folder, Icons.Outlined.Folder),
        NavTab(ShadowRouteNames.AUTONOMOUS, strings.navTasks, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
        NavTab(ShadowRouteNames.MORE, strings.navMore, Icons.Rounded.MoreHoriz, Icons.Outlined.MoreHoriz)
    )

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        ShadowAtmosphericBackground {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 720.dp
                val showNav = currentRoute in topLevelRoutes

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showNav && !useRail) {
                            NavigationBar(
                                containerColor = ShadowDeepNavy.copy(alpha = 0.96f),
                                contentColor = TextPrimary,
                                windowInsets = WindowInsets.navigationBars,
                                modifier = Modifier.testTag("bottom_navigation_bar")
                            ) {
                                navTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTo(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ElectricCyan,
                                            selectedTextColor = ElectricCyan,
                                            indicatorColor = ElectricBlue.copy(alpha = 0.22f),
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = TextMuted
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.route}")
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
                        if (showNav && useRail) {
                            NavigationRail(
                                containerColor = ShadowDeepNavy.copy(alpha = 0.96f),
                                modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                navTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTo(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = ElectricCyan,
                                            selectedTextColor = ElectricCyan,
                                            indicatorColor = ShadowGraphiteElevated,
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = TextMuted
                                        )
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color.Transparent)) {
                            Crossfade(targetState = currentRoute, label = "screen_crossfade") { route ->
                                when (route) {
                                    ShadowRouteNames.HOME -> HomeScreen(vm, strings, ::navigateTo, requestMicAndListen)
                                    ShadowRouteNames.APPS -> AppsScreen(vm, strings)
                                    ShadowRouteNames.FILES -> FilesScreen(vm, strings)
                                    ShadowRouteNames.AUTONOMOUS -> AutonomousScreen(vm, strings)
                                    ShadowRouteNames.MORE -> MoreScreen(vm, strings, ::navigateTo)
                                    ShadowRouteNames.CHAT -> ChatScreen(vm, strings, ::navigateBack, requestMicAndListen)
                                    ShadowRouteNames.WORKSPACE -> WorkspaceScreen(vm, strings, ::navigateBack)
                                    ShadowRouteNames.CODE_WORKSPACE -> CodeWorkspaceScreen(vm, strings, ::navigateBack)
                                    ShadowRouteNames.STUDY_FOCUS -> StudyFocusScreen(vm, strings, ::navigateBack)
                                    ShadowRouteNames.SEARCH_CENTER -> SearchCenterScreen(vm, strings, ::navigateBack)
                                    ShadowRouteNames.MEMORY_ALIASES -> MemoryAliasesScreen(vm, strings, ::navigateBack)
                                    ShadowRouteNames.AI_PROVIDERS -> AiProvidersEvalScreen(vm, strings, ::navigateBack)
                                    ShadowRouteNames.SECURITY_HISTORY -> SecurityHistoryScreen(vm, strings, ::navigateBack)
                                    ShadowRouteNames.SETTINGS_ABOUT -> SettingsAboutScreen(vm, strings, ::navigateBack)
                                    else -> HomeScreen(vm, strings, ::navigateTo, requestMicAndListen)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
