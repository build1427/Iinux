package com.tawfiq.rooted

import com.tawfiq.compatibility.CompatibilityTier
import com.tawfiq.device.BootloaderStatus
import com.tawfiq.device.DeviceProfile
import com.tawfiq.device.RootStatus
import com.tawfiq.device.ThermalLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RootedCompatibilityEvaluatorTest {

    private val evaluator = RootedCompatibilityEvaluator()

    private fun profile(
        codename: String = "panther",
        kernelVersion: String = "5.10.198-android13",
        cpuAbi: String = "arm64-v8a",
        rootStatus: RootStatus = RootStatus.NOT_ROOTED
    ) = DeviceProfile(
        manufacturer = "Google",
        model = "Pixel 7",
        codename = codename,
        brand = "Google",
        androidRelease = "14",
        sdkInt = 34,
        buildFingerprint = "fp",
        securityPatch = "2024-11-05",
        cpuAbi = cpuAbi,
        supportedAbis = listOf(cpuAbi),
        hardwareBoard = "gs201",
        socInfo = "Tensor G2",
        kernelVersion = kernelVersion,
        bootloaderStatus = BootloaderStatus.LOCKED_OR_VERIFIED_BOOT,
        bootloaderEvidence = "green",
        totalRamMb = 8192L,
        availableRamMb = 4096L,
        totalStorageMb = 128000L,
        freeStorageMb = 25000L,
        rootStatus = rootStatus,
        rootEvidence = "test",
        displayResolution = "1080x2400",
        isTermuxInstalled = true,
        isNetHunterAppInstalled = false,
        isKexInstalled = false,
        isInternetConnected = true,
        batteryPercent = 80,
        isCharging = false,
        thermalLevel = ThermalLevel.NOMINAL
    )

    @Test
    fun `unrooted device marks rooted mode unsupported and recommends rootless mode`() {
        val env = RootedEnvironmentReport(rootStatus = RootStatus.NOT_ROOTED)
        val report = evaluator.evaluate(profile(codename = "guacamole"), env)
        assertEquals(CompatibilityTier.UNSUPPORTED, report.overallTier)
        assertFalse(report.netHunterLiteSupported)
        assertFalse(report.deviceKernelSupported)
        assertTrue(report.netHunterLiteSummary.contains("Rootless"))
    }

    @Test
    fun `magisk rooted device without official kernel supports nethunter lite only`() {
        val env = RootedEnvironmentReport(
            rootStatus = RootStatus.MAGISK_DETECTED,
            magiskDetected = true,
            magiskVersionName = "27.0"
        )
        val report = evaluator.evaluate(profile(codename = "panther", rootStatus = RootStatus.MAGISK_DETECTED), env)
        assertEquals(CompatibilityTier.PARTIALLY_SUPPORTED, report.overallTier)
        assertTrue(report.netHunterLiteSupported)
        assertFalse(report.deviceKernelSupported)
        assertTrue(report.explicitSafetyWarnings.any { it.contains("Root access alone does NOT") })
    }

    @Test
    fun `magisk rooted guacamole with nethunter kernel signature reports full support`() {
        val env = RootedEnvironmentReport(
            rootStatus = RootStatus.MAGISK_DETECTED,
            magiskDetected = true,
            magiskVersionName = "27.0"
        )
        val report = evaluator.evaluate(
            profile(
                codename = "guacamole",
                kernelVersion = "4.14.190-NetHunter-guacamole",
                rootStatus = RootStatus.MAGISK_DETECTED
            ),
            env
        )
        assertEquals(CompatibilityTier.FULLY_SUPPORTED, report.overallTier)
        assertTrue(report.deviceKernelSupported)
        assertTrue(report.kernelSignatureDetected)
    }

    @Test
    fun `unknown codename returns insufficient information`() {
        val env = RootedEnvironmentReport(rootStatus = RootStatus.MAGISK_DETECTED, magiskDetected = true)
        val report = evaluator.evaluate(profile(codename = "unknown"), env)
        assertEquals(CompatibilityTier.INSUFFICIENT_INFORMATION, report.overallTier)
    }
}
