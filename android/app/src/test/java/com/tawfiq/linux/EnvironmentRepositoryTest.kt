package com.tawfiq.linux

import com.tawfiq.core.AppResult
import com.tawfiq.device.BootloaderStatus
import com.tawfiq.device.DeviceProfile
import com.tawfiq.device.RootStatus
import com.tawfiq.device.ThermalLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeLinuxEnvironmentDao : LinuxEnvironmentDao {
    private val envs = MutableStateFlow<Map<String, LinuxEnvironmentEntity>>(emptyMap())
    private val logs = MutableStateFlow<List<EnvironmentLogEntity>>(emptyList())

    override fun observeAllEnvironments(): Flow<List<LinuxEnvironmentEntity>> =
        envs.map { it.values.toList() }

    override fun observeEnvironment(id: String): Flow<LinuxEnvironmentEntity?> =
        envs.map { it[id] }

    override suspend fun getEnvironmentById(id: String): LinuxEnvironmentEntity? = envs.value[id]

    override suspend fun upsertEnvironment(entity: LinuxEnvironmentEntity) {
        envs.value = envs.value + (entity.id to entity)
    }

    override fun observeRecentLogs(): Flow<List<EnvironmentLogEntity>> = logs

    override suspend fun insertLog(log: EnvironmentLogEntity) {
        logs.value = listOf(log) + logs.value
    }

    override suspend fun clearLogs() {
        logs.value = emptyList()
    }
}

class EnvironmentRepositoryTest {

    private fun testProfile(
        freeStorageMb: Long = 8000L,
        isInternetConnected: Boolean = true,
        isTermuxInstalled: Boolean = true,
        rootStatus: RootStatus = RootStatus.NOT_ROOTED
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
        bootloaderEvidence = "test",
        totalRamMb = 8192L,
        availableRamMb = 4096L,
        totalStorageMb = 128000L,
        freeStorageMb = freeStorageMb,
        rootStatus = rootStatus,
        rootEvidence = "test",
        displayResolution = "1080x2400",
        isTermuxInstalled = isTermuxInstalled,
        isNetHunterAppInstalled = false,
        isKexInstalled = false,
        isInternetConnected = isInternetConnected,
        batteryPercent = 90,
        isCharging = true,
        thermalLevel = ThermalLevel.NOMINAL
    )

    @Test
    fun `no internet fails installation cleanly and records failed state`() = runTest {
        val dao = FakeLinuxEnvironmentDao()
        val repo = LinuxEnvironmentRepository(dao)
        val result = repo.prepareGuidedInstallation(
            profile = testProfile(isInternetConnected = false),
            mode = OperatingMode.ROOTLESS_KALI,
            distro = DistroType.KALI_LINUX
        )
        assertTrue(result is AppResult.Error)
        val env = dao.getEnvironmentById(LinuxEnvironmentRepository.ROOTLESS_KALI_ID)
        assertEquals(InstallPhase.FAILED.name, env?.phaseName)
    }

    @Test
    fun `insufficient storage fails installation cleanly`() = runTest {
        val dao = FakeLinuxEnvironmentDao()
        val repo = LinuxEnvironmentRepository(dao)
        val result = repo.prepareGuidedInstallation(
            profile = testProfile(freeStorageMb = 900L),
            mode = OperatingMode.ROOTLESS_KALI,
            distro = DistroType.KALI_LINUX
        )
        assertTrue(result is AppResult.Error)
        assertTrue((result as AppResult.Error).message.contains("Insufficient storage"))
    }

    @Test
    fun `missing termux fails rootless installation with guided error`() = runTest {
        val dao = FakeLinuxEnvironmentDao()
        val repo = LinuxEnvironmentRepository(dao)
        val result = repo.prepareGuidedInstallation(
            profile = testProfile(isTermuxInstalled = false),
            mode = OperatingMode.ROOTLESS_KALI,
            distro = DistroType.KALI_LINUX
        )
        assertTrue(result is AppResult.Error)
        assertTrue((result as AppResult.Error).message.contains("Termux"))
    }

    @Test
    fun `interrupted installation transitions state and logs warning`() = runTest {
        val dao = FakeLinuxEnvironmentDao()
        val repo = LinuxEnvironmentRepository(dao)
        repo.ensureDefaultsSeeded()
        repo.reportInterrupted(OperatingMode.ROOTLESS_KALI, "Download interrupted by user")
        val env = dao.getEnvironmentById(LinuxEnvironmentRepository.ROOTLESS_KALI_ID)
        assertEquals(InstallPhase.INTERRUPTED.name, env?.phaseName)
        assertEquals(1, dao.observeRecentLogs().first().size)
    }

    @Test
    fun `rooted mode without root rejects rooted setup`() = runTest {
        val dao = FakeLinuxEnvironmentDao()
        val repo = LinuxEnvironmentRepository(dao)
        val result = repo.prepareGuidedInstallation(
            profile = testProfile(rootStatus = RootStatus.NOT_ROOTED),
            mode = OperatingMode.ROOTED_KALI,
            distro = DistroType.KALI_LINUX
        )
        assertTrue(result is AppResult.Error)
    }

    @Test
    fun `native linux port mode is rejected from termux installation pipeline`() = runTest {
        val dao = FakeLinuxEnvironmentDao()
        val repo = LinuxEnvironmentRepository(dao)
        val result = repo.prepareGuidedInstallation(
            profile = testProfile(),
            mode = OperatingMode.NATIVE_LINUX_PORT,
            distro = DistroType.KALI_LINUX
        )
        assertTrue(result is AppResult.Error)
        assertTrue((result as AppResult.Error).message.contains("Mode C"))
    }

    @Test
    fun `notificationsEnabled false records muted alerts state in environment log`() = runTest {
        val dao = FakeLinuxEnvironmentDao()
        val repo = LinuxEnvironmentRepository(dao)
        val result = repo.prepareGuidedInstallation(
            profile = testProfile(),
            mode = OperatingMode.ROOTLESS_KALI,
            distro = DistroType.KALI_LINUX,
            notificationsEnabled = false
        )
        assertTrue(result is AppResult.Success)
        val logs = dao.observeRecentLogs().first()
        assertTrue(logs.any { it.message.contains("muted") })
    }
}
