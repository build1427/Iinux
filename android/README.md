# TAWFIQ (v1.0.0)

**TAWFIQ** is a two-product ecosystem separating Android-hosted Linux management from native mobile Linux OS porting:

1. **TAWFIQ Android App (`/android`)**: A production-oriented Android application built with **Kotlin**, **Jetpack Compose**, **MVVM + Clean Architecture**, **Room**, **DataStore**, and **WorkManager**. It safely manages and launches supported **Kali Linux** environments inside Android (Rootless via Termux/KeX and read-only Rooted NetHunter diagnostics) while keeping Android as the host operating system.
2. **TAWFIQ Mobile Linux OS (`/mobile-os`)**: A native smartphone-oriented mobile Linux operating system architecture inspired by **Phosh** and **Ubuntu Touch**, strictly for verified hardware with a device-specific Linux kernel, `.dtb`, and hardware driver parity. Keep Android recoverable until a complete port is verified for your exact codename.

> **Engineering & Safety Principle:** The TAWFIQ Android App is NOT a native Linux OS and never claims an APK can universally replace Android. TAWFIQ never bundles root exploits, never modifies boot/recovery/vendor partitions, and never silently executes remote scripts.

---

## Core Operating Modes (TAWFIQ Android App)

1. **Mode A: Rootless Kali Linux (Default)**
   - Works on non-rooted Android 8.0+ devices (`minSdk 26`, `targetSdk 35`).
   - Integrates with the official **Kali NetHunter Rootless** workflow via **Termux (`com.termux`)** and **NetHunter KeX (`com.offsec.nethunter.kex`)**.
   - Checks Termux availability, network status, CPU ABI, and free internal storage before guiding setup.
   - Supports XFCE graphical sessions over local VNC (`127.0.0.1:5901`).

2. **Mode B: Rooted Kali Linux**
   - Uses strictly **read-only** probes (`su` path inspection, Magisk/KernelSU package visibility) without invoking `su` or installing root exploits.
   - Separates generic **NetHunter Lite** (Magisk + Kali chroot) from **device-specific NetHunter kernels** required for monitor mode, packet injection, and USB HID.

3. **Mode C: Full Linux Operating System / Native OS Porting**
   - Collects manufacturer, model, exact `Build.DEVICE` codename, SoC, CPU ABI, kernel string, and read-only bootloader flags.
   - Enforces exact codename matching against curated official **Kali NetHunter**, **postmarketOS**, and **Ubuntu Touch** device entries.
   - Explicitly rejects treating a generic Kali rootfs tarball as a bootable Android replacement.
   - Blocks destructive flashing guidance via `DestructiveActionGate` unless exact device identity, official HTTPS provenance, 64-character SHA-256 verification, backup checklist confirmation, and explicit user confirmation all pass.

---

## Project Structure

```text
android/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle/libs.versions.toml
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── res/ (adaptive icons, colors, strings, themes, backup rules)
│       │   └── java/com/tawfiq/
│       │       ├── app/           # TawfiqApplication, AppContainer, MainActivity, NavHost
│       │       ├── core/          # Dispatchers, AppResult, OfficialSources, PackageIds
│       │       ├── dashboard/     # DashboardScreen, TawfiqViewModel
│       │       ├── device/        # AndroidDeviceInspector, DeviceProfile
│       │       ├── compatibility/ # CompatibilityEngine, KnownDevicesCatalog, CompatibilityScreen
│       │       ├── linux/         # Room DB, LinuxEnvironmentRepository, WorkManager, LinuxManagerScreen
│       │       ├── terminal/      # TermuxBridge, TerminalScreen
│       │       ├── desktop/       # KexDesktopManager, DesktopScreen
│       │       ├── monitor/       # SystemMonitorScreen
│       │       ├── storage/       # StorageAccessManager (SAF), FileManagerScreen
│       │       ├── security/      # DestructiveActionGate, IntegrityVerifier
│       │       ├── settings/      # DataStoreSettingsRepository, SettingsScreen
│       │       └── ui/theme/      # TawfiqTheme (dark charcoal + cyan/blue accents)
│       ├── test/                  # JVM unit tests (Compatibility, Repo, Security, ViewModel)
│       └── androidTest/           # Compose UI & navigation instrumentation tests
└── docs/
    ├── INSTALLATION.md
    ├── APK_BUILD_AND_RELEASE.md
    ├── ARCHITECTURE.md
    └── TROUBLESHOOTING.md
```

---

## Quick Start

1. Open the `android/` directory in **Android Studio Ladybug (2024.2+) or newer** with **JDK 17** and **Android SDK 35**.
2. Sync Gradle (`./gradlew tasks`).
3. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
4. Build debug APK:
   ```bash
   ./gradlew assembleDebug
   ```

See `docs/APK_BUILD_AND_RELEASE.md` for signed release APK/AAB instructions and `docs/TROUBLESHOOTING.md` for common Termux/Android 12+ issues.
