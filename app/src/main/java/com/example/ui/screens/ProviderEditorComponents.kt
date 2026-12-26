package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.security.AiProviderType
import com.example.security.MaskedProviderConfig
import com.example.security.ValidationStatus
import com.example.services.DeviceShortcutLauncher
import com.example.ui.components.HudCard
import com.example.ui.components.HudStatusPill
import com.example.ui.state.ProviderEditorUiState
import com.example.ui.theme.JarvisThemeExtras

fun providerIcon(type: AiProviderType): ImageVector = when (type) {
    AiProviderType.OPENAI -> Icons.Outlined.Bolt
    AiProviderType.GEMINI -> Icons.Outlined.AutoAwesome
    AiProviderType.OLLAMA -> Icons.Outlined.Computer
}

@Composable
fun ProviderSelectionCard(
    provider: AiProviderType,
    config: MaskedProviderConfig?,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = JarvisThemeExtras.colors
    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        config?.isConfigured == true -> extended.success.copy(alpha = 0.45f)
        else -> extended.hudBorder
    }
    val container = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("provider_card_${provider.name.lowercase()}")
            .clickable(onClick = onSelect),
        shape = MaterialTheme.shapes.medium,
        color = container,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Icon(
                    imageVector = providerIcon(provider),
                    contentDescription = provider.displayName,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = provider.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = provider.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (config?.isConfigured == true) {
                val statusColor = when (config.validationStatus) {
                    ValidationStatus.VERIFIED -> extended.success
                    ValidationStatus.UNVERIFIED -> extended.warning
                    else -> MaterialTheme.colorScheme.error
                }
                HudStatusPill(label = config.validationStatus.label, dotColor = statusColor)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderCredentialEditor(
    editor: ProviderEditorUiState,
    existingConfig: MaskedProviderConfig?,
    onApiKeyChanged: (String) -> Unit,
    onOllamaUrlChanged: (String) -> Unit,
    onModelSelected: (String) -> Unit,
    onBeginChangeKey: () -> Unit,
    onCancelChangeKey: () -> Unit,
    onRemoveProvider: () -> Unit,
    onTestConnection: () -> Unit,
    onSaveClicked: () -> Unit,
    saveButtonLabel: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extended = JarvisThemeExtras.colors
    val provider = editor.selectedProvider
    var showRawKey by remember { mutableStateOf(false) }
    var modelsExpanded by remember { mutableStateOf(false) }

    HudCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${provider.displayName} Configuration",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (existingConfig?.isConfigured == true) {
                val pillColor = when (existingConfig.validationStatus) {
                    ValidationStatus.VERIFIED -> extended.success
                    ValidationStatus.UNVERIFIED -> extended.warning
                    else -> MaterialTheme.colorScheme.error
                }
                HudStatusPill(label = existingConfig.validationStatus.label, dotColor = pillColor)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (provider.requiresApiKey) {
            val hasStoredKey = existingConfig?.isConfigured == true && !editor.isEditingExistingKey
            if (hasStoredKey) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, extended.hudBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Encrypted API Key",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = existingConfig?.maskedApiKey.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onBeginChangeKey,
                            modifier = Modifier.testTag("change_api_key_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Change API key",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onRemoveProvider,
                            modifier = Modifier.testTag("remove_api_key_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove API key",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = editor.apiKeyInput,
                    onValueChange = onApiKeyChanged,
                    label = { Text("${provider.displayName} API Key") },
                    placeholder = {
                        Text(
                            if (provider == AiProviderType.OPENAI) "sk-..." else "AIza..."
                        )
                    },
                    singleLine = true,
                    visualTransformation = if (showRawKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    leadingIcon = {
                        Icon(Icons.Outlined.Key, contentDescription = null)
                    },
                    trailingIcon = {
                        IconButton(onClick = { showRawKey = !showRawKey }) {
                            Icon(
                                imageVector = if (showRawKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showRawKey) "Hide key" else "Show key"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_key_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            DeviceShortcutLauncher.openExternalUrl(context, provider.apiKeyPortalUrl)
                        },
                        modifier = Modifier.testTag("get_api_key_link")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (provider == AiProviderType.OPENAI) "platform.openai.com/api-keys"
                            else "aistudio.google.com/apikey",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    if (existingConfig?.isConfigured == true) {
                        TextButton(onClick = onCancelChangeKey) {
                            Text("Cancel")
                        }
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = editor.ollamaUrlInput,
                onValueChange = onOllamaUrlChanged,
                label = { Text("Ollama Server URL") },
                placeholder = { Text(AiProviderType.DEFAULT_OLLAMA_URL) },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Outlined.Computer, contentDescription = null)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ollama_url_input")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Default: http://localhost:11434 · Emulator: http://10.0.2.2:11434 · Physical phone: your computer's LAN IP.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (existingConfig?.isConfigured == true) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onRemoveProvider,
                    modifier = Modifier.testTag("remove_ollama_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Remove Ollama Config", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Model selector dropdown
        ExposedDropdownMenuBox(
            expanded = modelsExpanded,
            onExpandedChange = { modelsExpanded = it },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = editor.selectedModel,
                onValueChange = onModelSelected,
                label = { Text("Model") },
                singleLine = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelsExpanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryEditable)
                    .testTag("model_selector_input")
            )
            ExposedDropdownMenu(
                expanded = modelsExpanded,
                onDismissRequest = { modelsExpanded = false }
            ) {
                editor.availableModels.forEach { modelId ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = modelId,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        onClick = {
                            onModelSelected(modelId)
                            modelsExpanded = false
                        }
                    )
                }
            }
        }

        AnimatedVisibility(visible = editor.testResult != null) {
            editor.testResult?.let { result ->
                Spacer(modifier = Modifier.height(12.dp))
                val tint = if (result.isSuccess) extended.success else MaterialTheme.colorScheme.error
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tint.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (result.isSuccess) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = result.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = tint
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onTestConnection,
                enabled = !editor.isTesting,
                modifier = Modifier
                    .weight(1f)
                    .testTag("test_connection_button")
            ) {
                if (editor.isTesting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Testing…")
                } else {
                    Icon(
                        imageVector = Icons.Outlined.NetworkCheck,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test")
                }
            }
            Button(
                onClick = onSaveClicked,
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("save_provider_button")
            ) {
                Text(saveButtonLabel)
            }
        }
    }
}
