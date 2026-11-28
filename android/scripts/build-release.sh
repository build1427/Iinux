#!/usr/bin/env bash
set -euo pipefail

# TAWFIQ Reproducible Signed Release APK & AAB Build Script
# Runs unit tests, Android Lint, R8-minified release build, signature verification,
# and SHA-256 checksum manifest generation.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ANDROID_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
OUT_DIR="$ANDROID_DIR/release-artifacts"

cd "$ANDROID_DIR"

echo "==> [1/6] Checking Java 17 & Android SDK toolchain"
if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: 'java' not found in PATH. Install JDK 17 (Temurin or Android Studio JBR 17)." >&2
  exit 1
fi

JAVA_VER="$(java -version 2>&1 | head -n 1)"
echo "Found Java: $JAVA_VER"

if [ -z "${ANDROID_HOME:-}" ] && [ -z "${ANDROID_SDK_ROOT:-}" ]; then
  echo "ERROR: ANDROID_HOME or ANDROID_SDK_ROOT must be set to Android SDK directory." >&2
  exit 1
fi

if [ ! -f "$ANDROID_DIR/gradle/wrapper/gradle-wrapper.jar" ] && ! command -v gradle >/dev/null 2>&1; then
  echo "ERROR: Neither gradle/wrapper/gradle-wrapper.jar nor system 'gradle' was found." >&2
  echo "Run 'gradle wrapper --gradle-version 8.9' or open android/ in Android Studio first." >&2
  exit 1
fi

echo "==> [2/6] Validating release signing environment variables"
: "${TAWFIQ_KEYSTORE_PATH:?Set TAWFIQ_KEYSTORE_PATH to your release keystore path}"
: "${TAWFIQ_KEYSTORE_PASSWORD:?Set TAWFIQ_KEYSTORE_PASSWORD}"
: "${TAWFIQ_KEY_ALIAS:?Set TAWFIQ_KEY_ALIAS}"
: "${TAWFIQ_KEY_PASSWORD:?Set TAWFIQ_KEY_PASSWORD}"

if [ ! -f "$TAWFIQ_KEYSTORE_PATH" ]; then
  echo "ERROR: Keystore file not found at $TAWFIQ_KEYSTORE_PATH" >&2
  exit 1
fi

echo "==> [3/6] Running JVM unit tests and Android Lint"
./gradlew --no-daemon clean testDebugUnitTest lintRelease

echo "==> [4/6] Building R8-minified signed Release APK and AAB"
./gradlew --no-daemon assembleRelease bundleRelease

APK_PATH="$ANDROID_DIR/app/build/outputs/apk/release/app-release.apk"
AAB_PATH="$ANDROID_DIR/app/build/outputs/bundle/release/app-release.aab"
MAPPING_PATH="$ANDROID_DIR/app/build/outputs/mapping/release/mapping.txt"

if [ ! -f "$APK_PATH" ]; then
  echo "ERROR: Expected signed APK missing at $APK_PATH" >&2
  exit 1
fi

echo "==> [5/6] Verifying APK signature"
if command -v apksigner >/dev/null 2>&1; then
  apksigner verify --verbose --print-certs "$APK_PATH"
else
  SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT}}"
  APKSIGNER_BIN="$(find "$SDK_DIR/build-tools" -name apksigner 2>/dev/null | sort -V | tail -n 1 || true)"
  if [ -n "$APKSIGNER_BIN" ]; then
    "$APKSIGNER_BIN" verify --verbose --print-certs "$APK_PATH"
  else
    echo "WARNING: apksigner binary not found in PATH or \$ANDROID_HOME/build-tools; verify signature manually." >&2
  fi
fi

echo "==> [6/6] Archiving artifacts and generating SHA-256 manifest"
mkdir -p "$OUT_DIR"
cp "$APK_PATH" "$OUT_DIR/tawfiq-v1.0.0-release.apk"
if [ -f "$AAB_PATH" ]; then
  cp "$AAB_PATH" "$OUT_DIR/tawfiq-v1.0.0-release.aab"
fi
if [ -f "$MAPPING_PATH" ]; then
  cp "$MAPPING_PATH" "$OUT_DIR/tawfiq-v1.0.0-r8-mapping.txt"
fi

(
  cd "$OUT_DIR"
  sha256sum tawfiq-v1.0.0-release.apk \
    $( [ -f tawfiq-v1.0.0-release.aab ] && echo tawfiq-v1.0.0-release.aab ) \
    $( [ -f tawfiq-v1.0.0-r8-mapping.txt ] && echo tawfiq-v1.0.0-r8-mapping.txt ) \
    > SHA256SUMS.txt
)

echo "Release build complete. Artifacts stored in: $OUT_DIR"
cat "$OUT_DIR/SHA256SUMS.txt"
