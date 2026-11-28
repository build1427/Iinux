package com.tawfiq.core

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

interface DispatchersProvider {
    val main: CoroutineDispatcher
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
}

class DefaultDispatchersProvider : DispatchersProvider {
    override val main: CoroutineDispatcher = Dispatchers.Main
    override val io: CoroutineDispatcher = Dispatchers.IO
    override val default: CoroutineDispatcher = Dispatchers.Default
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val message: String, val cause: Throwable? = null) : AppResult<Nothing>
}

object OfficialSources {
    const val KALI_NETHUNTER_ROOTLESS_DOCS = "https://www.kali.org/docs/nethunter/nethunter-rootless/"
    const val KALI_NETHUNTER_INSTALL_SCRIPT = "https://offs.ec/2MceZWr"
    const val KALI_NETHUNTER_IMAGES = "https://www.kali.org/get-kali/#kali-mobile"
    const val KALI_NETHUNTER_KERNELS_GITLAB = "https://gitlab.com/kalilinux/nethunter/build-scripts/kali-nethunter-kernels"
    const val KALI_NETHUNTER_DEVICES = "https://www.kali.org/docs/nethunter/"
    const val KALI_NETHUNTER_STORE = "https://store.nethunter.com/"
    const val TERMUX_FDROID = "https://f-droid.org/en/packages/com.termux/"
    const val TERMUX_GITHUB_RELEASES = "https://github.com/termux/termux-app/releases"
    const val POSTMARKETOS_DEVICES = "https://wiki.postmarketos.org/wiki/Devices"
    const val UBUNTU_TOUCH_DEVICES = "https://devices.ubuntu-touch.io/"
    const val PROOT_DISTRO_DOCS = "https://github.com/termux/proot-distro"
}

object PackageIds {
    const val TERMUX = "com.termux"
    const val TERMUX_API = "com.termux.api"
    const val TERMUX_X11 = "com.termux.x11"
    const val NETHUNTER = "com.offsec.nethunter"
    const val NETHUNTER_KEX = "com.offsec.nethunter.kex"
    const val MAGISK = "com.topjohnwu.magisk"
    const val PLAY_STORE = "com.android.vending"
    const val FDROID = "org.fdroid.fdroid"
}

object TermuxIntentConstants {
    const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"
    const val SERVICE_CLASS = "com.termux.app.RunCommandService"
    const val PERMISSION_RUN_COMMAND = "com.termux.permission.RUN_COMMAND"
    const val EXTRA_COMMAND_PATH = "com.termux.RUN_COMMAND_PATH"
    const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
    const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
    const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"
    const val TERMUX_BIN_PREFIX = "/data/data/com.termux/files/usr/bin"
    const val TERMUX_HOME = "/data/data/com.termux/files/home"
}
