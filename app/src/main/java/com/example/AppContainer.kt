package com.example

import android.content.Context
import com.example.ai.AiProviderClient
import com.example.ai.ApiValidator
import com.example.ai.WeatherService
import com.example.ai.WebSearchService
import com.example.data.JarvisDatabase
import com.example.data.JarvisRepository
import com.example.security.SecurityManager
import com.example.security.SettingsManager
import com.example.services.PdfTextExtractor
import com.example.services.VoiceAssistantEngine

/**
 * Manual dependency container keeping all JARVIS subsystems decoupled and testable.
 */
class AppContainer(context: Context) {
    val securityManager = SecurityManager(context)
    val settingsManager = SettingsManager(context, securityManager)
    val aiProviderClient = AiProviderClient()
    val apiValidator = ApiValidator()
    val webSearchService = WebSearchService()
    val weatherService = WeatherService()
    val database = JarvisDatabase.getInstance(context)
    val repository = JarvisRepository(database.jarvisDao())
    val pdfTextExtractor = PdfTextExtractor(context)
    val voiceEngine = VoiceAssistantEngine(context)
}
