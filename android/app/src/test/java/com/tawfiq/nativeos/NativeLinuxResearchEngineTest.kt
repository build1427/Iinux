package com.tawfiq.nativeos

import com.tawfiq.compatibility.CompatibilityTier
import com.tawfiq.device.BootloaderStatus
import com.tawfiq.device.DeviceProfile
import com.tawfiq.device.RootStatus
import com.tawfiq.device.ThermalLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeLinuxResearchEngineTest {

    private val engine = NativeLinuxResearchEngine()

    private fun profile(
        codename: String = "enchilada",
        manufacturer: String = "OnePlus",
        model: String = "OnePlus 6",
        socInfo: String = "Snapdragon 845",
        bootloaderStatus: BootloaderStatus = BootloaderStatus.UNLOCKED
    ) = DeviceProfile(
        manufacturer = manufacturer,
        model = model,
        codename = codename,
        brand = manufacturer,
        androidRelease = "11",
        sdkInt = 30,
        buildFingerprint = "fp",
        securityPatch = "2022-01-01",
        cpuAbi = "arm64-v8a",
        supportedAbis = listOf("arm64-v8a"),
        hardwareBoard = "sdm845",
        socInfo = socInfo,
        kernelVersion = "4.9.227",
        bootloaderStatus = bootloaderStatus,
        bootloaderEvidence = bootloaderStatus.name,
        totalRamMb = 8192L,
        availableRamMb = 4096L,
        totalStorageMb = 128000L,
        freeStorageMb = 32000L,
        rootStatus = RootStatus.NOT_ROOTED,
        rootEvidence = "none",
        displayResolution = "1080x2280",
        isTermuxInstalled = true,
        isNetHunterAppInstalled = false,
        isKexInstalled = false,
        isInternetConnected = true,
        batteryPercent = 85,
        isCharging = false,
        thermalLevel = ThermalLevel.NOMINAL
    )

    @Test
    fun `verified codename enchilada returns mainline port with dtb and never claims kali is bootable`() {
        val report = engine.research(profile(codename = "enchilada"))
        assertTrue(report.isVerifiedNativePort)
        assertFalse(report.kaliBootableClaimAllowed)
        assertEquals(CompatibilityTier.PARTIALLY_SUPPORTED, report.compatibilityTier)
        assertEquals(KernelSupportStatus.MAINLINE_LINUX, report.kernelStatus)
        assertTrue(report.deviceTreeAndVendor.dtbRequirement.contains("sdm845-oneplus-enchilada.dtb"))
        assertTrue(report.hardwareMatrix.any { it.subsystem.contains("Display") && it.status == SubsystemSupportStatus.WORKING })
        assertTrue(report.recoveryPlan.mandatoryBackupPartitions.contains("persist"))
    }

    @Test
    fun `verified port with locked bootloader downgrades to experimental and highlights lock barrier`() {
        val report = engine.research(
            profile(
                codename = "sargo",
                manufacturer = "Google",
                model = "Pixel 3a",
                socInfo = "Snapdragon 670",
                bootloaderStatus = BootloaderStatus.LOCKED_OR_VERIFIED_BOOT
            )
        )
        assertTrue(report.isVerifiedNativePort)
        assertEquals(CompatibilityTier.EXPERIMENTAL, report.compatibilityTier)
        assertTrue(report.bootloaderAnalysis.contains("LOCKED"))
    }

    @Test
    fun `unsupported or near-match variant codename is strictly marked unsupported`() {
        val variant = engine.research(profile(codename = "enchilada_tmo"))
        assertFalse(variant.isVerifiedNativePort)
        assertFalse(variant.kaliBootableClaimAllowed)
        assertEquals(CompatibilityTier.UNSUPPORTED, variant.compatibilityTier)
        assertEquals(KernelSupportStatus.NO_BOOTABLE_LINUX_KERNEL, variant.kernelStatus)
        assertNull(variant.portName)

        val pixel7 = engine.research(profile(codename = "panther", manufacturer = "Google", model = "Pixel 7", socInfo = "Tensor G2"))
        assertFalse(pixel7.isVerifiedNativePort)
        assertEquals(CompatibilityTier.UNSUPPORTED, pixel7.compatibilityTier)
    }

    @Test
    fun `unknown codename returns insufficient information`() {
        val unknown = engine.research(profile(codename = "unknown", manufacturer = "Unknown"))
        assertFalse(unknown.isVerifiedNativePort)
        assertEquals(CompatibilityTier.INSUFFICIENT_INFORMATION, unknown.compatibilityTier)
    }

    @Test
    fun `generic kali rootfs tarballs and gsis are rejected as non-bootable`() {
        val (tarAllowed, tarMsg) = engine.validateImageIsNotGenericRootfs("kalifs-arm64-full.tar.xz")
        assertFalse(tarAllowed)
        assertTrue(tarMsg.contains("NOT bootable"))

        val (gsiAllowed, _) = engine.validateImageIsNotGenericRootfs("generic-gsi-arm64.img")
        assertFalse(gsiAllowed)

        val (specificAllowed, _) = engine.validateImageIsNotGenericRootfs("postmarketos-oneplus-enchilada-boot.img")
        assertTrue(specificAllowed)
    }

    @Test
    fun `smartphone compatibility matrix evaluates all 14 core smartphone capabilities`() {
        val enchilada = engine.research(profile(codename = "enchilada"))
        assertEquals(14, enchilada.smartphoneMatrix.size)
        assertTrue(enchilada.androidDriverWarning.contains("NOT compatible"))
        assertTrue(enchilada.smartphoneMatrix.any { it.id == "voice_calls" && it.isEssentialPriority })
        assertTrue(enchilada.smartphoneMatrix.any { it.id == "biometrics" && it.status == SmartphoneFeatureStatus.UNSUPPORTED })

        val panther = engine.research(profile(codename = "panther", manufacturer = "Google", model = "Pixel 7", socInfo = "Tensor G2"))
        assertEquals(14, panther.smartphoneMatrix.size)
        assertTrue(panther.smartphoneMatrix.none { it.status == SmartphoneFeatureStatus.FULLY_SUPPORTED_TESTED })
    }
}
