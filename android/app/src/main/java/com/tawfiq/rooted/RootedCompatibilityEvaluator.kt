package com.tawfiq.rooted

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.tawfiq.compatibility.CompatibilityTier
import com.tawfiq.compatibility.KnownDevicesCatalog
import com.tawfiq.compatibility.VerifiedDevicePort
import com.tawfiq.core.OfficialSources
import com.tawfiq.core.PackageIds
import com.tawfiq.device.DeviceProfile
import com.tawfiq.device.RootStatus
import java.io.File

enum class SelinuxReadOnlyState {
    ENFORCING,
    PERMISSIVE,
    RESTRICTED_UNREADABLE
}

data class RootedEnvironmentReport(
    val rootStatus: RootStatus = RootStatus.NOT_ROOTED,
    val rootEvidence: String = "",
    val magiskDetected: Boolean = false,
    val magiskVersionName: String? = null,
    val magiskVersionCode: Long = 0L,
    val magiskCompatibilityNote: String = "Magisk package not detected.",
    val selinuxState: SelinuxReadOnlyState = SelinuxReadOnlyState.RESTRICTED_UNREADABLE,
    val buildTags: String = "unknown",
    val suPathsFound: List<String> = emptyList(),
    val netHunterAppInstalled: Boolean = false,
    val readOnlyVerificationNote: String =
        "Performed strictly read-only filesystem and PackageManager checks. `su` was never executed and no root exploit or partition operation was attempted."
)

data class WirelessAdapterGuidance(
    val chipsetFamily: String,
    val driverModule: String,
    val capabilities: String,
    val kernelNote: String
)

data class RootedCompatibilityReport(
    val environment: RootedEnvironmentReport,
    val overallTier: CompatibilityTier,
    val netHunterLiteSupported: Boolean,
    val netHunterLiteSummary: String,
    val netHunterLiteSteps: List<String>,
    val deviceKernelSupported: Boolean,
    val deviceKernelSummary: String,
    val matchedDeviceEntry: VerifiedDevicePort?,
    val kernelSignatureDetected: Boolean,
    val wirelessGuidance: List<WirelessAdapterGuidance>,
    val explicitSafetyWarnings: List<String>
)

/**
 * Strictly read-only inspection of root binaries, Magisk package version, KernelSU/APatch
 * markers, and SELinux mode. Never executes `su`, never attempts privilege escalation,
 * and never modifies SELinux, boot, or recovery partitions.
 */
object RootedCompatibilityInspector {

    private val SU_CANDIDATE_PATHS = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/vendor/bin/su",
        "/su/bin/su",
        "/data/local/su",
        "/data/local/bin/su"
    )

    fun inspectReadOnly(context: Context): RootedEnvironmentReport {
        val pm = context.packageManager
        val magiskInfo = getPackageInfoCompat(pm, PackageIds.MAGISK)
        val netHunterInstalled = getPackageInfoCompat(pm, PackageIds.NETHUNTER) != null

        val existingSu = SU_CANDIDATE_PATHS.filter { path ->
            runCatching { File(path).exists() }.getOrDefault(false)
        }
        val ksuMarker = runCatching { File("/data/adb/ksu").exists() }.getOrDefault(false)
        val magiskMarker = runCatching { File("/data/adb/magisk").exists() }.getOrDefault(false)
        val apatchMarker = runCatching { File("/data/adb/ap").exists() }.getOrDefault(false)

        val magiskVersionName = magiskInfo?.versionName
        val magiskVersionCode = if (magiskInfo != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            magiskInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            magiskInfo?.versionCode?.toLong() ?: 0L
        }

        val magiskDetected = magiskInfo != null || magiskMarker
        val rootStatus = when {
            ksuMarker -> RootStatus.KERNELSU_DETECTED
            magiskDetected -> RootStatus.MAGISK_DETECTED
            apatchMarker || existingSu.isNotEmpty() -> RootStatus.ROOT_BINARIES_DETECTED
            else -> RootStatus.NOT_ROOTED
        }

        val rootEvidence = when (rootStatus) {
            RootStatus.KERNELSU_DETECTED -> "KernelSU directory marker detected via read-only probe."
            RootStatus.MAGISK_DETECTED -> buildString {
                if (magiskInfo != null) {
                    append("Magisk package (${magiskVersionName ?: "installed"}) present. ")
                }
                if (magiskMarker) append("Magisk ADB marker present. ")
                if (existingSu.isNotEmpty()) append("su binary at ${existingSu.first()}.")
            }.trim()
            RootStatus.ROOT_BINARIES_DETECTED ->
                "su binary detected at ${existingSu.joinToString(", ").ifBlank { "/data/adb/ap" }} (read-only; su not invoked)."
            else -> "No su binaries, Magisk package, or KernelSU markers detected."
        }

        val magiskCompatibilityNote = when {
            magiskInfo != null -> {
                val major = magiskVersionName?.substringBefore(".")?.toIntOrNull()
                if (major != null && major >= 24) {
                    "Magisk v$magiskVersionName meets the Magisk v24+ Zygisk/module baseline for Kali NetHunter Lite."
                } else {
                    "Magisk (${magiskVersionName ?: "unknown version"}) detected. Official NetHunter Lite recommends Magisk v24+ or newer."
                }
            }
            magiskMarker -> "Magisk marker detected (Manager may be hidden/repackaged under a randomized package name)."
            ksuMarker -> "KernelSU detected. Generic chroot tools can run, though official NetHunter Lite modules target Magisk."
            else -> "Magisk is not installed. Rootless Mode A remains available without modifying Android."
        }

        return RootedEnvironmentReport(
            rootStatus = rootStatus,
            rootEvidence = rootEvidence,
            magiskDetected = magiskDetected,
            magiskVersionName = magiskVersionName,
            magiskVersionCode = magiskVersionCode,
            magiskCompatibilityNote = magiskCompatibilityNote,
            selinuxState = readSelinuxStateReadOnly(),
            buildTags = Build.TAGS.orEmpty().ifBlank { "unknown" },
            suPathsFound = existingSu,
            netHunterAppInstalled = netHunterInstalled
        )
    }

    internal fun readSelinuxStateReadOnly(): SelinuxReadOnlyState {
        val raw = runCatching {
            val file = File("/sys/fs/selinux/enforce")
            if (file.canRead()) file.readText().trim() else null
        }.getOrNull()
        return when (raw) {
            "1" -> SelinuxReadOnlyState.ENFORCING
            "0" -> SelinuxReadOnlyState.PERMISSIVE
            else -> SelinuxReadOnlyState.RESTRICTED_UNREADABLE
        }
    }

    private fun getPackageInfoCompat(pm: PackageManager, packageName: String): PackageInfo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
        }.getOrNull()
    }
}

/**
 * Evaluates rooted compatibility, clearly separating generic root (NetHunter Lite)
 * from device-specific kernel features (monitor mode, packet injection, USB HID).
 */
class RootedCompatibilityEvaluator(
    private val catalog: KnownDevicesCatalog = KnownDevicesCatalog
) {
    fun evaluate(
        profile: DeviceProfile,
        rootedEnv: RootedEnvironmentReport
    ): RootedCompatibilityReport {
        val isRooted = rootedEnv.rootStatus != RootStatus.NOT_ROOTED &&
            rootedEnv.rootStatus != RootStatus.INDETERMINATE
        val exactMatch = catalog.findByExactCodename(profile.codename)
        val kernelLower = profile.kernelVersion.lowercase()
        val kernelSigDetected = "nethunter" in kernelLower || "kalifs" in kernelLower

        val netHunterLiteSupported = isRooted && profile.sdkInt >= 26 &&
            profile.cpuAbi.lowercase() in setOf("arm64-v8a", "armeabi-v7a")

        val netHunterLiteSummary = when {
            !isRooted ->
                "Device is not rooted. NetHunter Lite requires an existing Magisk/KernelSU root setup. Use Mode A (Rootless Kali) instead."
            netHunterLiteSupported ->
                "Root detected (${rootedEnv.rootStatus.name}). Official Kali NetHunter Lite (Magisk module + Kali ARM64/ARMhf chroot) is compatible for userspace pentesting tools, SSH, and KeX."
            else ->
                "Root detected, but CPU ABI (${profile.cpuAbi}) or SDK (${profile.sdkInt}) does not match standard NetHunter Lite chroot targets."
        }

        val netHunterLiteSteps = listOf(
            "1. Confirm Magisk v24+ is functioning (Zygisk/modules active) without modifying partitions from TAWFIQ.",
            "2. Download the official Kali NetHunter Lite Magisk module & NetHunter Store app from ${OfficialSources.KALI_NETHUNTER_IMAGES}.",
            "3. Verify the SHA-256 checksum of the Kali chroot archive before importing.",
            "4. Install the module inside Magisk Manager and manage the Kali chroot inside the official NetHunter app."
        )

        val deviceKernelSupported = isRooted && exactMatch != null && exactMatch.netHunterKernelSupported
        val deviceKernelSummary = when {
            profile.codename.isBlank() || profile.codename.equals("unknown", ignoreCase = true) ->
                "Device codename is unavailable; cannot check device-specific NetHunter kernel support."
            !isRooted ->
                "Cannot use device-specific NetHunter kernel features without root; furthermore, ${if (exactMatch?.netHunterKernelSupported == true) "codename '${exactMatch.codename}' has an official NetHunter kernel if rooted manually by the user" else "no official NetHunter kernel is documented for '${profile.codename}'"}."
            deviceKernelSupported ->
                "Exact codename '${exactMatch!!.codename}' (${exactMatch.marketingName}) has a documented Kali NetHunter kernel (${exactMatch.netHunterKernelNote})." +
                    if (kernelSigDetected) " Running kernel string already shows a NetHunter signature." else " Currently running stock/non-NetHunter kernel (${profile.kernelVersion}); hardware injection/HID remain unavailable until user manually flashes a verified build-matched NetHunter kernel."
            else ->
                "No official device-specific NetHunter kernel is documented for exact codename '${profile.codename}'. Generic root alone does NOT provide internal Wi-Fi monitor mode or USB HID gadget support."
        }

        val overallTier = when {
            profile.codename.isBlank() || profile.codename.equals("unknown", ignoreCase = true) ->
                CompatibilityTier.INSUFFICIENT_INFORMATION
            !isRooted -> CompatibilityTier.UNSUPPORTED
            deviceKernelSupported -> CompatibilityTier.FULLY_SUPPORTED
            netHunterLiteSupported -> CompatibilityTier.PARTIALLY_SUPPORTED
            else -> CompatibilityTier.UNSUPPORTED
        }

        val wirelessGuidance = listOf(
            WirelessAdapterGuidance(
                chipsetFamily = "Qualcomm Atheros AR9271",
                driverModule = "ath9k_htc",
                capabilities = "2.4 GHz monitor mode + packet injection",
                kernelNote = "Requires kernel compiled with CONFIG_ATH9K_HTC and firmware_class; typically absent on stock kernels without NetHunter kernel."
            ),
            WirelessAdapterGuidance(
                chipsetFamily = "Ralink RT3070 / RT5370",
                driverModule = "rt2800usb",
                capabilities = "2.4 GHz monitor mode + packet injection",
                kernelNote = "Requires CONFIG_RT2800USB in the host kernel plus a powered USB OTG adapter."
            ),
            WirelessAdapterGuidance(
                chipsetFamily = "Realtek RTL8812AU / RTL8814AU",
                driverModule = "88XXau (out-of-tree NetHunter driver)",
                capabilities = "Dual-band 2.4/5 GHz monitor mode + injection",
                kernelNote = "Requires a custom NetHunter kernel containing the patched 88XXau driver; does not work on stock unpatched Android kernels."
            )
        )

        val warnings = listOf(
            "Root access alone does NOT guarantee NetHunter hardware capabilities (Wi-Fi monitor mode, packet injection, BadUSB/HID, or SDR).",
            "TAWFIQ never installs root exploits, never executes `su`, never unlocks bootloaders, never flashes kernels, and never modifies boot, recovery, or SELinux.",
            "Never flash a NetHunter kernel built for a similar marketing model name or different Android version—doing so can brick your device."
        )

        return RootedCompatibilityReport(
            environment = rootedEnv,
            overallTier = overallTier,
            netHunterLiteSupported = netHunterLiteSupported,
            netHunterLiteSummary = netHunterLiteSummary,
            netHunterLiteSteps = netHunterLiteSteps,
            deviceKernelSupported = deviceKernelSupported,
            deviceKernelSummary = deviceKernelSummary,
            matchedDeviceEntry = exactMatch,
            kernelSignatureDetected = kernelSigDetected,
            wirelessGuidance = wirelessGuidance,
            explicitSafetyWarnings = warnings
        )
    }
}
