package com.tawfiq.settings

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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tawfiq.dashboard.TawfiqUiState
import com.tawfiq.linux.DistroType
import com.tawfiq.linux.OperatingMode

@Composable
fun SettingsScreen(
    state: TawfiqUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetSettings: () -> Unit
) {
    val settings = state.settings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings & Security Audit", style = MaterialTheme.typography.headlineSmall)

        // Theme & Appearance
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Theme Selection", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemePreference.entries.forEachIndexed { index, pref ->
                        SegmentedButton(
                            selected = settings.theme == pref,
                            onClick = { onUpdateSettings { it.copy(theme = pref) } },
                            shape = SegmentedButtonDefaults.itemShape(index, ThemePreference.entries.size)
                        ) {
                            val label = when (pref) {
                                ThemePreference.DARK_CYBER -> "Dark"
                                ThemePreference.HIGH_CONTRAST_DARK -> "Contrast"
                                ThemePreference.LIGHT_ENGINEERING -> "Light"
                            }
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Default Mode & Preferred Linux Environment
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Default Operating Mode & Distro", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    OperatingMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = settings.defaultMode == mode,
                            onClick = { onUpdateSettings { it.copy(defaultMode = mode) } },
                            shape = SegmentedButtonDefaults.itemShape(index, OperatingMode.entries.size)
                        ) {
                            Text(mode.shortLabel, maxLines = 1)
                        }
                    }
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DistroType.entries.forEachIndexed { index, distro ->
                        SegmentedButton(
                            selected = settings.preferredDistro == distro,
                            onClick = { onUpdateSettings { it.copy(preferredDistro = distro) } },
                            shape = SegmentedButtonDefaults.itemShape(index, DistroType.entries.size)
                        ) {
                            Text(distro.name.substringBefore("_"), maxLines = 1)
                        }
                    }
                }
            }
        }

        // Terminal, Desktop, Storage & Notification Preferences
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Terminal, Desktop & Notifications", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Terminal Font Size: ${settings.terminalFontSizeSp} sp", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            onUpdateSettings { it.copy(terminalFontSizeSp = (it.terminalFontSizeSp - 1).coerceAtLeast(10)) }
                        }) { Text("-") }
                        OutlinedButton(onClick = {
                            onUpdateSettings { it.copy(terminalFontSizeSp = (it.terminalFontSizeSp + 1).coerceAtMost(20)) }
                        }) { Text("+") }
                    }
                }

                ToggleRow("Keep screen awake in terminal", settings.terminalKeepScreenAwake) { checked ->
                    onUpdateSettings { it.copy(terminalKeepScreenAwake = checked) }
                }
                ToggleRow("Show external SD/storage advisory", settings.preferExternalStorageNotice) { checked ->
                    onUpdateSettings { it.copy(preferExternalStorageNotice = checked) }
                }
                ToggleRow("WorkManager progress notifications", settings.notificationsEnabled) { checked ->
                    onUpdateSettings { it.copy(notificationsEnabled = checked) }
                }
            }
        }

        // Security Audit, Privacy & About TAWFIQ
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Security & Privacy Posture", style = MaterialTheme.typography.titleMedium)
                state.securityReport.verificationNotes.forEach { note ->
                    Text("• $note", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = "TAWFIQ v1.0.0 · Local-only telemetry. No analytics, tracking SDKs, or cloud uploads.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Button(
            onClick = onResetSettings,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
            Text("Reset Application Settings")
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
