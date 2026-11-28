package com.tawfiq.app

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tawfiq.compatibility.CompatibilityScreen
import com.tawfiq.dashboard.DashboardScreen
import com.tawfiq.dashboard.TawfiqViewModel
import com.tawfiq.desktop.DesktopScreen
import com.tawfiq.linux.LinuxManagerScreen
import com.tawfiq.monitor.SystemMonitorScreen
import com.tawfiq.nativeos.NativeOsResearchScreen
import com.tawfiq.rooted.RootedModuleScreen
import com.tawfiq.settings.SettingsScreen
import com.tawfiq.settings.ThemePreference
import com.tawfiq.storage.FileManagerScreen
import com.tawfiq.terminal.TerminalScreen
import com.tawfiq.ui.theme.TawfiqTheme

object TawfiqRoutes {
    const val DASHBOARD = "dashboard"
    const val LINUX = "linux"
    const val TERMINAL = "terminal"
    const val DESKTOP = "desktop"
    const val COMPATIBILITY = "compatibility"
    const val ROOTED = "rooted"
    const val NATIVE_RESEARCH = "native_research"
    const val MONITOR = "monitor"
    const val FILES = "files"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as TawfiqApplication).container
        setContent {
            val viewModel: TawfiqViewModel = viewModel(
                factory = TawfiqViewModel.Factory(appContainer)
            )
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            TawfiqTheme(themePreference = state.settings.theme) {
                TawfiqRootApp(
                    viewModel = viewModel,
                    resolveDisplayName = { uri -> queryDisplayName(uri) }
                )
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment ?: "selected_file"
    }
}

@Composable
fun TawfiqRootApp(
    viewModel: TawfiqViewModel,
    resolveDisplayName: (Uri) -> String
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: TawfiqRoutes.DASHBOARD

    val safOpenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectImportedSafFile(uri, resolveDisplayName(uri))
        }
    }

    val safExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            viewModel.exportDiagnosticsViaSaf(uri)
        }
    }

    LaunchedEffect(state.bannerMessage) {
        val msg = state.bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.dismissBanner()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                val items = listOf(
                    Triple(TawfiqRoutes.DASHBOARD, "Dashboard", Icons.Default.Dashboard),
                    Triple(TawfiqRoutes.LINUX, "Linux", Icons.Default.Build),
                    Triple(TawfiqRoutes.TERMINAL, "Terminal", Icons.Default.Terminal),
                    Triple(TawfiqRoutes.DESKTOP, "Desktop", Icons.Default.DesktopWindows),
                    Triple(TawfiqRoutes.SETTINGS, "Settings", Icons.Default.Settings)
                )
                items.forEach { (route, label, icon) ->
                    NavigationBarItem(
                        selected = currentRoute == route,
                        onClick = {
                            navController.navigate(route) {
                                popUpTo(TawfiqRoutes.DASHBOARD) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TawfiqRoutes.DASHBOARD,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(TawfiqRoutes.DASHBOARD) {
                DashboardScreen(
                    state = state,
                    onSelectMode = viewModel::selectMode,
                    onLaunchKali = viewModel::launchTermuxOrDownload,
                    onOpenInstall = { navController.navigate(TawfiqRoutes.LINUX) },
                    onOpenTerminal = { navController.navigate(TawfiqRoutes.TERMINAL) },
                    onOpenDesktop = { navController.navigate(TawfiqRoutes.DESKTOP) },
                    onOpenCompatibility = { navController.navigate(TawfiqRoutes.COMPATIBILITY) },
                    onOpenMonitor = { navController.navigate(TawfiqRoutes.MONITOR) },
                    onOpenSettings = { navController.navigate(TawfiqRoutes.SETTINGS) },
                    onOpenFiles = { navController.navigate(TawfiqRoutes.FILES) },
                    onOpenRooted = { navController.navigate(TawfiqRoutes.ROOTED) },
                    onOpenNativeResearch = { navController.navigate(TawfiqRoutes.NATIVE_RESEARCH) },
                    onRefreshTelemetry = viewModel::refreshDeviceTelemetry
                )
            }
            composable(TawfiqRoutes.LINUX) {
                LinuxManagerScreen(
                    state = state,
                    onSelectDistro = viewModel::selectDistro,
                    onSelectRootfsProfile = viewModel::selectRootfsProfile,
                    onPrepareInstall = viewModel::startGuidedInstall,
                    onDispatchInstallerToTermux = viewModel::dispatchOfficialInstallerPrepToTermux,
                    onLaunchKaliShellInTermux = viewModel::dispatchKaliShellToTermux,
                    onVerifyTermuxOutput = viewModel::verifyInstallationFromTermuxOutput,
                    onStartSession = { viewModel.setSessionRunning(true) },
                    onStopSession = { viewModel.setSessionRunning(false) },
                    onMarkInterrupted = { viewModel.markInterrupted() },
                    onLaunchTermux = viewModel::launchTermuxOrDownload,
                    onCopyCommand = viewModel::copyCommand,
                    onOpenDocs = viewModel::openOfficialUrl,
                    onClearLogs = viewModel::clearEnvironmentLogs,
                    onOpenNativeResearch = { navController.navigate(TawfiqRoutes.NATIVE_RESEARCH) },
                    onSwitchToRootlessMode = { viewModel.selectMode(com.tawfiq.linux.OperatingMode.ROOTLESS_KALI) }
                )
            }
            composable(TawfiqRoutes.TERMINAL) {
                TerminalScreen(
                    state = state,
                    onExecuteCommand = viewModel::runTerminalCommand,
                    onClearTerminal = viewModel::clearTerminal,
                    onCopyText = viewModel::copyCommand,
                    onLaunchTermux = viewModel::launchTermuxOrDownload
                )
            }
            composable(TawfiqRoutes.DESKTOP) {
                DesktopScreen(
                    state = state,
                    onSelectResolution = { res ->
                        viewModel.updateSettings { it.copy(desktopResolution = res) }
                    },
                    onSetRunAsRoot = viewModel::setKexRunAsRoot,
                    onDispatchKexAction = viewModel::dispatchKexAction,
                    onCopyCommand = viewModel::copyCommand,
                    onLaunchKex = viewModel::launchKexOrShowNotice,
                    onOpenKexDocs = viewModel::openOfficialUrl
                )
            }
            composable(TawfiqRoutes.COMPATIBILITY) {
                CompatibilityScreen(
                    state = state,
                    onOpenUrl = viewModel::openOfficialUrl,
                    onPickImageForSha256 = { safOpenLauncher.launch(arrayOf("*/*")) },
                    onUpdateNativeInputs = viewModel::updateNativePortInputs,
                    onEvaluateNativeGate = viewModel::evaluateNativePortGate,
                    onOpenNativeResearch = { navController.navigate(TawfiqRoutes.NATIVE_RESEARCH) }
                )
            }
            composable(TawfiqRoutes.ROOTED) {
                RootedModuleScreen(
                    state = state,
                    onRefresh = viewModel::refreshDeviceTelemetry,
                    onOpenUrl = viewModel::openOfficialUrl
                )
            }
            composable(TawfiqRoutes.NATIVE_RESEARCH) {
                NativeOsResearchScreen(
                    state = state,
                    onRefresh = viewModel::refreshDeviceTelemetry,
                    onOpenSafetyGate = { navController.navigate(TawfiqRoutes.COMPATIBILITY) },
                    onOpenUrl = viewModel::openOfficialUrl
                )
            }
            composable(TawfiqRoutes.MONITOR) {
                SystemMonitorScreen(
                    state = state,
                    onRefresh = viewModel::refreshDeviceTelemetry
                )
            }
            composable(TawfiqRoutes.FILES) {
                FileManagerScreen(
                    state = state,
                    onPickFileViaSaf = { safOpenLauncher.launch(arrayOf("*/*")) },
                    onExportDiagnosticsViaSaf = { safExportLauncher.launch("tawfiq-diagnostics.txt") }
                )
            }
            composable(TawfiqRoutes.SETTINGS) {
                SettingsScreen(
                    state = state,
                    onUpdateSettings = viewModel::updateSettings,
                    onResetSettings = viewModel::resetSettings
                )
            }
        }
    }
}
