package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.remote.supportedGeminiModels
import com.example.ui.components.GlassCard
import com.example.ui.components.OnlineDot
import com.example.ui.components.TohidBackdrop
import com.example.ui.components.TohidScreenTopBar
import com.example.ui.model.ConnectionStatus
import com.example.ui.model.TohidUiState
import com.example.ui.model.TohidUiViewModel
import com.example.ui.model.VoiceEngineProvider
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.LocalTohidColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.OnlineEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.voice.supportedElevenLabsModels
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: TohidUiState,
    viewModel: TohidUiViewModel,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    val extended = LocalTohidColors.current
    val languages = listOf("English & বাংলা", "English", "বাংলা")
    val recognitionOptions = listOf(
        "auto" to "Auto (BN/EN)",
        "bn-BD" to "বাংলা",
        "en-US" to "English"
    )
    val voiceProfiles = listOf("Tohid Natural (Male)", "Tohid Deep Studio", "Tohid Crisp")
    var showApiKey by remember { mutableStateOf(false) }
    var showElevenLabsApiKey by remember { mutableStateOf(false) }

    TohidBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
            ) {
                TohidScreenTopBar(
                    title = "Settings",
                    subtitle = "AI Brain, Male Voice & preferences",
                    onBackClick = onBackClick,
                    onMenuClick = onMenuClick
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Profile Section
                    item {
                        GlassCard(
                            shape = RoundedCornerShape(24.dp),
                            borderBrush = extended.neonBorderBrush,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_tohid_avatar_1796309081534),
                                    contentDescription = "TOHID AI Companion Profile Avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, extended.neonBorderBrush, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "TOHID Companion",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TextPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        OnlineDot(isOnline = true)
                                    }
                                    Text(
                                        text = "Male AI Persona • ${uiState.selectedModelId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "আপনার কণ্ঠ, আমার জগৎ",
                                        fontFamily = HindSiliguriFontFamily,
                                        fontSize = 12.5.sp,
                                        color = NeonPink
                                    )
                                }
                            }
                        }
                    }

                    // 2. Gemini AI Brain & API Key Configuration
                    item {
                        SettingsSectionCard(
                            icon = Icons.Rounded.Key,
                            title = "Gemini AI Brain & API Key",
                            accent = NeonCyan
                        ) {
                            Text(
                                text = "Select Gemini Model",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                supportedGeminiModels.forEach { model ->
                                    val selected = uiState.selectedModelId == model.id
                                    Surface(
                                        onClick = { viewModel.selectGeminiModel(model.id) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) NeonPurple.copy(alpha = 0.24f) else extended.glassDark,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) extended.neonBorderBrush else extended.subtleBorderBrush
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("model_option_${model.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = model.displayName,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = TextPrimary
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = NeonPink.copy(alpha = 0.16f)
                                                    ) {
                                                        Text(
                                                            text = model.badge,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = NeonPink,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = model.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextMuted
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Selected model",
                                                    tint = OnlineEmerald,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedTextField(
                                value = uiState.apiKeyInput,
                                onValueChange = viewModel::updateApiKeyInput,
                                label = {
                                    Text(
                                        text = "Gemini API Key",
                                        fontFamily = HindSiliguriFontFamily
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = "AIza...",
                                        color = TextMuted
                                    )
                                },
                                singleLine = true,
                                visualTransformation = if (showApiKey) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showApiKey = !showApiKey },
                                        modifier = Modifier.testTag("settings_toggle_key_visibility")
                                    ) {
                                        Icon(
                                            imageVector = if (showApiKey) {
                                                Icons.Rounded.VisibilityOff
                                            } else {
                                                Icons.Rounded.Visibility
                                            },
                                            contentDescription = if (showApiKey) "Hide API Key" else "Show API Key",
                                            tint = TextSecondary
                                        )
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonPink,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedLabelColor = NeonPink,
                                    unfocusedLabelColor = TextSecondary,
                                    cursorColor = NeonPink
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_api_key_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = viewModel::saveApiKey,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_save_api_key_button")
                                ) {
                                    Text(
                                        text = if (uiState.hasSavedApiKey) "আপডেট" else "সেভ করুন",
                                        fontFamily = HindSiliguriFontFamily,
                                        color = Color.White
                                    )
                                }

                                OutlinedButton(
                                    onClick = viewModel::testApiConnection,
                                    enabled = uiState.connectionStatus !is ConnectionStatus.Testing,
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_test_connection_button")
                                ) {
                                    if (uiState.connectionStatus is ConnectionStatus.Testing) {
                                        CircularProgressIndicator(
                                            color = NeonCyan,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "টেস্ট করুন",
                                            fontFamily = HindSiliguriFontFamily,
                                            color = NeonCyan
                                        )
                                    }
                                }

                                if (uiState.hasSavedApiKey || uiState.apiKeyInput.isNotEmpty()) {
                                    IconButton(
                                        onClick = viewModel::clearApiKey,
                                        modifier = Modifier.testTag("settings_clear_api_key_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Clear API Key",
                                            tint = Color(0xFFFB7185)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val (statusText, statusColor) = when (val status = uiState.connectionStatus) {
                                is ConnectionStatus.NotConfigured ->
                                    "অবস্থা: API Key সেট করা নেই" to TextMuted
                                is ConnectionStatus.Saved ->
                                    "অবস্থা: API Key ডিভাইসে সংরক্ষিত আছে (${uiState.maskedApiKey})" to NeonCyan
                                is ConnectionStatus.Testing ->
                                    "অবস্থা: Gemini সার্ভারের সাথে সংযোগ পরীক্ষা হচ্ছে..." to NeonPurple
                                is ConnectionStatus.Connected ->
                                    "অবস্থা: ${status.message}" to OnlineEmerald
                                is ConnectionStatus.Error ->
                                    "ত্রুটি: ${status.message}" to Color(0xFFFB7185)
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = statusColor.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_connection_status")
                            ) {
                                Text(
                                    text = statusText,
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 12.5.sp,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "নিরাপত্তা তথ্য: আপনার API Key Android Keystore এনক্রিপশন ব্যবহার করে এই ডিভাইসে সংরক্ষিত থাকে। তবে প্রোডাকশন রিলিজের জন্য API Key সুরক্ষিত রাখতে একটি নিরাপদ ব্যাকএন্ড প্রক্সি (Backend Proxy) ব্যবহার করা উচিত।",
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 16.5.sp,
                                color = TextMuted
                            )
                        }
                    }

                    // 3. VOICE ENGINE (ElevenLabs Primary + Android Text-to-Speech)
                    item {
                        SettingsSectionCard(
                            icon = Icons.Rounded.GraphicEq,
                            title = "VOICE ENGINE",
                            accent = NeonPink
                        ) {
                            Text(
                                text = "Voice Engine Provider",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Active Engine: ${uiState.activeVoiceEngineLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VoiceEngineProvider.entries.forEach { provider ->
                                    val selected = uiState.voiceEngineProvider == provider
                                    val tag = if (provider == VoiceEngineProvider.ELEVENLABS) {
                                        "voice_provider_elevenlabs"
                                    } else {
                                        "voice_provider_android_tts"
                                    }
                                    Surface(
                                        onClick = { viewModel.selectVoiceEngineProvider(provider) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) NeonPurple.copy(alpha = 0.26f) else extended.glassDark,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) extended.neonBorderBrush else extended.subtleBorderBrush
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag(tag)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = provider.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = TextPrimary,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            SettingsToggleRow(
                                title = "Automatic Speech",
                                subtitle = "Automatically speak every Chat & Voice answer aloud",
                                checked = uiState.autoSpeakResponses,
                                onCheckedChange = viewModel::setAutoSpeakResponses,
                                testTag = "settings_auto_speak_switch"
                            )
                            SettingsToggleRow(
                                title = "Continuous Two-Way Conversation",
                                subtitle = "Automatically listen again after TOHID finishes speaking",
                                checked = uiState.continuousConversationEnabled,
                                onCheckedChange = viewModel::setContinuousConversationEnabled,
                                testTag = "settings_continuous_voice_switch"
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            SettingsSliderRow(
                                label = "Speaking Speed",
                                valueLabel = String.format(Locale.US, "%.2fx", uiState.voiceSpeed),
                                value = uiState.voiceSpeed,
                                valueRange = 0.7f..1.25f,
                                onValueChange = viewModel::updateVoiceSpeed
                            )

                            if (uiState.voiceEngineProvider == VoiceEngineProvider.ELEVENLABS) {
                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = uiState.elevenLabsApiKeyInput,
                                    onValueChange = viewModel::updateElevenLabsApiKeyInput,
                                    label = {
                                        Text(
                                            text = "ElevenLabs API Key",
                                            fontFamily = HindSiliguriFontFamily
                                        )
                                    },
                                    placeholder = {
                                        Text(
                                            text = "sk_...",
                                            color = TextMuted
                                        )
                                    },
                                    singleLine = true,
                                    visualTransformation = if (showElevenLabsApiKey) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showElevenLabsApiKey = !showElevenLabsApiKey },
                                            modifier = Modifier.testTag("settings_elevenlabs_toggle_key")
                                        ) {
                                            Icon(
                                                imageVector = if (showElevenLabsApiKey) {
                                                    Icons.Rounded.VisibilityOff
                                                } else {
                                                    Icons.Rounded.Visibility
                                                },
                                                contentDescription = if (showElevenLabsApiKey) {
                                                    "Hide ElevenLabs API Key"
                                                } else {
                                                    "Show ElevenLabs API Key"
                                                },
                                                tint = TextSecondary
                                            )
                                        }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonPink,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        focusedLabelColor = NeonPink,
                                        unfocusedLabelColor = TextSecondary,
                                        cursorColor = NeonPink
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_elevenlabs_api_key_input")
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = viewModel::saveElevenLabsApiKey,
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_elevenlabs_save_key_button")
                                    ) {
                                        Text(
                                            text = if (uiState.hasSavedElevenLabsKey) "আপডেট" else "সেভ কী",
                                            fontFamily = HindSiliguriFontFamily,
                                            color = Color.White
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = viewModel::testElevenLabsConnection,
                                        enabled = uiState.elevenLabsConnectionStatus !is ConnectionStatus.Testing,
                                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_elevenlabs_test_button")
                                    ) {
                                        if (uiState.elevenLabsConnectionStatus is ConnectionStatus.Testing) {
                                            CircularProgressIndicator(
                                                color = NeonCyan,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Text(
                                                text = "Test Connection",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = NeonCyan
                                            )
                                        }
                                    }

                                    if (uiState.hasSavedElevenLabsKey || uiState.elevenLabsApiKeyInput.isNotEmpty()) {
                                        IconButton(
                                            onClick = viewModel::clearElevenLabsApiKey,
                                            modifier = Modifier.testTag("settings_elevenlabs_clear_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Clear ElevenLabs API Key",
                                                tint = Color(0xFFFB7185)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                val (elStatusText, elStatusColor) = when (val status = uiState.elevenLabsConnectionStatus) {
                                    is ConnectionStatus.NotConfigured ->
                                        "অবস্থা: ElevenLabs API Key সেট করা নেই" to TextMuted
                                    is ConnectionStatus.Saved ->
                                        "অবস্থা: ElevenLabs API Key সংরক্ষিত আছে (${uiState.maskedElevenLabsKey})" to NeonCyan
                                    is ConnectionStatus.Testing ->
                                        "অবস্থা: ElevenLabs সার্ভারের সাথে সংযোগ পরীক্ষা হচ্ছে..." to NeonPurple
                                    is ConnectionStatus.Connected ->
                                        "অবস্থা: ${status.message}" to OnlineEmerald
                                    is ConnectionStatus.Error ->
                                        "ত্রুটি: ${status.message}" to Color(0xFFFB7185)
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = elStatusColor.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, elStatusColor.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_elevenlabs_status")
                                ) {
                                    Text(
                                        text = elStatusText,
                                        fontFamily = HindSiliguriFontFamily,
                                        fontSize = 12.5.sp,
                                        color = elStatusColor,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "নিরাপত্তা তথ্য: ElevenLabs কী ডিভাইসে এনক্রিপ্টেড অবস্থায় থাকে। প্রোডাকশন রিলিজ APK-এ কখনো স্থায়ী প্রাইভেট কী রাখবেন না—সুরক্ষিত ব্যাকএন্ড প্রক্সি (Backend Proxy) ব্যবহার করুন।",
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.5.sp,
                                    color = TextMuted
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = "ElevenLabs Model",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    supportedElevenLabsModels.forEach { model ->
                                        val selected = uiState.elevenLabsModelId == model.id
                                        Surface(
                                            onClick = { viewModel.selectElevenLabsModel(model.id) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) NeonPurple.copy(alpha = 0.24f) else extended.glassDark,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) extended.neonBorderBrush else extended.subtleBorderBrush
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("elevenlabs_model_${model.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = model.displayName,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = TextPrimary
                                                    )
                                                    Text(
                                                        text = model.description,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TextMuted
                                                    )
                                                }
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = "Selected ElevenLabs model",
                                                        tint = OnlineEmerald,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                OutlinedTextField(
                                    value = uiState.elevenLabsVoiceId,
                                    onValueChange = viewModel::updateElevenLabsVoiceId,
                                    label = { Text("ElevenLabs Voice ID") },
                                    placeholder = { Text("JBFqnCBsd6RMkjVDRZzb", color = TextMuted) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonPink,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        focusedLabelColor = NeonPink,
                                        unfocusedLabelColor = TextSecondary,
                                        cursorColor = NeonPink
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_elevenlabs_voice_id_input")
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedButton(
                                    onClick = { viewModel.selectElevenLabsVoice(uiState.elevenLabsVoiceId) },
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_elevenlabs_apply_voice_id_button")
                                ) {
                                    Text(
                                        text = "Save Voice ID",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NeonCyan
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Select Male Voice",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextSecondary
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.RecordVoiceOver,
                                        contentDescription = "Select ElevenLabs Male Voice",
                                        tint = NeonPink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    uiState.availableElevenLabsVoices.take(8).forEach { voice ->
                                        val selected = uiState.elevenLabsVoiceId == voice.id
                                        Surface(
                                            onClick = { viewModel.selectElevenLabsVoice(voice.id) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) NeonPurple.copy(alpha = 0.24f) else extended.glassDark,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) extended.neonBorderBrush else extended.subtleBorderBrush
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("elevenlabs_voice_${voice.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = voice.displayName,
                                                        fontFamily = HindSiliguriFontFamily,
                                                        fontSize = 13.sp,
                                                        color = TextPrimary
                                                    )
                                                    Text(
                                                        text = "ID: ${voice.id} • ${voice.localeTag}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextMuted
                                                    )
                                                }
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = "Selected voice",
                                                        tint = OnlineEmerald,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                SettingsSliderRow(
                                    label = "Voice Stability",
                                    valueLabel = String.format(Locale.US, "%.2f", uiState.elevenLabsStability),
                                    value = uiState.elevenLabsStability,
                                    valueRange = 0.0f..1.0f,
                                    onValueChange = viewModel::updateElevenLabsStability
                                )
                                SettingsSliderRow(
                                    label = "Similarity Boost",
                                    valueLabel = String.format(Locale.US, "%.2f", uiState.elevenLabsSimilarityBoost),
                                    value = uiState.elevenLabsSimilarityBoost,
                                    valueRange = 0.0f..1.0f,
                                    onValueChange = viewModel::updateElevenLabsSimilarityBoost
                                )
                            } else {
                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "Voice Character",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    voiceProfiles.forEach { profile ->
                                        val selected = uiState.selectedVoiceProfile == profile
                                        Surface(
                                            onClick = { viewModel.selectVoiceProfile(profile) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) NeonPurple.copy(alpha = 0.24f) else extended.glassDark,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) extended.neonBorderBrush else extended.subtleBorderBrush
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = profile,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                SettingsSliderRow(
                                    label = "Voice Tone Depth (Pitch)",
                                    valueLabel = String.format(Locale.US, "%.2f", uiState.voicePitch),
                                    value = uiState.voicePitch,
                                    valueRange = 0.7f..1.25f,
                                    onValueChange = viewModel::updateVoicePitch
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Available Male TTS Voices",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextSecondary
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.RecordVoiceOver,
                                        contentDescription = "Male TTS voices",
                                        tint = NeonPink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))

                                if (!uiState.bengaliMaleVoiceWarning.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFFBBF24).copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 8.dp)
                                            .testTag("settings_bengali_male_voice_warning")
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = uiState.bengaliMaleVoiceWarning,
                                                fontFamily = HindSiliguriFontFamily,
                                                fontSize = 12.sp,
                                                color = Color(0xFFFDE68A)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            OutlinedButton(
                                                onClick = {
                                                    val intent = Intent("com.android.settings.TTS_SETTINGS")
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    runCatching { context.startActivity(intent) }
                                                },
                                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                                                modifier = Modifier.testTag("settings_open_system_tts")
                                            ) {
                                                Text(
                                                    text = "TTS ইঞ্জিন / পুরুষ ভয়েস সেট করুন",
                                                    fontFamily = HindSiliguriFontFamily,
                                                    fontSize = 12.sp,
                                                    color = NeonCyan
                                                )
                                            }
                                        }
                                    }
                                }

                                if (uiState.availableMaleVoices.isEmpty()) {
                                    Text(
                                        text = if (uiState.isTtsInitialized) {
                                            "ডিভাইসে কোনো পুরুষ/সমর্থিত TTS ভয়েস তালিকাভুক্ত হয়নি।"
                                        } else {
                                            "TTS ভয়েস তালিকা লোড হচ্ছে..."
                                        },
                                        fontFamily = HindSiliguriFontFamily,
                                        fontSize = 12.5.sp,
                                        color = TextMuted
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        uiState.availableMaleVoices.take(8).forEach { voice ->
                                            val selected = uiState.selectedTtsVoiceName == voice.id
                                            Surface(
                                                onClick = { viewModel.selectMaleTtsVoice(voice.id) },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) NeonPurple.copy(alpha = 0.24f) else extended.glassDark,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) extended.neonBorderBrush else extended.subtleBorderBrush
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("settings_male_voice_${voice.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = voice.displayName,
                                                            fontFamily = HindSiliguriFontFamily,
                                                            fontSize = 13.sp,
                                                            color = TextPrimary
                                                        )
                                                        Text(
                                                            text = if (voice.isNetworkVoice) "Network TTS" else "Offline TTS",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = TextMuted
                                                        )
                                                    }
                                                    if (selected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = "Selected male voice",
                                                            tint = OnlineEmerald,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                var extUrlInput by remember(uiState.externalTtsEndpointUrl) {
                                    mutableStateOf(uiState.externalTtsEndpointUrl)
                                }
                                var extKeyInput by remember(uiState.externalTtsApiKey) {
                                    mutableStateOf(uiState.externalTtsApiKey)
                                }
                                var extVoiceInput by remember(uiState.externalTtsVoiceId) {
                                    mutableStateOf(uiState.externalTtsVoiceId)
                                }

                                Text(
                                    text = "Custom HTTP TTS Fallback (Optional)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary
                                )
                                SettingsToggleRow(
                                    title = "Use Custom OpenAI-Compatible TTS",
                                    subtitle = "/v1/audio/speech endpoint when offline TTS lacks Bengali male voice",
                                    checked = uiState.externalTtsEnabled,
                                    onCheckedChange = { enabled ->
                                        viewModel.saveExternalTtsConfig(
                                            enabled = enabled,
                                            endpointUrl = extUrlInput,
                                            apiKey = extKeyInput,
                                            voiceId = extVoiceInput
                                        )
                                    },
                                    testTag = "settings_external_tts_switch"
                                )

                                if (uiState.externalTtsEnabled) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = extUrlInput,
                                        onValueChange = { extUrlInput = it },
                                        label = { Text("TTS Endpoint URL") },
                                        placeholder = { Text("https://api.openai.com/v1/audio/speech") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = NeonPink,
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_external_tts_url")
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = extKeyInput,
                                        onValueChange = { extKeyInput = it },
                                        label = { Text("External TTS API Key (Optional)") },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = NeonPink,
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_external_tts_key")
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = extVoiceInput,
                                        onValueChange = { extVoiceInput = it },
                                        label = { Text("Male Voice ID (e.g. onyx, ash, echo)") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = NeonPink,
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_external_tts_voice")
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            viewModel.saveExternalTtsConfig(
                                                enabled = true,
                                                endpointUrl = extUrlInput,
                                                apiKey = extKeyInput,
                                                voiceId = extVoiceInput
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_save_external_tts_button")
                                    ) {
                                        Text("External TTS সেভ করুন", fontFamily = HindSiliguriFontFamily, color = Color.White)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "Speech Recognition Language",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                recognitionOptions.forEach { (tag, label) ->
                                    val selected = uiState.voiceRecognitionLanguage == tag
                                    Surface(
                                        onClick = { viewModel.setVoiceRecognitionLanguage(tag) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) NeonCyan.copy(alpha = 0.22f) else extended.glassDark,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) BorderStroke(1.dp, NeonCyan).brush else extended.subtleBorderBrush
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_speech_lang_$tag")
                                    ) {
                                        Text(
                                            text = label,
                                            fontFamily = HindSiliguriFontFamily,
                                            fontSize = 12.sp,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            SettingsToggleRow(
                                title = "Hey TOHID Wake Word",
                                subtitle = "Hands-free voice trigger preference",
                                checked = uiState.wakeWordEnabled,
                                onCheckedChange = viewModel::setWakeWordEnabled,
                                testTag = "settings_wake_word_switch"
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = viewModel::testMaleVoiceOutput,
                                    border = BorderStroke(1.dp, NeonPink.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_test_male_voice_button")
                                ) {
                                    Text(
                                        text = "ভয়েস টেস্ট করুন",
                                        fontFamily = HindSiliguriFontFamily,
                                        fontSize = 12.5.sp,
                                        color = NeonPink
                                    )
                                }
                                OutlinedButton(
                                    onClick = viewModel::stopAssistant,
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_stop_voice_button")
                                ) {
                                    Text(
                                        text = "কথা থামান",
                                        fontFamily = HindSiliguriFontFamily,
                                        fontSize = 12.5.sp,
                                        color = NeonCyan
                                    )
                                }
                            }
                        }
                    }

                    // 4. Appearance
                    item {
                        SettingsSectionCard(
                            icon = Icons.Rounded.Palette,
                            title = "Appearance",
                            accent = NeonPurple
                        ) {
                            SettingsSliderRow(
                                label = "Neon Glow Intensity",
                                valueLabel = "${(uiState.neonGlowIntensity * 100).toInt()}%",
                                value = uiState.neonGlowIntensity,
                                valueRange = 0.3f..1.0f,
                                onValueChange = viewModel::updateNeonGlowIntensity
                            )
                            SettingsToggleRow(
                                title = "Ambient Wave Animations",
                                subtitle = "Smooth breathing glow & equalizer bars",
                                checked = uiState.ambientAnimationsEnabled,
                                onCheckedChange = viewModel::setAmbientAnimationsEnabled,
                                testTag = "settings_animations_switch"
                            )
                        }
                    }

                    // 5. AI Preferences
                    item {
                        SettingsSectionCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "AI Preferences",
                            accent = Color(0xFF38BDF8)
                        ) {
                            SettingsToggleRow(
                                title = "Context Memory",
                                subtitle = "Keep conversation history context for Gemini replies",
                                checked = uiState.contextMemoryEnabled,
                                onCheckedChange = viewModel::setContextMemoryEnabled,
                                testTag = "settings_memory_switch"
                            )
                            SettingsToggleRow(
                                title = "Bilingual Auto-Detect",
                                subtitle = "Seamless English & Bengali switching",
                                checked = uiState.bilingualAutoDetect,
                                onCheckedChange = viewModel::setBilingualAutoDetect,
                                testTag = "settings_bilingual_switch"
                            )
                        }
                    }

                    // 6. Language
                    item {
                        SettingsSectionCard(
                            icon = Icons.Rounded.Language,
                            title = "Language",
                            accent = Color(0xFF22F3A8)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                languages.forEach { lang ->
                                    val selected = uiState.preferredLanguage == lang
                                    Surface(
                                        onClick = { viewModel.selectPreferredLanguage(lang) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) NeonPurple.copy(alpha = 0.28f) else extended.glassDark,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) extended.neonBorderBrush else extended.subtleBorderBrush
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = lang,
                                            fontFamily = HindSiliguriFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 7. Privacy
                    item {
                        SettingsSectionCard(
                            icon = Icons.Rounded.Lock,
                            title = "Privacy",
                            accent = Color(0xFF818CF8)
                        ) {
                            SettingsToggleRow(
                                title = "Private Session Lock",
                                subtitle = "Hide preview transcripts on lock screen",
                                checked = uiState.privateSessionLock,
                                onCheckedChange = viewModel::setPrivateSessionLock,
                                testTag = "settings_privacy_switch"
                            )
                        }
                    }

                    // 8. About
                    item {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            onClick = onOpenAbout,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_about_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "About TOHID AI",
                                    tint = NeonPink,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "About TOHID AI",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Phase 3 • Real Gemini Voice Assistant",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Open About",
                                    tint = TextSecondary
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    GlassCard(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = NeonPink
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = NeonPink,
                activeTrackColor = NeonPurple,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
            )
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NeonPink,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Color.White.copy(alpha = 0.12f)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
