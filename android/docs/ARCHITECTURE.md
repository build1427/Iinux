# TAWFIQ Architecture Overview

TAWFIQ follows **MVVM + Clean Architecture** organized into modular feature and infrastructure packages:

- **`com.tawfiq.app`**: Application lifecycle (`TawfiqApplication`), dependency graph (`AppContainer`), `MainActivity`, and Navigation Compose host (`TawfiqRootApp`).
- **`com.tawfiq.core`**: Shared coroutine dispatchers (`DispatchersProvider`), `AppResult`, official documentation constants (`OfficialSources`), and companion package IDs (`PackageIds`).
- **`com.tawfiq.device`**: `AndroidDeviceInspector` implementing read-only Android API telemetry (`Build`, `ActivityManager`, `StatFs`, `ConnectivityManager`, `BatteryManager`, `PowerManager`, `PackageManager`).
- **`com.tawfiq.compatibility`**: `CompatibilityEngine` and `KnownDevicesCatalog` producing 5-tier reports (`FULLY_SUPPORTED`, `PARTIALLY_SUPPORTED`, `EXPERIMENTAL`, `UNSUPPORTED`, `INSUFFICIENT_INFORMATION`) with explicit evidence and limitations.
- **`com.tawfiq.rooted`**: `RootedCompatibilityInspector`, `RootedCompatibilityEvaluator`, and `RootedModuleScreen` providing strictly read-only root/Magisk/SELinux inspection, NetHunter Lite guidance, device-specific kernel signature verification, and external wireless adapter guidance without executing `su` or modifying partitions.
- **`com.tawfiq.nativeos`**: `NativeLinuxResearchEngine` and `NativeOsResearchScreen` evaluating Mode C exact-codename Linux OS replacement research (mainline/Halium kernel availability, bootloader lock prerequisites, `.dtb` device trees, vendor firmware blobs, hardware subsystem support matrix, and partition backup/recovery plans) while rejecting generic Kali rootfs archives as non-bootable.
- **`com.tawfiq.linux`**: Room persistence (`TawfiqDatabase`, `LinuxEnvironmentDao`), `LinuxEnvironmentRepository`, WorkManager verification worker (`EnvironmentVerificationWorker`), and `LinuxManagerScreen`.
- **`com.tawfiq.terminal`**: `TermuxBridge` (`TerminalBridge` interface) providing safe in-app Android inspection commands and explicit Termux launch/clipboard integration.
- **`com.tawfiq.desktop`**: `KexDesktopManager` (`DesktopLauncher` interface) for XFCE + NetHunter KeX VNC configuration.
- **`com.tawfiq.storage`**: `StorageAccessManager` (`StorageManager` interface) using Android's Storage Access Framework (`OpenDocument` / `CreateDocument`) and SHA-256 verification without requesting `MANAGE_EXTERNAL_STORAGE`.
- **`com.tawfiq.security`**: `DestructiveActionGate` and `IntegrityVerifier` enforcing device codename verification, official HTTPS provenance, 64-char SHA-256 matching, and explicit user confirmations.
- **`com.tawfiq.settings`**: Jetpack DataStore preferences (`DataStoreSettingsRepository`) and `SettingsScreen`.
