# APK Compilation & Signed Release Build Guide

## Prerequisites
- **JDK**: Java 17 (Temurin or Android Studio embedded JBR 17)
- **Android SDK**: Platform 35 (`android-35`), Build-Tools `35.0.0`
- **Gradle**: Wrapper configured for Gradle 8.9 (`gradle/wrapper/gradle-wrapper.properties`)

> **Environment Note:** If building from a clean checkout without `gradle-wrapper.jar`, open the `android/` folder in Android Studio (which automatically provisions the Gradle wrapper) or run `gradle wrapper --gradle-version 8.9` once locally.

---

## 1. Debug APK Build
From the `android/` directory:
```bash
./gradlew assembleDebug
```
Output APK path:
`app/build/outputs/apk/debug/app-debug.apk`

---

## 2. Running Unit & Instrumentation Tests
Run all JVM unit tests (`CompatibilityEngineTest`, `EnvironmentRepositoryTest`, `SecurityControlsTest`, `TawfiqViewModelTest`):
```bash
./gradlew testDebugUnitTest
```
Run Android instrumentation & Compose UI tests (requires connected device or emulator):
```bash
./gradlew connectedDebugAndroidTest
```

---

## 3. Creating a Release Keystore
Generate an upload/release keystore outside version control:
```bash
keytool -genkeypair -v \
  -keystore ~/tawfiq-release.jks \
  -alias tawfiq_release \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```

---

## 4. Reproducible Signed Release APK & AAB
`app/build.gradle.kts` reads signing credentials from environment variables so secrets are never committed to source control, and strips non-deterministic dependency metadata (`dependenciesInfo`) and `META-INF/*.version` entries for reproducible packaging.

Run the automated release pipeline (unit tests, `lintRelease`, R8-minified APK & AAB build, `apksigner verify`, and SHA-256 manifest generation):
```bash
export TAWFIQ_KEYSTORE_PATH="$HOME/tawfiq-release.jks"
export TAWFIQ_KEYSTORE_PASSWORD="your-keystore-password"
export TAWFIQ_KEY_ALIAS="tawfiq_release"
export TAWFIQ_KEY_PASSWORD="your-key-password"

chmod +x scripts/build-release.sh
./scripts/build-release.sh
```

Or run manually:
```bash
./gradlew --no-daemon clean testDebugUnitTest lintRelease assembleRelease bundleRelease
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```
Outputs archived in `release-artifacts/`:
- Signed APK: `tawfiq-v1.0.0-release.apk`
- Signed App Bundle: `tawfiq-v1.0.0-release.aab`
- R8 Mapping: `tawfiq-v1.0.0-r8-mapping.txt`
- SHA-256 Manifest: `SHA256SUMS.txt`
