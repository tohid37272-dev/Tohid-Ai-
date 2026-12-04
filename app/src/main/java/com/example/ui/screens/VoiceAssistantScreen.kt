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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
    onSelectStatus: (AssistantStatus) -> Unit,
    onStopVoice: () -> Unit
) {
    val activeStatus = if (uiState.assistantStatus == AssistantStatus.SLEEP) {
        AssistantStatus.LISTENING
    } else {
        uiState.assistantStatus
    }
    val extended = LocalTohidColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "voice_orb")
    val ringScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = if (activeStatus == AssistantStatus.IDLE) 1.02f else 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (activeStatus == AssistantStatus.SPEAKING) 780 else 1200,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voice_orb_scale"
    )

    val statusColor by animateColorAsState(
        targetValue = when (activeStatus) {
            AssistantStatus.LISTENING -> NeonCyan
            AssistantStatus.SPEAKING -> NeonPink
            else -> NeonPurple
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
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                TohidScreenTopBar(
                    title = "Voice Assistant",
                    subtitle = "আপনার কণ্ঠ, আমার জগৎ",
                    onBackClick = onBackClick,
                    onMenuClick = onMenuClick
                )

                // Status Mode Selector (Listening / Speaking / Ready)
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VoiceStatePill(
                        label = "Listening",
                        selected = activeStatus == AssistantStatus.LISTENING,
                        accent = NeonCyan,
                        onClick = { onSelectStatus(AssistantStatus.LISTENING) },
                        modifier = Modifier.testTag("voice_state_listening")
                    )
                    VoiceStatePill(
                        label = "Speaking",
                        selected = activeStatus == AssistantStatus.SPEAKING,
                        accent = NeonPink,
                        onClick = { onSelectStatus(AssistantStatus.SPEAKING) },
                        modifier = Modifier.testTag("voice_state_speaking")
                    )
                    VoiceStatePill(
                        label = "Standby",
                        selected = activeStatus == AssistantStatus.IDLE,
                        accent = OnlineEmerald,
                        onClick = { onSelectStatus(AssistantStatus.IDLE) },
                        modifier = Modifier.testTag("voice_state_idle")
                    )
                }

                // Large Central Microphone & Avatar Orb Visualization
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(230.dp)
                    ) {
                        // Outer pulsing aura
                        Box(
                            modifier = Modifier
                                .size(220.dp)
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
                        // Middle neon ring
                        Box(
                            modifier = Modifier
                                .size(172.dp)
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
                        // Inner Mic Core
                        Surface(
                            onClick = {
                                val next = when (activeStatus) {
                                    AssistantStatus.IDLE -> AssistantStatus.LISTENING
                                    AssistantStatus.LISTENING -> AssistantStatus.SPEAKING
                                    else -> AssistantStatus.IDLE
                                }
                                onSelectStatus(next)
                            },
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(2.dp, extended.neonBorderBrush),
                            modifier = Modifier
                                .size(124.dp)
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
                                Icon(
                                    imageVector = if (activeStatus == AssistantStatus.SPEAKING) {
                                        Icons.Rounded.GraphicEq
                                    } else {
                                        Icons.Rounded.Mic
                                    },
                                    contentDescription = "Voice orb microphone",
                                    tint = Color.White,
                                    modifier = Modifier.size(52.dp)
                                )
                            }
                        }

                        // Small consistent Male AI Avatar badge on orb rim
                        Image(
                            painter = painterResource(id = R.drawable.img_tohid_avatar_1796309081534),
                            contentDescription = "TOHID Male AI Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 26.dp, bottom = 22.dp)
                                .size(44.dp)
                                .clip(CircleShape)
                                .border(2.dp, statusColor, CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = when (activeStatus) {
                            AssistantStatus.LISTENING -> "Listening to you..."
                            AssistantStatus.SPEAKING -> "TOHID is speaking..."
                            else -> "Tap mic to begin"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = activeStatus.labelBn,
                        fontFamily = HindSiliguriFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = statusColor
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Full-width Audio Waveform Card
                    GlassCard(
                        shape = RoundedCornerShape(24.dp),
                        borderBrush = Brush.linearGradient(listOf(statusColor.copy(alpha = 0.6f), NeonPurple)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AudioWaveVisualizer(
                                status = activeStatus,
                                barCount = 30,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = when (activeStatus) {
                                    AssistantStatus.LISTENING ->
                                        "\"Hey TOHID, আজকের কাজের নোটগুলো বাংলায় সাজিয়ে দাও...\""
                                    AssistantStatus.SPEAKING ->
                                        "\"অবশ্যই! আমি আপনার নোটগুলো গুছিয়ে দিচ্ছি।\""
                                    else ->
                                        "\"শুরু করুন — Say 'Hey TOHID' or tap the microphone\""
                                },
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 13.5.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Prominent Stop Button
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
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 14.dp),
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

@Composable
private fun VoiceStatePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) accent.copy(alpha = 0.22f) else LocalTohidColors.current.glassSurface,
        border = BorderStroke(
            1.dp,
            if (selected) SolidColor(accent) else LocalTohidColors.current.subtleBorderBrush
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) TextPrimary else TextSecondary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}
