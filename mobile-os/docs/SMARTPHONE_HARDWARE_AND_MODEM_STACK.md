# TAWFIQ Mobile Linux OS — Smartphone Hardware, Modem & Driver Architecture

**Engineering Rule:** Never assume Android vendor drivers or Hardware Abstraction Layers (HALs) are directly compatible with mainline Linux. Android uses Binder/HIDL/AIDL userspace daemons (`rild`, `Camera2 HAL`, `AudioFlinger`, `Gralloc/HWC`, `BiometricPrompt`) compiled against proprietary vendor blobs. Native Linux ports must use either:
1. **Mainline Linux kernel drivers** (`qrtr`, `libqmi`, `ModemManager`, `Freedreno`, `PipeWire + ALSA UCM2`, `libcamera`), OR
2. **Halium / libhybris** wrapping a downstream Android kernel specifically ported for that exact codename (e.g., Ubuntu Touch on `beryllium` / `sargo`).

---

## 1. Linux Cellular Modem Stack (`ModemManager`, `QRTR`, `libqmi`)

- **Transport**: Qualcomm SoCs (`sdm845`, `sm8150`) expose baseband IPC over the Linux kernel `qrtr` (Qualcomm IPC Router) and `qcom_q6v5_mss` remoteproc DSP loader rather than Android `/dev/smd*` Binder RIL sockets.
- **Userspace Control**: `ModemManager` communicates via `libqmi` / `libmbim` for UIM SIM detection (`qmicli --uim-get-card-status`), bearer PDP/4G LTE setup (`rmnet`), SMS DBus messaging (`mmcli --messaging-list-sms`), and GNSS location (`QMI LOC`).
- **Voice / VoLTE Reality**: Standard 2G/3G circuit-switched voice works via `calls` + `ModemManager` where carriers still operate CS fallback. **VoLTE / IMS** depends on carrier-specific IMS provisioning and proprietary Android IMS daemons; it is **Partially supported** or **Unsupported** on most mainline builds.

## 2. Camera & ISP (`libcamera`, `qcom-camss`, `V4L2`)

- Modern smartphone camera systems offload autofocus, OIS, HDR multi-frame fusion, and Bayer demosaicing to closed Hexagon DSPs and proprietary Spectra ISP tuning libraries inside Android's Camera2 HAL.
- On mainline Linux, `qcom-camss` + `libcamera` provides **Experimental** raw/basic capture on select SDM845 sensors, while motorized pop-up cameras (`guacamole`) and Spectra ISP tuning remain **Unsupported**.

## 3. Audio Hardware (`PipeWire`, `ALSA UCM2`, `q6asm`)

- Smartphone audio requires strict routing profiles switching between earpiece receiver, bottom speakerphone, 3.5mm/USB-C DAC, and active call echo-cancellation paths (`VoiceCall` verb in **ALSA UCM2**).
- `PipeWire` coordinates media and telephony streams using board-specific UCM2 configuration files; missing call-mode UCM verbs cause silent earpiece audio even when music playback works.

## 4. GPU Acceleration & Display (`Freedreno`, `DRM/KMS`, `iio-sensor-proxy`)

- Mainline Qualcomm ports use the open-source **Freedreno (`msm`)** kernel DRM/KMS + Mesa user-space driver paired with signed Adreno zap firmware (`a630_zap.mbn`), replacing Android `SurfaceFlinger` and `Gralloc`.
- Exact board Device Tree Blobs (`.dtb`) and panel variant detection (such as Tianma vs. EBBG on `beryllium`) are mandatory so the DSI panel initializes and accelerometer rotation works via `iio-sensor-proxy`.

## 5. Power Management, Charging, Encryption & Biometrics

- **Battery & Thermal**: `UPower` reads PMIC (`pmi8998`) fuel-gauge sysfs nodes, while kernel `thermal_zone` governors replace Android `thermal-engine`. Deep-sleep (`S2idle`) idle power draw and proprietary fast charging (Dash/Warp/QC4+) must be evaluated per device before replacing Android.
- **Security & Biometrics**: Screen locking runs natively in Phosh (`phosh-lockscreen`) backed by **LUKS2 / dm-crypt** full-disk encryption. Under-display optical and TrustZone-bound SPI fingerprint sensors generally remain **Unsupported** on mainline Linux due to encrypted Trusted Application protocols.

---

## Essential Smartphone Priority Gate

TAWFIQ prioritizes **Voice Calls, SIM, SMS, Mobile Data, Camera, Audio, and Battery/Thermal stability** ahead of penetration-testing or Kali security tools. Android MUST remain the recoverable host OS until essential smartphone functionality is verified or the user explicitly accepts documented hardware gaps for their exact codename.
