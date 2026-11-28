package com.tawfiq.monitor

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
import com.tawfiq.dashboard.TawfiqUiState

@Composable
fun SystemMonitorScreen(
    state: TawfiqUiState,
    onRefresh: () -> Unit
) {
    val profile = state.deviceProfile
    val activeEnv = state.activeEnvironment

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
            Text("System Monitor", style = MaterialTheme.typography.headlineSmall)
            OutlinedButton(onClick = onRefresh) { Text("Sample Now") }
        }

        // Section 1: Android Host Hardware & OS Telemetry
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Android Host Telemetry (Real Device APIs)", style = MaterialTheme.typography.titleMedium)
                MonitorRow("CPU Architecture", profile?.cpuAbi ?: "-")
                MonitorRow("Supported ABIs", profile?.supportedAbis?.joinToString(", ") ?: "-")
                MonitorRow("Android Release", "${profile?.androidRelease ?: "-"} (API ${profile?.sdkInt ?: 0})")
                MonitorRow("Security Patch", profile?.securityPatch ?: "-")
                MonitorRow("Kernel Version", profile?.kernelVersion ?: "-")
                MonitorRow("Host RAM", "${profile?.availableRamMb ?: 0} MB free / ${profile?.totalRamMb ?: 0} MB total")
                MonitorRow("Internal /data Storage", "${profile?.freeStorageMb ?: 0} MB free / ${profile?.totalStorageMb ?: 0} MB total")
                MonitorRow("Display Resolution", profile?.displayResolution ?: "-")
                MonitorRow("Battery", if ((profile?.batteryPercent ?: -1) >= 0) "${profile?.batteryPercent}% (${if (profile?.isCharging == true) "Charging" else "Discharging"})" else "Unavailable")
                MonitorRow("Thermal Status", profile?.thermalLevel?.name ?: "UNAVAILABLE")
            }
        }

        // Section 2: Linux Userspace Environment State (Clearly Separated)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Linux Userspace Environment State", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Tracked independently from Android host kernel metrics; Termux PRoot storage lives inside com.termux's private sandbox.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MonitorRow("Active Mode", state.selectedMode.shortLabel)
                MonitorRow("Distribution", activeEnv?.distroName ?: state.selectedDistro.name)
                MonitorRow("Session Phase", activeEnv?.phaseName ?: "NOT_INSTALLED")
                MonitorRow("Recorded Rootfs Footprint", "${activeEnv?.estimatedStorageMb ?: 0} MB")
                MonitorRow("App Sandbox Usage", "${state.sandboxStorage.appFilesMb} MB")
            }
        }
    }
}

@Composable
private fun MonitorRow(label: String, value: String) {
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
