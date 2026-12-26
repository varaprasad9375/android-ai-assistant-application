package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.security.AiProviderType
import com.example.security.JarvisSettingsState
import com.example.security.ValidationStatus
import com.example.services.DeviceShortcutLauncher
import com.example.services.DeviceShortcutType
import com.example.ui.components.HudCard
import com.example.ui.components.HudConfirmationDialog
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.state.ProviderEditorUiState
import com.example.ui.theme.JarvisThemeExtras

@Composable
fun SettingsScreen(
    settingsState: JarvisSettingsState,
    editor: ProviderEditorUiState,
    onSelectProvider: (AiProviderType) -> Unit,
    onSwitchActiveProvider: (AiProviderType) -> Unit,
    onApiKeyChanged: (String) -> Unit,
    onOllamaUrlChanged: (String) -> Unit,
    onModelSelected: (String) -> Unit,
    onBeginChangeKey: () -> Unit,
    onCancelChangeKey: () -> Unit,
    onRemoveProvider: (AiProviderType) -> Unit,
    onTestConnection: () -> Unit,
    onRequestSave: () -> Unit,
    onConfirmSaveUnverified: () -> Unit,
    onDismissUnverifiedDialog: () -> Unit,
    onToggleVoiceOutput: (Boolean) -> Unit,
    onToggleContinuousVoice: (Boolean) -> Unit,
    onSaveWeatherCity: (String) -> Unit,
    onSavePersona: (String) -> Unit,
    onReopenWizard: () -> Unit,
    onDismissBanner: () -> Unit,
    onShortcutResult: (String) -> Unit
) {
    val context = LocalContext.current
    val extended = JarvisThemeExtras.colors
    var cityInput by remember(settingsState.weatherCity) { mutableStateOf(settingsState.weatherCity) }
    var personaInput by remember(settingsState.assistantPersona) { mutableStateOf(settingsState.assistantPersona) }
    var pendingRemoveProvider by remember { mutableStateOf<AiProviderType?>(null) }
    var pendingShortcut by remember { mutableStateOf<DeviceShortcutType?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "AI SETTINGS",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            editor.statusBanner?.let { banner ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extended.success.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, extended.success.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.success,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissBanner) {
                            Text("OK")
                        }
                    }
                }
            }

            // Active provider summary
            val activeCfg = settingsState.activeConfig
            HudCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ACTIVE PROVIDER",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = settingsState.activeProvider.displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = activeCfg?.selectedModel ?: settingsState.activeProvider.defaultModel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val statusColor = when (activeCfg?.validationStatus) {
                        ValidationStatus.VERIFIED -> extended.success
                        ValidationStatus.UNVERIFIED -> extended.warning
                        else -> MaterialTheme.colorScheme.error
                    }
                    HudStatusPill(
                        label = activeCfg?.validationStatus?.label ?: "Missing",
                        dotColor = statusColor
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Key Status: ${activeCfg?.maskedApiKey ?: "Not Configured"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HudSectionHeader(title = "Providers & Keys", icon = Icons.Outlined.Shield)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AiProviderType.entries.forEach { provider ->
                    val cfg = settingsState.providers[provider]
                    ProviderSelectionCard(
                        provider = provider,
                        config = cfg,
                        isSelected = editor.selectedProvider == provider,
                        onSelect = { onSelectProvider(provider) }
                    )
                }
            }

            ProviderCredentialEditor(
                editor = editor,
                existingConfig = settingsState.providers[editor.selectedProvider],
                onApiKeyChanged = onApiKeyChanged,
                onOllamaUrlChanged = onOllamaUrlChanged,
                onModelSelected = onModelSelected,
                onBeginChangeKey = onBeginChangeKey,
                onCancelChangeKey = onCancelChangeKey,
                onRemoveProvider = { pendingRemoveProvider = editor.selectedProvider },
                onTestConnection = onTestConnection,
                onSaveClicked = onRequestSave,
                saveButtonLabel = "Save Settings"
            )

            val selectedCfg = settingsState.providers[editor.selectedProvider]
            if (selectedCfg?.isConfigured == true && editor.selectedProvider != settingsState.activeProvider) {
                OutlinedButton(
                    onClick = { onSwitchActiveProvider(editor.selectedProvider) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Set ${editor.selectedProvider.displayName} as Active Provider")
                }
            }

            // Voice & Preferences
            HudSectionHeader(title = "Voice & Assistant", icon = Icons.Outlined.RecordVoiceOver)
            HudCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Spoken Voice Responses", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Speak JARVIS answers aloud after voice commands",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settingsState.voiceOutputEnabled,
                        onCheckedChange = onToggleVoiceOutput,
                        modifier = Modifier.testTag("voice_output_switch")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Continuous Conversation", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Automatically reopen mic after JARVIS finishes speaking",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settingsState.continuousConversation,
                        onCheckedChange = onToggleContinuousVoice,
                        modifier = Modifier.testTag("continuous_voice_switch")
                    )
                }
            }

            HudSectionHeader(title = "Weather & Persona", icon = Icons.Outlined.Tune)
            HudCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        label = { Text("Weather City") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Outlined.WbSunny, contentDescription = null) },
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onSaveWeatherCity(cityInput) }) {
                        Text("Save")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = personaInput,
                    onValueChange = { personaInput = it },
                    label = { Text("System Persona") },
                    leadingIcon = { Icon(Icons.Outlined.Psychology, contentDescription = null) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onSavePersona(personaInput) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Update Persona")
                }
            }

            // Confirmation-gated Device Shortcuts
            HudSectionHeader(title = "Device Shortcuts", icon = Icons.Outlined.Settings)
            HudCard {
                Text(
                    text = "For security, every device action asks for confirmation before launching.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DeviceShortcutType.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { shortcut ->
                                ShortcutTile(
                                    shortcut = shortcut,
                                    onClick = { pendingShortcut = shortcut },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onReopenWizard,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reopen_setup_wizard_button")
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Run First-Time Setup Wizard")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    pendingRemoveProvider?.let { provider ->
        HudConfirmationDialog(
            title = "Remove ${provider.displayName} Credentials?",
            message = "This permanently deletes your encrypted ${provider.displayName} key from this device. If no other provider is configured, AI chat will be locked until setup is completed again.",
            confirmLabel = "Remove",
            isDestructive = true,
            onConfirm = {
                onRemoveProvider(provider)
                pendingRemoveProvider = null
            },
            onDismiss = { pendingRemoveProvider = null }
        )
    }

    pendingShortcut?.let { shortcut ->
        HudConfirmationDialog(
            title = "Confirm Action",
            message = "${shortcut.confirmationDetail}?",
            confirmLabel = "Launch",
            onConfirm = {
                val res = DeviceShortcutLauncher.launchShortcut(context, shortcut)
                onShortcutResult(res.getOrElse { it.message ?: "Action failed." })
                pendingShortcut = null
            },
            onDismiss = { pendingShortcut = null }
        )
    }

    if (editor.showUnverifiedConfirmDialog) {
        HudConfirmationDialog(
            title = "Save Unverified Configuration?",
            message = "Save these settings without passing a live connection check? You can test the connection anytime later.",
            confirmLabel = "Save Unverified",
            dismissLabel = "Cancel",
            onConfirm = onConfirmSaveUnverified,
            onDismiss = onDismissUnverifiedDialog
        )
    }
}

@Composable
private fun ShortcutTile(
    shortcut: DeviceShortcutType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon: ImageVector = when (shortcut) {
        DeviceShortcutType.BROWSER -> Icons.Outlined.Language
        DeviceShortcutType.ALARMS -> Icons.Outlined.Alarm
        DeviceShortcutType.CALENDAR -> Icons.Outlined.CalendarMonth
        DeviceShortcutType.CALCULATOR -> Icons.Outlined.Calculate
        DeviceShortcutType.DIALER -> Icons.Outlined.Phone
        DeviceShortcutType.SETTINGS -> Icons.Outlined.Settings
        DeviceShortcutType.WIFI -> Icons.Outlined.Wifi
    }
    Surface(
        modifier = modifier
            .testTag("shortcut_${shortcut.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, JarvisThemeExtras.colors.hudBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = shortcut.label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = shortcut.label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
