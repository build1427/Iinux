#!/usr/bin/env bash
set -euo pipefail

# TAWFIQ Mobile Linux OS — Read-Only Modem, SIM, Band, GNSS & Thermal Telemetry Probe
# Inspects native Linux subsystems (ModemManager, libqmi, UPower, thermal sysfs).
# Never flashes baseband firmware and never modifies NVRAM/IMEI partitions.

MODE="${1:---summary}"

echo "=== TAWFIQ Linux Smartphone Hardware Probe ($MODE) ==="

if command -v mmcli >/dev/null 2>&1; then
  echo "[ModemManager] Detecting QMI / MBIM cellular modems..."
  mmcli -L || echo "No active ModemManager baseband found."
else
  echo "[ModemManager] mmcli not installed in current host environment."
fi

if command -v qmicli >/dev/null 2>&1; then
  echo "[libqmi] QRTR QMI service available for SIM UIM & GNSS LOC queries."
else
  echo "[libqmi] qmicli unavailable."
fi

if command -v upower >/dev/null 2>&1; then
  echo "[UPower] Battery / charger sysfs status available."
fi

if [[ -d /sys/class/thermal ]]; then
  echo "[Thermal] Thermal sysfs zones present."
fi
