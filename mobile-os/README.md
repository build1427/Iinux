# TAWFIQ Mobile Linux OS

**TAWFIQ Mobile Linux OS** is a smartphone-oriented native mobile Linux operating system target designed around a **Phosh / Wayland** and **Ubuntu Touch**-inspired touch-first shell for specifically supported hardware.

> **Product Separation Policy:**
> - **TAWFIQ Android App** (`/android`): Manages and launches Kali Linux environments **inside Android** (Mode A Rootless via Termux/KeX, Mode B Rooted diagnostics, Mode C hardware research). An Android APK is **not** a native Linux operating system.
> - **TAWFIQ Mobile Linux OS** (`/mobile-os`): A native mobile Linux operating system using a **device-specific Linux kernel**, matching **Device Tree Blobs (`.dtb`)**, and **verified hardware drivers** on unlocked, documented target hardware only. Keep Android intact and recoverable until a complete, compatible port for your exact device codename has been verified.

---

## Mobile-First Architecture (No Desktop Clutter)

TAWFIQ Mobile Linux OS replaces conventional desktop windows and taskbars with a thumb-ergonomic smartphone shell:

1. **Full-Screen Mobile Home Screen** — Edge-to-edge Phosh-style surface with clock, hardware readiness cards, and pinned mobile widgets.
2. **Touch-Optimized Application Launcher** — Searchable portrait/landscape icon grid with 48dp+ touch targets and running-app overview carousel.
3. **Mobile Notification Panel** — Pull-down shade for `systemd`, `apt`, battery/thermal, and security alerts.
4. **Quick Settings Panel** — Instant toggles for Wi-Fi (`NetworkManager`), Bluetooth (`BlueZ`), Screen Rotation Lock (`iio-sensor-proxy`), Power Profile (`power-profiles-daemon`), Display Brightness, and USB OTG status.
5. **Gesture-Based Navigation** — Bottom home-bar gesture to summon the App Overview / Home screen, top-edge pull for Notification & Quick Settings shade, and swipe-away app cards.
6. **Linux Application Management** — Touch-first `apt` / package interface for Kali metapackages and mobile Wayland utilities.
7. **Mobile Terminal** — Phosh terminal (`kgx` / VTE-compatible layout) with thumb-reachable soft toolbar keys (`Ctrl`, `Tab`, `Esc`, `/`, `-`, `|`, arrow history).
8. **Integrated Kali Security Tools** — Mobile-adapted wrappers for `nmap`, `tshark`, `iw`/`airmon-ng`, `ss`/`netstat`, and `openssh`, gated strictly by verified kernel & driver support.
9. **Linux File Manager** — Touch browser across `/home/tawfiq`, `/etc`, `/boot`, `/lib/modules`, and `/mnt/android-backup` with POSIX mode visibility.
10. **Mobile System Settings** — Hardware kernel inspection, network/driver diagnostics, user security, and display scaling.
11. **Battery & Power Management** — `UPower` telemetry, thermal throttling readouts, and `powersave` / `balanced` / `performance` governor profiles.
12. **Wi-Fi & Bluetooth Integration** — Bound to actual kernel driver state (`ath10k_snoc`, `wcn3990`, `hci_qca`); clearly reports unsupported blobs rather than fabricating radios.
13. **Mobile Display & Screen Rotation** — Native portrait/landscape orientation switching and fractional scaling (`100%`, `125%`, `150%`) via `phoc`.
14. **Secure User & Permission Management** — Non-root primary user `tawfiq`, explicit `sudo` policy, AppArmor tool confinement, SSH hardening, and `ufw` firewall defaults.
15. **Recovery & Backup Interface** — Android original OS retention verification, A/B slot inspection, `persist` / `modemst1` / `modemst2` / `efs` partition backup checks, and stock fastboot rollback commands.

---

## Directory Layout

```text
mobile-os/
├── README.md
├── devices/
│   └── supported-targets.json     # Exact-codename hardware & driver compatibility matrix
├── phosh/
│   └── phoc.ini                   # Wayland compositor layout, DSI-1 output, scaling & rotation
├── systemd/
│   └── tawfiq-shell.service       # Phosh + NetworkManager + UPower + ModemManager session unit
├── security/
│   ├── sudoers-tawfiq             # Least-privilege mobile user sudoers policy
│   └── apparmor-tawfiq-tools      # AppArmor confinement profile for Kali diagnostic wrappers
└── recovery/
    └── backup-and-rollback.sh     # Non-destructive partition backup audit & Android rollback helper
```
