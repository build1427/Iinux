package com.tawfiq.nativeos

import com.tawfiq.compatibility.CompatibilityTier
import com.tawfiq.core.OfficialSources
import com.tawfiq.device.BootloaderStatus
import com.tawfiq.device.DeviceProfile

enum class KernelSupportStatus(val label: String) {
    MAINLINE_LINUX("Mainline Linux Kernel Port"),
    DOWNSTREAM_KERNEL_PORT("Downstream / Vendor-Adapted Linux Kernel"),
    NO_BOOTABLE_LINUX_KERNEL("No Bootable Native Linux Kernel Verified")
}

enum class SubsystemSupportStatus(val label: String) {
    WORKING("Working"),
    PARTIAL("Partial / Caveats"),
    BROKEN("Unsupported / Broken"),
    UNVERIFIED("Unverified")
}

data class HardwareSubsystemReport(
    val subsystem: String,
    val status: SubsystemSupportStatus,
    val driverNotes: String
)

data class DeviceTreeAndFirmwareSpec(
    val dtbRequirement: String,
    val bootloaderChain: String,
    val partitionLayoutNote: String,
    val vendorBlobsNote: String
)

data class RecoveryAndRollbackPlan(
    val mandatoryBackupPartitions: List<String>,
    val stockFactoryRestoreSource: String,
    val recoverySteps: List<String>,
    val emergencyUnbrickNote: String
)

data class VerifiedNativePortDossier(
    val codename: String,
    val manufacturer: String,
    val marketingName: String,
    val chipset: String,
    val portName: String,
    val compatibilityTier: CompatibilityTier,
    val kernelStatus: KernelSupportStatus,
    val kernelSummary: String,
    val bootloaderPrerequisites: List<String>,
    val deviceTreeAndVendor: DeviceTreeAndFirmwareSpec,
    val hardwareMatrix: List<HardwareSubsystemReport>,
    val recoveryPlan: RecoveryAndRollbackPlan,
    val officialSources: List<Pair<String, String>>
)

enum class SmartphoneFeatureStatus(val label: String) {
    FULLY_SUPPORTED_TESTED("Fully supported and tested"),
    PARTIALLY_SUPPORTED("Partially supported"),
    EXPERIMENTAL("Experimental"),
    UNSUPPORTED("Unsupported"),
    NOT_YET_VERIFIED("Not yet verified")
}

data class SmartphoneFeatureAssessment(
    val id: String,
    val feature: String,
    val isEssentialPriority: Boolean,
    val status: SmartphoneFeatureStatus,
    val linuxStack: String,
    val driverNotes: String
)

data class NativeOsResearchReport(
    val exactCodename: String,
    val deviceDisplayName: String,
    val isVerifiedNativePort: Boolean,
    val kaliBootableClaimAllowed: Boolean,
    val compatibilityTier: CompatibilityTier,
    val portName: String?,
    val kernelStatus: KernelSupportStatus,
    val kernelSummary: String,
    val bootloaderAnalysis: String,
    val bootloaderPrerequisites: List<String>,
    val deviceTreeAndVendor: DeviceTreeAndFirmwareSpec,
    val hardwareMatrix: List<HardwareSubsystemReport>,
    val recoveryPlan: RecoveryAndRollbackPlan,
    val officialSources: List<Pair<String, String>>,
    val safetyBoundaries: List<String>,
    val smartphoneMatrix: List<SmartphoneFeatureAssessment> = emptyList(),
    val androidDriverWarning: String = "Android vendor HALs (RIL, Camera2, Gralloc, Biometrics) are NOT compatible with standard Linux kernels."
)

/**
 * Mode C research engine for evaluating genuine Android OS replacement ports.
 * Enforces strict exact-codename matching, documents kernel/DTB/vendor driver parity,
 * details rollback/recovery plans, and never claims generic Kali images are bootable.
 */
class NativeLinuxResearchEngine {

    private val verifiedDossiers: List<VerifiedNativePortDossier> = listOf(
        VerifiedNativePortDossier(
            codename = "enchilada",
            manufacturer = "OnePlus",
            marketingName = "OnePlus 6",
            chipset = "Qualcomm Snapdragon 845 (SDM845)",
            portName = "postmarketOS (Mainline SDM845 Linux)",
            compatibilityTier = CompatibilityTier.PARTIALLY_SUPPORTED,
            kernelStatus = KernelSupportStatus.MAINLINE_LINUX,
            kernelSummary = "Community-maintained mainline Linux kernel (linux-postmarketos-qcom-sdm845) boots via lk2nd/boot image without Android vendor HAL.",
            bootloaderPrerequisites = listOf(
                "OEM Unlocking enabled in Android Developer Options.",
                "Bootloader unlocked via `fastboot oem unlock` (erases all userdata).",
                "Verified slot A/B awareness before touching active boot partition."
            ),
            deviceTreeAndVendor = DeviceTreeAndFirmwareSpec(
                dtbRequirement = "qcom/sdm845-oneplus-enchilada.dtb appended/packaged into boot image",
                bootloaderChain = "Qualcomm ABL -> fastboot / lk2nd secondary bootloader -> Mainline Linux kernel",
                partitionLayoutNote = "Dual A/B slots (boot_a/boot_b, dtbo_a/dtbo_b, vbmeta_a/vbmeta_b, vendor_a/vendor_b).",
                vendorBlobsNote = "Requires stock OxygenOS Android 9/10 QDSP6 DSP, Adreno 630 GPU zap/shader firmware, Venus video, and Wi-Fi WCN3990 blobs extracted from modem/vendor."
            ),
            hardwareMatrix = listOf(
                HardwareSubsystemReport("Display & GPU (Adreno 630)", SubsystemSupportStatus.WORKING, "Mainline DRM/MSM Freedreno open-source driver with 3D acceleration."),
                HardwareSubsystemReport("Wi-Fi & Bluetooth (WCN3990)", SubsystemSupportStatus.WORKING, "ath10k_snoc mainline driver; requires extracted board-2.bin / QDSP6 firmware."),
                HardwareSubsystemReport("Cellular Modem / Calls / SMS", SubsystemSupportStatus.PARTIAL, "QMI ModemManager support works for LTE data and SMS; VoLTE requires carrier-specific IMS workarounds."),
                HardwareSubsystemReport("USB-C & OTG", SubsystemSupportStatus.WORKING, "dwc3 gadget/host modes operational."),
                HardwareSubsystemReport("Audio & Sensors", SubsystemSupportStatus.PARTIAL, "Speaker/earpiece audio works via UCM profiles; call routing can vary by kernel release."),
                HardwareSubsystemReport("Camera / ISP", SubsystemSupportStatus.BROKEN, "Qualcomm Spectra ISP camera pipeline remains incomplete on mainline Linux.")
            ),
            recoveryPlan = RecoveryAndRollbackPlan(
                mandatoryBackupPartitions = listOf("persist", "modemst1", "modemst2", "efs", "boot_a", "boot_b", "vbmeta"),
                stockFactoryRestoreSource = "Official OnePlus OxygenOS fastboot/MSM rollback package",
                recoverySteps = listOf(
                    "Keep a full `fastboot` and EDL/MSM restore image verified on a separate host PC before unlocking.",
                    "Reflash stock `boot_a`/`boot_b`, `dtbo`, and `vbmeta` images to restore Android boot.",
                    "Never wipe or overwrite `persist` or `modemst1/2` (contains IMEI and Wi-Fi/sensor calibration)."
                ),
                emergencyUnbrickNote = "Qualcomm EDL (9008) MSMDownloadTool recovery exists for SDM845 OnePlus 6 if ABL remains intact."
            ),
            officialSources = listOf(
                "postmarketOS OnePlus 6 Wiki" to OfficialSources.POSTMARKETOS_DEVICES,
                "Kali NetHunter Kernel Sources" to OfficialSources.KALI_NETHUNTER_KERNELS_GITLAB
            )
        ),
        VerifiedNativePortDossier(
            codename = "fajita",
            manufacturer = "OnePlus",
            marketingName = "OnePlus 6T",
            chipset = "Qualcomm Snapdragon 845 (SDM845)",
            portName = "postmarketOS (Mainline SDM845 Linux)",
            compatibilityTier = CompatibilityTier.PARTIALLY_SUPPORTED,
            kernelStatus = KernelSupportStatus.MAINLINE_LINUX,
            kernelSummary = "Mainline SDM845 kernel support maintained in postmarketOS alongside official Kali NetHunter downstream kernels.",
            bootloaderPrerequisites = listOf(
                "Unlocked bootloader (`fastboot oem unlock`); T-Mobile carrier variants require carrier unlock token first.",
                "Stock OxygenOS firmware parity across A/B slots."
            ),
            deviceTreeAndVendor = DeviceTreeAndFirmwareSpec(
                dtbRequirement = "qcom/sdm845-oneplus-fajita.dtb",
                bootloaderChain = "Qualcomm ABL -> lk2nd / fastboot boot image",
                partitionLayoutNote = "A/B seamless slots; optical in-display fingerprint sensor requires vendor-specific handling.",
                vendorBlobsNote = "Requires SDM845 modem, Adreno 630, and WCN3990 firmware files from stock firmware."
            ),
            hardwareMatrix = listOf(
                HardwareSubsystemReport("Display & GPU (Adreno 630)", SubsystemSupportStatus.WORKING, "Freedreno MSM DRM/KMS active; optical fingerprint unsupported on mainline."),
                HardwareSubsystemReport("Wi-Fi & Bluetooth", SubsystemSupportStatus.WORKING, "ath10k_snoc driver with stock firmware blobs."),
                HardwareSubsystemReport("Cellular Modem / Data", SubsystemSupportStatus.PARTIAL, "ModemManager LTE works; VoLTE unreliable."),
                HardwareSubsystemReport("USB-C & Charging", SubsystemSupportStatus.WORKING, "Standard USB-C host/device and charging supported."),
                HardwareSubsystemReport("Camera / ISP", SubsystemSupportStatus.BROKEN, "Proprietary Spectra ISP lacks mainline driver support.")
            ),
            recoveryPlan = RecoveryAndRollbackPlan(
                mandatoryBackupPartitions = listOf("persist", "modemst1", "modemst2", "boot_a", "boot_b", "dtbo"),
                stockFactoryRestoreSource = "Official OnePlus 6T OxygenOS fastboot / MSM restore package",
                recoverySteps = listOf(
                    "Confirm carrier variant (Global vs T-Mobile) before downloading stock recovery files.",
                    "Reflash stock boot, dtbo, and system images via fastbootd/bootloader to revert to Android."
                ),
                emergencyUnbrickNote = "Supports Qualcomm EDL (9008) MSM restore tool if soft-bricked."
            ),
            officialSources = listOf(
                "postmarketOS Devices" to OfficialSources.POSTMARKETOS_DEVICES,
                "Kali NetHunter Kernel Sources" to OfficialSources.KALI_NETHUNTER_KERNELS_GITLAB
            )
        ),
        VerifiedNativePortDossier(
            codename = "beryllium",
            manufacturer = "Xiaomi",
            marketingName = "POCO F1",
            chipset = "Qualcomm Snapdragon 845 (SDM845)",
            portName = "postmarketOS (Mainline) / Ubuntu Touch (Halium)",
            compatibilityTier = CompatibilityTier.PARTIALLY_SUPPORTED,
            kernelStatus = KernelSupportStatus.MAINLINE_LINUX,
            kernelSummary = "Supported by both mainline SDM845 postmarketOS and Halium-based Ubuntu Touch; requires matching Tianma vs EBBG display panel variant.",
            bootloaderPrerequisites = listOf(
                "Xiaomi Mi Unlock authorization wait period completed (wipes userdata).",
                "Verified `vbmeta` state matching selected port (Mainline vs Halium)."
            ),
            deviceTreeAndVendor = DeviceTreeAndFirmwareSpec(
                dtbRequirement = "qcom/sdm845-xiaomi-beryllium-tianma.dtb OR qcom/sdm845-xiaomi-beryllium-ebbg.dtb",
                bootloaderChain = "Xiaomi ABL -> fastboot / lk2nd (postmarketOS) or Halium boot.img (Ubuntu Touch)",
                partitionLayoutNote = "A-only partition scheme (`boot`, `recovery`, `vendor`, `system`, `userdata`).",
                vendorBlobsNote = "postmarketOS uses extracted SDM845 firmware; Ubuntu Touch relies on stock MIUI vendor blobs via libhybris."
            ),
            hardwareMatrix = listOf(
                HardwareSubsystemReport("Display & GPU", SubsystemSupportStatus.WORKING, "Must select correct Tianma or EBBG panel DTB/overlay or screen stays blank."),
                HardwareSubsystemReport("Wi-Fi & Bluetooth", SubsystemSupportStatus.WORKING, "WCN3990 supported on both mainline and Halium."),
                HardwareSubsystemReport("Cellular / Modem", SubsystemSupportStatus.PARTIAL, "Data and calls functional on Ubuntu Touch; mainline VoLTE remains experimental."),
                HardwareSubsystemReport("Camera / IR Face", SubsystemSupportStatus.PARTIAL, "Working via Halium/Ubuntu Touch; broken on mainline Linux.")
            ),
            recoveryPlan = RecoveryAndRollbackPlan(
                mandatoryBackupPartitions = listOf("persist", "efs", "modemst1", "modemst2", "boot", "recovery", "vendor"),
                stockFactoryRestoreSource = "Official Xiaomi MIUI Fastboot ROM for `beryllium`",
                recoverySteps = listOf(
                    "Identify display panel (`tianma` vs `ebbg`) in `/proc/cmdline` before selecting a mainline DTB.",
                    "Keep official Xiaomi MiFlash fastboot ROM on host computer to restore stock MIUI partitions."
                ),
                emergencyUnbrickNote = "Unlocked bootloader retains fastboot recovery; avoid relocking bootloader on non-stock images."
            ),
            officialSources = listOf(
                "postmarketOS Devices" to OfficialSources.POSTMARKETOS_DEVICES,
                "Ubuntu Touch Devices" to OfficialSources.UBUNTU_TOUCH_DEVICES
            )
        ),
        VerifiedNativePortDossier(
            codename = "sargo",
            manufacturer = "Google",
            marketingName = "Pixel 3a",
            chipset = "Qualcomm Snapdragon 670 (SDM670)",
            portName = "Ubuntu Touch / postmarketOS",
            compatibilityTier = CompatibilityTier.PARTIALLY_SUPPORTED,
            kernelStatus = KernelSupportStatus.DOWNSTREAM_KERNEL_PORT,
            kernelSummary = "Well-documented Ubuntu Touch port built over Pixel 3a Android vendor/Halium kernel, plus testing-grade mainline SDM670 work in postmarketOS.",
            bootloaderPrerequisites = listOf(
                "Carrier-unlockable Pixel 3a (Verizon variants have permanently locked bootloaders and are incompatible).",
                "`fastboot flashing unlock` completed manually by user."
            ),
            deviceTreeAndVendor = DeviceTreeAndFirmwareSpec(
                dtbRequirement = "sdm670-sargo DTB / DTBO packaged per UBports installer or pmbootstrap target",
                bootloaderChain = "Google Pixel ABL -> fastboot flashing -> Ubuntu Touch / postmarketOS boot",
                partitionLayoutNote = "Dual A/B slots (`boot_a/boot_b`, `dtbo`, `vbmeta`, `vendor`).",
                vendorBlobsNote = "Ubuntu Touch requires exact Google Factory Android 9/12 vendor firmware baseline for libhybris hardware abstraction."
            ),
            hardwareMatrix = listOf(
                HardwareSubsystemReport("Display & GPU", SubsystemSupportStatus.WORKING, "Hardware rendering active via Halium/libhybris on Ubuntu Touch."),
                HardwareSubsystemReport("Wi-Fi & Bluetooth", SubsystemSupportStatus.WORKING, "Operational with stock vendor firmware."),
                HardwareSubsystemReport("Cellular / Audio", SubsystemSupportStatus.WORKING, "Voice, LTE data, and audio verified on Ubuntu Touch."),
                HardwareSubsystemReport("Camera", SubsystemSupportStatus.WORKING, "Basic camera works on Halium Ubuntu Touch; limited on mainline.")
            ),
            recoveryPlan = RecoveryAndRollbackPlan(
                mandatoryBackupPartitions = listOf("userdata (host backup)", "persist", "modem_a/b", "boot_a/b"),
                stockFactoryRestoreSource = "Official Google Factory Images for `sargo` (developers.google.com/android/images)",
                recoverySteps = listOf(
                    "Download exact `sargo` factory image ZIP from Google before flashing.",
                    "Run official `flash-all` script over fastboot to return to stock Android cleanly."
                ),
                emergencyUnbrickNote = "Never relock bootloader while running third-party OS images."
            ),
            officialSources = listOf(
                "Ubuntu Touch Pixel 3a" to OfficialSources.UBUNTU_TOUCH_DEVICES,
                "postmarketOS Devices" to OfficialSources.POSTMARKETOS_DEVICES
            )
        ),
        VerifiedNativePortDossier(
            codename = "guacamole",
            manufacturer = "OnePlus",
            marketingName = "OnePlus 7 Pro",
            chipset = "Qualcomm Snapdragon 855 (SM8150)",
            portName = "postmarketOS (Testing / Experimental) · Prefer Kali NetHunter on Android",
            compatibilityTier = CompatibilityTier.EXPERIMENTAL,
            kernelStatus = KernelSupportStatus.DOWNSTREAM_KERNEL_PORT,
            kernelSummary = "Experimental SM8150 Linux port exists in testing, while full Kali NetHunter downstream kernel is officially supported on OxygenOS/LineageOS.",
            bootloaderPrerequisites = listOf(
                "Unlocked bootloader (`fastboot oem unlock`); T-Mobile variants require conversion/unlock token.",
                "Exact build-matched `vbmeta` and slot A/B tracking."
            ),
            deviceTreeAndVendor = DeviceTreeAndFirmwareSpec(
                dtbRequirement = "qcom/sm8150-oneplus-guacamole.dtb (testing mainline) or NetHunter Android kernel boot image",
                bootloaderChain = "Qualcomm ABL -> fastboot / TWRP",
                partitionLayoutNote = "A/B dynamic/legacy system partitions depending on Android version baseline.",
                vendorBlobsNote = "SM8150 GPU/modem/pop-up camera motor drivers remain experimental outside Android vendor HAL."
            ),
            hardwareMatrix = listOf(
                HardwareSubsystemReport("Display (90Hz AMOLED)", SubsystemSupportStatus.PARTIAL, "Boots on experimental kernels; refresh/brightness curves still under development."),
                HardwareSubsystemReport("Wi-Fi & USB-C", SubsystemSupportStatus.PARTIAL, "NetHunter Android kernel supports OTG Wi-Fi adapters; standalone Linux drivers partial."),
                HardwareSubsystemReport("Pop-up Camera & Modem", SubsystemSupportStatus.BROKEN, "Mechanical pop-up camera and VoLTE lack mature standalone mainline Linux support.")
            ),
            recoveryPlan = RecoveryAndRollbackPlan(
                mandatoryBackupPartitions = listOf("persist", "efs", "modemst1", "modemst2", "boot_a", "boot_b", "vbmeta"),
                stockFactoryRestoreSource = "Official OnePlus 7 Pro OxygenOS fastboot / MSMDownloadTool",
                recoverySteps = listOf(
                    "Back up `persist.img` via TWRP before any OS experimentation (critical for pop-up camera & Widevine/sensors).",
                    "Use Kali NetHunter on Android (Mode B) instead of replacing Android if cellular/camera reliability is needed."
                ),
                emergencyUnbrickNote = "MSMDownloadTool over Qualcomm EDL 9008 recovers hard bootloops if persist partition is untouched."
            ),
            officialSources = listOf(
                "Kali NetHunter Images" to OfficialSources.KALI_NETHUNTER_IMAGES,
                "postmarketOS Devices" to OfficialSources.POSTMARKETOS_DEVICES
            )
        )
    )

    fun lookupCatalog(): List<VerifiedNativePortDossier> = verifiedDossiers

    fun findByExactCodename(codename: String): VerifiedNativePortDossier? {
        val clean = codename.trim().lowercase()
        if (clean.isBlank() || clean == "unknown") return null
        return verifiedDossiers.firstOrNull { it.codename.lowercase() == clean }
    }

    fun research(profile: DeviceProfile): NativeOsResearchReport {
        val codename = profile.codename.trim()
        val displayName = "${profile.manufacturer} ${profile.model}".trim()
        val exactDossier = findByExactCodename(codename)

        val safetyBoundaries = listOf(
            "A generic Kali Linux rootfs archive (`kalifs-*.tar.xz`) or GSI image is NOT a bootable Android replacement.",
            "Android vendor HAL drivers (RIL, Camera2, Gralloc, Biometrics) are NOT directly compatible with mainline Linux kernels.",
            "Prioritize calls, SMS, mobile data, camera, and battery reliability before advanced security tools.",
            "Do NOT replace Android until essential smartphone functionality is verified or documented limitations are explicitly accepted."
        )

        val bootloaderAnalysis = when (profile.bootloaderStatus) {
            BootloaderStatus.UNLOCKED ->
                "Read-only property inspection indicates an unlocked bootloader (${profile.bootloaderEvidence}). Manual fastboot recovery remains possible only with build-matched factory images."
            BootloaderStatus.LOCKED_OR_VERIFIED_BOOT ->
                "Bootloader is LOCKED / enforcing Verified Boot (${profile.bootloaderEvidence}). Replacing Android is physically blocked; OEM unlocking wipes all user data and may be restricted on carrier models."
            BootloaderStatus.UNKNOWN_RESTRICTED ->
                "Bootloader lock state is restricted by SELinux policy (${profile.bootloaderEvidence}). Verify manually in Developer Options or `fastboot getvar unlocked`."
        }

        if (codename.isBlank() || codename.equals("unknown", ignoreCase = true) ||
            profile.manufacturer.equals("Unknown", ignoreCase = true)
        ) {
            return NativeOsResearchReport(
                exactCodename = codename.ifBlank { "unknown" },
                deviceDisplayName = displayName.ifBlank { "Unknown Device" },
                isVerifiedNativePort = false,
                kaliBootableClaimAllowed = false,
                compatibilityTier = CompatibilityTier.INSUFFICIENT_INFORMATION,
                portName = null,
                kernelStatus = KernelSupportStatus.NO_BOOTABLE_LINUX_KERNEL,
                kernelSummary = "Exact hardware codename could not be verified. Cannot match kernel, DTB, or bootloader requirements.",
                bootloaderAnalysis = bootloaderAnalysis,
                bootloaderPrerequisites = listOf("Verify exact `ro.product.device` codename via USB ADB before researching ports."),
                deviceTreeAndVendor = DeviceTreeAndFirmwareSpec(
                    dtbRequirement = "Unknown — cannot determine Device Tree Blob without exact codename.",
                    bootloaderChain = "Unknown",
                    partitionLayoutNote = "Unknown",
                    vendorBlobsNote = "Cannot assess vendor driver availability without exact SoC & board codename."
                ),
                hardwareMatrix = listOf(
                    HardwareSubsystemReport("All Hardware Subsystems", SubsystemSupportStatus.UNVERIFIED, "Insufficient hardware identity.")
                ),
                recoveryPlan = RecoveryAndRollbackPlan(
                    mandatoryBackupPartitions = listOf("Full userdata backup", "Stock factory firmware package"),
                    stockFactoryRestoreSource = "Verify OEM support site using exact model + region SKU.",
                    recoverySteps = listOf("Do not download or flash any image until exact codename and bootloader unlock status are confirmed."),
                    emergencyUnbrickNote = "Flashing mismatched images can permanently corrupt primary bootloader / EFS partitions."
                ),
                officialSources = listOf(
                    "Kali NetHunter Rootless (Safe Alternative)" to OfficialSources.KALI_NETHUNTER_ROOTLESS_DOCS
                ),
                safetyBoundaries = safetyBoundaries,
                smartphoneMatrix = buildSmartphoneMatrix(codename = "unknown", verified = false)
            )
        }

        if (exactDossier == null) {
            return NativeOsResearchReport(
                exactCodename = codename,
                deviceDisplayName = displayName,
                isVerifiedNativePort = false,
                kaliBootableClaimAllowed = false,
                compatibilityTier = CompatibilityTier.UNSUPPORTED,
                portName = null,
                kernelStatus = KernelSupportStatus.NO_BOOTABLE_LINUX_KERNEL,
                kernelSummary = "No verified native Linux kernel, mainline DTB, or Halium port is documented for exact codename '$codename' (${profile.socInfo}). Similar marketing names never imply compatibility.",
                bootloaderAnalysis = bootloaderAnalysis,
                bootloaderPrerequisites = listOf(
                    "Do NOT unlock bootloader solely to flash unverified/generic Linux archives.",
                    "Even with an unlocked bootloader, '${profile.socInfo}' lacks a verified native Linux OS boot image for '$codename'."
                ),
                deviceTreeAndVendor = DeviceTreeAndFirmwareSpec(
                    dtbRequirement = "No verified mainline `.dtb` exists in documented ports for '$codename'.",
                    bootloaderChain = "Stock Android Verified Boot (${profile.bootloaderStatus.name})",
                    partitionLayoutNote = "Proprietary vendor/modem/dtbo layout tied to stock Android kernel.",
                    vendorBlobsNote = "GPU, cellular modem, and display drivers are locked to proprietary Android vendor HAL blobs."
                ),
                hardwareMatrix = listOf(
                    HardwareSubsystemReport("Native Linux Kernel / Boot", SubsystemSupportStatus.BROKEN, "No bootable native Linux kernel verified for '$codename'."),
                    HardwareSubsystemReport("Display / GPU / Modem", SubsystemSupportStatus.UNVERIFIED, "Requires reverse-engineered mainline drivers or device-specific Halium port."),
                    HardwareSubsystemReport("Kali Userspace (Mode A)", SubsystemSupportStatus.WORKING, "Use Termux + NetHunter Rootless inside Android to retain full hardware and avoid brick risk.")
                ),
                recoveryPlan = RecoveryAndRollbackPlan(
                    mandatoryBackupPartitions = listOf("Userdata backup before any system tweaks"),
                    stockFactoryRestoreSource = "Keep stock ${profile.manufacturer} factory firmware for '$codename' before any modification.",
                    recoverySteps = listOf(
                        "Keep Android as the host OS.",
                        "Run Kali Linux via Mode A (NetHunter Rootless in Termux) or Mode B (NetHunter Lite if already rooted)."
                    ),
                    emergencyUnbrickNote = "Never attempt to flash a Kali rootfs or another phone's boot.img onto '$codename'."
                ),
                officialSources = listOf(
                    "Kali NetHunter Rootless Docs" to OfficialSources.KALI_NETHUNTER_ROOTLESS_DOCS,
                    "postmarketOS Supported Devices Index" to OfficialSources.POSTMARKETOS_DEVICES
                ),
                safetyBoundaries = safetyBoundaries,
                smartphoneMatrix = buildSmartphoneMatrix(codename = codename, verified = false)
            )
        }

        val effectiveTier = if (
            profile.bootloaderStatus != BootloaderStatus.UNLOCKED &&
            exactDossier.compatibilityTier == CompatibilityTier.PARTIALLY_SUPPORTED
        ) {
            CompatibilityTier.EXPERIMENTAL
        } else {
            exactDossier.compatibilityTier
        }

        return NativeOsResearchReport(
            exactCodename = exactDossier.codename,
            deviceDisplayName = "${exactDossier.manufacturer} ${exactDossier.marketingName} (${exactDossier.codename})",
            isVerifiedNativePort = true,
            kaliBootableClaimAllowed = false,
            compatibilityTier = effectiveTier,
            portName = exactDossier.portName,
            kernelStatus = exactDossier.kernelStatus,
            kernelSummary = exactDossier.kernelSummary,
            bootloaderAnalysis = bootloaderAnalysis,
            bootloaderPrerequisites = exactDossier.bootloaderPrerequisites,
            deviceTreeAndVendor = exactDossier.deviceTreeAndVendor,
            hardwareMatrix = exactDossier.hardwareMatrix,
            recoveryPlan = exactDossier.recoveryPlan,
            officialSources = exactDossier.officialSources,
            safetyBoundaries = safetyBoundaries,
            smartphoneMatrix = buildSmartphoneMatrix(codename = exactDossier.codename, verified = true)
        )
    }

    private fun buildSmartphoneMatrix(codename: String, verified: Boolean): List<SmartphoneFeatureAssessment> {
        if (!verified) {
            val status = if (codename == "unknown") SmartphoneFeatureStatus.NOT_YET_VERIFIED else SmartphoneFeatureStatus.UNSUPPORTED
            return listOf(
                SmartphoneFeatureAssessment("voice_calls", "Voice calls and cellular telephony", true, status, "ModemManager / QMI", "No verified Linux modem driver for '$codename'; Android RIL incompatible."),
                SmartphoneFeatureAssessment("sim_mgmt", "SIM card detection and management", true, status, "libqmi UIM", "No verified QMI/QRTR transport."),
                SmartphoneFeatureAssessment("sms", "SMS messaging", true, status, "ModemManager Messaging", "Requires verified baseband driver."),
                SmartphoneFeatureAssessment("mobile_data", "Mobile internet connectivity (4G/5G)", true, status, "qrtr + rmnet", "No verified cellular data kernel driver."),
                SmartphoneFeatureAssessment("camera", "Front and rear camera support", true, status, "libcamera / V4L2 ISP", "Android Camera2 HAL incompatible with Linux."),
                SmartphoneFeatureAssessment("gps", "GPS and location services", false, status, "GeoClue2 + QMI LOC", "Depends on modem GNSS interface."),
                SmartphoneFeatureAssessment("wifi_bt", "Wi-Fi and Bluetooth", false, status, "NetworkManager + BlueZ", "No verified Linux cfg80211/HCI driver."),
                SmartphoneFeatureAssessment("audio", "Microphone, speakers and audio output", true, status, "PipeWire + ALSA UCM2", "No board UCM2 profile verified."),
                SmartphoneFeatureAssessment("battery", "Battery monitoring and charging", true, SmartphoneFeatureStatus.NOT_YET_VERIFIED, "UPower / power_supply", "PMIC gauge tied to stock Android vendor modules."),
                SmartphoneFeatureAssessment("display_touch", "Touchscreen and display rotation", false, status, "DRM/KMS + iio-sensor-proxy", "No verified Linux panel DTB."),
                SmartphoneFeatureAssessment("lock_crypto", "Screen locking and device encryption", false, SmartphoneFeatureStatus.NOT_YET_VERIFIED, "Phosh Lock + LUKS2", "Keep stock Android FBE encryption."),
                SmartphoneFeatureAssessment("biometrics", "Fingerprint and biometric authentication", false, SmartphoneFeatureStatus.UNSUPPORTED, "fprintd / libfprint", "TrustZone fingerprint HAL unusable natively."),
                SmartphoneFeatureAssessment("usb", "USB connectivity and charging", false, SmartphoneFeatureStatus.NOT_YET_VERIFIED, "dwc3 + Type-C PD", "Managed by stock Android kernel."),
                SmartphoneFeatureAssessment("power_thermal", "Power management and thermal monitoring", true, status, "thermal sysfs + UPower", "SoC thermal tables depend on Android vendor modules.")
            )
        }
        val experimentalPort = codename == "guacamole"
        val partialOrExp = if (experimentalPort) SmartphoneFeatureStatus.EXPERIMENTAL else SmartphoneFeatureStatus.PARTIALLY_SUPPORTED
        val testedOrPartial = if (experimentalPort) SmartphoneFeatureStatus.PARTIALLY_SUPPORTED else SmartphoneFeatureStatus.FULLY_SUPPORTED_TESTED
        return listOf(
            SmartphoneFeatureAssessment("voice_calls", "Voice calls and cellular telephony", true, partialOrExp, "ModemManager + calls / QMI", "2G/3G CS voice where supported; VoLTE/IMS unsupported without Android IMS."),
            SmartphoneFeatureAssessment("sim_mgmt", "SIM card detection and management", true, testedOrPartial, "ModemManager + libqmi UIM", "SIM detection and PIN unlock supported."),
            SmartphoneFeatureAssessment("sms", "SMS messaging", true, testedOrPartial, "Chatty + ModemManager", "Standard SMS supported via ModemManager/oFono."),
            SmartphoneFeatureAssessment("mobile_data", "Mobile internet connectivity (4G/5G)", true, partialOrExp, "qrtr + rmnet", "4G LTE supported cleanly on SDM845; SM8150 experimental."),
            SmartphoneFeatureAssessment("camera", "Front and rear camera support", true, if (codename == "sargo" || codename == "beryllium") SmartphoneFeatureStatus.PARTIALLY_SUPPORTED else if (experimentalPort) SmartphoneFeatureStatus.UNSUPPORTED else SmartphoneFeatureStatus.EXPERIMENTAL, "libcamera / qcom-camss / Halium", "Camera2 HAL cannot run directly on mainline; Halium bridges on Ubuntu Touch."),
            SmartphoneFeatureAssessment("gps", "GPS and location services", false, if (experimentalPort) SmartphoneFeatureStatus.NOT_YET_VERIFIED else SmartphoneFeatureStatus.PARTIALLY_SUPPORTED, "GeoClue2 + QMI LOC", "GNSS fix via QMI LOC; slower cold lock without Android SUPL."),
            SmartphoneFeatureAssessment("wifi_bt", "Wi-Fi and Bluetooth", false, testedOrPartial, "ath10k_snoc + hci_qca", "Operates via mainline cfg80211/BlueZ with extracted board firmware."),
            SmartphoneFeatureAssessment("audio", "Microphone, speakers and audio output", true, partialOrExp, "PipeWire + ALSA UCM2", "Media playback works; in-call earpiece/mic DSP routing varies by port."),
            SmartphoneFeatureAssessment("battery", "Battery monitoring and charging", true, SmartphoneFeatureStatus.PARTIALLY_SUPPORTED, "UPower + pmi8998 charger", "Battery telemetry & standard USB-C charging work; proprietary fast charge unsupported."),
            SmartphoneFeatureAssessment("display_touch", "Touchscreen and display rotation", false, testedOrPartial, "Freedreno Adreno DRM + iio-sensor-proxy", "Hardware GPU acceleration & accelerometer screen rotation supported."),
            SmartphoneFeatureAssessment("lock_crypto", "Screen locking and device encryption", false, testedOrPartial, "Phosh Lockscreen + LUKS2", "Native PIN lockscreen and LUKS2 encryption supported."),
            SmartphoneFeatureAssessment("biometrics", "Fingerprint and biometric authentication", false, SmartphoneFeatureStatus.UNSUPPORTED, "fprintd / TrustZone", "Hardware fingerprint TrustZone TA lacks mainline Linux driver."),
            SmartphoneFeatureAssessment("usb", "USB connectivity and charging", false, testedOrPartial, "dwc3 + ConfigFS gadget", "USB host OTG, networking gadget, and standard charging supported."),
            SmartphoneFeatureAssessment("power_thermal", "Power management and thermal monitoring", true, partialOrExp, "thermal_zone + UPower", "Thermal monitoring active; S2idle standby drain higher than Android.")
        )
    }

    /**
     * Explicit guard against treating generic Kali rootfs archives or unverified GSIs
     * as bootable native Android OS replacements.
     */
    fun validateImageIsNotGenericRootfs(fileNameOrUrl: String): Pair<Boolean, String> {
        val lower = fileNameOrUrl.trim().lowercase()
        val genericPatterns = listOf("kalifs", "nethunter-rootfs", "proot", "rootfs.tar", "generic-gsi")
        val matched = genericPatterns.firstOrNull { it in lower }
        return if (matched != null) {
            false to "Rejected '$fileNameOrUrl': matched generic userspace pattern '$matched'. A Kali rootfs tarball runs inside Termux/chroot and is NOT bootable as a standalone operating system."
        } else if (lower.isBlank()) {
            false to "No image filename or URL provided."
        } else {
            true to "Filename '$fileNameOrUrl' must still pass exact codename, HTTPS provenance, and 64-char SHA-256 verification before manual flashing."
        }
    }
}
