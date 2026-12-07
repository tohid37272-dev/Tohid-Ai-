package com.example.ui.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Web
import androidx.compose.ui.graphics.vector.ImageVector

enum class AssistantStatus(
    val labelEn: String,
    val labelBn: String
) {
    IDLE("Ready", "শুরু করুন"),
    LISTENING("Listening", "শুনছি..."),
    PROCESSING("Thinking", "চিন্তা করছি..."),
    GENERATING_VOICE("Generating Voice", "ভয়েস তৈরি হচ্ছে..."),
    SPEAKING("Speaking", "কথা বলছি..."),
    SLEEP("Sleeping", "বিশ্রাম মোড"),
    ERROR("Error", "ত্রুটি হয়েছে")
}

enum class VoiceEngineProvider(
    val id: String,
    val displayName: String
) {
    ELEVENLABS("elevenlabs", "ElevenLabs"),
    ANDROID_TTS("android_tts", "Android Text-to-Speech");

    companion object {
        fun fromId(id: String?): VoiceEngineProvider =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ELEVENLABS
    }
}

data class ElevenLabsModelOption(
    val id: String,
    val displayName: String,
    val description: String
)

enum class MicPermissionState {
    UNKNOWN,
    GRANTED,
    NEEDS_RATIONALE,
    PERMANENTLY_DENIED
}

data class MaleVoiceOption(
    val id: String,
    val displayName: String,
    val localeTag: String,
    val isConfirmedMale: Boolean,
    val isNetworkVoice: Boolean = false
)

enum class AiMode(
    val shortLabel: String,
    val fullLabel: String
) {
    OMNI("Omni", "Omni Companion"),
    PRO("Pro", "Pro Studio"),
    FAST("Fast", "Turbo Voice")
}

object TohidRoutes {
    const val HOME = "home"
    const val CHAT = "chat"
    const val VOICE = "voice"
    const val CAMERA_VISION = "camera_vision"
    const val NOTES = "notes"
    const val WEB_SEARCH = "web_search"
    const val TERMUX_POWER = "termux_power"
    const val WEBSITE_BUILDER = "website_builder"
    const val ANDROID_APP_BUILDER = "android_app_builder"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
}

enum class DrawerSection {
    CORE,
    CREATIVE_VISION,
    DEVELOPER_POWER,
    SYSTEM
}

data class DrawerItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val route: String,
    val icon: ImageVector,
    val section: DrawerSection,
    val badge: String? = null
)

val tohidDrawerItems: List<DrawerItem> = listOf(
    DrawerItem(
        id = "home",
        title = "Home",
        subtitle = "Companion stage",
        route = TohidRoutes.HOME,
        icon = Icons.Rounded.Home,
        section = DrawerSection.CORE
    ),
    DrawerItem(
        id = "ai_chat",
        title = "AI Chat",
        subtitle = "Bilingual conversation",
        route = TohidRoutes.CHAT,
        icon = Icons.AutoMirrored.Rounded.Chat,
        section = DrawerSection.CORE,
        badge = "Live"
    ),
    DrawerItem(
        id = "voice_assistant",
        title = "Voice Assistant",
        subtitle = "Full-screen voice orb",
        route = TohidRoutes.VOICE,
        icon = Icons.Rounded.GraphicEq,
        section = DrawerSection.CORE,
        badge = "Voice"
    ),
    DrawerItem(
        id = "camera_vision",
        title = "Camera Vision",
        subtitle = "Visual scene lens",
        route = TohidRoutes.CAMERA_VISION,
        icon = Icons.Rounded.PhotoCamera,
        section = DrawerSection.CREATIVE_VISION
    ),
    DrawerItem(
        id = "notes",
        title = "Notes",
        subtitle = "Smart memory cards",
        route = TohidRoutes.NOTES,
        icon = Icons.Rounded.NoteAlt,
        section = DrawerSection.CREATIVE_VISION
    ),
    DrawerItem(
        id = "web_search",
        title = "Web Search",
        subtitle = "Research & live browser",
        route = TohidRoutes.WEB_SEARCH,
        icon = Icons.Rounded.Language,
        section = DrawerSection.DEVELOPER_POWER
    ),
    DrawerItem(
        id = "termux_power",
        title = "Termux Power",
        subtitle = "Autonomous Termux AI agent",
        route = TohidRoutes.TERMUX_POWER,
        icon = Icons.Rounded.Terminal,
        section = DrawerSection.DEVELOPER_POWER,
        badge = "Agent"
    ),
    DrawerItem(
        id = "website_builder",
        title = "Website Builder",
        subtitle = "Create & run web projects",
        route = TohidRoutes.WEBSITE_BUILDER,
        icon = Icons.Rounded.Web,
        section = DrawerSection.DEVELOPER_POWER
    ),
    DrawerItem(
        id = "android_app_builder",
        title = "Android App Builder",
        subtitle = "Gradle & Compose APK flow",
        route = TohidRoutes.ANDROID_APP_BUILDER,
        icon = Icons.Rounded.Android,
        section = DrawerSection.DEVELOPER_POWER
    ),
    DrawerItem(
        id = "settings",
        title = "Settings",
        subtitle = "Voice, theme & privacy",
        route = TohidRoutes.SETTINGS,
        icon = Icons.Rounded.Settings,
        section = DrawerSection.SYSTEM
    ),
    DrawerItem(
        id = "about_tohid",
        title = "About Tohid AI",
        subtitle = "Architecture & identity",
        route = TohidRoutes.ABOUT,
        icon = Icons.Rounded.Info,
        section = DrawerSection.SYSTEM
    )
)

data class ChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val timestamp: String,
    val badge: String? = null,
    val isError: Boolean = false,
    val isStreaming: Boolean = false,
    val failedPrompt: String? = null
)

data class ConversationSummary(
    val id: String,
    val title: String,
    val modelId: String,
    val updatedAt: Long,
    val updatedLabel: String
)

sealed interface ConnectionStatus {
    data object NotConfigured : ConnectionStatus
    data object Saved : ConnectionStatus
    data object Testing : ConnectionStatus
    data class Connected(val message: String) : ConnectionStatus
    data class Error(val message: String) : ConnectionStatus
}

data class NoteItem(
    val id: String,
    val title: String,
    val content: String,
    val category: String,
    val updatedAt: String,
    val isPinned: Boolean = false
)

enum class WebsiteStack(val label: String, val runtimeHint: String) {
    HTML_CSS_JS("HTML + CSS + JS", "Pure static site with python3 -m http.server"),
    TAILWIND_STATIC("Tailwind Modern UI", "Responsive landing page with CDN Tailwind"),
    REACT_VITE("React + Vite", "Node.js + Vite SPA workflow in Termux"),
    PYTHON_FLASK("Python Flask Web App", "Python backend + Jinja templates")
}

data class WebsiteBuilderState(
    val projectName: String = "tohid-portfolio",
    val targetDirectory: String = "/data/data/com.termux/files/home/tohid_projects/websites/tohid-portfolio",
    val selectedStack: WebsiteStack = WebsiteStack.HTML_CSS_JS,
    val prompt: String = "Build a dark purple neon glassmorphism portfolio site with hero section, features grid, and contact form.",
    val isGenerating: Boolean = false,
    val generatedBlueprint: String = "",
    val errorMessage: String? = null
)

enum class AndroidProjectTemplate(val label: String, val summary: String) {
    COMPOSE_M3("Jetpack Compose M3", "Single-activity Kotlin + Material 3 screen"),
    UTILITY_TOOL("Utility Tool App", "Compose UI + ViewModel + StateFlow"),
    REST_CLIENT("API Client App", "OkHttp + Coroutines + Compose list/detail")
}

data class AndroidAppBuilderState(
    val appName: String = "TohidStarter",
    val packageName: String = "com.tohid.starter",
    val targetDirectory: String = "/data/data/com.termux/files/home/tohid_projects/android/TohidStarter",
    val selectedTemplate: AndroidProjectTemplate = AndroidProjectTemplate.COMPOSE_M3,
    val prompt: String = "Create a clean Jetpack Compose Material 3 app with a Gradle build setup and assembleDebug APK build.",
    val isGenerating: Boolean = false,
    val generatedSpec: String = "",
    val errorMessage: String? = null
)

data class WebSearchState(
    val query: String = "",
    val isSearching: Boolean = false,
    val synthesisOutput: String = "",
    val errorMessage: String? = null
)
