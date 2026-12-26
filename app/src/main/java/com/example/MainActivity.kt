package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ui.JarvisApp
import com.example.ui.state.JarvisMainViewModel
import com.example.ui.state.SetupSettingsViewModel
import com.example.ui.theme.JarvisTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val container = (application as JarvisApplication).container
        val setupViewModel = ViewModelProvider(
            this,
            SetupSettingsViewModel.Factory(
                settingsManager = container.settingsManager,
                apiValidator = container.apiValidator
            )
        )[SetupSettingsViewModel::class.java]

        val mainViewModel = ViewModelProvider(
            this,
            JarvisMainViewModel.Factory(
                appContext = applicationContext,
                repository = container.repository,
                settingsManager = container.settingsManager,
                aiClient = container.aiProviderClient,
                webSearchService = container.webSearchService,
                weatherService = container.weatherService,
                pdfExtractor = container.pdfTextExtractor,
                voiceEngine = container.voiceEngine
            )
        )[JarvisMainViewModel::class.java]

        setContent {
            JarvisTheme {
                JarvisApp(
                    setupViewModel = setupViewModel,
                    mainViewModel = mainViewModel
                )
            }
        }
    }
}
