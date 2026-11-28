import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import {
  PRESET_DEVICE_PROFILES,
  SMARTPHONE_FEATURE_STATUS_LABELS,
  assessDeviceCompatibility,
  validateImageIsNotGenericRootfs,
  type SmartphoneFeatureStatus,
} from '../src/domain/compatibilityEngine.ts';

let passed = 0;
function test(name: string, fn: () => void) {
  try {
    fn();
    passed += 1;
    console.log(`PASS: ${name}`);
  } catch (err) {
    console.error(`FAIL: ${name}`);
    throw err;
  }
}

test('Mode A: non-rooted Pixel 7 is fully supported rootless without root', () => {
  const pixel = PRESET_DEVICE_PROFILES.find((p) => p.codename === 'panther')!;
  const res = assessDeviceCompatibility(pixel);
  assert.equal(res.rootlessKali.tier, 'FULLY_SUPPORTED');
  assert.equal(res.rootedNetHunter.tier, 'UNSUPPORTED');
  assert.equal(res.nativeLinuxOs.tier, 'UNSUPPORTED');
});

test('Mode B: rooted OnePlus 7 Pro separates Magisk root, NetHunter Lite, and kernel support', () => {
  const op7 = PRESET_DEVICE_PROFILES.find((p) => p.codename === 'guacamole')!;
  const res = assessDeviceCompatibility(op7);
  assert.equal(res.rootedNetHunter.tier, 'FULLY_SUPPORTED');
  assert.equal(res.rootedDetails.magiskDetected, true);
  assert.equal(res.rootedDetails.netHunterLiteSupported, true);
  assert.equal(res.rootedDetails.deviceKernelSupported, true);
  assert.equal(res.nativeResearch.kaliBootableClaimAllowed, false);
});

test('Mode C: OnePlus 6 unlocked reports verified mainline port without falsely claiming Kali native bootable', () => {
  const op6 = PRESET_DEVICE_PROFILES.find((p) => p.codename === 'enchilada')!;
  const res = assessDeviceCompatibility(op6);
  assert.equal(res.nativeResearch.isVerifiedNativePort, true);
  assert.equal(res.nativeResearch.kernelStatus, 'MAINLINE_LINUX');
  assert.equal(res.nativeResearch.kaliBootableClaimAllowed, false);
  assert.ok(res.nativeResearch.recoveryPlan.mandatoryBackupPartitions.includes('persist'));
});

test('Mode C: 14-feature smartphone matrix, 5 exact status labels, and essential phone priority gate hold', () => {
  const expectedIds = [
    'voice_calls',
    'sim_mgmt',
    'sms',
    'mobile_data',
    'camera',
    'gps',
    'wifi_bt',
    'audio',
    'battery',
    'display_touch',
    'lock_crypto',
    'biometrics',
    'usb',
    'power_thermal',
  ];
  const expectedLabels = [
    'Fully supported and tested',
    'Partially supported',
    'Experimental',
    'Unsupported',
    'Not yet verified',
  ];
  assert.deepEqual(Object.values(SMARTPHONE_FEATURE_STATUS_LABELS), expectedLabels);

  const seenStatuses = new Set<SmartphoneFeatureStatus>();
  for (const profile of PRESET_DEVICE_PROFILES) {
    const res = assessDeviceCompatibility(profile);
    const matrix = res.nativeResearch.smartphoneMatrix;
    assert.equal(matrix.length, 14, `${profile.codename} must assess all 14 smartphone features`);
    assert.deepEqual(
      matrix.map((m) => m.id),
      expectedIds
    );
    for (const item of matrix) {
      seenStatuses.add(item.status);
      assert.equal(item.statusLabel, SMARTPHONE_FEATURE_STATUS_LABELS[item.status]);
    }
    assert.ok(
      res.nativeResearch.linuxStackInvestigation.androidDriverWarning.includes('NOT compatible'),
      'Must warn that Android HAL drivers are not compatible with Linux'
    );
  }

  assert.equal(seenStatuses.size, 5, 'Preset profiles must exercise all 5 smartphone feature status tiers');

  const op6 = assessDeviceCompatibility(PRESET_DEVICE_PROFILES.find((p) => p.codename === 'enchilada')!);
  assert.equal(op6.nativeResearch.essentialGate.allEssentialVerified, false);
  assert.equal(op6.nativeResearch.essentialGate.replacementAllowedOnlyWithExplicitAck, true);
  assert.ok(op6.nativeResearch.essentialGate.documentedGaps.length > 0);

  const pixel = assessDeviceCompatibility(PRESET_DEVICE_PROFILES.find((p) => p.codename === 'panther')!);
  assert.equal(pixel.nativeResearch.essentialGate.replacementAllowedOnlyWithExplicitAck, false);
  assert.ok(pixel.nativeResearch.essentialGate.policyStatement.includes('BLOCKED'));
});

test('Mode C: generic Kali rootfs archives are explicitly rejected as OS replacements', () => {
  const rejectedTar = validateImageIsNotGenericRootfs('kalifs-arm64-full.tar.xz');
  const rejectedGsi = validateImageIsNotGenericRootfs('generic-gsi-arm64.img');
  const acceptedPort = validateImageIsNotGenericRootfs('postmarketos-oneplus-enchilada.img.xz');
  assert.equal(rejectedTar.allowed, false);
  assert.equal(rejectedGsi.allowed, false);
  assert.equal(acceptedPort.allowed, true);
});

test('Android source security, compatibility & 14-feature smartphone invariants hold across audited files', () => {
  const root = process.cwd();
  const manifest = fs.readFileSync(path.join(root, 'android/app/src/main/AndroidManifest.xml'), 'utf-8');
  assert.ok(!manifest.includes('MANAGE_EXTERNAL_STORAGE'), 'Must not request MANAGE_EXTERNAL_STORAGE');
  assert.ok(!manifest.includes('REQUEST_INSTALL_PACKAGES'), 'Must not request REQUEST_INSTALL_PACKAGES');
  assert.ok(!manifest.includes('WRITE_EXTERNAL_STORAGE'), 'Must not request legacy WRITE_EXTERNAL_STORAGE');

  const saf = fs.readFileSync(
    path.join(root, 'android/app/src/main/java/com/tawfiq/storage/StorageAccessManager.kt'),
    'utf-8'
  );
  assert.ok(!saf.includes('readBytes()'), 'SAF file verifier must stream bytes rather than buffering full files');

  const bridge = fs.readFileSync(
    path.join(root, 'android/app/src/main/java/com/tawfiq/terminal/TermuxBridge.kt'),
    'utf-8'
  );
  assert.ok(bridge.includes('isSafeExternalUrl'), 'TermuxBridge must validate external URLs strictly');

  const terminalScreen = fs.readFileSync(
    path.join(root, 'android/app/src/main/java/com/tawfiq/terminal/TerminalScreen.kt'),
    'utf-8'
  );
  assert.ok(terminalScreen.includes('keepScreenOn'), 'TerminalScreen must wire terminalKeepScreenAwake');

  const proguard = fs.readFileSync(path.join(root, 'android/app/proguard-rules.pro'), 'utf-8');
  assert.ok(proguard.includes('EnvironmentVerificationWorker'), 'ProGuard must keep WorkManager worker constructor');

  const androidResearch = fs.readFileSync(
    path.join(root, 'android/app/src/main/java/com/tawfiq/nativeos/NativeLinuxResearchEngine.kt'),
    'utf-8'
  );
  assert.ok(androidResearch.includes('Fully supported and tested'));
  assert.ok(androidResearch.includes('Not yet verified'));
  assert.ok(androidResearch.includes('smartphoneMatrix'));
});

test('TAWFIQ Mobile Linux OS configs, smartphone stack probes, and two-product separation invariants hold', () => {
  const root = process.cwd();
  const mobileReadme = fs.readFileSync(path.join(root, 'mobile-os/README.md'), 'utf-8');
  assert.ok(mobileReadme.includes('TAWFIQ Android App'), 'Must document separation from TAWFIQ Android App');
  assert.ok(mobileReadme.includes('TAWFIQ Mobile Linux OS'), 'Must define TAWFIQ Mobile Linux OS target');

  const phocIni = fs.readFileSync(path.join(root, 'mobile-os/phosh/phoc.ini'), 'utf-8');
  assert.ok(phocIni.includes('[output:DSI-1]'), 'phoc.ini must configure smartphone DSI-1 display output');

  const systemdUnit = fs.readFileSync(path.join(root, 'mobile-os/systemd/tawfiq-shell.service'), 'utf-8');
  assert.ok(systemdUnit.includes('User=tawfiq'), 'systemd shell service must run as non-root user tawfiq');

  const telephonyService = fs.readFileSync(path.join(root, 'mobile-os/systemd/tawfiq-telephony.service'), 'utf-8');
  assert.ok(telephonyService.includes('ModemManager.service'), 'Telephony stack must coordinate ModemManager');

  const modemCheck = fs.readFileSync(path.join(root, 'mobile-os/modem/tawfiq-modem-check.sh'), 'utf-8');
  assert.ok(modemCheck.includes('mmcli') && modemCheck.includes('upower'), 'Hardware probe must check modem and power telemetry');

  const stackDoc = fs.readFileSync(
    path.join(root, 'mobile-os/docs/SMARTPHONE_HARDWARE_AND_MODEM_STACK.md'),
    'utf-8'
  );
  assert.ok(stackDoc.includes('ModemManager') && stackDoc.includes('libcamera') && stackDoc.includes('PipeWire'));

  const sudoers = fs.readFileSync(path.join(root, 'mobile-os/security/sudoers-tawfiq'), 'utf-8');
  assert.ok(!sudoers.includes('ALL=(ALL) NOPASSWD: ALL'), 'Must not grant passwordless full root sudo');

  const rollback = fs.readFileSync(path.join(root, 'mobile-os/recovery/backup-and-rollback.sh'), 'utf-8');
  assert.ok(rollback.includes('persist.img') && rollback.includes('modemst1.bin'), 'Must enforce critical partition backups');
  assert.ok(!rollback.includes('fastboot oem unlock'), 'Rollback audit script must never auto-unlock bootloaders');

  const targetsJson = JSON.parse(
    fs.readFileSync(path.join(root, 'mobile-os/devices/supported-targets.json'), 'utf-8')
  );
  assert.equal(targetsJson.schemaVersion, '2.0.0');
  const panther = targetsJson.targets.find((t: { codename: string }) => t.codename === 'panther');
  assert.equal(panther.nativePortStatus, 'Unsupported', 'Pixel 7 must remain Unsupported for native Linux replacement');
  for (const target of targetsJson.targets) {
    assert.equal(Object.keys(target.smartphoneMatrix).length, 14, `${target.codename} JSON matrix must have 14 entries`);
  }
});

console.log(`\nAll ${passed} TAWFIQ verification checks passed.`);
