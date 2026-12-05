package com.example.ui.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Translate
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
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val TOOL_PREFIX = "tool/"

    fun toolRoute(toolId: String): String = "$TOOL_PREFIX$toolId"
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
        id = "image_understanding",
        title = "Image Understanding",
        subtitle = "Analyze & describe photos",
        route = TohidRoutes.toolRoute("image_understanding"),
        icon = Icons.Rounded.ImageSearch,
        section = DrawerSection.CREATIVE_VISION
    ),
    DrawerItem(
        id = "video_script_writer",
        title = "Video Script Writer",
        subtitle = "Reels, Shorts & YouTube",
        route = TohidRoutes.toolRoute("video_script_writer"),
        icon = Icons.Rounded.MovieCreation,
        section = DrawerSection.CREATIVE_VISION
    ),
    DrawerItem(
        id = "en_bn_translator",
        title = "English to Bangla Translator",
        subtitle = "Natural bilingual bridge",
        route = TohidRoutes.toolRoute("en_bn_translator"),
        icon = Icons.Rounded.Translate,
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
        subtitle = "Curated research lens",
        route = TohidRoutes.toolRoute("web_search"),
        icon = Icons.Rounded.Language,
        section = DrawerSection.DEVELOPER_POWER
    ),
    DrawerItem(
        id = "termux_power",
        title = "Termux Power",
        subtitle = "Shell commands & scripts",
        route = TohidRoutes.toolRoute("termux_power"),
        icon = Icons.Rounded.Terminal,
        section = DrawerSection.DEVELOPER_POWER,
        badge = "CLI"
    ),
    DrawerItem(
        id = "website_builder",
        title = "Website Builder",
        subtitle = "Responsive web layouts",
        route = TohidRoutes.toolRoute("website_builder"),
        icon = Icons.Rounded.Web,
        section = DrawerSection.DEVELOPER_POWER
    ),
    DrawerItem(
        id = "android_app_builder",
        title = "Android App Builder",
        subtitle = "Compose & Kotlin studio",
        route = TohidRoutes.toolRoute("android_app_builder"),
        icon = Icons.Rounded.Android,
        section = DrawerSection.DEVELOPER_POWER
    ),
    DrawerItem(
        id = "python_support",
        title = "Python Support",
        subtitle = "Automation & snippets",
        route = TohidRoutes.toolRoute("python_support"),
        icon = Icons.Rounded.Code,
        section = DrawerSection.DEVELOPER_POWER
    ),
    DrawerItem(
        id = "script_executor",
        title = "Script Executor",
        subtitle = "Task runner console",
        route = TohidRoutes.toolRoute("script_executor"),
        icon = Icons.Rounded.PlayCircleOutline,
        section = DrawerSection.DEVELOPER_POWER
    ),
    DrawerItem(
        id = "custom_tools",
        title = "Custom Tools",
        subtitle = "Modular agent plugins",
        route = TohidRoutes.toolRoute("custom_tools"),
        icon = Icons.Rounded.Build,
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
        title = "About TOHID AI",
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

data class ToolWorkspacePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val inputHint: String,
    val quickChips: List<String>,
    val previewTitle: String,
    val previewOutput: String,
    val primaryActionLabel: String
)

val toolWorkspacePresets: Map<String, ToolWorkspacePreset> = mapOf(
    "image_understanding" to ToolWorkspacePreset(
        id = "image_understanding",
        title = "Image Understanding",
        subtitle = "Visual scene breakdown & object tagging",
        icon = Icons.Rounded.ImageSearch,
        inputHint = "Ask about any object, UI layout, or text inside an image...",
        quickChips = listOf("Describe scene", "Extract UI palette", "Detect objects", "Read Bengali text"),
        previewTitle = "Visual Inspection Preview",
        previewOutput = "Detected: Dual-monitor coding workstation, mechanical RGB keyboard (violet/pink backlight), handwritten wireframe notebook, and ceramic mug.\n\nDominant Palette: #120826 • #A855F7 • #FF2E93",
        primaryActionLabel = "Analyze Preview"
    ),
    "video_script_writer" to ToolWorkspacePreset(
        id = "video_script_writer",
        title = "Video Script Writer",
        subtitle = "Hooks, pacing & bilingual storytelling",
        icon = Icons.Rounded.MovieCreation,
        inputHint = "Enter video topic, target duration, or platform (Shorts/YouTube)...",
        quickChips = listOf("60s Tech Hook", "Bangla Explainer", "App Launch Reel", "Tutorial Outline"),
        previewTitle = "Script Blueprint • 45s Tech Short",
        previewOutput = "[0:00 - 0:04] HOOK (Close-up neon studio): \"আপনার ফোনের ভেতর যদি একজন পার্সোনাল এআই কম্প্যানিয়ন থাকে?\"\n[0:05 - 0:20] VISUAL DEMO: Glassmorphism voice orb & live Bangla translation.\n[0:21 - 0:45] CTA: \"TOHID AI — আপনার কণ্ঠ, আমার জগৎ।\"",
        primaryActionLabel = "Format Script"
    ),
    "en_bn_translator" to ToolWorkspacePreset(
        id = "en_bn_translator",
        title = "English to Bangla Translator",
        subtitle = "Natural tone-aware EN ↔ BN translation",
        icon = Icons.Rounded.Translate,
        inputHint = "Type or paste English or Bengali text to preview translation layout...",
        quickChips = listOf("Formal Tone", "Conversational", "Tech Terms", "Voice Readout"),
        previewTitle = "Translation Card",
        previewOutput = "EN: \"Your voice, my universe — built for seamless everyday creativity.\"\n\nBN: \"আপনার কণ্ঠ, আমার জগৎ — প্রতিদিনের সৃজনশীল কাজের জন্য নির্মিত।\"",
        primaryActionLabel = "Preview Translation"
    ),
    "web_search" to ToolWorkspacePreset(
        id = "web_search",
        title = "Web Search",
        subtitle = "Structured research & source synthesis",
        icon = Icons.Rounded.Language,
        inputHint = "Search query for documentation, news, or developer guides...",
        quickChips = listOf("Material 3 Glass UI", "Kotlin Compose 2026", "Termux Packages", "Bangla NLP"),
        previewTitle = "Search Synthesis Layout",
        previewOutput = "• Jetpack Compose Edge-to-Edge Best Practices — Official Android Docs\n• Glassmorphism Surface Contrast Ratios for Dark OLED Displays\n• Bilingual Typography Pairing: Space Grotesk + Hind Siliguri",
        primaryActionLabel = "Preview Results"
    ),
    "termux_power" to ToolWorkspacePreset(
        id = "termux_power",
        title = "Termux Power",
        subtitle = "Mobile shell & environment assistant",
        icon = Icons.Rounded.Terminal,
        inputHint = "Describe a Termux package setup or shell command...",
        quickChips = listOf("pkg update && upgrade", "Python + Git Setup", "SSH Keygen", "Storage Link"),
        previewTitle = "Termux Shell Preview",
        previewOutput = "$ termux-setup-storage\n$ pkg install -y python git openssh neovim\n$ echo 'TOHID AI Shell Workspace Ready'\n[Status] UI Command Template Ready",
        primaryActionLabel = "Copy Command"
    ),
    "website_builder" to ToolWorkspacePreset(
        id = "website_builder",
        title = "Website Builder",
        subtitle = "Modern landing pages & responsive UI",
        icon = Icons.Rounded.Web,
        inputHint = "Describe sections, color theme, or brand layout...",
        quickChips = listOf("Portfolio Hero", "SaaS Dark Glass", "Bangla Blog", "Pricing Grid"),
        previewTitle = "Component Tree Preview",
        previewOutput = "<section class=\"hero-neon-glass\">\n  <nav>TOHID AI Studio</nav>\n  <h1>Futuristic Companion Interface</h1>\n  <cta>Launch Experience</cta>\n</section>",
        primaryActionLabel = "Preview Wireframe"
    ),
    "android_app_builder" to ToolWorkspacePreset(
        id = "android_app_builder",
        title = "Android App Builder",
        subtitle = "Jetpack Compose screens & Material 3 specs",
        icon = Icons.Rounded.Android,
        inputHint = "Describe an Android screen, animation, or component...",
        quickChips = listOf("Glass Card", "Animated Waveform", "M3 Bottom Sheet", "Nav Drawer"),
        previewTitle = "Compose Spec Preview",
        previewOutput = "@Composable\nfun NeonGlassOrb(state: AssistantStatus) {\n  // Radial glow + spring pulse + 48dp touch target\n}",
        primaryActionLabel = "Inspect Spec"
    ),
    "python_support" to ToolWorkspacePreset(
        id = "python_support",
        title = "Python Support",
        subtitle = "Clean scripts, CLI helpers & data parsing",
        icon = Icons.Rounded.Code,
        inputHint = "Enter a Python task or script snippet...",
        quickChips = listOf("FastAPI Stub", "JSON Formatter", "Async Worker", "CLI Parser"),
        previewTitle = "Python Snippet Preview",
        previewOutput = "def greet_companion(name: str = \"Tohid\") -> str:\n    return f\"{name} AI UI Prototype — Ready for integration.\"",
        primaryActionLabel = "Format Snippet"
    ),
    "script_executor" to ToolWorkspacePreset(
        id = "script_executor",
        title = "Script Executor",
        subtitle = "Dry-run workflow & console output UI",
        icon = Icons.Rounded.PlayCircleOutline,
        inputHint = "Select a workflow preset or enter script label...",
        quickChips = listOf("Build Check", "Asset Audit", "Lint Format", "Export Config"),
        previewTitle = "Execution Console (UI Preview)",
        previewOutput = "[06:42:01] Initializing TOHID workspace...\n[06:42:02] Verified 6 core screens & 10 tool modules\n[06:42:03] UI layout verification complete (0 warnings)",
        primaryActionLabel = "Simulate Console"
    ),
    "custom_tools" to ToolWorkspacePreset(
        id = "custom_tools",
        title = "Custom Tools",
        subtitle = "Modular shortcuts & personal agent cards",
        icon = Icons.Rounded.Build,
        inputHint = "Name a custom shortcut or prompt macro...",
        quickChips = listOf("Daily Standup", "Code Reviewer", "Bangla Proofread", "Prompt Enhancer"),
        previewTitle = "Active Tool Modules",
        previewOutput = "1. Bilingual Voice Shortcut (EN/BN)\n2. Compose Glass Token Inspector\n3. Termux Quick Macro Launcher",
        primaryActionLabel = "Create Shortcut"
    )
)
