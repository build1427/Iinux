package com.tawfiq.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tawfiq.compatibility.CompatibilityTier
import com.tawfiq.device.RootStatus
import com.tawfiq.linux.OperatingMode
import com.tawfiq.ui.theme.TawfiqColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: TawfiqUiState,
    onSelectMode: (OperatingMode) -> Unit,
    onLaunchKali: () -> Unit,
    onOpenInstall: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenDesktop: () -> Unit,
    onOpenCompatibility: () -> Unit,
    onOpenMonitor: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenRooted: () -> Unit,
    onOpenNativeResearch: () -> Unit,
    onRefreshTelemetry: () -> Unit
) {
    val profile = state.deviceProfile
    val activeEnv = state.activeEnvironment
    val activeReport = when (state.selectedMode) {
        OperatingMode.ROOTLESS_KALI -> state.compatibility?.rootlessKali
        OperatingMode.ROOTED_KALI -> state.compatibility?.rootedNetHunter
        OperatingMode.NATIVE_LINUX_PORT -> state.compatibility?.nativeLinuxOs
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "TAWFIQ",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Kali Linux Userspace & Hardware Compatibility Console",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = onRefreshTelemetry) {
                Text("Refresh")
            }
        }

        // Operating Mode Selector
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Operating Mode",
                    style = MaterialTheme.typography.titleMedium
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    OperatingMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = state.selectedMode == mode,
                            onClick = { onSelectMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = OperatingMode.entries.size
                            )
                        ) {
                            Text(mode.shortLabel, maxLines = 1)
                        }
                    }
                }
                Text(
                    text = state.selectedMode.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Core Telemetry & Status Summary
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Host & Environment Status", style = MaterialTheme.typography.titleMedium)

                StatusLine(
                    label = "Linux Environment",
                    value = "${activeEnv?.distroName ?: "KALI_LINUX"} · ${activeEnv?.phaseName ?: "NOT_INSTALLED"}"
                )
                StatusLine(
                    label = "Root Status (Read-Only)",
                    value = when (profile?.rootStatus) {
                        RootStatus.NOT_ROOTED -> "Not Rooted (Rootless Ready)"
                        RootStatus.MAGISK_DETECTED -> "Magisk Detected"
                        RootStatus.KERNELSU_DETECTED -> "KernelSU Detected"
                        RootStatus.ROOT_BINARIES_DETECTED -> "su Binary Present"
                        else -> "Inspecting..."
                    }
                )
                StatusLine(
                    label = "Compatibility",
                    value = activeReport?.tier?.label ?: "Evaluating...",
                    valueColor = when (activeReport?.tier) {
                        CompatibilityTier.FULLY_SUPPORTED -> TawfiqColors.StatusSupported
                        CompatibilityTier.PARTIALLY_SUPPORTED -> TawfiqColors.StatusWarning
                        CompatibilityTier.EXPERIMENTAL -> TawfiqColors.StatusExperimental
                        CompatibilityTier.UNSUPPORTED -> TawfiqColors.StatusError
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )

                val freeStorage = profile?.freeStorageMb ?: 0L
                val totalStorage = (profile?.totalStorageMb ?: 1L).coerceAtLeast(1L)
                val storageUsedRatio = ((totalStorage - freeStorage).toFloat() / totalStorage.toFloat()).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusLine(
                        label = "Internal Storage",
                        value = "$freeStorage MB free / $totalStorage MB total"
                    )
                    LinearProgressIndicator(
                        progress = { storageUsedRatio },
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                }

                val availRam = profile?.availableRamMb ?: 0L
                val totalRam = (profile?.totalRamMb ?: 1L).coerceAtLeast(1L)
                val ramUsedRatio = ((totalRam - availRam).toFloat() / totalRam.toFloat()).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusLine(
                        label = "Host RAM",
                        value = "$availRam MB available / $totalRam MB total"
                    )
                    LinearProgressIndicator(
                        progress = { ramUsedRatio },
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                }

                val installProgress = (activeEnv?.progressPercent ?: 0) / 100f
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusLine(
                        label = "Setup Progress",
                        value = "${activeEnv?.progressPercent ?: 0}%"
                    )
                    LinearProgressIndicator(
                        progress = { installProgress },
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                }
            }
        }

        // 7+ Quick Actions
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Quick Actions", style = MaterialTheme.typography.titleMedium)

                Button(
                    onClick = onLaunchKali,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("1. Launch Kali", fontWeight = FontWeight.SemiBold)
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onOpenInstall) { Text("2. Install Kali") }
                    OutlinedButton(onClick = onOpenTerminal) { Text("3. Open Terminal") }
                    OutlinedButton(onClick = onOpenDesktop) { Text("4. Open Linux Desktop") }
                    OutlinedButton(onClick = onOpenCompatibility) { Text("5. Device Compatibility") }
                    OutlinedButton(onClick = onOpenMonitor) { Text("6. System Monitor") }
                    OutlinedButton(onClick = onOpenSettings) { Text("7. Settings") }
                    OutlinedButton(onClick = onOpenRooted) { Text("Rooted & NetHunter") }
                    OutlinedButton(onClick = onOpenNativeResearch) { Text("Native OS Research") }
                    OutlinedButton(onClick = onOpenFiles) { Text("File Manager (SAF)") }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun StatusLine(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor
        )
    }
}
