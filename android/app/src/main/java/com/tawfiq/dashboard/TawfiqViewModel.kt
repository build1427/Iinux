package com.tawfiq.dashboard

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tawfiq.compatibility.CompatibilityEngine
import com.tawfiq.compatibility.FullCompatibilityAssessment
import com.tawfiq.core.AppResult
import com.tawfiq.core.DispatchersProvider
import com.tawfiq.desktop.DesktopLauncher
import com.tawfiq.device.DeviceInspector
import com.tawfiq.device.DeviceProfile
import com.tawfiq.linux.DistroType
import com.tawfiq.linux.EnvironmentLogEntity
import com.tawfiq.linux.InstallPhase
import com.tawfiq.linux.InstallationStep
import com.tawfiq.linux.LinuxEnvironmentEntity
import com.tawfiq.linux.LinuxEnvironmentRepository
import com.tawfiq.linux.NetHunterRootfsProfile
import com.tawfiq.linux.OperatingMode
import com.tawfiq.nativeos.NativeLinuxResearchEngine
import com.tawfiq.nativeos.NativeOsResearchReport
import com.tawfiq.rooted.RootedCompatibilityEvaluator
import com.tawfiq.rooted.RootedCompatibilityReport
import com.tawfiq.security.DestructiveActionGate
import com.tawfiq.security.DestructiveOperationRequest
import com.tawfiq.security.GateDecision
import com.tawfiq.security.SecurityValidationReport
import com.tawfiq.settings.AppSettings
import com.tawfiq.settings.SettingsStore
import com.tawfiq.storage.AppSandboxStorageSummary
import com.tawfiq.storage.ImportedFileInspection
import com.tawfiq.storage.StorageManager
import com.tawfiq.terminal.TerminalBridge
import com.tawfiq.terminal.TerminalEntry
import com.tawfiq.terminal.TermuxDispatchResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class KexAction {
    PASSWD,
    START,
    STATUS,
    STOP
}

data class TawfiqUiState(
    val isLoading: Boolean = true,
    val selectedMode: OperatingMode = OperatingMode.ROOTLESS_KALI,
    val selectedDistro: DistroType = DistroType.KALI_LINUX,
    val selectedRootfsProfile: NetHunterRootfsProfile = NetHunterRootfsProfile.MINIMAL,
    val deviceProfile: DeviceProfile? = null,
    val compatibility: FullCompatibilityAssessment? = null,
    val rootedReport: RootedCompatibilityReport? = null,
    val nativeResearchReport: NativeOsResearchReport? = null,
    val environments: List<LinuxEnvironmentEntity> = emptyList(),
    val logs: List<EnvironmentLogEntity> = emptyList(),
    val guidedSteps: List<InstallationStep> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val terminalEntries: List<TerminalEntry> = emptyList(),
    val commandHistory: List<String> = emptyList(),
    val sandboxStorage: AppSandboxStorageSummary = AppSandboxStorageSummary(0L, 0),
    val importedFile: ImportedFileInspection? = null,
    val securityReport: SecurityValidationReport = DestructiveActionGate.baselineSecurityAudit(),
    val nativePortChecklistConfirmed: Boolean = false,
    val nativePortExplicitConfirmed: Boolean = false,
    val nativePortExpectedSha256: String = "",
    val nativePortGateDecision: GateDecision? = null,
    val kexRunAsRootInProot: Boolean = false,
    val bannerMessage: String? = null
) {
    val activeEnvironment: LinuxEnvironmentEntity?
        get() = environments.firstOrNull {
            it.modeName == selectedMode.name
        } ?: environments.firstOrNull()
}

class TawfiqViewModel(
    private val dispatchers: DispatchersProvider,
    private val deviceInspector: DeviceInspector,
    private val compatibilityEngine: CompatibilityEngine,
    private val environmentRepository: LinuxEnvironmentRepository,
    private val settingsStore: SettingsStore,
    private val termuxBridge: TerminalBridge,
    private val kexDesktopManager: DesktopLauncher,
    private val storageAccessManager: StorageManager,
    private val rootedEvaluator: RootedCompatibilityEvaluator = RootedCompatibilityEvaluator(),
    private val nativeResearchEngine: NativeLinuxResearchEngine = NativeLinuxResearchEngine()
) : ViewModel() {

    private val _uiState = MutableStateFlow(TawfiqUiState())
    val uiState: StateFlow<TawfiqUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            withContext(dispatchers.io) {
                environmentRepository.ensureDefaultsSeeded()
            }
            refreshDeviceTelemetry()
            combine(
                environmentRepository.observeEnvironments(),
                environmentRepository.observeLogs(),
                settingsStore.settingsFlow
            ) { envs, logs, settings ->
                Triple(envs, logs, settings)
            }.collect { (envs, logs, settings) ->
                _uiState.update { current ->
                    val mode = if (current.isLoading) settings.defaultMode else current.selectedMode
                    val distro = if (current.isLoading) settings.preferredDistro else current.selectedDistro
                    current.copy(
                        isLoading = false,
                        selectedMode = mode,
                        selectedDistro = distro,
                        environments = envs,
                        logs = logs,
                        settings = settings,
                        guidedSteps = environmentRepository.getGuidedSteps(
                            mode,
                            distro,
                            current.selectedRootfsProfile
                        )
                    )
                }
            }
        }
    }

    fun refreshDeviceTelemetry() {
        viewModelScope.launch {
            val (profile, assessment, rooted, nativeResearch, sandbox) = withContext(dispatchers.io) {
                val p = deviceInspector.collectDeviceProfile()
                val a = compatibilityEngine.assess(p)
                val r = rootedEvaluator.evaluate(p, p.rootedEnvironment)
                val n = nativeResearchEngine.research(p)
                val s = storageAccessManager.inspectSandboxStorage()
                TelemetrySnapshot(p, a, r, n, s)
            }
            _uiState.update {
                it.copy(
                    deviceProfile = profile,
                    compatibility = assessment,
                    rootedReport = rooted,
                    nativeResearchReport = nativeResearch,
                    sandboxStorage = sandbox
                )
            }
        }
    }

    private data class TelemetrySnapshot(
        val profile: DeviceProfile,
        val assessment: FullCompatibilityAssessment,
        val rootedReport: RootedCompatibilityReport,
        val nativeResearchReport: NativeOsResearchReport,
        val sandboxStorage: AppSandboxStorageSummary
    )

    fun selectMode(mode: OperatingMode) {
        _uiState.update { state ->
            state.copy(
                selectedMode = mode,
                guidedSteps = environmentRepository.getGuidedSteps(
                    mode,
                    state.selectedDistro,
                    state.selectedRootfsProfile
                ),
                bannerMessage = null
            )
        }
    }

    fun selectDistro(distro: DistroType) {
        _uiState.update { state ->
            state.copy(
                selectedDistro = distro,
                guidedSteps = environmentRepository.getGuidedSteps(
                    state.selectedMode,
                    distro,
                    state.selectedRootfsProfile
                ),
                bannerMessage = null
            )
        }
    }

    fun selectRootfsProfile(profile: NetHunterRootfsProfile) {
        _uiState.update { state ->
            state.copy(
                selectedRootfsProfile = profile,
                guidedSteps = environmentRepository.getGuidedSteps(
                    state.selectedMode,
                    state.selectedDistro,
                    profile
                ),
                bannerMessage = null
            )
        }
    }

    fun startGuidedInstall() {
        val snapshot = _uiState.value
        val profile = snapshot.deviceProfile ?: return
        val mode = snapshot.selectedMode
        val distro = snapshot.selectedDistro
        val rootfs = snapshot.selectedRootfsProfile
        val notificationsEnabled = snapshot.settings.notificationsEnabled
        viewModelScope.launch {
            val result = withContext(dispatchers.io) {
                environmentRepository.prepareGuidedInstallation(
                    profile = profile,
                    mode = mode,
                    distro = distro,
                    rootfsProfile = rootfs,
                    notificationsEnabled = notificationsEnabled
                )
            }
            when (result) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        bannerMessage = "Prerequisites verified. Execute the official commands in Termux, then paste verification output."
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(bannerMessage = result.message)
                }
            }
        }
    }

    fun verifyInstallationFromTermuxOutput(rawTermuxOutput: String) {
        val mode = _uiState.value.selectedMode
        val distro = _uiState.value.selectedDistro
        viewModelScope.launch {
            val result = withContext(dispatchers.io) {
                environmentRepository.verifyInstallationFromOutput(mode, distro, rawTermuxOutput)
            }
            when (result) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        bannerMessage = "Verified ${result.data.detectedPrettyName} from Termux output."
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(bannerMessage = result.message)
                }
            }
        }
    }

    fun dispatchKaliShellToTermux(asRoot: Boolean = false) {
        val profile = _uiState.value.deviceProfile ?: return
        val args = if (asRoot) arrayOf("-r") else emptyArray()
        val readable = if (asRoot) "nethunter -r" else "nethunter"
        val result = termuxBridge.dispatchTermuxRunCommand(
            profile = profile,
            executableName = "nethunter",
            arguments = args,
            readableCommand = readable,
            background = false
        )
        handleDispatchResult(result)
    }

    fun dispatchOfficialInstallerPrepToTermux() {
        val profile = _uiState.value.deviceProfile ?: return
        val cmd = "termux-setup-storage && pkg update && pkg install -y wget && wget -O install-nethunter-termux https://offs.ec/2MceZWr && chmod +x install-nethunter-termux && ./install-nethunter-termux"
        val result = termuxBridge.dispatchTermuxRunCommand(
            profile = profile,
            executableName = "bash",
            arguments = arrayOf("-c", cmd),
            readableCommand = cmd,
            background = false
        )
        handleDispatchResult(result)
    }

    fun setKexRunAsRoot(asRoot: Boolean) {
        _uiState.update { it.copy(kexRunAsRootInProot = asRoot) }
    }

    fun dispatchKexAction(action: KexAction) {
        val profile = _uiState.value.deviceProfile ?: return
        val asRoot = _uiState.value.kexRunAsRootInProot
        val baseArgs = if (asRoot) listOf("-r", "kex") else listOf("kex")
        val subArg = when (action) {
            KexAction.PASSWD -> "passwd"
            KexAction.START -> ""
            KexAction.STATUS -> "status"
            KexAction.STOP -> "stop"
        }
        val finalArgs = if (subArg.isNotEmpty()) (baseArgs + subArg).toTypedArray() else baseArgs.toTypedArray()
        val readable = buildString {
            append("nethunter ")
            if (asRoot) append("-r ")
            append("kex")
            if (subArg.isNotEmpty()) append(" $subArg") else append(" &")
        }
        val result = termuxBridge.dispatchTermuxRunCommand(
            profile = profile,
            executableName = "nethunter",
            arguments = finalArgs,
            readableCommand = readable,
            background = action == KexAction.START
        )
        handleDispatchResult(result)
    }

    private fun handleDispatchResult(result: TermuxDispatchResult) {
        when (result) {
            is TermuxDispatchResult.Dispatched -> _uiState.update {
                it.copy(bannerMessage = result.summary)
            }
            is TermuxDispatchResult.FallbackRequired -> _uiState.update {
                it.copy(bannerMessage = result.reason)
            }
        }
    }

    fun setSessionRunning(running: Boolean) {
        val mode = _uiState.value.selectedMode
        viewModelScope.launch {
            val result = withContext(dispatchers.io) {
                environmentRepository.setSessionState(mode, running)
            }
            if (result is AppResult.Error) {
                _uiState.update { it.copy(bannerMessage = result.message) }
            }
        }
    }

    fun markInterrupted(reason: String = "Installation interrupted before completion. Verify free space and resume in Termux.") {
        val mode = _uiState.value.selectedMode
        viewModelScope.launch {
            withContext(dispatchers.io) {
                environmentRepository.reportInterrupted(mode, reason)
            }
            _uiState.update { it.copy(bannerMessage = reason) }
        }
    }

    fun clearEnvironmentLogs() {
        viewModelScope.launch {
            withContext(dispatchers.io) {
                environmentRepository.clearLogs()
            }
        }
    }

    fun launchTermuxOrDownload() {
        val launched = termuxBridge.launchTermux()
        if (!launched) {
            _uiState.update {
                it.copy(bannerMessage = "Termux is not installed. Opening official F-Droid Termux source.")
            }
            termuxBridge.openTermuxDownloadPage()
        } else {
            viewModelScope.launch {
                val env = _uiState.value.activeEnvironment
                if (env != null && (env.phaseName == InstallPhase.INSTALLED_STOPPED.name || env.phaseName == InstallPhase.RUNNING.name)) {
                    withContext(dispatchers.io) {
                        environmentRepository.setSessionState(_uiState.value.selectedMode, true)
                    }
                }
            }
        }
    }

    fun launchKexOrShowNotice() {
        val launched = kexDesktopManager.launchKexClient()
        if (!launched) {
            _uiState.update {
                it.copy(bannerMessage = "NetHunter KeX client not found. Install it from the official Kali NetHunter Store.")
            }
        }
    }

    fun openOfficialUrl(url: String) {
        val opened = termuxBridge.openUrl(url)
        if (!opened) {
            _uiState.update { it.copy(bannerMessage = "No browser activity available to open $url") }
        }
    }

    fun copyCommand(label: String, command: String) {
        termuxBridge.copyToClipboard(label, command)
        _uiState.update { it.copy(bannerMessage = "Copied command to clipboard.") }
    }

    fun runTerminalCommand(rawCommand: String) {
        val trimmed = rawCommand.trim()
        if (trimmed.equals("clear", ignoreCase = true)) {
            _uiState.update { it.copy(terminalEntries = emptyList()) }
            return
        }
        val profile = _uiState.value.deviceProfile ?: return
        val entry = termuxBridge.executeSafeConsoleCommand(trimmed, profile)
        if (entry.command.isBlank()) return
        _uiState.update { state ->
            state.copy(
                terminalEntries = state.terminalEntries + entry,
                commandHistory = (listOf(trimmed) + state.commandHistory).distinct().take(25)
            )
        }
    }

    fun clearTerminal() {
        _uiState.update { it.copy(terminalEntries = emptyList()) }
    }

    fun updateNativePortInputs(
        checklistConfirmed: Boolean? = null,
        explicitConfirmed: Boolean? = null,
        expectedSha256: String? = null
    ) {
        _uiState.update { state ->
            state.copy(
                nativePortChecklistConfirmed = checklistConfirmed ?: state.nativePortChecklistConfirmed,
                nativePortExplicitConfirmed = explicitConfirmed ?: state.nativePortExplicitConfirmed,
                nativePortExpectedSha256 = expectedSha256 ?: state.nativePortExpectedSha256,
                nativePortGateDecision = null
            )
        }
    }

    fun evaluateNativePortGate() {
        val state = _uiState.value
        val profile = state.deviceProfile ?: return
        val nativeReport = state.compatibility?.nativeLinuxOs ?: return
        val matched = nativeReport.matchedDeviceEntry
        val pickedName = state.importedFile?.displayName.orEmpty()
        val (notGenericImage, genericReason) = if (pickedName.isNotBlank()) {
            nativeResearchEngine.validateImageIsNotGenericRootfs(pickedName)
        } else {
            true to ""
        }
        val decision = DestructiveActionGate.evaluate(
            DestructiveOperationRequest(
                operationName = "Native Linux OS Port Preparation",
                deviceCodename = profile.codename,
                verifiedImageSource = matched?.officialDownloadUrl,
                expectedSha256 = state.nativePortExpectedSha256,
                actualSha256 = state.importedFile?.sha256Hex,
                isCompatibilityVerified = matched != null && matched.nativeLinuxOsName != null && notGenericImage,
                userConfirmedBackupChecklist = state.nativePortChecklistConfirmed,
                userExplicitConfirmation = state.nativePortExplicitConfirmed
            )
        )
        val finalDecision = if (!notGenericImage && decision is GateDecision.Blocked) {
            GateDecision.Blocked(listOf(genericReason) + decision.reasons)
        } else {
            decision
        }
        _uiState.update { it.copy(nativePortGateDecision = finalDecision) }
    }

    fun inspectImportedSafFile(uri: Uri, displayName: String) {
        viewModelScope.launch {
            val result = withContext(dispatchers.io) {
                storageAccessManager.verifyImportedFileViaSaf(uri, displayName)
            }
            when (result) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        importedFile = result.data,
                        bannerMessage = "Computed SHA-256 for ${result.data.displayName}"
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(bannerMessage = result.message)
                }
            }
        }
    }

    fun exportDiagnosticsViaSaf(uri: Uri) {
        val state = _uiState.value
        val profile = state.deviceProfile
        val reportText = buildString {
            appendLine("TAWFIQ Diagnostic Report (v1.0.0)")
            appendLine("Device: ${profile?.manufacturer} ${profile?.model} (${profile?.codename})")
            appendLine("Android: ${profile?.androidRelease} (API ${profile?.sdkInt})")
            appendLine("ABI: ${profile?.cpuAbi}")
            appendLine("Kernel: ${profile?.kernelVersion}")
            appendLine("Termux Discovery: ${profile?.termuxDiscovery}")
            appendLine("Root: ${profile?.rootStatus?.name} - ${profile?.rootEvidence}")
            appendLine("Bootloader: ${profile?.bootloaderStatus?.name}")
            appendLine("Storage Free/Total: ${profile?.freeStorageMb} MB / ${profile?.totalStorageMb} MB")
            appendLine("Mode A Compatibility: ${state.compatibility?.rootlessKali?.tier?.label}")
            appendLine("Mode B Compatibility: ${state.compatibility?.rootedNetHunter?.tier?.label}")
            appendLine("Mode C Compatibility: ${state.compatibility?.nativeLinuxOs?.tier?.label}")
        }
        viewModelScope.launch {
            val result = withContext(dispatchers.io) {
                storageAccessManager.exportDiagnosticBundleToUri(uri, reportText)
            }
            when (result) {
                is AppResult.Success -> _uiState.update { it.copy(bannerMessage = result.data) }
                is AppResult.Error -> _uiState.update { it.copy(bannerMessage = result.message) }
            }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            withContext(dispatchers.io) {
                settingsStore.updateSettings(transform)
            }
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            withContext(dispatchers.io) {
                settingsStore.resetDefaults()
            }
            _uiState.update { it.copy(bannerMessage = "Application settings restored to defaults.") }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    class Factory(
        private val container: com.tawfiq.app.AppContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TawfiqViewModel(
                dispatchers = container.dispatchers,
                deviceInspector = container.deviceInspector,
                compatibilityEngine = container.compatibilityEngine,
                environmentRepository = container.environmentRepository,
                settingsStore = container.settingsRepository,
                termuxBridge = container.termuxBridge,
                kexDesktopManager = container.kexDesktopManager,
                storageAccessManager = container.storageAccessManager,
                rootedEvaluator = container.rootedCompatibilityEvaluator,
                nativeResearchEngine = container.nativeOsResearchEngine
            ) as T
        }
    }
}
