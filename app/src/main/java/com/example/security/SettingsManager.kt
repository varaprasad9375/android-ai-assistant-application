package com.example.security

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

/**
 * Manages non-secret provider metadata and coordinates encrypted API key storage
 * through SecurityManager. Exposes only UI-safe masked state.
 */
class SettingsManager(
    context: Context,
    private val securityManager: SecurityManager
) {
    private val prefs = context.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<JarvisSettingsState> = _state.asStateFlow()

    private fun loadState(): JarvisSettingsState {
        val activeProvider = AiProviderType.fromName(prefs.getString(KEY_ACTIVE_PROVIDER, null))
        val providerConfigs = AiProviderType.entries.associateWith { loadProviderConfig(it) }
        val hasSetup = prefs.getBoolean(KEY_SETUP_COMPLETED, false)
        return JarvisSettingsState(
            hasCompletedSetup = hasSetup,
            activeProvider = activeProvider,
            providers = providerConfigs,
            voiceOutputEnabled = prefs.getBoolean(KEY_VOICE_OUTPUT, true),
            continuousConversation = prefs.getBoolean(KEY_CONTINUOUS_VOICE, false),
            weatherCity = prefs.getString(KEY_WEATHER_CITY, "San Francisco") ?: "San Francisco",
            assistantPersona = prefs.getString(KEY_PERSONA, DEFAULT_PERSONA) ?: DEFAULT_PERSONA
        )
    }

    private fun loadProviderConfig(provider: AiProviderType): MaskedProviderConfig {
        val keyPrefix = provider.name.lowercase()
        val storedUrl = prefs.getString("url_$keyPrefix", AiProviderType.DEFAULT_OLLAMA_URL)
            ?.takeIf { it.isNotBlank() } ?: AiProviderType.DEFAULT_OLLAMA_URL
        val storedModel = prefs.getString("model_$keyPrefix", provider.defaultModel)
            ?.takeIf { it.isNotBlank() } ?: provider.defaultModel
        val storedModels = loadModelsList("models_$keyPrefix").ifEmpty { provider.suggestedModels }
        val isConfigured = if (provider.requiresApiKey) {
            securityManager.hasApiKey(provider)
        } else {
            prefs.getBoolean("configured_$keyPrefix", false)
        }
        val status = if (!isConfigured) {
            ValidationStatus.NOT_CONFIGURED
        } else {
            ValidationStatus.fromName(prefs.getString("status_$keyPrefix", ValidationStatus.UNVERIFIED.name))
        }
        val lastChecked = prefs.getLong("checked_$keyPrefix", 0L).takeIf { it > 0L }

        return MaskedProviderConfig(
            provider = provider,
            isConfigured = isConfigured,
            maskedApiKey = if (provider.requiresApiKey) securityManager.getMaskedApiKey(provider) else "Local — No Key",
            ollamaBaseUrl = storedUrl,
            selectedModel = storedModel,
            availableModels = storedModels,
            validationStatus = status,
            lastCheckedAt = lastChecked
        )
    }

    fun saveProviderConfiguration(
        provider: AiProviderType,
        apiKey: String?,
        ollamaBaseUrl: String?,
        selectedModel: String,
        validationStatus: ValidationStatus,
        discoveredModels: List<String> = emptyList(),
        setActive: Boolean = true,
        markSetupComplete: Boolean = true
    ) {
        val keyPrefix = provider.name.lowercase()
        val editor = prefs.edit()

        if (provider.requiresApiKey) {
            if (!apiKey.isNullOrBlank()) {
                securityManager.storeApiKey(provider, apiKey)
            }
            editor.putBoolean("configured_$keyPrefix", securityManager.hasApiKey(provider))
        } else {
            val cleanUrl = ollamaBaseUrl?.trim()?.trimEnd('/')?.ifEmpty { AiProviderType.DEFAULT_OLLAMA_URL }
                ?: AiProviderType.DEFAULT_OLLAMA_URL
            editor.putString("url_$keyPrefix", cleanUrl)
            editor.putBoolean("configured_$keyPrefix", true)
        }

        val cleanModel = selectedModel.trim().ifEmpty { provider.defaultModel }
        editor.putString("model_$keyPrefix", cleanModel)
        editor.putString("status_$keyPrefix", validationStatus.name)
        editor.putLong("checked_$keyPrefix", System.currentTimeMillis())

        val mergedModels = (discoveredModels + listOf(cleanModel) + provider.suggestedModels)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        editor.putString("models_$keyPrefix", JSONArray(mergedModels).toString())

        if (setActive) {
            editor.putString(KEY_ACTIVE_PROVIDER, provider.name)
        }
        if (markSetupComplete) {
            editor.putBoolean(KEY_SETUP_COMPLETED, true)
        }
        editor.apply()
        refresh()
    }

    fun switchActiveProvider(provider: AiProviderType) {
        prefs.edit().putString(KEY_ACTIVE_PROVIDER, provider.name).apply()
        refresh()
    }

    fun updateSelectedModel(provider: AiProviderType, model: String) {
        val keyPrefix = provider.name.lowercase()
        prefs.edit().putString("model_$keyPrefix", model.trim().ifEmpty { provider.defaultModel }).apply()
        refresh()
    }

    fun removeProviderConfiguration(provider: AiProviderType) {
        val keyPrefix = provider.name.lowercase()
        if (provider.requiresApiKey) {
            securityManager.removeApiKey(provider)
        }
        prefs.edit()
            .putBoolean("configured_$keyPrefix", false)
            .putString("status_$keyPrefix", ValidationStatus.NOT_CONFIGURED.name)
            .remove("checked_$keyPrefix")
            .apply()

        val anyStillConfigured = AiProviderType.entries.any { type ->
            if (type.requiresApiKey) securityManager.hasApiKey(type)
            else prefs.getBoolean("configured_${type.name.lowercase()}", false)
        }
        if (!anyStillConfigured) {
            prefs.edit().putBoolean(KEY_SETUP_COMPLETED, false).apply()
        } else if (_state.value.activeProvider == provider) {
            val fallback = AiProviderType.entries.firstOrNull { type ->
                if (type.requiresApiKey) securityManager.hasApiKey(type)
                else prefs.getBoolean("configured_${type.name.lowercase()}", false)
            }
            if (fallback != null) {
                prefs.edit().putString(KEY_ACTIVE_PROVIDER, fallback.name).apply()
            }
        }
        refresh()
    }

    fun getDecryptedKeyForActiveOr(provider: AiProviderType): String? =
        securityManager.getDecryptedApiKey(provider)

    fun setVoiceOutputEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VOICE_OUTPUT, enabled).apply()
        refresh()
    }

    fun setContinuousConversation(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CONTINUOUS_VOICE, enabled).apply()
        refresh()
    }

    fun setWeatherCity(city: String) {
        val clean = city.trim().ifEmpty { "San Francisco" }
        prefs.edit().putString(KEY_WEATHER_CITY, clean).apply()
        refresh()
    }

    fun setAssistantPersona(persona: String) {
        val clean = persona.trim().ifEmpty { DEFAULT_PERSONA }
        prefs.edit().putString(KEY_PERSONA, clean).apply()
        refresh()
    }

    fun reopenSetupWizard() {
        prefs.edit().putBoolean(KEY_SETUP_COMPLETED, false).apply()
        refresh()
    }

    fun refresh() {
        _state.value = loadState()
    }

    private fun loadModelsList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val SETTINGS_PREFS_NAME = "jarvis_settings"
        private const val KEY_ACTIVE_PROVIDER = "active_provider"
        private const val KEY_SETUP_COMPLETED = "setup_completed"
        private const val KEY_VOICE_OUTPUT = "voice_output_enabled"
        private const val KEY_CONTINUOUS_VOICE = "continuous_voice"
        private const val KEY_WEATHER_CITY = "weather_city"
        private const val KEY_PERSONA = "assistant_persona"
        const val DEFAULT_PERSONA =
            "You are JARVIS, a concise, intelligent, and helpful personal AI assistant. Provide clear, direct answers and weave in any memory, web search, or document context provided."
    }
}
