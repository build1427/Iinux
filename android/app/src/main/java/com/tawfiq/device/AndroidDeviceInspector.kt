package com.tawfiq.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import com.tawfiq.rooted.RootedCompatibilityInspector
import com.tawfiq.terminal.TermuxDiscovery
import java.io.File

interface DeviceInspector {
    fun collectDeviceProfile(): DeviceProfile
}

/**
 * Collects real host device metadata using strictly read-only Android APIs and
 * standard filesystem probes. Never executes `su`, never alters SELinux, and
 * never guesses inaccessible bootloader flags.
 */
class AndroidDeviceInspector(
    private val context: Context
) : DeviceInspector {

    override fun collectDeviceProfile(): DeviceProfile {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalStorageMb = statFs.totalBytes / (1024L * 1024L)
        val freeStorageMb = statFs.availableBytes / (1024L * 1024L)

        val rootedEnv = RootedCompatibilityInspector.inspectReadOnly(context)
        val (bootloaderStatus, bootloaderEvidence) = inspectBootloaderReadOnly()
        val (batteryPercent, isCharging) = inspectBattery()
        val metrics = context.resources.displayMetrics
        val termuxDiscovery = TermuxDiscovery.inspect(context)

        return DeviceProfile(
            manufacturer = Build.MANUFACTURER.orEmpty().ifBlank { "Unknown" },
            model = Build.MODEL.orEmpty().ifBlank { "Unknown" },
            codename = Build.DEVICE.orEmpty().ifBlank { "unknown" },
            brand = Build.BRAND.orEmpty().ifBlank { "Unknown" },
            androidRelease = Build.VERSION.RELEASE.orEmpty().ifBlank { "Unknown" },
            sdkInt = Build.VERSION.SDK_INT,
            buildFingerprint = Build.FINGERPRINT.orEmpty().ifBlank { "Unavailable" },
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Build.VERSION.SECURITY_PATCH
            } else {
                "Unavailable"
            },
            cpuAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: Build.CPU_ABI.orEmpty(),
            supportedAbis = Build.SUPPORTED_ABIS.toList(),
            hardwareBoard = Build.HARDWARE.orEmpty().ifBlank { "Unknown" },
            socInfo = readSocModel(),
            kernelVersion = readKernelVersion(),
            bootloaderStatus = bootloaderStatus,
            bootloaderEvidence = bootloaderEvidence,
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            totalStorageMb = totalStorageMb,
            freeStorageMb = freeStorageMb,
            rootStatus = rootedEnv.rootStatus,
            rootEvidence = rootedEnv.rootEvidence,
            displayResolution = "${metrics.widthPixels} x ${metrics.heightPixels}",
            isTermuxInstalled = termuxDiscovery.isTermuxInstalled,
            isNetHunterAppInstalled = termuxDiscovery.isNetHunterAppInstalled,
            isKexInstalled = termuxDiscovery.isNetHunterKexInstalled,
            isInternetConnected = isNetworkOnline(),
            batteryPercent = batteryPercent,
            isCharging = isCharging,
            thermalLevel = inspectThermal(),
            termuxDiscovery = termuxDiscovery,
            rootedEnvironment = rootedEnv
        )
    }

    internal fun inspectRootReadOnly(): Pair<RootStatus, String> {
        val report = RootedCompatibilityInspector.inspectReadOnly(context)
        return report.rootStatus to report.rootEvidence
    }

    internal fun inspectBootloaderReadOnly(): Pair<BootloaderStatus, String> {
        val verifiedBootState = readSystemProperty("ro.boot.verifiedbootstate")
        val flashLocked = readSystemProperty("ro.boot.flash.locked")

        return when {
            verifiedBootState.equals("orange", ignoreCase = true) || flashLocked == "0" ->
                BootloaderStatus.UNLOCKED to
                    "ro.boot.verifiedbootstate=$verifiedBootState, ro.boot.flash.locked=$flashLocked"
            verifiedBootState.equals("green", ignoreCase = true) || flashLocked == "1" ->
                BootloaderStatus.LOCKED_OR_VERIFIED_BOOT to
                    "Verified Boot reports locked/enforcing state ($verifiedBootState)."
            else ->
                BootloaderStatus.UNKNOWN_RESTRICTED to
                    "Bootloader state properties are restricted by Android SELinux policy on this build."
        }
    }

    private fun readSystemProperty(key: String): String {
        return runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val getMethod = clazz.getMethod("get", String::class.java, String::class.java)
            getMethod.invoke(null, key, "") as? String ?: ""
        }.getOrDefault("")
    }

    private fun readSocModel(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val soc = "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}".trim()
            if (soc.isNotBlank() && !soc.equals("unknown unknown", ignoreCase = true)) {
                return soc
            }
        }
        val platform = readSystemProperty("ro.board.platform")
        return platform.ifBlank { Build.HARDWARE.ifBlank { "Unavailable" } }
    }

    private fun readKernelVersion(): String {
        val procVersion = runCatching {
            File("/proc/version").takeIf { it.canRead() }?.readText()?.trim()
        }.getOrNull()
        val osVersion = System.getProperty("os.version").orEmpty()
        return when {
            !procVersion.isNullOrBlank() -> procVersion.lineSequence().first().take(120)
            osVersion.isNotBlank() -> osVersion
            else -> "Restricted by SELinux"
        }
    }

    private fun isNetworkOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun inspectBattery(): Pair<Int, Boolean> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return percent to charging
    }

    private fun inspectThermal(): ThermalLevel {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return ThermalLevel.UNAVAILABLE
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return ThermalLevel.UNAVAILABLE
        return when (pm.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE,
            PowerManager.THERMAL_STATUS_LIGHT -> ThermalLevel.NOMINAL
            PowerManager.THERMAL_STATUS_MODERATE -> ThermalLevel.MODERATE
            PowerManager.THERMAL_STATUS_SEVERE,
            PowerManager.THERMAL_STATUS_CRITICAL,
            PowerManager.THERMAL_STATUS_EMERGENCY,
            PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalLevel.SEVERE
            else -> ThermalLevel.UNAVAILABLE
        }
    }
}
