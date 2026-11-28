import React, { useEffect, useState } from 'react';
import { Download } from 'lucide-react';

interface EnvInfo {
  runtime: string;
  nodeVersion: string;
  platform: string;
  toolchains: {
    java: boolean;
    gradle: boolean;
    adb: boolean;
    sdkmanager: boolean;
  };
  androidProjectFiles: number;
  mobileOsFiles?: number;
  totalLines: number;
  apkCompilationNotice: string;
}

export const BuildAndDocsPanel: React.FC = () => {
  const [envInfo, setEnvInfo] = useState<EnvInfo | null>(null);

  useEffect(() => {
    fetch('/api/environment')
      .then((res) => res.json())
      .then(setEnvInfo)
      .catch(() => null);
  }, []);

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="rounded-xl border border-[#243040] bg-[#121820] p-6 space-y-4">
          <h3 className="font-display text-lg font-semibold text-white">
            Container Toolchain Inspection
          </h3>
          <p className="text-sm text-slate-400">
            Live verification of available compilers in the current sandbox. TAWFIQ separates the Android Studio APK (`/android`) from Mobile Linux OS target configurations (`/mobile-os`).
          </p>
          {envInfo && (
            <div className="space-y-2.5 font-mono text-xs tabular-nums">
              <div className="flex justify-between border-b border-[#1E293B] pb-2">
                <span className="text-slate-400">Host Runtime</span>
                <span className="text-slate-200">{envInfo.runtime} ({envInfo.nodeVersion})</span>
              </div>
              <div className="flex justify-between border-b border-[#1E293B] pb-2">
                <span className="text-slate-400">Android Project Files</span>
                <span className="text-cyan-300">{envInfo.androidProjectFiles} files · {envInfo.totalLines} lines</span>
              </div>
              <div className="flex justify-between border-b border-[#1E293B] pb-2">
                <span className="text-slate-400">Mobile Linux OS Configs</span>
                <span className="text-cyan-300">{envInfo.mobileOsFiles ?? 0} files (/mobile-os)</span>
              </div>
              <div className="flex justify-between border-b border-[#1E293B] pb-2">
                <span className="text-slate-400">JDK (`java`)</span>
                <span className={envInfo.toolchains.java ? 'text-emerald-400' : 'text-amber-400'}>
                  {envInfo.toolchains.java ? 'Installed' : 'Not Installed'}
                </span>
              </div>
              <div className="flex justify-between border-b border-[#1E293B] pb-2">
                <span className="text-slate-400">Gradle / Android SDK</span>
                <span className={envInfo.toolchains.sdkmanager ? 'text-emerald-400' : 'text-amber-400'}>
                  {envInfo.toolchains.sdkmanager ? 'Installed' : 'Not Installed'}
                </span>
              </div>
              <p className="font-sans text-xs text-slate-300 pt-1">{envInfo.apkCompilationNotice}</p>
            </div>
          )}
          <div className="flex flex-wrap gap-2.5">
            <a
              href="/api/project/download"
              className="inline-flex items-center gap-2 rounded-lg bg-cyan-500 px-4 py-2 text-xs font-semibold text-slate-950 hover:bg-cyan-400 transition-colors"
            >
              <Download className="h-4 w-4" />
              Download Android App (.zip)
            </a>
            <a
              href="/api/project/download?target=mobile-os"
              className="inline-flex items-center gap-2 rounded-lg border border-[#243040] bg-[#0B0F14] px-4 py-2 text-xs font-semibold text-slate-200 hover:border-cyan-500/50 transition-colors"
            >
              <Download className="h-4 w-4 text-cyan-400" />
              Download Mobile Linux OS (.zip)
            </a>
          </div>
        </div>

        <div className="rounded-xl border border-[#243040] bg-[#121820] p-6 space-y-4">
          <h3 className="font-display text-lg font-semibold text-white">
            APK Compilation &amp; Signed Release Commands
          </h3>
          <div className="space-y-3 text-xs">
            <div>
              <div className="font-medium text-slate-300 mb-1">1. Run JVM Unit Tests</div>
              <pre className="rounded-lg border border-[#243040] bg-[#0B0F14] p-3 font-mono text-cyan-300 overflow-x-auto">
                ./gradlew testDebugUnitTest
              </pre>
            </div>
            <div>
              <div className="font-medium text-slate-300 mb-1">2. Build Debug APK</div>
              <pre className="rounded-lg border border-[#243040] bg-[#0B0F14] p-3 font-mono text-cyan-300 overflow-x-auto">
                ./gradlew assembleDebug
              </pre>
            </div>
            <div>
              <div className="font-medium text-slate-300 mb-1">3. Reproducible Signed Release APK &amp; AAB (`lintRelease` + `apksigner verify`)</div>
              <pre className="rounded-lg border border-[#243040] bg-[#0B0F14] p-3 font-mono text-cyan-300 overflow-x-auto">{`export TAWFIQ_KEYSTORE_PATH="$HOME/tawfiq-release.jks"
export TAWFIQ_KEYSTORE_PASSWORD="..."
export TAWFIQ_KEY_ALIAS="tawfiq_release"
export TAWFIQ_KEY_PASSWORD="..."
chmod +x scripts/build-release.sh && ./scripts/build-release.sh`}</pre>
            </div>
          </div>
        </div>
      </div>

      {/* Android Test Suite Coverage Matrix */}
      <div className="rounded-xl border border-[#243040] bg-[#121820] p-6 space-y-4">
        <div className="space-y-1">
          <h3 className="font-display text-lg font-semibold text-white">
            Android Unit &amp; Instrumentation Test Coverage (Run via Gradle)
          </h3>
          <p className="text-sm text-slate-400">
            Execute these tests locally in Android Studio or via `./gradlew testDebugUnitTest` and `./gradlew connectedDebugAndroidTest`. None are marked as passed in this Node.js container because JDK/Android SDK are absent.
          </p>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead>
              <tr className="border-b border-[#243040] text-slate-400">
                <th className="py-2 pr-4 font-medium">Scenario</th>
                <th className="py-2 pr-4 font-medium">Test File</th>
                <th className="py-2 font-medium">Execution Status in Container</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#1E293B]">
              {[
                ['Android without root / with root', 'CompatibilityEngineTest.kt', 'Pending local Gradle run'],
                ['Read-only root/Magisk checks, NetHunter Lite vs kernel hardware separation', 'RootedCompatibilityEvaluatorTest.kt', 'Pending local Gradle run'],
                ['Native OS port research, DTB/vendor/recovery & generic rootfs rejection', 'NativeLinuxResearchEngineTest.kt', 'Pending local Gradle run'],
                ['Unsupported device & model-family rejection', 'CompatibilityEngineTest.kt', 'Pending local Gradle run'],
                ['Unsupported Linux kernel / native OS block', 'CompatibilityEngineTest.kt', 'Pending local Gradle run'],
                ['No internet / insufficient storage / missing Termux', 'EnvironmentRepositoryTest.kt', 'Pending local Gradle run'],
                ['Failed & interrupted installation state recovery', 'EnvironmentRepositoryTest.kt', 'Pending local Gradle run'],
                ['Security gate, SHA-256 & permission posture', 'SecurityControlsTest.kt / PermissionAndSafetyPolicyTest.kt', 'Pending local Gradle run'],
                ['Termux discovery, /etc/os-release verification & Signal 9 errors', 'TermuxDiscoveryAndVerificationTest.kt', 'Pending local Gradle run'],
                ['ViewModel telemetry, terminal & settings reset', 'TawfiqViewModelTest.kt', 'Pending local Gradle run'],
                ['Compose UI rendering & bottom navigation', 'TawfiqUiAndNavigationTest.kt', 'Pending local Android device/emulator'],
              ].map(([scenario, file, status]) => (
                <tr key={scenario} className="hover:bg-[#161E29]">
                  <td className="py-2.5 pr-4 text-slate-200">{scenario}</td>
                  <td className="py-2.5 pr-4 font-mono text-cyan-300">{file}</td>
                  <td className="py-2.5 font-mono text-amber-400">{status}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};
