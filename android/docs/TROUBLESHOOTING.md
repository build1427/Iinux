# TAWFIQ Troubleshooting Guide

## 1. Termux Not Detected Even Though Installed
- **Cause**: Google Play Store builds of Termux are deprecated and use incompatible signing/package configurations, or Android package visibility queries are missing on older modified ROMs.
- **Fix**: Uninstall Play Store Termux and install the official build from **F-Droid** (`https://f-droid.org/en/packages/com.termux/`) or **Termux GitHub Releases**.

## 2. NetHunter KeX / XFCE Closes Immediately on Android 12+ (`Signal 9` / Phantom Process Killer)
- **Cause**: Android 12+ limits background child processes spawned by Termux (`max_phantom_processes=32`).
- **Fix**: Connect your phone to a PC with ADB enabled and run:
  ```bash
  adb shell "/system/bin/device_config set_sync_disabled_for_tests persistent"
  adb shell "/system/bin/device_config put activity_manager max_phantom_processes 2147483647"
  ```
  On Android 14+, you can also enable **Disable child process restrictions** inside **Developer Options**.

## 3. Rooted Mode Shows "Partially Supported — NetHunter Lite"
- **Cause**: Your device is rooted (e.g., Magisk), but no prebuilt official Kali NetHunter kernel exists for your exact `Build.DEVICE` codename.
- **Fix**: Do **not** flash kernels from a similar model name. Use **NetHunter Lite** (Magisk module + Kali chroot) or connect a supported external OTG USB Wi-Fi adapter where kernel drivers permit.

## 4. Compatibility Engine Reports `INSUFFICIENT INFORMATION` or `UNSUPPORTED` for Mode C
- **Cause**: Most Android phones have locked vendor bootloaders, proprietary modem/GPU blobs, or no mainline Linux kernel/DTB port.
- **Fix**: Keep Android as the host OS and run **Mode A: Rootless Kali Linux**. Never attempt to flash a generic ARM64 Kali rootfs directly onto Android partitions.

## 5. `BootloaderStatus` Shows `UNKNOWN_RESTRICTED`
- **Cause**: Stock Android SELinux policies restrict non-system apps from reading `ro.boot.verifiedbootstate` or `ro.boot.flash.locked`.
- **Fix**: Check bootloader status manually via `fastboot getvar unlocked` from a trusted host PC or inside **Developer Options -> OEM unlocking**.
