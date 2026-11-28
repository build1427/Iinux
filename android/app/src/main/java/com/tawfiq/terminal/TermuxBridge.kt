package com.tawfiq.terminal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.tawfiq.core.OfficialSources
import com.tawfiq.core.PackageIds
import com.tawfiq.core.TermuxIntentConstants
import com.tawfiq.device.DeviceProfile

data class TerminalEntry(
    val id: Long,
    val command: String,
    val output: String,
    val isWarning: Boolean = false
)

sealed interface TermuxDispatchResult {
    data class Dispatched(val summary: String) : TermuxDispatchResult
    data class FallbackRequired(val reason: String, val copiedCommand: String) : TermuxDispatchResult
}

interface TerminalBridge {
    fun launchTermux(): Boolean
    fun openTermuxDownloadPage(): Boolean
    fun openUrl(url: String): Boolean
    fun copyToClipboard(label: String, text: String)
    fun dispatchTermuxRunCommand(
        profile: DeviceProfile,
        executableName: String,
        arguments: Array<String>,
        readableCommand: String,
        background: Boolean = false
    ): TermuxDispatchResult
    fun executeSafeConsoleCommand(rawInput: String, profile: DeviceProfile): TerminalEntry
}

/**
 * Integrates safely with Termux (`com.termux`) via Android PackageManager discovery,
 * explicit user-triggered `com.termux.RUN_COMMAND` service intents, clipboard copy,
 * and read-only Android environment diagnostics. Never executes arbitrary binaries
 * inside TAWFIQ's own sandbox or downloads/runs hidden scripts silently.
 */
class TermuxBridge(
    private val context: Context
) : TerminalBridge {

    override fun launchTermux(): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(PackageIds.TERMUX)
            ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    override fun openTermuxDownloadPage(): Boolean {
        return openUrl(OfficialSources.TERMUX_FDROID)
    }

    override fun openUrl(url: String): Boolean {
        if (!isSafeExternalUrl(url)) return false
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url.trim())).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    companion object {
        fun isSafeExternalUrl(url: String): Boolean {
            val trimmed = url.trim()
            if (trimmed.isBlank()) return false
            val parsed = runCatching { java.net.URI(trimmed) }.getOrNull() ?: return false
            return parsed.scheme.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()
        }
    }

    override fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    /**
     * Dispatches an explicit user-triggered command to Termux's documented RunCommandService.
     * Falls back cleanly with clipboard copy and remediation guidance if Termux is missing,
     * from Play Store, lacks RUN_COMMAND permission, or has allow-external-apps disabled.
     */
    override fun dispatchTermuxRunCommand(
        profile: DeviceProfile,
        executableName: String,
        arguments: Array<String>,
        readableCommand: String,
        background: Boolean
    ): TermuxDispatchResult {
        val discovery = profile.termuxDiscovery
        if (!discovery.isTermuxInstalled) {
            copyToClipboard("Termux Command", readableCommand)
            return TermuxDispatchResult.FallbackRequired(
                reason = "Termux is not installed. Command copied to clipboard; install official Termux from F-Droid first.",
                copiedCommand = readableCommand
            )
        }
        if (discovery.sourceClassification == TermuxSourceClassification.GOOGLE_PLAY_DEPRECATED) {
            copyToClipboard("Termux Command", readableCommand)
            return TermuxDispatchResult.FallbackRequired(
                reason = "Google Play Termux build detected. Install F-Droid or GitHub Termux before running NetHunter Rootless.",
                copiedCommand = readableCommand
            )
        }
        if (!discovery.isRunCommandServiceResolved) {
            copyToClipboard("Termux Command", readableCommand)
            launchTermux()
            return TermuxDispatchResult.FallbackRequired(
                reason = "Termux RunCommandService not exposed. Command copied and Termux opened—paste to run.",
                copiedCommand = readableCommand
            )
        }
        if (!discovery.isRunCommandPermissionGranted) {
            copyToClipboard("Termux Command", readableCommand)
            launchTermux()
            return TermuxDispatchResult.FallbackRequired(
                reason = "com.termux.permission.RUN_COMMAND not granted. Command copied and Termux opened—grant permission or paste manually.",
                copiedCommand = readableCommand
            )
        }

        val intent = Intent(TermuxIntentConstants.ACTION_RUN_COMMAND).apply {
            setClassName(PackageIds.TERMUX, TermuxIntentConstants.SERVICE_CLASS)
            putExtra(
                TermuxIntentConstants.EXTRA_COMMAND_PATH,
                "${TermuxIntentConstants.TERMUX_BIN_PREFIX}/$executableName"
            )
            putExtra(TermuxIntentConstants.EXTRA_ARGUMENTS, arguments)
            putExtra(TermuxIntentConstants.EXTRA_WORKDIR, TermuxIntentConstants.TERMUX_HOME)
            putExtra(TermuxIntentConstants.EXTRA_BACKGROUND, background)
        }

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && background) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            TermuxDispatchResult.Dispatched(
                "Dispatched '$readableCommand' to Termux. Confirm 'allow-external-apps=true' in ~/.termux/termux.properties if Termux ignores external intents."
            )
        } catch (sec: SecurityException) {
            copyToClipboard("Termux Command", readableCommand)
            TermuxDispatchResult.FallbackRequired(
                reason = "SecurityException dispatching to Termux (${sec.message}). Command copied; enable allow-external-apps=true in ~/.termux/termux.properties.",
                copiedCommand = readableCommand
            )
        } catch (ex: Exception) {
            copyToClipboard("Termux Command", readableCommand)
            launchTermux()
            TermuxDispatchResult.FallbackRequired(
                reason = "Could not invoke Termux service directly (${ex.javaClass.simpleName}). Command copied and Termux launched.",
                copiedCommand = readableCommand
            )
        }
    }

    override fun executeSafeConsoleCommand(rawInput: String, profile: DeviceProfile): TerminalEntry {
        val cmd = rawInput.trim()
        val now = System.nanoTime()

        return when {
            cmd.isBlank() -> TerminalEntry(now, "", "")
            cmd == "help" -> TerminalEntry(
                id = now,
                command = cmd,
                output = """
                    TAWFIQ Safe Console Commands:
                      help                 Show supported local inspection commands
                      uname -a             Show Android kernel & ABI metadata
                      df -h                Show Android internal /data storage stats
                      free -m              Show Android RAM summary
                      termux-status        Show Termux discovery, installer origin & permissions
                      kali-cmds            Show official Kali NetHunter Rootless commands
                      clear                Clear terminal output buffer

                    Note: Kali ELF binaries run inside Termux PRoot (com.termux), never directly inside TAWFIQ's APK sandbox.
                """.trimIndent()
            )
            cmd == "uname -a" -> TerminalEntry(
                id = now,
                command = cmd,
                output = "Linux ${profile.codename} ${profile.kernelVersion} ${profile.cpuAbi} Android/${profile.androidRelease}"
            )
            cmd == "df -h" -> TerminalEntry(
                id = now,
                command = cmd,
                output = "Filesystem: /data  |  Total: ${profile.totalStorageMb} MB  |  Free: ${profile.freeStorageMb} MB"
            )
            cmd == "free -m" -> TerminalEntry(
                id = now,
                command = cmd,
                output = "MemTotal: ${profile.totalRamMb} MB  |  MemAvailable: ${profile.availableRamMb} MB"
            )
            cmd == "termux-status" -> {
                val td = profile.termuxDiscovery
                TerminalEntry(
                    id = now,
                    command = cmd,
                    output = buildString {
                        appendLine("Termux (${PackageIds.TERMUX}): ${if (td.isTermuxInstalled) "INSTALLED v${td.versionName ?: "?"}" else "MISSING"}")
                        appendLine("Installer Origin: ${td.sourceClassification.name} (${td.installerPackage ?: "sideload/none"})")
                        appendLine("RunCommandService: ${if (td.isRunCommandServiceResolved) "RESOLVED" else "UNAVAILABLE"} | RUN_COMMAND perm: ${if (td.isRunCommandPermissionGranted) "GRANTED" else "NOT GRANTED"}")
                        appendLine("Termux:API: ${if (td.isTermuxApiInstalled) "YES" else "NO"} | Termux:X11: ${if (td.isTermuxX11Installed) "YES" else "NO"}")
                        append("NetHunter KeX (${PackageIds.NETHUNTER_KEX}): ${if (td.isNetHunterKexInstalled) "INSTALLED" else "NOT INSTALLED"}")
                    }
                )
            }
            cmd == "kali-cmds" -> TerminalEntry(
                id = now,
                command = cmd,
                output = """
                    Official Kali NetHunter Rootless commands (inside Termux):
                      nethunter             Start Kali CLI as user kali
                      nethunter -r          Start Kali CLI as PRoot root
                      nethunter kex passwd  Configure KeX VNC password (first run)
                      nethunter kex &       Start XFCE KeX session
                      nethunter kex status  Check running KeX session & port
                      nethunter kex stop    Stop KeX VNC session
                      nethunter -r kex &    Start KeX as PRoot root
                """.trimIndent()
            )
            else -> TerminalEntry(
                id = now,
                command = cmd,
                output = "TAWFIQ does not execute arbitrary Linux binaries inside the Android APK sandbox. Copy this command or dispatch it to Termux (`nethunter`).",
                isWarning = true
            )
        }
    }
}
