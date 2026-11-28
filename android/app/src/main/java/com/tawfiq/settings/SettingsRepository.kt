package com.tawfiq.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tawfiq.linux.DistroType
import com.tawfiq.linux.OperatingMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tawfiqDataStore by preferencesDataStore(name = "tawfiq_settings")

enum class ThemePreference(val label: String) {
    DARK_CYBER("Dark Charcoal (Default)"),
    HIGH_CONTRAST_DARK("High-Contrast Dark"),
    LIGHT_ENGINEERING("Light Engineering")
}

data class AppSettings(
    val theme: ThemePreference = ThemePreference.DARK_CYBER,
    val defaultMode: OperatingMode = OperatingMode.ROOTLESS_KALI,
    val preferredDistro: DistroType = DistroType.KALI_LINUX,
    val preferExternalStorageNotice: Boolean = false,
    val terminalFontSizeSp: Int = 13,
    val terminalKeepScreenAwake: Boolean = true,
    val desktopResolution: String = "1280x720",
    val desktopPort: Int = 5901,
    val notificationsEnabled: Boolean = true
)

interface SettingsStore {
    val settingsFlow: Flow<AppSettings>
    suspend fun updateSettings(transform: (AppSettings) -> AppSettings)
    suspend fun resetDefaults()
}

class DataStoreSettingsRepository(
    private val context: Context
) : SettingsStore {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val DEFAULT_MODE = stringPreferencesKey("default_mode")
        val PREFERRED_DISTRO = stringPreferencesKey("preferred_distro")
        val STORAGE_NOTICE = booleanPreferencesKey("storage_notice")
        val TERMINAL_FONT_SP = intPreferencesKey("terminal_font_sp")
        val TERMINAL_AWAKE = booleanPreferencesKey("terminal_awake")
        val DESKTOP_RES = stringPreferencesKey("desktop_res")
        val DESKTOP_PORT = intPreferencesKey("desktop_port")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
    }

    override val settingsFlow: Flow<AppSettings> = context.tawfiqDataStore.data.map { prefs ->
        AppSettings(
            theme = prefs[Keys.THEME]?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
                ?: ThemePreference.DARK_CYBER,
            defaultMode = prefs[Keys.DEFAULT_MODE]?.let { runCatching { OperatingMode.valueOf(it) }.getOrNull() }
                ?: OperatingMode.ROOTLESS_KALI,
            preferredDistro = prefs[Keys.PREFERRED_DISTRO]?.let { runCatching { DistroType.valueOf(it) }.getOrNull() }
                ?: DistroType.KALI_LINUX,
            preferExternalStorageNotice = prefs[Keys.STORAGE_NOTICE] ?: false,
            terminalFontSizeSp = prefs[Keys.TERMINAL_FONT_SP] ?: 13,
            terminalKeepScreenAwake = prefs[Keys.TERMINAL_AWAKE] ?: true,
            desktopResolution = prefs[Keys.DESKTOP_RES] ?: "1280x720",
            desktopPort = prefs[Keys.DESKTOP_PORT] ?: 5901,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true
        )
    }

    override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.tawfiqDataStore.edit { prefs ->
            val current = AppSettings(
                theme = prefs[Keys.THEME]?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
                    ?: ThemePreference.DARK_CYBER,
                defaultMode = prefs[Keys.DEFAULT_MODE]?.let { runCatching { OperatingMode.valueOf(it) }.getOrNull() }
                    ?: OperatingMode.ROOTLESS_KALI,
                preferredDistro = prefs[Keys.PREFERRED_DISTRO]?.let { runCatching { DistroType.valueOf(it) }.getOrNull() }
                    ?: DistroType.KALI_LINUX,
                preferExternalStorageNotice = prefs[Keys.STORAGE_NOTICE] ?: false,
                terminalFontSizeSp = prefs[Keys.TERMINAL_FONT_SP] ?: 13,
                terminalKeepScreenAwake = prefs[Keys.TERMINAL_AWAKE] ?: true,
                desktopResolution = prefs[Keys.DESKTOP_RES] ?: "1280x720",
                desktopPort = prefs[Keys.DESKTOP_PORT] ?: 5901,
                notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true
            )
            val updated = transform(current)
            prefs[Keys.THEME] = updated.theme.name
            prefs[Keys.DEFAULT_MODE] = updated.defaultMode.name
            prefs[Keys.PREFERRED_DISTRO] = updated.preferredDistro.name
            prefs[Keys.STORAGE_NOTICE] = updated.preferExternalStorageNotice
            prefs[Keys.TERMINAL_FONT_SP] = updated.terminalFontSizeSp
            prefs[Keys.TERMINAL_AWAKE] = updated.terminalKeepScreenAwake
            prefs[Keys.DESKTOP_RES] = updated.desktopResolution
            prefs[Keys.DESKTOP_PORT] = updated.desktopPort
            prefs[Keys.NOTIFICATIONS] = updated.notificationsEnabled
        }
    }

    override suspend fun resetDefaults() {
        context.tawfiqDataStore.edit { it.clear() }
    }
}
