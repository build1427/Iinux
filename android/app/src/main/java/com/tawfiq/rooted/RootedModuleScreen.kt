package com.tawfiq.rooted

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tawfiq.compatibility.CompatibilityTier
import com.tawfiq.core.OfficialSources
import com.tawfiq.dashboard.TawfiqUiState
import com.tawfiq.ui.theme.TawfiqColors

@Composable
fun RootedModuleScreen(
    state: TawfiqUiState,
    onRefresh: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val report = state.rootedReport
    val profile = state.deviceProfile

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
                Text("Mode B · Rooted Compatibility", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Read-Only Root, Magisk, NetHunter Lite & Kernel Diagnostics",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = onRefresh) { Text("Re-scan") }
        }

        // Mandatory Safety Warnings Banner
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, TawfiqColors.StatusWarning),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Safety & Hardware Boundaries", style = MaterialTheme.typography.titleMedium, color = TawfiqColors.StatusWarning)
                report?.explicitSafetyWarnings?.forEach { warning ->
                    Text("• $warning", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Read-Only Root & Magisk Status Card
        report?.let { rep ->
            val env = rep.environment
            val tierColor = when (rep.overallTier) {
                CompatibilityTier.FULLY_SUPPORTED -> TawfiqColors.StatusSupported
                CompatibilityTier.PARTIALLY_SUPPORTED -> TawfiqColors.StatusWarning
                CompatibilityTier.UNSUPPORTED -> TawfiqColors.StatusError
                else -> MaterialTheme.colorScheme.onSurfaceVariant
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
                    Text("Read-Only Root & Magisk Status", style = MaterialTheme.typography.titleMedium)
                    Text(rep.overallTier.label, style = MaterialTheme.typography.labelMedium, color = tierColor)
                    DetailLine("Root Status", env.rootStatus.name)
                    DetailLine("Evidence", env.rootEvidence)
                    DetailLine("Magisk Package", if (env.magiskDetected) (env.magiskVersionName ?: "Marker Detected") else "Not Detected")
                    DetailLine("SELinux (Read-Only)", env.selinuxState.name)
                    DetailLine("Build Tags", env.buildTags)
                    Text(
                        text = env.magiskCompatibilityNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = env.readOnlyVerificationNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Generic Root (NetHunter Lite) vs Device-Specific Kernel
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("1. Generic Root: NetHunter Lite Guidance", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = rep.netHunterLiteSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    rep.netHunterLiteSteps.forEach { step ->
                        Text(step, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onOpenUrl(OfficialSources.KALI_NETHUNTER_IMAGES) }) {
                            Text("Official NetHunter Images")
                        }
                        OutlinedButton(onClick = { onOpenUrl(OfficialSources.KALI_NETHUNTER_STORE) }) {
                            Text("NetHunter Store")
                        }
                    }
                }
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
                    Text("2. Device-Specific NetHunter Kernel Check", style = MaterialTheme.typography.titleMedium)
                    DetailLine("Exact Codename", profile?.codename ?: "unknown")
                    DetailLine("Host Kernel", profile?.kernelVersion ?: "-")
                    DetailLine("Kernel NetHunter Tag", if (rep.kernelSignatureDetected) "Detected" else "Not Detected")
                    Text(
                        text = rep.deviceKernelSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = { onOpenUrl(OfficialSources.KALI_NETHUNTER_KERNELS_GITLAB) }) {
                        Text("Inspect Official Kernel Repo")
                    }
                }
            }

            // Wireless Hardware Guidance
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("External Wireless Adapter Compatibility", style = MaterialTheme.typography.titleMedium)
                    rep.wirelessGuidance.forEach { adapter ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${adapter.chipsetFamily} (${adapter.driverModule})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(adapter.capabilities, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = adapter.kernelNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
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
            style = MaterialTheme.typography.labelMedium
        )
    }
}
