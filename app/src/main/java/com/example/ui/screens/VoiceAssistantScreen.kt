package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AudioWaveVisualizer
import com.example.ui.components.GlassCard
import com.example.ui.components.TohidBackdrop
import com.example.ui.components.TohidScreenTopBar
import com.example.ui.model.AssistantStatus
import com.example.ui.model.TohidUiState
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.LocalTohidColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.OnlineEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun VoiceAssistantScreen(
    uiState: TohidUiState,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
    onMicClick: () -> Unit,
    onPauseResumeSpeech: () -> Unit,
    onCycleRecognitionLanguage: () -> Unit,
    onToggleContinuousMode: (Boolean) -> Unit = {},
    onOpenSettings: () -> Unit,
    onStopVoice: () -> Unit
) {
    val activeStatus = uiState.assistantStatus
    val extended = LocalTohidColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "voice_orb")
    val ringScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = when (activeStatus) {
            AssistantStatus.IDLE, AssistantStatus.SLEEP, AssistantStatus.ERROR -> 1.02f
            AssistantStatus.LISTENING -> 1.12f + uiState.voiceRmsLevel * 0.08f
            else -> 1.14f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (activeStatus == AssistantStatus.SPEAKING) 780 else 1150,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voice_orb_scale"
    )

    val statusColor by animateColorAsState(
        targetValue = when (activeStatus) {
            AssistantStatus.LISTENING -> NeonCyan
            AssistantStatus.PROCESSING -> NeonPurple
            AssistantStatus.GENERATING_VOICE -> Color(0xFF38BDF8)
            AssistantStatus.SPEAKING -> NeonPink
            AssistantStatus.ERROR -> Color(0xFFFB7185)
            else -> OnlineEmerald
        },
        label = "voice_status_color"
    )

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
                    .widthIn(max = 560.dp)
                    .padding(bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TohidScreenTopBar(
                    title = "Voice Assistant",
                    subtitle = "আপনার কণ্ঠ, আমার জগৎ",
                    onBackClick = onBackClick,
                    onMenuClick = onMenuClick
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                // Live State Indicator Pills + Language Switcher
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        VoiceStateIndicatorPill(
                            label = "Listening",
                            selected = activeStatus == AssistantStatus.LISTENING,
                            accent = NeonCyan,
                            modifier = Modifier.testTag("voice_state_listening")
                        )
                        VoiceStateIndicatorPill(
                            label = "Thinking",
                            selected = activeStatus == AssistantStatus.PROCESSING,
                            accent = NeonPurple,
                            modifier = Modifier.testTag("voice_state_processing")
                        )
                        VoiceStateIndicatorPill(
                            label = "Voice Gen",
                            selected = activeStatus == AssistantStatus.GENERATING_VOICE,
                            accent = Color(0xFF38BDF8),
                            modifier = Modifier.testTag("voice_state_generating")
                        )
                        VoiceStateIndicatorPill(
                            label = "Speaking",
                            selected = activeStatus == AssistantStatus.SPEAKING,
                            accent = NeonPink,
                            modifier = Modifier.testTag("voice_state_speaking")
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onCycleRecognitionLanguage,
                            shape = RoundedCornerShape(50),
                            color = extended.glassSurface,
                            border = BorderStroke(1.dp, extended.subtleBorderBrush),
                            modifier = Modifier.testTag("voice_lang_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = "Switch voice language",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val langLabel = when (uiState.voiceRecognitionLanguage) {
                                    "bn-BD" -> "বাংলা (bn-BD)"
                                    "en-US" -> "English (en-US)"
                                    else -> "Auto (BN/EN)"
                                }
                                Text(
                                    text = langLabel,
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 12.sp,
                                    color = TextPrimary
                                )
                            }
                        }

                        Surface(
                            onClick = { onToggleContinuousMode(!uiState.continuousConversationEnabled) },
                            shape = RoundedCornerShape(50),
                            color = if (uiState.continuousConversationEnabled) {
                                NeonPurple.copy(alpha = 0.22f)
                            } else {
                                extended.glassSurface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (uiState.continuousConversationEnabled) {
                                    SolidColor(NeonPurple)
                                } else {
                                    extended.subtleBorderBrush
                                }
                            ),
                            modifier = Modifier.testTag("voice_continuous_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AllInclusive,
                                    contentDescription = "Toggle continuous voice conversation",
                                    tint = if (uiState.continuousConversationEnabled) NeonPink else TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (uiState.continuousConversationEnabled) "Auto Loop" else "Single Turn",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                        }

                        if (activeStatus == AssistantStatus.LISTENING) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = NeonCyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("voice_mic_active_badge")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(NeonCyan)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Mic Active",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan
                                    )
                                }
                            }
                        }
                    }
                }

                // Large Central Microphone & Avatar Orb Visualization
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(220.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(210.dp)
                                .scale(ringScale)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            statusColor.copy(alpha = 0.34f),
                                            NeonPurple.copy(alpha = 0.16f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(164.dp)
                                .scale(0.98f + (ringScale - 1f) * 0.5f)
                                .clip(CircleShape)
                                .border(
                                    BorderStroke(
                                        2.dp,
                                        Brush.linearGradient(listOf(statusColor, NeonPurple, NeonPink))
                                    ),
                                    CircleShape
                                )
                                .background(extended.glassDark.copy(alpha = 0.65f))
                        )
                        Surface(
                            onClick = onMicClick,
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(2.dp, extended.neonBorderBrush),
                            modifier = Modifier
                                .size(120.dp)
                                .shadow(24.dp, CircleShape, ambientColor = statusColor, spotColor = NeonPink)
                                .testTag("voice_center_orb_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                ElectricViolet,
                                                NeonPurple,
                                                NeonPink
                                            )
                                        )
                                    )
                            ) {
                                when (activeStatus) {
                                    AssistantStatus.PROCESSING,
                                    AssistantStatus.GENERATING_VOICE -> {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 3.dp,
                                            modifier = Modifier.size(44.dp)
                                        )
                                    }
                                    AssistantStatus.SPEAKING -> {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = "TOHID speaking — tap to interrupt",
                                            tint = Color.White,
                                            modifier = Modifier.size(50.dp)
                                        )
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = Icons.Rounded.Mic,
                                            contentDescription = "Start voice conversation",
                                            tint = Color.White,
                                            modifier = Modifier.size(50.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Image(
                            painter = painterResource(id = R.drawable.img_tohid_avatar_1796309081534),
                            contentDescription = "TOHID Male AI Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 24.dp, bottom = 20.dp)
                                .size(44.dp)
                                .clip(CircleShape)
                                .border(2.dp, statusColor, CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = when {
                            activeStatus == AssistantStatus.LISTENING -> "Listening to you..."
                            activeStatus == AssistantStatus.PROCESSING -> "Thinking with Gemini..."
                            activeStatus == AssistantStatus.GENERATING_VOICE -> "Generating Voice..."
                            activeStatus == AssistantStatus.SPEAKING -> "TOHID is speaking..."
                            activeStatus == AssistantStatus.ERROR -> "Voice error occurred"
                            uiState.isVoicePaused -> "Speech paused"
                            else -> "Tap mic to speak"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (uiState.isVoicePaused) "বিরতি চলছে" else activeStatus.labelBn,
                        fontFamily = HindSiliguriFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = statusColor
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Full-width Audio Waveform + Live Transcript Card
                    GlassCard(
                        shape = RoundedCornerShape(24.dp),
                        borderBrush = Brush.linearGradient(listOf(statusColor.copy(alpha = 0.6f), NeonPurple)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AudioWaveVisualizer(
                                status = activeStatus,
                                barCount = 30,
                                voiceRmsLevel = uiState.voiceRmsLevel,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            val displayCaption = when {
                                !uiState.voiceErrorMessage.isNullOrBlank() ->
                                    uiState.voiceErrorMessage
                                activeStatus == AssistantStatus.LISTENING ->
                                    uiState.voiceTranscript.ifBlank { "এখন কথা বলুন — আমি শুনছি..." }
                                activeStatus == AssistantStatus.PROCESSING ->
                                    if (uiState.voiceResponsePreview.isNotBlank()) {
                                        uiState.voiceResponsePreview
                                    } else {
                                        "আপনার কথা: \"${uiState.voiceTranscript}\""
                                    }
                                activeStatus == AssistantStatus.GENERATING_VOICE ->
                                    uiState.voiceResponsePreview.ifBlank { "ভয়েস অডিও তৈরি হচ্ছে..." }
                                activeStatus == AssistantStatus.SPEAKING || uiState.isVoicePaused ->
                                    uiState.voiceResponsePreview.ifBlank { uiState.voiceTranscript }
                                uiState.voiceResponsePreview.isNotBlank() ->
                                    uiState.voiceResponsePreview
                                else ->
                                    "বাংলা বা ইংরেজিতে কথা বলতে মাঝের মাইক্রোফোনে ট্যাপ করুন।"
                            }

                            Text(
                                text = displayCaption,
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 13.5.sp,
                                color = if (!uiState.voiceErrorMessage.isNullOrBlank()) {
                                    Color(0xFFFB7185)
                                } else {
                                    TextSecondary
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (!uiState.bengaliMaleVoiceWarning.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                TextButton(onClick = onOpenSettings) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Configure Male TTS Voice",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "পুরুষ ভয়েস সেটিংস দেখুন",
                                        fontFamily = HindSiliguriFontFamily,
                                        fontSize = 12.sp,
                                        color = NeonCyan
                                    )
                                }
                            }
                        }
                    }
                }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Bottom Controls: Pause/Resume (when speaking/paused) + Stop
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeStatus == AssistantStatus.SPEAKING || uiState.isVoicePaused) {
                        Surface(
                            onClick = onPauseResumeSpeech,
                            shape = RoundedCornerShape(50),
                            color = NeonPurple.copy(alpha = 0.2f),
                            border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(NeonCyan, NeonPurple))),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("voice_pause_resume_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (uiState.isVoicePaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (uiState.isVoicePaused) "Resume speech" else "Pause speech",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (uiState.isVoicePaused) "Resume" else "Pause",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onStopVoice,
                        shape = RoundedCornerShape(50),
                        color = NeonPink.copy(alpha = 0.18f),
                        border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(NeonPink, NeonPurple))),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("voice_stop_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Stop voice assistant",
                                tint = NeonPink,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Stop",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceStateIndicatorPill(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) accent.copy(alpha = 0.24f) else LocalTohidColors.current.glassSurface,
        border = BorderStroke(
            1.dp,
            if (selected) SolidColor(accent) else LocalTohidColors.current.subtleBorderBrush
        ),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) TextPrimary else TextSecondary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}
