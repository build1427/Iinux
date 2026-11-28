package com.tawfiq.storage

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tawfiq.dashboard.TawfiqUiState

@Composable
fun FileManagerScreen(
    state: TawfiqUiState,
    onPickFileViaSaf: () -> Unit,
    onExportDiagnosticsViaSaf: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Safe File Management (SAF)", style = MaterialTheme.typography.headlineSmall)

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Android Storage Access Framework", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "TAWFIQ does not request broad MANAGE_EXTERNAL_STORAGE permission. Only user-selected files and exports are accessed via Android's system file picker.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "App Sandbox Usage: ${state.sandboxStorage.appFilesMb} MB · Linux Rootfs Estimate: ${state.activeEnvironment?.estimatedStorageMb ?: 0} MB",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onPickFileViaSaf) {
                        Text("Import & Verify SHA-256")
                    }
                    OutlinedButton(onClick = onExportDiagnosticsViaSaf) {
                        Text("Export Diagnostics")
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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("External SD / Storage Advisory", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Removable SD cards formatted as FAT32/exFAT or mounted with Android `noexec` flags cannot execute Linux ELF binaries or preserve POSIX permissions. Store active Kali/Ubuntu PRoot directories inside Termux's internal private storage (/data/data/com.termux), and use SAF/SD storage strictly for verified archive backups or diagnostic exports.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        state.importedFile?.let { file ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Last Verified File", style = MaterialTheme.typography.titleMedium)
                    Text("Name: ${file.displayName}", style = MaterialTheme.typography.bodySmall)
                    Text("Size: ${file.sizeBytes} bytes", style = MaterialTheme.typography.labelMedium)
                    Text("SHA-256: ${file.sha256Hex}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
