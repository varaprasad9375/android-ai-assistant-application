package com.example.ai

import com.example.security.AiProviderType
import com.example.security.SecurityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AiChatTurn(
    val role: String, // "user" or "assistant"
    val content: String
)

data class AiCompletionResult(
    val text: String,
    val provider: AiProviderType,
    val model: String
)

/**
 * Shared OkHttp client configured with NO header/body logging so API credentials
 * can never appear in Logcat or crash traces.
 */
object JarvisHttp {
    val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    val quickClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()
}

/**
 * Unified multi-provider AI client routing strictly to the user-selected provider host.
 * API keys are passed solely in request headers to their own provider.
 */
class AiProviderClient {

    suspend fun generateReply(
        provider: AiProviderType,
        apiKey: String?,
        ollamaBaseUrl: String,
        model: String,
        systemPrompt: String,
        history: List<AiChatTurn>,
        userPrompt: String
    ): Result<AiCompletionResult> = withContext(Dispatchers.IO) {
        try {
            val cleanModel = model.trim().ifEmpty { provider.defaultModel }
            val replyText = when (provider) {
                AiProviderType.OPENAI -> callOpenAi(
                    apiKey = apiKey?.trim().orEmpty(),
                    model = cleanModel,
                    systemPrompt = systemPrompt,
                    history = history,
                    userPrompt = userPrompt
                )

                AiProviderType.GEMINI -> callGemini(
                    apiKey = apiKey?.trim().orEmpty(),
                    model = cleanModel,
                    systemPrompt = systemPrompt,
                    history = history,
                    userPrompt = userPrompt
                )

                AiProviderType.OLLAMA -> callOllama(
                    baseUrl = ollamaBaseUrl.trim().trimEnd('/').ifEmpty { AiProviderType.DEFAULT_OLLAMA_URL },
                    model = cleanModel,
                    systemPrompt = systemPrompt,
                    history = history,
                    userPrompt = userPrompt
                )
            }
            Result.success(AiCompletionResult(text = replyText.trim(), provider = provider, model = cleanModel))
        } catch (e: Exception) {
            Result.failure(
                IOException(SecurityManager.sanitizeError(e.message, apiKey))
            )
        }
    }

    private fun callOpenAi(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<AiChatTurn>,
        userPrompt: String
    ): String {
        if (apiKey.isBlank()) throw IllegalStateException("OpenAI API key is missing. Configure it in Settings.")

        val messages = JSONArray().apply {
            if (systemPrompt.isNotBlank()) {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
            }
            history.takeLast(14).forEach { turn ->
                put(
                    JSONObject()
                        .put("role", if (turn.role == "assistant") "assistant" else "user")
                        .put("content", turn.content)
                )
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val payload = JSONObject()
            .put("model", model)
            .put("messages", messages)

        val request = Request.Builder()
            .url("https://api.openai.com/v1/chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JarvisHttp.jsonMediaType))
            .build()

        JarvisHttp.client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiMsg = parseErrorMessage(body)
                throw IOException("OpenAI error (${response.code}): ${SecurityManager.sanitizeError(apiMsg, apiKey)}")
            }
            val json = JSONObject(body)
            val choices = json.optJSONArray("choices")
                ?: throw IOException("OpenAI returned no response choices.")
            val content = choices.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            if (content.isBlank()) throw IOException("OpenAI returned an empty response.")
            return content
        }
    }

    private fun callGemini(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<AiChatTurn>,
        userPrompt: String
    ): String {
        if (apiKey.isBlank()) throw IllegalStateException("Gemini API key is missing. Configure it in Settings.")

        val contents = JSONArray().apply {
            history.takeLast(14).forEach { turn ->
                val geminiRole = if (turn.role == "assistant") "model" else "user"
                put(
                    JSONObject()
                        .put("role", geminiRole)
                        .put("parts", JSONArray().put(JSONObject().put("text", turn.content)))
                )
            }
            put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            )
        }

        val payload = JSONObject().apply {
            if (systemPrompt.isNotBlank()) {
                put(
                    "system_instruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
                )
            }
            put("contents", contents)
        }

        val safeModelPath = model.removePrefix("models/")
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$safeModelPath:generateContent")
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JarvisHttp.jsonMediaType))
            .build()

        JarvisHttp.client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiMsg = parseErrorMessage(body)
                throw IOException("Gemini error (${response.code}): ${SecurityManager.sanitizeError(apiMsg, apiKey)}")
            }
            val json = JSONObject(body)
            val candidates = json.optJSONArray("candidates")
                ?: throw IOException("Gemini returned no candidates.")
            val parts = candidates.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
            val sb = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val t = parts.optJSONObject(i)?.optString("text").orEmpty()
                    if (t.isNotEmpty()) {
                        if (sb.isNotEmpty()) sb.append("\n")
                        sb.append(t)
                    }
                }
            }
            if (sb.isBlank()) throw IOException("Gemini returned an empty response.")
            return sb.toString()
        }
    }

    private fun callOllama(
        baseUrl: String,
        model: String,
        systemPrompt: String,
        history: List<AiChatTurn>,
        userPrompt: String
    ): String {
        val normalizedUrl = normalizeOllamaUrl(baseUrl)
        val messages = JSONArray().apply {
            if (systemPrompt.isNotBlank()) {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
            }
            history.takeLast(12).forEach { turn ->
                put(
                    JSONObject()
                        .put("role", if (turn.role == "assistant") "assistant" else "user")
                        .put("content", turn.content)
                )
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val payload = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("stream", false)

        val request = Request.Builder()
            .url("$normalizedUrl/api/chat")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JarvisHttp.jsonMediaType))
            .build()

        JarvisHttp.client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiMsg = parseErrorMessage(body)
                throw IOException("Ollama error (${response.code}): ${SecurityManager.sanitizeError(apiMsg)}")
            }
            val json = JSONObject(body)
            val content = json.optJSONObject("message")?.optString("content").orEmpty()
            if (content.isBlank()) {
                throw IOException("Ollama returned an empty response. Ensure model '$model' is pulled.")
            }
            return content
        }
    }

    private fun parseErrorMessage(body: String): String {
        if (body.isBlank()) return "Request failed with an empty error response."
        return runCatching {
            val json = JSONObject(body)
            when {
                json.has("error") -> {
                    val err = json.get("error")
                    if (err is JSONObject) err.optString("message", body)
                    else err.toString()
                }
                json.has("message") -> json.optString("message", body)
                else -> body.take(180)
            }
        }.getOrElse { body.take(180) }
    }

    companion object {
        fun normalizeOllamaUrl(raw: String): String {
            var trimmed = raw.trim().trimEnd('/')
            if (trimmed.isEmpty()) return AiProviderType.DEFAULT_OLLAMA_URL
            if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                trimmed = "http://$trimmed"
            }
            return trimmed
        }
    }
}
