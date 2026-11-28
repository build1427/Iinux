package com.tawfiq.compatibility

import com.tawfiq.core.OfficialSources
import com.tawfiq.device.BootloaderStatus
import com.tawfiq.device.DeviceProfile
import com.tawfiq.device.RootStatus

enum class CompatibilityTier(val label: String) {
    FULLY_SUPPORTED("A. FULLY SUPPORTED"),
    PARTIALLY_SUPPORTED("B. PARTIALLY SUPPORTED"),
    EXPERIMENTAL("C. EXPERIMENTAL"),
    UNSUPPORTED("D. UNSUPPORTED"),
    INSUFFICIENT_INFORMATION("E. INSUFFICIENT INFORMATION")
}

data class VerifiedDevicePort(
    val codename: String,
    val manufacturer: String,
    val marketingName: String,
    val chipset: String,
    val netHunterKernelSupported: Boolean,
    val netHunterKernelNote: String,
    val nativeLinuxOsName: String?,
    val nativeLinuxTier: CompatibilityTier,
    val bootRequirements: List<String>,
    val officialDownloadUrl: String,
    val kernelRepoUrl: String,
    val expectedImageChecksumNote: String
)

data class ModeCompatibilityReport(
    val tier: CompatibilityTier,
    val summary: String,
    val evidence: List<String>,
    val limitations: List<String>,
    val recommendedAlternative: String?,
    val matchedDeviceEntry: VerifiedDevicePort? = null
)

data class FullCompatibilityAssessment(
    val deviceCodename: String,
    val rootlessKali: ModeCompatibilityReport,
    val rootedNetHunter: ModeCompatibilityReport,
    val nativeLinuxOs: ModeCompatibilityReport
)

/**
 * Curated, conservative registry of verified device-specific ports from official
 * Kali NetHunter, postmarketOS, and Ubuntu Touch documentation.
 * Exact codename matching is strictly enforced; model-family names are never
 * treated as proof of compatibility.
 */
object KnownDevicesCatalog {
    val entries: List<VerifiedDevicePort> = listOf(
        VerifiedDevicePort(
            codename = "guacamole",
            manufacturer = "OnePlus",
            marketingName = "OnePlus 7 Pro",
            chipset = "Qualcomm Snapdragon 855 (SM8150)",
            netHunterKernelSupported = true,
            netHunterKernelNote = "Official Kali NetHunter kernel image maintained for OxygenOS / LineageOS builds with external Wi-Fi adapter & HID patches.",
            nativeLinuxOsName = "postmarketOS (Testing) / Kali NetHunter Full",
            nativeLinuxTier = CompatibilityTier.EXPERIMENTAL,
            bootRequirements = listOf(
                "Unlocked bootloader (OEM unlock + fastboot oem unlock)",
                "Matching Android vendor & vbmeta firmware partition",
                "Exact build-matched boot/recovery image and TWRP",
                "Full persist, EFS, and userdata backup before flashing"
            ),
            officialDownloadUrl = OfficialSources.KALI_NETHUNTER_IMAGES,
            kernelRepoUrl = OfficialSources.KALI_NETHUNTER_KERNELS_GITLAB,
            expectedImageChecksumNote = "Verify SHA-256 published alongside the exact build on kali.org/get-kali."
        ),
        VerifiedDevicePort(
            codename = "enchilada",
            manufacturer = "OnePlus",
            marketingName = "OnePlus 6",
            chipset = "Qualcomm Snapdragon 845 (SDM845)",
            netHunterKernelSupported = true,
            netHunterKernelNote = "Verified Kali NetHunter kernel and mainline Linux SDM845 support.",
            nativeLinuxOsName = "postmarketOS (Mainline Linux)",
            nativeLinuxTier = CompatibilityTier.PARTIALLY_SUPPORTED,
            bootRequirements = listOf(
                "Unlocked bootloader via fastboot",
                "Stock Android 9/10 vendor firmware baseline",
                "lk2nd / mainline boot image flashed to active slot",
                "Backup of modemst1, modemst2, and persist partitions"
            ),
            officialDownloadUrl = OfficialSources.POSTMARKETOS_DEVICES,
            kernelRepoUrl = OfficialSources.KALI_NETHUNTER_KERNELS_GITLAB,
            expectedImageChecksumNote = "Verify release SHA-256 from official postmarketOS or Kali release manifests."
        ),
        VerifiedDevicePort(
            codename = "fajita",
            manufacturer = "OnePlus",
            marketingName = "OnePlus 6T",
            chipset = "Qualcomm Snapdragon 845 (SDM845)",
            netHunterKernelSupported = true,
            netHunterKernelNote = "Official Kali NetHunter kernel build documented for OnePlus 6T.",
            nativeLinuxOsName = "postmarketOS (Mainline SDM845)",
            nativeLinuxTier = CompatibilityTier.PARTIALLY_SUPPORTED,
            bootRequirements = listOf(
                "Unlocked bootloader (note T-Mobile carrier variants differ)",
                "Verified slot A/B firmware parity",
                "Full backup before altering boot_a / boot_b"
            ),
            officialDownloadUrl = OfficialSources.POSTMARKETOS_DEVICES,
            kernelRepoUrl = OfficialSources.KALI_NETHUNTER_KERNELS_GITLAB,
            expectedImageChecksumNote = "Confirm exact variant checksum on kali.org / postmarketOS."
        ),
        VerifiedDevicePort(
            codename = "beryllium",
            manufacturer = "Xiaomi",
            marketingName = "POCO F1",
            chipset = "Qualcomm Snapdragon 845 (SDM845)",
            netHunterKernelSupported = true,
            netHunterKernelNote = "Supported Kali NetHunter kernel target and mainline SDM845 community port.",
            nativeLinuxOsName = "postmarketOS / Ubuntu Touch",
            nativeLinuxTier = CompatibilityTier.PARTIALLY_SUPPORTED,
            bootRequirements = listOf(
                "Mi Unlock bootloader approval (wipes userdata)",
                "Specific panel driver check (Tianma vs EBBG display)",
                "Verified vbmeta --disable-verity only per official port instructions"
            ),
            officialDownloadUrl = OfficialSources.POSTMARKETOS_DEVICES,
            kernelRepoUrl = OfficialSources.KALI_NETHUNTER_KERNELS_GITLAB,
            expectedImageChecksumNote = "Verify official SHA-256 and display panel compatibility before flashing."
        ),
        VerifiedDevicePort(
            codename = "sargo",
            manufacturer = "Google",
            marketingName = "Pixel 3a",
            chipset = "Qualcomm Snapdragon 670",
            netHunterKernelSupported = false,
            netHunterKernelNote = "No official NetHunter hardware kernel; supports NetHunter Lite on Magisk.",
            nativeLinuxOsName = "Ubuntu Touch / postmarketOS (Downstream/Mainline)",
            nativeLinuxTier = CompatibilityTier.PARTIALLY_SUPPORTED,
            bootRequirements = listOf(
                "Unlocked bootloader via fastboot flashing unlock",
                "Required stock Android 9/12 factory vendor image per Ubuntu Touch installer",
                "Full user data backup prior to unlock"
            ),
            officialDownloadUrl = OfficialSources.UBUNTU_TOUCH_DEVICES,
            kernelRepoUrl = OfficialSources.POSTMARKETOS_DEVICES,
            expectedImageChecksumNote = "Use official UBports or postmarketOS pmbootstrap signed images."
        ),
        VerifiedDevicePort(
            codename = "panther",
            manufacturer = "Google",
            marketingName = "Pixel 7",
            chipset = "Google Tensor G2",
            netHunterKernelSupported = false,
            netHunterKernelNote = "No prebuilt official Kali NetHunter kernel for Tensor G2; NetHunter Rootless or NetHunter Lite (Magisk) applies.",
            nativeLinuxOsName = null,
            nativeLinuxTier = CompatibilityTier.UNSUPPORTED,
            bootRequirements = listOf(
                "No verified native desktop Linux OS replacement port exists for Tensor G2."
            ),
            officialDownloadUrl = OfficialSources.KALI_NETHUNTER_ROOTLESS_DOCS,
            kernelRepoUrl = OfficialSources.KALI_NETHUNTER_KERNELS_GITLAB,
            expectedImageChecksumNote = "Use official NetHunter Rootless script checksums from kali.org."
        )
    )

    fun findByExactCodename(codename: String): VerifiedDevicePort? {
        val normalized = codename.trim().lowercase()
        if (normalized.isBlank() || normalized == "unknown") return null
        return entries.firstOrNull { it.codename.lowercase() == normalized }
    }
}

class CompatibilityEngine(
    private val catalog: KnownDevicesCatalog = KnownDevicesCatalog
) {

    fun assess(profile: DeviceProfile): FullCompatibilityAssessment {
        return FullCompatibilityAssessment(
            deviceCodename = profile.codename,
            rootlessKali = assessRootless(profile),
            rootedNetHunter = assessRootedNetHunter(profile),
            nativeLinuxOs = assessNativeLinuxOs(profile)
        )
    }

    fun assessRootless(profile: DeviceProfile): ModeCompatibilityReport {
        val evidence = mutableListOf<String>()
        val limitations = mutableListOf(
            "Runs inside Termux PRoot userspace without kernel privileges.",
            "No raw monitor mode / packet injection on internal Wi-Fi chipsets.",
            "Android 12+ Phantom Process Killer may terminate background XFCE sessions unless configured via ADB."
        )

        val supportedAbis = setOf("arm64-v8a", "armeabi-v7a", "x86_64")
        val primaryAbi = profile.cpuAbi.lowercase()

        if (profile.sdkInt < 26) {
            return ModeCompatibilityReport(
                tier = CompatibilityTier.UNSUPPORTED,
                summary = "Android ${profile.androidRelease} (API ${profile.sdkInt}) is below TAWFIQ's Android 8.0 (API 26) minimum.",
                evidence = listOf("Reported SDK API level: ${profile.sdkInt}"),
                limitations = limitations,
                recommendedAlternative = "Upgrade host device or use an Android 8.0+ / modern Termux build."
            )
        }

        if (primaryAbi.isBlank() || primaryAbi !in supportedAbis) {
            return ModeCompatibilityReport(
                tier = if (primaryAbi.isBlank()) CompatibilityTier.INSUFFICIENT_INFORMATION else CompatibilityTier.UNSUPPORTED,
                summary = if (primaryAbi.isBlank()) {
                    "CPU ABI could not be read from device build metadata."
                } else {
                    "CPU architecture '$primaryAbi' is not supported by official Kali NetHunter Rootless archives."
                },
                evidence = listOf("Reported primary ABI: ${profile.cpuAbi.ifBlank { "Unavailable" }}"),
                limitations = limitations,
                recommendedAlternative = "Use an ARM64 (arm64-v8a) or ARMv7 device for official Kali NetHunter Rootless."
            )
        }

        evidence += "CPU ABI $primaryAbi is supported by Kali NetHunter Rootless."
        evidence += "Android ${profile.androidRelease} (API ${profile.sdkInt}) meets API 26+ baseline."
        evidence += if (profile.isTermuxInstalled) {
            "Termux (com.termux) is installed on this device."
        } else {
            "Termux is not yet installed; guided F-Droid/GitHub installation is required."
        }
        evidence += "Free internal storage: ${profile.freeStorageMb} MB."

        if (profile.freeStorageMb < 2500L) {
            return ModeCompatibilityReport(
                tier = CompatibilityTier.PARTIALLY_SUPPORTED,
                summary = "Hardware supports Rootless Kali, but free storage (${profile.freeStorageMb} MB) is below the 2,500 MB minimum.",
                evidence = evidence,
                limitations = limitations + "Insufficient free storage for even the NetHunter Rootless nano rootfs.",
                recommendedAlternative = "Free at least 3 GB for minimal rootfs or 8+ GB for full XFCE + tools."
            )
        }

        val tier = if (profile.freeStorageMb >= 6144L && primaryAbi == "arm64-v8a") {
            CompatibilityTier.FULLY_SUPPORTED
        } else {
            CompatibilityTier.PARTIALLY_SUPPORTED
        }

        val summary = if (tier == CompatibilityTier.FULLY_SUPPORTED) {
            "Device is fully compatible with Kali NetHunter Rootless (ARM64) via Termux and KeX."
        } else {
            "Rootless Kali can run, with reduced storage headroom or 32-bit ABI package limits."
        }

        return ModeCompatibilityReport(
            tier = tier,
            summary = summary,
            evidence = evidence,
            limitations = limitations,
            recommendedAlternative = null
        )
    }

    fun assessRootedNetHunter(profile: DeviceProfile): ModeCompatibilityReport {
        val exactMatch = catalog.findByExactCodename(profile.codename)
        val isRooted = profile.rootStatus != RootStatus.NOT_ROOTED && profile.rootStatus != RootStatus.INDETERMINATE

        val evidence = mutableListOf(
            "Read-only root check: ${profile.rootStatus.name} (${profile.rootEvidence})",
            "Exact device codename: ${profile.codename}",
            "Kernel string: ${profile.kernelVersion}"
        )
        val limitations = mutableListOf(
            "Root access alone does NOT enable Wi-Fi monitor mode, packet injection, or USB HID attacks.",
            "Hardware wireless attacks require either a verified device-specific NetHunter kernel or a supported external OTG USB Wi-Fi adapter (e.g., ath9k_htc, rt2800usb, rtl8812au)."
        )

        if (profile.codename.isBlank() || profile.codename.equals("unknown", ignoreCase = true)) {
            return ModeCompatibilityReport(
                tier = CompatibilityTier.INSUFFICIENT_INFORMATION,
                summary = "Device codename is unavailable; cannot verify NetHunter kernel compatibility.",
                evidence = evidence,
                limitations = limitations,
                recommendedAlternative = "Use Mode A (Rootless Kali) until exact device codename is verified."
            )
        }

        if (!isRooted) {
            return ModeCompatibilityReport(
                tier = CompatibilityTier.UNSUPPORTED,
                summary = "Device is not rooted. Mode B (Rooted NetHunter) requires an existing Magisk/KernelSU root environment.",
                evidence = evidence,
                limitations = limitations + "TAWFIQ never installs root exploits or unlocks bootloaders automatically.",
                recommendedAlternative = "Use Mode A (Rootless Kali Linux), which works cleanly without root.",
                matchedDeviceEntry = exactMatch
            )
        }

        return if (exactMatch != null && exactMatch.netHunterKernelSupported) {
            evidence += "Exact codename '${exactMatch.codename}' matches verified NetHunter kernel target (${exactMatch.marketingName})."
            ModeCompatibilityReport(
                tier = CompatibilityTier.FULLY_SUPPORTED,
                summary = "Rooted environment detected and exact codename '${exactMatch.codename}' has an officially documented NetHunter kernel.",
                evidence = evidence,
                limitations = limitations + exactMatch.netHunterKernelNote,
                recommendedAlternative = null,
                matchedDeviceEntry = exactMatch
            )
        } else {
            evidence += "No verified device-specific NetHunter kernel found for codename '${profile.codename}'."
            ModeCompatibilityReport(
                tier = CompatibilityTier.PARTIALLY_SUPPORTED,
                summary = "Device is rooted (compatible with generic NetHunter Lite chroot), but no prebuilt device-specific NetHunter kernel is documented.",
                evidence = evidence,
                limitations = limitations + "Do not flash kernels intended for other device codenames or model families.",
                recommendedAlternative = "Use Official Kali NetHunter Lite (Magisk module + Kali chroot) or Mode A (Rootless).",
                matchedDeviceEntry = exactMatch
            )
        }
    }

    fun assessNativeLinuxOs(profile: DeviceProfile): ModeCompatibilityReport {
        val exactMatch = catalog.findByExactCodename(profile.codename)
        val evidence = mutableListOf(
            "Manufacturer / Model / Codename: ${profile.manufacturer} ${profile.model} (${profile.codename})",
            "SoC / Hardware: ${profile.socInfo} / ${profile.hardwareBoard}",
            "CPU ABI: ${profile.cpuAbi}",
            "Bootloader inspection: ${profile.bootloaderStatus.name} (${profile.bootloaderEvidence})"
        )
        val baseLimitations = mutableListOf(
            "A generic Kali Linux root filesystem archive is NOT a bootable replacement for Android.",
            "Replacing Android requires a device-specific Linux kernel (mainline or vendor-adapted), device tree blobs (DTB), boot/initramfs image, and modem/GPU firmware compatibility.",
            "TAWFIQ blocks destructive flashing unless exact device identity, verified official image provenance, SHA-256 integrity, and explicit user confirmation are all satisfied."
        )

        if (profile.codename.isBlank() || profile.codename.equals("unknown", ignoreCase = true) ||
            profile.manufacturer.equals("Unknown", ignoreCase = true)
        ) {
            return ModeCompatibilityReport(
                tier = CompatibilityTier.INSUFFICIENT_INFORMATION,
                summary = "Insufficient device hardware identity to evaluate native Linux OS replacement.",
                evidence = evidence,
                limitations = baseLimitations,
                recommendedAlternative = "Verify exact codename via ADB (`getprop ro.product.device`) and use Rootless Kali (Mode A) in the meantime."
            )
        }

        if (exactMatch == null || exactMatch.nativeLinuxOsName == null) {
            return ModeCompatibilityReport(
                tier = CompatibilityTier.UNSUPPORTED,
                summary = "No verified native Linux OS replacement port is documented for exact codename '${profile.codename}'.",
                evidence = evidence + "Exact codename lookup in verified Kali/postmarketOS/Ubuntu Touch port catalog returned no native OS image.",
                limitations = baseLimitations,
                recommendedAlternative = "Keep Android as the host OS and run Kali NetHunter Rootless (Mode A) or NetHunter Lite (Mode B if rooted).",
                matchedDeviceEntry = exactMatch
            )
        }

        val unlocked = profile.bootloaderStatus == BootloaderStatus.UNLOCKED
        val finalTier = when {
            !unlocked && exactMatch.nativeLinuxTier == CompatibilityTier.PARTIALLY_SUPPORTED ->
                CompatibilityTier.EXPERIMENTAL
            else -> exactMatch.nativeLinuxTier
        }

        evidence += "Exact codename '${exactMatch.codename}' has a documented port: ${exactMatch.nativeLinuxOsName}."
        if (!unlocked) {
            evidence += "Bootloader is not confirmed unlocked; native OS flashing is blocked until OEM unlocking is completed manually by the user."
        }

        return ModeCompatibilityReport(
            tier = finalTier,
            summary = "Verified experimental/partial native Linux port (${exactMatch.nativeLinuxOsName}) exists for '${exactMatch.codename}'. No universal native Kali Android-replacement image exists.",
            evidence = evidence,
            limitations = baseLimitations + "Even on ported devices, camera, VoLTE, modem, or GPU hardware acceleration may be incomplete.",
            recommendedAlternative = "For full Kali pentesting tooling without losing phone hardware support, use NetHunter on Android or pair with ${exactMatch.nativeLinuxOsName}.",
            matchedDeviceEntry = exactMatch
        )
    }
}
