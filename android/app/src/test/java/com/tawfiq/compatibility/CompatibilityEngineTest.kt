package com.tawfiq.compatibility

import com.tawfiq.device.BootloaderStatus
import com.tawfiq.device.DeviceProfile
import com.tawfiq.device.RootStatus
import com.tawfiq.device.ThermalLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibilityEngineTest {

    private val engine = CompatibilityEngine()

    private fun baseProfile(
        codename: String = "panther",
        manufacturer: String = "Google",
        model: String = "Pixel 7",
        sdkInt: Int = 34,
        cpuAbi: String = "arm64-v8a",
        freeStorageMb: Long = 16000L,
        rootStatus: RootStatus = RootStatus.NOT_ROOTED,
        bootloaderStatus: BootloaderStatus = BootloaderStatus.LOCKED_OR_VERIFIED_BOOT,
        isTermuxInstalled: Boolean = true,
        isInternetConnected: Boolean = true
    ): DeviceProfile {
        return DeviceProfile(
            manufacturer = manufacturer,
            model = model,
            codename = codename,
            brand = manufacturer,
            androidRelease = "14",
            sdkInt = sdkInt,
            buildFingerprint = "google/panther/panther:14",
            securityPatch = "2024-11-05",
            cpuAbi = cpuAbi,
            supportedAbis = listOf(cpuAbi),
            hardwareBoard = "gs201",
            socInfo = "Google Tensor G2",
            kernelVersion = "5.10.198-android13",
            bootloaderStatus = bootloaderStatus,
            bootloaderEvidence = "test",
            totalRamMb = 8192L,
            availableRamMb = 4096L,
            totalStorageMb = 128000L,
            freeStorageMb = freeStorageMb,
            rootStatus = rootStatus,
            rootEvidence = "test",
            displayResolution = "1080 x 2400",
            isTermuxInstalled = isTermuxInstalled,
            isNetHunterAppInstalled = false,
            isKexInstalled = false,
            isInternetConnected = isInternetConnected,
            batteryPercent = 82,
            isCharging = false,
            thermalLevel = ThermalLevel.NOMINAL
        )
    }

    @Test
    fun `android without root is fully supported for rootless kali and unsupported for rooted mode`() {
        val assessment = engine.assess(baseProfile(rootStatus = RootStatus.NOT_ROOTED))
        assertEquals(CompatibilityTier.FULLY_SUPPORTED, assessment.rootlessKali.tier)
        assertEquals(CompatibilityTier.UNSUPPORTED, assessment.rootedNetHunter.tier)
    }

    @Test
    fun `android with root and verified codename guacamole is fully supported for nethunter kernel`() {
        val assessment = engine.assess(
            baseProfile(
                codename = "guacamole",
                manufacturer = "OnePlus",
                model = "OnePlus 7 Pro",
                rootStatus = RootStatus.MAGISK_DETECTED
            )
        )
        assertEquals(CompatibilityTier.FULLY_SUPPORTED, assessment.rootedNetHunter.tier)
        assertTrue(assessment.rootedNetHunter.summary.contains("guacamole"))
    }

    @Test
    fun `android with root and unknown kernel target is partially supported via nethunter lite`() {
        val assessment = engine.assess(
            baseProfile(
                codename = "panther",
                rootStatus = RootStatus.MAGISK_DETECTED
            )
        )
        assertEquals(CompatibilityTier.PARTIALLY_SUPPORTED, assessment.rootedNetHunter.tier)
        assertTrue(assessment.rootedNetHunter.recommendedAlternative?.contains("NetHunter Lite") == true)
    }

    @Test
    fun `unsupported device codename and unsupported cpu abi returns unsupported`() {
        val assessment = engine.assess(
            baseProfile(
                codename = "unknown_mtk_phone",
                manufacturer = "Generic",
                model = "Unsupported Model",
                cpuAbi = "mips64"
            )
        )
        assertEquals(CompatibilityTier.UNSUPPORTED, assessment.rootlessKali.tier)
        assertEquals(CompatibilityTier.UNSUPPORTED, assessment.nativeLinuxOs.tier)
    }

    @Test
    fun `model family name without exact codename does not fabricate support`() {
        // Marketing name matches OnePlus 7 Pro, but codename is a carrier/unverified variant
        val entry = KnownDevicesCatalog.findByExactCodename("guacamoles")
        assertNull(entry)
    }

    @Test
    fun `insufficient storage downgrades rootless compatibility to partially supported`() {
        val assessment = engine.assess(baseProfile(freeStorageMb = 1200L))
        assertEquals(CompatibilityTier.PARTIALLY_SUPPORTED, assessment.rootlessKali.tier)
        assertTrue(assessment.rootlessKali.summary.contains("1200 MB"))
    }

    @Test
    fun `insufficient device identity returns insufficient information`() {
        val assessment = engine.assess(baseProfile(codename = "unknown", manufacturer = "Unknown"))
        assertEquals(CompatibilityTier.INSUFFICIENT_INFORMATION, assessment.rootedNetHunter.tier)
        assertEquals(CompatibilityTier.INSUFFICIENT_INFORMATION, assessment.nativeLinuxOs.tier)
    }

    @Test
    fun `unsupported linux kernel blocks native os port and recommends rootless or nethunter lite`() {
        val assessment = engine.assess(
            baseProfile(
                codename = "panther",
                manufacturer = "Google",
                model = "Pixel 7",
                rootStatus = RootStatus.MAGISK_DETECTED,
                bootloaderStatus = BootloaderStatus.UNLOCKED
            )
        )
        assertEquals(CompatibilityTier.UNSUPPORTED, assessment.nativeLinuxOs.tier)
        assertEquals(CompatibilityTier.PARTIALLY_SUPPORTED, assessment.rootedNetHunter.tier)
        assertTrue(assessment.nativeLinuxOs.limitations.any { it.contains("NOT a bootable replacement") })
    }
}
