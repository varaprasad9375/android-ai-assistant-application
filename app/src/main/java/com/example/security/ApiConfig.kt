package com.example.security

enum class AiProviderType(
    val displayName: String,
    val subtitle: String,
    val requiresApiKey: Boolean,
    val apiKeyPortalUrl: String,
    val defaultModel: String,
    val suggestedModels: List<String>
) {
    OPENAI(
        displayName = "OpenAI",
        subtitle = "Cloud GPT models via OpenAI API",
        requiresApiKey = true,
        apiKeyPortalUrl = "https://platform.openai.com/api-keys",
        defaultModel = "gpt-4o-mini",
        suggestedModels = listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini", "gpt-4.1", "o4-mini")
    ),
    GEMINI(
        displayName = "Google Gemini",
        subtitle = "Cloud Gemini models via Google AI Studio",
        requiresApiKey = true,
        apiKeyPortalUrl = "https://aistudio.google.com/apikey",
        defaultModel = "gemini-2.5-flash",
        suggestedModels = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.5-flash-lite",
            "gemini-2.0-flash"
        )
    ),
    OLLAMA(
        displayName = "Ollama",
        subtitle = "Local AI – No API key required",
        requiresApiKey = false,
        apiKeyPortalUrl = "https://ollama.com/download",
        defaultModel = "llama3.2",
        suggestedModels = listOf("llama3.2", "llama3.1", "mistral", "gemma2", "qwen2.5")
    );

    companion object {
        const val DEFAULT_OLLAMA_URL = "http://localhost:11434"
        fun fromName(name: String?): AiProviderType =
            entries.firstOrNull { it.name == name } ?: GEMINI
    }
}

enum class ValidationStatus(val label: String) {
    VERIFIED("Verified"),
    UNVERIFIED("Unverified"),
    INVALID("Invalid"),
    NOT_CONFIGURED("Not Configured");

    companion object {
        fun fromName(name: String?): ValidationStatus =
            entries.firstOrNull { it.name == name } ?: NOT_CONFIGURED
    }
}

/**
 * UI-safe projection of a provider configuration. Never holds a plaintext API key.
 */
data class MaskedProviderConfig(
    val provider: AiProviderType,
    val isConfigured: Boolean,
    val maskedApiKey: String,
    val ollamaBaseUrl: String,
    val selectedModel: String,
    val availableModels: List<String>,
    val validationStatus: ValidationStatus,
    val lastCheckedAt: Long?
)

data class JarvisSettingsState(
    val hasCompletedSetup: Boolean = false,
    val activeProvider: AiProviderType = AiProviderType.GEMINI,
    val providers: Map<AiProviderType, MaskedProviderConfig> = emptyMap(),
    val voiceOutputEnabled: Boolean = true,
    val continuousConversation: Boolean = false,
    val weatherCity: String = "San Francisco",
    val assistantPersona: String = "You are JARVIS, a concise, intelligent, and helpful personal AI assistant. Provide clear, direct answers and acknowledge any memory or document context provided."
) {
    val activeConfig: MaskedProviderConfig?
        get() = providers[activeProvider]

    val isAiReady: Boolean
        get() = hasCompletedSetup && (activeConfig?.isConfigured == true)
}

data class ValidationResult(
    val isSuccess: Boolean,
    val message: String,
    val latencyMs: Long = 0L,
    val discoveredModels: List<String> = emptyList()
)

data class ConnectionDraft(
    val provider: AiProviderType,
    val apiKey: String = "",
    val baseUrl: String = AiProviderType.DEFAULT_OLLAMA_URL,
    val model: String = provider.defaultModel,
    val useExistingKey: Boolean = false
)
