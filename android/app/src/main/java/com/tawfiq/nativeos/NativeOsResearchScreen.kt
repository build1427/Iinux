package com.tawfiq.nativeos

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
import com.tawfiq.dashboard.TawfiqUiState
import com.tawfiq.ui.theme.TawfiqColors

@Composable
fun NativeOsResearchScreen(
    state: TawfiqUiState,
    onRefresh: () -> Unit,
    onOpenSafetyGate: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val report = state.nativeResearchReport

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
            Column(modifier = Modifier.weight(1f)) {
                Text("Mode C · Native Linux OS Research", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Exact-Codename Kernel, DTB, Vendor Driver & Recovery Assessment",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = onRefresh) { Text("Re-scan") }
        }

        report?.let { res ->
            val tierColor = when (res.compatibilityTier) {
                CompatibilityTier.FULLY_SUPPORTED -> TawfiqColors.StatusSupported
                CompatibilityTier.PARTIALLY_SUPPORTED -> TawfiqColors.StatusWarning
                CompatibilityTier.EXPERIMENTAL -> TawfiqColors.StatusExperimental
                CompatibilityTier.UNSUPPORTED -> TawfiqColors.StatusError
                CompatibilityTier.INSUFFICIENT_INFORMATION -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            // Non-negotiable Research & Safety Boundary Banner
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, TawfiqColors.StatusWarning),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Evidence-Only Policy · Two Separate Products",
                        style = MaterialTheme.typography.titleMedium,
                        color = TawfiqColors.StatusWarning
                    )
                    Text(
                        text = "TAWFIQ Android App manages Kali environments inside Android. TAWFIQ Mobile Linux OS (Phosh / Ubuntu Touch mobile shell) applies ONLY to verified hardware with a device-specific Linux kernel and drivers. Keep Android recoverable until a complete port is tested.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    res.safetyBoundaries.forEach { rule ->
                        Text("• $rule", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Exact Device Verdict & Kernel Availability
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("1. Exact-Device Port & Kernel Availability", style = MaterialTheme.typography.titleMedium)
                    Text(res.compatibilityTier.label, style = MaterialTheme.typography.labelMedium, color = tierColor)
                    ResearchLine("Device", res.deviceDisplayName)
                    ResearchLine("Exact Codename", res.exactCodename)
                    ResearchLine("Verified Native Port", res.portName ?: "None Documented")
                    ResearchLine("Kali Native Bootable", if (res.kaliBootableClaimAllowed) "Verified" else "FALSE (Not Bootable Without Port)")
                    ResearchLine("Kernel Status", res.kernelStatus.label)
                    Text(
                        text = res.kernelSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Bootloader Requirements
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("2. Bootloader Requirements", style = MaterialTheme.typography.titleMedium)
                    Text(res.bootloaderAnalysis, style = MaterialTheme.typography.bodySmall)
                    res.bootloaderPrerequisites.forEach { prereq ->
                        Text("• $prereq", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Device Trees, Partition Layout & Vendor Drivers
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("3. Device Trees (DTB) & Vendor Drivers", style = MaterialTheme.typography.titleMedium)
                    ResearchBlock("Device Tree Blob (DTB)", res.deviceTreeAndVendor.dtbRequirement)
                    ResearchBlock("Bootloader Chain", res.deviceTreeAndVendor.bootloaderChain)
                    ResearchBlock("Partition Layout", res.deviceTreeAndVendor.partitionLayoutNote)
                    ResearchBlock("Vendor Firmware / Blobs", res.deviceTreeAndVendor.vendorBlobsNote)
                }
            }

            // Hardware Support Matrix
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("4. Hardware Subsystem Support Matrix", style = MaterialTheme.typography.titleMedium)
                    res.hardwareMatrix.forEach { item ->
                        val statusColor = when (item.status) {
                            SubsystemSupportStatus.WORKING -> TawfiqColors.StatusSupported
                            SubsystemSupportStatus.PARTIAL -> TawfiqColors.StatusWarning
                            SubsystemSupportStatus.BROKEN -> TawfiqColors.StatusError
                            SubsystemSupportStatus.UNVERIFIED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(item.subsystem, style = MaterialTheme.typography.labelMedium)
                                Text(item.status.label, style = MaterialTheme.typography.labelMedium, color = statusColor)
                            }
                            Text(
                                text = item.driverNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 14-Feature Smartphone Hardware Matrix
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("4b. 14-Feature Smartphone Compatibility Matrix", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = res.androidDriverWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = TawfiqColors.StatusWarning
                    )
                    res.smartphoneMatrix.forEach { feat ->
                        val fColor = when (feat.status) {
                            SmartphoneFeatureStatus.FULLY_SUPPORTED_TESTED -> TawfiqColors.StatusSupported
                            SmartphoneFeatureStatus.PARTIALLY_SUPPORTED -> TawfiqColors.StatusWarning
                            SmartphoneFeatureStatus.EXPERIMENTAL -> TawfiqColors.StatusExperimental
                            SmartphoneFeatureStatus.UNSUPPORTED -> TawfiqColors.StatusError
                            SmartphoneFeatureStatus.NOT_YET_VERIFIED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (feat.isEssentialPriority) "${feat.feature} (Essential)" else feat.feature,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(feat.status.label, style = MaterialTheme.typography.labelMedium, color = fColor)
                            }
                            Text(
                                text = "${feat.linuxStack} — ${feat.driverNotes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Recovery & Rollback Strategy
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("5. Backup & Recovery Strategy", style = MaterialTheme.typography.titleMedium)
                    ResearchBlock("Mandatory Partition Backups", res.recoveryPlan.mandatoryBackupPartitions.joinToString(", "))
                    ResearchBlock("Stock Restore Source", res.recoveryPlan.stockFactoryRestoreSource)
                    res.recoveryPlan.recoverySteps.forEach { step ->
                        Text("• $step", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = res.recoveryPlan.emergencyUnbrickNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = TawfiqColors.StatusWarning
                    )
                }
            }

            // Official Sources & Safety Gate
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Official Port Documentation & Safety Gate", style = MaterialTheme.typography.titleMedium)
                    res.officialSources.forEach { (label, url) ->
                        OutlinedButton(
                            onClick = { onOpenUrl(url) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(label)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenSafetyGate,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open SHA-256 Safety Gate")
                    }
                }
            }
        }
    }
}

@Composable
private fun ResearchLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ResearchBlock(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
