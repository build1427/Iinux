package com.tawfiq.desktop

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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tawfiq.core.OfficialSources
import com.tawfiq.dashboard.KexAction
import com.tawfiq.dashboard.TawfiqUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesktopScreen(
    state: TawfiqUiState,
    onSelectResolution: (String) -> Unit,
    onSetRunAsRoot: (Boolean) -> Unit,
    onDispatchKexAction: (KexAction) -> Unit,
    onCopyCommand: (String, String) -> Unit,
    onLaunchKex: () -> Unit,
    onOpenKexDocs: (String) -> Unit
) {
    val resolutions = listOf("1280x720", "1600x900", "1920x1080", "2400x1080")
    val selectedRes = state.settings.desktopResolution
    val asRoot = state.kexRunAsRootInProot
    val prefix = if (asRoot) "nethunter -r kex" else "nethunter kex"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Graphical Linux Desktop (XFCE + KeX)", style = MaterialTheme.typography.headlineSmall)

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("KeX VNC Connection Configuration", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Desktop: XFCE4 · Endpoint: 127.0.0.1:${state.settings.desktopPort} · KeX App: ${if (state.deviceProfile?.isKexInstalled == true) "Installed" else "Not Installed"}",
                    style = MaterialTheme.typography.labelMedium
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    resolutions.forEachIndexed { index, res ->
                        SegmentedButton(
                            selected = selectedRes == res,
                            onClick = { onSelectResolution(res) },
                            shape = SegmentedButtonDefaults.itemShape(index, resolutions.size)
                        ) {
                            Text(res.substringBefore("x"), maxLines = 1)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Run KeX as PRoot root (`nethunter -r kex`)", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = asRoot, onCheckedChange = onSetRunAsRoot)
                }
                Text(
                    text = "Selected geometry: $selectedRes (supports external Bluetooth/USB keyboard & mouse).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = onLaunchKex) {
                        Text("Open NetHunter KeX")
                    }
                    OutlinedButton(onClick = { onOpenKexDocs(OfficialSources.KALI_NETHUNTER_STORE) }) {
                        Text("Get KeX App")
                    }
                    OutlinedButton(onClick = { onDispatchKexAction(KexAction.PASSWD) }) {
                        Text("Set KeX Password")
                    }
                    OutlinedButton(onClick = { onDispatchKexAction(KexAction.START) }) {
                        Text("Start KeX")
                    }
                    OutlinedButton(onClick = { onDispatchKexAction(KexAction.STATUS) }) {
                        Text("KeX Status")
                    }
                    OutlinedButton(onClick = { onDispatchKexAction(KexAction.STOP) }) {
                        Text("Stop KeX")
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Official NetHunter KeX CLI Commands", style = MaterialTheme.typography.titleMedium)

                val passwdCmd = "$prefix passwd"
                val startCmd = "$prefix &"
                val statusCmd = "$prefix status"
                val geometryCmd = "vncserver :1 -geometry $selectedRes -localhost yes"
                val stopCmd = "$prefix stop"

                CommandStep("1. Configure VNC password (first launch)", passwdCmd, onCopyCommand)
                CommandStep("2. Start XFCE / KeX server", startCmd, onCopyCommand)
                CommandStep("3. Check active KeX session & port", statusCmd, onCopyCommand)
                CommandStep("4. Custom VNC resolution ($selectedRes)", geometryCmd, onCopyCommand)
                CommandStep("5. Cleanly disconnect & stop KeX", stopCmd, onCopyCommand)
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Rendering & Hardware Transparency", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "NetHunter KeX uses local TigerVNC software framebuffer rendering over localhost (127.0.0.1). It does not provide native Vulkan/OpenGL hardware GPU acceleration inside PRoot. Remember to run `nethunter kex stop` when disconnecting to conserve battery and avoid Android 12+ Signal 9 termination.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CommandStep(
    title: String,
    command: String,
    onCopyCommand: (String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.bodySmall)
        Text(command, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        OutlinedButton(onClick = { onCopyCommand(title, command) }) {
            Text("Copy Command")
        }
    }
}
