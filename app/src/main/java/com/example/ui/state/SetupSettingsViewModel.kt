package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.ApiValidator
import com.example.security.AiProviderType
import com.example.security.JarvisSettingsState
import com.example.security.SettingsManager
import com.example.security.ValidationResult
import com.example.security.ValidationStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProviderEditorUiState(
    val selectedProvider: AiProviderType = AiProviderType.GEMINI,
    val apiKeyInput: String = "",
    val ollamaUrlInput: String = AiProviderType.DEFAULT_OLLAMA_URL,
    val selectedModel: String = AiProviderType.GEMINI.defaultModel,
    val availableModels: List<String> = AiProviderType.GEMINI.suggestedModels,
    val isTesting: Boolean = false,
    val testResult: ValidationResult? = null,
    val verifiedThisSession: Boolean = false,
    val showUnverifiedConfirmDialog: Boolean = false,
    val isEditingExistingKey: Boolean = false,
    val statusBanner: String? = null
)

class SetupSettingsViewModel(
    private val settingsManager: SettingsManager,
    private val apiValidator: ApiValidator
) : ViewModel() {

    val settingsState: StateFlow<JarvisSettingsState> = settingsManager.state

    private val _editor = MutableStateFlow(createEditorFor(settingsManager.state.value.activeProvider))
    val editor: StateFlow<ProviderEditorUiState> = _editor.asStateFlow()

    private fun createEditorFor(provider: AiProviderType): ProviderEditorUiState {
        val existing = settingsManager.state.value.providers[provider]
        return ProviderEditorUiState(
            selectedProvider = provider,
            apiKeyInput = "",
            ollamaUrlInput = existing?.ollamaBaseUrl ?: AiProviderType.DEFAULT_OLLAMA_URL,
            selectedModel = existing?.selectedModel ?: provider.defaultModel,
            availableModels = existing?.availableModels ?: provider.suggestedModels,
            isEditingExistingKey = existing?.isConfigured != true
        )
    }

    fun selectProvider(provider: AiProviderType) {
        _editor.value = createEditorFor(provider)
    }

    fun onApiKeyChanged(value: String) {
        _editor.update {
            it.copy(
                apiKeyInput = value,
                testResult = null,
                verifiedThisSession = false,
                statusBanner = null
            )
        }
    }

    fun onOllamaUrlChanged(value: String) {
        _editor.update {
            it.copy(
                ollamaUrlInput = value,
                testResult = null,
                verifiedThisSession = false,
                statusBanner = null
            )
        }
    }

    fun onModelSelected(model: String) {
        _editor.update { it.copy(selectedModel = model, statusBanner = null) }
    }

    fun beginChangeKey() {
        _editor.update {
            it.copy(
                isEditingExistingKey = true,
                apiKeyInput = "",
                testResult = null,
                verifiedThisSession = false
            )
        }
    }

    fun cancelChangeKey() {
        _editor.update {
            it.copy(
                isEditingExistingKey = false,
                apiKeyInput = "",
                testResult = null
            )
        }
    }

    fun testConnection() {
        val snapshot = _editor.value
        val provider = snapshot.selectedProvider
        val keyToTest = if (provider.requiresApiKey) {
            snapshot.apiKeyInput.trim().ifEmpty {
                settingsManager.getDecryptedKeyForActiveOr(provider).orEmpty()
            }
        } else null

        _editor.update { it.copy(isTesting = true, testResult = null, statusBanner = null) }
        viewModelScope.launch {
            val result = apiValidator.validate(
                provider = provider,
                apiKey = keyToTest,
                ollamaBaseUrl = snapshot.ollamaUrlInput
            )
            _editor.update { current ->
                val mergedModels = if (result.discoveredModels.isNotEmpty()) {
                    (result.discoveredModels + current.availableModels).distinct()
                } else {
                    current.availableModels
                }
                val chosenModel = if (result.discoveredModels.isNotEmpty() && !result.discoveredModels.contains(current.selectedModel)) {
                    result.discoveredModels.first()
                } else {
                    current.selectedModel
                }
                current.copy(
                    isTesting = false,
                    testResult = result,
                    verifiedThisSession = result.isSuccess,
                    availableModels = mergedModels,
                    selectedModel = chosenModel
                )
            }
        }
    }

    fun requestSave(setActive: Boolean = true) {
        val snapshot = _editor.value
        val provider = snapshot.selectedProvider
        val existing = settingsManager.state.value.providers[provider]
        val hasNewOrExistingKey = !provider.requiresApiKey ||
            snapshot.apiKeyInput.isNotBlank() ||
            (existing?.isConfigured == true)

        if (!hasNewOrExistingKey) {
            _editor.update {
                it.copy(
                    testResult = ValidationResult(
                        isSuccess = false,
                        message = "Please enter your ${provider.displayName} API key before saving."
                    )
                )
            }
            return
        }

        val alreadyVerified = existing?.validationStatus == ValidationStatus.VERIFIED &&
            snapshot.apiKeyInput.isBlank() &&
            (!provider.requiresApiKey || existing.isConfigured) &&
            (provider != AiProviderType.OLLAMA || snapshot.ollamaUrlInput.trim().trimEnd('/') == existing.ollamaBaseUrl)

        if (snapshot.verifiedThisSession || alreadyVerified) {
            commitSave(ValidationStatus.VERIFIED, setActive)
        } else {
            _editor.update { it.copy(showUnverifiedConfirmDialog = true) }
        }
    }

    fun dismissUnverifiedDialog() {
        _editor.update { it.copy(showUnverifiedConfirmDialog = false) }
    }

    fun confirmSaveUnverified(setActive: Boolean = true) {
        _editor.update { it.copy(showUnverifiedConfirmDialog = false) }
        commitSave(ValidationStatus.UNVERIFIED, setActive)
    }

    private fun commitSave(status: ValidationStatus, setActive: Boolean) {
        val snapshot = _editor.value
        settingsManager.saveProviderConfiguration(
            provider = snapshot.selectedProvider,
            apiKey = snapshot.apiKeyInput.takeIf { it.isNotBlank() },
            ollamaBaseUrl = snapshot.ollamaUrlInput,
            selectedModel = snapshot.selectedModel,
            validationStatus = status,
            discoveredModels = snapshot.availableModels,
            setActive = setActive,
            markSetupComplete = true
        )
        _editor.update {
            it.copy(
                apiKeyInput = "",
                isEditingExistingKey = false,
                verifiedThisSession = status == ValidationStatus.VERIFIED,
                statusBanner = "${snapshot.selectedProvider.displayName} saved (${status.label})."
            )
        }
    }

    fun switchActiveProvider(provider: AiProviderType) {
        settingsManager.switchActiveProvider(provider)
        _editor.value = createEditorFor(provider)
    }

    fun removeProvider(provider: AiProviderType) {
        settingsManager.removeProviderConfiguration(provider)
        _editor.value = createEditorFor(settingsManager.state.value.activeProvider)
        _editor.update { it.copy(statusBanner = "${provider.displayName} credentials removed from encrypted vault.") }
    }

    fun setVoiceOutputEnabled(enabled: Boolean) = settingsManager.setVoiceOutputEnabled(enabled)
    fun setContinuousConversation(enabled: Boolean) = settingsManager.setContinuousConversation(enabled)
    fun setWeatherCity(city: String) = settingsManager.setWeatherCity(city)
    fun setAssistantPersona(persona: String) = settingsManager.setAssistantPersona(persona)
    fun reopenSetupWizard() = settingsManager.reopenSetupWizard()
    fun clearStatusBanner() = _editor.update { it.copy(statusBanner = null) }

    class Factory(
        private val settingsManager: SettingsManager,
        private val apiValidator: ApiValidator
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SetupSettingsViewModel(settingsManager, apiValidator) as T
        }
    }
}
