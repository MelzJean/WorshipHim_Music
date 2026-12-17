package com.casipong.worshiphim.music.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun SettingsMinusOneSection(
    savedServerUrl: String,
    savedApiKey: String,
    onSaveConfig: suspend (String, String) -> Unit,
    onTestConnection: suspend (String) -> Result<String>
) {
    val colorScheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var urlInput by remember(savedServerUrl) { mutableStateOf(savedServerUrl) }
    var keyInput by remember(savedApiKey) { mutableStateOf(savedApiKey) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isTesting by remember { mutableStateOf(false) }

    LaunchedEffect(savedServerUrl, savedApiKey) {
        urlInput = savedServerUrl
        keyInput = savedApiKey
    }

    SettingsSectionCard(title = "AI Minus-One Server", accentColor = colorScheme.secondary) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "WorshipHim-Karaoke backend endpoint for AI vocal & instrumental stem separation.",
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it; statusText = null },
                label = { Text("Server URL") },
                placeholder = { Text("http://161.118.215.141:8080") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = { Text("API Key (Optional)") },
                placeholder = { Text("X-API-Key secret") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            onSaveConfig(urlInput, keyInput)
                            statusText = "Saved server configuration"
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Save") }
                OutlinedButton(
                    enabled = !isTesting && urlInput.isNotBlank(),
                    onClick = {
                        isTesting = true
                        statusText = "Testing connection..."
                        scope.launch {
                            onSaveConfig(urlInput, keyInput)
                            val res = onTestConnection(urlInput)
                            statusText = res.fold(
                                onSuccess = { it },
                                onFailure = { "Error: ${it.message ?: "Connection failed"}" }
                            )
                            isTesting = false
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(if (isTesting) "Testing..." else "Test") }
            }
            if (!statusText.isNullOrBlank()) {
                Text(
                    text = statusText.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (statusText.orEmpty().startsWith("Error")) colorScheme.error else colorScheme.secondary
                )
            }
        }
    }
}
