package com.tawfiq.device

import com.tawfiq.rooted.RootedEnvironmentReport
import com.tawfiq.terminal.TermuxDiscoveryReport

enum class RootStatus {
    NOT_ROOTED,
    ROOT_BINARIES_DETECTED,
    MAGISK_DETECTED,
    KERNELSU_DETECTED,
    INDETERMINATE
}

enum class BootloaderStatus {
    LOCKED_OR_VERIFIED_BOOT,
    UNLOCKED,
    UNKNOWN_RESTRICTED
}

enum class ThermalLevel {
    NOMINAL,
    MODERATE,
    SEVERE,
    UNAVAILABLE
}

data class DeviceProfile(
    val manufacturer: String,
    val model: String,
    val codename: String,
    val brand: String,
    val androidRelease: String,
    val sdkInt: Int,
    val buildFingerprint: String,
    val securityPatch: String,
    val cpuAbi: String,
    val supportedAbis: List<String>,
    val hardwareBoard: String,
    val socInfo: String,
    val kernelVersion: String,
    val bootloaderStatus: BootloaderStatus,
    val bootloaderEvidence: String,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val totalStorageMb: Long,
    val freeStorageMb: Long,
    val rootStatus: RootStatus,
    val rootEvidence: String,
    val displayResolution: String,
    val isTermuxInstalled: Boolean,
    val isNetHunterAppInstalled: Boolean,
    val isKexInstalled: Boolean,
    val isInternetConnected: Boolean,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val thermalLevel: ThermalLevel,
    val termuxDiscovery: TermuxDiscoveryReport = TermuxDiscoveryReport(isTermuxInstalled = isTermuxInstalled),
    val rootedEnvironment: RootedEnvironmentReport = RootedEnvironmentReport(
        rootStatus = rootStatus,
        rootEvidence = rootEvidence,
        magiskDetected = rootStatus == RootStatus.MAGISK_DETECTED,
        netHunterAppInstalled = isNetHunterAppInstalled
    )
)
