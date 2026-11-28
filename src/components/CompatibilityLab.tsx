import React, { useState } from 'react';
import { ShieldAlert, ShieldCheck, Upload } from 'lucide-react';
import {
  DeviceProfile,
  FullCompatibilityAssessment,
  KNOWN_DEVICES_CATALOG,
  validateImageIsNotGenericRootfs,
} from '../domain/compatibilityEngine';

interface Props {
  profile: DeviceProfile;
  assessment: FullCompatibilityAssessment;
}

export const CompatibilityLab: React.FC<Props> = ({ profile, assessment }) => {
  const [expectedSha, setExpectedSha] = useState('');
  const [actualSha, setActualSha] = useState<string | null>(null);
  const [pickedFileName, setPickedFileName] = useState<string | null>(null);
  const [hashError, setHashError] = useState<string | null>(null);
  const [backupChecked, setBackupChecked] = useState(false);
  const [explicitConfirmed, setExplicitConfirmed] = useState(false);
  const [essentialLimitationsAccepted, setEssentialLimitationsAccepted] = useState(false);
  const [gateEvaluated, setGateEvaluated] = useState(false);
  const [matrixFilter, setMatrixFilter] = useState<'ALL' | 'ESSENTIAL'>('ALL');

  const handleFileHash = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setPickedFileName(file.name);
    setHashError(null);
    // WebCrypto digest() requires buffering into RAM; direct multi-GB images to Android's streaming SAF verifier
    if (file.size > 256 * 1024 * 1024) {
      setActualSha(null);
      setHashError(
        `File '${file.name}' (${Math.round(file.size / (1024 * 1024))} MB) exceeds 256 MB browser WebCrypto cap. Use TAWFIQ's native Android SAF streaming verifier for multi-GB OS images.`
      );
      setGateEvaluated(false);
      return;
    }
    try {
      const buf = await file.arrayBuffer();
      const hashBuffer = await crypto.subtle.digest('SHA-256', buf);
      const hex = Array.from(new Uint8Array(hashBuffer))
        .map((b) => b.toString(16).padStart(2, '0'))
        .join('');
      setActualSha(hex);
    } catch {
      setActualSha(null);
      setHashError('Failed to hash selected file via browser WebCrypto.');
    }
    setGateEvaluated(false);
  };

  const evaluateGate = () => {
    const reasons: string[] = [];
    const matched = assessment.nativeLinuxOs.matchedEntry;
    if (!profile.codename || profile.codename === 'unknown') {
      reasons.push('Exact device codename could not be verified.');
    }
    if (!matched || !matched.nativeLinuxOsName) {
      reasons.push('No verified native Linux OS port exists for this exact codename.');
    }
    if (!assessment.nativeResearch.essentialGate.allEssentialVerified && !essentialLimitationsAccepted) {
      reasons.push(
        `Essential smartphone capabilities have ${assessment.nativeResearch.essentialGate.documentedGaps.length} unverified/partial gaps; user must explicitly accept documented limitations before replacing Android.`
      );
    }
    const cleanExpected = expectedSha.trim().toLowerCase();
    if (cleanExpected.length !== 64) {
      reasons.push('Valid 64-character SHA-256 checksum from official release metadata is required.');
    } else if (actualSha !== cleanExpected) {
      reasons.push('Selected image file SHA-256 does not match expected official checksum.');
    }
    if (pickedFileName) {
      const check = validateImageIsNotGenericRootfs(pickedFileName);
      if (!check.allowed) {
        reasons.push(check.message);
      }
    }
    if (!backupChecked) {
      reasons.push('User must confirm the full device backup checklist.');
    }
    if (!explicitConfirmed) {
      reasons.push('Explicit confirmation acknowledging data-loss and brick risk is required.');
    }
    return reasons;
  };

  const gateReasons = gateEvaluated ? evaluateGate() : [];

  const visibleSmartphoneFeatures =
    matrixFilter === 'ESSENTIAL'
      ? assessment.nativeResearch.smartphoneMatrix.filter((f) => f.isEssentialPriority)
      : assessment.nativeResearch.smartphoneMatrix;

  const statusTone = (status: string) => {
    if (status === 'FULLY_SUPPORTED_TESTED') return 'text-emerald-400';
    if (status === 'PARTIALLY_SUPPORTED') return 'text-amber-400';
    if (status === 'EXPERIMENTAL') return 'text-sky-400';
    if (status === 'UNSUPPORTED') return 'text-rose-400';
    return 'text-slate-400';
  };

  return (
    <div className="space-y-8">
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        {[
          { title: 'Mode A · Rootless Kali Linux', report: assessment.rootlessKali },
          { title: 'Mode B · Rooted Kali / NetHunter', report: assessment.rootedNetHunter },
          { title: 'Mode C · Native Linux OS Port', report: assessment.nativeLinuxOs },
        ].map(({ title, report }) => (
          <div
            key={title}
            className="rounded-xl border border-[#243040] bg-[#121820] p-6 flex flex-col justify-between gap-4"
          >
            <div className="space-y-3">
              <div className="text-sm font-semibold text-slate-200">{title}</div>
              <div
                className={`font-mono text-xs font-semibold ${
                  report.tier === 'FULLY_SUPPORTED'
                    ? 'text-emerald-400'
                    : report.tier === 'PARTIALLY_SUPPORTED'
                      ? 'text-amber-400'
                      : report.tier === 'EXPERIMENTAL'
                        ? 'text-sky-400'
                        : 'text-rose-400'
                }`}
              >
                {report.tierLabel}
              </div>
              <p className="text-sm leading-relaxed text-slate-300">{report.summary}</p>

              <div className="pt-2 space-y-1.5">
                <div className="text-xs font-semibold text-slate-200">Evidence</div>
                <ul className="space-y-1 text-xs text-slate-400 list-disc pl-4">
                  {report.evidence.map((ev) => (
                    <li key={ev}>{ev}</li>
                  ))}
                </ul>
              </div>

              <div className="pt-2 space-y-1.5">
                <div className="text-xs font-semibold text-slate-200">Limitations</div>
                <ul className="space-y-1 text-xs text-slate-400 list-disc pl-4">
                  {report.limitations.map((lim) => (
                    <li key={lim}>{lim}</li>
                  ))}
                </ul>
              </div>
            </div>

            {report.recommendedAlternative && (
              <div className="border-t border-[#243040] pt-3 text-xs text-cyan-300">
                Recommended path: {report.recommendedAlternative}
              </div>
            )}
          </div>
        ))}
      </div>

      {/* Mode C Safety Gate + Verified Port Catalog */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="rounded-xl border border-[#243040] bg-[#121820] p-6 space-y-4">
          <h3 className="font-display text-lg font-semibold text-white">
            Native OS Porting Safety Gate (`DestructiveActionGate.kt`)
          </h3>
          <p className="text-sm text-slate-400">
            Test TAWFIQ&apos;s mandatory safety gate for Mode C using WebCrypto SHA-256 verification. Unknown codenames, missing checksums, or unconfirmed backups are blocked.
          </p>

          <div className="space-y-3">
            <div>
              <label className="block text-xs font-medium text-slate-300 mb-1.5">
                Expected Official SHA-256 Checksum (64 hex characters)
              </label>
              <input
                type="text"
                value={expectedSha}
                onChange={(e) => {
                  setExpectedSha(e.target.value);
                  setGateEvaluated(false);
                }}
                placeholder="Paste 64-char SHA-256 from official release manifest"
                className="w-full rounded-lg border border-[#243040] bg-[#0B0F14] px-3 py-2 font-mono text-xs text-slate-100 focus:border-cyan-500 focus:outline-none"
              />
            </div>

            <div className="flex flex-wrap items-center gap-3">
              <label className="inline-flex cursor-pointer items-center gap-2 rounded-lg border border-[#243040] bg-[#0B0F14] px-3.5 py-2 text-xs font-medium text-slate-200 hover:border-cyan-500/50 transition-colors">
                <Upload className="h-3.5 w-3.5" />
                Select Local Image to Hash (SHA-256)
                <input type="file" onChange={handleFileHash} className="hidden" />
              </label>
              {actualSha && (
                <span className="font-mono text-xs text-cyan-300">
                  {pickedFileName}: {actualSha.slice(0, 16)}...
                </span>
              )}
              {hashError && (
                <span className="text-xs text-amber-400">{hashError}</span>
              )}
            </div>

            <label className="flex items-start gap-2.5 text-xs text-slate-300 cursor-pointer">
              <input
                type="checkbox"
                checked={backupChecked}
                onChange={(e) => {
                  setBackupChecked(e.target.checked);
                  setGateEvaluated(false);
                }}
                className="mt-0.5 rounded border-[#243040] bg-[#0B0F14]"
              />
              <span>I have completed a full backup of userdata, persist/EFS, and stock factory firmware.</span>
            </label>

            <label className="flex items-start gap-2.5 text-xs text-slate-300 cursor-pointer">
              <input
                type="checkbox"
                checked={explicitConfirmed}
                onChange={(e) => {
                  setExplicitConfirmed(e.target.checked);
                  setGateEvaluated(false);
                }}
                className="mt-0.5 rounded border-[#243040] bg-[#0B0F14]"
              />
              <span>I explicitly acknowledge the risk of data loss and device failure on OS replacement.</span>
            </label>

            {!assessment.nativeResearch.essentialGate.allEssentialVerified && (
              <label className="flex items-start gap-2.5 text-xs text-amber-300 cursor-pointer">
                <input
                  type="checkbox"
                  checked={essentialLimitationsAccepted}
                  onChange={(e) => {
                    setEssentialLimitationsAccepted(e.target.checked);
                    setGateEvaluated(false);
                  }}
                  className="mt-0.5 rounded border-[#243040] bg-[#0B0F14]"
                />
                <span>
                  I explicitly accept documented essential smartphone limitations ({assessment.nativeResearch.essentialGate.documentedGaps.length} unverified/partial items such as VoLTE, camera ISP, or standby drain).
                </span>
              </label>
            )}

            <button
              type="button"
              onClick={() => setGateEvaluated(true)}
              className="rounded-lg bg-cyan-500 px-4 py-2 text-xs font-semibold text-slate-950 hover:bg-cyan-400 transition-colors"
            >
              Evaluate Safety Gate
            </button>

            {gateEvaluated && (
              <div className="rounded-lg border border-[#243040] bg-[#0B0F14] p-3.5 text-xs">
                {gateReasons.length === 0 ? (
                  <div className="flex items-center gap-2 text-emerald-400 font-medium">
                    <ShieldCheck className="h-4 w-4 shrink-0" />
                    Safety Gate Passed: All provenance, SHA-256, and backup prerequisites verified.
                  </div>
                ) : (
                  <div className="space-y-1.5 text-rose-400">
                    <div className="flex items-center gap-2 font-semibold">
                      <ShieldAlert className="h-4 w-4 shrink-0" />
                      Operation Blocked ({gateReasons.length} unmet requirements)
                    </div>
                    <ul className="list-disc pl-5 space-y-1">
                      {gateReasons.map((r) => (
                        <li key={r}>{r}</li>
                      ))}
                    </ul>
                  </div>
                )}
              </div>
            )}
          </div>
        </div>

        {/* Exact Codename Catalog */}
        <div className="rounded-xl border border-[#243040] bg-[#121820] p-6 space-y-4">
          <h3 className="font-display text-lg font-semibold text-white">
            Curated Exact-Codename Registry (`KnownDevicesCatalog`)
          </h3>
          <p className="text-sm text-slate-400">
            Model-family similarity is never treated as proof of compatibility. Only exact `Build.DEVICE` codename matches are evaluated.
          </p>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-[#243040] text-slate-400">
                  <th className="py-2 pr-3 font-medium">Codename</th>
                  <th className="py-2 pr-3 font-medium">Device</th>
                  <th className="py-2 pr-3 font-medium">NH Kernel</th>
                  <th className="py-2 font-medium">Native Port</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#1E293B]">
                {KNOWN_DEVICES_CATALOG.map((entry) => (
                  <tr key={entry.codename} className="hover:bg-[#161E29]">
                    <td className="py-2.5 pr-3 font-mono text-cyan-300">{entry.codename}</td>
                    <td className="py-2.5 pr-3 text-slate-200">{entry.manufacturer} {entry.marketingName}</td>
                    <td className="py-2.5 pr-3 font-mono text-slate-300">
                      {entry.netHunterKernelSupported ? 'Verified' : 'None'}
                    </td>
                    <td className="py-2.5 text-slate-300">{entry.nativeLinuxOsName ?? 'Unsupported'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      {/* Mode B: Read-Only Rooted Diagnostics & Wireless Hardware Separation */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="rounded-xl border border-[#243040] bg-[#121820] p-6 space-y-4">
          <h3 className="font-display text-lg font-semibold text-white">
            Mode B · Read-Only Root &amp; Kernel Separation (`RootedCompatibilityEvaluator.kt`)
          </h3>
          <div className="grid grid-cols-2 gap-3 rounded-lg border border-[#243040] bg-[#0B0F14] p-3.5 text-xs font-mono">
            <div>
              <span className="text-slate-400 block">Magisk Status</span>
              <span className="text-slate-200">
                {assessment.rootedDetails.magiskDetected
                  ? assessment.rootedDetails.magiskVersionName
                    ? `v${assessment.rootedDetails.magiskVersionName}`
                    : 'Marker Detected'
                  : 'Not Detected'}
              </span>
            </div>
            <div>
              <span className="text-slate-400 block">SELinux (Read-Only)</span>
              <span className="text-slate-200">{assessment.rootedDetails.selinuxState}</span>
            </div>
            <div>
              <span className="text-slate-400 block">NetHunter Lite</span>
              <span className={assessment.rootedDetails.netHunterLiteSupported ? 'text-emerald-400' : 'text-rose-400'}>
                {assessment.rootedDetails.netHunterLiteSupported ? 'Compatible' : 'Unavailable'}
              </span>
            </div>
            <div>
              <span className="text-slate-400 block">NH Kernel Signature</span>
              <span className={assessment.rootedDetails.kernelSignatureDetected ? 'text-emerald-400' : 'text-amber-400'}>
                {assessment.rootedDetails.kernelSignatureDetected ? 'Detected' : 'Stock / Non-NH'}
              </span>
            </div>
          </div>
          <p className="text-xs leading-relaxed text-slate-300">
            {assessment.rootedDetails.magiskCompatibilityNote}
          </p>
          <p className="text-xs leading-relaxed text-slate-300">
            {assessment.rootedDetails.deviceKernelSummary}
          </p>
          <div className="rounded-lg border border-amber-500/40 bg-[#0B0F14] p-3.5 space-y-1.5 text-xs">
            <div className="font-semibold text-amber-400">Mandatory Rooted Safety Warnings</div>
            <ul className="list-disc pl-4 space-y-1 text-slate-300">
              {assessment.rootedDetails.explicitSafetyWarnings.map((warning) => (
                <li key={warning}>{warning}</li>
              ))}
            </ul>
          </div>
        </div>

        <div className="rounded-xl border border-[#243040] bg-[#121820] p-6 space-y-4">
          <h3 className="font-display text-lg font-semibold text-white">
            External Wireless Adapter Compatibility (USB OTG)
          </h3>
          <p className="text-sm text-slate-400">
            Internal smartphone Wi-Fi radios rarely support packet injection without dedicated Broadcom/Qualcomm kernel patches. Verified external OTG adapters require corresponding kernel drivers:
          </p>
          <div className="space-y-3">
            {assessment.rootedDetails.wirelessGuidance.map((adapter) => (
              <div
                key={adapter.driverModule}
                className="rounded-lg border border-[#243040] bg-[#0B0F14] p-3.5 space-y-1 text-xs"
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-semibold text-white">{adapter.chipsetFamily}</span>
                  <span className="font-mono text-cyan-300">{adapter.driverModule}</span>
                </div>
                <div className="text-slate-300">{adapter.capabilities}</div>
                <div className="text-slate-400">{adapter.kernelNote}</div>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Mode C: Native Linux OS Replacement Research Dossier */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="rounded-xl border border-[#243040] bg-[#121820] p-6 space-y-4">
          <h3 className="font-display text-lg font-semibold text-white">
            Mode C · Native OS Replacement Research (`NativeLinuxResearchEngine.kt`)
          </h3>
          <div className="grid grid-cols-2 gap-3 rounded-lg border border-[#243040] bg-[#0B0F14] p-3.5 text-xs font-mono">
            <div>
              <span className="text-slate-400 block">Exact Codename</span>
              <span className="text-cyan-300">{assessment.nativeResearch.exactCodename}</span>
            </div>
            <div>
              <span className="text-slate-400 block">Verified Native Port</span>
              <span className={assessment.nativeResearch.isVerifiedNativePort ? 'text-emerald-400' : 'text-rose-400'}>
                {assessment.nativeResearch.portName ?? 'None Documented'}
              </span>
            </div>
            <div>
              <span className="text-slate-400 block">Kernel Status</span>
              <span className="text-slate-200">{assessment.nativeResearch.kernelStatus}</span>
            </div>
            <div>
              <span className="text-slate-400 block">Kali Native Bootable</span>
              <span className="text-rose-400">
                {assessment.nativeResearch.kaliBootableClaimAllowed ? 'Verified' : 'FALSE (Unverified)'}
              </span>
            </div>
          </div>

          <div className="space-y-2 text-xs">
            <div className="font-semibold text-slate-200">Kernel &amp; Bootloader Analysis</div>
            <p className="text-slate-300 leading-relaxed">{assessment.nativeResearch.kernelSummary}</p>
            <p className="text-slate-400 leading-relaxed">{assessment.nativeResearch.bootloaderAnalysis}</p>
          </div>

          <div className="rounded-lg border border-[#243040] bg-[#0B0F14] p-3.5 space-y-2 text-xs">
            <div className="font-semibold text-white">Device Trees (.dtb), Partitions &amp; Vendor Blobs</div>
            <div>
              <span className="text-cyan-300 font-mono">DTB: </span>
              <span className="text-slate-300">{assessment.nativeResearch.deviceTreeAndVendor.dtbRequirement}</span>
            </div>
            <div>
              <span className="text-cyan-300 font-mono">Chain: </span>
              <span className="text-slate-300">{assessment.nativeResearch.deviceTreeAndVendor.bootloaderChain}</span>
            </div>
            <div>
              <span className="text-cyan-300 font-mono">Partitions: </span>
              <span className="text-slate-300">{assessment.nativeResearch.deviceTreeAndVendor.partitionLayoutNote}</span>
            </div>
            <div>
              <span className="text-cyan-300 font-mono">Vendor Blobs: </span>
              <span className="text-slate-300">{assessment.nativeResearch.deviceTreeAndVendor.vendorBlobsNote}</span>
            </div>
          </div>
        </div>

        <div className="rounded-xl border border-[#243040] bg-[#121820] p-6 space-y-4">
          <h3 className="font-display text-lg font-semibold text-white">
            Subsystem Hardware Matrix &amp; Recovery Plan
          </h3>
          <div className="space-y-2.5">
            {assessment.nativeResearch.hardwareMatrix.map((sub) => (
              <div
                key={sub.subsystem}
                className="rounded-lg border border-[#243040] bg-[#0B0F14] p-3 space-y-1 text-xs"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="font-semibold text-white">{sub.subsystem}</span>
                  <span
                    className={`font-mono ${
                      sub.status === 'WORKING'
                        ? 'text-emerald-400'
                        : sub.status === 'PARTIAL'
                          ? 'text-amber-400'
                          : 'text-rose-400'
                    }`}
                  >
                    {sub.status}
                  </span>
                </div>
                <p className="text-slate-400">{sub.driverNotes}</p>
              </div>
            ))}
          </div>

          <div className="rounded-lg border border-amber-500/40 bg-[#0B0F14] p-3.5 space-y-2 text-xs">
            <div className="font-semibold text-amber-400">Mandatory Backup &amp; Recovery Strategy</div>
            <div className="font-mono text-cyan-300">
              Partitions: {assessment.nativeResearch.recoveryPlan.mandatoryBackupPartitions.join(', ')}
            </div>
            <div className="text-slate-300">
              Stock Restore: {assessment.nativeResearch.recoveryPlan.stockFactoryRestoreSource}
            </div>
            <ul className="list-disc pl-4 space-y-1 text-slate-400">
              {assessment.nativeResearch.recoveryPlan.recoverySteps.map((step) => (
                <li key={step}>{step}</li>
              ))}
            </ul>
            <p className="text-amber-300">{assessment.nativeResearch.recoveryPlan.emergencyUnbrickNote}</p>
          </div>
        </div>
      </div>

      {/* 14-Feature Full Smartphone Functionality Matrix & Linux Driver Investigation */}
      <div className="rounded-xl border border-[#243040] bg-[#121820] p-6 space-y-5">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="space-y-1">
            <h3 className="font-display text-lg font-semibold text-white">
              Device-Specific 14-Feature Smartphone Compatibility Matrix ({assessment.nativeResearch.exactCodename})
            </h3>
            <p className="text-xs text-amber-300">
              {assessment.nativeResearch.linuxStackInvestigation.androidDriverWarning}
            </p>
          </div>
          <div className="inline-flex rounded-lg border border-[#243040] bg-[#0B0F14] p-1 text-xs">
            <button
              type="button"
              onClick={() => setMatrixFilter('ALL')}
              className={`rounded-md px-3 py-1.5 font-medium ${
                matrixFilter === 'ALL' ? 'bg-cyan-500/20 text-cyan-300' : 'text-slate-400'
              }`}
            >
              All 14 Features
            </button>
            <button
              type="button"
              onClick={() => setMatrixFilter('ESSENTIAL')}
              className={`rounded-md px-3 py-1.5 font-medium ${
                matrixFilter === 'ESSENTIAL' ? 'bg-cyan-500/20 text-cyan-300' : 'text-slate-400'
              }`}
            >
              Essential Phone Priority ({assessment.nativeResearch.essentialGate.essentialTotalCount})
            </button>
          </div>
        </div>

        <div className="rounded-lg border border-[#243040] bg-[#0B0F14] p-4 flex flex-wrap items-center justify-between gap-3 text-xs">
          <span className="text-slate-200 font-medium">
            {assessment.nativeResearch.essentialGate.policyStatement}
          </span>
          <span className="font-mono text-cyan-300 tabular-nums">
            Essential Fully Tested: {assessment.nativeResearch.essentialGate.essentialVerifiedCount} / {assessment.nativeResearch.essentialGate.essentialTotalCount}
          </span>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead>
              <tr className="border-b border-[#243040] text-slate-400">
                <th className="py-2.5 pr-4 font-medium">Smartphone Feature</th>
                <th className="py-2.5 pr-4 font-medium">Status</th>
                <th className="py-2.5 pr-4 font-medium">Linux Stack</th>
                <th className="py-2.5 font-medium">Drivers, Firmware &amp; Android HAL Note</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#1E293B]">
              {visibleSmartphoneFeatures.map((item) => (
                <tr key={item.id} className="hover:bg-[#161E29] align-top">
                  <td className="py-3 pr-4">
                    <div className="font-semibold text-white">{item.feature}</div>
                    {item.isEssentialPriority && (
                      <div className="mt-0.5 font-mono text-[10px] text-cyan-400">
                        Essential Priority
                      </div>
                    )}
                  </td>
                  <td className={`py-3 pr-4 font-mono font-medium whitespace-nowrap ${statusTone(item.status)}`}>
                    {item.statusLabel}
                  </td>
                  <td className="py-3 pr-4 font-mono text-slate-300">{item.linuxStack}</td>
                  <td className="py-3 text-slate-400 space-y-1">
                    <div className="text-slate-300">{item.driverAndFirmware}</div>
                    <div className="text-[11px] text-slate-500">{item.androidIncompatibilityNote}</div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {/* Linux Modem, Camera ISP, Audio, GPU & Power Investigation */}
        <div className="grid grid-cols-1 gap-3 md:grid-cols-2 lg:grid-cols-3 pt-2">
          {(
            [
              ['Linux Modem Stack (ModemManager / QRTR)', assessment.nativeResearch.linuxStackInvestigation.modemStack],
              ['Camera & ISP Pipeline (libcamera / camss)', assessment.nativeResearch.linuxStackInvestigation.cameraIspStack],
              ['Audio Hardware (PipeWire / ALSA UCM2)', assessment.nativeResearch.linuxStackInvestigation.audioStack],
              ['GPU Acceleration & Display (Freedreno)', assessment.nativeResearch.linuxStackInvestigation.gpuDisplayStack],
              ['Power, Charging & Thermal Zones', assessment.nativeResearch.linuxStackInvestigation.powerThermalStack],
              ['GNSS, LUKS2 Encryption & Biometrics', assessment.nativeResearch.linuxStackInvestigation.gnssAndEncryptionStack],
            ] as const
          ).map(([heading, detail]) => (
            <div key={heading} className="rounded-lg border border-[#243040] bg-[#0B0F14] p-3.5 space-y-1 text-xs">
              <div className="font-semibold text-white">{heading}</div>
              <p className="text-slate-400 leading-relaxed">{detail}</p>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};
