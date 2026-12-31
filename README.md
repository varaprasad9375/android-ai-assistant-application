# JARVIS – Personal AI Assistant 🤖

<p align="center">
  <strong>Your Personal AI Assistant for Android</strong><br>
  Intelligent • Secure • Voice Enabled • AI Powered
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-green?logo=android" />
  <img src="https://img.shields.io/badge/Language-Kotlin-purple?logo=kotlin" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-blue" />
  <img src="https://img.shields.io/badge/Build-Gradle-orange?logo=gradle" />
  <img src="https://img.shields.io/badge/Status-In%20Development-yellow" />
</p>

---

## 📌 About the Project

**JARVIS (Just A Rather Very Intelligent System)** is an AI-powered personal assistant application for Android, inspired by the intelligent assistant from Iron Man.

The goal of this project is to create a smart, interactive, and customizable AI assistant that helps users communicate with AI, manage everyday tasks, interact through voice, analyze documents, and access useful information.

JARVIS is designed with a futuristic interface, intelligent AI integration, and a modular architecture that supports future improvements.

Users will be able to configure their own AI provider and use their personal API credentials rather than depending on a developer's API key.

## ✨ Key Features

### 1. AI Chat Assistant
- Intelligent AI-powered conversations.
- Context-aware responses.
- Conversation history.
- Multiple AI provider support.
- Customizable AI settings.

### 2. AI Provider Configuration
Choose your preferred AI provider:

| Provider | Description |
|---|---|
| OpenAI | Cloud-based AI models |
| Google Gemini | Google's generative AI |
| Ollama | Run AI models locally |

Features:
- First-time API configuration wizard.
- Personal API key configuration.
- API connection testing.
- Provider switching.
- Model selection.
- Masked credential display.
- Update and remove credentials.

### 3. Voice Assistant
- Speech-to-text functionality.
- Text-to-speech responses.
- Voice command processing.
- Voice interaction interface.
- Future wake-word activation support.

### 4. PDF Assistant
- PDF document selection.
- PDF text extraction.
- Document analysis.
- AI-powered document question answering.
- Document summarization.

### 5. Memory Management
- Conversation storage.
- User preference management.
- Long-term memory support.
- View and manage saved memories.
- Memory retrieval.

### 6. Web Search
- Search for information online.
- Retrieve relevant information.
- AI-powered search result summarization.
- Display source links.

### 7. Personal Assistant Tools
- Date and time information.
- Reminders.
- Notes.
- Daily task management.
- Weather information.

### 8. Futuristic User Interface
- Dark theme.
- Blue neon highlights.
- Animated AI core.
- Holographic interface elements.
- Responsive layouts.
- Modern chat interface.

---

## 🛠️ Technology Stack

| Category | Technologies |
|---|---|
| Platform | Android |
| Programming Language | Kotlin |
| UI Framework | Jetpack Compose |
| Build System | Gradle |
| Database | Room / SQLite |
| Networking | OkHttp |
| JSON Processing | Moshi |
| Asynchronous Operations | Kotlin Coroutines |
| PDF Processing | PDFBox Android |
| AI Integration | OpenAI / Gemini / Ollama |
| Testing | JUnit / Robolectric |

---

## 📂 Project Structure

```text
JARVIS/
│
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/com/example/
│       │   │   ├── ai/
│       │   │   │   ├── AiProviderClient.kt
│       │   │   │   ├── ApiValidator.kt
│       │   │   │   ├── WeatherService.kt
│       │   │   │   └── WebSearchService.kt
│       │   │   │
│       │   │   ├── data/
│       │   │   │   ├── Entities.kt
│       │   │   │   ├── JarvisDao.kt
│       │   │   │   ├── JarvisDatabase.kt
│       │   │   │   └── JarvisRepository.kt
│       │   │   │
│       │   │   ├── security/
│       │   │   │   ├── ApiConfig.kt
│       │   │   │   ├── SecurityManager.kt
│       │   │   │   └── SettingsManager.kt
│       │   │   │
│       │   │   ├── services/
│       │   │   │   ├── DeviceShortcutLauncher.kt
│       │   │   │   ├── PdfTextExtractor.kt
│       │   │   │   ├── ReminderReceiver.kt
│       │   │   │   └── VoiceAssistantEngine.kt
│       │   │   │
│       │   │   ├── ui/
│       │   │   │   ├── components/
│       │   │   │   ├── screens/
│       │   │   │   ├── state/
│       │   │   │   └── theme/
│       │   │   │
│       │   │   ├── AppContainer.kt
│       │   │   ├── JarvisApplication.kt
│       │   │   └── MainActivity.kt
│       │   │
│       │   └── AndroidManifest.xml
│       │
│       ├── test/
│       └── androidTest/
│
├── gradle/
│   └── wrapper/
│
├── .env.example
├── .gitignore
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── metadata.json
└── README.md
```

## 🚀 Getting Started

Follow these steps to download and run JARVIS.

### Prerequisites

Install the following software:

1. Android Studio.
2. Android SDK.
3. JDK compatible with the project's Gradle configuration.
4. Git.
5. An Android device or emulator.

### Step 1: Clone the Repository

Open PowerShell, Command Prompt, or the Android Studio terminal.

```bash
git clone https://github.com/varaprasad9375/android-ai-assistant-application.git
```

### Step 2: Open the Project

1. Open Android Studio.
2. Select **Open**.
3. Navigate to the cloned project folder.
4. Select the JARVIS project.
5. Allow Gradle to synchronize.
6. Wait for dependencies to download.

### Step 3: Configure AI Provider

Launch JARVIS.

On the first launch, the application should guide the user through AI provider configuration.

Select one of the supported providers.

#### OpenAI Configuration

1. Visit https://platform.openai.com/api-keys
2. Sign in to your OpenAI account.
3. Create an API key.
4. Enter your API key in JARVIS.
5. Test the connection.
6. Save the configuration.

#### Google Gemini Configuration

1. Visit https://eleven labs.google.com/apikey
2. Sign in with your Google account.
3. Generate an API key.
4. Enter the key in JARVIS.
5. Test the connection.
6. Save the configuration.

#### Ollama Configuration

1. Download Ollama from https://ollama.com/download
2. Install Ollama.
3. Start the local Ollama server.
4. Configure the server URL:

```text
http://localhost:11434
```

5. Download a model using Ollama.
6. Select the installed model in JARVIS.
7. Test the connection.

**Important:** For an Android device, `localhost` refers to the device itself. When Ollama runs on your Windows computer, configure the computer's reachable LAN address or an appropriate emulator host address instead.

### Step 4: Run the Application

Connect your Android device or start an emulator.

Click the **Run ▶** button in Android Studio.

Alternatively, use Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
```

The generated APK will normally be located at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## 🔐 API Key Security

Security is an important part of JARVIS.

The application is designed to let each user configure their own AI provider credentials.

Security principles:

- Never publish personal API keys on GitHub.
- Never hardcode API credentials in source code.
- Never expose credentials in application logs.
- Never return API keys through frontend responses.
- Mask credentials in settings screens.
- Allow users to update or remove credentials.
- Validate provider connections before saving verified settings.
- Send AI requests only to the selected provider.

### Environment Configuration

The repository includes an `.env.example` file.

Example:

```env
OPENAI_API_KEY=
GEMINI_API_KEY=
OLLAMA_BASE_URL=http://localhost:11434
```

For local development, create a private `.env` file and add it to `.gitignore`.

**Android security note:** A `.env` file or API key packaged inside an APK is not a secure secret store. For production distribution, use a backend service to protect provider credentials, or use Android Keystore-backed local encryption with a clear understanding that client-side credentials cannot be completely protected from a device owner or reverse engineering.

---

## 🏗️ Application Architecture

```text
             JARVIS ANDROID APP
                     |
          +----------+----------+
          |                     |
      User Interface       Voice Interface
          |                     |
          +----------+----------+
                     |
               ViewModel
                     |
          +----------+----------+
          |                     |
       AI Engine           Local Database
          |                     |
    Provider Manager        Room / SQLite
          |
    +-----+------+------+
    |            |      |
  OpenAI       Gemini  Ollama
    |            |      |
    +------------+------+
                 |
          AI Responses
                 |
          User Interface
```

---

## 🧪 Testing

The project includes unit and instrumentation testing templates.

To run unit tests:

```powershell
.\gradlew.bat test
```

To run Android instrumentation tests:

```powershell
.\gradlew.bat connectedAndroidTest
```

To build the application:

```powershell
.\gradlew.bat assembleDebug
```

### Manual Testing Checklist

- [ ] Application launches successfully.
- [ ] First-time setup screen appears when no provider is configured.
- [ ] OpenAI provider can be selected.
- [ ] Gemini provider can be selected.
- [ ] Ollama provider can be selected.
- [ ] Invalid credentials produce a useful error.
- [ ] Valid credentials pass real provider connection testing.
- [ ] API credentials remain masked.
- [ ] Settings can be updated.
- [ ] Credentials can be removed.
- [ ] Chat works with the selected provider.
- [ ] Conversation history is maintained.
- [ ] PDF functionality works.
- [ ] Voice functionality works on supported devices.

---

## 📸 Screenshots

Screenshots of the application will be added here as development progresses.

Suggested screenshots:

- JARVIS Home Dashboard
- AI Setup Wizard
- AI Provider Selection
- API Configuration Screen
- AI Chat Interface
- Voice Assistant Interface
- PDF Assistant
- AI Settings Dashboard

---

## 🔮 Future Improvements

The following capabilities are planned for future development:

- Advanced wake-word detection.
- Continuous voice conversations.
- Improved natural voice responses.
- Advanced long-term memory.
- RAG-based PDF question answering.
- Improved web search integration.
- Smart reminders and notifications.
- Secure backend API integration.
- Advanced computer automation.
- Android and Windows synchronization.
- Personalized AI models.
- Multi-user authentication.
- More AI provider integrations.

---

## 🤝 Contributing

Contributions are welcome!

If you want to improve JARVIS:

1. Fork this repository.
2. Create a new feature branch.
3. Implement your changes.
4. Test your implementation.
5. Submit a Pull Request.

Please ensure that API keys, passwords, and other private credentials are never included in commits.

---

## 📄 License

This project is intended for educational and personal development purposes.

A license will be specified in the repository's `LICENSE` file.

---

## 👨‍💻 Developer

**Developed by:** Vara Prasad

**Project:** JARVIS – Personal AI Assistant

**GitHub:** https://github.com/varaprasad9375

---

<p align="center">
  <strong>JARVIS – Your Personal AI Assistant</strong><br>
  <em>Making everyday interactions smarter with AI.</em>
</p>
