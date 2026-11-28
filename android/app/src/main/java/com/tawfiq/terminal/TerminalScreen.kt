package com.tawfiq.terminal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tawfiq.dashboard.TawfiqUiState
import com.tawfiq.ui.theme.TawfiqColors

@Composable
fun TerminalScreen(
    state: TawfiqUiState,
    onExecuteCommand: (String) -> Unit,
    onClearTerminal: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onLaunchTermux: () -> Unit
) {
    var input by rememberSaveable { mutableStateOf("") }
    val fontSize = state.settings.terminalFontSizeSp.sp
    val view = LocalView.current
    val keepAwake = state.settings.terminalKeepScreenAwake

    DisposableEffect(view, keepAwake) {
        view.keepScreenOn = keepAwake
        onDispose {
            view.keepScreenOn = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Terminal Integration", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = (if (state.deviceProfile?.isTermuxInstalled == true) {
                        "Termux bridge ready · PRoot in com.termux"
                    } else {
                        "Termux missing · Local safe diagnostics"
                    }) + " · Keep-Awake: ${if (keepAwake) "ON" else "OFF"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onClearTerminal) { Text("Clear") }
                Button(onClick = onLaunchTermux) { Text("Termux") }
            }
        }

        // Quick inspection commands & command history
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("help", "uname -a", "df -h", "free -m", "termux-status", "kali-cmds").forEach { quick ->
                OutlinedButton(onClick = { onExecuteCommand(quick) }) {
                    Text(quick, fontFamily = FontFamily.Monospace)
                }
            }
        }

        if (state.commandHistory.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.commandHistory.take(6).forEach { hist ->
                    OutlinedButton(onClick = { input = hist }) {
                        Text("History: $hist", maxLines = 1)
                    }
                }
            }
        }

        // Output Console
        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = TawfiqColors.CharcoalBg),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(10.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.terminalEntries.isEmpty()) {
                    item {
                        Text(
                            text = "tawfiq@android:~$ Type 'help' for local Android inspection commands or tap 'Termux' to launch Kali PRoot.",
                            fontFamily = FontFamily.Monospace,
                            fontSize = fontSize,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(state.terminalEntries, key = { it.id }) { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "tawfiq@android:~$ ${entry.command}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = fontSize,
                            color = TawfiqColors.CyanAccent
                        )
                        Text(
                            text = entry.output,
                            fontFamily = FontFamily.Monospace,
                            fontSize = fontSize,
                            color = if (entry.isWarning) TawfiqColors.StatusWarning else TawfiqColors.TextPrimary
                        )
                        OutlinedButton(onClick = { onCopyText("Terminal Output", entry.output) }) {
                            Text("Copy Output")
                        }
                    }
                }
            }
        }

        // Input Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("Enter command (e.g. help, uname -a)") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        onExecuteCommand(input)
                        input = ""
                    }
                )
            )
            Button(
                onClick = {
                    onExecuteCommand(input)
                    input = ""
                }
            ) {
                Text("Run")
            }
        }
    }
}
