#!/usr/bin/env bash
set -euo pipefail

# TAWFIQ Mobile Linux OS — Non-Destructive Backup Verification & Android Rollback Guide
# This script inspects backup readiness and prints stock fastboot recovery commands.
# It NEVER automatically unlocks bootloaders, wipes userdata, or flashes partitions.

CODENAME="${1:-}"
BACKUP_DIR="${2:-./tawfiq-android-backups}"

if [[ -z "$CODENAME" ]]; then
  echo "Usage: $0 <exact-device-codename> [backup-dir]"
  echo "Example: $0 enchilada ./backups/enchilada"
  exit 1
fi

case "$CODENAME" in
  enchilada)
    REQUIRED_FILES=("persist.img" "modemst1.bin" "modemst2.bin" "boot_a.img" "dtbo_a.img" "vbmeta_a.img")
    ROLLBACK_NOTE="OnePlus 6 (enchilada): Restore Android stock fastboot ROM + persist/modemst1/modemst2 if switching back from mainline Linux."
    ;;
  beryllium)
    REQUIRED_FILES=("persist.img" "efs.img" "boot.img" "dtbo.img" "vbmeta.img")
    ROLLBACK_NOTE="POCO F1 (beryllium): Flash Xiaomi MiFlash / fastboot stock ROM. Never relock bootloader on non-stock partitions."
    ;;
  guacamole)
    REQUIRED_FILES=("persist.img" "modemst1.bin" "modemst2.bin" "boot_a.img" "dtbo_a.img" "vbmeta_a.img")
    ROLLBACK_NOTE="OnePlus 7 Pro (guacamole): Use build-matched OxygenOS fastboot images or Qualcomm EDL MSM restore tool."
    ;;
  *)
    echo "BLOCKED: Codename '$CODENAME' has NO verified TAWFIQ Mobile Linux OS port."
    echo "Keep Android as your operating system and use TAWFIQ Android App (Mode A Rootless)."
    exit 2
    ;;
esac

echo "=== TAWFIQ Android Recovery & Backup Check ($CODENAME) ==="
echo "$ROLLBACK_NOTE"
echo ""

MISSING=0
for file in "${REQUIRED_FILES[@]}"; do
  target="$BACKUP_DIR/$file"
  if [[ -f "$target" && -s "$target" ]]; then
    sha=$(sha256sum "$target" | awk '{print $1}')
    echo "[OK]      $file (sha256: ${sha:0:16}...)"
  else
    echo "[MISSING] $target"
    MISSING=$((MISSING + 1))
  fi
done

echo ""
if [[ "$MISSING" -gt 0 ]]; then
  echo "STATUS: INCOMPLETE ($MISSING mandatory partition backups missing in $BACKUP_DIR)."
  echo "Do NOT replace Android until every critical calibration/modem backup above is stored off-device."
  exit 3
fi

echo "STATUS: BACKUP FILES PRESENT. Manual Android rollback template (verify exact slot _a/_b before running):"
echo "  fastboot flash boot_a $BACKUP_DIR/boot_a.img"
echo "  fastboot flash dtbo_a $BACKUP_DIR/dtbo_a.img"
echo "  fastboot flash vbmeta_a $BACKUP_DIR/vbmeta_a.img"
echo "  fastboot reboot"
