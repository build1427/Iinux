package com.tawfiq.linux

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tawfiq.core.OfficialSources
import com.tawfiq.dashboard.TawfiqUiState
import com.tawfiq.terminal.TermuxSourceClassification
import com.tawfiq.ui.theme.TawfiqColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LinuxManagerScreen(
    state: TawfiqUiState,
    onSelectDistro: (DistroType) -> Unit,
    onSelectRootfsProfile: (NetHunterRootfsProfile) -> Unit,
    onPrepareInstall: () -> Unit,
    onDispatchInstallerToTermux: () -> Unit,
    onLaunchKaliShellInTermux: (Boolean) -> Unit,
    onVerifyTermuxOutput: (String) -> Unit,
    onStartSession: () -> Unit,
    onStopSession: () -> Unit,
    onMarkInterrupted: () -> Unit,
    onLaunchTermux: () -> Unit,
    onCopyCommand: (String, String) -> Unit,
    onOpenDocs: (String) -> Unit,
    onClearLogs: () -> Unit,
    onOpenNativeResearch: () -> Unit = {},
    onSwitchToRootlessMode: () -> Unit = {}
) {
    val profile = state.deviceProfile
    val env = state.activeEnvironment
    val discovery = profile?.termuxDiscovery
    val isModeC = state.selectedMode == OperatingMode.NATIVE_LINUX_PORT
    var verificationOutput by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Linux Environment Manager", style = MaterialTheme.typography.headlineSmall)

        if (isModeC) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, TawfiqColors.StatusWarning),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Mode C Active: Native OS Replacement Is Research-Only",
                        style = MaterialTheme.typography.titleMedium,
                        color = TawfiqColors.StatusWarning
                    )
                    Text(
                        text = "Termux PRoot environments belong to Mode A (Rootless). Native Linux Android-replacement images cannot be installed via Termux.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(onClick = onOpenNativeResearch) {
                            Text("Open Mode C Research")
                        }
                        OutlinedButton(onClick = onSwitchToRootlessMode) {
                            Text("Switch to Mode A (Rootless)")
                        }
                    }
                }
            }
        }

        if (state.settings.preferExternalStorageNotice) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Storage Placement Advisory", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Install Kali PRoot rootfs inside Termux's internal private directory; removable SD storage mounted with `noexec` cannot execute ELF binaries.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Modular Distro Extension Switcher (Kali / Ubuntu / Debian)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            DistroType.entries.forEachIndexed { index, distro ->
                SegmentedButton(
                    selected = state.selectedDistro == distro,
                    onClick = { onSelectDistro(distro) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = DistroType.entries.size
                    )
                ) {
                    val short = when (distro) {
                        DistroType.KALI_LINUX -> "Kali"
                        DistroType.UBUNTU -> "Ubuntu"
                        DistroType.DEBIAN -> "Debian"
                    }
                    Text(short, maxLines = 1)
                }
            }
        }

        // Termux Discovery Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Termux Discovery (PackageManager)", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (discovery?.isTermuxInstalled == true) {
                        "com.termux v${discovery.versionName ?: "?"} · Source: ${discovery.sourceClassification.name}"
                    } else {
                        "Termux (com.termux) not installed"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = when (discovery?.sourceClassification) {
                        TermuxSourceClassification.GOOGLE_PLAY_DEPRECATED -> MaterialTheme.colorScheme.error
                        TermuxSourceClassification.FDROID_OR_GITHUB_RECOMMENDED -> TawfiqColors.StatusSupported
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    text = "RunCommandService: ${if (discovery?.isRunCommandServiceResolved == true) "Resolved" else "Unavailable"} · Permission: ${if (discovery?.isRunCommandPermissionGranted == true) "Granted" else "Not Granted"} · KeX: ${if (discovery?.isNetHunterKexInstalled == true) "Installed" else "Missing"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                discovery?.advisoryMessage?.takeIf { it.isNotBlank() }?.let { advisory ->
                    Text(
                        text = advisory,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (discovery.sourceClassification == TermuxSourceClassification.GOOGLE_PLAY_DEPRECATED) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        // NetHunter Rootfs Profile Selector (Nano / Minimal / Full)
        if (state.selectedDistro == DistroType.KALI_LINUX && state.selectedMode == OperatingMode.ROOTLESS_KALI) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("NetHunter Rootless Image Tier", style = MaterialTheme.typography.titleMedium)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        NetHunterRootfsProfile.entries.forEachIndexed { index, tier ->
                            SegmentedButton(
                                selected = state.selectedRootfsProfile == tier,
                                onClick = { onSelectRootfsProfile(tier) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = NetHunterRootfsProfile.entries.size
                                )
                            ) {
                                Text(tier.name, maxLines = 1)
                            }
                        }
                    }
                    Text(
                        text = "${state.selectedRootfsProfile.displayName} · Requires ~${state.selectedRootfsProfile.requiredFreeStorageMb} MB free · ${state.selectedRootfsProfile.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Prerequisite Verification & Controls
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(state.selectedDistro.displayName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Mode: ${state.selectedMode.title} · Phase: ${env?.phaseName ?: "NOT_INSTALLED"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Network: ${if (profile?.isInternetConnected == true) "Online" else "Offline"} · Free Storage: ${profile?.freeStorageMb ?: 0} MB · Verified Footprint: ${env?.estimatedStorageMb ?: 0} MB",
                    style = MaterialTheme.typography.labelMedium
                )
                env?.lastErrorMessage?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = onPrepareInstall, enabled = !isModeC) {
                        Text("Check Prerequisites")
                    }
                    OutlinedButton(onClick = onDispatchInstallerToTermux, enabled = !isModeC) {
                        Text("Dispatch Setup to Termux")
                    }
                    OutlinedButton(onClick = onLaunchTermux) {
                        Text(if (profile?.isTermuxInstalled == true) "Open Termux" else "Get Termux")
                    }
                    OutlinedButton(onClick = { onLaunchKaliShellInTermux(false) }, enabled = !isModeC) {
                        Text("Run `nethunter`")
                    }
                    OutlinedButton(onClick = onStartSession, enabled = !isModeC) { Text("Start") }
                    OutlinedButton(onClick = onStopSession, enabled = !isModeC) { Text("Stop") }
                    OutlinedButton(onClick = onMarkInterrupted, enabled = !isModeC) { Text("Interrupted") }
                }
            }
        }

        // Real Verification Parser Card (Never Simulates Installation)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Verify Real Installation (No Simulation)", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Run the command below inside Termux and paste the actual terminal output here. TAWFIQ only marks an environment installed after verifying /etc/os-release output.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = KaliVerificationParser.VERIFY_COMMAND,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedButton(onClick = { onCopyCommand("Verify Kali Command", KaliVerificationParser.VERIFY_COMMAND) }) {
                    Text("Copy Verification Command")
                }
                OutlinedTextField(
                    value = verificationOutput,
                    onValueChange = { verificationOutput = it },
                    label = { Text("Paste Termux verification output") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6
                )
                Button(
                    onClick = { onVerifyTermuxOutput(verificationOutput) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Verify Output & Update Environment Status")
                }
            }
        }

        if (env?.phaseName == InstallPhase.FAILED.name || env?.phaseName == InstallPhase.INTERRUPTED.name) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Recovery Guidance", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                    Text(
                        text = "1. Confirm Termux is from F-Droid/GitHub (not Google Play Store).\n2. Ensure sufficient free internal storage for your selected rootfs tier.\n3. Remove partial archives in Termux (`rm -rf ~/kali-* ~/install-nethunter-termux`) before retrying.\n4. On Android 12+, disable Phantom Process Killer if terminated with Signal 9.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Guided Official Steps with Copyable Commands
        state.guidedSteps.forEach { step ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${step.stepNumber}. ${step.title}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = step.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    step.shellCommand?.let { cmd ->
                        Text(
                            text = cmd,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedButton(onClick = { onCopyCommand(step.title, cmd) }) {
                            Text("Copy Command")
                        }
                    }
                }
            }
        }

        // Mode Limitations & Official Docs
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Official Sources & Limitations", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (state.selectedMode == OperatingMode.ROOTED_KALI) {
                        "Rooted mode supports NetHunter Lite (Magisk + chroot) on generic rooted devices, while raw Wi-Fi monitor mode and USB HID require a verified device-specific NetHunter kernel or external OTG Wi-Fi hardware."
                    } else {
                        "Rootless mode operates inside Termux PRoot userspace. Internal Wi-Fi packet injection is unavailable without a patched kernel, and Android 12+ Phantom Process Killer may terminate heavy desktop sessions unless adjusted via ADB."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = { onOpenDocs(OfficialSources.KALI_NETHUNTER_ROOTLESS_DOCS) }) {
                    Text("Open Official Kali Docs")
                }
            }
        }

        // Persistent Installation Logs
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Environment Logs", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = onClearLogs) { Text("Clear") }
                }
                if (state.logs.isEmpty()) {
                    Text("No environment events recorded yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    state.logs.take(15).forEach { log ->
                        Text(
                            text = "[${log.level}] ${log.message}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
