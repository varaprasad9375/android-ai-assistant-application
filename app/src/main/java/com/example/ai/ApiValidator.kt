package com.example.ai

import android.os.SystemClock
import com.example.security.AiProviderType
import com.example.security.SecurityManager
import com.example.security.ValidationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject

/**
 * Validates user-entered API credentials and checks live connectivity
 * directly against the selected provider's real API endpoint.
 */
class ApiValidator {

    suspend fun validate(
        provider: AiProviderType,
        apiKey: String?,
        ollamaBaseUrl: String
    ): ValidationResult = withContext(Dispatchers.IO) {
        val startMs = SystemClock.elapsedRealtime()
        try {
            when (provider) {
                AiProviderType.OPENAI -> validateOpenAi(apiKey?.trim().orEmpty(), startMs)
                AiProviderType.GEMINI -> validateGemini(apiKey?.trim().orEmpty(), startMs)
                AiProviderType.OLLAMA -> validateOllama(ollamaBaseUrl, startMs)
            }
        } catch (e: Exception) {
            val latency = SystemClock.elapsedRealtime() - startMs
            ValidationResult(
                isSuccess = false,
                message = SecurityManager.sanitizeError(
                    e.message ?: "Unable to connect to ${provider.displayName}.",
                    apiKey
                ),
                latencyMs = latency
            )
        }
    }

    private fun validateOpenAi(apiKey: String, startMs: Long): ValidationResult {
        if (apiKey.isBlank()) {
            return ValidationResult(false, "Please enter your OpenAI API key first.")
        }
        val request = Request.Builder()
            .url("https://api.openai.com/v1/models")
            .addHeader("Authorization", "Bearer $apiKey")
            .get()
            .build()

        JarvisHttp.quickClient.newCall(request).execute().use { response ->
            val latency = SystemClock.elapsedRealtime() - startMs
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = when (response.code) {
                    401 -> "Authentication failed (401). Please verify your OpenAI API key."
                    403 -> "Access denied (403). Check your OpenAI project permissions."
                    429 -> "Rate limit reached (429). Key appears active, try again shortly."
                    else -> "OpenAI returned HTTP ${response.code}."
                }
                return ValidationResult(false, SecurityManager.sanitizeError(message, apiKey), latency)
            }
            val models = parseOpenAiModels(body)
            return ValidationResult(
                isSuccess = true,
                message = "Connected to OpenAI (${models.size} chat models detected) in ${latency}ms.",
                latencyMs = latency,
                discoveredModels = models.ifEmpty { AiProviderType.OPENAI.suggestedModels }
            )
        }
    }

    private fun validateGemini(apiKey: String, startMs: Long): ValidationResult {
        if (apiKey.isBlank()) {
            return ValidationResult(false, "Please enter your Google Gemini API key first.")
        }
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models")
            .addHeader("x-goog-api-key", apiKey)
            .get()
            .build()

        JarvisHttp.quickClient.newCall(request).execute().use { response ->
            val latency = SystemClock.elapsedRealtime() - startMs
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = when (response.code) {
                    400, 401, 403 -> "Invalid or unauthorized Gemini API key (HTTP ${response.code})."
                    429 -> "Gemini quota/rate limit reached (429)."
                    else -> "Gemini returned HTTP ${response.code}."
                }
                return ValidationResult(false, SecurityManager.sanitizeError(message, apiKey), latency)
            }
            val models = parseGeminiModels(body)
            return ValidationResult(
                isSuccess = true,
                message = "Connected to Google Gemini (${models.size} models available) in ${latency}ms.",
                latencyMs = latency,
                discoveredModels = models.ifEmpty { AiProviderType.GEMINI.suggestedModels }
            )
        }
    }

    private fun validateOllama(rawBaseUrl: String, startMs: Long): ValidationResult {
        val baseUrl = AiProviderClient.normalizeOllamaUrl(rawBaseUrl)
        val request = Request.Builder()
            .url("$baseUrl/api/tags")
            .get()
            .build()

        return try {
            JarvisHttp.quickClient.newCall(request).execute().use { response ->
                val latency = SystemClock.elapsedRealtime() - startMs
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return ValidationResult(
                        false,
                        "Ollama server responded with HTTP ${response.code} at $baseUrl.",
                        latency
                    )
                }
                val models = parseOllamaModels(body)
                if (models.isEmpty()) {
                    ValidationResult(
                        isSuccess = true,
                        message = "Ollama is running at $baseUrl (${latency}ms), but no models are pulled yet.",
                        latencyMs = latency,
                        discoveredModels = AiProviderType.OLLAMA.suggestedModels
                    )
                } else {
                    ValidationResult(
                        isSuccess = true,
                        message = "Ollama online at $baseUrl (${models.size} local models) in ${latency}ms.",
                        latencyMs = latency,
                        discoveredModels = models
                    )
                }
            }
        } catch (e: Exception) {
            val latency = SystemClock.elapsedRealtime() - startMs
            ValidationResult(
                isSuccess = false,
                message = "Cannot reach Ollama at $baseUrl. Ensure Ollama is running (on emulator try http://10.0.2.2:11434, on phone use your PC's LAN IP).",
                latencyMs = latency
            )
        }
    }

    private fun parseOpenAiModels(body: String): List<String> = runCatching {
        val arr = JSONObject(body).optJSONArray("data") ?: return emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val id = arr.optJSONObject(i)?.optString("id").orEmpty()
                if (id.startsWith("gpt-") || id.startsWith("o1") || id.startsWith("o3") || id.startsWith("o4")) {
                    add(id)
                }
            }
        }.sorted()
    }.getOrDefault(emptyList())

    private fun parseGeminiModels(body: String): List<String> = runCatching {
        val arr = JSONObject(body).optJSONArray("models") ?: return emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val methods = obj.optJSONArray("supportedGenerationMethods")
                val supportsGenerate = buildList {
                    if (methods != null) {
                        for (j in 0 until methods.length()) add(methods.optString(j))
                    }
                }.contains("generateContent")
                if (supportsGenerate) {
                    val name = obj.optString("name").removePrefix("models/")
                    if (name.startsWith("gemini-")) add(name)
                }
            }
        }.distinct().sortedDescending()
    }.getOrDefault(emptyList())

    private fun parseOllamaModels(body: String): List<String> = runCatching {
        val arr = JSONObject(body).optJSONArray("models") ?: return emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val name = arr.optJSONObject(i)?.optString("name").orEmpty()
                if (name.isNotBlank()) add(name)
            }
        }.distinct()
    }.getOrDefault(emptyList())
}
