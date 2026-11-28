package com.tawfiq.linux

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tawfiq.core.AppResult
import com.tawfiq.core.OfficialSources
import com.tawfiq.core.PackageIds
import com.tawfiq.device.DeviceProfile
import com.tawfiq.device.RootStatus
import com.tawfiq.terminal.TermuxSourceClassification
import kotlinx.coroutines.flow.Flow

data class InstallationStep(
    val stepNumber: Int,
    val title: String,
    val description: String,
    val shellCommand: String?
)

/**
 * Validates real device prerequisites and tracks user-controlled Linux environment
 * lifecycle in Room + WorkManager. Never executes hidden scripts silently and never
 * simulates or fabricates a successful Linux installation.
 */
class LinuxEnvironmentRepository(
    private val dao: LinuxEnvironmentDao,
    private val workManager: WorkManager? = null
) {

    fun observeEnvironments(): Flow<List<LinuxEnvironmentEntity>> = dao.observeAllEnvironments()

    fun observeLogs(): Flow<List<EnvironmentLogEntity>> = dao.observeRecentLogs()

    suspend fun ensureDefaultsSeeded() {
        val now = System.currentTimeMillis()
        if (dao.getEnvironmentById(ROOTLESS_KALI_ID) == null) {
            dao.upsertEnvironment(
                LinuxEnvironmentEntity(
                    id = ROOTLESS_KALI_ID,
                    distroName = DistroType.KALI_LINUX.name,
                    modeName = OperatingMode.ROOTLESS_KALI.name,
                    phaseName = InstallPhase.NOT_INSTALLED.name,
                    progressPercent = 0,
                    estimatedStorageMb = 0L,
                    lastErrorMessage = null,
                    updatedAtEpochMs = now
                )
            )
        }
        if (dao.getEnvironmentById(ROOTED_KALI_ID) == null) {
            dao.upsertEnvironment(
                LinuxEnvironmentEntity(
                    id = ROOTED_KALI_ID,
                    distroName = DistroType.KALI_LINUX.name,
                    modeName = OperatingMode.ROOTED_KALI.name,
                    phaseName = InstallPhase.NOT_INSTALLED.name,
                    progressPercent = 0,
                    estimatedStorageMb = 0L,
                    lastErrorMessage = null,
                    updatedAtEpochMs = now
                )
            )
        }
    }

    fun getGuidedSteps(
        mode: OperatingMode,
        distro: DistroType,
        rootfsProfile: NetHunterRootfsProfile = NetHunterRootfsProfile.MINIMAL
    ): List<InstallationStep> {
        if (mode == OperatingMode.ROOTED_KALI) {
            return listOf(
                InstallationStep(
                    1,
                    "Verify Magisk Root & Kernel Compatibility",
                    "Confirm Magisk v24+ is installed and review whether your exact device codename has an official NetHunter kernel or requires NetHunter Lite.",
                    null
                ),
                InstallationStep(
                    2,
                    "Download Official Kali NetHunter Store & Chroot",
                    "Obtain the NetHunter app and verified chroot archive from ${OfficialSources.KALI_NETHUNTER_STORE} or ${OfficialSources.KALI_NETHUNTER_IMAGES}.",
                    null
                ),
                InstallationStep(
                    3,
                    "Import Verified Chroot inside NetHunter",
                    "Use NetHunter Chroot Manager to verify SHA-256 and extract Kali ARM64 rootfs into /data/local/nhsystem.",
                    null
                )
            )
        }

        return when (distro) {
            DistroType.KALI_LINUX -> listOf(
                InstallationStep(
                    1,
                    "Install Official Termux (F-Droid / GitHub)",
                    "Never use the deprecated Google Play Termux build. Install from ${OfficialSources.TERMUX_FDROID}.",
                    null
                ),
                InstallationStep(
                    2,
                    "Grant Termux Storage & Install wget",
                    "Official Kali NetHunter Rootless prerequisite step inside Termux:",
                    "termux-setup-storage && pkg update && pkg install -y wget"
                ),
                InstallationStep(
                    3,
                    "Download Official NetHunter Rootless Script",
                    "Fetch the official installer documented at ${OfficialSources.KALI_NETHUNTER_ROOTLESS_DOCS}:",
                    "wget -O install-nethunter-termux ${OfficialSources.KALI_NETHUNTER_INSTALL_SCRIPT}"
                ),
                InstallationStep(
                    4,
                    "Run Installer & Choose ${rootfsProfile.displayName}",
                    "Select option ${rootfsProfile.installerChoice} when prompted (~${rootfsProfile.requiredFreeStorageMb} MB free required). The script verifies SHA-512 checksums before extracting.",
                    "chmod +x install-nethunter-termux && ./install-nethunter-termux"
                ),
                InstallationStep(
                    5,
                    "Verify Real Installation Output",
                    "After Termux installation completes, run this verification command and paste its output into TAWFIQ to verify /etc/os-release and footprint:",
                    KaliVerificationParser.VERIFY_COMMAND
                ),
                InstallationStep(
                    6,
                    "Android 12+ Phantom Process Killer Advisory",
                    "If Android terminates background Kali/KeX sessions with Signal 9, run via ADB from a computer or enable 'Disable child process restrictions' in Android 14+ Developer Options.",
                    "adb shell \"/system/bin/device_config put activity_manager max_phantom_processes 2147483647\""
                )
            )
            DistroType.UBUNTU -> listOf(
                InstallationStep(
                    1,
                    "Install proot-distro in Termux",
                    "Install Termux's official PRoot distribution manager:",
                    "pkg update && pkg install -y proot-distro"
                ),
                InstallationStep(
                    2,
                    "Install & Verify Ubuntu",
                    "Downloads official Ubuntu rootfs inside Termux:",
                    "proot-distro install ubuntu && proot-distro login ubuntu -- cat /etc/os-release"
                )
            )
            DistroType.DEBIAN -> listOf(
                InstallationStep(
                    1,
                    "Install proot-distro in Termux",
                    "Install Termux's official PRoot distribution manager:",
                    "pkg update && pkg install -y proot-distro"
                ),
                InstallationStep(
                    2,
                    "Install & Verify Debian",
                    "Downloads official Debian rootfs inside Termux:",
                    "proot-distro install debian && proot-distro login debian -- cat /etc/os-release"
                )
            )
        }
    }

    suspend fun prepareGuidedInstallation(
        profile: DeviceProfile,
        mode: OperatingMode,
        distro: DistroType,
        rootfsProfile: NetHunterRootfsProfile = NetHunterRootfsProfile.MINIMAL,
        notificationsEnabled: Boolean = true
    ): AppResult<LinuxEnvironmentEntity> {
        if (mode == OperatingMode.NATIVE_LINUX_PORT) {
            return AppResult.Error(
                "Mode C (Native Linux OS Replacement) cannot be installed via Termux PRoot. Use Native OS Research & Compatibility Gate."
            )
        }
        val envId = environmentIdFor(mode)
        val now = System.currentTimeMillis()

        val requiredMb = if (distro == DistroType.KALI_LINUX && mode == OperatingMode.ROOTLESS_KALI) {
            rootfsProfile.requiredFreeStorageMb
        } else {
            distro.minRequiredStorageMb
        }

        if (!profile.isInternetConnected) {
            return recordFailure(
                envId,
                distro,
                mode,
                "No active internet connection. Connect to Wi-Fi before downloading rootfs packages.",
                now
            )
        }

        if (profile.freeStorageMb < requiredMb) {
            return recordFailure(
                envId,
                distro,
                mode,
                "Insufficient storage: ${profile.freeStorageMb} MB free, requires at least $requiredMb MB for ${distro.displayName} (${rootfsProfile.displayName}).",
                now
            )
        }

        if (mode == OperatingMode.ROOTLESS_KALI) {
            if (!profile.isTermuxInstalled) {
                return recordFailure(
                    envId,
                    distro,
                    mode,
                    "Termux (com.termux) is missing. Install official Termux from F-Droid or GitHub Releases first.",
                    now,
                    level = "WARN"
                )
            }
            if (profile.termuxDiscovery.sourceClassification == TermuxSourceClassification.GOOGLE_PLAY_DEPRECATED) {
                return recordFailure(
                    envId,
                    distro,
                    mode,
                    "Deprecated Google Play Store Termux build detected. Uninstall it and install Termux from F-Droid or GitHub Releases.",
                    now
                )
            }
        }

        if (mode == OperatingMode.ROOTED_KALI &&
            (profile.rootStatus == RootStatus.NOT_ROOTED || profile.rootStatus == RootStatus.INDETERMINATE)
        ) {
            return recordFailure(
                envId,
                distro,
                mode,
                "Root access not detected. Mode B requires an already-rooted device; switch to Mode A (Rootless).",
                now
            )
        }

        // Progress remains 0 until real verification output confirms installation (no simulated progress)
        val awaiting = LinuxEnvironmentEntity(
            id = envId,
            distroName = distro.name,
            modeName = mode.name,
            phaseName = InstallPhase.AWAITING_USER_TERMUX_EXECUTION.name,
            progressPercent = 0,
            estimatedStorageMb = 0L,
            lastErrorMessage = null,
            updatedAtEpochMs = now
        )
        dao.upsertEnvironment(awaiting)
        dao.insertLog(
            EnvironmentLogEntity(
                environmentId = envId,
                timestampEpochMs = now,
                level = "INFO",
                message = "Prerequisites verified (${profile.freeStorageMb} MB free). Background worker alerts: ${if (notificationsEnabled) "enabled" else "muted"}. Awaiting Termux verification."
            )
        )

        if (notificationsEnabled) {
            workManager?.let { wm ->
                val request = OneTimeWorkRequestBuilder<EnvironmentVerificationWorker>()
                    .setInputData(
                        Data.Builder()
                            .putString(EnvironmentVerificationWorker.KEY_ENV_ID, envId)
                            .putBoolean(EnvironmentVerificationWorker.KEY_NOTIFICATIONS_ENABLED, true)
                            .build()
                    )
                    .build()
                wm.enqueueUniqueWork("verify_$envId", ExistingWorkPolicy.REPLACE, request)
            }
        } else {
            workManager?.cancelUniqueWork("verify_$envId")
        }

        return AppResult.Success(awaiting)
    }

    suspend fun verifyInstallationFromOutput(
        mode: OperatingMode,
        distro: DistroType,
        rawTermuxOutput: String
    ): AppResult<VerificationParseResult.VerifiedInstalled> {
        val envId = environmentIdFor(mode)
        val now = System.currentTimeMillis()

        return when (val parsed = KaliVerificationParser.parse(rawTermuxOutput, distro)) {
            is VerificationParseResult.VerifiedInstalled -> {
                val measuredMb = parsed.measuredFootprintMb ?: 0L
                dao.upsertEnvironment(
                    LinuxEnvironmentEntity(
                        id = envId,
                        distroName = distro.name,
                        modeName = mode.name,
                        phaseName = InstallPhase.INSTALLED_STOPPED.name,
                        progressPercent = 100,
                        estimatedStorageMb = measuredMb,
                        lastErrorMessage = null,
                        updatedAtEpochMs = now
                    )
                )
                dao.insertLog(
                    EnvironmentLogEntity(
                        environmentId = envId,
                        timestampEpochMs = now,
                        level = "INFO",
                        message = "Verified ${parsed.detectedPrettyName} from Termux output" +
                            if (measuredMb > 0L) " ($measuredMb MB measured)." else "."
                    )
                )
                AppResult.Success(parsed)
            }
            is VerificationParseResult.FailureDetected -> {
                val existing = dao.getEnvironmentById(envId)
                dao.upsertEnvironment(
                    (existing ?: LinuxEnvironmentEntity(
                        id = envId,
                        distroName = distro.name,
                        modeName = mode.name,
                        phaseName = parsed.phase.name,
                        progressPercent = 0,
                        estimatedStorageMb = 0L,
                        lastErrorMessage = "${parsed.errorTitle}: ${parsed.remediation}",
                        updatedAtEpochMs = now
                    )).copy(
                        phaseName = parsed.phase.name,
                        lastErrorMessage = "${parsed.errorTitle}: ${parsed.remediation}",
                        updatedAtEpochMs = now
                    )
                )
                dao.insertLog(
                    EnvironmentLogEntity(
                        environmentId = envId,
                        timestampEpochMs = now,
                        level = "ERROR",
                        message = "${parsed.errorTitle} — ${parsed.remediation}"
                    )
                )
                AppResult.Error("${parsed.errorTitle}: ${parsed.remediation}")
            }
            is VerificationParseResult.Unrecognized -> {
                dao.insertLog(
                    EnvironmentLogEntity(
                        environmentId = envId,
                        timestampEpochMs = now,
                        level = "WARN",
                        message = parsed.reason
                    )
                )
                AppResult.Error(parsed.reason)
            }
        }
    }

    suspend fun setSessionState(mode: OperatingMode, running: Boolean): AppResult<InstallPhase> {
        val envId = environmentIdFor(mode)
        val existing = dao.getEnvironmentById(envId)
            ?: return AppResult.Error("Environment record not initialized.")
        val currentPhase = runCatching { InstallPhase.valueOf(existing.phaseName) }
            .getOrDefault(InstallPhase.NOT_INSTALLED)

        if (currentPhase != InstallPhase.INSTALLED_STOPPED && currentPhase != InstallPhase.RUNNING) {
            return AppResult.Error(
                "Cannot start or stop session while phase is ${currentPhase.name}. Verify Kali installation from Termux output first."
            )
        }
        val now = System.currentTimeMillis()
        val nextPhase = if (running) InstallPhase.RUNNING else InstallPhase.INSTALLED_STOPPED
        dao.upsertEnvironment(existing.copy(phaseName = nextPhase.name, updatedAtEpochMs = now))
        dao.insertLog(
            EnvironmentLogEntity(
                environmentId = envId,
                timestampEpochMs = now,
                level = "INFO",
                message = if (running) "Linux session marked active." else "Linux session stopped."
            )
        )
        return AppResult.Success(nextPhase)
    }

    suspend fun reportInterrupted(mode: OperatingMode, reason: String) {
        val envId = environmentIdFor(mode)
        val existing = dao.getEnvironmentById(envId)
        val now = System.currentTimeMillis()
        dao.upsertEnvironment(
            (existing ?: LinuxEnvironmentEntity(
                id = envId,
                distroName = DistroType.KALI_LINUX.name,
                modeName = mode.name,
                phaseName = InstallPhase.INTERRUPTED.name,
                progressPercent = 0,
                estimatedStorageMb = 0L,
                lastErrorMessage = reason,
                updatedAtEpochMs = now
            )).copy(
                phaseName = InstallPhase.INTERRUPTED.name,
                lastErrorMessage = reason,
                updatedAtEpochMs = now
            )
        )
        dao.insertLog(EnvironmentLogEntity(environmentId = envId, timestampEpochMs = now, level = "WARN", message = reason))
    }

    suspend fun clearLogs() = dao.clearLogs()

    private suspend fun recordFailure(
        envId: String,
        distro: DistroType,
        mode: OperatingMode,
        message: String,
        now: Long,
        level: String = "ERROR"
    ): AppResult.Error {
        val failed = LinuxEnvironmentEntity(
            id = envId,
            distroName = distro.name,
            modeName = mode.name,
            phaseName = InstallPhase.FAILED.name,
            progressPercent = 0,
            estimatedStorageMb = 0L,
            lastErrorMessage = message,
            updatedAtEpochMs = now
        )
        dao.upsertEnvironment(failed)
        dao.insertLog(EnvironmentLogEntity(environmentId = envId, timestampEpochMs = now, level = level, message = message))
        return AppResult.Error(message)
    }

    companion object {
        const val ROOTLESS_KALI_ID = "env_rootless_kali"
        const val ROOTED_KALI_ID = "env_rooted_kali"

        fun environmentIdFor(mode: OperatingMode): String {
            return if (mode == OperatingMode.ROOTED_KALI) ROOTED_KALI_ID else ROOTLESS_KALI_ID
        }
    }
}

class EnvironmentVerificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val envId = inputData.getString(KEY_ENV_ID) ?: return Result.failure()
        val alertsEnabled = inputData.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
        // Verifies Termux package presence in background without executing scripts or simulating success
        val pm = applicationContext.packageManager
        val termuxPresent = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(PackageIds.TERMUX, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(PackageIds.TERMUX, 0)
            }
            true
        }.getOrDefault(false)
        return Result.success(
            Data.Builder()
                .putString(KEY_ENV_ID, envId)
                .putBoolean(KEY_TERMUX_PRESENT, termuxPresent)
                .putBoolean(KEY_NOTIFICATIONS_ENABLED, alertsEnabled)
                .build()
        )
    }

    companion object {
        const val KEY_ENV_ID = "env_id"
        const val KEY_TERMUX_PRESENT = "termux_present"
        const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
    }
}
