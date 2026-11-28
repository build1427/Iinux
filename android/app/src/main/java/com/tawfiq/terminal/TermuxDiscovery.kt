package com.tawfiq.terminal

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.tawfiq.core.PackageIds
import com.tawfiq.core.TermuxIntentConstants

enum class TermuxSourceClassification {
    NOT_INSTALLED,
    FDROID_OR_GITHUB_RECOMMENDED,
    GOOGLE_PLAY_DEPRECATED,
    UNKNOWN_INSTALLER
}

data class TermuxDiscoveryReport(
    val isTermuxInstalled: Boolean = false,
    val versionName: String? = null,
    val versionCode: Long = 0L,
    val installerPackage: String? = null,
    val sourceClassification: TermuxSourceClassification = TermuxSourceClassification.NOT_INSTALLED,
    val isRunCommandServiceResolved: Boolean = false,
    val isRunCommandPermissionGranted: Boolean = false,
    val isTermuxApiInstalled: Boolean = false,
    val isTermuxX11Installed: Boolean = false,
    val isNetHunterKexInstalled: Boolean = false,
    val isNetHunterAppInstalled: Boolean = false,
    val advisoryMessage: String = "Termux discovery not yet run."
)

/**
 * Performs read-only Android PackageManager discovery for Termux, installer origin,
 * RunCommandService availability, RUN_COMMAND runtime permission, and companion apps.
 */
object TermuxDiscovery {

    fun inspect(context: Context): TermuxDiscoveryReport {
        val pm = context.packageManager
        val termuxInfo = getPackageInfoCompat(pm, PackageIds.TERMUX)
        if (termuxInfo == null) {
            return TermuxDiscoveryReport(
                isTermuxInstalled = false,
                isNetHunterKexInstalled = getPackageInfoCompat(pm, PackageIds.NETHUNTER_KEX) != null,
                isNetHunterAppInstalled = getPackageInfoCompat(pm, PackageIds.NETHUNTER) != null,
                advisoryMessage = "Termux (com.termux) is not installed. Install official Termux from F-Droid or GitHub Releases."
            )
        }

        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            termuxInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            termuxInfo.versionCode.toLong()
        }

        val installer = resolveInstallerPackage(pm, PackageIds.TERMUX)
        val sourceClassification = classifyInstaller(installer)

        val runCommandIntent = Intent(TermuxIntentConstants.ACTION_RUN_COMMAND).apply {
            setClassName(PackageIds.TERMUX, TermuxIntentConstants.SERVICE_CLASS)
        }
        val serviceResolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveService(runCommandIntent, PackageManager.ResolveInfoFlags.of(0)) != null
        } else {
            @Suppress("DEPRECATION")
            pm.resolveService(runCommandIntent, 0) != null
        }

        val runCommandPermissionGranted = ContextCompat.checkSelfPermission(
            context,
            TermuxIntentConstants.PERMISSION_RUN_COMMAND
        ) == PackageManager.PERMISSION_GRANTED

        val advisory = when (sourceClassification) {
            TermuxSourceClassification.GOOGLE_PLAY_DEPRECATED ->
                "WARNING: Termux appears installed from Google Play (${installer}). Play Store builds are deprecated and break Kali NetHunter Rootless repositories. Reinstall from F-Droid or GitHub Releases."
            TermuxSourceClassification.FDROID_OR_GITHUB_RECOMMENDED ->
                "Official Termux detected (v${termuxInfo.versionName ?: "unknown"}). Ensure 'allow-external-apps=true' in ~/.termux/termux.properties if dispatching commands directly."
            TermuxSourceClassification.UNKNOWN_INSTALLER ->
                "Termux v${termuxInfo.versionName ?: "unknown"} detected (sideloaded/custom installer). Verify it came from F-Droid or GitHub Releases."
            TermuxSourceClassification.NOT_INSTALLED -> ""
        }

        return TermuxDiscoveryReport(
            isTermuxInstalled = true,
            versionName = termuxInfo.versionName,
            versionCode = versionCode,
            installerPackage = installer,
            sourceClassification = sourceClassification,
            isRunCommandServiceResolved = serviceResolved,
            isRunCommandPermissionGranted = runCommandPermissionGranted,
            isTermuxApiInstalled = getPackageInfoCompat(pm, PackageIds.TERMUX_API) != null,
            isTermuxX11Installed = getPackageInfoCompat(pm, PackageIds.TERMUX_X11) != null,
            isNetHunterKexInstalled = getPackageInfoCompat(pm, PackageIds.NETHUNTER_KEX) != null,
            isNetHunterAppInstalled = getPackageInfoCompat(pm, PackageIds.NETHUNTER) != null,
            advisoryMessage = advisory
        )
    }

    internal fun classifyInstaller(installerPackage: String?): TermuxSourceClassification {
        return when {
            installerPackage == PackageIds.PLAY_STORE -> TermuxSourceClassification.GOOGLE_PLAY_DEPRECATED
            installerPackage == PackageIds.FDROID || installerPackage == "org.fdroid.basic" ->
                TermuxSourceClassification.FDROID_OR_GITHUB_RECOMMENDED
            installerPackage == null || installerPackage == "com.google.android.packageinstaller" ||
                installerPackage == "com.android.packageinstaller" ->
                TermuxSourceClassification.FDROID_OR_GITHUB_RECOMMENDED
            else -> TermuxSourceClassification.UNKNOWN_INSTALLER
        }
    }

    private fun resolveInstallerPackage(pm: PackageManager, packageName: String): String? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(packageName)
            }
        }.getOrNull()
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
