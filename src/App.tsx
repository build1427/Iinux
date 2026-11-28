import { useMemo, useState } from 'react';
import {
  PRESET_DEVICE_PROFILES,
  assessDeviceCompatibility,
  OperatingMode,
  DeviceProfile,
} from './domain/compatibilityEngine';
import { TawfiqPhoneSimulator } from './components/TawfiqPhoneSimulator';
import { TawfiqMobileLinuxShell } from './components/TawfiqMobileLinuxShell';
import { CompatibilityLab } from './components/CompatibilityLab';
import { ProjectExplorer } from './components/ProjectExplorer';
import { BuildAndDocsPanel } from './components/BuildAndDocsPanel';

type ActiveSection = 'console' | 'compatibility' | 'explorer' | 'build';
type ProductView = 'ANDROID_APP' | 'MOBILE_LINUX_OS';

export default function App() {
  const [section, setSection] = useState<ActiveSection>('console');
  const [productView, setProductView] = useState<ProductView>('MOBILE_LINUX_OS');
  const [selectedProfileId, setSelectedProfileId] = useState<string>(PRESET_DEVICE_PROFILES[2].id);
  const [selectedMode, setSelectedMode] = useState<OperatingMode>('ROOTLESS_KALI');
  const [customOverrides, setCustomOverrides] = useState<{
    isTermuxInstalled?: boolean;
    isInternetConnected?: boolean;
    freeStorageMb?: number;
  }>({});

  const baseProfile =
    PRESET_DEVICE_PROFILES.find((p) => p.id === selectedProfileId) ?? PRESET_DEVICE_PROFILES[0];

  const activeProfile: DeviceProfile = useMemo(
    () => ({
      ...baseProfile,
      isTermuxInstalled: customOverrides.isTermuxInstalled ?? baseProfile.isTermuxInstalled,
      isInternetConnected: customOverrides.isInternetConnected ?? baseProfile.isInternetConnected,
      freeStorageMb: customOverrides.freeStorageMb ?? baseProfile.freeStorageMb,
    }),
    [baseProfile, customOverrides]
  );

  const assessment = useMemo(() => assessDeviceCompatibility(activeProfile), [activeProfile]);

  const handleSelectProfile = (id: string) => {
    setSelectedProfileId(id);
    setCustomOverrides({});
  };

  return (
    <div className="min-h-screen bg-[#0B0F14] text-slate-100 flex flex-col">
      {/* Three-Zone Top Bar Contract */}
      <header className="border-b border-[#1E293B] bg-[#0B0F14]">
        <div className="mx-auto flex max-w-[1320px] items-center justify-between gap-8 px-6 py-4">
          <a
            href="#console"
            onClick={(e) => {
              e.preventDefault();
              setSection('console');
            }}
            className="font-display text-xl font-bold tracking-tight text-white whitespace-nowrap shrink-0"
          >
            TAWFIQ
          </a>

          <nav className="hidden md:flex items-center gap-7 text-sm font-medium text-slate-300">
            {(
              [
                ['console', 'Console'],
                ['compatibility', 'Compatibility'],
                ['explorer', 'Project Explorer'],
                ['build', 'Build & Docs'],
              ] as const
            ).map(([key, label]) => (
              <button
                key={key}
                type="button"
                onClick={() => setSection(key)}
                className={`pb-0.5 transition-colors whitespace-nowrap shrink-0 border-b ${
                  section === key
                    ? 'border-cyan-400 text-white'
                    : 'border-transparent hover:text-white'
                }`}
              >
                {label}
              </button>
            ))}
          </nav>

          <a
            href="/api/project/download"
            className="rounded-lg bg-cyan-500 px-4 py-2 text-xs font-semibold text-slate-950 hover:bg-cyan-400 transition-colors whitespace-nowrap shrink-0"
          >
            Download Android Project
          </a>
        </div>
      </header>

      {/* Main Content Viewport */}
      <main className="mx-auto w-full max-w-[1320px] flex-1 px-6 py-8">
        {/* Mobile Navigation Strip */}
        <div className="mb-6 flex md:hidden items-center gap-1 rounded-lg border border-[#243040] bg-[#121820] p-1 overflow-x-auto">
          {(
            [
              ['console', 'Console'],
              ['compatibility', 'Compatibility'],
              ['explorer', 'Explorer'],
              ['build', 'Build'],
            ] as const
          ).map(([key, label]) => (
            <button
              key={key}
              type="button"
              onClick={() => setSection(key)}
              className={`rounded-md px-3 py-1.5 text-xs font-medium whitespace-nowrap shrink-0 ${
                section === key ? 'bg-cyan-500/20 text-cyan-300' : 'text-slate-400'
              }`}
            >
              {label}
            </button>
          ))}
        </div>

        {section === 'console' && (
          <div className="grid grid-cols-1 items-start gap-8 lg:grid-cols-12">
            {/* Left Column: Two-Product Ecosystem & Live Hardware Controls */}
            <div className="lg:col-span-6 space-y-6">
              <div className="space-y-3">
                <div className="text-xs text-slate-400 flex flex-wrap items-center gap-2">
                  <span>Phosh / Ubuntu Touch Architecture</span>
                  <span aria-hidden="true">·</span>
                  <span>Kotlin Android Manager</span>
                  <span aria-hidden="true">·</span>
                  <span>Recoverable Android Safety</span>
                </div>
                <h1 className="font-display text-3xl sm:text-4xl font-bold tracking-tight text-white max-w-2xl text-balance">
                  Smartphone-First Mobile Linux OS &amp; Android Kali Manager
                </h1>
                <p className="text-sm sm:text-base leading-relaxed text-slate-300 max-w-2xl">
                  TAWFIQ cleanly separates two distinct products: the <strong>TAWFIQ Android App</strong> running Kali environments inside Android, and <strong>TAWFIQ Mobile Linux OS</strong>—a native touch-first smartphone Linux shell for verified hardware with device-specific kernels and drivers.
                </p>
              </div>

              {/* Two-Product Switcher inside Workspace */}
              <div className="rounded-xl border border-[#243040] bg-[#121820] p-4 space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-display text-sm font-semibold text-white">
                    Active Ecosystem Product
                  </span>
                  <span className="font-mono text-[11px] text-cyan-300">
                    {productView === 'MOBILE_LINUX_OS' ? 'Native OS Target (/mobile-os)' : 'Android Host App (/android)'}
                  </span>
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => setProductView('MOBILE_LINUX_OS')}
                    className={`rounded-xl border px-3.5 py-3 text-left transition-colors ${
                      productView === 'MOBILE_LINUX_OS'
                        ? 'border-cyan-500 bg-cyan-500/15 text-white'
                        : 'border-[#243040] bg-[#0B0F14] text-slate-300 hover:border-slate-600'
                    }`}
                  >
                    <div className="text-xs font-semibold">TAWFIQ Mobile Linux OS</div>
                    <div className="mt-1 text-[11px] text-slate-400">
                      Phosh / Wayland smartphone shell, gesture nav, Kali tools &amp; recovery.
                    </div>
                  </button>
                  <button
                    type="button"
                    onClick={() => setProductView('ANDROID_APP')}
                    className={`rounded-xl border px-3.5 py-3 text-left transition-colors ${
                      productView === 'ANDROID_APP'
                        ? 'border-cyan-500 bg-cyan-500/15 text-white'
                        : 'border-[#243040] bg-[#0B0F14] text-slate-300 hover:border-slate-600'
                    }`}
                  >
                    <div className="text-xs font-semibold">TAWFIQ Android App</div>
                    <div className="mt-1 text-[11px] text-slate-400">
                      Manages Rootless Termux, KeX &amp; read-only rooted checks inside Android.
                    </div>
                  </button>
                </div>
                <p className="text-xs text-slate-400">
                  {productView === 'MOBILE_LINUX_OS'
                    ? 'Native replacement applies ONLY to verified hardware with device-specific kernel, DTB, and drivers. Keep Android recoverable until a compatible port is tested.'
                    : 'The TAWFIQ Android APK manages Linux environments inside Android and never claims to be a standalone native Linux operating system.'}
                </p>
              </div>

              {/* Scenario & Device Profile Selector */}
              <div className="rounded-xl border border-[#243040] bg-[#121820] p-5 space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <h2 className="font-display text-base font-semibold text-white">
                    Test Hardware Profile &amp; Driver Conditions
                  </h2>
                  <span className="font-mono text-xs text-cyan-300">
                    {activeProfile.manufacturer} {activeProfile.model} ({activeProfile.codename})
                  </span>
                </div>

                <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                  {PRESET_DEVICE_PROFILES.map((preset) => (
                    <button
                      key={preset.id}
                      type="button"
                      onClick={() => handleSelectProfile(preset.id)}
                      className={`rounded-lg border px-3.5 py-2.5 text-left transition-colors ${
                        selectedProfileId === preset.id
                          ? 'border-cyan-500 bg-cyan-500/10 text-white'
                          : 'border-[#243040] bg-[#0E131A] text-slate-300 hover:border-slate-600'
                      }`}
                    >
                      <div className="text-xs font-semibold">{preset.label}</div>
                      <div className="mt-0.5 font-mono text-[11px] text-slate-400">
                        {preset.cpuAbi} · {preset.freeStorageMb} MB free
                      </div>
                    </button>
                  ))}
                </div>

                {/* Live toggles matching required test matrix */}
                <div className="grid grid-cols-1 gap-3 border-t border-[#1E293B] pt-4 sm:grid-cols-3 text-xs">
                  <label className="flex items-center gap-2 text-slate-300 cursor-pointer">
                    <input
                      type="checkbox"
                      checked={activeProfile.isTermuxInstalled}
                      onChange={(e) =>
                        setCustomOverrides((prev) => ({
                          ...prev,
                          isTermuxInstalled: e.target.checked,
                        }))
                      }
                      className="rounded border-[#243040] bg-[#0B0F14]"
                    />
                    Termux Installed
                  </label>
                  <label className="flex items-center gap-2 text-slate-300 cursor-pointer">
                    <input
                      type="checkbox"
                      checked={activeProfile.isInternetConnected}
                      onChange={(e) =>
                        setCustomOverrides((prev) => ({
                          ...prev,
                          isInternetConnected: e.target.checked,
                        }))
                      }
                      className="rounded border-[#243040] bg-[#0B0F14]"
                    />
                    Internet Online
                  </label>
                  <label className="flex items-center gap-2 text-slate-300 cursor-pointer">
                    <input
                      type="checkbox"
                      checked={activeProfile.freeStorageMb < 2500}
                      onChange={(e) =>
                        setCustomOverrides((prev) => ({
                          ...prev,
                          freeStorageMb: e.target.checked ? 1100 : baseProfile.freeStorageMb,
                        }))
                      }
                      className="rounded border-[#243040] bg-[#0B0F14]"
                    />
                    Simulate Low Storage
                  </label>
                </div>
              </div>

              {/* Three Operating Modes Summary */}
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
                <div className="rounded-xl border border-[#243040] bg-[#121820] p-4 space-y-1.5">
                  <div className="text-xs font-semibold text-white">Mode A · Rootless</div>
                  <div className="font-mono text-xs text-cyan-300">
                    {assessment.rootlessKali.tierLabel}
                  </div>
                  <p className="text-xs text-slate-400 leading-relaxed">
                    Guided Termux PRoot &amp; NetHunter KeX inside Android without root.
                  </p>
                </div>
                <div className="rounded-xl border border-[#243040] bg-[#121820] p-4 space-y-1.5">
                  <div className="text-xs font-semibold text-white">Mode B · Rooted</div>
                  <div className="font-mono text-xs text-cyan-300">
                    {assessment.rootedNetHunter.tierLabel}
                  </div>
                  <p className="text-xs text-slate-400 leading-relaxed">
                    Read-only Magisk checks separating NetHunter Lite from kernels.
                  </p>
                </div>
                <div className="rounded-xl border border-[#243040] bg-[#121820] p-4 space-y-1.5">
                  <div className="text-xs font-semibold text-white">Mode C · Native OS</div>
                  <div className="font-mono text-xs text-cyan-300">
                    {assessment.nativeLinuxOs.tierLabel}
                  </div>
                  <p className="text-xs text-slate-400 leading-relaxed">
                    Device-specific kernel, DTB, driver matrix &amp; Android rollback checks.
                  </p>
                </div>
              </div>
            </div>

            {/* Right Column: Interactive Product Shell (Mobile Linux OS or Android App) */}
            <div className="lg:col-span-6">
              {productView === 'MOBILE_LINUX_OS' ? (
                <TawfiqMobileLinuxShell
                  key={activeProfile.id}
                  profile={activeProfile}
                  assessment={assessment}
                  onSwitchToAndroidApp={() => setProductView('ANDROID_APP')}
                />
              ) : (
                <TawfiqPhoneSimulator
                  profile={activeProfile}
                  assessment={assessment}
                  selectedMode={selectedMode}
                  onSelectMode={setSelectedMode}
                  onRefreshTelemetry={() => setCustomOverrides({})}
                />
              )}
            </div>
          </div>
        )}

        {section === 'compatibility' && (
          <div className="space-y-6">
            <div className="flex flex-wrap items-center justify-between gap-4">
              <div>
                <h1 className="font-display text-2xl font-bold text-white">
                  Device Compatibility Workbench
                </h1>
                <p className="text-sm text-slate-400">
                  Assessing {activeProfile.manufacturer} {activeProfile.model} (codename: {activeProfile.codename})
                </p>
              </div>
              <select
                value={selectedProfileId}
                onChange={(e) => handleSelectProfile(e.target.value)}
                className="rounded-lg border border-[#243040] bg-[#121820] px-3 py-2 text-xs text-slate-200 focus:border-cyan-500 focus:outline-none"
              >
                {PRESET_DEVICE_PROFILES.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.label}
                  </option>
                ))}
              </select>
            </div>
            <CompatibilityLab profile={activeProfile} assessment={assessment} />
          </div>
        )}

        {section === 'explorer' && (
          <div className="space-y-4">
            <div>
              <h1 className="font-display text-2xl font-bold text-white">
                TAWFIQ Ecosystem Project Explorer
              </h1>
              <p className="text-sm text-slate-400">
                Browse both `/android` (TAWFIQ Android App Kotlin/Compose sources) and `/mobile-os` (TAWFIQ Mobile Linux OS Phosh, systemd, AppArmor, and rollback specs).
              </p>
            </div>
            <ProjectExplorer />
          </div>
        )}

        {section === 'build' && (
          <div className="space-y-4">
            <div>
              <h1 className="font-display text-2xl font-bold text-white">
                Build Verification &amp; Release Documentation
              </h1>
              <p className="text-sm text-slate-400">
                Inspect server build toolchains and export either the Android Studio project or Mobile Linux OS specifications.
              </p>
            </div>
            <BuildAndDocsPanel />
          </div>
        )}
      </main>

      <footer className="border-t border-[#1E293B] py-5 text-xs text-slate-500">
        <div className="mx-auto flex max-w-[1320px] flex-wrap items-center justify-between gap-4 px-6">
          <span>TAWFIQ · Android App (/android) &amp; Mobile Linux OS (/mobile-os)</span>
          <span>Phosh Touch Shell · Recoverable Android Policy · Evidence-Gated Porting</span>
        </div>
      </footer>
    </div>
  );
}
