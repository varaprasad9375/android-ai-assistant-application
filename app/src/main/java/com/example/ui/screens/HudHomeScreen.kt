package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.security.JarvisSettingsState
import com.example.security.ValidationStatus
import com.example.services.CoreVoiceState
import com.example.services.DeviceShortcutLauncher
import com.example.ui.components.HolographicCore
import com.example.ui.components.HudCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.components.VoiceWaveformBars
import com.example.ui.state.SearchUiState
import com.example.ui.state.WeatherUiState
import com.example.ui.theme.JarvisThemeExtras
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HudHomeScreen(
    settingsState: JarvisSettingsState,
    voiceState: CoreVoiceState,
    rmsLevel: Float,
    partialTranscript: String,
    lastVoiceReply: String,
    lastVoiceError: String?,
    weatherState: WeatherUiState,
    searchState: SearchUiState,
    openTasksCount: Int,
    pendingRemindersCount: Int,
    memoriesCount: Int,
    onCoreTap: () -> Unit,
    onRefreshWeather: (String) -> Unit,
    onRunWebSearch: (String) -> Unit,
    onNavigateToChat: () -> Unit,
    onNavigateToDocs: () -> Unit,
    onNavigateToMemory: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val context = LocalContext.current
    val extended = JarvisThemeExtras.colors
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var searchQueryInput by remember { mutableStateOf(searchState.query) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_jarvis_banner_1798274765709)
    } else null

    val statusText = when (voiceState) {
        CoreVoiceState.IDLE -> "SYSTEMS NOMINAL · TAP CORE TO SPEAK"
        CoreVoiceState.LISTENING -> "LISTENING FOR COMMAND…"
        CoreVoiceState.THINKING -> "PROCESSING NEURAL QUERY…"
        CoreVoiceState.SPEAKING -> "VOCAL OUTPUT ACTIVE · TAP TO STOP"
        CoreVoiceState.ERROR -> "AUDIO SUBSYSTEM ERROR"
    }
    val statusColor = when (voiceState) {
        CoreVoiceState.LISTENING -> extended.success
        CoreVoiceState.THINKING -> extended.warning
        CoreVoiceState.ERROR -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Telemetry Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "J.A.R.V.I.S.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${dateFormat.format(Date(currentTime))} · ${timeFormat.format(Date(currentTime))}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val cfg = settingsState.activeConfig
                HudStatusPill(
                    label = "${settingsState.activeProvider.displayName.uppercase()}",
                    dotColor = when (cfg?.validationStatus) {
                        ValidationStatus.VERIFIED -> extended.success
                        ValidationStatus.UNVERIFIED -> extended.warning
                        else -> MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier.clickable(onClick = onNavigateToSettings)
                )
            }

            // Center Holographic AI Core Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_jarvis_banner_1798274765709,
                    contentDescription = "Holographic ambient grid",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.32f)
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, extended.hudBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HudStatusPill(label = statusText, dotColor = statusColor)
                        Spacer(modifier = Modifier.height(16.dp))
                        HolographicCore(
                            voiceState = voiceState,
                            rmsLevel = rmsLevel,
                            coreSize = 212.dp,
                            onClick = onCoreTap
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        VoiceWaveformBars(voiceState = voiceState, rmsLevel = rmsLevel)

                        AnimatedVisibility(visible = partialTranscript.isNotBlank()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "“$partialTranscript”",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        AnimatedVisibility(visible = !lastVoiceError.isNullOrBlank()) {
                            lastVoiceError?.let { err ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onCoreTap,
                                modifier = Modifier.testTag("hud_voice_button")
                            ) {
                                Icon(Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (voiceState == CoreVoiceState.LISTENING) "Stop" else "Speak")
                            }
                            OutlinedButton(
                                onClick = onNavigateToChat,
                                modifier = Modifier.testTag("hud_open_chat_button")
                            ) {
                                Text("Open Chat")
                            }
                        }
                    }
                }
            }

            if (lastVoiceReply.isNotBlank()) {
                HudCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
                    HudSectionHeader(title = "Latest Briefing")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = lastVoiceReply,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Quick Actions Row
            HudSectionHeader(title = "Command Modules")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickCommandTile(
                    icon = Icons.Outlined.Search,
                    label = "Web Search",
                    onClick = { showSearchSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_web_search")
                )
                QuickCommandTile(
                    icon = Icons.Outlined.Description,
                    label = "Ask PDF",
                    onClick = onNavigateToDocs,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_ask_pdf")
                )
                QuickCommandTile(
                    icon = Icons.Outlined.NotificationsActive,
                    label = "Memory",
                    onClick = onNavigateToMemory,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_memory")
                )
            }

            // Status counters strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCounterCard(
                    label = "Open Tasks",
                    value = "$openTasksCount",
                    icon = Icons.Outlined.CheckCircleOutline,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToMemory
                )
                StatCounterCard(
                    label = "Reminders",
                    value = "$pendingRemindersCount",
                    icon = Icons.Outlined.NotificationsActive,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToMemory
                )
                StatCounterCard(
                    label = "Memories",
                    value = "$memoriesCount",
                    icon = Icons.Outlined.Mic,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToMemory
                )
            }

            // Live Weather Card (Open-Meteo)
            HudCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.WbSunny,
                            contentDescription = "Weather",
                            tint = extended.warning,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = weatherState.snapshot?.city ?: settingsState.weatherCity,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { onRefreshWeather(settingsState.weatherCity) },
                        enabled = !weatherState.isLoading,
                        modifier = Modifier.testTag("refresh_weather_button")
                    ) {
                        if (weatherState.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh weather")
                        }
                    }
                }
                val snap = weatherState.snapshot
                if (snap != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "${snap.temperatureC.roundToInt()}°C",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${snap.conditionLabel} · Feels like ${snap.feelsLikeC.roundToInt()}°C",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.WaterDrop, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(4.dp))
                                Text("${snap.humidityPercent}%", style = MaterialTheme.typography.labelMedium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Air, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(4.dp))
                                Text("${snap.windKmh.roundToInt()} km/h", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                } else if (weatherState.error != null) {
                    Text(
                        text = weatherState.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(
                        text = "Loading live forecast from Open-Meteo…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showSearchSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSearchSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HudSectionHeader(title = "Live Web Search", icon = Icons.Outlined.Search)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQueryInput,
                        onValueChange = { searchQueryInput = it },
                        placeholder = { Text("Ask anything current…") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("web_search_input")
                    )
                    Button(
                        onClick = { onRunWebSearch(searchQueryInput) },
                        enabled = !searchState.isSearching,
                        modifier = Modifier.testTag("web_search_go_button")
                    ) {
                        Text("Go")
                    }
                }
                if (searchState.isSearching) {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                searchState.error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                searchState.summary?.let { summary ->
                    HudCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) {
                        Text("AI Summary", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(summary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                searchState.results.forEach { res ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, extended.hudBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { DeviceShortcutLauncher.openExternalUrl(context, res.url) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = res.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = "Open source link",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = res.snippet,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = res.source,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun QuickCommandTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, JarvisThemeExtras.colors.hudBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatCounterCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, JarvisThemeExtras.colors.hudBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
