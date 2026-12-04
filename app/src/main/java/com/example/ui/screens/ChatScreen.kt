package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.TohidBackdrop
import com.example.ui.components.TohidScreenTopBar
import com.example.ui.model.ChatMessage
import com.example.ui.model.TohidUiState
import com.example.ui.theme.DeepAmethyst
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.LocalTohidColors
import com.example.ui.theme.MidnightPlum
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    uiState: TohidUiState,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
    onOpenVoiceScreen: () -> Unit,
    onOpenCameraScreen: () -> Unit,
    onInputChange: (String) -> Unit,
    onSendMessage: () -> Unit
) {
    val extended = LocalTohidColors.current
    var showAttachmentSheet by remember { mutableStateOf(false) }

    val quickPrompts = remember {
        listOf(
            "বাংলায় বুঝিয়ে বলো",
            "Design Kotlin UI",
            "Write Termux script",
            "Summarize notes"
        )
    }

    TohidBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
            ) {
                TohidScreenTopBar(
                    title = "TOHID AI Chat",
                    subtitle = "${uiState.aiMode.fullLabel} • Online",
                    onBackClick = onBackClick,
                    onMenuClick = onMenuClick
                )

                // Quick prompt suggestion chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickPrompts) { prompt ->
                        Surface(
                            onClick = { onInputChange(prompt) },
                            shape = RoundedCornerShape(50),
                            color = extended.glassSurface,
                            border = BorderStroke(1.dp, extended.subtleBorderBrush),
                            modifier = Modifier.testTag("chat_prompt_chip")
                        ) {
                            Text(
                                text = prompt,
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 12.5.sp,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Message History
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = uiState.chatMessages, key = { it.id }) { msg ->
                        ChatBubbleItem(message = msg)
                    }
                }

                // Bottom Input Composer
                GlassCard(
                    shape = RoundedCornerShape(26.dp),
                    containerColor = extended.glassDark.copy(alpha = 0.92f),
                    borderBrush = extended.neonBorderBrush,
                    borderWidth = 1.1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassCircleButton(
                            icon = Icons.Rounded.AttachFile,
                            contentDescription = "Attach file or image",
                            onClick = { showAttachmentSheet = true },
                            size = 44.dp,
                            iconSize = 20.dp,
                            containerColor = Color.Transparent,
                            modifier = Modifier.testTag("chat_attach_button")
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (uiState.chatInput.isEmpty()) {
                                Text(
                                    text = "Ask TOHID anything... (EN / বাংলা)",
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 14.sp,
                                    color = TextMuted
                                )
                            }
                            BasicTextField(
                                value = uiState.chatInput,
                                onValueChange = onInputChange,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = TextPrimary,
                                    fontFamily = HindSiliguriFontFamily
                                ),
                                cursorBrush = SolidColor(NeonPink),
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_message_input")
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        GlassCircleButton(
                            icon = Icons.Rounded.Mic,
                            contentDescription = "Voice input",
                            onClick = onOpenVoiceScreen,
                            size = 44.dp,
                            iconSize = 20.dp,
                            tint = NeonPurple,
                            containerColor = NeonPurple.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("chat_mic_button")
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Surface(
                            onClick = onSendMessage,
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(46.dp)
                                .testTag("chat_send_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(ElectricViolet, NeonPurple, NeonPink)
                                        )
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send message",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showAttachmentSheet) {
            ModalBottomSheet(
                onDismissRequest = { showAttachmentSheet = false },
                containerColor = DeepAmethyst,
                contentColor = TextPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Attach to TOHID AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Choose an input source for your prompt",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AttachmentOptionCard(
                            icon = Icons.Rounded.PhotoCamera,
                            label = "Camera",
                            accent = NeonPink,
                            onClick = {
                                showAttachmentSheet = false
                                onOpenCameraScreen()
                            }
                        )
                        AttachmentOptionCard(
                            icon = Icons.Rounded.Image,
                            label = "Gallery",
                            accent = NeonPurple,
                            onClick = {
                                showAttachmentSheet = false
                                onInputChange("[Attached: workspace_preview.jpg] ")
                            }
                        )
                        AttachmentOptionCard(
                            icon = Icons.Rounded.Description,
                            label = "Document",
                            accent = Color(0xFF38BDF8),
                            onClick = {
                                showAttachmentSheet = false
                                onInputChange("[Attached: project_brief.pdf] ")
                            }
                        )
                        AttachmentOptionCard(
                            icon = Icons.Rounded.Code,
                            label = "Code",
                            accent = Color(0xFF22F3A8),
                            onClick = {
                                showAttachmentSheet = false
                                onInputChange("[Attached: MainActivity.kt] ")
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(message: ChatMessage) {
    val extended = LocalTohidColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isFromUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!message.isFromUser) {
            Image(
                painter = painterResource(id = R.drawable.img_tohid_avatar_1796309081534),
                contentDescription = "TOHID AI avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .border(1.dp, extended.neonBorderBrush, CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        val bubbleShape = if (message.isFromUser) {
            RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
        } else {
            RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
        }

        val containerBrush = if (message.isFromUser) {
            Brush.linearGradient(
                listOf(
                    ElectricViolet.copy(alpha = 0.72f),
                    NeonPink.copy(alpha = 0.56f)
                )
            )
        } else {
            Brush.linearGradient(
                listOf(
                    MidnightPlum.copy(alpha = 0.92f),
                    DeepAmethyst.copy(alpha = 0.88f)
                )
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .clip(bubbleShape)
                .background(containerBrush)
                .border(
                    BorderStroke(
                        1.dp,
                        if (message.isFromUser) NeonPink.copy(alpha = 0.45f)
                        else NeonPurple.copy(alpha = 0.4f)
                    ),
                    bubbleShape
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (message.badge != null) {
                Text(
                    text = message.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonPink,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(3.dp))
            }
            Text(
                text = message.text,
                fontFamily = HindSiliguriFontFamily,
                fontSize = 14.5.sp,
                lineHeight = 21.sp,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = message.timestamp,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary.copy(alpha = 0.72f),
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

@Composable
private fun AttachmentOptionCard(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary
        )
    }
}
