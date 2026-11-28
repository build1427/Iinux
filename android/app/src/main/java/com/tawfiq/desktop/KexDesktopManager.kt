package com.tawfiq.desktop

import android.content.Context
import android.content.Intent
import com.tawfiq.core.PackageIds

data class KexDesktopConfig(
    val desktopEnvironment: String = "XFCE4 (Kali NetHunter Default)",
    val resolution: String = "1280x720",
    val vncHost: String = "127.0.0.1",
    val vncPort: Int = 5901,
    val runAsRootInProot: Boolean = false
)

interface DesktopLauncher {
    fun launchKexClient(): Boolean
}

class KexDesktopManager(
    private val context: Context
) : DesktopLauncher {
    val supportedResolutions = listOf(
        "1280x720",
        "1600x900",
        "1920x1080",
        "2400x1080"
    )

    override fun launchKexClient(): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(PackageIds.NETHUNTER_KEX)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun passwordSetupCommand(asRoot: Boolean = false): String =
        if (asRoot) "nethunter -r kex passwd" else "nethunter kex passwd"

    fun startCommand(asRoot: Boolean = false): String =
        if (asRoot) "nethunter -r kex &" else "nethunter kex &"

    fun statusCommand(asRoot: Boolean = false): String =
        if (asRoot) "nethunter -r kex status" else "nethunter kex status"

    fun stopCommand(asRoot: Boolean = false): String =
        if (asRoot) "nethunter -r kex stop" else "nethunter kex stop"

    fun vncGeometryCommand(resolution: String): String =
        "vncserver :1 -geometry $resolution -localhost yes"
}
