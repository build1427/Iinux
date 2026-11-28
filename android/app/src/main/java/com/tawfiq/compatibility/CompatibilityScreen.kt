package com.tawfiq.compatibility

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tawfiq.dashboard.TawfiqUiState
import com.tawfiq.security.GateDecision
import com.tawfiq.ui.theme.TawfiqColors

@Composable
fun CompatibilityScreen(
    state: TawfiqUiState,
    onOpenUrl: (String) -> Unit,
    onPickImageForSha256: () -> Unit,
    onUpdateNativeInputs: (checklist: Boolean?, explicit: Boolean?, expectedSha: String?) -> Unit,
    onEvaluateNativeGate: () -> Unit,
    onOpenNativeResearch: () -> Unit = {}
) {
    val profile = state.deviceProfile
    val assessment = state.compatibility

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Device Compatibility Engine", style = MaterialTheme.typography.headlineSmall)

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Hardware Identity", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${profile?.manufacturer ?: "-"} ${profile?.model ?: "-"} (codename: ${profile?.codename ?: "unknown"})",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = "SoC: ${profile?.socInfo ?: "-"} · ABI: ${profile?.cpuAbi ?: "-"} · Bootloader: ${profile?.bootloaderStatus?.name ?: "-"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        assessment?.let { full ->
            ReportCard("Mode A · Rootless Kali Linux", full.rootlessKali, onOpenUrl)
            ReportCard("Mode B · Rooted Kali / NetHunter", full.rootedNetHunter, onOpenUrl)
            ReportCard("Mode C · Native Linux OS Replacement", full.nativeLinuxOs, onOpenUrl)
            OutlinedButton(
                onClick = onOpenNativeResearch,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Inspect Full Kernel, DTB, Drivers & Recovery Dossier")
            }
        }

        // Mode C Destructive Action Gate & Backup Checklist
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Native OS Porting Safety Gate", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "TAWFIQ never modifies partitions automatically. Verify exact codename match, SHA-256 checksum, and backup readiness before manual fastboot/recovery procedures.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = state.nativePortExpectedSha256,
                    onValueChange = { onUpdateNativeInputs(null, null, it) },
                    label = { Text("Expected Official SHA-256 (64 hex chars)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onPickImageForSha256) {
                        Text("Verify Image File (SAF)")
                    }
                    state.importedFile?.let { file ->
                        Text(
                            text = "File SHA: ${file.sha256Hex.take(12)}...",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = state.nativePortChecklistConfirmed,
                        onCheckedChange = { onUpdateNativeInputs(it, null, null) }
                    )
                    Text(
                        text = "I have backed up userdata, persist/EFS, and stock factory firmware.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = state.nativePortExplicitConfirmed,
                        onCheckedChange = { onUpdateNativeInputs(null, it, null) }
                    )
                    Text(
                        text = "I understand OS replacement carries data loss and brick risk.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(onClick = onEvaluateNativeGate, modifier = Modifier.fillMaxWidth()) {
                    Text("Validate Safety Gate")
                }

                when (val decision = state.nativePortGateDecision) {
                    is GateDecision.Allowed -> Text(
                        text = "Safety Gate Passed: All provenance, SHA-256, and backup prerequisites verified for manual flashing guide.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TawfiqColors.StatusSupported
                    )
                    is GateDecision.Blocked -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Operation Blocked:",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        decision.reasons.forEach { reason ->
                            Text("• $reason", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    null -> Unit
                }
            }
        }
    }
}

@Composable
private fun ReportCard(
    title: String,
    report: ModeCompatibilityReport,
    onOpenUrl: (String) -> Unit
) {
    val tierColor = when (report.tier) {
        CompatibilityTier.FULLY_SUPPORTED -> TawfiqColors.StatusSupported
        CompatibilityTier.PARTIALLY_SUPPORTED -> TawfiqColors.StatusWarning
        CompatibilityTier.EXPERIMENTAL -> TawfiqColors.StatusExperimental
        CompatibilityTier.UNSUPPORTED -> TawfiqColors.StatusError
        CompatibilityTier.INSUFFICIENT_INFORMATION -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(report.tier.label, style = MaterialTheme.typography.labelMedium, color = tierColor)
            Text(report.summary, style = MaterialTheme.typography.bodySmall)

            Text("Evidence", style = MaterialTheme.typography.titleMedium)
            report.evidence.forEach { item ->
                Text("• $item", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Text("Limitations", style = MaterialTheme.typography.titleMedium)
            report.limitations.forEach { item ->
                Text("• $item", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            report.recommendedAlternative?.let { alt ->
                Text("Recommended Path: $alt", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }

            report.matchedDeviceEntry?.let { entry ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onOpenUrl(entry.officialDownloadUrl) }) {
                        Text("Official Images")
                    }
                    OutlinedButton(onClick = { onOpenUrl(entry.kernelRepoUrl) }) {
                        Text("Kernel Sources")
                    }
                }
            }
        }
    }
}
