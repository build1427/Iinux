export type OperatingMode = 'ROOTLESS_KALI' | 'ROOTED_KALI' | 'NATIVE_LINUX_PORT';
export type DistroType = 'KALI_LINUX' | 'UBUNTU' | 'DEBIAN';

export type RootStatus =
  | 'NOT_ROOTED'
  | 'ROOT_BINARIES_DETECTED'
  | 'MAGISK_DETECTED'
  | 'KERNELSU_DETECTED'
  | 'INDETERMINATE';

export type BootloaderStatus =
  | 'LOCKED_OR_VERIFIED_BOOT'
  | 'UNLOCKED'
  | 'UNKNOWN_RESTRICTED';

export type SelinuxReadOnlyState =
  | 'ENFORCING'
  | 'PERMISSIVE'
  | 'RESTRICTED_UNREADABLE';

export type CompatibilityTier =
  | 'FULLY_SUPPORTED'
  | 'PARTIALLY_SUPPORTED'
  | 'EXPERIMENTAL'
  | 'UNSUPPORTED'
  | 'INSUFFICIENT_INFORMATION';

export interface DeviceProfile {
  id: string;
  label: string;
  manufacturer: string;
  model: string;
  codename: string;
  androidRelease: string;
  sdkInt: number;
  cpuAbi: string;
  socInfo: string;
  kernelVersion: string;
  bootloaderStatus: BootloaderStatus;
  bootloaderEvidence: string;
  totalRamMb: number;
  availableRamMb: number;
  totalStorageMb: number;
  freeStorageMb: number;
  rootStatus: RootStatus;
  rootEvidence: string;
  magiskVersionName?: string | null;
  selinuxState?: SelinuxReadOnlyState;
  displayResolution: string;
  isTermuxInstalled: boolean;
  isKexInstalled: boolean;
  isInternetConnected: boolean;
  batteryPercent: number;
  thermalStatus: 'NOMINAL' | 'MODERATE' | 'SEVERE';
}

export interface VerifiedDevicePort {
  codename: string;
  manufacturer: string;
  marketingName: string;
  chipset: string;
  netHunterKernelSupported: boolean;
  netHunterKernelNote: string;
  nativeLinuxOsName: string | null;
  nativeLinuxTier: CompatibilityTier;
  bootRequirements: string[];
  officialDownloadUrl: string;
  kernelRepoUrl: string;
}

export interface ModeCompatibilityReport {
  tier: CompatibilityTier;
  tierLabel: string;
  summary: string;
  evidence: string[];
  limitations: string[];
  recommendedAlternative: string | null;
  matchedEntry: VerifiedDevicePort | null;
}

export interface WirelessAdapterGuidance {
  chipsetFamily: string;
  driverModule: string;
  capabilities: string;
  kernelNote: string;
}

export interface RootedDetails {
  magiskDetected: boolean;
  magiskVersionName: string | null;
  magiskCompatibilityNote: string;
  selinuxState: SelinuxReadOnlyState;
  netHunterLiteSupported: boolean;
  netHunterLiteSummary: string;
  netHunterLiteSteps: string[];
  deviceKernelSupported: boolean;
  deviceKernelSummary: string;
  kernelSignatureDetected: boolean;
  wirelessGuidance: WirelessAdapterGuidance[];
  explicitSafetyWarnings: string[];
}

export type KernelSupportStatus =
  | 'MAINLINE_LINUX'
  | 'DOWNSTREAM_KERNEL_PORT'
  | 'NO_BOOTABLE_LINUX_KERNEL';

export type SubsystemSupportStatus =
  | 'WORKING'
  | 'PARTIAL'
  | 'BROKEN'
  | 'UNVERIFIED';

export interface HardwareSubsystemReport {
  subsystem: string;
  status: SubsystemSupportStatus;
  driverNotes: string;
}

export interface DeviceTreeAndFirmwareSpec {
  dtbRequirement: string;
  bootloaderChain: string;
  partitionLayoutNote: string;
  vendorBlobsNote: string;
}

export interface RecoveryAndRollbackPlan {
  mandatoryBackupPartitions: string[];
  stockFactoryRestoreSource: string;
  recoverySteps: string[];
  emergencyUnbrickNote: string;
}

export type SmartphoneFeatureStatus =
  | 'FULLY_SUPPORTED_TESTED'
  | 'PARTIALLY_SUPPORTED'
  | 'EXPERIMENTAL'
  | 'UNSUPPORTED'
  | 'NOT_YET_VERIFIED';

export const SMARTPHONE_FEATURE_STATUS_LABELS: Record<SmartphoneFeatureStatus, string> = {
  FULLY_SUPPORTED_TESTED: 'Fully supported and tested',
  PARTIALLY_SUPPORTED: 'Partially supported',
  EXPERIMENTAL: 'Experimental',
  UNSUPPORTED: 'Unsupported',
  NOT_YET_VERIFIED: 'Not yet verified',
};

export interface SmartphoneFeatureAssessment {
  id: string;
  feature: string;
  isEssentialPriority: boolean;
  status: SmartphoneFeatureStatus;
  statusLabel: string;
  linuxStack: string;
  driverAndFirmware: string;
  androidIncompatibilityNote: string;
}

export interface LinuxStackInvestigation {
  modemStack: string;
  cameraIspStack: string;
  audioStack: string;
  gpuDisplayStack: string;
  powerThermalStack: string;
  gnssAndEncryptionStack: string;
  androidDriverWarning: string;
}

export interface EssentialSmartphoneGate {
  essentialVerifiedCount: number;
  essentialTotalCount: number;
  allEssentialVerified: boolean;
  documentedGaps: string[];
  replacementAllowedOnlyWithExplicitAck: boolean;
  policyStatement: string;
}

export interface NativeOsResearchReport {
  exactCodename: string;
  deviceDisplayName: string;
  isVerifiedNativePort: boolean;
  kaliBootableClaimAllowed: boolean;
  compatibilityTier: CompatibilityTier;
  portName: string | null;
  kernelStatus: KernelSupportStatus;
  kernelSummary: string;
  bootloaderAnalysis: string;
  bootloaderPrerequisites: string[];
  deviceTreeAndVendor: DeviceTreeAndFirmwareSpec;
  hardwareMatrix: HardwareSubsystemReport[];
  smartphoneMatrix: SmartphoneFeatureAssessment[];
  linuxStackInvestigation: LinuxStackInvestigation;
  essentialGate: EssentialSmartphoneGate;
  recoveryPlan: RecoveryAndRollbackPlan;
  officialSources: { label: string; url: string }[];
  safetyBoundaries: string[];
}

export interface FullCompatibilityAssessment {
  codename: string;
  rootlessKali: ModeCompatibilityReport;
  rootedNetHunter: ModeCompatibilityReport;
  nativeLinuxOs: ModeCompatibilityReport;
  rootedDetails: RootedDetails;
  nativeResearch: NativeOsResearchReport;
}

export const TIER_LABELS: Record<CompatibilityTier, string> = {
  FULLY_SUPPORTED: 'A. FULLY SUPPORTED',
  PARTIALLY_SUPPORTED: 'B. PARTIALLY SUPPORTED',
  EXPERIMENTAL: 'C. EXPERIMENTAL',
  UNSUPPORTED: 'D. UNSUPPORTED',
  INSUFFICIENT_INFORMATION: 'E. INSUFFICIENT INFORMATION',
};

export const KNOWN_DEVICES_CATALOG: VerifiedDevicePort[] = [
  {
    codename: 'guacamole',
    manufacturer: 'OnePlus',
    marketingName: 'OnePlus 7 Pro',
    chipset: 'Qualcomm Snapdragon 855 (SM8150)',
    netHunterKernelSupported: true,
    netHunterKernelNote:
      'Official Kali NetHunter kernel image maintained for OxygenOS / LineageOS builds with external Wi-Fi adapter and USB HID patches.',
    nativeLinuxOsName: 'postmarketOS (Testing) / Kali NetHunter Full',
    nativeLinuxTier: 'EXPERIMENTAL',
    bootRequirements: [
      'Unlocked bootloader (OEM unlock + fastboot oem unlock)',
      'Matching Android vendor & vbmeta firmware partition',
      'Exact build-matched boot/recovery image and TWRP',
      'Full persist, EFS, and userdata backup before flashing',
    ],
    officialDownloadUrl: 'https://www.kali.org/get-kali/#kali-mobile',
    kernelRepoUrl: 'https://gitlab.com/kalilinux/nethunter/build-scripts/kali-nethunter-kernels',
  },
  {
    codename: 'enchilada',
    manufacturer: 'OnePlus',
    marketingName: 'OnePlus 6',
    chipset: 'Qualcomm Snapdragon 845 (SDM845)',
    netHunterKernelSupported: true,
    netHunterKernelNote: 'Verified Kali NetHunter kernel and mainline Linux SDM845 support.',
    nativeLinuxOsName: 'postmarketOS (Mainline Linux)',
    nativeLinuxTier: 'PARTIALLY_SUPPORTED',
    bootRequirements: [
      'Unlocked bootloader via fastboot',
      'Stock Android 9/10 vendor firmware baseline',
      'lk2nd / mainline boot image flashed to active slot',
      'Backup of modemst1, modemst2, and persist partitions',
    ],
    officialDownloadUrl: 'https://wiki.postmarketos.org/wiki/Devices',
    kernelRepoUrl: 'https://gitlab.com/kalilinux/nethunter/build-scripts/kali-nethunter-kernels',
  },
  {
    codename: 'beryllium',
    manufacturer: 'Xiaomi',
    marketingName: 'POCO F1',
    chipset: 'Qualcomm Snapdragon 845 (SDM845)',
    netHunterKernelSupported: true,
    netHunterKernelNote: 'Supported Kali NetHunter kernel target and mainline SDM845 community port.',
    nativeLinuxOsName: 'postmarketOS / Ubuntu Touch',
    nativeLinuxTier: 'PARTIALLY_SUPPORTED',
    bootRequirements: [
      'Mi Unlock bootloader approval (wipes userdata)',
      'Display panel driver check (Tianma vs EBBG)',
      'Verified vbmeta flags per official port documentation',
    ],
    officialDownloadUrl: 'https://wiki.postmarketos.org/wiki/Devices',
    kernelRepoUrl: 'https://gitlab.com/kalilinux/nethunter/build-scripts/kali-nethunter-kernels',
  },
  {
    codename: 'panther',
    manufacturer: 'Google',
    marketingName: 'Pixel 7',
    chipset: 'Google Tensor G2',
    netHunterKernelSupported: false,
    netHunterKernelNote:
      'No prebuilt official Kali NetHunter kernel for Tensor G2; NetHunter Rootless or NetHunter Lite (Magisk) applies.',
    nativeLinuxOsName: null,
    nativeLinuxTier: 'UNSUPPORTED',
    bootRequirements: ['No verified native desktop Linux OS replacement port exists for Tensor G2.'],
    officialDownloadUrl: 'https://www.kali.org/docs/nethunter/nethunter-rootless/',
    kernelRepoUrl: 'https://gitlab.com/kalilinux/nethunter/build-scripts/kali-nethunter-kernels',
  },
];

export const PRESET_DEVICE_PROFILES: DeviceProfile[] = [
  {
    id: 'pixel7_nonrooted',
    label: 'Google Pixel 7 (Non-Rooted)',
    manufacturer: 'Google',
    model: 'Pixel 7',
    codename: 'panther',
    androidRelease: '14',
    sdkInt: 34,
    cpuAbi: 'arm64-v8a',
    socInfo: 'Google Tensor G2',
    kernelVersion: '5.10.198-android13-4',
    bootloaderStatus: 'LOCKED_OR_VERIFIED_BOOT',
    bootloaderEvidence: 'Verified Boot reports green / enforcing state.',
    totalRamMb: 8192,
    availableRamMb: 3840,
    totalStorageMb: 122880,
    freeStorageMb: 28400,
    rootStatus: 'NOT_ROOTED',
    rootEvidence: 'No su binaries or Magisk package detected.',
    magiskVersionName: null,
    selinuxState: 'ENFORCING',
    displayResolution: '1080 x 2400',
    isTermuxInstalled: true,
    isKexInstalled: true,
    isInternetConnected: true,
    batteryPercent: 86,
    thermalStatus: 'NOMINAL',
  },
  {
    id: 'oneplus7pro_rooted',
    label: 'OnePlus 7 Pro (Magisk Rooted)',
    manufacturer: 'OnePlus',
    model: 'OnePlus 7 Pro',
    codename: 'guacamole',
    androidRelease: '13',
    sdkInt: 33,
    cpuAbi: 'arm64-v8a',
    socInfo: 'Qualcomm Snapdragon 855',
    kernelVersion: '4.14.190-NetHunter-guacamole',
    bootloaderStatus: 'UNLOCKED',
    bootloaderEvidence: 'ro.boot.verifiedbootstate=orange, flash.locked=0',
    totalRamMb: 8192,
    availableRamMb: 4620,
    totalStorageMb: 245760,
    freeStorageMb: 64200,
    rootStatus: 'MAGISK_DETECTED',
    rootEvidence: 'Magisk manager package present; su binary verified read-only.',
    magiskVersionName: '27.0',
    selinuxState: 'ENFORCING',
    displayResolution: '1440 x 3120',
    isTermuxInstalled: true,
    isKexInstalled: true,
    isInternetConnected: true,
    batteryPercent: 72,
    thermalStatus: 'NOMINAL',
  },
  {
    id: 'oneplus6_mainline',
    label: 'OnePlus 6 (Unlocked Bootloader)',
    manufacturer: 'OnePlus',
    model: 'OnePlus 6',
    codename: 'enchilada',
    androidRelease: '11',
    sdkInt: 30,
    cpuAbi: 'arm64-v8a',
    socInfo: 'Qualcomm Snapdragon 845',
    kernelVersion: '4.9.227-perf+',
    bootloaderStatus: 'UNLOCKED',
    bootloaderEvidence: 'ro.boot.verifiedbootstate=orange',
    totalRamMb: 8192,
    availableRamMb: 4100,
    totalStorageMb: 122880,
    freeStorageMb: 19200,
    rootStatus: 'MAGISK_DETECTED',
    rootEvidence: 'Magisk marker present via read-only probe.',
    magiskVersionName: '26.4',
    selinuxState: 'RESTRICTED_UNREADABLE',
    displayResolution: '1080 x 2280',
    isTermuxInstalled: true,
    isKexInstalled: false,
    isInternetConnected: true,
    batteryPercent: 64,
    thermalStatus: 'NOMINAL',
  },
  {
    id: 'low_storage_missing_termux',
    label: 'Budget Device (Missing Termux, Low Storage)',
    manufacturer: 'Motorola',
    model: 'Moto G Play',
    codename: 'guamna',
    androidRelease: '12',
    sdkInt: 31,
    cpuAbi: 'armeabi-v7a',
    socInfo: 'Qualcomm Snapdragon 460',
    kernelVersion: '4.19.157',
    bootloaderStatus: 'UNKNOWN_RESTRICTED',
    bootloaderEvidence: 'Bootloader flags restricted by Android SELinux policy.',
    totalRamMb: 3072,
    availableRamMb: 920,
    totalStorageMb: 32768,
    freeStorageMb: 1450,
    rootStatus: 'NOT_ROOTED',
    rootEvidence: 'No su binaries or Magisk package found.',
    magiskVersionName: null,
    selinuxState: 'RESTRICTED_UNREADABLE',
    displayResolution: '720 x 1600',
    isTermuxInstalled: false,
    isKexInstalled: false,
    isInternetConnected: true,
    batteryPercent: 41,
    thermalStatus: 'MODERATE',
  },
];

export function assessDeviceCompatibility(profile: DeviceProfile): FullCompatibilityAssessment {
  const exactMatch =
    KNOWN_DEVICES_CATALOG.find(
      (entry) => entry.codename.toLowerCase() === profile.codename.trim().toLowerCase()
    ) ?? null;

  const rootlessLimitations = [
    'Runs inside Termux PRoot userspace without kernel privileges.',
    'Internal Wi-Fi monitor mode and packet injection are unavailable.',
    'Android 12+ Phantom Process Killer may terminate heavy desktop sessions unless adjusted via ADB.',
  ];

  // Mode A: Rootless Kali
  let rootlessKali: ModeCompatibilityReport;
  const supportedAbis = new Set(['arm64-v8a', 'armeabi-v7a', 'x86_64']);
  if (profile.sdkInt < 26) {
    rootlessKali = {
      tier: 'UNSUPPORTED',
      tierLabel: TIER_LABELS.UNSUPPORTED,
      summary: `Android ${profile.androidRelease} (API ${profile.sdkInt}) is below Android 8.0 (API 26) minimum.`,
      evidence: [`Reported SDK API level: ${profile.sdkInt}`],
      limitations: rootlessLimitations,
      recommendedAlternative: 'Use an Android 8.0+ device with F-Droid Termux.',
      matchedEntry: null,
    };
  } else if (!supportedAbis.has(profile.cpuAbi.toLowerCase())) {
    rootlessKali = {
      tier: 'UNSUPPORTED',
      tierLabel: TIER_LABELS.UNSUPPORTED,
      summary: `CPU architecture '${profile.cpuAbi}' is not supported by official Kali NetHunter Rootless archives.`,
      evidence: [`Primary ABI: ${profile.cpuAbi}`],
      limitations: rootlessLimitations,
      recommendedAlternative: 'Use an arm64-v8a or armeabi-v7a smartphone.',
      matchedEntry: null,
    };
  } else if (profile.freeStorageMb < 2500) {
    rootlessKali = {
      tier: 'PARTIALLY_SUPPORTED',
      tierLabel: TIER_LABELS.PARTIALLY_SUPPORTED,
      summary: `Hardware supports Rootless Kali, but free storage (${profile.freeStorageMb} MB) is below the 2,500 MB minimum.`,
      evidence: [
        `CPU ABI ${profile.cpuAbi} is supported.`,
        `Free storage: ${profile.freeStorageMb} MB`,
        profile.isTermuxInstalled ? 'Termux installed.' : 'Termux not yet installed.',
      ],
      limitations: [...rootlessLimitations, 'Insufficient free storage for NetHunter Rootless rootfs.'],
      recommendedAlternative: 'Free at least 3 GB for minimal rootfs or 8+ GB for XFCE desktop.',
      matchedEntry: null,
    };
  } else {
    const isFull = profile.freeStorageMb >= 6144 && profile.cpuAbi.toLowerCase() === 'arm64-v8a';
    const tier: CompatibilityTier = isFull ? 'FULLY_SUPPORTED' : 'PARTIALLY_SUPPORTED';
    rootlessKali = {
      tier,
      tierLabel: TIER_LABELS[tier],
      summary: isFull
        ? 'Device is fully compatible with Kali NetHunter Rootless (ARM64) via Termux and KeX.'
        : 'Rootless Kali can run, with reduced storage headroom or 32-bit ABI limits.',
      evidence: [
        `CPU ABI ${profile.cpuAbi} supported.`,
        `Android ${profile.androidRelease} (API ${profile.sdkInt}) meets baseline.`,
        `Free internal storage: ${profile.freeStorageMb} MB.`,
        profile.isTermuxInstalled
          ? 'Termux (com.termux) detected.'
          : 'Termux missing — guided F-Droid install required.',
      ],
      limitations: rootlessLimitations,
      recommendedAlternative: null,
      matchedEntry: null,
    };
  }

  // Mode B: Rooted Kali / NetHunter
  const isRooted = profile.rootStatus !== 'NOT_ROOTED' && profile.rootStatus !== 'INDETERMINATE';
  const rootedLimitations = [
    'Root access alone does NOT enable Wi-Fi monitor mode, packet injection, or USB HID.',
    'Wireless hardware attacks require a device-specific NetHunter kernel or external OTG Wi-Fi adapter.',
  ];
  let rootedNetHunter: ModeCompatibilityReport;
  if (!profile.codename || profile.codename === 'unknown') {
    rootedNetHunter = {
      tier: 'INSUFFICIENT_INFORMATION',
      tierLabel: TIER_LABELS.INSUFFICIENT_INFORMATION,
      summary: 'Device codename is unavailable; cannot verify NetHunter kernel compatibility.',
      evidence: [`Root status: ${profile.rootStatus}`],
      limitations: rootedLimitations,
      recommendedAlternative: 'Use Mode A (Rootless Kali) until exact codename is verified.',
      matchedEntry: null,
    };
  } else if (!isRooted) {
    rootedNetHunter = {
      tier: 'UNSUPPORTED',
      tierLabel: TIER_LABELS.UNSUPPORTED,
      summary: 'Device is not rooted. Mode B requires an existing Magisk or KernelSU environment.',
      evidence: [`Read-only root check: ${profile.rootStatus} (${profile.rootEvidence})`],
      limitations: [...rootedLimitations, 'TAWFIQ never installs root exploits automatically.'],
      recommendedAlternative: 'Use Mode A (Rootless Kali Linux), which works cleanly without root.',
      matchedEntry: exactMatch,
    };
  } else if (exactMatch && exactMatch.netHunterKernelSupported) {
    rootedNetHunter = {
      tier: 'FULLY_SUPPORTED',
      tierLabel: TIER_LABELS.FULLY_SUPPORTED,
      summary: `Rooted environment detected and exact codename '${exactMatch.codename}' has an officially documented NetHunter kernel.`,
      evidence: [
        `Read-only root check: ${profile.rootStatus}`,
        `Exact codename '${exactMatch.codename}' matches ${exactMatch.marketingName}.`,
        `Kernel: ${profile.kernelVersion}`,
      ],
      limitations: [...rootedLimitations, exactMatch.netHunterKernelNote],
      recommendedAlternative: null,
      matchedEntry: exactMatch,
    };
  } else {
    rootedNetHunter = {
      tier: 'PARTIALLY_SUPPORTED',
      tierLabel: TIER_LABELS.PARTIALLY_SUPPORTED,
      summary: `Device is rooted (compatible with NetHunter Lite chroot), but no prebuilt NetHunter kernel is documented for '${profile.codename}'.`,
      evidence: [
        `Read-only root check: ${profile.rootStatus}`,
        `No exact kernel match for '${profile.codename}'.`,
      ],
      limitations: [...rootedLimitations, 'Never flash kernels built for other device codenames.'],
      recommendedAlternative: 'Use Official Kali NetHunter Lite (Magisk module + Kali chroot).',
      matchedEntry: exactMatch,
    };
  }

  // Mode C: Native Linux OS Replacement
  const nativeLimitations = [
    'A generic Kali Linux rootfs archive is NOT a bootable replacement for Android.',
    'Replacing Android requires a device-specific Linux kernel, device tree blobs (DTB), boot image, and modem/GPU firmware parity.',
    'TAWFIQ blocks destructive procedures unless exact identity, official HTTPS provenance, SHA-256 verification, and explicit confirmation pass.',
  ];
  let nativeLinuxOs: ModeCompatibilityReport;
  if (!exactMatch || !exactMatch.nativeLinuxOsName) {
    nativeLinuxOs = {
      tier: 'UNSUPPORTED',
      tierLabel: TIER_LABELS.UNSUPPORTED,
      summary: `No verified native Linux OS replacement port is documented for exact codename '${profile.codename}'.`,
      evidence: [
        `Device: ${profile.manufacturer} ${profile.model} (${profile.codename})`,
        `SoC: ${profile.socInfo}`,
        `Bootloader: ${profile.bootloaderStatus}`,
      ],
      limitations: nativeLimitations,
      recommendedAlternative:
        'Keep Android as host OS and run Kali NetHunter Rootless (Mode A) or NetHunter Lite (Mode B if rooted).',
      matchedEntry: exactMatch,
    };
  } else {
    const unlocked = profile.bootloaderStatus === 'UNLOCKED';
    const tier: CompatibilityTier =
      !unlocked && exactMatch.nativeLinuxTier === 'PARTIALLY_SUPPORTED'
        ? 'EXPERIMENTAL'
        : exactMatch.nativeLinuxTier;
    nativeLinuxOs = {
      tier,
      tierLabel: TIER_LABELS[tier],
      summary: `Verified ${exactMatch.nativeLinuxOsName} port exists for '${exactMatch.codename}'. No universal native Kali Android replacement exists.`,
      evidence: [
        `Exact codename '${exactMatch.codename}' (${exactMatch.marketingName}) matched.`,
        `Documented port: ${exactMatch.nativeLinuxOsName}`,
        `Bootloader status: ${profile.bootloaderStatus} (${profile.bootloaderEvidence})`,
      ],
      limitations: [
        ...nativeLimitations,
        'Camera, VoLTE, modem, or hardware GPU acceleration may be incomplete on community Linux ports.',
      ],
      recommendedAlternative: `Use NetHunter on Android for full hardware retention, or review ${exactMatch.nativeLinuxOsName} port requirements.`,
      matchedEntry: exactMatch,
    };
  }

  const kernelLower = profile.kernelVersion.toLowerCase();
  const kernelSignatureDetected =
    kernelLower.includes('nethunter') || kernelLower.includes('kalifs');
  const magiskDetected = profile.rootStatus === 'MAGISK_DETECTED';
  const magiskVer = profile.magiskVersionName ?? null;
  const selinuxState: SelinuxReadOnlyState = profile.selinuxState ?? 'RESTRICTED_UNREADABLE';
  const netHunterLiteSupported =
    isRooted &&
    profile.sdkInt >= 26 &&
    (profile.cpuAbi.toLowerCase() === 'arm64-v8a' ||
      profile.cpuAbi.toLowerCase() === 'armeabi-v7a');
  const deviceKernelSupported = Boolean(isRooted && exactMatch?.netHunterKernelSupported);

  const rootedDetails: RootedDetails = {
    magiskDetected,
    magiskVersionName: magiskVer,
    magiskCompatibilityNote: magiskDetected
      ? magiskVer
        ? `Magisk v${magiskVer} meets the Magisk v24+ Zygisk/module baseline for Kali NetHunter Lite.`
        : 'Magisk marker detected (Manager may be hidden under a randomized package name).'
      : profile.rootStatus === 'KERNELSU_DETECTED'
        ? 'KernelSU detected. Generic chroot tools can run, though official NetHunter Lite modules target Magisk.'
        : 'Magisk is not installed. Rootless Mode A remains available without modifying Android.',
    selinuxState,
    netHunterLiteSupported,
    netHunterLiteSummary: !isRooted
      ? 'Device is not rooted. NetHunter Lite requires an existing Magisk/KernelSU root setup. Use Mode A (Rootless Kali) instead.'
      : netHunterLiteSupported
        ? `Root detected (${profile.rootStatus}). Official Kali NetHunter Lite (Magisk module + Kali ARM64/ARMhf chroot) is compatible for userspace tools, SSH, and KeX.`
        : `Root detected, but CPU ABI (${profile.cpuAbi}) or SDK (${profile.sdkInt}) does not match standard NetHunter Lite chroot targets.`,
    netHunterLiteSteps: [
      '1. Confirm Magisk v24+ is functioning (Zygisk/modules active) without modifying partitions from TAWFIQ.',
      '2. Download the official Kali NetHunter Lite Magisk module & NetHunter Store app from https://www.kali.org/get-kali/#kali-mobile.',
      '3. Verify the SHA-256 checksum of the Kali chroot archive before importing.',
      '4. Install the module inside Magisk Manager and manage the Kali chroot inside the official NetHunter app.',
    ],
    deviceKernelSupported,
    deviceKernelSummary: !isRooted
      ? `Cannot use device-specific NetHunter kernel features without root; ${exactMatch?.netHunterKernelSupported ? `codename '${exactMatch.codename}' has an official NetHunter kernel if rooted manually.` : `no official NetHunter kernel is documented for '${profile.codename}'.`}`
      : deviceKernelSupported && exactMatch
        ? `Exact codename '${exactMatch.codename}' (${exactMatch.marketingName}) has a documented Kali NetHunter kernel. ${kernelSignatureDetected ? 'Running kernel string shows a NetHunter signature.' : `Running non-NetHunter kernel (${profile.kernelVersion}); hardware injection/HID remain unavailable until user manually flashes a verified build-matched NetHunter kernel.`}`
        : `No official device-specific NetHunter kernel is documented for exact codename '${profile.codename}'. Generic root alone does NOT provide internal Wi-Fi monitor mode or USB HID gadget support.`,
    kernelSignatureDetected,
    wirelessGuidance: [
      {
        chipsetFamily: 'Qualcomm Atheros AR9271',
        driverModule: 'ath9k_htc',
        capabilities: '2.4 GHz monitor mode + packet injection',
        kernelNote:
          'Requires kernel compiled with CONFIG_ATH9K_HTC and firmware_class; typically absent on stock kernels without NetHunter kernel.',
      },
      {
        chipsetFamily: 'Ralink RT3070 / RT5370',
        driverModule: 'rt2800usb',
        capabilities: '2.4 GHz monitor mode + packet injection',
        kernelNote:
          'Requires CONFIG_RT2800USB in the host kernel plus a powered USB OTG adapter.',
      },
      {
        chipsetFamily: 'Realtek RTL8812AU / RTL8814AU',
        driverModule: '88XXau (out-of-tree NetHunter driver)',
        capabilities: 'Dual-band 2.4/5 GHz monitor mode + injection',
        kernelNote:
          'Requires a custom NetHunter kernel containing the patched 88XXau driver; does not work on stock unpatched Android kernels.',
      },
    ],
    explicitSafetyWarnings: [
      'Root access alone does NOT guarantee NetHunter hardware capabilities (Wi-Fi monitor mode, packet injection, BadUSB/HID, or SDR).',
      'TAWFIQ never installs root exploits, never executes `su`, never unlocks bootloaders, never flashes kernels, and never modifies boot, recovery, or SELinux.',
      'Never flash a NetHunter kernel built for a similar marketing model name or different Android version—doing so can brick your device.',
    ],
  };

  const nativeResearch = buildNativeResearchReport(profile, exactMatch);

  return {
    codename: profile.codename,
    rootlessKali,
    rootedNetHunter,
    nativeLinuxOs,
    rootedDetails,
    nativeResearch,
  };
}

export function validateImageIsNotGenericRootfs(fileNameOrUrl: string): {
  allowed: boolean;
  message: string;
} {
  const lower = fileNameOrUrl.trim().toLowerCase();
  const genericPatterns = ['kalifs', 'nethunter-rootfs', 'proot', 'rootfs.tar', 'generic-gsi'];
  const matched = genericPatterns.find((pat) => lower.includes(pat));
  if (matched) {
    return {
      allowed: false,
      message: `Rejected '${fileNameOrUrl}': matched generic userspace pattern '${matched}'. A Kali rootfs runs inside Termux/chroot and is NOT bootable as a phone OS.`,
    };
  }
  if (!lower) {
    return { allowed: false, message: 'No image filename provided.' };
  }
  return {
    allowed: true,
    message: `Filename '${fileNameOrUrl}' passed generic-rootfs check; still requires exact codename + SHA-256 verification.`,
  };
}

const ANDROID_DRIVER_WARNING =
  'Android vendor HALs (Binder/HIDL/AIDL RIL, Camera2 HAL, Gralloc, Fingerprint HIDL) are NOT compatible with standard Linux kernels without mainline drivers or Halium libhybris translation.';

function makeFeature(
  id: string,
  feature: string,
  isEssentialPriority: boolean,
  status: SmartphoneFeatureStatus,
  linuxStack: string,
  driverAndFirmware: string,
  androidIncompatibilityNote: string
): SmartphoneFeatureAssessment {
  return {
    id,
    feature,
    isEssentialPriority,
    status,
    statusLabel: SMARTPHONE_FEATURE_STATUS_LABELS[status],
    linuxStack,
    driverAndFirmware,
    androidIncompatibilityNote,
  };
}

function buildSmartphoneMatrix(
  codename: string,
  mode: 'ENCHILADA' | 'BERYLLIUM' | 'GUACAMOLE' | 'UNSUPPORTED' | 'UNKNOWN'
): {
  smartphoneMatrix: SmartphoneFeatureAssessment[];
  linuxStackInvestigation: LinuxStackInvestigation;
  essentialGate: EssentialSmartphoneGate;
} {
  let matrix: SmartphoneFeatureAssessment[];
  let stack: LinuxStackInvestigation;

  if (mode === 'UNKNOWN') {
    const items: [string, string, boolean, string, string][] = [
      ['voice_calls', 'Voice calls and cellular telephony', true, 'ModemManager / oFono + QMI', 'Requires verified SoC modem driver'],
      ['sim_mgmt', 'SIM card detection and management', true, 'libqmi / MBIM UIM service', 'Requires exact modem firmware match'],
      ['sms', 'SMS messaging', true, 'ModemManager Messaging DBus API', 'Requires verified baseband IPC'],
      ['mobile_data', 'Mobile internet connectivity (4G/5G)', true, 'qrtr + rmnet / ModemManager bearer', 'Requires carrier APN & QMI WWAN'],
      ['camera', 'Front and rear camera support', true, 'libcamera + V4L2 ISP driver', 'Android Camera2 HAL incompatible with mainline'],
      ['gps', 'GPS and location services', false, 'GeoClue2 + QMI LOC/PDS', 'Depends on modem GNSS DSP state'],
      ['wifi_bt', 'Wi-Fi and Bluetooth', false, 'NetworkManager + BlueZ', 'Requires Linux cfg80211/HCI driver & firmware'],
      ['audio', 'Microphone, speakers and audio output', true, 'PipeWire + ALSA UCM2', 'Android AudioHAL routing differs from UCM2'],
      ['battery', 'Battery monitoring and charging', true, 'UPower + power_supply sysfs', 'Requires PMIC fuel-gauge & charger IC driver'],
      ['display_touch', 'Touchscreen and display rotation', false, 'DRM/KMS + libinput + iio-sensor-proxy', 'Requires exact panel & touch IC devicetree'],
      ['lock_crypto', 'Screen locking and device encryption', false, 'Phosh lockscreen + LUKS2 / dm-crypt', 'FBE Android keystore replaced by LUKS2'],
      ['biometrics', 'Fingerprint and biometric authentication', false, 'fprintd / libfprint', 'Proprietary TrustZone biometric TA incompatible'],
      ['usb', 'USB connectivity and charging', false, 'dwc3 / Type-C PD / ConfigFS gadget', 'Needs Linux Type-C role-switch driver'],
      ['power_thermal', 'Power management and thermal monitoring', true, 'thermal sysfs + power-profiles-daemon', 'Android thermal-engine replaced by thermald'],
    ];
    matrix = items.map(([id, feature, ess, linuxStack, driver]) =>
      makeFeature(id, feature, ess, 'NOT_YET_VERIFIED', linuxStack, driver, ANDROID_DRIVER_WARNING)
    );
    stack = {
      modemStack: 'Not yet verified: exact device codename required to map ModemManager/QRTR/QMI vs proprietary RIL.',
      cameraIspStack: 'Not yet verified: mainline libcamera/V4L2 support depends on exact ISP and sensor bindings.',
      audioStack: 'Not yet verified: PipeWire + ALSA UCM2 topology varies per board codec.',
      gpuDisplayStack: 'Not yet verified: DRM/KMS panel timings require exact device tree.',
      powerThermalStack: 'Not yet verified: PMIC battery/thermal sysfs bindings require codename verification.',
      gnssAndEncryptionStack: 'GeoClue2 GNSS & LUKS2 root encryption require verified kernel support first.',
      androidDriverWarning: ANDROID_DRIVER_WARNING,
    };
  } else if (mode === 'UNSUPPORTED') {
    matrix = [
      makeFeature('voice_calls', 'Voice calls and cellular telephony', true, 'UNSUPPORTED', 'Android Vendor RIL (No Linux ModemManager port)', 'Proprietary modem IPC lacks open Linux driver', 'Android RIL Binder daemon cannot run natively on mainline Linux.'),
      makeFeature('sim_mgmt', 'SIM card detection and management', true, 'UNSUPPORTED', 'Unsupported on Linux', 'No QMI/QRTR Linux baseband transport', 'Android telephony UIM HAL incompatible.'),
      makeFeature('sms', 'SMS messaging', true, 'UNSUPPORTED', 'Unsupported on Linux', 'Baseband SMS routing requires vendor RIL', 'Requires Android telephony stack.'),
      makeFeature('mobile_data', 'Mobile internet connectivity (4G/5G)', true, 'UNSUPPORTED', 'Unsupported on Linux', 'Proprietary cellular data path unsupported', 'No Linux rmnet/IPA driver verified.'),
      makeFeature('camera', 'Front and rear camera support', true, 'UNSUPPORTED', 'Unsupported on Linux', 'Proprietary ISP & OIS blobs lack Linux V4L2/libcamera drivers', 'Android Camera2 vendor HAL incompatible.'),
      makeFeature('gps', 'GPS and location services', false, 'UNSUPPORTED', 'Unsupported on Linux', 'Closed GNSS firmware interface', 'Android Location HAL required.'),
      makeFeature('wifi_bt', 'Wi-Fi and Bluetooth', false, 'UNSUPPORTED', 'Unsupported on Linux', `No mainline cfg80211/BlueZ port for '${codename}'`, 'Android Wi-Fi/BT vendor HALs unusable natively.'),
      makeFeature('audio', 'Microphone, speakers and audio output', true, 'UNSUPPORTED', 'Unsupported on Linux', 'No ALSA UCM2 topology for board DSP', 'Android AudioFlinger HAL incompatible.'),
      makeFeature('battery', 'Battery monitoring and charging', true, 'NOT_YET_VERIFIED', 'Not yet verified on native Linux', 'PMIC gauge locked behind Android vendor kernel modules', 'Out-of-tree Android charger drivers cannot compile directly on mainline.'),
      makeFeature('display_touch', 'Touchscreen and display rotation', false, 'UNSUPPORTED', 'Unsupported on native Linux', 'No verified panel DRM driver or touch DT bindings', 'Android SurfaceFlinger / HWC blobs unsupported.'),
      makeFeature('lock_crypto', 'Screen locking and device encryption', false, 'NOT_YET_VERIFIED', 'Not applicable (Android remains OS)', 'Stock Android FBE + Verified Boot active', 'Keep Android encryption intact.'),
      makeFeature('biometrics', 'Fingerprint and biometric authentication', false, 'UNSUPPORTED', 'Unsupported on Linux', 'Optical/ultrasonic sensor encrypted via TrustZone TA', 'Android BiometricPrompt HAL unusable on Linux.'),
      makeFeature('usb', 'USB connectivity and charging', false, 'NOT_YET_VERIFIED', 'Not yet verified on native Linux', 'Stock Android kernel manages USB-PD', 'Do not replace stock boot.'),
      makeFeature('power_thermal', 'Power management and thermal monitoring', true, 'UNSUPPORTED', 'Unsupported on native Linux', 'SoC thermal governors depend on Android vendor modules', 'Missing thermal/DVFS tables risks overheating.'),
    ];
    stack = {
      modemStack: `No verified Linux ModemManager/QRTR stack exists for '${codename}'. Baseband relies on proprietary Android RIL.`,
      cameraIspStack: `Proprietary ISP and sensor blobs lack V4L2/libcamera drivers for '${codename}'.`,
      audioStack: `Board DSP and speaker amplifiers have no upstream ALSA UCM2 profile.`,
      gpuDisplayStack: `GPU and DSI panel require proprietary Android Gralloc/HWC blobs.`,
      powerThermalStack: `PMIC charging and thermal throttling require stock Android vendor kernel modules.`,
      gnssAndEncryptionStack: `Stock Android FBE encryption and Verified Boot remain mandatory—do not replace Android.`,
      androidDriverWarning: ANDROID_DRIVER_WARNING,
    };
  } else if (mode === 'GUACAMOLE') {
    matrix = [
      makeFeature('voice_calls', 'Voice calls and cellular telephony', true, 'EXPERIMENTAL', 'ModemManager + QMI (Experimental)', 'SM8150 modem DSP partially boots; VoLTE/IMS broken', 'Android IMS/VoLTE vendor services do not run on Linux.'),
      makeFeature('sim_mgmt', 'SIM card detection and management', true, 'EXPERIMENTAL', 'libqmi UIM', 'SIM slot detection experimental under QRTR/QMI', 'Dual-SIM hotplug differs from Android RIL.'),
      makeFeature('sms', 'SMS messaging', true, 'EXPERIMENTAL', 'ModemManager SMS', 'Experimental GSM/LTE SMS when modem registers', 'Requires modem DSP parity.'),
      makeFeature('mobile_data', 'Mobile internet connectivity (4G/5G)', true, 'EXPERIMENTAL', 'qrtr + rmnet / IPA', '4G LTE data experimental; 5G hardware N/A on LTE SKU', 'IPA packet accelerator driver unstable in testing.'),
      makeFeature('camera', 'Front and rear camera support', true, 'UNSUPPORTED', 'Unsupported (Pop-up motor + Spectra ISP)', 'Mechanical stepper motor & triple Spectra ISP lack Linux drivers', 'Android Camera2 HAL incompatible.'),
      makeFeature('gps', 'GPS and location services', false, 'NOT_YET_VERIFIED', 'GeoClue2 + QMI LOC', 'Cold GNSS fix unverified without AGPS blobs', 'Android SUPL/GPS HAL incompatible.'),
      makeFeature('wifi_bt', 'Wi-Fi and Bluetooth', false, 'PARTIALLY_SUPPORTED', 'ath10k_snoc / hci_qca (Partial)', 'Wi-Fi/BT firmware load partial; OTG USB adapter recommended for lab use', 'Vendor NVRAM paths differ from Android.'),
      makeFeature('audio', 'Microphone, speakers and audio output', true, 'EXPERIMENTAL', 'PipeWire + ALSA UCM2', 'Stereo speaker/earpiece routing experimental; call audio unstable', 'Android ADSP HAL incompatible.'),
      makeFeature('battery', 'Battery monitoring and charging', true, 'PARTIALLY_SUPPORTED', 'UPower + pmi8998/smb5', 'Basic battery percentage readable; Warp Charge proprietary protocol unsupported', 'Warp Charge MCU handshake is proprietary.'),
      makeFeature('display_touch', 'Touchscreen and display rotation', false, 'EXPERIMENTAL', 'Freedreno DRM + s6sy761 + iio-sensor-proxy', '90Hz AMOLED panel & rotation work in testing; brightness curve experimental', 'Android HWC color calibration absent.'),
      makeFeature('lock_crypto', 'Screen locking and device encryption', false, 'PARTIALLY_SUPPORTED', 'Phosh lockscreen + LUKS2', 'Full-disk LUKS2 + Phosh PIN lock supported in testing builds', 'Replaces Android FBE.'),
      makeFeature('biometrics', 'Fingerprint and biometric authentication', false, 'UNSUPPORTED', 'Unsupported (Goodix under-display optical)', 'No open Linux libfprint driver or TrustZone TA protocol', 'Android Goodix HAL cannot run on mainline.'),
      makeFeature('usb', 'USB connectivity and charging', false, 'EXPERIMENTAL', 'dwc3 + USB-PD', 'USB-C data/OTG and standard 5V/9V charging experimental', 'Proprietary Warp Charge excluded.'),
      makeFeature('power_thermal', 'Power management and thermal monitoring', true, 'EXPERIMENTAL', 'kernel thermal zones + UPower', 'Experimental thermal throttling; deep-sleep suspend power drain higher than Android', 'Proprietary power HAL tuning absent.'),
    ];
    stack = {
      modemStack: 'SM8150 experimental QRTR + QMI + ModemManager: basic LTE/SIM testing exists; VoLTE/IMS voice unviable.',
      cameraIspStack: 'Unsupported: SM8150 triple rear ISP and motorized pop-up selfie camera have no Linux V4L2 pipeline.',
      audioStack: 'Experimental ALSA UCM2 + PipeWire over Qualcomm QDSP6; voice call routing incomplete.',
      gpuDisplayStack: 'Freedreno Adreno 640 DRM/KMS active in testing; 90Hz AMOLED dimming experimental.',
      powerThermalStack: 'Standard USB-PD charging & thermal sysfs active; deep sleep and Warp Charge unsupported.',
      gnssAndEncryptionStack: 'LUKS2 full-disk encryption works in Phosh; Goodix optical fingerprint is unsupported.',
      androidDriverWarning: ANDROID_DRIVER_WARNING,
    };
  } else if (mode === 'BERYLLIUM') {
    matrix = [
      makeFeature('voice_calls', 'Voice calls and cellular telephony', true, 'PARTIALLY_SUPPORTED', 'Halium oFono (Ubuntu Touch) / ModemManager', '2G/3G CS voice works on Ubuntu Touch; mainline VoLTE/IMS broken', 'Stock VoLTE relies on Android IMS daemon.'),
      makeFeature('sim_mgmt', 'SIM card detection and management', true, 'FULLY_SUPPORTED_TESTED', 'ModemManager / oFono UIM', 'SIM PIN unlock & carrier selection supported', 'Dual-SIM switching varies by port.'),
      makeFeature('sms', 'SMS messaging', true, 'FULLY_SUPPORTED_TESTED', 'Chatty / Messaging App + oFono/MM', 'Standard SMS send/receive functional', 'MMS reliability varies by APN.'),
      makeFeature('mobile_data', 'Mobile internet connectivity (4G/5G)', true, 'PARTIALLY_SUPPORTED', 'rmnet + ModemManager / oFono', '4G LTE data functional (hardware has no 5G radio)', 'Requires manual carrier APN in some regions.'),
      makeFeature('camera', 'Front and rear camera support', true, 'PARTIALLY_SUPPORTED', 'Halium Android HAL (Ubuntu Touch) / qcom-camss broken on mainline', 'Partially supported on Ubuntu Touch (no IR face); Unsupported on mainline Linux', 'Mainline Linux cannot reuse Android Camera2 HAL directly.'),
      makeFeature('gps', 'GPS and location services', false, 'PARTIALLY_SUPPORTED', 'GeoClue2 / Ubuntu Location Service', 'A-GPS fix works faster on Halium; cold mainline fix slower', 'Requires modem GNSS firmware.'),
      makeFeature('wifi_bt', 'Wi-Fi and Bluetooth', false, 'FULLY_SUPPORTED_TESTED', 'ath10k_snoc (WCN3990) + hci_qca', 'Fully supported and tested on mainline SDM845 & Ubuntu Touch', 'Requires extracted board-2.bin Wi-Fi blob.'),
      makeFeature('audio', 'Microphone, speakers and audio output', true, 'PARTIALLY_SUPPORTED', 'PipeWire / PulseAudio + ALSA UCM2', 'Speakers, mic, and 3.5mm jack work; call echo-cancel partial on mainline', 'Android AudioHAL differs from mainline UCM2.'),
      makeFeature('battery', 'Battery monitoring and charging', true, 'PARTIALLY_SUPPORTED', 'UPower + pmi8998-charger', 'Battery SOC monitoring and standard USB charging tested; QC4+ partial', 'QuickCharge 4+ proprietary negotiation partial.'),
      makeFeature('display_touch', 'Touchscreen and display rotation', false, 'FULLY_SUPPORTED_TESTED', 'Freedreno Adreno 630 DRM + iio-sensor-proxy', 'Fully supported and tested once exact Tianma vs EBBG panel DTB matches', 'Wrong panel DTB leaves screen blank.'),
      makeFeature('lock_crypto', 'Screen locking and device encryption', false, 'FULLY_SUPPORTED_TESTED', 'Phosh / Lomiri Lock + LUKS2', 'PIN lockscreen works; LUKS2 root encryption supported on postmarketOS', 'Android FBE replaced on native install.'),
      makeFeature('biometrics', 'Fingerprint and biometric authentication', false, 'UNSUPPORTED', 'fprintd (FPC1020) / Halium', 'Rear capacitive sensor unsupported on mainline; experimental on Halium', 'Android TrustZone TA keymaster incompatible.'),
      makeFeature('usb', 'USB connectivity and charging', false, 'FULLY_SUPPORTED_TESTED', 'dwc3 Type-C + ConfigFS gadget', 'Fully supported and tested (ADB/RNDIS/MTP & USB OTG host)', 'Standard Linux gadget framework.'),
      makeFeature('power_thermal', 'Power management and thermal monitoring', true, 'PARTIALLY_SUPPORTED', 'kernel thermal-zones + UPower', 'Thermal sensors & DVFS work; mainline suspend battery drain higher than MIUI', 'Proprietary thermal-engine replaced by kernel zones.'),
    ];
    stack = {
      modemStack: 'SDM845 supports mainline QRTR + QMI ModemManager (LTE/SMS; no VoLTE) OR Halium oFono on Ubuntu Touch.',
      cameraIspStack: 'Ubuntu Touch bridges stock camera HAL via libhybris; mainline postmarketOS lacks Spectra 280 ISP support.',
      audioStack: 'PipeWire + ALSA UCM2 routes speaker, mic, and 3.5mm headset; mainline voice-call DSP routing partial.',
      gpuDisplayStack: 'Freedreno Adreno 630 DRM/KMS requires selecting exact Tianma or EBBG panel device tree.',
      powerThermalStack: 'pmi8998 charger/fuel gauge + thermal zones work; proprietary QC4+ and deep suspend tuning remain partial.',
      gnssAndEncryptionStack: 'LUKS2 encryption supported in postmarketOS installer; capacitive fingerprint & IR face unsupported on mainline.',
      androidDriverWarning: ANDROID_DRIVER_WARNING,
    };
  } else {
    // ENCHILADA (OnePlus 6 - Mainline SDM845 reference target)
    matrix = [
      makeFeature('voice_calls', 'Voice calls and cellular telephony', true, 'PARTIALLY_SUPPORTED', 'ModemManager + calls + QMI (QRTR)', '2G/3G voice works where carriers keep CS fallback; VoLTE/IMS unsupported on mainline', 'Carrier VoLTE depends on proprietary Android IMS APK/daemon.'),
      makeFeature('sim_mgmt', 'SIM card detection and management', true, 'FULLY_SUPPORTED_TESTED', 'ModemManager + libqmi UIM', 'Primary SIM detection, PIN unlock & operator status tested', 'Dual-SIM simultaneous VoLTE inactive.'),
      makeFeature('sms', 'SMS messaging', true, 'FULLY_SUPPORTED_TESTED', 'Chatty + ModemManager DBus', 'Fully supported and tested for standard SMS text messaging', 'Long MMS payloads depend on APN setup.'),
      makeFeature('mobile_data', 'Mobile internet connectivity (4G/5G)', true, 'PARTIALLY_SUPPORTED', 'qrtr + rmnet + ModemManager', '4G LTE mobile data works cleanly (device hardware is 4G LTE-only, no 5G modem)', 'IPA hardware offload partial vs Android.'),
      makeFeature('camera', 'Front and rear camera support', true, 'EXPERIMENTAL', 'libcamera + qcom-camss (Experimental)', 'Rear IMX519 sensor experimental in testing; autofocus/OIS/flash incomplete', 'Android Camera2 HAL & Hexagon ISP blobs unusable on mainline.'),
      makeFeature('gps', 'GPS and location services', false, 'PARTIALLY_SUPPORTED', 'GeoClue2 + qmicli LOC', 'GNSS lock works via QMI LOC when modem DSP is running; cold fix slower without AGPS', 'Android Izat/SUPL HAL incompatible.'),
      makeFeature('wifi_bt', 'Wi-Fi and Bluetooth', false, 'FULLY_SUPPORTED_TESTED', 'ath10k_snoc (WCN3990) + hci_qca', 'Fully supported and tested with extracted QDSP6/board-2.bin firmware', 'Requires non-Android mainline firmware paths.'),
      makeFeature('audio', 'Microphone, speakers and audio output', true, 'PARTIALLY_SUPPORTED', 'PipeWire + ALSA UCM2 + q6asm', 'Media speaker/headphone jack tested; in-call mic/earpiece routing varies on mainline updates', 'Android AudioHAL calibration unsupported.'),
      makeFeature('battery', 'Battery monitoring and charging', true, 'PARTIALLY_SUPPORTED', 'UPower + pmi8998 fuel-gauge', 'SOC/voltage telemetry & USB-C charging work; OnePlus Dash Charge proprietary', 'Dash Charge VOOC MCU protocol proprietary.'),
      makeFeature('display_touch', 'Touchscreen and display rotation', false, 'FULLY_SUPPORTED_TESTED', 'Freedreno Adreno 630 DRM + s6sy761 + iio-sensor-proxy', 'Fully supported and tested (60Hz AMOLED, multi-touch, auto-rotation)', 'Requires qcom/sdm845-oneplus-enchilada.dtb.'),
      makeFeature('lock_crypto', 'Screen locking and device encryption', false, 'FULLY_SUPPORTED_TESTED', 'Phosh lockscreen + LUKS2 / cryptsetup', 'Fully supported and tested (full-disk LUKS2 passphrase + Phosh PIN lock)', 'Replaces Android FBE.'),
      makeFeature('biometrics', 'Fingerprint and biometric authentication', false, 'UNSUPPORTED', 'fprintd (No mainline Goodix/FPC TA driver)', 'Unsupported: encrypted SPI sensor bound to Android TrustZone keystore', 'Vendor fingerprint HAL cannot run on mainline.'),
      makeFeature('usb', 'USB connectivity and charging', false, 'FULLY_SUPPORTED_TESTED', 'dwc3 Type-C + ConfigFS gadget', 'Fully supported and tested (USB host OTG, Ethernet gadget, charging)', 'Standard mainline Type-C controller.'),
      makeFeature('power_thermal', 'Power management and thermal monitoring', true, 'PARTIALLY_SUPPORTED', 'kernel thermal zones + UPower + S2idle', 'Thermal monitoring works; standby battery drain higher than stock OxygenOS', 'Vendor deep-sleep power HAL absent.'),
    ];
    stack = {
      modemStack: 'Mainline QRTR + libqmi + ModemManager + Phosh Calls/Chatty: LTE data and SMS work reliably; VoLTE/IMS fails without carrier 2G/3G CS fallback.',
      cameraIspStack: 'Experimental qcom-camss/libcamera bring-up exists for SDM845, lacking OIS/flash/ISP parity—never assume Camera2 quality.',
      audioStack: 'PipeWire + ALSA UCM2 + q6afe/q6asm handles speakers and 3.5mm jack; voice call DSP routing remains partial.',
      gpuDisplayStack: 'Mainline Freedreno (msm) DRM/KMS accelerates Adreno 630 with a630_zap.mbn firmware—smooth Phosh Wayland compositing.',
      powerThermalStack: 'pmi8998 PMIC telemetry + thermal zones work; proprietary Dash Charge and deep-idle standby parity remain partial.',
      gnssAndEncryptionStack: 'GeoClue2 uses QMI LOC; Phosh lockscreen + LUKS2 full-disk encryption works, while TrustZone fingerprint is unsupported.',
      androidDriverWarning: ANDROID_DRIVER_WARNING,
    };
  }

  const essentialItems = matrix.filter((m) => m.isEssentialPriority);
  const essentialVerifiedCount = essentialItems.filter(
    (m) => m.status === 'FULLY_SUPPORTED_TESTED'
  ).length;
  const documentedGaps = essentialItems
    .filter((m) => m.status !== 'FULLY_SUPPORTED_TESTED')
    .map((m) => `${m.feature}: ${m.statusLabel}`);
  const isNativeCapable = mode === 'ENCHILADA' || mode === 'BERYLLIUM' || mode === 'GUACAMOLE';

  return {
    smartphoneMatrix: matrix,
    linuxStackInvestigation: stack,
    essentialGate: {
      essentialVerifiedCount,
      essentialTotalCount: essentialItems.length,
      allEssentialVerified: documentedGaps.length === 0,
      documentedGaps,
      replacementAllowedOnlyWithExplicitAck: isNativeCapable,
      policyStatement: !isNativeCapable
        ? `Replacing Android on '${codename}' is BLOCKED: essential calls, SMS, data, camera, and power lack Linux drivers.`
        : documentedGaps.length === 0
          ? 'All essential smartphone capabilities are verified and tested.'
          : `${essentialVerifiedCount}/${essentialItems.length} essential smartphone subsystems fully verified. Do NOT replace Android unless the user explicitly accepts the ${documentedGaps.length} documented essential gaps.`,
    },
  };
}

function buildNativeResearchReport(
  profile: DeviceProfile,
  exactMatch: VerifiedDevicePort | null
): NativeOsResearchReport {
  const safetyBoundaries = [
    'A generic Kali Linux rootfs archive (`kalifs-*.tar.xz`) or GSI image is NOT a bootable Android replacement.',
    'Android vendor HAL drivers (RIL, Camera2, Gralloc, Biometrics) are NOT directly compatible with mainline Linux kernels.',
    'Prioritize calls, SMS, mobile data, camera, and battery reliability before advanced security workflows.',
    'Do NOT replace Android until essential smartphone functionality is verified or the user explicitly accepts documented limitations.',
  ];

  const bootloaderAnalysis =
    profile.bootloaderStatus === 'UNLOCKED'
      ? `Read-only property inspection indicates an unlocked bootloader (${profile.bootloaderEvidence}). Manual fastboot recovery remains possible only with build-matched factory images.`
      : profile.bootloaderStatus === 'LOCKED_OR_VERIFIED_BOOT'
        ? `Bootloader is LOCKED / enforcing Verified Boot (${profile.bootloaderEvidence}). Replacing Android is physically blocked; OEM unlocking wipes all user data and may be restricted on carrier models.`
        : `Bootloader lock state is restricted by SELinux policy (${profile.bootloaderEvidence}). Verify manually via Developer Options or fastboot.`;

  if (!profile.codename || profile.codename === 'unknown') {
    const { smartphoneMatrix, linuxStackInvestigation, essentialGate } = buildSmartphoneMatrix(
      'unknown',
      'UNKNOWN'
    );
    return {
      exactCodename: 'unknown',
      deviceDisplayName: `${profile.manufacturer} ${profile.model}`.trim(),
      isVerifiedNativePort: false,
      kaliBootableClaimAllowed: false,
      compatibilityTier: 'INSUFFICIENT_INFORMATION',
      portName: null,
      kernelStatus: 'NO_BOOTABLE_LINUX_KERNEL',
      kernelSummary: 'Exact hardware codename could not be verified.',
      bootloaderAnalysis,
      bootloaderPrerequisites: ['Verify exact ro.product.device codename before researching ports.'],
      deviceTreeAndVendor: {
        dtbRequirement: 'Unknown — cannot determine Device Tree Blob without exact codename.',
        bootloaderChain: 'Unknown',
        partitionLayoutNote: 'Unknown',
        vendorBlobsNote: 'Cannot assess vendor driver availability without exact SoC & board codename.',
      },
      hardwareMatrix: [
        {
          subsystem: 'All Hardware Subsystems',
          status: 'UNVERIFIED',
          driverNotes: 'Insufficient hardware identity.',
        },
      ],
      smartphoneMatrix,
      linuxStackInvestigation,
      essentialGate,
      recoveryPlan: {
        mandatoryBackupPartitions: ['Full userdata backup', 'Stock factory firmware package'],
        stockFactoryRestoreSource: 'Verify OEM factory image using exact model & SKU.',
        recoverySteps: ['Do not flash any image until exact codename and bootloader unlock status are confirmed.'],
        emergencyUnbrickNote: 'Flashing mismatched images can permanently corrupt primary bootloader or EFS partitions.',
      },
      officialSources: [{ label: 'Kali NetHunter Rootless', url: 'https://www.kali.org/docs/nethunter/nethunter-rootless/' }],
      safetyBoundaries,
    };
  }

  if (!exactMatch || !exactMatch.nativeLinuxOsName) {
    const { smartphoneMatrix, linuxStackInvestigation, essentialGate } = buildSmartphoneMatrix(
      profile.codename,
      'UNSUPPORTED'
    );
    return {
      exactCodename: profile.codename,
      deviceDisplayName: `${profile.manufacturer} ${profile.model}`.trim(),
      isVerifiedNativePort: false,
      kaliBootableClaimAllowed: false,
      compatibilityTier: 'UNSUPPORTED',
      portName: null,
      kernelStatus: 'NO_BOOTABLE_LINUX_KERNEL',
      kernelSummary: `No verified native Linux kernel, mainline DTB, or Halium port is documented for exact codename '${profile.codename}' (${profile.socInfo}). Marketing names never imply compatibility.`,
      bootloaderAnalysis,
      bootloaderPrerequisites: [
        'Do NOT unlock bootloader solely to flash unverified or generic Linux archives.',
        `Even with an unlocked bootloader, '${profile.socInfo}' lacks a verified native Linux OS boot image for '${profile.codename}'.`,
      ],
      deviceTreeAndVendor: {
        dtbRequirement: `No verified mainline .dtb exists in documented ports for '${profile.codename}'.`,
        bootloaderChain: `Stock Android Verified Boot (${profile.bootloaderStatus})`,
        partitionLayoutNote: 'Proprietary vendor/modem/dtbo layout tied to stock Android kernel.',
        vendorBlobsNote: 'GPU, cellular modem, and display drivers are locked to proprietary Android vendor HAL blobs.',
      },
      hardwareMatrix: [
        {
          subsystem: 'Native Linux Kernel / Boot',
          status: 'BROKEN',
          driverNotes: `No bootable native Linux kernel verified for '${profile.codename}'.`,
        },
        {
          subsystem: 'Display / GPU / Modem',
          status: 'UNVERIFIED',
          driverNotes: 'Requires reverse-engineered mainline drivers or device-specific Halium port.',
        },
        {
          subsystem: 'Kali Userspace (Mode A)',
          status: 'WORKING',
          driverNotes: 'Use Termux + NetHunter Rootless inside Android to retain full hardware and avoid brick risk.',
        },
      ],
      smartphoneMatrix,
      linuxStackInvestigation,
      essentialGate,
      recoveryPlan: {
        mandatoryBackupPartitions: ['Userdata backup before any system tweaks'],
        stockFactoryRestoreSource: `Keep stock ${profile.manufacturer} factory firmware for '${profile.codename}'.`,
        recoverySteps: [
          'Keep Android as the host OS.',
          'Run Kali Linux via Mode A (NetHunter Rootless in Termux) or Mode B (NetHunter Lite if rooted).',
        ],
        emergencyUnbrickNote: `Never attempt to flash a Kali rootfs or another phone's boot.img onto '${profile.codename}'.`,
      },
      officialSources: [
        { label: 'Kali NetHunter Rootless', url: 'https://www.kali.org/docs/nethunter/nethunter-rootless/' },
        { label: 'postmarketOS Supported Devices', url: 'https://wiki.postmarketos.org/wiki/Devices' },
      ],
      safetyBoundaries,
    };
  }

  const isEnchilada = exactMatch.codename === 'enchilada';
  const isBeryllium = exactMatch.codename === 'beryllium';
  const isGuacamole = exactMatch.codename === 'guacamole';

  const { smartphoneMatrix, linuxStackInvestigation, essentialGate } = buildSmartphoneMatrix(
    exactMatch.codename,
    isEnchilada ? 'ENCHILADA' : isBeryllium ? 'BERYLLIUM' : 'GUACAMOLE'
  );

  return {
    exactCodename: exactMatch.codename,
    deviceDisplayName: `${exactMatch.manufacturer} ${exactMatch.marketingName} (${exactMatch.codename})`,
    isVerifiedNativePort: true,
    kaliBootableClaimAllowed: false,
    compatibilityTier:
      profile.bootloaderStatus !== 'UNLOCKED' && exactMatch.nativeLinuxTier === 'PARTIALLY_SUPPORTED'
        ? 'EXPERIMENTAL'
        : exactMatch.nativeLinuxTier,
    portName: exactMatch.nativeLinuxOsName,
    kernelStatus: isGuacamole ? 'DOWNSTREAM_KERNEL_PORT' : 'MAINLINE_LINUX',
    kernelSummary: isEnchilada
      ? 'Mainline Linux SDM845 kernel (linux-postmarketos-qcom-sdm845) boots via lk2nd without Android vendor HAL.'
      : isBeryllium
        ? 'Supported by mainline SDM845 postmarketOS and Halium Ubuntu Touch (requires Tianma vs EBBG panel DTB).'
        : 'Testing/downstream Linux port documented; hardware acceleration and modem stability vary by build.',
    bootloaderAnalysis,
    bootloaderPrerequisites: exactMatch.bootRequirements,
    deviceTreeAndVendor: isEnchilada
      ? {
          dtbRequirement: 'qcom/sdm845-oneplus-enchilada.dtb packaged into mainline boot image',
          bootloaderChain: 'Qualcomm ABL -> fastboot / lk2nd secondary bootloader -> Mainline Linux kernel',
          partitionLayoutNote: 'Dual A/B slots (boot_a/boot_b, dtbo_a/dtbo_b, vbmeta_a/vbmeta_b, vendor_a/vendor_b).',
          vendorBlobsNote:
            'Requires stock Android 9/10 QDSP6 modem/DSP, Adreno 630 zap, Venus video, and WCN3990 Wi-Fi firmware blobs.',
        }
      : {
          dtbRequirement: `qcom/${exactMatch.codename}.dtb / build-matched DTBO`,
          bootloaderChain: 'Qualcomm ABL -> fastboot / TWRP or lk2nd secondary bootloader',
          partitionLayoutNote: isBeryllium
            ? 'Single-slot A-only partition layout (boot, recovery, vendor, system, userdata).'
            : 'Dual A/B partition layout; match active slot before flashing boot/dtbo.',
          vendorBlobsNote:
            'Requires stock vendor firmware parity (Adreno GPU, modem DSP, display panel calibration).',
        },
    hardwareMatrix: isGuacamole
      ? [
          { subsystem: 'Display (90Hz AMOLED)', status: 'PARTIAL', driverNotes: 'Experimental SM8150 panel bring-up; brightness curves under development.' },
          { subsystem: 'Wi-Fi & USB-C', status: 'PARTIAL', driverNotes: 'NetHunter Android kernel supports OTG Wi-Fi adapters; standalone Linux partial.' },
          { subsystem: 'Pop-up Camera & VoLTE Modem', status: 'BROKEN', driverNotes: 'Mechanical camera motor and VoLTE lack standalone mainline Linux parity.' },
        ]
      : [
          { subsystem: 'Display & GPU (Adreno)', status: 'WORKING', driverNotes: 'Mainline Freedreno DRM/KMS open-source acceleration.' },
          { subsystem: 'Wi-Fi & Bluetooth', status: 'WORKING', driverNotes: 'ath10k_snoc mainline driver with extracted QDSP6/board firmware.' },
          { subsystem: 'Cellular Modem / Calls', status: 'PARTIAL', driverNotes: 'LTE data & SMS via ModemManager; VoLTE remains carrier-dependent.' },
          { subsystem: 'Camera / ISP', status: 'BROKEN', driverNotes: 'Qualcomm Spectra ISP camera pipeline incomplete on mainline Linux.' },
        ],
    smartphoneMatrix,
    linuxStackInvestigation,
    essentialGate,
    recoveryPlan: {
      mandatoryBackupPartitions: ['persist', 'efs', 'modemst1', 'modemst2', 'boot_a/b', 'dtbo', 'vbmeta'],
      stockFactoryRestoreSource: `Official ${exactMatch.manufacturer} Factory Fastboot / MSM package for '${exactMatch.codename}'`,
      recoverySteps: [
        'Back up persist and modemst1/2 (IMEI & sensor calibration) onto an external host before flashing.',
        'Keep factory fastboot ROM ready on host PC to restore stock Android boot/dtbo/vbmeta.',
      ],
      emergencyUnbrickNote: isBeryllium
        ? 'Avoid relocking Mi bootloader on non-stock images.'
        : 'Qualcomm EDL (9008) MSM restore tool recovers OnePlus SDM845/SM8150 devices if persist is intact.',
    },
    officialSources: [
      { label: 'Official OS Images', url: exactMatch.officialDownloadUrl },
      { label: 'Kernel Sources', url: exactMatch.kernelRepoUrl },
    ],
    safetyBoundaries,
  };
}
