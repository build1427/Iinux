# TAWFIQ Installation & Setup Guide

## 1. Host Requirements (Smartphone)
- **Android Version**: Android 8.0 (API 26) or higher (`targetSdk 35`).
- **Architecture**: `arm64-v8a` recommended (also supports `armeabi-v7a` and `x86_64` for PRoot).
- **Free Internal Storage**:
  - Kali NetHunter Rootless Nano: minimum **2.5 GB** free
  - Kali NetHunter Rootless Full + XFCE Desktop: **8–12 GB** recommended
- **Companion Apps (Mode A)**:
  - **Termux** (`com.termux`) installed from **F-Droid** or **GitHub Releases** (do *not* use the deprecated Google Play Store build).
  - **NetHunter KeX** (`com.offsec.nethunter.kex`) from `https://store.nethunter.com/` if using the XFCE graphical desktop.

## 2. Installing TAWFIQ APK
1. Build or obtain the compiled `app-debug.apk` or signed `app-release.apk`.
2. Transfer the APK to your Android smartphone or install via ADB:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
3. Launch **TAWFIQ** from your app drawer.

## 3. Setting Up Mode A (Rootless Kali Linux)
1. On the TAWFIQ Dashboard, confirm **Mode A: Rootless** is selected.
2. Tap **2. Install Kali** -> **Check & Prepare**.
3. If Termux is missing, tap **Install Termux** to open the official F-Droid page.
4. Once Termux is installed, copy the official commands shown in TAWFIQ:
   ```bash
   pkg update && pkg upgrade -y && pkg install -y wget && termux-setup-storage
   wget -O install-nethunter-termux https://offs.ec/2MceZWr
   chmod +x install-nethunter-termux && ./install-nethunter-termux
   ```
5. After installation finishes inside Termux, tap **Mark Installed** in TAWFIQ to track state and storage footprint locally.

## 4. Setting Up XFCE Graphical Desktop (KeX)
1. Open **4. Open Linux Desktop** in TAWFIQ.
2. Choose your target resolution (e.g., `1280x720` or `1920x1080`).
3. Inside Termux, initialize KeX:
   ```bash
   nethunter kex passwd
   nethunter kex &
   ```
4. Tap **Open NetHunter KeX** in TAWFIQ and connect to `127.0.0.1:5901` using the password you set.
