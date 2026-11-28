import React, { useState } from 'react';
import {
  Check,
  Copy,
  Cpu,
  HardDrive,
  Monitor,
  RefreshCw,
  Settings,
  Shield,
  Terminal,
  FolderOpen,
  Layers,
} from 'lucide-react';
import {
  DeviceProfile,
  DistroType,
  FullCompatibilityAssessment,
  OperatingMode,
} from '../domain/compatibilityEngine';

type MobileScreen =
  | 'dashboard'
  | 'linux'
  | 'terminal'
  | 'desktop'
  | 'compatibility'
  | 'rooted'
  | 'native_os'
  | 'monitor'
  | 'files'
  | 'settings';

interface Props {
  profile: DeviceProfile;
  assessment: FullCompatibilityAssessment;
  selectedMode: OperatingMode;
  onSelectMode: (mode: OperatingMode) => void;
  onRefreshTelemetry: () => void;
}

export const TawfiqPhoneSimulator: React.FC<Props> = ({
  profile,
  assessment,
  selectedMode,
  onSelectMode,
  onRefreshTelemetry,
}) => {
  const [screen, setScreen] = useState<MobileScreen>('dashboard');
  const [distro, setDistro] = useState<DistroType>('KALI_LINUX');
  const [installPhase, setInstallPhase] = useState<
    'NOT_INSTALLED' | 'AWAITING_TERMUX' | 'INSTALLED_STOPPED' | 'RUNNING' | 'INTERRUPTED' | 'FAILED'
  >('NOT_INSTALLED');
  const [installProgress, setInstallProgress] = useState(0);
  const [installError, setInstallError] = useState<string | null>(null);
  const [terminalInput, setTerminalInput] = useState('');
  const [terminalLines, setTerminalLines] = useState<{ cmd: string; out: string; warn?: boolean }[]>([
    {
      cmd: 'help',
      out: 'Local safe inspection commands: help, uname -a, df -h, free -m, termux-status, kali-cmds, clear',
    },
  ]);
  const [desktopRes, setDesktopRes] = useState('1280x720');
  const [kexRoot, setKexRoot] = useState(false);
  const [verifyInput, setVerifyInput] = useState('');
  const [verifiedPrettyName, setVerifiedPrettyName] = useState<string | null>(null);
  const [copiedCmd, setCopiedCmd] = useState<string | null>(null);
  const [fontSizeSp, setFontSizeSp] = useState(13);
  const [keepAwake, setKeepAwake] = useState(true);
  const [storageAdvisory, setStorageAdvisory] = useState(false);

  const activeReport =
    selectedMode === 'ROOTLESS_KALI'
      ? assessment.rootlessKali
      : selectedMode === 'ROOTED_KALI'
        ? assessment.rootedNetHunter
        : assessment.nativeLinuxOs;

  const handleCopy = (cmd: string) => {
    navigator.clipboard?.writeText(cmd);
    setCopiedCmd(cmd);
    setTimeout(() => setCopiedCmd(null), 1500);
  };

  const handleCheckAndPrepare = () => {
    setInstallError(null);
    if (!profile.isInternetConnected) {
      setInstallPhase('FAILED');
      setInstallProgress(0);
      setInstallError('No active internet connection.');
      return;
    }
    if (profile.freeStorageMb < 2500) {
      setInstallPhase('FAILED');
      setInstallProgress(0);
      setInstallError(`Insufficient storage (${profile.freeStorageMb} MB free, requires 2,500 MB).`);
      return;
    }
    if (selectedMode === 'ROOTLESS_KALI' && !profile.isTermuxInstalled) {
      setInstallPhase('FAILED');
      setInstallProgress(0);
      setInstallError('Termux (com.termux) is missing. Install from F-Droid first.');
      return;
    }
    if (selectedMode === 'ROOTED_KALI' && profile.rootStatus === 'NOT_ROOTED') {
      setInstallPhase('FAILED');
      setInstallProgress(0);
      setInstallError('Root not detected. Switch to Mode A (Rootless).');
      return;
    }
    setInstallPhase('AWAITING_TERMUX');
    setInstallProgress(0);
  };

  const handleVerifyRealOutput = () => {
    const raw = verifyInput.trim();
    const lower = raw.toLowerCase();
    if (!raw) {
      setInstallError('Paste actual Termux command output (`cat /etc/os-release`) to verify.');
      return;
    }
    if (lower.includes('no space left on device') || lower.includes('enospc')) {
      setInstallPhase('FAILED');
      setInstallProgress(0);
      setInstallError('Storage exhausted during extraction (ENOSPC).');
      return;
    }
    if (lower.includes('signal 9')) {
      setInstallPhase('INTERRUPTED');
      setInstallProgress(0);
      setInstallError('Android 12+ Phantom Process Killer terminated Termux (Signal 9).');
      return;
    }
    if (lower.includes('sha512sum') && (lower.includes('did not match') || lower.includes('failed'))) {
      setInstallPhase('FAILED');
      setInstallProgress(0);
      setInstallError('Rootfs archive SHA-512 checksum mismatch.');
      return;
    }
    const token = distro === 'KALI_LINUX' ? 'kali' : distro === 'UBUNTU' ? 'ubuntu' : 'debian';
    if (!lower.includes(`id=${token}`) && !lower.includes(token)) {
      setInstallError(`Could not verify ${distro} in /etc/os-release output. Never simulates completion.`);
      return;
    }
    setVerifiedPrettyName(
      raw
        .split('\n')
        .find((l) => l.trim().toLowerCase().startsWith('pretty_name='))
        ?.split('=')[1]
        ?.replace(/"/g, '') ?? distro
    );
    setInstallPhase('INSTALLED_STOPPED');
    setInstallProgress(100);
    setInstallError(null);
  };

  const handleRunTerminal = (raw: string) => {
    const cmd = raw.trim();
    if (!cmd) return;
    if (cmd === 'clear') {
      setTerminalLines([]);
      setTerminalInput('');
      return;
    }
    let out = '';
    let warn = false;
    if (cmd === 'help') {
      out = 'Supported: help, uname -a, df -h, free -m, termux-status, kali-cmds, clear';
    } else if (cmd === 'uname -a') {
      out = `Linux ${profile.codename} ${profile.kernelVersion} ${profile.cpuAbi} Android/${profile.androidRelease}`;
    } else if (cmd === 'df -h') {
      out = `/data Total: ${profile.totalStorageMb} MB | Free: ${profile.freeStorageMb} MB`;
    } else if (cmd === 'free -m') {
      out = `MemTotal: ${profile.totalRamMb} MB | MemAvailable: ${profile.availableRamMb} MB`;
    } else if (cmd === 'termux-status') {
      out = `Termux: ${profile.isTermuxInstalled ? 'INSTALLED' : 'MISSING'} | KeX: ${profile.isKexInstalled ? 'INSTALLED' : 'MISSING'}`;
    } else if (cmd === 'kali-cmds') {
      out = 'Run in Termux: nethunter | nethunter -r | nethunter kex & | nethunter kex stop';
    } else {
      out = `Copy '${cmd}' into Termux PRoot. TAWFIQ never runs unverified binaries in the APK sandbox.`;
      warn = true;
    }
    setTerminalLines((prev) => [...prev, { cmd, out, warn }]);
    setTerminalInput('');
  };

  const tierColorClass =
    activeReport.tier === 'FULLY_SUPPORTED'
      ? 'text-emerald-400'
      : activeReport.tier === 'PARTIALLY_SUPPORTED'
        ? 'text-amber-400'
        : activeReport.tier === 'EXPERIMENTAL'
          ? 'text-sky-400'
          : 'text-rose-400';

  const storagePct = Math.round(
    ((profile.totalStorageMb - profile.freeStorageMb) / Math.max(1, profile.totalStorageMb)) * 100
  );
  const ramPct = Math.round(
    ((profile.totalRamMb - profile.availableRamMb) / Math.max(1, profile.totalRamMb)) * 100
  );

  return (
    <div className="mx-auto w-full max-w-[390px] rounded-[28px] border border-[#243040] bg-[#0B0F14] p-3 shadow-2xl">
      {/* Status Bar */}
      <div className="flex items-center justify-between px-3 py-1.5 text-[11px] font-mono text-slate-400 tabular-nums">
        <span>{profile.codename} · Android {profile.androidRelease}</span>
        <span>{profile.batteryPercent}%</span>
      </div>

      {/* Screen Viewport */}
      <div className="h-[580px] overflow-y-auto rounded-2xl border border-[#1E293B] bg-[#0E131A] p-3.5 text-slate-100">
        {screen === 'dashboard' && (
          <div className="space-y-3.5">
            <div className="flex items-start justify-between gap-2">
              <div>
                <h3 className="font-display text-lg font-bold tracking-tight text-white">TAWFIQ</h3>
                <p className="text-[11px] text-slate-400">Kali Linux &amp; Compatibility Console</p>
              </div>
              <button
                type="button"
                onClick={onRefreshTelemetry}
                className="flex items-center gap-1 rounded-md border border-[#243040] bg-[#121820] px-2.5 py-1.5 text-[11px] font-medium text-slate-200 hover:border-cyan-500/50 transition-colors whitespace-nowrap shrink-0"
              >
                <RefreshCw className="h-3 w-3" />
                Refresh
              </button>
            </div>

            {/* Mode Switcher */}
            <div className="rounded-xl border border-[#243040] bg-[#121820] p-2.5 space-y-2">
              <div className="text-xs font-medium text-slate-300">Operating Mode</div>
              <div className="grid grid-cols-3 gap-1 rounded-lg bg-[#0B0F14] p-1">
                {(
                  [
                    ['ROOTLESS_KALI', 'Rootless'],
                    ['ROOTED_KALI', 'Rooted'],
                    ['NATIVE_LINUX_PORT', 'Native OS'],
                  ] as const
                ).map(([mode, label]) => (
                  <button
                    key={mode}
                    type="button"
                    onClick={() => onSelectMode(mode)}
                    className={`rounded-md py-1.5 text-[11px] font-medium transition-colors whitespace-nowrap ${
                      selectedMode === mode
                        ? 'bg-cyan-500/20 text-cyan-300'
                        : 'text-slate-400 hover:text-slate-200'
                    }`}
                  >
                    {label}
                  </button>
                ))}
              </div>
            </div>

            {/* Host Telemetry */}
            <div className="rounded-xl border border-[#243040] bg-[#121820] p-3 space-y-2.5 text-xs">
              <div className="flex justify-between">
                <span className="text-slate-400">Environment</span>
                <span className="font-mono text-slate-200">{distro} · {installPhase}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-400">Root Status</span>
                <span className="font-mono text-slate-200">{profile.rootStatus}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-400">Compatibility</span>
                <span className={`font-mono font-medium ${tierColorClass}`}>{activeReport.tierLabel}</span>
              </div>

              <div className="space-y-1 pt-1">
                <div className="flex justify-between text-[11px] font-mono tabular-nums">
                  <span className="text-slate-400">Storage</span>
                  <span>{profile.freeStorageMb} MB free / {profile.totalStorageMb} MB</span>
                </div>
                <div className="h-1.5 w-full overflow-hidden rounded-full bg-[#0B0F14]">
                  <div className="h-full bg-cyan-500" style={{ width: `${storagePct}%` }} />
                </div>
              </div>

              <div className="space-y-1">
                <div className="flex justify-between text-[11px] font-mono tabular-nums">
                  <span className="text-slate-400">RAM</span>
                  <span>{profile.availableRamMb} MB avail / {profile.totalRamMb} MB</span>
                </div>
                <div className="h-1.5 w-full overflow-hidden rounded-full bg-[#0B0F14]">
                  <div className="h-full bg-blue-500" style={{ width: `${ramPct}%` }} />
                </div>
              </div>

              <div className="space-y-1">
                <div className="flex justify-between text-[11px] font-mono tabular-nums">
                  <span className="text-slate-400">Setup Progress</span>
                  <span>{installProgress}%</span>
                </div>
                <div className="h-1.5 w-full overflow-hidden rounded-full bg-[#0B0F14]">
                  <div className="h-full bg-emerald-500" style={{ width: `${installProgress}%` }} />
                </div>
              </div>
            </div>

            {/* 7 Quick Actions */}
            <div className="rounded-xl border border-[#243040] bg-[#121820] p-3 space-y-2">
              <div className="text-xs font-medium text-slate-300">Quick Actions</div>
              <button
                type="button"
                onClick={() => setScreen('terminal')}
                className="w-full rounded-lg bg-cyan-500 px-3 py-2 text-xs font-semibold text-slate-950 hover:bg-cyan-400 transition-colors"
              >
                1. Launch Kali
              </button>
              <div className="grid grid-cols-2 gap-1.5 text-[11px]">
                <button
                  type="button"
                  onClick={() => setScreen('linux')}
                  className="rounded-lg border border-[#243040] bg-[#0E131A] px-2.5 py-2 text-left text-slate-200 hover:border-cyan-500/40"
                >
                  2. Install Kali
                </button>
                <button
                  type="button"
                  onClick={() => setScreen('terminal')}
                  className="rounded-lg border border-[#243040] bg-[#0E131A] px-2.5 py-2 text-left text-slate-200 hover:border-cyan-500/40"
                >
                  3. Open Terminal
                </button>
                <button
                  type="button"
                  onClick={() => setScreen('desktop')}
                  className="rounded-lg border border-[#243040] bg-[#0E131A] px-2.5 py-2 text-left text-slate-200 hover:border-cyan-500/40"
                >
                  4. Linux Desktop
                </button>
                <button
                  type="button"
                  onClick={() => setScreen('compatibility')}
                  className="rounded-lg border border-[#243040] bg-[#0E131A] px-2.5 py-2 text-left text-slate-200 hover:border-cyan-500/40"
                >
                  5. Compatibility
                </button>
                <button
                  type="button"
                  onClick={() => setScreen('monitor')}
                  className="rounded-lg border border-[#243040] bg-[#0E131A] px-2.5 py-2 text-left text-slate-200 hover:border-cyan-500/40"
                >
                  6. System Monitor
                </button>
                <button
                  type="button"
                  onClick={() => setScreen('settings')}
                  className="rounded-lg border border-[#243040] bg-[#0E131A] px-2.5 py-2 text-left text-slate-200 hover:border-cyan-500/40"
                >
                  7. Settings
                </button>
                <button
                  type="button"
                  onClick={() => setScreen('rooted')}
                  className="rounded-lg border border-[#243040] bg-[#0E131A] px-2.5 py-2 text-left text-slate-200 hover:border-cyan-500/40"
                >
                  Rooted &amp; NetHunter
                </button>
                <button
                  type="button"
                  onClick={() => setScreen('native_os')}
                  className="rounded-lg border border-[#243040] bg-[#0E131A] px-2.5 py-2 text-left text-slate-200 hover:border-cyan-500/40"
                >
                  Native OS Research
                </button>
                <button
                  type="button"
                  onClick={() => setScreen('files')}
                  className="col-span-2 rounded-lg border border-[#243040] bg-[#0E131A] px-2.5 py-2 text-left text-slate-200 hover:border-cyan-500/40"
                >
                  File Manager (SAF)
                </button>
              </div>
            </div>
          </div>
        )}

        {screen === 'linux' && (
          <div className="space-y-3 text-xs">
            <h4 className="font-display text-sm font-semibold text-white">Linux Environment Manager</h4>
            <div className="grid grid-cols-3 gap-1 rounded-lg bg-[#121820] p-1 border border-[#243040]">
              {(['KALI_LINUX', 'UBUNTU', 'DEBIAN'] as DistroType[]).map((d) => (
                <button
                  key={d}
                  type="button"
                  onClick={() => setDistro(d)}
                  className={`rounded py-1 text-[11px] font-medium ${
                    distro === d ? 'bg-cyan-500/20 text-cyan-300' : 'text-slate-400'
                  }`}
                >
                  {d.split('_')[0]}
                </button>
              ))}
            </div>

            <div className="rounded-xl border border-[#243040] bg-[#121820] p-3 space-y-2">
              {selectedMode === 'NATIVE_LINUX_PORT' && (
                <div className="rounded-lg border border-amber-500/40 bg-[#0B0F14] p-2 text-[11px] text-amber-300 space-y-1.5">
                  <div>Mode C is research-only. Switch to Mode A (Rootless) for Termux PRoot installation.</div>
                  <div className="flex gap-1.5">
                    <button
                      type="button"
                      onClick={() => setScreen('native_os')}
                      className="rounded bg-cyan-500 px-2 py-1 text-[10px] font-semibold text-slate-950"
                    >
                      Open Mode C Research
                    </button>
                    <button
                      type="button"
                      onClick={() => onSelectMode('ROOTLESS_KALI')}
                      className="rounded border border-[#243040] px-2 py-1 text-[10px] text-slate-200"
                    >
                      Switch to Mode A
                    </button>
                  </div>
                </div>
              )}
              <div className="font-mono text-[11px] text-slate-300">
                Phase: {installPhase} · Termux: {profile.isTermuxInstalled ? 'Installed' : 'Missing'}
              </div>
              {installError && <div className="text-[11px] text-rose-400">{installError}</div>}
              <div className="flex flex-wrap gap-1.5">
                <button
                  type="button"
                  disabled={selectedMode === 'NATIVE_LINUX_PORT'}
                  onClick={handleCheckAndPrepare}
                  className="rounded-md bg-cyan-500 px-2.5 py-1.5 text-[11px] font-semibold text-slate-950 disabled:opacity-40"
                >
                  Check Prerequisites
                </button>
                <button
                  type="button"
                  onClick={() => {
                    if (installPhase !== 'INSTALLED_STOPPED' && installPhase !== 'RUNNING') {
                      setInstallError('Cannot start session until Termux /etc/os-release output is verified.');
                      return;
                    }
                    setInstallError(null);
                    setInstallPhase(installPhase === 'RUNNING' ? 'INSTALLED_STOPPED' : 'RUNNING');
                  }}
                  className="rounded-md border border-[#243040] px-2.5 py-1.5 text-[11px] text-slate-200"
                >
                  {installPhase === 'RUNNING' ? 'Stop' : 'Start'}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setInstallPhase('INTERRUPTED');
                    setInstallProgress(0);
                    setInstallError('Setup interrupted. Remove partial rootfs in Termux before retrying.');
                  }}
                  className="rounded-md border border-[#243040] px-2.5 py-1.5 text-[11px] text-amber-300"
                >
                  Interrupted
                </button>
              </div>
              {verifiedPrettyName && (
                <div className="text-[11px] text-emerald-400">
                  Verified OS: {verifiedPrettyName}
                </div>
              )}
            </div>

            <div className="rounded-xl border border-[#243040] bg-[#121820] p-2.5 space-y-2">
              <div className="text-[11px] font-medium text-slate-200">
                Verify Real Termux Output (No Simulation)
              </div>
              <textarea
                rows={2}
                value={verifyInput}
                onChange={(e) => setVerifyInput(e.target.value)}
                placeholder='Paste output from: nethunter -c "cat /etc/os-release"'
                className="w-full rounded-lg border border-[#243040] bg-[#0B0F14] p-2 font-mono text-[10px] text-slate-100 focus:border-cyan-500 focus:outline-none"
              />
              <button
                type="button"
                onClick={handleVerifyRealOutput}
                className="w-full rounded-md border border-cyan-500/40 bg-cyan-500/15 py-1.5 text-[11px] font-medium text-cyan-300"
              >
                Verify Output
              </button>
            </div>

            {(installPhase === 'FAILED' || installPhase === 'INTERRUPTED') && (
              <div className="rounded-xl border border-rose-500/40 bg-[#121820] p-2.5 space-y-1 text-[11px]">
                <div className="font-semibold text-rose-400">Recovery Guidance</div>
                <p className="text-slate-300">
                  1. Verify F-Droid Termux &amp; storage headroom. 2. Clean partial download (`rm -rf ~/kali-arm64 ~/install-nethunter-termux`). 3. Re-run Check &amp; Prepare.
                </p>
              </div>
            )}

            {[
              'pkg update && pkg upgrade -y && pkg install -y wget && termux-setup-storage',
              'wget -O install-nethunter-termux https://offs.ec/2MceZWr',
              'chmod +x install-nethunter-termux && ./install-nethunter-termux',
            ].map((cmd, i) => (
              <div key={cmd} className="rounded-xl border border-[#243040] bg-[#121820] p-2.5 space-y-1.5">
                <div className="text-[11px] font-medium text-slate-300">Step {i + 1}</div>
                <pre className="overflow-x-auto font-mono text-[11px] text-cyan-300">{cmd}</pre>
                <button
                  type="button"
                  onClick={() => handleCopy(cmd)}
                  className="inline-flex items-center gap-1 rounded border border-[#243040] px-2 py-1 text-[10px] text-slate-300 hover:border-cyan-500/40"
                >
                  {copiedCmd === cmd ? <Check className="h-3 w-3 text-emerald-400" /> : <Copy className="h-3 w-3" />}
                  {copiedCmd === cmd ? 'Copied' : 'Copy Command'}
                </button>
              </div>
            ))}
          </div>
        )}

        {screen === 'terminal' && (
          <div className="flex h-full flex-col justify-between gap-2 text-xs">
            <div className="flex items-center justify-between">
              <div>
                <h4 className="font-display text-sm font-semibold text-white">Terminal Integration</h4>
                <div className="text-[10px] font-mono text-slate-400">
                  Keep-Awake: {keepAwake ? 'ON' : 'OFF'}
                </div>
              </div>
              <button
                type="button"
                onClick={() => setTerminalLines([])}
                className="rounded border border-[#243040] px-2 py-1 text-[11px] text-slate-300"
              >
                Clear
              </button>
            </div>

            <div className="flex flex-wrap gap-1">
              {['help', 'uname -a', 'df -h', 'free -m', 'termux-status', 'kali-cmds'].map((q) => (
                <button
                  key={q}
                  type="button"
                  onClick={() => handleRunTerminal(q)}
                  className="rounded border border-[#243040] bg-[#121820] px-2 py-1 font-mono text-[10px] text-cyan-300 hover:border-cyan-500/50"
                >
                  {q}
                </button>
              ))}
            </div>

            <div
              className="flex-1 overflow-y-auto rounded-xl border border-[#243040] bg-[#070A0E] p-2.5 font-mono space-y-2"
              style={{ fontSize: `${fontSizeSp - 2}px` }}
            >
              {terminalLines.map((line, idx) => (
                <div key={idx} className="space-y-0.5">
                  <div className="text-cyan-400">tawfiq@android:~$ {line.cmd}</div>
                  <div className={line.warn ? 'text-amber-300' : 'text-slate-200'}>{line.out}</div>
                </div>
              ))}
            </div>

            <form
              onSubmit={(e) => {
                e.preventDefault();
                handleRunTerminal(terminalInput);
              }}
              className="flex gap-1.5"
            >
              <input
                value={terminalInput}
                onChange={(e) => setTerminalInput(e.target.value)}
                placeholder="Type help or uname -a..."
                className="flex-1 rounded-lg border border-[#243040] bg-[#121820] px-2.5 py-1.5 font-mono text-xs text-slate-100 focus:border-cyan-500 focus:outline-none"
              />
              <button
                type="submit"
                className="rounded-lg bg-cyan-500 px-3 py-1.5 text-xs font-semibold text-slate-950"
              >
                Run
              </button>
            </form>
          </div>
        )}

        {screen === 'desktop' && (
          <div className="space-y-3 text-xs">
            <h4 className="font-display text-sm font-semibold text-white">XFCE + NetHunter KeX</h4>
            <div className="rounded-xl border border-[#243040] bg-[#121820] p-3 space-y-2.5">
              <div className="font-mono text-[11px] text-slate-300">
                Endpoint: 127.0.0.1:5901 · KeX App: {profile.isKexInstalled ? 'Installed' : 'Not Installed'}
              </div>
              <div className="grid grid-cols-4 gap-1">
                {['1280x720', '1600x900', '1920x1080', '2400x1080'].map((res) => (
                  <button
                    key={res}
                    type="button"
                    onClick={() => setDesktopRes(res)}
                    className={`rounded border py-1 font-mono text-[10px] ${
                      desktopRes === res
                        ? 'border-cyan-500 bg-cyan-500/20 text-cyan-300'
                        : 'border-[#243040] text-slate-400'
                    }`}
                  >
                    {res.split('x')[0]}
                  </button>
                ))}
              </div>
              <label className="flex items-center justify-between text-[11px] text-slate-300 cursor-pointer">
                <span>PRoot root mode (`-r`)</span>
                <input
                  type="checkbox"
                  checked={kexRoot}
                  onChange={(e) => setKexRoot(e.target.checked)}
                  className="rounded border-[#243040] bg-[#0B0F14]"
                />
              </label>
              <div className="space-y-1 font-mono text-[10px] text-cyan-300 bg-[#0B0F14] rounded p-2">
                <div>{kexRoot ? 'nethunter -r kex passwd' : 'nethunter kex passwd'}</div>
                <div>{kexRoot ? 'nethunter -r kex &' : 'nethunter kex &'}</div>
                <div>{kexRoot ? 'nethunter -r kex status' : 'nethunter kex status'}</div>
                <div>{kexRoot ? 'nethunter -r kex stop' : 'nethunter kex stop'}</div>
                <div>vncserver :1 -geometry {desktopRes} -localhost yes</div>
              </div>
              <p className="text-[11px] text-slate-400">
                Uses local TigerVNC software rendering over localhost rather than native GPU acceleration.
              </p>
            </div>
          </div>
        )}

        {screen === 'compatibility' && (
          <div className="space-y-2.5 text-xs">
            <h4 className="font-display text-sm font-semibold text-white">Compatibility Summary</h4>
            {[
              ['Mode A · Rootless', assessment.rootlessKali],
              ['Mode B · Rooted', assessment.rootedNetHunter],
              ['Mode C · Native OS', assessment.nativeLinuxOs],
            ].map(([title, rep]) => {
              const report = rep as FullCompatibilityAssessment['rootlessKali'];
              return (
                <div key={title as string} className="rounded-xl border border-[#243040] bg-[#121820] p-2.5 space-y-1">
                  <div className="font-medium text-slate-200">{title as string}</div>
                  <div className="font-mono text-[11px] text-cyan-300">{report.tierLabel}</div>
                  <p className="text-[11px] text-slate-400">{report.summary}</p>
                </div>
              );
            })}
            <button
              type="button"
              onClick={() => setScreen('rooted')}
              className="w-full rounded-lg border border-cyan-500/40 bg-cyan-500/10 py-2 text-[11px] font-medium text-cyan-300"
            >
              Open Mode B · Rooted &amp; NetHunter Diagnostics
            </button>
            <button
              type="button"
              onClick={() => setScreen('native_os')}
              className="w-full rounded-lg border border-[#243040] bg-[#121820] py-2 text-[11px] font-medium text-slate-200 hover:border-cyan-500/40"
            >
              Open Mode C · Native Linux OS Research
            </button>
          </div>
        )}

        {screen === 'native_os' && (
          <div className="space-y-3 text-xs">
            <div className="flex items-start justify-between gap-2">
              <div>
                <h4 className="font-display text-sm font-semibold text-white">Mode C · Native Linux OS Research</h4>
                <p className="text-[10px] text-slate-400">Exact-Codename Kernel, DTB, Drivers &amp; Recovery</p>
              </div>
              <button
                type="button"
                onClick={onRefreshTelemetry}
                className="rounded border border-[#243040] px-2 py-1 text-[10px] text-slate-300"
              >
                Re-scan
              </button>
            </div>

            <div className="rounded-xl border border-amber-500/40 bg-[#121820] p-2.5 space-y-1">
              <div className="text-[11px] font-semibold text-amber-400">Evidence-Only OS Replacement Policy</div>
              {assessment.nativeResearch.safetyBoundaries.map((rule) => (
                <div key={rule} className="text-[10px] text-slate-300">• {rule}</div>
              ))}
            </div>

            <div className="rounded-xl border border-[#243040] bg-[#121820] p-2.5 space-y-1.5 font-mono text-[10px]">
              <div className="font-sans text-xs font-medium text-white">1. Port &amp; Kernel Availability</div>
              <div className="text-cyan-300">{assessment.nativeResearch.compatibilityTier}</div>
              <div className="flex justify-between"><span className="text-slate-400">Codename</span><span>{assessment.nativeResearch.exactCodename}</span></div>
              <div className="flex justify-between"><span className="text-slate-400">Verified Port</span><span className="text-right">{assessment.nativeResearch.portName ?? 'None'}</span></div>
              <div className="flex justify-between"><span className="text-slate-400">Kali Bootable</span><span className="text-rose-400">FALSE</span></div>
              <p className="font-sans text-[10px] text-slate-300 pt-1">{assessment.nativeResearch.kernelSummary}</p>
            </div>

            <div className="rounded-xl border border-[#243040] bg-[#121820] p-2.5 space-y-1.5">
              <div className="text-[11px] font-semibold text-white">2. Bootloader, DTB &amp; Vendor Blobs</div>
              <p className="text-[10px] text-slate-300">{assessment.nativeResearch.bootloaderAnalysis}</p>
              <div className="font-mono text-[10px] text-cyan-300">
                DTB: {assessment.nativeResearch.deviceTreeAndVendor.dtbRequirement}
              </div>
              <p className="text-[10px] text-slate-400">{assessment.nativeResearch.deviceTreeAndVendor.vendorBlobsNote}</p>
            </div>

            <div className="rounded-xl border border-[#243040] bg-[#121820] p-2.5 space-y-1.5">
              <div className="text-[11px] font-semibold text-white">3. Hardware Support Matrix</div>
              {assessment.nativeResearch.hardwareMatrix.map((sub) => (
                <div key={sub.subsystem} className="border-t border-[#1E293B] pt-1 space-y-0.5">
                  <div className="flex justify-between font-mono text-[10px]">
                    <span className="text-slate-200">{sub.subsystem}</span>
                    <span className={sub.status === 'WORKING' ? 'text-emerald-400' : sub.status === 'PARTIAL' ? 'text-amber-400' : 'text-rose-400'}>
                      {sub.status}
                    </span>
                  </div>
                  <div className="text-[10px] text-slate-400">{sub.driverNotes}</div>
                </div>
              ))}
            </div>

            <div className="rounded-xl border border-[#243040] bg-[#121820] p-2.5 space-y-1">
              <div className="text-[11px] font-semibold text-white">4. Backup &amp; Recovery Plan</div>
              <div className="font-mono text-[10px] text-cyan-300">
                Backups: {assessment.nativeResearch.recoveryPlan.mandatoryBackupPartitions.join(', ')}
              </div>
              <p className="text-[10px] text-amber-300">{assessment.nativeResearch.recoveryPlan.emergencyUnbrickNote}</p>
            </div>
          </div>
        )}

        {screen === 'rooted' && (
          <div className="space-y-3 text-xs">
            <div className="flex items-start justify-between gap-2">
              <div>
                <h4 className="font-display text-sm font-semibold text-white">Mode B · Rooted Compatibility</h4>
                <p className="text-[10px] text-slate-400">Read-Only Root, Magisk, NetHunter Lite &amp; Kernel Checks</p>
              </div>
              <button
                type="button"
                onClick={onRefreshTelemetry}
                className="rounded border border-[#243040] px-2 py-1 text-[10px] text-slate-300"
              >
                Re-scan
              </button>
            </div>

            <div className="rounded-xl border border-amber-500/40 bg-[#121820] p-2.5 space-y-1">
              <div className="text-[11px] font-semibold text-amber-400">Safety &amp; Hardware Boundaries</div>
              {assessment.rootedDetails.explicitSafetyWarnings.map((w) => (
                <div key={w} className="text-[10px] text-slate-300">• {w}</div>
              ))}
            </div>

            <div className="rounded-xl border border-[#243040] bg-[#121820] p-2.5 space-y-1.5 font-mono text-[10px]">
              <div className="font-sans text-xs font-medium text-white">Read-Only Root &amp; Magisk Status</div>
              <div className="text-cyan-300">{assessment.rootedNetHunter.tierLabel}</div>
              <div className="flex justify-between"><span className="text-slate-400">Root Status</span><span>{profile.rootStatus}</span></div>
              <div className="flex justify-between"><span className="text-slate-400">Magisk</span><span>{assessment.rootedDetails.magiskDetected ? (assessment.rootedDetails.magiskVersionName ? `v${assessment.rootedDetails.magiskVersionName}` : 'Marker') : 'Not Detected'}</span></div>
              <div className="flex justify-between"><span className="text-slate-400">SELinux</span><span>{assessment.rootedDetails.selinuxState}</span></div>
              <p className="font-sans text-[10px] text-slate-300 pt-1">{assessment.rootedDetails.magiskCompatibilityNote}</p>
            </div>

            <div className="rounded-xl border border-[#243040] bg-[#121820] p-2.5 space-y-1.5">
              <div className="text-[11px] font-semibold text-white">1. Generic Root: NetHunter Lite</div>
              <p className="text-[10px] text-slate-300">{assessment.rootedDetails.netHunterLiteSummary}</p>
              {assessment.rootedDetails.netHunterLiteSteps.map((step) => (
                <div key={step} className="text-[10px] text-slate-400">{step}</div>
              ))}
            </div>

            <div className="rounded-xl border border-[#243040] bg-[#121820] p-2.5 space-y-1.5">
              <div className="text-[11px] font-semibold text-white">2. Device-Specific Kernel Check</div>
              <div className="font-mono text-[10px] text-slate-300">
                Codename: {profile.codename} · Kernel Tag: {assessment.rootedDetails.kernelSignatureDetected ? 'Detected' : 'Not Detected'}
              </div>
              <p className="text-[10px] text-slate-400">{assessment.rootedDetails.deviceKernelSummary}</p>
            </div>

            <div className="rounded-xl border border-[#243040] bg-[#121820] p-2.5 space-y-2">
              <div className="text-[11px] font-semibold text-white">External Wireless Adapters (USB OTG)</div>
              {assessment.rootedDetails.wirelessGuidance.map((ad) => (
                <div key={ad.driverModule} className="border-t border-[#1E293B] pt-1.5 space-y-0.5">
                  <div className="font-mono text-[10px] text-cyan-300">{ad.chipsetFamily} ({ad.driverModule})</div>
                  <div className="text-[10px] text-slate-200">{ad.capabilities}</div>
                  <div className="text-[10px] text-slate-400">{ad.kernelNote}</div>
                </div>
              ))}
            </div>
          </div>
        )}

        {screen === 'monitor' && (
          <div className="space-y-3 text-xs">
            <h4 className="font-display text-sm font-semibold text-white">System Monitor</h4>
            <div className="rounded-xl border border-[#243040] bg-[#121820] p-3 space-y-1.5 font-mono text-[11px] tabular-nums">
              <div className="font-sans text-xs font-medium text-slate-200 mb-1">Android Host Telemetry</div>
              <div className="flex justify-between"><span className="text-slate-400">CPU ABI</span><span>{profile.cpuAbi}</span></div>
              <div className="flex justify-between"><span className="text-slate-400">SoC</span><span>{profile.socInfo}</span></div>
              <div className="flex justify-between"><span className="text-slate-400">RAM</span><span>{profile.availableRamMb}/{profile.totalRamMb} MB</span></div>
              <div className="flex justify-between"><span className="text-slate-400">/data Free</span><span>{profile.freeStorageMb} MB</span></div>
              <div className="flex justify-between"><span className="text-slate-400">Thermal</span><span>{profile.thermalStatus}</span></div>
            </div>
            <div className="rounded-xl border border-[#243040] bg-[#121820] p-3 space-y-1.5 font-mono text-[11px]">
              <div className="font-sans text-xs font-medium text-slate-200 mb-1">Linux Userspace State</div>
              <div className="flex justify-between"><span className="text-slate-400">Distro</span><span>{distro}</span></div>
              <div className="flex justify-between"><span className="text-slate-400">Phase</span><span>{installPhase}</span></div>
            </div>
          </div>
        )}

        {screen === 'files' && (
          <div className="space-y-3 text-xs">
            <h4 className="font-display text-sm font-semibold text-white">Safe File Manager (SAF)</h4>
            <div className="rounded-xl border border-[#243040] bg-[#121820] p-3 space-y-2">
              <p className="text-[11px] text-slate-400">
                Uses Android Storage Access Framework (`OpenDocument` / `CreateDocument`) without requesting unrestricted storage access.
              </p>
              <div className="font-mono text-[11px] text-slate-300">
                Permissions: INTERNET, ACCESS_NETWORK_STATE, POST_NOTIFICATIONS
              </div>
            </div>
            {storageAdvisory && (
              <div className="rounded-xl border border-cyan-500/40 bg-[#121820] p-3 space-y-1">
                <div className="text-[11px] font-semibold text-cyan-300">External SD / Storage Advisory</div>
                <p className="text-[10px] text-slate-300">
                  Removable SD storage mounted with `noexec` cannot execute Linux ELF binaries; keep active PRoot rootfs inside Termux private internal storage.
                </p>
              </div>
            )}
          </div>
        )}

        {screen === 'settings' && (
          <div className="space-y-3 text-xs">
            <h4 className="font-display text-sm font-semibold text-white">Settings &amp; Security</h4>
            <div className="rounded-xl border border-[#243040] bg-[#121820] p-3 space-y-2.5">
              <div className="flex items-center justify-between">
                <span>Terminal Font: {fontSizeSp} sp</span>
                <div className="flex gap-1">
                  <button
                    type="button"
                    onClick={() => setFontSizeSp((s) => Math.max(10, s - 1))}
                    className="rounded border border-[#243040] px-2 py-0.5"
                  >
                    -
                  </button>
                  <button
                    type="button"
                    onClick={() => setFontSizeSp((s) => Math.min(20, s + 1))}
                    className="rounded border border-[#243040] px-2 py-0.5"
                  >
                    +
                  </button>
                </div>
              </div>
              <label className="flex items-center justify-between text-[11px] text-slate-300 cursor-pointer">
                <span>Keep screen awake in terminal</span>
                <input
                  type="checkbox"
                  checked={keepAwake}
                  onChange={(e) => setKeepAwake(e.target.checked)}
                  className="rounded border-[#243040] bg-[#0B0F14]"
                />
              </label>
              <label className="flex items-center justify-between text-[11px] text-slate-300 cursor-pointer">
                <span>Show external SD storage advisory</span>
                <input
                  type="checkbox"
                  checked={storageAdvisory}
                  onChange={(e) => setStorageAdvisory(e.target.checked)}
                  className="rounded border-[#243040] bg-[#0B0F14]"
                />
              </label>
              <p className="text-[11px] text-slate-400">
                No root exploits, no automatic partition modification, and no hidden telemetry uploads.
              </p>
            </div>
          </div>
        )}
      </div>

      {/* Bottom Navigation Bar mirroring MainActivity.kt */}
      <div className="mt-2.5 grid grid-cols-5 gap-1 rounded-xl border border-[#1E293B] bg-[#121820] p-1">
        {(
          [
            ['dashboard', 'Home', Layers],
            ['linux', 'Linux', HardDrive],
            ['terminal', 'Term', Terminal],
            ['desktop', 'KeX', Monitor],
            ['settings', 'Config', Settings],
          ] as const
        ).map(([target, label, Icon]) => (
          <button
            key={target}
            type="button"
            onClick={() => setScreen(target)}
            className={`flex flex-col items-center gap-0.5 rounded-lg py-1.5 text-[10px] font-medium transition-colors ${
              screen === target ? 'bg-cyan-500/15 text-cyan-300' : 'text-slate-400 hover:text-slate-200'
            }`}
          >
            <Icon className="h-3.5 w-3.5" />
            <span>{label}</span>
          </button>
        ))}
      </div>
      <div className="mt-2 flex items-center justify-between px-2 text-[11px] text-slate-500">
        <button type="button" onClick={() => setScreen('compatibility')} className="hover:text-cyan-300 flex items-center gap-1">
          <Shield className="h-3 w-3" /> Compat
        </button>
        <button type="button" onClick={() => setScreen('rooted')} className="hover:text-cyan-300 flex items-center gap-1">
          <Shield className="h-3 w-3" /> Rooted
        </button>
        <button type="button" onClick={() => setScreen('monitor')} className="hover:text-cyan-300 flex items-center gap-1">
          <Cpu className="h-3 w-3" /> Monitor
        </button>
        <button type="button" onClick={() => setScreen('files')} className="hover:text-cyan-300 flex items-center gap-1">
          <FolderOpen className="h-3 w-3" /> SAF Files
        </button>
      </div>
    </div>
  );
};
