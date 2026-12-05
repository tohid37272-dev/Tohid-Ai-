package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AudioWaveVisualizer
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.OnlineDot
import com.example.ui.components.TohidWordmarkLogo
import com.example.ui.model.AssistantStatus
import com.example.ui.model.TohidUiState
import com.example.ui.theme.DeepAmethyst
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.LocalTohidColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnlineEmerald
import com.example.ui.theme.SleepIndigo
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    uiState: TohidUiState,
    onOpenMenu: () -> Unit,
    onCycleAiMode: () -> Unit,
    onVoiceMicClick: () -> Unit,
    onOpenVoiceScreen: () -> Unit,
    onOpenCameraScreen: () -> Unit,
    onOpenChatScreen: () -> Unit,
    onToggleSleep: () -> Unit,
    onStopAssistant: () -> Unit,
    onDismissVoiceError: () -> Unit = {}
) {
    val extended = LocalTohidColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "home_ambient")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = when (uiState.assistantStatus) {
            AssistantStatus.SPEAKING -> 1.12f
            AssistantStatus.GENERATING_VOICE -> 1.10f
            AssistantStatus.PROCESSING -> 1.10f
            AssistantStatus.LISTENING -> 1.08f + uiState.voiceRmsLevel * 0.08f
            AssistantStatus.IDLE, AssistantStatus.ERROR -> 1.03f
            AssistantStatus.SLEEP -> 1.01f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (uiState.assistantStatus) {
                    AssistantStatus.SPEAKING -> 850
                    AssistantStatus.GENERATING_VOICE -> 900
                    AssistantStatus.PROCESSING -> 950
                    AssistantStatus.LISTENING -> 1100
                    else -> 2200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_pulse"
    )

    val characterDimAlpha = if (uiState.assistantStatus == AssistantStatus.SLEEP) 0.68f else 1f
    val statusAccentColor by animateColorAsState(
        targetValue = when (uiState.assistantStatus) {
            AssistantStatus.IDLE -> OnlineEmerald
            AssistantStatus.LISTENING -> NeonCyan
            AssistantStatus.PROCESSING -> NeonPurple
            AssistantStatus.GENERATING_VOICE -> Color(0xFF38BDF8)
            AssistantStatus.SPEAKING -> NeonPink
            AssistantStatus.SLEEP -> SleepIndigo
            AssistantStatus.ERROR -> Color(0xFFFB7185)
        },
        animationSpec = spring(),
        label = "status_accent"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        // 1. MAIN CHARACTER STAGE (Full-bleed realistic Male AI companion in futuristic purple room)
        Image(
            painter = painterResource(id = R.drawable.img_tohid_hero_1796309081682),
            contentDescription = "TOHID AI male companion in futuristic purple gaming studio",
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .alpha(characterDimAlpha)
        )

        // Atmospheric Neon Aura Overlay reacting to AI state
        Canvas(modifier = Modifier.fillMaxSize()) {
            val auraAlpha = when (uiState.assistantStatus) {
                AssistantStatus.SPEAKING -> 0.34f
                AssistantStatus.GENERATING_VOICE -> 0.28f
                AssistantStatus.PROCESSING -> 0.30f
                AssistantStatus.LISTENING -> 0.28f
                AssistantStatus.IDLE -> 0.14f
                AssistantStatus.ERROR -> 0.22f
                AssistantStatus.SLEEP -> 0.10f
            }
            val auraColor = when (uiState.assistantStatus) {
                AssistantStatus.LISTENING -> NeonCyan
                AssistantStatus.GENERATING_VOICE -> Color(0xFF38BDF8)
                AssistantStatus.PROCESSING -> NeonPurple
                AssistantStatus.SLEEP -> SleepIndigo
                AssistantStatus.ERROR -> Color(0xFFFB7185)
                else -> NeonPink
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraColor.copy(alpha = auraAlpha),
                        NeonPurple.copy(alpha = auraAlpha * 0.6f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                    radius = size.width * 0.62f * pulseScale
                ),
                radius = size.width * 0.62f * pulseScale,
                center = Offset(size.width * 0.5f, size.height * 0.42f)
            )
        }

        // Top & Bottom Cinematic Gradient Scrims for crisp UI contrast
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianVoid.copy(alpha = 0.88f),
                            DeepAmethyst.copy(alpha = 0.52f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            DeepAmethyst.copy(alpha = 0.78f),
                            ObsidianVoid.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        // Centered responsive column for phone + tablet/foldable ergonomics
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 2. TOP HEADER
                HomeTopHeader(
                    aiModeLabel = uiState.aiMode.shortLabel,
                    isOnline = uiState.isOnline,
                    onOpenMenu = onOpenMenu,
                    onCycleAiMode = onCycleAiMode
                )

                // 3. FLOATING CHARACTER STATUS + AUDIO WAVE + BOTTOM CONTROLS
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Compact live voice transcript or voice error banner
                    val voiceBannerText = when {
                        !uiState.voiceErrorMessage.isNullOrBlank() -> uiState.voiceErrorMessage
                        uiState.assistantStatus == AssistantStatus.LISTENING && uiState.voiceTranscript.isNotBlank() ->
                            "\"${uiState.voiceTranscript}\""
                        uiState.assistantStatus == AssistantStatus.PROCESSING && uiState.voiceTranscript.isNotBlank() ->
                            "\"${uiState.voiceTranscript}\""
                        (uiState.assistantStatus == AssistantStatus.SPEAKING ||
                            uiState.assistantStatus == AssistantStatus.GENERATING_VOICE) &&
                            uiState.voiceResponsePreview.isNotBlank() ->
                            uiState.voiceResponsePreview.take(90)
                        else -> null
                    }
                    if (voiceBannerText != null) {
                        val isErrorBanner = !uiState.voiceErrorMessage.isNullOrBlank()
                        Surface(
                            onClick = if (isErrorBanner) onDismissVoiceError else onOpenVoiceScreen,
                            shape = RoundedCornerShape(18.dp),
                            color = if (isErrorBanner) {
                                Color(0xFF3E132B).copy(alpha = 0.90f)
                            } else {
                                ObsidianVoid.copy(alpha = 0.76f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isErrorBanner) Color(0xFFFB7185).copy(alpha = 0.65f)
                                else statusAccentColor.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .padding(bottom = 8.dp)
                                .testTag("home_voice_feedback_banner")
                        ) {
                            Text(
                                text = voiceBannerText,
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 12.5.sp,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }

                    // Floating Character Status Pill with live Audio Visualizer
                    FloatingCharacterStatusCard(
                        status = uiState.assistantStatus,
                        voiceRmsLevel = uiState.voiceRmsLevel,
                        accentColor = statusAccentColor,
                        onExpandVoice = onOpenVoiceScreen
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Sleep & Stop Controls above the 3 main circular buttons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isSleeping = uiState.assistantStatus == AssistantStatus.SLEEP
                        val isActive = uiState.assistantStatus == AssistantStatus.LISTENING ||
                            uiState.assistantStatus == AssistantStatus.PROCESSING ||
                            uiState.assistantStatus == AssistantStatus.GENERATING_VOICE ||
                            uiState.assistantStatus == AssistantStatus.SPEAKING

                        GlassActionChip(
                            icon = Icons.Rounded.Bedtime,
                            label = if (isSleeping) "Wake Up" else "Sleep",
                            isHighlighted = isSleeping,
                            highlightColor = SleepIndigo,
                            onClick = onToggleSleep,
                            modifier = Modifier.testTag("home_sleep_button")
                        )

                        GlassActionChip(
                            icon = Icons.Rounded.StopCircle,
                            label = "Stop",
                            isHighlighted = isActive,
                            highlightColor = NeonPink,
                            onClick = onStopAssistant,
                            modifier = Modifier.testTag("home_stop_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Bottom 3 Circular Buttons: Camera — Large Central Mic — Chat
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Camera Button
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            GlassCircleButton(
                                icon = Icons.Rounded.PhotoCamera,
                                contentDescription = "Open Camera Vision",
                                onClick = onOpenCameraScreen,
                                size = 58.dp,
                                iconSize = 25.dp,
                                isGlowing = false,
                                tint = TextPrimary,
                                containerColor = extended.glassDark,
                                modifier = Modifier.testTag("home_camera_button")
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Camera",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }

                        // 2. Large Central Voice Microphone Button
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CentralVoiceOrbButton(
                                status = uiState.assistantStatus,
                                pulseScale = pulseScale,
                                onClick = onVoiceMicClick
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (uiState.assistantStatus == AssistantStatus.LISTENING) {
                                    "Mic Active"
                                } else {
                                    "Voice"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.assistantStatus == AssistantStatus.LISTENING) {
                                    NeonCyan
                                } else {
                                    TextPrimary
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // 3. Chat Button
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            GlassCircleButton(
                                icon = Icons.AutoMirrored.Rounded.Chat,
                                contentDescription = "Open AI Chat",
                                onClick = onOpenChatScreen,
                                size = 58.dp,
                                iconSize = 25.dp,
                                isGlowing = false,
                                tint = TextPrimary,
                                containerColor = extended.glassDark,
                                modifier = Modifier.testTag("home_chat_button")
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Chat",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Bengali Status Text ("শুরু করুন" default + active state feedback)
                    GlassCard(
                        shape = RoundedCornerShape(50),
                        containerColor = ObsidianVoid.copy(alpha = 0.62f),
                        borderBrush = extended.subtleBorderBrush,
                        modifier = Modifier.testTag("home_bengali_status_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusAccentColor)
                            )
                            Text(
                                text = uiState.assistantStatus.labelBn,
                                fontFamily = HindSiliguriFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = TextPrimary
                            )
                            if (uiState.assistantStatus != AssistantStatus.IDLE) {
                                Text(
                                    text = "• শুরু করুন",
                                    fontFamily = HindSiliguriFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopHeader(
    aiModeLabel: String,
    isOnline: Boolean,
    onOpenMenu: () -> Unit,
    onCycleAiMode: () -> Unit
) {
    val extended = LocalTohidColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        GlassCircleButton(
            icon = Icons.Rounded.Menu,
            contentDescription = "Open navigation menu",
            onClick = onOpenMenu,
            size = 48.dp,
            iconSize = 23.dp,
            isGlowing = true,
            modifier = Modifier.testTag("home_menu_button")
        )

        TohidWordmarkLogo(
            showTagline = true,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        )

        Surface(
            onClick = onCycleAiMode,
            shape = RoundedCornerShape(50),
            color = extended.glassDark,
            border = BorderStroke(1.2.dp, extended.neonBorderBrush),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("home_mode_switch_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OnlineDot(isOnline = isOnline)
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Switch AI Mode",
                    tint = NeonPink,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = aiModeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FloatingCharacterStatusCard(
    status: AssistantStatus,
    voiceRmsLevel: Float,
    accentColor: Color,
    onExpandVoice: () -> Unit
) {
    val extended = LocalTohidColors.current
    GlassCard(
        shape = RoundedCornerShape(24.dp),
        containerColor = extended.glassDark.copy(alpha = 0.84f),
        borderBrush = Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.72f),
                NeonPurple.copy(alpha = 0.6f)
            )
        ),
        borderWidth = 1.2.dp,
        modifier = Modifier
            .fillMaxWidth(0.88f)
            .testTag("home_floating_status_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onExpandVoice)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (status == AssistantStatus.LISTENING) Icons.Rounded.Mic else Icons.Rounded.GraphicEq,
                    contentDescription = "AI state indicator",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.width(86.dp)) {
                Text(
                    text = status.labelEn.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    maxLines = 1
                )
                Text(
                    text = when (status) {
                        AssistantStatus.LISTENING -> "Mic active"
                        AssistantStatus.PROCESSING -> "Gemini AI"
                        AssistantStatus.GENERATING_VOICE -> "Voice gen"
                        AssistantStatus.SPEAKING -> "Male voice"
                        AssistantStatus.SLEEP -> "Paused"
                        AssistantStatus.ERROR -> "Voice error"
                        AssistantStatus.IDLE -> "Voice screen"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary.copy(alpha = 0.78f),
                    fontSize = 10.sp
                )
            }

            AudioWaveVisualizer(
                status = status,
                barCount = 18,
                voiceRmsLevel = voiceRmsLevel,
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
                    .padding(horizontal = 6.dp)
            )

            Surface(
                onClick = onExpandVoice,
                shape = CircleShape,
                color = NeonPurple.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f)),
                modifier = Modifier
                    .size(36.dp)
                    .testTag("home_expand_voice_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "Open full Voice Assistant screen",
                        tint = TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassActionChip(
    icon: ImageVector,
    label: String,
    isHighlighted: Boolean,
    highlightColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalTohidColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (isHighlighted) {
            highlightColor.copy(alpha = 0.24f)
        } else {
            extended.glassDark.copy(alpha = 0.85f)
        },
        border = BorderStroke(
            width = 1.dp,
            brush = if (isHighlighted) {
                Brush.linearGradient(listOf(highlightColor, NeonPurple))
            } else {
                extended.subtleBorderBrush
            }
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isHighlighted) highlightColor else TextSecondary,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun CentralVoiceOrbButton(
    status: AssistantStatus,
    pulseScale: Float,
    onClick: () -> Unit
) {
    val isActive = status == AssistantStatus.LISTENING ||
        status == AssistantStatus.PROCESSING ||
        status == AssistantStatus.GENERATING_VOICE ||
        status == AssistantStatus.SPEAKING
    val ringSize by animateDpAsState(
        targetValue = if (isActive) 92.dp else 84.dp,
        animationSpec = spring(),
        label = "voice_ring_size"
    )
    val glowBrush = Brush.linearGradient(
        colors = when (status) {
            AssistantStatus.LISTENING -> listOf(NeonCyan, NeonPurple, NeonPink)
            AssistantStatus.PROCESSING -> listOf(ElectricViolet, NeonCyan, NeonPurple)
            AssistantStatus.GENERATING_VOICE -> listOf(Color(0xFF38BDF8), NeonPurple, NeonPink)
            AssistantStatus.SLEEP -> listOf(SleepIndigo, ElectricViolet)
            AssistantStatus.ERROR -> listOf(Color(0xFFFB7185), NeonPink)
            else -> listOf(NeonPurple, NeonPink, ElectricViolet)
        }
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(94.dp)
    ) {
        Box(
            modifier = Modifier
                .size(ringSize)
                .scale(if (isActive) pulseScale else 1f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            NeonPink.copy(alpha = if (isActive) 0.42f else 0.22f),
                            NeonPurple.copy(alpha = if (isActive) 0.28f else 0.14f),
                            Color.Transparent
                        )
                    )
                )
        )

        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(2.2.dp, glowBrush),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(76.dp)
                .shadow(
                    elevation = if (isActive) 24.dp else 14.dp,
                    shape = CircleShape,
                    ambientColor = NeonPink,
                    spotColor = NeonPurple
                )
                .testTag("home_voice_mic_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                ElectricViolet.copy(alpha = 0.86f),
                                NeonPurple.copy(alpha = 0.88f),
                                NeonPink.copy(alpha = 0.86f)
                            )
                        )
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Activate Voice Assistant",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}
