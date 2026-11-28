package com.tawfiq.dashboard

import android.net.Uri
import com.tawfiq.compatibility.CompatibilityEngine
import com.tawfiq.core.AppResult
import com.tawfiq.core.DispatchersProvider
import com.tawfiq.desktop.DesktopLauncher
import com.tawfiq.device.BootloaderStatus
import com.tawfiq.device.DeviceInspector
import com.tawfiq.device.DeviceProfile
import com.tawfiq.device.RootStatus
import com.tawfiq.device.ThermalLevel
import com.tawfiq.linux.EnvironmentLogEntity
import com.tawfiq.linux.LinuxEnvironmentDao
import com.tawfiq.linux.LinuxEnvironmentEntity
import com.tawfiq.linux.LinuxEnvironmentRepository
import com.tawfiq.linux.OperatingMode
import com.tawfiq.settings.AppSettings
import com.tawfiq.settings.SettingsStore
import com.tawfiq.storage.AppSandboxStorageSummary
import com.tawfiq.storage.ImportedFileInspection
import com.tawfiq.storage.StorageManager
import com.tawfiq.terminal.TerminalBridge
import com.tawfiq.terminal.TerminalEntry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TawfiqViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val dispatchers = object : DispatchersProvider {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }

    private class InMemoryDao : LinuxEnvironmentDao {
        private val envs = MutableStateFlow<Map<String, LinuxEnvironmentEntity>>(emptyMap())
        private val logs = MutableStateFlow<List<EnvironmentLogEntity>>(emptyList())
        override fun observeAllEnvironments(): Flow<List<LinuxEnvironmentEntity>> = envs.map { it.values.toList() }
        override fun observeEnvironment(id: String): Flow<LinuxEnvironmentEntity?> = envs.map { it[id] }
        override suspend fun getEnvironmentById(id: String): LinuxEnvironmentEntity? = envs.value[id]
        override suspend fun upsertEnvironment(entity: LinuxEnvironmentEntity) { envs.value = envs.value + (entity.id to entity) }
        override fun observeRecentLogs(): Flow<List<EnvironmentLogEntity>> = logs
        override suspend fun insertLog(log: EnvironmentLogEntity) { logs.value = listOf(log) + logs.value }
        override suspend fun clearLogs() { logs.value = emptyList() }
    }

    private class FakeSettingsStore : SettingsStore {
        private val flow = MutableStateFlow(AppSettings())
        override val settingsFlow: Flow<AppSettings> = flow
        override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) { flow.value = transform(flow.value) }
        override suspend fun resetDefaults() { flow.value = AppSettings() }
    }

    private class FakeTerminalBridge : TerminalBridge {
        var lastCopied: String? = null
        var lastDispatchedCommand: String? = null
        override fun launchTermux(): Boolean = false
        override fun openTermuxDownloadPage(): Boolean = true
        override fun openUrl(url: String): Boolean = true
        override fun copyToClipboard(label: String, text: String) { lastCopied = text }
        override fun dispatchTermuxRunCommand(
            profile: DeviceProfile,
            executableName: String,
            arguments: Array<String>,
            readableCommand: String,
            background: Boolean
        ): com.tawfiq.terminal.TermuxDispatchResult {
            lastDispatchedCommand = readableCommand
            return com.tawfiq.terminal.TermuxDispatchResult.Dispatched("Dispatched $readableCommand")
        }
        override fun executeSafeConsoleCommand(rawInput: String, profile: DeviceProfile): TerminalEntry {
            return TerminalEntry(1L, rawInput, "Linux ${profile.codename} ${profile.cpuAbi}")
        }
    }

    private class FakeDesktopLauncher : DesktopLauncher {
        override fun launchKexClient(): Boolean = false
    }

    private class FakeStorageManager : StorageManager {
        override fun inspectSandboxStorage() = AppSandboxStorageSummary(4L, 1)
        override fun exportDiagnosticBundleToUri(uri: Uri, content: String) = AppResult.Success("Exported")
        override fun verifyImportedFileViaSaf(uri: Uri, displayName: String) =
            AppResult.Success(ImportedFileInspection(displayName, 1024L, "a".repeat(64)))
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `viewmodel initializes device profile, mode selection, terminal command, and settings reset`() = runTest {
        val inspector = object : DeviceInspector {
            override fun collectDeviceProfile() = DeviceProfile(
                manufacturer = "OnePlus",
                model = "OnePlus 7 Pro",
                codename = "guacamole",
                brand = "OnePlus",
                androidRelease = "13",
                sdkInt = 33,
                buildFingerprint = "fp",
                securityPatch = "2024-01-01",
                cpuAbi = "arm64-v8a",
                supportedAbis = listOf("arm64-v8a"),
                hardwareBoard = "msmnile",
                socInfo = "Snapdragon 855",
                kernelVersion = "4.14.190",
                bootloaderStatus = BootloaderStatus.UNLOCKED,
                bootloaderEvidence = "orange",
                totalRamMb = 8192L,
                availableRamMb = 4200L,
                totalStorageMb = 256000L,
                freeStorageMb = 45000L,
                rootStatus = RootStatus.MAGISK_DETECTED,
                rootEvidence = "Magisk present",
                displayResolution = "1440 x 3120",
                isTermuxInstalled = true,
                isNetHunterAppInstalled = false,
                isKexInstalled = false,
                isInternetConnected = true,
                batteryPercent = 76,
                isCharging = false,
                thermalLevel = ThermalLevel.NOMINAL
            )
        }

        val vm = TawfiqViewModel(
            dispatchers = dispatchers,
            deviceInspector = inspector,
            compatibilityEngine = CompatibilityEngine(),
            environmentRepository = LinuxEnvironmentRepository(InMemoryDao()),
            settingsStore = FakeSettingsStore(),
            termuxBridge = FakeTerminalBridge(),
            kexDesktopManager = FakeDesktopLauncher(),
            storageAccessManager = FakeStorageManager()
        )

        advanceUntilIdle()
        assertEquals("guacamole", vm.uiState.value.deviceProfile?.codename)
        assertEquals(com.tawfiq.compatibility.CompatibilityTier.FULLY_SUPPORTED, vm.uiState.value.rootedReport?.overallTier)
        assertTrue(vm.uiState.value.rootedReport?.netHunterLiteSupported == true)
        assertTrue(vm.uiState.value.rootedReport?.deviceKernelSupported == true)
        assertEquals(true, vm.uiState.value.nativeResearchReport?.isVerifiedNativePort)
        assertEquals(false, vm.uiState.value.nativeResearchReport?.kaliBootableClaimAllowed)

        vm.selectMode(OperatingMode.ROOTED_KALI)
        assertEquals(OperatingMode.ROOTED_KALI, vm.uiState.value.selectedMode)

        vm.runTerminalCommand("uname -a")
        assertTrue(vm.uiState.value.terminalEntries.any { it.output.contains("guacamole") })

        vm.selectMode(OperatingMode.ROOTLESS_KALI)
        vm.startGuidedInstall()
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.activeEnvironment?.progressPercent)

        vm.verifyInstallationFromTermuxOutput("ID=kali\nPRETTY_NAME=\"Kali GNU/Linux Rolling\"\n3100\t/data/data/com.termux/files/home/kali-arm64")
        advanceUntilIdle()
        assertEquals(100, vm.uiState.value.activeEnvironment?.progressPercent)
        assertEquals(3100L, vm.uiState.value.activeEnvironment?.estimatedStorageMb)

        vm.dispatchKexAction(KexAction.STATUS)

        vm.updateSettings { it.copy(terminalFontSizeSp = 18) }
        advanceUntilIdle()
        assertEquals(18, vm.uiState.value.settings.terminalFontSizeSp)

        vm.resetSettings()
        advanceUntilIdle()
        assertEquals(13, vm.uiState.value.settings.terminalFontSizeSp)
    }
}
