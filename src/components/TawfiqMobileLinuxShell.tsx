import React, { useMemo, useRef, useState } from 'react';
import {
  Activity,
  AppWindow,
  ArrowLeft,
  BatteryCharging,
  Bluetooth,
  Camera,
  Check,
  ChevronRight,
  Cpu,
  Download,
  FileText,
  Fingerprint,
  Folder,
  HardDrive,
  Lock,
  MapPin,
  MessageSquare,
  MonitorSmartphone,
  Package,
  Phone,
  Radio,
  RotateCw,
  Search,
  Settings,
  Shield,
  ShieldAlert,
  SlidersHorizontal,
  Sun,
  Terminal,
  Trash2,
  Usb,
  UserCheck,
  Volume2,
  Wifi,
  WifiOff,
  X,
} from 'lucide-react';
import {
  DeviceProfile,
  FullCompatibilityAssessment,
} from '../domain/compatibilityEngine';

type ShellAppId =
  | 'home'
  | 'launcher'
  | 'overview'
  | 'dialer'
  | 'sms'
  | 'camera_gps'
  | 'lock_bio'
  | 'terminal'
  | 'kali_tools'
  | 'files'
  | 'packages'
  | 'settings'
  | 'power'
  | 'network'
  | 'display'
  | 'security'
  | 'recovery';

type PowerProfile = 'Powersave' | 'Balanced' | 'Performance';
type UiScale = 100 | 125 | 150;

interface MobileNotification {
  id: string;
  source: string;
  title: string;
  body: string;
  time: string;
}

interface LinuxPackage {
  name: string;
  version: string;
  sizeMb: number;
  category: 'Shell' | 'Security' | 'System';
  summary: string;
  installed: boolean;
}

interface Props {
  profile: DeviceProfile;
  assessment: FullCompatibilityAssessment;
  onSwitchToAndroidApp: () => void;
}

const INITIAL_PACKAGES: LinuxPackage[] = [
  { name: 'phosh', version: '0.41.1', sizeMb: 42, category: 'Shell', summary: 'Wayland mobile shell & gesture compositor', installed: true },
  { name: 'kali-linux-core', version: '2024.4', sizeMb: 480, category: 'System', summary: 'Core Kali ARM64 base system utilities', installed: true },
  { name: 'nmap', version: '7.95', sizeMb: 28, category: 'Security', summary: 'Network discovery & port scanner', installed: true },
  { name: 'tshark', version: '4.4.1', sizeMb: 64, category: 'Security', summary: 'Terminal packet capture analyzer', installed: true },
  { name: 'iw', version: '6.9', sizeMb: 2, category: 'Security', summary: 'nl80211 wireless configuration tool', installed: true },
  { name: 'openssh-client', version: '9.8p1', sizeMb: 6, category: 'System', summary: 'Secure shell remote access client', installed: true },
  { name: 'ufw', version: '0.36.2', sizeMb: 3, category: 'System', summary: 'Host firewall helper for mobile interfaces', installed: true },
  { name: 'aircrack-ng', version: '1.7', sizeMb: 18, category: 'Security', summary: '802.11 audit suite (requires monitor-capable radio)', installed: false },
  { name: 'nikto', version: '2.5.0', sizeMb: 14, category: 'Security', summary: 'Web server diagnostic scanner', installed: false },
];

export const TawfiqMobileLinuxShell: React.FC<Props> = ({
  profile,
  assessment,
  onSwitchToAndroidApp,
}) => {
  const native = assessment.nativeResearch;
  const wifiSubsystem = native.hardwareMatrix.find((h) =>
    h.subsystem.toLowerCase().includes('wi-fi')
  );
  const radioHardwareSupported =
    wifiSubsystem?.status === 'WORKING' || wifiSubsystem?.status === 'PARTIAL';
  const wifiFullyWorking = wifiSubsystem?.status === 'WORKING';

  const [activeApp, setActiveApp] = useState<ShellAppId>('home');
  const [openApps, setOpenApps] = useState<ShellAppId[]>(['terminal', 'kali_tools', 'files']);
  const [shadeOpen, setShadeOpen] = useState(false);
  const [landscape, setLandscape] = useState(false);
  const [autoRotate, setAutoRotate] = useState(true);
  const [uiScale, setUiScale] = useState<UiScale>(100);
  const [brightness, setBrightness] = useState(78);
  const [flashlightOn, setFlashlightOn] = useState(false);

  const [wifiEnabled, setWifiEnabled] = useState(wifiFullyWorking);
  const [btEnabled, setBtEnabled] = useState(wifiFullyWorking);
  const [connectedSsid, setConnectedSsid] = useState<string | null>(
    wifiFullyWorking ? 'Lab-5GHz-WPA3' : null
  );
  const [pairedBt, setPairedBt] = useState<string | null>(null);

  const [powerProfile, setPowerProfile] = useState<PowerProfile>('Balanced');
  const [screenTimeout, setScreenTimeout] = useState<'30s' | '1m' | '5m'>('1m');
  const [usbMode, setUsbMode] = useState<'USB-PD Charge' | 'USB OTG Host' | 'RNDIS Ethernet'>('USB-PD Charge');

  const [essentialAcknowledged, setEssentialAcknowledged] = useState(
    native.essentialGate.allEssentialVerified
  );
  const [dialDigits, setDialDigits] = useState('');
  const [callStatusMsg, setCallStatusMsg] = useState<string | null>(null);
  const [smsDraft, setSmsDraft] = useState('');
  const [smsMessages, setSmsMessages] = useState<
    { id: string; from: string; body: string; time: string }[]
  >([
    {
      id: 'm1',
      from: 'Carrier',
      body: native.isVerifiedNativePort
        ? 'SIM registered on 4G LTE via ModemManager (QMI/QRTR). VoLTE requires IMS.'
        : `Cellular modem disabled in shell preview for ${profile.codename}.`,
      time: '14:12',
    },
  ]);
  const [cameraLens, setCameraLens] = useState<'REAR' | 'FRONT'>('REAR');
  const [audioOutput, setAudioOutput] = useState<'Speaker' | 'Earpiece' | 'Headset'>('Speaker');
  const [screenLockedPreview, setScreenLockedPreview] = useState(false);

  const [appArmorEnforcing, setAppArmorEnforcing] = useState(true);
  const [firewallEnabled, setFirewallEnabled] = useState(true);
  const [sshKeyOnly, setSshKeyOnly] = useState(true);
  const [sudoRequirePassword, setSudoRequirePassword] = useState(true);

  const featureStatus = (id: string) =>
    native.smartphoneMatrix.find((f) => f.id === id);

  const callsFeat = featureStatus('voice_calls');
  const simFeat = featureStatus('sim_mgmt');
  const smsFeat = featureStatus('sms');
  const dataFeat = featureStatus('mobile_data');
  const cameraFeat = featureStatus('camera');
  const gpsFeat = featureStatus('gps');
  const audioFeat = featureStatus('audio');
  const bioFeat = featureStatus('biometrics');
  const lockFeat = featureStatus('lock_crypto');
  const usbFeat = featureStatus('usb');

  const [notifications, setNotifications] = useState<MobileNotification[]>([
    {
      id: 'n1',
      source: 'systemd-port',
      title: native.isVerifiedNativePort
        ? `Kernel: ${native.kernelStatus}`
        : `Android Fallback Required (${profile.codename})`,
      body: native.isVerifiedNativePort
        ? `${native.portName} shell target active with recovery partitions preserved.`
        : `No verified Linux kernel for '${profile.codename}'. Keep Android intact.`,
      time: 'now',
    },
    {
      id: 'n2',
      source: 'upowerd',
      title: `Battery ${profile.batteryPercent}% · ${profile.thermalStatus}`,
      body: `Power governor running in Balanced profile.`,
      time: '4m ago',
    },
    {
      id: 'n3',
      source: 'apparmor',
      title: 'tawfiq-tools profile active',
      body: 'Block device writes (/dev/block, /boot) denied for diagnostic apps.',
      time: '12m ago',
    },
  ]);

  const [packages, setPackages] = useState<LinuxPackage[]>(INITIAL_PACKAGES);
  const [pkgSearch, setPkgSearch] = useState('');
  const [launcherSearch, setLauncherSearch] = useState('');

  const [terminalInput, setTerminalInput] = useState('');
  const [terminalHistory, setTerminalHistory] = useState<
    { cmd: string; out: string; warn?: boolean }[]
  >([
    {
      cmd: 'uname -a',
      out: native.isVerifiedNativePort
        ? `Linux ${profile.codename} 6.6.32-postmarketos-qcom #1-Alpine SMP PREEMPT aarch64 GNU/Linux`
        : `PREVIEW ONLY — No verified mainline kernel for ${profile.codename} (${profile.socInfo})`,
      warn: !native.isVerifiedNativePort,
    },
  ]);

  const [selectedToolOutput, setSelectedToolOutput] = useState<string | null>(null);
  const [currentDir, setCurrentDir] = useState<string>('/home/tawfiq');
  const [inspectedFile, setInspectedFile] = useState<{ name: string; content: string } | null>(null);

  const [backedUpPartitions, setBackedUpPartitions] = useState<Record<string, boolean>>(() =>
    Object.fromEntries(
      native.recoveryPlan.mandatoryBackupPartitions.map((part, idx) => [part, idx < 2])
    )
  );

  // Gesture tracking for top shade and bottom home bar swipe
  const gestureStartY = useRef<number | null>(null);

  const openShellApp = (id: ShellAppId) => {
    setActiveApp(id);
    setShadeOpen(false);
    if (id !== 'home' && id !== 'launcher' && id !== 'overview') {
      setOpenApps((prev) => (prev.includes(id) ? prev : [...prev, id]));
    }
  };

  const closeOpenApp = (id: ShellAppId) => {
    setOpenApps((prev) => prev.filter((item) => item !== id));
    if (activeApp === id) {
      setActiveApp('overview');
    }
  };

  const runTerminalCmd = (raw: string) => {
    const cmd = raw.trim();
    if (!cmd) return;
    if (cmd === 'clear') {
      setTerminalHistory([]);
      setTerminalInput('');
      return;
    }
    let out = '';
    let warn = false;
    if (cmd === 'uname -a') {
      out = native.isVerifiedNativePort
        ? `Linux ${profile.codename} 6.6.32-postmarketos-qcom aarch64 Wayland/Phosh`
        : `UNSUPPORTED TARGET (${profile.codename}): Android host kernel ${profile.kernelVersion} remains required.`;
      warn = !native.isVerifiedNativePort;
    } else if (cmd === 'upower -d') {
      out = `Device: /org/freedesktop/UPower/devices/battery_bms\n  percentage: ${profile.batteryPercent}%\n  profile: ${powerProfile.toLowerCase()}\n  thermal: ${profile.thermalStatus}`;
    } else if (cmd === 'ip addr') {
      out = radioHardwareSupported && wifiEnabled
        ? `2: wlan0: <BROADCAST,MULTICAST,UP> mtu 1500\n    inet 192.168.40.18/24 brd 192.168.40.255`
        : `wlan0: NO LINK (${wifiSubsystem?.driverNotes ?? 'Driver unavailable'})`;
      warn = !radioHardwareSupported;
    } else if (cmd === 'lsmod') {
      out = native.isVerifiedNativePort
        ? `msm 1126400 4 (Freedreno DRM)\nath10k_snoc 69632 0\nhci_qca 49152 0\niio_sensor_proxy 16384 1`
        : `No mainline Linux modules loaded for '${profile.codename}'. Vendor Android blobs only.`;
      warn = !native.isVerifiedNativePort;
    } else if (cmd === 'id') {
      out = `uid=1000(tawfiq) gid=1000(tawfiq) groups=1000(tawfiq),27(sudo),112(netdev),118(bluetooth)`;
    } else if (cmd === 'apt list --installed') {
      out = packages
        .filter((p) => p.installed)
        .map((p) => `${p.name}/${p.version} arm64 [installed]`)
        .join('\n');
    } else if (cmd === 'df -h') {
      const usedPkgMb = packages
        .filter((p) => p.installed)
        .reduce((acc, p) => acc + p.sizeMb, 0);
      out = `/dev/mapper/tawfiq-root   free=${profile.freeStorageMb}MB   pkg-used=${usedPkgMb}MB`;
    } else if (cmd === 'help') {
      out = 'Commands: uname -a, upower -d, ip addr, lsmod, id, apt list --installed, df -h, clear';
    } else {
      out = `tawfiq-shell: command '${cmd}' logged in preview shell. Available: help, uname -a, upower -d, ip addr, lsmod, df -h, id`;
      warn = true;
    }
    setTerminalHistory((prev) => [...prev, { cmd, out, warn }]);
    setTerminalInput('');
  };

  const runKaliDiagnostic = (tool: 'nmap' | 'tshark' | 'iw' | 'ss' | 'ssh') => {
    if (tool === 'nmap') {
      setSelectedToolOutput(
        `nmap -sn 192.168.40.0/24\nHost 192.168.40.1 is up (0.0021s latency).\nHost 192.168.40.18 (${profile.codename}) is up.\nScan scoped to local subnet under AppArmor profile tawfiq-tools.`
      );
    } else if (tool === 'tshark') {
      setSelectedToolOutput(
        radioHardwareSupported
          ? `tshark -D\n1. wlan0 (ath10k_snoc)\n2. lo (Loopback)\nCaptures written to /home/tawfiq/captures/ with non-root dumpcap.`
          : `tshark -D blocked on radio: ${wifiSubsystem?.driverNotes ?? 'No mainline network driver for this device.'}`
      );
    } else if (tool === 'iw') {
      setSelectedToolOutput(
        wifiFullyWorking
          ? `iw phy0 info (${profile.codename})\nDriver: ath10k_snoc (WCN3990)\nSupported modes: managed, P2P-client. External USB OTG ath9k_htc required for active packet injection.`
          : `iw phy0 unavailable: Internal Wi-Fi driver for '${profile.codename}' is ${wifiSubsystem?.status ?? 'UNSUPPORTED'}.`
      );
    } else if (tool === 'ss') {
      setSelectedToolOutput(
        `ss -tulpn\nNetid  State   Local Address:Port   Process\ntcp    LISTEN  127.0.0.1:22         sshd (key-only=${sshKeyOnly ? 'yes' : 'no'})\nufw firewall: ${firewallEnabled ? 'ACTIVE (deny incoming)' : 'INACTIVE'}`
      );
    } else {
      setSelectedToolOutput(
        `ssh -o PubkeyAuthentication=yes tawfiq@lab-gateway\nKey store: /home/tawfiq/.ssh/id_ed25519 (0600)`
      );
    }
  };

  const fileSystem: Record<
    string,
    { name: string; type: 'dir' | 'file'; mode: string; size: string; content?: string }[]
  > = useMemo(
    () => ({
      '/home/tawfiq': [
        { name: 'captures', type: 'dir', mode: 'drwxr-xr-x', size: '4 KB' },
        { name: '.ssh', type: 'dir', mode: 'drwx------', size: '4 KB' },
        {
          name: 'device-port.txt',
          type: 'file',
          mode: '-rw-r--r--',
          size: '412 B',
          content: `Codename: ${profile.codename}\nSoC: ${profile.socInfo}\nPort: ${native.portName ?? 'UNSUPPORTED'}\nKernel: ${native.kernelStatus}\nAndroid Fallback: REQUIRED`,
        },
      ],
      '/home/tawfiq/captures': [
        {
          name: 'wlan0-baseline.pcapng.meta',
          type: 'file',
          mode: '-rw-r-----',
          size: '1.2 KB',
          content: `Captured by non-root user tawfiq under AppArmor tawfiq-tools profile.`,
        },
      ],
      '/etc/tawfiq': [
        {
          name: 'phoc.ini',
          type: 'file',
          mode: '-rw-r--r--',
          size: '490 B',
          content: `[output:DSI-1]\nmode = ${profile.displayResolution}@60\nscale = ${uiScale === 100 ? '2' : uiScale === 125 ? '2.5' : '3'}\ntransform = ${landscape ? '90' : 'normal'}`,
        },
        {
          name: 'tawfiq-shell.service',
          type: 'file',
          mode: '-rw-r--r--',
          size: '620 B',
          content: `User=tawfiq\nXDG_CURRENT_DESKTOP=Phosh:GNOME\nExecStart=/usr/bin/phoc -C /etc/tawfiq/phoc.ini -E /usr/libexec/phosh`,
        },
      ],
      '/boot': [
        {
          name: native.deviceTreeAndVendor.dtbRequirement.split(' ')[0] || 'unverified.dtb',
          type: 'file',
          mode: '-rw-r--r--',
          size: native.isVerifiedNativePort ? '348 KB' : '0 B',
          content: native.deviceTreeAndVendor.dtbRequirement,
        },
      ],
      '/mnt/android-persist-backup': native.recoveryPlan.mandatoryBackupPartitions.map((part) => ({
        name: `${part}.img`,
        type: 'file' as const,
        mode: '-r--------',
        size: backedUpPartitions[part] ? '32.0 MB' : 'MISSING',
        content: backedUpPartitions[part]
          ? `Verified off-device backup marker for partition '${part}'.`
          : `Mandatory partition '${part}' has NOT been marked backed up.`,
      })),
    }),
    [profile, native, uiScale, landscape, backedUpPartitions]
  );

  const appCatalog: { id: ShellAppId; label: string; category: string; icon: React.ComponentType<{ className?: string }> }[] = [
    { id: 'dialer', label: 'Phone & SIM', category: 'Telephony', icon: Phone },
    { id: 'sms', label: 'Messages', category: 'SMS', icon: MessageSquare },
    { id: 'camera_gps', label: 'Camera & GPS', category: 'Media/GNSS', icon: Camera },
    { id: 'lock_bio', label: 'Audio & Lock', category: 'Core OS', icon: Fingerprint },
    { id: 'network', label: 'Wi-Fi & BT', category: 'Radios', icon: Wifi },
    { id: 'power', label: 'Battery & USB', category: 'Power', icon: BatteryCharging },
    { id: 'display', label: 'Display', category: 'Screen', icon: MonitorSmartphone },
    { id: 'recovery', label: 'Recovery', category: 'Android OS', icon: HardDrive },
    { id: 'terminal', label: 'Terminal', category: 'Shell', icon: Terminal },
    { id: 'kali_tools', label: 'Kali Tools', category: 'Security', icon: Shield },
    { id: 'files', label: 'Files', category: 'System', icon: Folder },
    { id: 'packages', label: 'Packages', category: 'Apps', icon: Package },
    { id: 'security', label: 'Users & Sec', category: 'Privacy', icon: UserCheck },
    { id: 'settings', label: 'Settings', category: 'System', icon: Settings },
  ];

  const filteredApps = appCatalog.filter((a) =>
    a.label.toLowerCase().includes(launcherSearch.trim().toLowerCase())
  );

  const filteredPackages = packages.filter(
    (p) =>
      p.name.toLowerCase().includes(pkgSearch.trim().toLowerCase()) ||
      p.summary.toLowerCase().includes(pkgSearch.trim().toLowerCase())
  );

  const textScaleClass =
    uiScale === 150 ? 'text-[13px]' : uiScale === 125 ? 'text-[12px]' : 'text-[11px]';

  const completedBackups = Object.values(backedUpPartitions).filter(Boolean).length;
  const totalRequiredBackups = native.recoveryPlan.mandatoryBackupPartitions.length;

  return (
    <div className="space-y-4">
      {/* Hardware Frame Controls (outside the phone OS screen) */}
      <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-[#243040] bg-[#121820] px-3.5 py-2.5 text-xs">
        <div className="flex items-center gap-2 text-slate-300">
          <MonitorSmartphone className="h-4 w-4 text-cyan-400" />
          <span className="font-medium text-white">Phosh Mobile Shell</span>
          <span className="text-slate-500">·</span>
          <span className={native.isVerifiedNativePort ? 'text-emerald-400 font-mono' : 'text-amber-400 font-mono'}>
            {native.isVerifiedNativePort ? native.exactCodename : `${native.exactCodename} (Preview)`}
          </span>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setLandscape((v) => !v)}
            className="inline-flex min-h-[36px] items-center gap-1.5 rounded-lg border border-[#243040] bg-[#0B0F14] px-2.5 py-1 text-[11px] font-medium text-slate-200 hover:border-cyan-500/50 transition-colors"
          >
            <RotateCw className="h-3.5 w-3.5 text-cyan-400" />
            {landscape ? 'Portrait' : 'Landscape'}
          </button>
          <button
            type="button"
            onClick={() => setShadeOpen((v) => !v)}
            className="inline-flex min-h-[36px] items-center gap-1.5 rounded-lg border border-[#243040] bg-[#0B0F14] px-2.5 py-1 text-[11px] font-medium text-slate-200 hover:border-cyan-500/50 transition-colors"
          >
            <SlidersHorizontal className="h-3.5 w-3.5 text-cyan-400" />
            {shadeOpen ? 'Close Shade' : 'Pull Shade'}
          </button>
        </div>
      </div>

      {/* Smartphone Hardware Frame */}
      <div
        className={`mx-auto rounded-[32px] border border-[#2B394B] bg-[#070A0E] p-3 shadow-2xl transition-all duration-200 ${
          landscape ? 'w-full max-w-[640px]' : 'w-full max-w-[390px]'
        }`}
      >
        <div
          className={`relative flex flex-col overflow-hidden rounded-[24px] border border-[#1E293B] bg-[#0C1219] text-slate-100 select-none ${
            landscape ? 'h-[400px]' : 'h-[630px]'
          } ${textScaleClass}`}
          style={{ filter: `brightness(${Math.max(55, brightness)}%)` }}
        >
          {/* 3 & 5. Top Gesture Status Bar (Tap or Swipe Down for Notification + Quick Settings Shade) */}
          <button
            type="button"
            aria-label="Open mobile notification and quick settings shade"
            onClick={() => setShadeOpen((prev) => !prev)}
            onPointerDown={(e) => {
              gestureStartY.current = e.clientY;
            }}
            onPointerUp={(e) => {
              if (gestureStartY.current !== null && e.clientY - gestureStartY.current > 24) {
                setShadeOpen(true);
              }
              gestureStartY.current = null;
            }}
            className="flex min-h-[44px] w-full shrink-0 items-center justify-between border-b border-[#1A2431] bg-[#090E14] px-4 text-[11px] font-mono text-slate-300 tabular-nums hover:bg-[#0F1722] transition-colors"
          >
            <div className="flex items-center gap-2">
              <span className="font-semibold text-white">14:36</span>
              <span className="text-slate-500">·</span>
              <span>{notifications.length} alerts</span>
            </div>
            <div className="flex items-center gap-2.5">
              {wifiEnabled && radioHardwareSupported ? (
                <Wifi className="h-3.5 w-3.5 text-cyan-400" />
              ) : (
                <WifiOff className="h-3.5 w-3.5 text-slate-500" />
              )}
              <Bluetooth className={`h-3.5 w-3.5 ${btEnabled && radioHardwareSupported ? 'text-sky-400' : 'text-slate-600'}`} />
              <span>{profile.batteryPercent}%</span>
            </div>
          </button>

          {/* 3 & 4. Pull-down Notification Panel + Quick Settings Shade */}
          {shadeOpen && (
            <div className="absolute inset-x-0 top-[44px] bottom-0 z-30 flex flex-col justify-between bg-[#090E14]/95 backdrop-blur-md p-4 overflow-y-auto">
              <div className="space-y-4">
                {/* Quick Settings Grid */}
                <div>
                  <div className="mb-2 flex items-center justify-between">
                    <span className="font-display text-xs font-semibold text-white">Quick Settings</span>
                    <span className="font-mono text-[10px] text-slate-400">
                      {profile.codename} · {powerProfile}
                    </span>
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    <button
                      type="button"
                      disabled={!radioHardwareSupported}
                      onClick={() => setWifiEnabled((v) => !v)}
                      className={`min-h-[48px] rounded-2xl border px-3 py-2 text-left transition-colors ${
                        !radioHardwareSupported
                          ? 'border-[#243040] bg-[#121820] text-slate-500 opacity-70'
                          : wifiEnabled
                            ? 'border-cyan-500/60 bg-cyan-500/15 text-white'
                            : 'border-[#243040] bg-[#121820] text-slate-300'
                      }`}
                    >
                      <div className="flex items-center gap-2 font-medium">
                        <Wifi className="h-4 w-4 text-cyan-400" />
                        <span>Wi-Fi</span>
                      </div>
                      <div className="mt-0.5 text-[10px] text-slate-400 truncate">
                        {!radioHardwareSupported
                          ? 'Driver missing'
                          : wifiEnabled
                            ? connectedSsid ?? 'On'
                            : 'Off'}
                      </div>
                    </button>

                    <button
                      type="button"
                      disabled={!radioHardwareSupported}
                      onClick={() => setBtEnabled((v) => !v)}
                      className={`min-h-[48px] rounded-2xl border px-3 py-2 text-left transition-colors ${
                        !radioHardwareSupported
                          ? 'border-[#243040] bg-[#121820] text-slate-500 opacity-70'
                          : btEnabled
                            ? 'border-sky-500/60 bg-sky-500/15 text-white'
                            : 'border-[#243040] bg-[#121820] text-slate-300'
                      }`}
                    >
                      <div className="flex items-center gap-2 font-medium">
                        <Bluetooth className="h-4 w-4 text-sky-400" />
                        <span>Bluetooth</span>
                      </div>
                      <div className="mt-0.5 text-[10px] text-slate-400 truncate">
                        {!radioHardwareSupported ? 'Unsupported' : btEnabled ? pairedBt ?? 'Ready' : 'Off'}
                      </div>
                    </button>

                    <button
                      type="button"
                      onClick={() => {
                        setAutoRotate((v) => !v);
                        setLandscape((v) => !v);
                      }}
                      className={`min-h-[48px] rounded-2xl border px-3 py-2 text-left transition-colors ${
                        autoRotate
                          ? 'border-cyan-500/60 bg-cyan-500/15 text-white'
                          : 'border-[#243040] bg-[#121820] text-slate-300'
                      }`}
                    >
                      <div className="flex items-center gap-2 font-medium">
                        <RotateCw className="h-4 w-4 text-cyan-400" />
                        <span>Rotation</span>
                      </div>
                      <div className="mt-0.5 text-[10px] text-slate-400">
                        {landscape ? 'Landscape' : 'Portrait'} · {autoRotate ? 'Auto' : 'Locked'}
                      </div>
                    </button>

                    <button
                      type="button"
                      onClick={() =>
                        setPowerProfile((p) =>
                          p === 'Balanced' ? 'Powersave' : p === 'Powersave' ? 'Performance' : 'Balanced'
                        )
                      }
                      className="min-h-[48px] rounded-2xl border border-[#243040] bg-[#121820] px-3 py-2 text-left text-slate-200 hover:border-cyan-500/40"
                    >
                      <div className="flex items-center gap-2 font-medium">
                        <BatteryCharging className="h-4 w-4 text-emerald-400" />
                        <span>Power Mode</span>
                      </div>
                      <div className="mt-0.5 text-[10px] text-slate-400">{powerProfile}</div>
                    </button>
                  </div>

                  {/* Brightness + Flashlight row */}
                  <div className="mt-2.5 flex items-center gap-2 rounded-2xl border border-[#243040] bg-[#121820] px-3 py-2">
                    <Sun className="h-4 w-4 text-amber-300 shrink-0" />
                    <input
                      type="range"
                      min={55}
                      max={100}
                      value={brightness}
                      onChange={(e) => setBrightness(Number(e.target.value))}
                      aria-label="Screen brightness"
                      className="w-full accent-cyan-400"
                    />
                    <button
                      type="button"
                      onClick={() => setFlashlightOn((v) => !v)}
                      className={`min-h-[36px] rounded-xl px-2.5 text-[10px] font-medium shrink-0 ${
                        flashlightOn ? 'bg-amber-400 text-slate-950' : 'border border-[#243040] text-slate-300'
                      }`}
                    >
                      Torch {flashlightOn ? 'ON' : 'OFF'}
                    </button>
                  </div>
                </div>

                {/* Notifications */}
                <div className="space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="font-display text-xs font-semibold text-white">Notifications</span>
                    {notifications.length > 0 && (
                      <button
                        type="button"
                        onClick={() => setNotifications([])}
                        className="min-h-[32px] px-2 text-[11px] text-cyan-400 hover:underline"
                      >
                        Clear all
                      </button>
                    )}
                  </div>
                  {notifications.length === 0 ? (
                    <div className="rounded-2xl border border-[#1E293B] bg-[#121820] p-3 text-center text-slate-400">
                      No active mobile system notifications.
                    </div>
                  ) : (
                    notifications.map((n) => (
                      <div
                        key={n.id}
                        className="rounded-2xl border border-[#243040] bg-[#121820] p-3 flex items-start justify-between gap-2"
                      >
                        <div className="space-y-0.5 min-w-0">
                          <div className="font-mono text-[10px] text-cyan-300">
                            {n.source} · {n.time}
                          </div>
                          <div className="font-semibold text-white">{n.title}</div>
                          <p className="text-[11px] text-slate-400 leading-snug">{n.body}</p>
                        </div>
                        <button
                          type="button"
                          aria-label={`Dismiss ${n.title}`}
                          onClick={() =>
                            setNotifications((prev) => prev.filter((item) => item.id !== n.id))
                          }
                          className="min-h-[44px] min-w-[44px] flex items-center justify-center text-slate-400 hover:text-white shrink-0"
                        >
                          <X className="h-4 w-4" />
                        </button>
                      </div>
                    ))
                  )}
                </div>
              </div>

              <button
                type="button"
                onClick={() => setShadeOpen(false)}
                className="mt-3 min-h-[44px] w-full rounded-2xl border border-[#243040] bg-[#121820] text-xs font-medium text-slate-200"
              >
                Swipe Up / Close Shade
              </button>
            </div>
          )}

          {/* Active Sub-App Compact Header Bar (when not on home) */}
          {activeApp !== 'home' && (
            <div className="flex min-h-[48px] shrink-0 items-center justify-between border-b border-[#1E293B] bg-[#0E141C] px-3">
              <button
                type="button"
                onClick={() => setActiveApp('home')}
                className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl text-slate-300 hover:bg-[#16202C] hover:text-white"
                aria-label="Back to Mobile Linux Home"
              >
                <ArrowLeft className="h-4 w-4" />
              </button>
              <span className="font-display text-sm font-semibold text-white truncate">
                {activeApp === 'launcher'
                  ? 'Applications'
                  : activeApp === 'overview'
                    ? `Open Apps (${openApps.length})`
                    : appCatalog.find((a) => a.id === activeApp)?.label ?? 'TAWFIQ OS'}
              </span>
              <button
                type="button"
                onClick={() => setActiveApp('launcher')}
                className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl text-cyan-400 hover:bg-[#16202C]"
                aria-label="Open App Launcher"
              >
                <AppWindow className="h-4 w-4" />
              </button>
            </div>
          )}

          {/* Scrollable Mobile Viewport */}
          <div className="flex-1 overflow-y-auto p-3.5 space-y-3.5">
            {/* 1. FULL-SCREEN MOBILE HOME SCREEN */}
            {activeApp === 'home' && (
              <div className="space-y-4">
                <div className="pt-2 text-center space-y-1">
                  <div className="font-display text-4xl font-bold tracking-tight text-white tabular-nums">
                    14:36
                  </div>
                  <div className="font-mono text-[11px] text-slate-400">
                    TAWFIQ Mobile Linux OS · Phosh Wayland
                  </div>
                </div>

                {/* Honest Hardware Readiness Card */}
                <div
                  className={`rounded-2xl border p-3.5 space-y-2 ${
                    native.isVerifiedNativePort
                      ? 'border-emerald-500/40 bg-[#111A24]'
                      : 'border-amber-500/50 bg-[#14171D]'
                  }`}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-semibold text-white">
                      {profile.manufacturer} {profile.model} ({profile.codename})
                    </span>
                    <span
                      className={`font-mono text-[10px] font-semibold ${
                        native.isVerifiedNativePort ? 'text-emerald-400' : 'text-amber-400'
                      }`}
                    >
                      {native.isVerifiedNativePort ? 'VERIFIED PORT' : 'SHELL PREVIEW'}
                    </span>
                  </div>
                  <p className="text-[11px] text-slate-300 leading-relaxed">
                    {native.isVerifiedNativePort
                      ? `${native.portName} using ${native.kernelStatus}. Keep Android backups intact until full verification.`
                      : `No bootable Linux kernel exists for '${profile.codename}'. Keep Android as your recoverable OS and use the TAWFIQ Android App for Termux Kali.`}
                  </p>
                  {!native.isVerifiedNativePort && (
                    <button
                      type="button"
                      onClick={onSwitchToAndroidApp}
                      className="min-h-[44px] w-full rounded-xl bg-cyan-500/15 border border-cyan-500/40 px-3 text-[11px] font-semibold text-cyan-300"
                    >
                      Open TAWFIQ Android App (Safe Rootless Mode)
                    </button>
                  )}
                </div>

                {/* Primary Smartphone-First Mobile Shortcuts (Calls, SMS, Camera, Battery ahead of Security) */}
                <div className={`grid gap-2.5 ${landscape ? 'grid-cols-4' : 'grid-cols-2'}`}>
                  {(
                    [
                      ['dialer', 'Phone & SIM', callsFeat?.statusLabel ?? 'Check', Phone, 'text-emerald-400'],
                      ['sms', 'SMS Messages', smsFeat?.statusLabel ?? 'Check', MessageSquare, 'text-cyan-400'],
                      ['camera_gps', 'Camera & GPS', cameraFeat?.statusLabel ?? 'Check', Camera, 'text-amber-300'],
                      ['lock_bio', 'Audio & Lock', lockFeat?.statusLabel ?? 'Check', Lock, 'text-sky-400'],
                      ['power', 'Battery & USB', `${profile.batteryPercent}% · ${usbMode.split(' ')[0]}`, BatteryCharging, 'text-emerald-400'],
                      ['recovery', 'Android Backup', `${completedBackups}/${totalRequiredBackups} partitions`, HardDrive, 'text-rose-400'],
                      ['terminal', 'Mobile Terminal', 'kgx · bash', Terminal, 'text-cyan-300'],
                      ['kali_tools', 'Kali Tools', essentialAcknowledged ? 'Ready' : 'Priority Gate', Shield, 'text-amber-400'],
                    ] as const
                  ).map(([id, title, sub, Icon, tone]) => (
                    <button
                      key={id}
                      type="button"
                      onClick={() => openShellApp(id)}
                      className="min-h-[68px] rounded-2xl border border-[#243040] bg-[#121820] p-3 text-left hover:border-cyan-500/50 active:scale-[0.98] transition-all flex flex-col justify-between"
                    >
                      <Icon className={`h-5 w-5 ${tone}`} />
                      <div className="mt-2">
                        <div className="font-semibold text-white">{title}</div>
                        <div className="font-mono text-[10px] text-slate-400 truncate">{sub}</div>
                      </div>
                    </button>
                  ))}
                </div>

                <button
                  type="button"
                  onClick={() => openShellApp('launcher')}
                  className="min-h-[48px] w-full rounded-2xl border border-[#243040] bg-[#121820] px-4 font-semibold text-slate-200 hover:border-cyan-500/40 flex items-center justify-between"
                >
                  <span>All Mobile OS Apps ({appCatalog.length})</span>
                  <ChevronRight className="h-4 w-4 text-slate-400" />
                </button>
              </div>
            )}

            {/* PHONE & SIM DIALER (Calls + SIM + 4G/5G Data) */}
            {activeApp === 'dialer' && (
              <div className="space-y-3">
                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3 space-y-1.5 text-[11px]">
                  <div className="flex justify-between">
                    <span className="font-semibold text-white">Voice &amp; Cellular Stack</span>
                    <span className="font-mono text-cyan-300">{callsFeat?.statusLabel}</span>
                  </div>
                  <div className="flex justify-between font-mono text-[10px]">
                    <span className="text-slate-400">SIM Card</span>
                    <span>{simFeat?.statusLabel}</span>
                  </div>
                  <div className="flex justify-between font-mono text-[10px]">
                    <span className="text-slate-400">4G / 5G Data</span>
                    <span>{dataFeat?.statusLabel}</span>
                  </div>
                  <p className="text-[10px] text-slate-400 pt-1">{callsFeat?.driverAndFirmware}</p>
                </div>

                <div className="rounded-2xl border border-[#243040] bg-[#070A0E] px-3.5 py-2.5 flex items-center justify-between">
                  <span className="font-mono text-base tracking-wider text-white">
                    {dialDigits || 'Enter number...'}
                  </span>
                  {dialDigits && (
                    <button
                      type="button"
                      onClick={() => setDialDigits((d) => d.slice(0, -1))}
                      className="min-h-[36px] px-2 text-xs text-slate-400 hover:text-white"
                    >
                      Del
                    </button>
                  )}
                </div>

                <div className="grid grid-cols-3 gap-1.5">
                  {['1', '2', '3', '4', '5', '6', '7', '8', '9', '*', '0', '#'].map((key) => (
                    <button
                      key={key}
                      type="button"
                      onClick={() => setDialDigits((d) => (d.length < 15 ? d + key : d))}
                      className="min-h-[44px] rounded-xl border border-[#243040] bg-[#121820] font-mono text-sm font-semibold text-white active:bg-cyan-500/20"
                    >
                      {key}
                    </button>
                  ))}
                </div>

                <button
                  type="button"
                  onClick={() => {
                    if (callsFeat?.status === 'UNSUPPORTED' || callsFeat?.status === 'NOT_YET_VERIFIED') {
                      setCallStatusMsg(
                        `Call blocked on ${profile.codename}: ${callsFeat.driverAndFirmware}`
                      );
                    } else {
                      setCallStatusMsg(
                        `ModemManager dialing ${dialDigits || '+1-555-0142'} via ${callsFeat?.linuxStack} (VoLTE unavailable without IMS; using CS fallback).`
                      );
                    }
                  }}
                  className="min-h-[48px] w-full rounded-2xl bg-emerald-500 text-xs font-semibold text-slate-950 flex items-center justify-center gap-2"
                >
                  <Phone className="h-4 w-4" /> Place Cellular Call
                </button>
                {callStatusMsg && (
                  <div className="rounded-xl border border-[#243040] bg-[#121820] p-2.5 text-[11px] text-amber-300">
                    {callStatusMsg}
                  </div>
                )}
              </div>
            )}

            {/* SMS MESSAGING (Chatty / ModemManager) */}
            {activeApp === 'sms' && (
              <div className="flex h-full flex-col justify-between gap-2.5">
                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3 text-[11px]">
                  <div className="flex justify-between">
                    <span className="font-semibold text-white">SMS Subsystem</span>
                    <span className="font-mono text-cyan-300">{smsFeat?.statusLabel}</span>
                  </div>
                  <div className="text-[10px] text-slate-400 mt-1">{smsFeat?.driverAndFirmware}</div>
                </div>

                <div className="flex-1 overflow-y-auto space-y-2">
                  {smsMessages.map((m) => (
                    <div key={m.id} className="rounded-2xl border border-[#243040] bg-[#121820] p-3 space-y-1">
                      <div className="flex justify-between font-mono text-[10px] text-cyan-300">
                        <span>{m.from}</span>
                        <span>{m.time}</span>
                      </div>
                      <p className="text-[11px] text-slate-200">{m.body}</p>
                    </div>
                  ))}
                </div>

                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    if (!smsDraft.trim()) return;
                    if (smsFeat?.status === 'UNSUPPORTED' || smsFeat?.status === 'NOT_YET_VERIFIED') {
                      setSmsMessages((prev) => [
                        ...prev,
                        {
                          id: String(Date.now()),
                          from: 'ModemManager',
                          body: `Cannot send SMS on ${profile.codename}: ${smsFeat.driverAndFirmware}`,
                          time: 'now',
                        },
                      ]);
                    } else {
                      setSmsMessages((prev) => [
                        ...prev,
                        { id: String(Date.now()), from: 'You (ModemManager)', body: smsDraft.trim(), time: 'now' },
                      ]);
                    }
                    setSmsDraft('');
                  }}
                  className="flex gap-2"
                >
                  <input
                    value={smsDraft}
                    onChange={(e) => setSmsDraft(e.target.value)}
                    placeholder="Send SMS via mmcli..."
                    className="min-h-[44px] flex-1 rounded-2xl border border-[#243040] bg-[#121820] px-3 text-xs text-white focus:border-cyan-500 focus:outline-none"
                  />
                  <button
                    type="submit"
                    className="min-h-[44px] rounded-2xl bg-cyan-500 px-4 text-xs font-semibold text-slate-950"
                  >
                    Send
                  </button>
                </form>
              </div>
            )}

            {/* CAMERA & GPS LOCATION */}
            {activeApp === 'camera_gps' && (
              <div className="space-y-3">
                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-2.5">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-white">Front &amp; Rear Camera ISP</span>
                    <span className="font-mono text-[10px] text-amber-400">{cameraFeat?.statusLabel}</span>
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    {(['REAR', 'FRONT'] as const).map((lens) => (
                      <button
                        key={lens}
                        type="button"
                        onClick={() => setCameraLens(lens)}
                        className={`min-h-[44px] rounded-xl border text-xs font-medium ${
                          cameraLens === lens
                            ? 'border-cyan-500 bg-cyan-500/20 text-cyan-300'
                            : 'border-[#243040] bg-[#0B0F14] text-slate-400'
                        }`}
                      >
                        {lens === 'REAR' ? 'Rear Sensor' : 'Front Sensor'}
                      </button>
                    ))}
                  </div>
                  <div className="rounded-xl border border-[#1E293B] bg-[#070A0E] p-3 space-y-1 text-[11px]">
                    <div className="font-mono text-cyan-300">
                      {cameraLens} · {cameraFeat?.linuxStack}
                    </div>
                    <p className="text-slate-400">{cameraFeat?.driverAndFirmware}</p>
                    <p className="text-[10px] text-slate-500">{cameraFeat?.androidIncompatibilityNote}</p>
                  </div>
                </div>

                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="flex items-center gap-1.5 font-semibold text-white">
                      <MapPin className="h-4 w-4 text-cyan-400" /> GPS &amp; GNSS (GeoClue2)
                    </span>
                    <span className="font-mono text-[10px] text-cyan-300">{gpsFeat?.statusLabel}</span>
                  </div>
                  <p className="text-[11px] text-slate-400">{gpsFeat?.driverAndFirmware}</p>
                </div>
              </div>
            )}

            {/* AUDIO, SCREEN LOCK, ENCRYPTION & BIOMETRICS */}
            {activeApp === 'lock_bio' && (
              <div className="space-y-3">
                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="flex items-center gap-1.5 font-semibold text-white">
                      <Volume2 className="h-4 w-4 text-cyan-400" /> Audio Routing (PipeWire UCM2)
                    </span>
                    <span className="font-mono text-[10px] text-amber-300">{audioFeat?.statusLabel}</span>
                  </div>
                  <div className="grid grid-cols-3 gap-1.5">
                    {(['Speaker', 'Earpiece', 'Headset'] as const).map((out) => (
                      <button
                        key={out}
                        type="button"
                        onClick={() => setAudioOutput(out)}
                        className={`min-h-[44px] rounded-xl border text-[11px] font-medium ${
                          audioOutput === out
                            ? 'border-cyan-500 bg-cyan-500/20 text-cyan-300'
                            : 'border-[#243040] bg-[#0B0F14] text-slate-400'
                        }`}
                      >
                        {out}
                      </button>
                    ))}
                  </div>
                  <p className="text-[10px] text-slate-400">{audioFeat?.driverAndFirmware}</p>
                </div>

                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-white">Screen Lock &amp; LUKS2 Encryption</span>
                    <span className="font-mono text-[10px] text-emerald-400">{lockFeat?.statusLabel}</span>
                  </div>
                  <p className="text-[11px] text-slate-400">{lockFeat?.driverAndFirmware}</p>
                  <button
                    type="button"
                    onClick={() => setScreenLockedPreview((v) => !v)}
                    className="min-h-[44px] w-full rounded-xl border border-[#243040] bg-[#0B0F14] text-xs font-medium text-cyan-300"
                  >
                    {screenLockedPreview ? 'Unlock Phosh Screen' : 'Test Phosh Lockscreen'}
                  </button>
                  {screenLockedPreview && (
                    <div className="rounded-xl border border-cyan-500/40 bg-[#070A0E] p-3 text-center space-y-1">
                      <Lock className="mx-auto h-5 w-5 text-cyan-400" />
                      <div className="font-mono text-xs text-white">LUKS2 Encrypted · PIN Locked</div>
                    </div>
                  )}
                </div>

                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-1.5">
                  <div className="flex items-center justify-between">
                    <span className="flex items-center gap-1.5 font-semibold text-white">
                      <Fingerprint className="h-4 w-4 text-rose-400" /> Biometrics (fprintd)
                    </span>
                    <span className="font-mono text-[10px] text-rose-400">{bioFeat?.statusLabel}</span>
                  </div>
                  <p className="text-[11px] text-slate-400">{bioFeat?.driverAndFirmware}</p>
                </div>
              </div>
            )}

            {/* 2. TOUCH-OPTIMIZED APPLICATION LAUNCHER */}
            {activeApp === 'launcher' && (
              <div className="space-y-3">
                <div className="relative">
                  <Search className="pointer-events-none absolute left-3 top-3 h-4 w-4 text-slate-500" />
                  <input
                    type="text"
                    value={launcherSearch}
                    onChange={(e) => setLauncherSearch(e.target.value)}
                    placeholder="Search mobile Linux apps..."
                    className="min-h-[44px] w-full rounded-2xl border border-[#243040] bg-[#121820] pl-9 pr-3 text-xs text-white placeholder:text-slate-500 focus:border-cyan-500 focus:outline-none"
                  />
                </div>
                <div className={`grid gap-2.5 ${landscape ? 'grid-cols-5' : 'grid-cols-3'}`}>
                  {filteredApps.map((app) => {
                    const Icon = app.icon;
                    return (
                      <button
                        key={app.id}
                        type="button"
                        onClick={() => openShellApp(app.id)}
                        className="min-h-[82px] rounded-2xl border border-[#243040] bg-[#121820] p-2.5 flex flex-col items-center justify-center gap-1.5 hover:border-cyan-500/50 active:scale-[0.97] transition-all"
                      >
                        <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#0B0F14] text-cyan-400">
                          <Icon className="h-5 w-5" />
                        </div>
                        <span className="text-[11px] font-medium text-slate-200 text-center leading-tight">
                          {app.label}
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>
            )}

            {/* 5. GESTURE APP OVERVIEW / SWITCHER */}
            {activeApp === 'overview' && (
              <div className="space-y-3">
                <p className="text-[11px] text-slate-400">
                  Swipe or tap an open card to resume, or close background Wayland surfaces.
                </p>
                {openApps.length === 0 ? (
                  <div className="rounded-2xl border border-[#243040] bg-[#121820] p-6 text-center space-y-3">
                    <div className="text-slate-300 font-medium">No running mobile apps</div>
                    <button
                      type="button"
                      onClick={() => openShellApp('launcher')}
                      className="min-h-[44px] rounded-xl bg-cyan-500 px-4 text-xs font-semibold text-slate-950"
                    >
                      Open App Launcher
                    </button>
                  </div>
                ) : (
                  <div className="space-y-2.5">
                    {openApps.map((id) => {
                      const meta = appCatalog.find((a) => a.id === id);
                      if (!meta) return null;
                      const Icon = meta.icon;
                      return (
                        <div
                          key={id}
                          className="rounded-2xl border border-[#243040] bg-[#121820] p-3 flex items-center justify-between gap-2"
                        >
                          <button
                            type="button"
                            onClick={() => openShellApp(id)}
                            className="flex flex-1 min-h-[44px] items-center gap-3 text-left"
                          >
                            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-[#0B0F14] text-cyan-400">
                              <Icon className="h-4 w-4" />
                            </div>
                            <div>
                              <div className="font-semibold text-white">{meta.label}</div>
                              <div className="font-mono text-[10px] text-slate-400">
                                Wayland · {meta.category}
                              </div>
                            </div>
                          </button>
                          <button
                            type="button"
                            aria-label={`Close ${meta.label}`}
                            onClick={() => closeOpenApp(id)}
                            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl border border-[#243040] text-slate-400 hover:text-rose-400"
                          >
                            <X className="h-4 w-4" />
                          </button>
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>
            )}

            {/* 7. MOBILE TERMINAL WITH THUMB EXTRA-KEY BAR */}
            {activeApp === 'terminal' && (
              <div className="flex h-full flex-col justify-between gap-2">
                <div className="flex flex-wrap gap-1.5">
                  {['uname -a', 'ip addr', 'lsmod', 'upower -d', 'id', 'df -h'].map((q) => (
                    <button
                      key={q}
                      type="button"
                      onClick={() => runTerminalCmd(q)}
                      className="min-h-[36px] rounded-xl border border-[#243040] bg-[#121820] px-2.5 font-mono text-[10px] text-cyan-300"
                    >
                      {q}
                    </button>
                  ))}
                </div>

                <div className="flex-1 min-h-[210px] overflow-y-auto rounded-2xl border border-[#243040] bg-[#070A0E] p-3 font-mono text-[11px] space-y-2.5">
                  {terminalHistory.map((item, idx) => (
                    <div key={idx} className="space-y-1">
                      <div className="text-cyan-400">
                        tawfiq@{profile.codename}:~$ {item.cmd}
                      </div>
                      <pre
                        className={`whitespace-pre-wrap break-words font-mono text-[10px] ${
                          item.warn ? 'text-amber-300' : 'text-slate-200'
                        }`}
                      >
                        {item.out}
                      </pre>
                    </div>
                  ))}
                </div>

                {/* Mobile Extra-Key Thumb Bar */}
                <div className="grid grid-cols-6 gap-1">
                  {['Tab', 'Esc', '/', '-', '|', 'sudo '].map((keyVal) => (
                    <button
                      key={keyVal}
                      type="button"
                      onClick={() =>
                        setTerminalInput((prev) =>
                          keyVal === 'Tab' ? `${prev}  ` : keyVal === 'Esc' ? '' : `${prev}${keyVal}`
                        )
                      }
                      className="min-h-[40px] rounded-xl border border-[#243040] bg-[#121820] font-mono text-[10px] text-slate-200 active:bg-cyan-500/20"
                    >
                      {keyVal.trim()}
                    </button>
                  ))}
                </div>

                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    runTerminalCmd(terminalInput);
                  }}
                  className="flex gap-2"
                >
                  <input
                    value={terminalInput}
                    onChange={(e) => setTerminalInput(e.target.value)}
                    placeholder="Enter command (help, uname -a)..."
                    className="min-h-[44px] flex-1 rounded-2xl border border-[#243040] bg-[#121820] px-3 font-mono text-xs text-white focus:border-cyan-500 focus:outline-none"
                  />
                  <button
                    type="submit"
                    className="min-h-[44px] rounded-2xl bg-cyan-500 px-4 text-xs font-semibold text-slate-950"
                  >
                    Run
                  </button>
                </form>
              </div>
            )}

            {/* 8. INTEGRATED KALI SECURITY TOOLS (Gated behind Essential Smartphone Priority) */}
            {activeApp === 'kali_tools' && (
              <div className="space-y-3">
                {!native.isVerifiedNativePort ? (
                  <div className="rounded-2xl border border-rose-500/40 bg-[#121820] p-3.5 space-y-2 text-[11px]">
                    <div className="font-semibold text-rose-400">
                      Essential Smartphone Hardware Unverified ({profile.codename})
                    </div>
                    <p className="text-slate-300 leading-relaxed">
                      Calls, SMS, mobile data, camera, and power lack Linux drivers on {profile.codename}. Keep Android intact and run security tools safely inside the TAWFIQ Android App (Mode A Rootless).
                    </p>
                    <button
                      type="button"
                      onClick={onSwitchToAndroidApp}
                      className="min-h-[44px] w-full rounded-xl bg-cyan-500/15 border border-cyan-500/40 px-3 font-semibold text-cyan-300"
                    >
                      Switch to TAWFIQ Android App
                    </button>
                  </div>
                ) : !essentialAcknowledged ? (
                  <div className="rounded-2xl border border-amber-500/40 bg-[#121820] p-3.5 space-y-2.5 text-[11px]">
                    <div className="font-semibold text-amber-400">
                      Essential Smartphone Priority Check ({native.essentialGate.essentialVerifiedCount}/{native.essentialGate.essentialTotalCount} verified)
                    </div>
                    <p className="text-slate-300">
                      Review documented essential gaps before proceeding to Kali tools:
                    </p>
                    <ul className="list-disc pl-4 space-y-1 text-[10px] text-slate-400">
                      {native.essentialGate.documentedGaps.map((gap) => (
                        <li key={gap}>{gap}</li>
                      ))}
                    </ul>
                    <button
                      type="button"
                      onClick={() => setEssentialAcknowledged(true)}
                      className="min-h-[44px] w-full rounded-xl bg-amber-400 px-3 text-xs font-semibold text-slate-950"
                    >
                      Accept Essential Phone Gaps &amp; Unlock Tools
                    </button>
                  </div>
                ) : (
                  <>
                    <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3 text-[11px] text-slate-300">
                      Mobile security diagnostics run as non-root user <span className="font-mono text-cyan-300">tawfiq</span> under AppArmor <span className="font-mono text-cyan-300">tawfiq-tools</span> confinement.
                    </div>

                    <div className="space-y-2">
                      {(
                        [
                          ['nmap', 'Network Discovery (nmap)', 'Subnet host & port enumeration', true],
                          ['tshark', 'Packet Capture (tshark)', radioHardwareSupported ? 'Mainline wlan0 + lo interfaces' : 'Blocked on unsupported radio', radioHardwareSupported],
                          ['iw', 'Wireless Radio Probe (iw)', wifiFullyWorking ? 'ath10k_snoc driver verified' : 'Internal Wi-Fi monitor unavailable', wifiFullyWorking],
                          ['ss', 'Socket & Firewall Audit (ss)', 'Inspect open ports & ufw rules', true],
                          ['ssh', 'OpenSSH Client', 'Ed25519 key-authenticated access', true],
                        ] as const
                      ).map(([id, title, desc, ready]) => (
                        <button
                          key={id}
                          type="button"
                          onClick={() => runKaliDiagnostic(id)}
                          className="min-h-[60px] w-full rounded-2xl border border-[#243040] bg-[#121820] px-3.5 py-2.5 text-left flex items-center justify-between gap-2 hover:border-cyan-500/50"
                        >
                          <div>
                            <div className="font-semibold text-white">{title}</div>
                            <div className="text-[11px] text-slate-400">{desc}</div>
                          </div>
                          <span className={`font-mono text-[10px] shrink-0 ${ready ? 'text-emerald-400' : 'text-amber-400'}`}>
                            {ready ? 'Run' : 'Gated'}
                          </span>
                        </button>
                      ))}
                    </div>

                    {selectedToolOutput && (
                      <pre className="rounded-2xl border border-cyan-500/30 bg-[#070A0E] p-3 font-mono text-[10px] text-cyan-200 whitespace-pre-wrap">
                        {selectedToolOutput}
                      </pre>
                    )}
                  </>
                )}
              </div>
            )}

            {/* 6. LINUX APPLICATION MANAGEMENT (APT) */}
            {activeApp === 'packages' && (
              <div className="space-y-3">
                <div className="relative">
                  <Search className="pointer-events-none absolute left-3 top-3 h-4 w-4 text-slate-500" />
                  <input
                    type="text"
                    value={pkgSearch}
                    onChange={(e) => setPkgSearch(e.target.value)}
                    placeholder="Filter apt packages..."
                    className="min-h-[44px] w-full rounded-2xl border border-[#243040] bg-[#121820] pl-9 pr-3 text-xs text-white focus:border-cyan-500 focus:outline-none"
                  />
                </div>
                <div className="space-y-2">
                  {filteredPackages.map((pkg) => (
                    <div
                      key={pkg.name}
                      className="rounded-2xl border border-[#243040] bg-[#121820] p-3 flex items-center justify-between gap-2"
                    >
                      <div className="min-w-0">
                        <div className="font-mono font-semibold text-white">
                          {pkg.name}{' '}
                          <span className="text-[10px] font-normal text-slate-400">{pkg.version}</span>
                        </div>
                        <div className="text-[11px] text-slate-400 truncate">{pkg.summary}</div>
                        <div className="font-mono text-[10px] text-slate-500">
                          {pkg.category} · {pkg.sizeMb} MB
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() =>
                          setPackages((prev) =>
                            prev.map((item) =>
                              item.name === pkg.name
                                ? { ...item, installed: !item.installed }
                                : item
                            )
                          )
                        }
                        className={`min-h-[44px] rounded-xl px-3 text-[11px] font-semibold shrink-0 flex items-center gap-1 ${
                          pkg.installed
                            ? 'border border-[#243040] bg-[#0B0F14] text-rose-300'
                            : 'bg-cyan-500 text-slate-950'
                        }`}
                      >
                        {pkg.installed ? (
                          <>
                            <Trash2 className="h-3.5 w-3.5" /> Remove
                          </>
                        ) : (
                          <>
                            <Download className="h-3.5 w-3.5" /> Install
                          </>
                        )}
                      </button>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {/* 9. LINUX FILE MANAGER */}
            {activeApp === 'files' && (
              <div className="space-y-3">
                <div className="flex flex-wrap gap-1.5">
                  {Object.keys(fileSystem).map((dir) => (
                    <button
                      key={dir}
                      type="button"
                      onClick={() => {
                        setCurrentDir(dir);
                        setInspectedFile(null);
                      }}
                      className={`min-h-[38px] rounded-xl px-2.5 font-mono text-[10px] ${
                        currentDir === dir
                          ? 'bg-cyan-500/20 text-cyan-300 border border-cyan-500/40'
                          : 'border border-[#243040] bg-[#121820] text-slate-400'
                      }`}
                    >
                      {dir}
                    </button>
                  ))}
                </div>

                <div className="divide-y divide-[#1E293B] rounded-2xl border border-[#243040] bg-[#121820]">
                  {(fileSystem[currentDir] ?? []).map((entry) => (
                    <button
                      key={entry.name}
                      type="button"
                      onClick={() => {
                        if (entry.type === 'dir') {
                          const next = `${currentDir}/${entry.name}`;
                          if (fileSystem[next]) {
                            setCurrentDir(next);
                            setInspectedFile(null);
                          }
                        } else {
                          setInspectedFile({
                            name: `${currentDir}/${entry.name}`,
                            content: entry.content ?? '',
                          });
                        }
                      }}
                      className="min-h-[56px] w-full px-3.5 py-2 text-left flex items-center justify-between gap-2 hover:bg-[#17202B]"
                    >
                      <div className="flex items-center gap-2.5 min-w-0">
                        {entry.type === 'dir' ? (
                          <Folder className="h-4 w-4 text-amber-300 shrink-0" />
                        ) : (
                          <FileText className="h-4 w-4 text-cyan-400 shrink-0" />
                        )}
                        <div className="min-w-0">
                          <div className="font-mono text-white truncate">{entry.name}</div>
                          <div className="font-mono text-[10px] text-slate-500">
                            {entry.mode} · {entry.size}
                          </div>
                        </div>
                      </div>
                      <ChevronRight className="h-4 w-4 text-slate-500 shrink-0" />
                    </button>
                  ))}
                </div>

                {inspectedFile && (
                  <div className="rounded-2xl border border-cyan-500/30 bg-[#070A0E] p-3 space-y-1.5">
                    <div className="font-mono text-[10px] text-cyan-400">{inspectedFile.name}</div>
                    <pre className="font-mono text-[10px] text-slate-200 whitespace-pre-wrap">
                      {inspectedFile.content}
                    </pre>
                  </div>
                )}
              </div>
            )}

            {/* 10. MOBILE SYSTEM SETTINGS HUB */}
            {activeApp === 'settings' && (
              <div className="space-y-2.5">
                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3 space-y-1 font-mono text-[10px]">
                  <div className="font-sans text-xs font-semibold text-white">Device Port Identity</div>
                  <div className="flex justify-between"><span className="text-slate-400">Codename</span><span className="text-cyan-300">{native.exactCodename}</span></div>
                  <div className="flex justify-between"><span className="text-slate-400">Kernel</span><span>{native.kernelStatus}</span></div>
                  <div className="flex justify-between"><span className="text-slate-400">Shell</span><span>Phosh Wayland / phoc</span></div>
                </div>
                {(
                  [
                    ['network', 'Wi-Fi & Bluetooth Hardware', radioHardwareSupported ? 'Drivers available' : 'Blocked on missing blobs', Wifi],
                    ['display', 'Display Scaling & Rotation', `${landscape ? 'Landscape' : 'Portrait'} · ${uiScale}%`, MonitorSmartphone],
                    ['power', 'Battery & Power Governor', `${profile.batteryPercent}% · ${powerProfile}`, BatteryCharging],
                    ['security', 'Users, Sudo & AppArmor', `User tawfiq · AppArmor ${appArmorEnforcing ? 'ON' : 'OFF'}`, Lock],
                    ['recovery', 'Android Recovery & Backups', `${completedBackups}/${totalRequiredBackups} partitions verified`, HardDrive],
                  ] as const
                ).map(([target, title, sub, Icon]) => (
                  <button
                    key={target}
                    type="button"
                    onClick={() => openShellApp(target)}
                    className="min-h-[60px] w-full rounded-2xl border border-[#243040] bg-[#121820] px-3.5 py-2.5 flex items-center justify-between text-left hover:border-cyan-500/40"
                  >
                    <div className="flex items-center gap-3">
                      <Icon className="h-4 w-4 text-cyan-400 shrink-0" />
                      <div>
                        <div className="font-semibold text-white">{title}</div>
                        <div className="text-[11px] text-slate-400">{sub}</div>
                      </div>
                    </div>
                    <ChevronRight className="h-4 w-4 text-slate-500 shrink-0" />
                  </button>
                ))}
              </div>
            )}

            {/* 11. BATTERY & POWER MANAGEMENT */}
            {activeApp === 'power' && (
              <div className="space-y-3">
                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-4 space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-white">UPower Telemetry</span>
                    <span className="font-mono text-sm font-bold text-emerald-400 tabular-nums">
                      {profile.batteryPercent}%
                    </span>
                  </div>
                  <div className="h-2 w-full overflow-hidden rounded-full bg-[#070A0E]">
                    <div className="h-full bg-emerald-500" style={{ width: `${profile.batteryPercent}%` }} />
                  </div>
                  <div className="flex justify-between font-mono text-[10px] text-slate-400">
                    <span>Thermal: {profile.thermalStatus}</span>
                    <span>
                      Est. {powerProfile === 'Powersave' ? '9h 40m' : powerProfile === 'Balanced' ? '6h 55m' : '4h 15m'}
                    </span>
                  </div>
                </div>

                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-2">
                  <div className="font-semibold text-white">CPU Power Profile</div>
                  <div className="grid grid-cols-3 gap-1.5">
                    {(['Powersave', 'Balanced', 'Performance'] as PowerProfile[]).map((mode) => (
                      <button
                        key={mode}
                        type="button"
                        onClick={() => setPowerProfile(mode)}
                        className={`min-h-[44px] rounded-xl border text-[11px] font-medium ${
                          powerProfile === mode
                            ? 'border-cyan-500 bg-cyan-500/20 text-cyan-300'
                            : 'border-[#243040] bg-[#0B0F14] text-slate-400'
                        }`}
                      >
                        {mode}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="flex items-center gap-1.5 font-semibold text-white">
                      <Usb className="h-4 w-4 text-cyan-400" /> USB-C &amp; Charging
                    </span>
                    <span className="font-mono text-[10px] text-cyan-300">{usbFeat?.statusLabel}</span>
                  </div>
                  <div className="grid grid-cols-3 gap-1.5">
                    {(['USB-PD Charge', 'USB OTG Host', 'RNDIS Ethernet'] as const).map((m) => (
                      <button
                        key={m}
                        type="button"
                        onClick={() => setUsbMode(m)}
                        className={`min-h-[44px] rounded-xl border px-1 text-[10px] font-medium ${
                          usbMode === m
                            ? 'border-cyan-500 bg-cyan-500/20 text-cyan-300'
                            : 'border-[#243040] bg-[#0B0F14] text-slate-400'
                        }`}
                      >
                        {m}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-2">
                  <div className="font-semibold text-white">Screen Dim &amp; Suspend</div>
                  <div className="grid grid-cols-3 gap-1.5">
                    {(['30s', '1m', '5m'] as const).map((t) => (
                      <button
                        key={t}
                        type="button"
                        onClick={() => setScreenTimeout(t)}
                        className={`min-h-[44px] rounded-xl border font-mono text-xs ${
                          screenTimeout === t
                            ? 'border-cyan-500 bg-cyan-500/20 text-cyan-300'
                            : 'border-[#243040] bg-[#0B0F14] text-slate-400'
                        }`}
                      >
                        {t}
                      </button>
                    ))}
                  </div>
                </div>
              </div>
            )}

            {/* 12. WI-FI & BLUETOOTH INTEGRATION (DRIVER-GATED) */}
            {activeApp === 'network' && (
              <div className="space-y-3">
                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-1.5">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-white">Radio Driver Status</span>
                    <span className={`font-mono text-[10px] ${radioHardwareSupported ? 'text-emerald-400' : 'text-rose-400'}`}>
                      {wifiSubsystem?.status ?? 'UNSUPPORTED'}
                    </span>
                  </div>
                  <p className="text-[11px] text-slate-400">
                    {wifiSubsystem?.driverNotes ?? `No mainline Wi-Fi/Bluetooth driver verified for ${profile.codename}.`}
                  </p>
                </div>

                {radioHardwareSupported ? (
                  <>
                    <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-2">
                      <div className="flex items-center justify-between">
                        <span className="font-semibold text-white">NetworkManager Wi-Fi</span>
                        <button
                          type="button"
                          onClick={() => setWifiEnabled((v) => !v)}
                          className="min-h-[36px] rounded-xl border border-[#243040] px-3 font-mono text-[10px] text-cyan-300"
                        >
                          {wifiEnabled ? 'Disable' : 'Enable'}
                        </button>
                      </div>
                      {wifiEnabled &&
                        ['Lab-5GHz-WPA3', 'NetHunter-Audit-AP', 'Field-Hotspot'].map((ssid) => (
                          <button
                            key={ssid}
                            type="button"
                            onClick={() => setConnectedSsid(ssid)}
                            className="min-h-[44px] w-full rounded-xl border border-[#1E293B] bg-[#0B0F14] px-3 flex items-center justify-between text-left"
                          >
                            <span className="font-mono text-slate-200">{ssid}</span>
                            <span className="text-[10px] text-cyan-400">
                              {connectedSsid === ssid ? 'Connected' : 'Connect'}
                            </span>
                          </button>
                        ))}
                    </div>

                    <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-2">
                      <div className="flex items-center justify-between">
                        <span className="font-semibold text-white">BlueZ Bluetooth</span>
                        <button
                          type="button"
                          onClick={() => setBtEnabled((v) => !v)}
                          className="min-h-[36px] rounded-xl border border-[#243040] px-3 font-mono text-[10px] text-sky-300"
                        >
                          {btEnabled ? 'Disable' : 'Enable'}
                        </button>
                      </div>
                      {btEnabled &&
                        ['PineTime-DevKit', 'Keychron-K3-BT'].map((dev) => (
                          <button
                            key={dev}
                            type="button"
                            onClick={() => setPairedBt(dev)}
                            className="min-h-[44px] w-full rounded-xl border border-[#1E293B] bg-[#0B0F14] px-3 flex items-center justify-between text-left"
                          >
                            <span className="font-mono text-slate-200">{dev}</span>
                            <span className="text-[10px] text-sky-400">
                              {pairedBt === dev ? 'Paired' : 'Pair'}
                            </span>
                          </button>
                        ))}
                    </div>
                  </>
                ) : (
                  <div className="rounded-2xl border border-amber-500/40 bg-[#121820] p-3.5 space-y-2 text-[11px] text-amber-200">
                    <div className="flex items-center gap-2 font-semibold text-amber-400">
                      <Radio className="h-4 w-4" />
                      Wireless Hardware Not Bridged
                    </div>
                    <p>
                      TAWFIQ never fabricates Wi-Fi or Bluetooth connectivity on unsupported Linux ports. Use Android Mode A (Rootless) to retain stock radio firmware.
                    </p>
                  </div>
                )}
              </div>
            )}

            {/* 13. MOBILE DISPLAY & SCREEN ROTATION */}
            {activeApp === 'display' && (
              <div className="space-y-3">
                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-2.5">
                  <div className="font-semibold text-white">Screen Orientation (iio-sensor-proxy)</div>
                  <div className="grid grid-cols-2 gap-2">
                    <button
                      type="button"
                      onClick={() => setLandscape(false)}
                      className={`min-h-[44px] rounded-xl border text-xs font-medium ${
                        !landscape
                          ? 'border-cyan-500 bg-cyan-500/20 text-cyan-300'
                          : 'border-[#243040] bg-[#0B0F14] text-slate-400'
                      }`}
                    >
                      Portrait
                    </button>
                    <button
                      type="button"
                      onClick={() => setLandscape(true)}
                      className={`min-h-[44px] rounded-xl border text-xs font-medium ${
                        landscape
                          ? 'border-cyan-500 bg-cyan-500/20 text-cyan-300'
                          : 'border-[#243040] bg-[#0B0F14] text-slate-400'
                      }`}
                    >
                      Landscape
                    </button>
                  </div>
                  <label className="min-h-[44px] flex items-center justify-between text-xs text-slate-300 cursor-pointer">
                    <span>Auto-rotate via accelerometer</span>
                    <input
                      type="checkbox"
                      checked={autoRotate}
                      onChange={(e) => setAutoRotate(e.target.checked)}
                      className="rounded border-[#243040] bg-[#0B0F14]"
                    />
                  </label>
                </div>

                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-2">
                  <div className="font-semibold text-white">Phoc Wayland Display Scale</div>
                  <div className="grid grid-cols-3 gap-2">
                    {([100, 125, 150] as UiScale[]).map((s) => (
                      <button
                        key={s}
                        type="button"
                        onClick={() => setUiScale(s)}
                        className={`min-h-[44px] rounded-xl border font-mono text-xs ${
                          uiScale === s
                            ? 'border-cyan-500 bg-cyan-500/20 text-cyan-300'
                            : 'border-[#243040] bg-[#0B0F14] text-slate-400'
                        }`}
                      >
                        {s}%
                      </button>
                    ))}
                  </div>
                </div>
              </div>
            )}

            {/* 14. SECURE USER & PERMISSION MANAGEMENT */}
            {activeApp === 'security' && (
              <div className="space-y-3">
                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-1.5 font-mono text-[10px]">
                  <div className="font-sans text-xs font-semibold text-white">Primary Non-Root Account</div>
                  <div className="flex justify-between"><span className="text-slate-400">User / UID</span><span className="text-cyan-300">tawfiq (1000)</span></div>
                  <div className="flex justify-between"><span className="text-slate-400">Root SSH Login</span><span className="text-emerald-400">PermitRootLogin no</span></div>
                </div>

                {[
                  ['Enforce password prompt for sudo', sudoRequirePassword, setSudoRequirePassword],
                  ['AppArmor tawfiq-tools confinement', appArmorEnforcing, setAppArmorEnforcing],
                  ['UFW firewall (deny unsolicited inbound)', firewallEnabled, setFirewallEnabled],
                  ['OpenSSH Ed25519 key-only auth', sshKeyOnly, setSshKeyOnly],
                ].map(([label, val, setter]) => (
                  <label
                    key={label as string}
                    className="min-h-[52px] rounded-2xl border border-[#243040] bg-[#121820] px-3.5 flex items-center justify-between gap-2 text-xs text-slate-200 cursor-pointer"
                  >
                    <span>{label as string}</span>
                    <input
                      type="checkbox"
                      checked={val as boolean}
                      onChange={(e) => (setter as React.Dispatch<React.SetStateAction<boolean>>)(e.target.checked)}
                      className="rounded border-[#243040] bg-[#0B0F14]"
                    />
                  </label>
                ))}
              </div>
            )}

            {/* 15. RECOVERY & BACKUP INTERFACE */}
            {activeApp === 'recovery' && (
              <div className="space-y-3">
                <div className="rounded-2xl border border-amber-500/40 bg-[#121820] p-3.5 space-y-1.5">
                  <div className="flex items-center gap-2 font-semibold text-amber-400">
                    <ShieldAlert className="h-4 w-4 shrink-0" />
                    Keep Android Recoverable
                  </div>
                  <p className="text-[11px] text-slate-300 leading-relaxed">
                    Keep original Android firmware intact until a complete, device-specific port is verified. Stock restore: {native.recoveryPlan.stockFactoryRestoreSource}.
                  </p>
                </div>

                <div className="rounded-2xl border border-[#243040] bg-[#121820] p-3.5 space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-white">Mandatory Partition Backups</span>
                    <span className="font-mono text-[10px] text-cyan-300">
                      {completedBackups}/{totalRequiredBackups}
                    </span>
                  </div>
                  <div className="space-y-1.5">
                    {native.recoveryPlan.mandatoryBackupPartitions.map((part) => (
                      <button
                        key={part}
                        type="button"
                        onClick={() =>
                          setBackedUpPartitions((prev) => ({
                            ...prev,
                            [part]: !prev[part],
                          }))
                        }
                        className="min-h-[44px] w-full rounded-xl border border-[#1E293B] bg-[#0B0F14] px-3 flex items-center justify-between"
                      >
                        <span className="font-mono text-slate-200">{part}</span>
                        <span
                          className={`inline-flex items-center gap-1 font-mono text-[10px] ${
                            backedUpPartitions[part] ? 'text-emerald-400' : 'text-amber-400'
                          }`}
                        >
                          {backedUpPartitions[part] && <Check className="h-3 w-3" />}
                          {backedUpPartitions[part] ? 'Backed up' : 'Pending'}
                        </span>
                      </button>
                    ))}
                  </div>
                </div>

                <div className="rounded-2xl border border-[#243040] bg-[#070A0E] p-3 space-y-1 font-mono text-[10px] text-cyan-300">
                  <div className="text-slate-400"># Restore stock Android via fastboot:</div>
                  <div>./mobile-os/recovery/backup-and-rollback.sh {native.exactCodename}</div>
                </div>
              </div>
            )}
          </div>

          {/* 5. BOTTOM GESTURE NAVIGATION BAR (Home, App Overview, Back) */}
          <div className="flex min-h-[48px] shrink-0 items-center justify-between border-t border-[#1A2431] bg-[#090E14] px-4">
            <button
              type="button"
              onClick={() => setActiveApp('home')}
              className="min-h-[44px] min-w-[44px] flex items-center justify-center text-slate-400 hover:text-white"
              aria-label="Home screen"
            >
              <Cpu className="h-4 w-4" />
            </button>

            <button
              type="button"
              onClick={() => setActiveApp((prev) => (prev === 'overview' ? 'home' : 'overview'))}
              onPointerDown={(e) => {
                gestureStartY.current = e.clientY;
              }}
              onPointerUp={(e) => {
                if (gestureStartY.current !== null && gestureStartY.current - e.clientY > 18) {
                  setActiveApp('overview');
                }
                gestureStartY.current = null;
              }}
              aria-label="Gesture navigation pill: tap or swipe up for overview"
              className="min-h-[44px] px-8 flex flex-col items-center justify-center gap-1"
            >
              <span className="h-1.5 w-24 rounded-full bg-slate-300 hover:bg-cyan-400 transition-colors" />
              <span className="font-mono text-[9px] text-slate-500">
                {activeApp === 'overview' ? 'Home' : 'Overview / Home'}
              </span>
            </button>

            <button
              type="button"
              onClick={() => setActiveApp('launcher')}
              className="min-h-[44px] min-w-[44px] flex items-center justify-center text-slate-400 hover:text-white"
              aria-label="Application launcher"
            >
              <Activity className="h-4 w-4" />
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
