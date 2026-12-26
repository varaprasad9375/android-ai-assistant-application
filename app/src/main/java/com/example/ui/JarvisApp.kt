package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.HudBackground
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HudHomeScreen
import com.example.ui.screens.MemoryToolsScreen
import com.example.ui.screens.PdfAssistantScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SetupWizardScreen
import com.example.ui.state.JarvisMainViewModel
import com.example.ui.state.SetupSettingsViewModel
import kotlinx.coroutines.launch

enum class JarvisTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HUD("hud", "HUD", Icons.Filled.RadioButtonChecked, Icons.Outlined.RadioButtonUnchecked),
    CHAT("chat", "Chat", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    DOCS("docs", "Docs", Icons.Filled.Description, Icons.Outlined.Description),
    MEMORY("memory", "Memory", Icons.Filled.Psychology, Icons.Outlined.Psychology),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun JarvisApp(
    setupViewModel: SetupSettingsViewModel,
    mainViewModel: JarvisMainViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settingsState by setupViewModel.settingsState.collectAsStateWithLifecycle()
    val editorState by setupViewModel.editor.collectAsStateWithLifecycle()

    val conversations by mainViewModel.conversations.collectAsStateWithLifecycle()
    val messages by mainViewModel.messages.collectAsStateWithLifecycle()
    val memories by mainViewModel.memories.collectAsStateWithLifecycle()
    val documents by mainViewModel.documents.collectAsStateWithLifecycle()
    val notes by mainViewModel.notes.collectAsStateWithLifecycle()
    val tasks by mainViewModel.tasks.collectAsStateWithLifecycle()
    val reminders by mainViewModel.reminders.collectAsStateWithLifecycle()

    val chatState by mainViewModel.chatState.collectAsStateWithLifecycle()
    val pdfState by mainViewModel.pdfState.collectAsStateWithLifecycle()
    val weatherState by mainViewModel.weatherState.collectAsStateWithLifecycle()
    val searchState by mainViewModel.searchState.collectAsStateWithLifecycle()
    val voiceState by mainViewModel.voiceState.collectAsStateWithLifecycle()
    val rmsLevel by mainViewModel.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by mainViewModel.partialTranscript.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(JarvisTab.HUD) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            mainViewModel.startVoiceCommand()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Microphone permission denied. You can still type commands in Chat.")
            }
        }
    }

    val triggerVoice: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            mainViewModel.startVoiceCommand()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(chatState.snackMessage) {
        chatState.snackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearSnackMessage()
        }
    }

    // Strict First-Time Setup Gate: block AI features until a provider is configured
    if (!settingsState.isAiReady) {
        SetupWizardScreen(
            settingsState = settingsState,
            editor = editorState,
            onSelectProvider = setupViewModel::selectProvider,
            onApiKeyChanged = setupViewModel::onApiKeyChanged,
            onOllamaUrlChanged = setupViewModel::onOllamaUrlChanged,
            onModelSelected = setupViewModel::onModelSelected,
            onBeginChangeKey = setupViewModel::beginChangeKey,
            onCancelChangeKey = setupViewModel::cancelChangeKey,
            onRemoveProvider = setupViewModel::removeProvider,
            onTestConnection = setupViewModel::testConnection,
            onRequestSave = { setupViewModel.requestSave(setActive = true) },
            onConfirmSaveUnverified = { setupViewModel.confirmSaveUnverified(setActive = true) },
            onDismissUnverifiedDialog = setupViewModel::dismissUnverifiedDialog
        )
        return
    }

    // Return to HUD when pressing back from a secondary tab
    BackHandler(enabled = currentTab != JarvisTab.HUD) {
        currentTab = JarvisTab.HUD
    }

    HudBackground(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            JarvisTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            JarvisTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                            when (tab) {
                                JarvisTab.HUD -> HudHomeScreen(
                                    settingsState = settingsState,
                                    voiceState = voiceState,
                                    rmsLevel = rmsLevel,
                                    partialTranscript = partialTranscript,
                                    lastVoiceReply = chatState.lastVoiceReply,
                                    lastVoiceError = chatState.lastVoiceError,
                                    weatherState = weatherState,
                                    searchState = searchState,
                                    openTasksCount = tasks.count { !it.isCompleted },
                                    pendingRemindersCount = reminders.count { !it.isTriggered },
                                    memoriesCount = memories.size,
                                    onCoreTap = triggerVoice,
                                    onRefreshWeather = mainViewModel::refreshWeather,
                                    onRunWebSearch = mainViewModel::runWebSearch,
                                    onNavigateToChat = { currentTab = JarvisTab.CHAT },
                                    onNavigateToDocs = { currentTab = JarvisTab.DOCS },
                                    onNavigateToMemory = { currentTab = JarvisTab.MEMORY },
                                    onNavigateToSettings = { currentTab = JarvisTab.SETTINGS }
                                )

                                JarvisTab.CHAT -> ChatScreen(
                                    settingsState = settingsState,
                                    chatState = chatState,
                                    conversations = conversations,
                                    messages = messages,
                                    onSendMessage = { mainViewModel.sendChatMessage(it, forceVoicePlayback = false) },
                                    onStartVoiceInput = triggerVoice,
                                    onSpeakText = { mainViewModel.voiceEngine.speak(it) },
                                    onToggleWebSearch = mainViewModel::toggleWebSearchInChat,
                                    onSwitchProvider = setupViewModel::switchActiveProvider,
                                    onSelectConversation = mainViewModel::selectConversation,
                                    onNewConversation = mainViewModel::startNewConversation,
                                    onDeleteConversation = mainViewModel::deleteConversation
                                )

                                JarvisTab.DOCS -> PdfAssistantScreen(
                                    documents = documents,
                                    pdfState = pdfState,
                                    onImportPdf = mainViewModel::importPdf,
                                    onSelectDocument = mainViewModel::selectDocument,
                                    onDeleteDocument = mainViewModel::deleteDocument,
                                    onSummarize = mainViewModel::summarizeDocument,
                                    onAskQuestion = mainViewModel::askDocument
                                )

                                JarvisTab.MEMORY -> MemoryToolsScreen(
                                    memories = memories,
                                    notes = notes,
                                    tasks = tasks,
                                    reminders = reminders,
                                    onAddMemory = mainViewModel::addMemory,
                                    onUpdateMemory = mainViewModel::updateMemory,
                                    onDeleteMemory = mainViewModel::deleteMemory,
                                    onAddNote = mainViewModel::addNote,
                                    onUpdateNote = mainViewModel::updateNote,
                                    onDeleteNote = mainViewModel::deleteNote,
                                    onAddTask = mainViewModel::addTask,
                                    onToggleTask = mainViewModel::toggleTask,
                                    onDeleteTask = mainViewModel::deleteTask,
                                    onAddReminder = mainViewModel::addReminder,
                                    onDeleteReminder = mainViewModel::deleteReminder
                                )

                                JarvisTab.SETTINGS -> SettingsScreen(
                                    settingsState = settingsState,
                                    editor = editorState,
                                    onSelectProvider = setupViewModel::selectProvider,
                                    onSwitchActiveProvider = setupViewModel::switchActiveProvider,
                                    onApiKeyChanged = setupViewModel::onApiKeyChanged,
                                    onOllamaUrlChanged = setupViewModel::onOllamaUrlChanged,
                                    onModelSelected = setupViewModel::onModelSelected,
                                    onBeginChangeKey = setupViewModel::beginChangeKey,
                                    onCancelChangeKey = setupViewModel::cancelChangeKey,
                                    onRemoveProvider = setupViewModel::removeProvider,
                                    onTestConnection = setupViewModel::testConnection,
                                    onRequestSave = { setupViewModel.requestSave(setActive = true) },
                                    onConfirmSaveUnverified = { setupViewModel.confirmSaveUnverified(setActive = true) },
                                    onDismissUnverifiedDialog = setupViewModel::dismissUnverifiedDialog,
                                    onToggleVoiceOutput = setupViewModel::setVoiceOutputEnabled,
                                    onToggleContinuousVoice = setupViewModel::setContinuousConversation,
                                    onSaveWeatherCity = { city ->
                                        setupViewModel.setWeatherCity(city)
                                        mainViewModel.refreshWeather(city)
                                        scope.launch { snackbarHostState.showSnackbar("Weather city updated.") }
                                    },
                                    onSavePersona = { persona ->
                                        setupViewModel.setAssistantPersona(persona)
                                        scope.launch { snackbarHostState.showSnackbar("Assistant persona saved.") }
                                    },
                                    onReopenWizard = setupViewModel::reopenSetupWizard,
                                    onDismissBanner = setupViewModel::clearStatusBanner,
                                    onShortcutResult = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
