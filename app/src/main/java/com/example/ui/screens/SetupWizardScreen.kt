package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.security.AiProviderType
import com.example.security.JarvisSettingsState
import com.example.ui.components.HudBackground
import com.example.ui.components.HudConfirmationDialog
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.state.ProviderEditorUiState
import com.example.ui.theme.JarvisThemeExtras

@Composable
fun SetupWizardScreen(
    settingsState: JarvisSettingsState,
    editor: ProviderEditorUiState,
    onSelectProvider: (AiProviderType) -> Unit,
    onApiKeyChanged: (String) -> Unit,
    onOllamaUrlChanged: (String) -> Unit,
    onModelSelected: (String) -> Unit,
    onBeginChangeKey: () -> Unit,
    onCancelChangeKey: () -> Unit,
    onRemoveProvider: (AiProviderType) -> Unit,
    onTestConnection: () -> Unit,
    onRequestSave: () -> Unit,
    onConfirmSaveUnverified: () -> Unit,
    onDismissUnverifiedDialog: () -> Unit
) {
    val extended = JarvisThemeExtras.colors
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_jarvis_banner_1798274765709)
    } else null

    HudBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero banner with holographic radar art
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7.5f)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_jarvis_banner_1798274765709,
                        contentDescription = "JARVIS holographic radar banner",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, extended.hudBorder),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            HudStatusPill(
                                label = "INITIAL SETUP REQUIRED",
                                dotColor = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "J.A.R.V.I.S.",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Encrypted Bring-Your-Own-Key Initialization",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.welcome_setup_message),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                HudSectionHeader(
                    title = "1. Select AI Provider",
                    icon = Icons.Outlined.Shield
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AiProviderType.entries.forEach { provider ->
                        ProviderSelectionCard(
                            provider = provider,
                            config = settingsState.providers[provider],
                            isSelected = editor.selectedProvider == provider,
                            onSelect = { onSelectProvider(provider) }
                        )
                    }
                }

                HudSectionHeader(
                    title = "2. Configure & Verify",
                    icon = Icons.Outlined.Lock
                )

                ProviderCredentialEditor(
                    editor = editor,
                    existingConfig = settingsState.providers[editor.selectedProvider],
                    onApiKeyChanged = onApiKeyChanged,
                    onOllamaUrlChanged = onOllamaUrlChanged,
                    onModelSelected = onModelSelected,
                    onBeginChangeKey = onBeginChangeKey,
                    onCancelChangeKey = onCancelChangeKey,
                    onRemoveProvider = { onRemoveProvider(editor.selectedProvider) },
                    onTestConnection = onTestConnection,
                    onSaveClicked = onRequestSave,
                    saveButtonLabel = "Save & Activate"
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, extended.hudBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = extended.success,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Keys are encrypted on-device with Android Keystore AES-256-GCM, excluded from backups, masked in UI, and sent only to your selected AI provider.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (editor.showUnverifiedConfirmDialog) {
        HudConfirmationDialog(
            title = "Save Unverified Configuration?",
            message = "This provider has not passed a live connection test yet. You can run Test first or save now as unverified and update it anytime in Settings.",
            confirmLabel = "Save Unverified",
            dismissLabel = "Go Back",
            onConfirm = onConfirmSaveUnverified,
            onDismiss = onDismissUnverifiedDialog
        )
    }
}
