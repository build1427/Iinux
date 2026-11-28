package com.tawfiq.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.tawfiq.compatibility.CompatibilityEngine
import com.tawfiq.core.DefaultDispatchersProvider
import com.tawfiq.core.DispatchersProvider
import com.tawfiq.desktop.KexDesktopManager
import com.tawfiq.device.AndroidDeviceInspector
import com.tawfiq.device.DeviceInspector
import com.tawfiq.linux.LinuxEnvironmentRepository
import com.tawfiq.linux.TawfiqDatabase
import com.tawfiq.nativeos.NativeLinuxResearchEngine
import com.tawfiq.rooted.RootedCompatibilityEvaluator
import com.tawfiq.settings.DataStoreSettingsRepository
import com.tawfiq.settings.SettingsStore
import com.tawfiq.storage.StorageAccessManager
import com.tawfiq.terminal.TermuxBridge

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val dispatchers: DispatchersProvider = DefaultDispatchersProvider()

    val database: TawfiqDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            TawfiqDatabase::class.java,
            "tawfiq.db"
        ).fallbackToDestructiveMigration().build()
    }

    val workManager: WorkManager by lazy {
        WorkManager.getInstance(appContext)
    }

    val deviceInspector: DeviceInspector by lazy {
        AndroidDeviceInspector(appContext)
    }

    val compatibilityEngine: CompatibilityEngine by lazy {
        CompatibilityEngine()
    }

    val rootedCompatibilityEvaluator: RootedCompatibilityEvaluator by lazy {
        RootedCompatibilityEvaluator()
    }

    val nativeOsResearchEngine: NativeLinuxResearchEngine by lazy {
        NativeLinuxResearchEngine()
    }

    val environmentRepository: LinuxEnvironmentRepository by lazy {
        LinuxEnvironmentRepository(
            dao = database.linuxEnvironmentDao(),
            workManager = workManager
        )
    }

    val settingsRepository: SettingsStore by lazy {
        DataStoreSettingsRepository(appContext)
    }

    val termuxBridge: TermuxBridge by lazy {
        TermuxBridge(appContext)
    }

    val kexDesktopManager: KexDesktopManager by lazy {
        KexDesktopManager(appContext)
    }

    val storageAccessManager: StorageAccessManager by lazy {
        StorageAccessManager(appContext)
    }
}

class TawfiqApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
