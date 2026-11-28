package com.tawfiq.terminal

import com.tawfiq.core.AppResult
import com.tawfiq.core.PackageIds
import com.tawfiq.device.BootloaderStatus
import com.tawfiq.device.DeviceProfile
import com.tawfiq.device.RootStatus
import com.tawfiq.device.ThermalLevel
import com.tawfiq.linux.DistroType
import com.tawfiq.linux.EnvironmentLogEntity
import com.tawfiq.linux.InstallPhase
import com.tawfiq.linux.KaliVerificationParser
import com.tawfiq.linux.LinuxEnvironmentDao
import com.tawfiq.linux.LinuxEnvironmentEntity
import com.tawfiq.linux.LinuxEnvironmentRepository
import com.tawfiq.linux.NetHunterRootfsProfile
import com.tawfiq.linux.OperatingMode
import com.tawfiq.linux.VerificationParseResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class VerificationFakeDao : LinuxEnvironmentDao {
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

class TermuxDiscoveryAndVerificationTest {

    private fun baseProfile(
        freeStorageMb: Long = 10000L,
        source: TermuxSourceClassification = TermuxSourceClassification.FDROID_OR_GITHUB_RECOMMENDED
    ) = DeviceProfile(
        manufacturer = "Google",
        model = "Pixel 7",
        codename = "panther",
        brand = "Google",
        androidRelease = "14",
        sdkInt = 34,
        buildFingerprint = "fp",
        securityPatch = "2024-11-05",
        cpuAbi = "arm64-v8a",
        supportedAbis = listOf("arm64-v8a"),
        hardwareBoard = "gs201",
        socInfo = "Tensor G2",
        kernelVersion = "5.10.198",
        bootloaderStatus = BootloaderStatus.LOCKED_OR_VERIFIED_BOOT,
        bootloaderEvidence = "green",
        totalRamMb = 8192L,
        availableRamMb = 4096L,
        totalStorageMb = 128000L,
        freeStorageMb = freeStorageMb,
        rootStatus = RootStatus.NOT_ROOTED,
        rootEvidence = "none",
        displayResolution = "1080x2400",
        isTermuxInstalled = source != TermuxSourceClassification.NOT_INSTALLED,
        isNetHunterAppInstalled = false,
        isKexInstalled = true,
        isInternetConnected = true,
        batteryPercent = 85,
        isCharging = false,
        thermalLevel = ThermalLevel.NOMINAL,
        termuxDiscovery = TermuxDiscoveryReport(
            isTermuxInstalled = source != TermuxSourceClassification.NOT_INSTALLED,
            versionName = "0.118.1",
            sourceClassification = source,
            isRunCommandServiceResolved = true,
            isRunCommandPermissionGranted = true,
            isNetHunterKexInstalled = true
        )
    )

    @Test
    fun `installer classification detects deprecated play store vs fdroid`() {
        assertEquals(
            TermuxSourceClassification.GOOGLE_PLAY_DEPRECATED,
            TermuxDiscovery.classifyInstaller(PackageIds.PLAY_STORE)
        )
        assertEquals(
            TermuxSourceClassification.FDROID_OR_GITHUB_RECOMMENDED,
            TermuxDiscovery.classifyInstaller(PackageIds.FDROID)
        )
        assertEquals(
            TermuxSourceClassification.FDROID_OR_GITHUB_RECOMMENDED,
            TermuxDiscovery.classifyInstaller(null)
        )
    }

    @Test
    fun `kali verification parser verifies authentic os-release and du-sm output`() {
        val output = """
            /data/data/com.termux/files/usr/bin/nethunter
            PRETTY_NAME="Kali GNU/Linux Rolling"
            NAME="Kali GNU/Linux"
            ID=kali
            3480	/data/data/com.termux/files/home/kali-arm64
        """.trimIndent()

        val result = KaliVerificationParser.parse(output, DistroType.KALI_LINUX)
        assertTrue(result is VerificationParseResult.VerifiedInstalled)
        val verified = result as VerificationParseResult.VerifiedInstalled
        assertEquals("Kali GNU/Linux Rolling", verified.detectedPrettyName)
        assertEquals(3480L, verified.measuredFootprintMb)
        assertTrue(verified.nethunterCliDetected)
    }

    @Test
    fun `kali verification parser rejects blank or unverified output without simulating success`() {
        assertTrue(KaliVerificationParser.parse("", DistroType.KALI_LINUX) is VerificationParseResult.Unrecognized)
        assertTrue(
            KaliVerificationParser.parse("Installed successfully!", DistroType.KALI_LINUX) is VerificationParseResult.Unrecognized
        )
    }

    @Test
    fun `kali verification parser diagnoses signal 9, storage exhaustion, and sha512 mismatch`() {
        val sig9 = KaliVerificationParser.parse("[Process completed (signal 9) - press Enter]", DistroType.KALI_LINUX)
        assertTrue(sig9 is VerificationParseResult.FailureDetected)
        assertEquals(InstallPhase.INTERRUPTED, (sig9 as VerificationParseResult.FailureDetected).phase)

        val enospc = KaliVerificationParser.parse("tar: write error: No space left on device", DistroType.KALI_LINUX)
        assertTrue(enospc is VerificationParseResult.FailureDetected)
        assertEquals(InstallPhase.FAILED, (enospc as VerificationParseResult.FailureDetected).phase)

        val shaErr = KaliVerificationParser.parse("sha512sum: kali-nethunter-rootfs.tar.xz: did NOT match", DistroType.KALI_LINUX)
        assertTrue(shaErr is VerificationParseResult.FailureDetected)
        assertEquals(InstallPhase.FAILED, (shaErr as VerificationParseResult.FailureDetected).phase)
    }

    @Test
    fun `repository rejects play store termux build and enforces real verification before session start`() = runTest {
        val dao = VerificationFakeDao()
        val repo = LinuxEnvironmentRepository(dao)
        repo.ensureDefaultsSeeded()

        val playRes = repo.prepareGuidedInstallation(
            profile = baseProfile(source = TermuxSourceClassification.GOOGLE_PLAY_DEPRECATED),
            mode = OperatingMode.ROOTLESS_KALI,
            distro = DistroType.KALI_LINUX
        )
        assertTrue(playRes is AppResult.Error)
        assertTrue((playRes as AppResult.Error).message.contains("Google Play"))

        // Full rootfs (9000 MB) fails on 4000 MB free, Nano (1800 MB) passes prerequisites with 0% simulated progress
        val fullTooLarge = repo.prepareGuidedInstallation(
            profile = baseProfile(freeStorageMb = 4000L),
            mode = OperatingMode.ROOTLESS_KALI,
            distro = DistroType.KALI_LINUX,
            rootfsProfile = NetHunterRootfsProfile.FULL
        )
        assertTrue(fullTooLarge is AppResult.Error)

        val nanoReady = repo.prepareGuidedInstallation(
            profile = baseProfile(freeStorageMb = 4000L),
            mode = OperatingMode.ROOTLESS_KALI,
            distro = DistroType.KALI_LINUX,
            rootfsProfile = NetHunterRootfsProfile.NANO
        )
        assertTrue(nanoReady is AppResult.Success)
        assertEquals(0, (nanoReady as AppResult.Success).data.progressPercent)

        // Cannot start session while unverified
        val prematureStart = repo.setSessionState(OperatingMode.ROOTLESS_KALI, true)
        assertTrue(prematureStart is AppResult.Error)

        // Verify real Termux output -> transitions to INSTALLED_STOPPED, then RUNNING succeeds
        val verifyRes = repo.verifyInstallationFromOutput(
            mode = OperatingMode.ROOTLESS_KALI,
            distro = DistroType.KALI_LINUX,
            rawTermuxOutput = "ID=kali\nPRETTY_NAME=\"Kali GNU/Linux Rolling\"\n1920 /data/data/com.termux/files/home/kali-arm64"
        )
        assertTrue(verifyRes is AppResult.Success)
        val envAfter = dao.getEnvironmentById(LinuxEnvironmentRepository.ROOTLESS_KALI_ID)
        assertEquals(1920L, envAfter?.estimatedStorageMb)
        assertEquals(InstallPhase.INSTALLED_STOPPED.name, envAfter?.phaseName)

        val validStart = repo.setSessionState(OperatingMode.ROOTLESS_KALI, true)
        assertTrue(validStart is AppResult.Success)
        assertEquals(InstallPhase.RUNNING, (validStart as AppResult.Success).data)
    }
}
