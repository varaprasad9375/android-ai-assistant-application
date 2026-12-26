package com.example.ui.state

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiChatTurn
import com.example.ai.AiProviderClient
import com.example.ai.WeatherService
import com.example.ai.WeatherSnapshot
import com.example.ai.WebSearchResult
import com.example.ai.WebSearchService
import com.example.data.ChatMessageEntity
import com.example.data.ConversationEntity
import com.example.data.JarvisRepository
import com.example.data.MemoryEntity
import com.example.data.NoteEntity
import com.example.data.PdfDocumentEntity
import com.example.data.ReminderEntity
import com.example.data.TaskEntity
import com.example.security.AiProviderType
import com.example.security.SettingsManager
import com.example.services.CoreVoiceState
import com.example.services.PdfTextExtractor
import com.example.services.ReminderReceiver
import com.example.services.VoiceAssistantEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class ChatUiState(
    val activeConversationId: Long? = null,
    val isSending: Boolean = false,
    val webSearchEnabled: Boolean = false,
    val lastVoiceReply: String = "",
    val lastVoiceError: String? = null,
    val snackMessage: String? = null
)

data class PdfUiState(
    val selectedDocumentId: Long? = null,
    val isImporting: Boolean = false,
    val isProcessingAi: Boolean = false,
    val qaAnswer: String? = null,
    val qaQuestion: String = "",
    val error: String? = null
)

data class WeatherUiState(
    val isLoading: Boolean = false,
    val snapshot: WeatherSnapshot? = null,
    val error: String? = null
)

data class SearchUiState(
    val isSearching: Boolean = false,
    val query: String = "",
    val results: List<WebSearchResult> = emptyList(),
    val summary: String? = null,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class JarvisMainViewModel(
    private val appContext: Context,
    private val repository: JarvisRepository,
    private val settingsManager: SettingsManager,
    private val aiClient: AiProviderClient,
    private val webSearchService: WebSearchService,
    private val weatherService: WeatherService,
    private val pdfExtractor: PdfTextExtractor,
    val voiceEngine: VoiceAssistantEngine
) : ViewModel() {

    val conversations: StateFlow<List<ConversationEntity>> = repository.conversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<MemoryEntity>> = repository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val documents: StateFlow<List<PdfDocumentEntity>> = repository.documents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = repository.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _chatState = MutableStateFlow(ChatUiState())
    val chatState: StateFlow<ChatUiState> = _chatState.asStateFlow()

    private val _activeConversationId = MutableStateFlow<Long?>(null)
    val messages: StateFlow<List<ChatMessageEntity>> = _activeConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pdfState = MutableStateFlow(PdfUiState())
    val pdfState: StateFlow<PdfUiState> = _pdfState.asStateFlow()

    private val _weatherState = MutableStateFlow(WeatherUiState())
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    val voiceState: StateFlow<CoreVoiceState> = voiceEngine.voiceState
    val rmsLevel: StateFlow<Float> = voiceEngine.rmsLevel
    val partialTranscript: StateFlow<String> = voiceEngine.partialTranscript

    init {
        refreshWeather(settingsManager.state.value.weatherCity)
    }

    fun selectConversation(id: Long?) {
        _activeConversationId.value = id
        _chatState.value = _chatState.value.copy(activeConversationId = id)
    }

    fun startNewConversation() {
        _activeConversationId.value = null
        _chatState.value = _chatState.value.copy(activeConversationId = null)
    }

    fun deleteConversation(id: Long) {
        viewModelScope.launch {
            repository.deleteConversation(id)
            if (_activeConversationId.value == id) {
                startNewConversation()
            }
        }
    }

    fun toggleWebSearchInChat() {
        _chatState.value = _chatState.value.copy(webSearchEnabled = !_chatState.value.webSearchEnabled)
    }

    fun clearSnackMessage() {
        _chatState.value = _chatState.value.copy(snackMessage = null, lastVoiceError = null)
    }

    fun sendChatMessage(rawPrompt: String, forceVoicePlayback: Boolean = false) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _chatState.value.isSending) return

        val settings = settingsManager.state.value
        val activeProvider = settings.activeProvider
        val activeConfig = settings.activeConfig
        if (activeConfig == null || !activeConfig.isConfigured) {
            _chatState.value = _chatState.value.copy(
                snackMessage = "Configure an AI provider in Settings first."
            )
            voiceEngine.setIdle()
            return
        }

        val useWebSearch = _chatState.value.webSearchEnabled

        viewModelScope.launch {
            _chatState.value = _chatState.value.copy(isSending = true, lastVoiceError = null)
            voiceEngine.setThinking()

            val convId = _activeConversationId.value ?: repository.createConversation(
                title = prompt.take(36),
                provider = activeProvider.displayName,
                model = activeConfig.selectedModel
            ).also {
                _activeConversationId.value = it
                _chatState.value = _chatState.value.copy(activeConversationId = it)
            }

            repository.addMessage(
                ChatMessageEntity(
                    conversationId = convId,
                    role = "user",
                    content = prompt
                )
            )

            val recentTurns = repository.getRecentMessages(convId, limit = 12)
                .dropLast(1)
                .filter { !it.isError }
                .map { AiChatTurn(it.role, it.content) }

            val topMemories = repository.getTopMemories(12)
            val memoryBlock = if (topMemories.isNotEmpty()) {
                "\n\nLong-term user memories:\n" + topMemories.joinToString("\n") { "- [${it.category}] ${it.content}" }
            } else ""

            var sourcesJson = ""
            var searchContext = ""
            if (useWebSearch) {
                val results = webSearchService.search(prompt).getOrDefault(emptyList())
                if (results.isNotEmpty()) {
                    sourcesJson = encodeSources(results)
                    searchContext = "\n\nLive web search results (cite sources cleanly when relevant):\n" +
                        results.joinToString("\n") { "• ${it.title} (${it.source}): ${it.snippet} [${it.url}]" }
                }
            }

            val fullSystemPrompt = settings.assistantPersona + memoryBlock + searchContext
            val decryptedKey = if (activeProvider.requiresApiKey) {
                settingsManager.getDecryptedKeyForActiveOr(activeProvider)
            } else null

            val result = aiClient.generateReply(
                provider = activeProvider,
                apiKey = decryptedKey,
                ollamaBaseUrl = activeConfig.ollamaBaseUrl,
                model = activeConfig.selectedModel,
                systemPrompt = fullSystemPrompt,
                history = recentTurns,
                userPrompt = prompt
            )

            result.fold(
                onSuccess = { completion ->
                    repository.addMessage(
                        ChatMessageEntity(
                            conversationId = convId,
                            role = "assistant",
                            content = completion.text,
                            providerLabel = "${completion.provider.displayName} • ${completion.model}",
                            sourcesJson = sourcesJson
                        )
                    )
                    repository.touchConversation(convId, completion.provider.displayName, completion.model)
                    _chatState.value = _chatState.value.copy(
                        isSending = false,
                        lastVoiceReply = completion.text
                    )
                    if (forceVoicePlayback || settings.voiceOutputEnabled) {
                        if (forceVoicePlayback) {
                            voiceEngine.speak(completion.text) {
                                if (settingsManager.state.value.continuousConversation) {
                                    startVoiceCommand()
                                }
                            }
                        } else {
                            voiceEngine.setIdle()
                        }
                    } else {
                        voiceEngine.setIdle()
                    }
                },
                onFailure = { err ->
                    val safeMsg = err.message ?: "Request failed."
                    repository.addMessage(
                        ChatMessageEntity(
                            conversationId = convId,
                            role = "assistant",
                            content = safeMsg,
                            providerLabel = activeProvider.displayName,
                            isError = true
                        )
                    )
                    _chatState.value = _chatState.value.copy(
                        isSending = false,
                        lastVoiceError = safeMsg,
                        snackMessage = safeMsg
                    )
                    voiceEngine.setIdle()
                }
            )
        }
    }

    fun startVoiceCommand() {
        val current = voiceEngine.voiceState.value
        if (current == CoreVoiceState.LISTENING) {
            voiceEngine.stopListening()
            return
        }
        if (current == CoreVoiceState.SPEAKING) {
            voiceEngine.stopSpeaking()
            return
        }
        voiceEngine.startListening(
            onResult = { transcript ->
                sendChatMessage(transcript, forceVoicePlayback = true)
            },
            onError = { err ->
                _chatState.value = _chatState.value.copy(lastVoiceError = err)
            }
        )
    }

    // --- Weather ---
    fun refreshWeather(city: String) {
        _weatherState.value = _weatherState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            weatherService.fetchWeatherForCity(city).fold(
                onSuccess = { snap ->
                    settingsManager.setWeatherCity(city)
                    _weatherState.value = WeatherUiState(isLoading = false, snapshot = snap)
                },
                onFailure = { err ->
                    _weatherState.value = _weatherState.value.copy(
                        isLoading = false,
                        error = err.message ?: "Weather unavailable."
                    )
                }
            )
        }
    }

    // --- Web Search Sheet ---
    fun runWebSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        _searchState.value = SearchUiState(isSearching = true, query = clean)
        viewModelScope.launch {
            val results = webSearchService.search(clean).getOrDefault(emptyList())
            if (results.isEmpty()) {
                _searchState.value = SearchUiState(
                    isSearching = false,
                    query = clean,
                    error = "No search results found for '$clean'."
                )
                return@launch
            }
            val settings = settingsManager.state.value
            val cfg = settings.activeConfig
            var summary: String? = null
            if (cfg != null && cfg.isConfigured) {
                val context = results.joinToString("\n") { "- ${it.title} (${it.source}): ${it.snippet}" }
                val key = if (settings.activeProvider.requiresApiKey) {
                    settingsManager.getDecryptedKeyForActiveOr(settings.activeProvider)
                } else null
                aiClient.generateReply(
                    provider = settings.activeProvider,
                    apiKey = key,
                    ollamaBaseUrl = cfg.ollamaBaseUrl,
                    model = cfg.selectedModel,
                    systemPrompt = "Summarize these live web search results clearly in 3-5 bullet points with factual precision.",
                    history = emptyList(),
                    userPrompt = "Query: $clean\n\nResults:\n$context"
                ).onSuccess { summary = it.text }
            }
            _searchState.value = SearchUiState(
                isSearching = false,
                query = clean,
                results = results,
                summary = summary
            )
        }
    }

    // --- PDF Assistant ---
    fun importPdf(uri: Uri) {
        _pdfState.value = _pdfState.value.copy(isImporting = true, error = null)
        viewModelScope.launch {
            pdfExtractor.extractFromUri(uri).fold(
                onSuccess = { extracted ->
                    val newId = repository.addDocument(
                        PdfDocumentEntity(
                            title = extracted.title,
                            fileSizeBytes = extracted.fileSizeBytes,
                            pageCount = extracted.pageCount,
                            extractedText = extracted.text
                        )
                    )
                    _pdfState.value = _pdfState.value.copy(
                        isImporting = false,
                        selectedDocumentId = newId,
                        qaAnswer = null,
                        error = null
                    )
                },
                onFailure = { err ->
                    _pdfState.value = _pdfState.value.copy(
                        isImporting = false,
                        error = err.message ?: "Failed to import PDF."
                    )
                }
            )
        }
    }

    fun selectDocument(id: Long?) {
        _pdfState.value = _pdfState.value.copy(selectedDocumentId = id, qaAnswer = null, error = null)
    }

    fun deleteDocument(doc: PdfDocumentEntity) {
        viewModelScope.launch {
            repository.deleteDocument(doc)
            if (_pdfState.value.selectedDocumentId == doc.id) {
                _pdfState.value = _pdfState.value.copy(selectedDocumentId = null, qaAnswer = null)
            }
        }
    }

    fun summarizeDocument(doc: PdfDocumentEntity) {
        runDocumentPrompt(
            doc = doc,
            prompt = "Provide a clear executive summary of this document with key bullet points, major takeaways, and any action items.",
            saveAsSummary = true
        )
    }

    fun askDocument(doc: PdfDocumentEntity, question: String) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        _pdfState.value = _pdfState.value.copy(qaQuestion = clean)
        runDocumentPrompt(
            doc = doc,
            prompt = "Answer the user's question strictly using the document content below. If the document does not contain the answer, say so clearly.\n\nQuestion: $clean",
            saveAsSummary = false
        )
    }

    private fun runDocumentPrompt(doc: PdfDocumentEntity, prompt: String, saveAsSummary: Boolean) {
        val settings = settingsManager.state.value
        val cfg = settings.activeConfig
        if (cfg == null || !cfg.isConfigured) {
            _pdfState.value = _pdfState.value.copy(error = "Configure an AI provider in Settings first.")
            return
        }
        _pdfState.value = _pdfState.value.copy(isProcessingAi = true, error = null)
        viewModelScope.launch {
            val key = if (settings.activeProvider.requiresApiKey) {
                settingsManager.getDecryptedKeyForActiveOr(settings.activeProvider)
            } else null
            val excerpt = doc.extractedText.take(18_000)
            aiClient.generateReply(
                provider = settings.activeProvider,
                apiKey = key,
                ollamaBaseUrl = cfg.ollamaBaseUrl,
                model = cfg.selectedModel,
                systemPrompt = "You are JARVIS PDF Assistant. Analyze the provided document accurately and concisely.",
                history = emptyList(),
                userPrompt = "$prompt\n\n--- DOCUMENT: ${doc.title} ---\n$excerpt"
            ).fold(
                onSuccess = { reply ->
                    if (saveAsSummary) {
                        repository.updateDocumentSummary(doc.id, reply.text)
                    } else {
                        _pdfState.value = _pdfState.value.copy(qaAnswer = reply.text)
                    }
                    _pdfState.value = _pdfState.value.copy(isProcessingAi = false)
                },
                onFailure = { err ->
                    _pdfState.value = _pdfState.value.copy(
                        isProcessingAi = false,
                        error = err.message ?: "AI analysis failed."
                    )
                }
            )
        }
    }

    // --- Memory / Notes / Tasks / Reminders ---
    fun addMemory(category: String, content: String, importance: Int = 2) {
        if (content.isBlank()) return
        viewModelScope.launch { repository.addMemory(category, content, importance) }
    }

    fun updateMemory(memory: MemoryEntity, newContent: String, newCategory: String) {
        if (newContent.isBlank()) return
        viewModelScope.launch {
            repository.updateMemory(memory.copy(content = newContent.trim(), category = newCategory))
        }
    }

    fun deleteMemory(memory: MemoryEntity) {
        viewModelScope.launch { repository.deleteMemory(memory) }
    }

    fun addNote(title: String, body: String, category: String) {
        if (title.isBlank() && body.isBlank()) return
        viewModelScope.launch {
            repository.addNote(title.ifBlank { "Untitled Note" }, body, category)
        }
    }

    fun updateNote(note: NoteEntity, title: String, body: String, category: String) {
        viewModelScope.launch {
            repository.updateNote(note.copy(title = title.ifBlank { "Untitled Note" }, body = body, category = category))
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch { repository.deleteNote(note) }
    }

    fun addTask(title: String, priority: String) {
        if (title.isBlank()) return
        viewModelScope.launch { repository.addTask(title, priority) }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch { repository.toggleTask(task) }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch { repository.deleteTask(task) }
    }

    fun addReminder(title: String, delayMinutes: Int) {
        if (title.isBlank()) return
        val triggerAt = System.currentTimeMillis() + delayMinutes.coerceAtLeast(1) * 60_000L
        viewModelScope.launch {
            val id = repository.addReminder(title, triggerAt)
            ReminderReceiver.schedule(appContext, id, title.trim(), triggerAt)
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            ReminderReceiver.cancel(appContext, reminder.id)
            repository.deleteReminder(reminder)
        }
    }

    companion object {
        fun encodeSources(results: List<WebSearchResult>): String {
            val arr = JSONArray()
            results.forEach { r ->
                arr.put(
                    JSONObject()
                        .put("title", r.title)
                        .put("snippet", r.snippet)
                        .put("url", r.url)
                        .put("source", r.source)
                )
            }
            return arr.toString()
        }

        fun decodeSources(json: String): List<WebSearchResult> {
            if (json.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            WebSearchResult(
                                title = obj.optString("title"),
                                snippet = obj.optString("snippet"),
                                url = obj.optString("url"),
                                source = obj.optString("source")
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }

    class Factory(
        private val appContext: Context,
        private val repository: JarvisRepository,
        private val settingsManager: SettingsManager,
        private val aiClient: AiProviderClient,
        private val webSearchService: WebSearchService,
        private val weatherService: WeatherService,
        private val pdfExtractor: PdfTextExtractor,
        private val voiceEngine: VoiceAssistantEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return JarvisMainViewModel(
                appContext,
                repository,
                settingsManager,
                aiClient,
                webSearchService,
                weatherService,
                pdfExtractor,
                voiceEngine
            ) as T
        }
    }
}
