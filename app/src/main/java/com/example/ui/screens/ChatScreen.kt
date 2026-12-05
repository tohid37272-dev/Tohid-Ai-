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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.remote.supportedGeminiModels
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.MarkdownMessageText
import com.example.ui.components.TohidBackdrop
import com.example.ui.components.TohidScreenTopBar
import com.example.ui.model.AssistantStatus
import com.example.ui.model.ChatMessage
import com.example.ui.model.ConversationSummary
import com.example.ui.model.TohidUiState
import com.example.ui.theme.DeepAmethyst
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.LocalTohidColors
import com.example.ui.theme.MidnightPlum
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.OnlineEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    uiState: TohidUiState,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
    onOpenVoiceScreen: () -> Unit,
    onOpenCameraScreen: () -> Unit,
    onOpenSettings: () -> Unit,
    onInputChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onRetryMessage: (String) -> Unit,
    onNewConversation: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onClearConversation: () -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit = {},
    onStopSpeaking: () -> Unit = {},
    onDismissError: () -> Unit = {}
) {
    val extended = LocalTohidColors.current
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val activeModelName = remember(uiState.selectedModelId) {
        supportedGeminiModels.firstOrNull { it.id == uiState.selectedModelId }?.displayName
            ?: uiState.selectedModelId
    }

    val quickPrompts = remember {
        listOf(
            "বাংলায় বুঝিয়ে বলো",
            "Python বা Kotlin কোড লিখো",
            "Explain AI simply",
            "ইংরেজি থেকে বাংলা করো"
        )
    }

    LaunchedEffect(
        uiState.chatMessages.size,
        uiState.chatMessages.lastOrNull()?.text?.length
    ) {
        if (uiState.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.chatMessages.lastIndex)
        }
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
                    subtitle = if (uiState.isStreaming) {
                        "উত্তর লিখছে... • $activeModelName"
                    } else {
                        "${uiState.activeConversationTitle} • $activeModelName"
                    },
                    onBackClick = onBackClick,
                    onMenuClick = onMenuClick
                )

                // Conversation management & model status strip
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        ChatActionPill(
                            icon = Icons.Rounded.Forum,
                            label = "ইতিহাস (${uiState.conversations.size})",
                            accent = NeonPurple,
                            testTag = "chat_history_button",
                            onClick = { showHistorySheet = true }
                        )
                    }
                    item {
                        ChatActionPill(
                            icon = Icons.Rounded.AddComment,
                            label = "নতুন চ্যাট",
                            accent = NeonPink,
                            testTag = "chat_new_chat_button",
                            onClick = onNewConversation
                        )
                    }
                    item {
                        ChatActionPill(
                            icon = Icons.Rounded.DeleteSweep,
                            label = "মুছুন",
                            accent = Color(0xFFFB7185),
                            testTag = "chat_clear_button",
                            onClick = { showClearDialog = true }
                        )
                    }
                    item {
                        if (uiState.assistantStatus == AssistantStatus.SPEAKING ||
                            uiState.assistantStatus == AssistantStatus.GENERATING_VOICE ||
                            uiState.isVoicePaused
                        ) {
                            ChatActionPill(
                                icon = Icons.Rounded.StopCircle,
                                label = if (uiState.assistantStatus == AssistantStatus.GENERATING_VOICE) {
                                    "ভয়েস বাতিল"
                                } else {
                                    "কথা থামান"
                                },
                                accent = NeonPink,
                                testTag = "chat_stop_speaking_button",
                                onClick = onStopSpeaking
                            )
                        } else {
                            ChatActionPill(
                                icon = if (uiState.autoSpeakResponses) {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                },
                                label = if (uiState.autoSpeakResponses) "ভয়েস চালু" else "ভয়েস বন্ধ",
                                accent = if (uiState.autoSpeakResponses) NeonCyan else TextMuted,
                                testTag = "chat_auto_speak_toggle",
                                onClick = { onToggleAutoSpeak(!uiState.autoSpeakResponses) }
                            )
                        }
                    }
                    item {
                        ChatActionPill(
                            icon = Icons.Rounded.Settings,
                            label = if (uiState.hasSavedApiKey) activeModelName else "API Key সেট করুন",
                            accent = if (uiState.hasSavedApiKey) OnlineEmerald else Color(0xFFFBBF24),
                            testTag = "chat_model_settings_chip",
                            onClick = onOpenSettings
                        )
                    }
                }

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
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = uiState.chatMessages, key = { it.id }) { msg ->
                        ChatBubbleItem(
                            message = msg,
                            onRetryClick = { onRetryMessage(msg.id) },
                            onOpenSettings = onOpenSettings
                        )
                    }
                }

                // Optional inline error banner (chat or voice engine notice)
                val inlineError = uiState.chatErrorMessage ?: uiState.voiceErrorMessage
                if (!inlineError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF3B1228).copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .testTag("chat_error_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = inlineError,
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 12.5.sp,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onOpenSettings) {
                                Text(
                                    text = "Settings",
                                    color = NeonPink,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            IconButton(
                                onClick = {
                                    onDismissError()
                                    onStopSpeaking()
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss error",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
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
                            enabled = !uiState.isStreaming,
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
                                if (uiState.isStreaming) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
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
        }

        if (showClearDialog) {
            AlertDialog(
                onDismissRequest = { showClearDialog = false },
                containerColor = DeepAmethyst,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = {
                    Text(
                        text = "কথোপকথন পরিষ্কার করবেন?",
                        fontFamily = HindSiliguriFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "বর্তমান কথোপকথনের সব বার্তা মুছে যাবে এবং নতুন করে শুরু হবে। আপনি কি নিশ্চিত?",
                        fontFamily = HindSiliguriFontFamily
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showClearDialog = false
                            onClearConversation()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPink),
                        modifier = Modifier.testTag("confirm_clear_chat_button")
                    ) {
                        Text("মুছে ফেলুন", fontFamily = HindSiliguriFontFamily, color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showClearDialog = false },
                        modifier = Modifier.testTag("cancel_clear_chat_button")
                    ) {
                        Text("বাতিল", fontFamily = HindSiliguriFontFamily, color = TextSecondary)
                    }
                }
            )
        }

        if (showHistorySheet) {
            ModalBottomSheet(
                onDismissRequest = { showHistorySheet = false },
                containerColor = DeepAmethyst,
                contentColor = TextPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "সংরক্ষিত কথোপকথন",
                                fontFamily = HindSiliguriFontFamily,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "${uiState.conversations.size} টি চ্যাট লোকালি সংরক্ষিত আছে",
                                fontFamily = HindSiliguriFontFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Button(
                            onClick = {
                                showHistorySheet = false
                                onNewConversation()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                            modifier = Modifier.testTag("sheet_new_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddComment,
                                contentDescription = "Start new conversation",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("নতুন চ্যাট", fontFamily = HindSiliguriFontFamily)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                    ) {
                        items(uiState.conversations, key = { it.id }) { conv ->
                            ConversationHistoryRow(
                                conversation = conv,
                                isActive = conv.id == uiState.activeConversationId,
                                onSelect = {
                                    showHistorySheet = false
                                    onSelectConversation(conv.id)
                                },
                                onDelete = { onDeleteConversation(conv.id) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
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
private fun ChatActionPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontFamily = HindSiliguriFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ConversationHistoryRow(
    conversation: ConversationSummary,
    isActive: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val extended = LocalTohidColors.current
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) NeonPurple.copy(alpha = 0.22f) else extended.glassDark,
        border = BorderStroke(
            width = 1.dp,
            brush = if (isActive) extended.neonBorderBrush else extended.subtleBorderBrush
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("conversation_item_${conversation.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = conversation.title,
                    fontFamily = HindSiliguriFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${conversation.modelId} • ${conversation.updatedLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_conversation_${conversation.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete conversation",
                    tint = Color(0xFFFB7185)
                )
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    onRetryClick: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val extended = LocalTohidColors.current
    val clipboard = LocalClipboardManager.current
    var copied by remember(message.id) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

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

        val containerBrush = when {
            message.isError -> Brush.linearGradient(
                listOf(
                    Color(0xFF3E132B).copy(alpha = 0.94f),
                    DeepAmethyst.copy(alpha = 0.90f)
                )
            )
            message.isFromUser -> Brush.linearGradient(
                listOf(
                    ElectricViolet.copy(alpha = 0.72f),
                    NeonPink.copy(alpha = 0.56f)
                )
            )
            else -> Brush.linearGradient(
                listOf(
                    MidnightPlum.copy(alpha = 0.92f),
                    DeepAmethyst.copy(alpha = 0.88f)
                )
            )
        }

        val borderColor = when {
            message.isError -> Color(0xFFFB7185).copy(alpha = 0.65f)
            message.isFromUser -> NeonPink.copy(alpha = 0.45f)
            else -> NeonPurple.copy(alpha = 0.4f)
        }

        Column(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(bubbleShape)
                .background(containerBrush)
                .border(BorderStroke(1.dp, borderColor), bubbleShape)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (message.badge != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = message.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.isError) Color(0xFFFB7185) else NeonPink,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (message.isStreaming) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "• লিখছে...",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 11.sp,
                            color = NeonCyan
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
            }

            if (message.isStreaming && message.text.isBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    CircularProgressIndicator(
                        color = NeonPink,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "TOHID চিন্তা করছে...",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 13.5.sp,
                        color = TextSecondary
                    )
                }
            } else if (message.isFromUser || message.isError) {
                Text(
                    text = message.text,
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp,
                    color = TextPrimary
                )
            } else {
                MarkdownMessageText(
                    markdown = message.text,
                    textColor = TextPrimary
                )
            }

            if (message.isError) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onRetryClick,
                        shape = RoundedCornerShape(10.dp),
                        color = NeonPink.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, NeonPink.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("chat_retry_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Retry request",
                                tint = NeonPink,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "আবার চেষ্টা করুন",
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 12.sp,
                                color = TextPrimary
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(10.dp),
                        color = extended.glassDark,
                        border = BorderStroke(1.dp, extended.subtleBorderBrush),
                        modifier = Modifier.testTag("chat_error_settings_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Open AI Settings",
                                tint = NeonCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(5.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (!message.isFromUser && !message.isError && message.text.isNotBlank() && !message.isStreaming) {
                    Surface(
                        onClick = {
                            clipboard.setText(AnnotatedString(message.text))
                            copied = true
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.06f),
                        modifier = Modifier.testTag("chat_copy_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = "Copy AI response",
                                tint = if (copied) OnlineEmerald else TextSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (copied) "কপি হয়েছে" else "কপি",
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 11.sp,
                                color = if (copied) OnlineEmerald else TextSecondary
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Text(
                    text = message.timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary.copy(alpha = 0.72f)
                )
            }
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
