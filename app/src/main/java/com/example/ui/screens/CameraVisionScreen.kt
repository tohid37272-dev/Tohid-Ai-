package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.ui.model.TohidUiState
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.LocalTohidColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnlineEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CameraVisionScreen(
    uiState: TohidUiState,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
    onSelectVisionMode: (String) -> Unit,
    onCaptureClick: () -> Unit,
    onQuestionChange: (String) -> Unit,
    onAskVisionClick: () -> Unit
) {
    val extended = LocalTohidColors.current
    val visionModes = listOf("Object", "Text / OCR", "Code Scan", "Bangla Lens")

    val infiniteTransition = rememberInfiniteTransition(label = "vision_scan")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_line_y"
    )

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
                    .widthIn(max = 580.dp)
                    .padding(bottom = 12.dp)
            ) {
                TohidScreenTopBar(
                    title = "Camera Vision",
                    subtitle = "Visual AI Lens • ${uiState.selectedVisionMode}",
                    onBackClick = onBackClick,
                    onMenuClick = onMenuClick
                )

                // Lens Mode Pills
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visionModes) { mode ->
                        val selected = uiState.selectedVisionMode == mode
                        Surface(
                            onClick = { onSelectVisionMode(mode) },
                            shape = RoundedCornerShape(50),
                            color = if (selected) NeonPurple.copy(alpha = 0.28f) else extended.glassSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) extended.neonBorderBrush else extended.subtleBorderBrush
                            ),
                            modifier = Modifier.testTag("vision_mode_${mode.lowercase()}")
                        ) {
                            Text(
                                text = mode,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) TextPrimary else TextSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Camera Preview Placeholder Frame
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .border(1.5.dp, extended.neonBorderBrush, RoundedCornerShape(28.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_vision_sample_1796309081572),
                        contentDescription = "Camera Vision preview frame",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Futuristic AR Corner Brackets & Scan Line Overlay
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 3.dp.toPx()
                        val cornerLen = 28.dp.toPx()
                        val pad = 20.dp.toPx()
                        val bracketColor = if (uiState.visionPreviewCaptured) OnlineEmerald else NeonCyan

                        // Top-left
                        drawLine(bracketColor, Offset(pad, pad), Offset(pad + cornerLen, pad), stroke, StrokeCap.Round)
                        drawLine(bracketColor, Offset(pad, pad), Offset(pad, pad + cornerLen), stroke, StrokeCap.Round)
                        // Top-right
                        drawLine(bracketColor, Offset(size.width - pad, pad), Offset(size.width - pad - cornerLen, pad), stroke, StrokeCap.Round)
                        drawLine(bracketColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + cornerLen), stroke, StrokeCap.Round)
                        // Bottom-left
                        drawLine(bracketColor, Offset(pad, size.height - pad), Offset(pad + cornerLen, size.height - pad), stroke, StrokeCap.Round)
                        drawLine(bracketColor, Offset(pad, size.height - pad), Offset(pad, size.height - pad - cornerLen), stroke, StrokeCap.Round)
                        // Bottom-right
                        drawLine(bracketColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - cornerLen, size.height - pad), stroke, StrokeCap.Round)
                        drawLine(bracketColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - cornerLen), stroke, StrokeCap.Round)

                        // Animated Scan Beam
                        val lineY = size.height * scanProgress
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, NeonPink, NeonCyan, Color.Transparent)
                            ),
                            start = Offset(pad, lineY),
                            end = Offset(size.width - pad, lineY),
                            strokeWidth = 2.5.dp.toPx()
                        )
                    }

                    // Top Preview Status Pill
                    GlassCard(
                        shape = RoundedCornerShape(50),
                        containerColor = ObsidianVoid.copy(alpha = 0.72f),
                        borderBrush = extended.subtleBorderBrush,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (uiState.visionPreviewCaptured) OnlineEmerald else NeonPink,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (uiState.visionPreviewCaptured) {
                                    "Frame Captured • Ready to Ask"
                                } else {
                                    "Camera Preview • ${uiState.selectedVisionMode}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                    }

                    // Capture / Gallery / Flip Row Overlaid Cleanly at Bottom of Viewfinder
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.85f))
                                )
                            )
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Image Selection Button
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            GlassCircleButton(
                                icon = Icons.Rounded.PhotoLibrary,
                                contentDescription = "Select image from gallery",
                                onClick = {
                                    onQuestionChange("Explain the code & desk items in this photo")
                                },
                                size = 50.dp,
                                modifier = Modifier.testTag("vision_gallery_button")
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Gallery",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }

                        // Capture Shutter Button
                        Surface(
                            onClick = onCaptureClick,
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(3.dp, extended.neonBorderBrush),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(74.dp)
                                .shadow(18.dp, CircleShape, ambientColor = NeonPink, spotColor = NeonPurple)
                                .testTag("vision_capture_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(ElectricViolet, NeonPurple, NeonPink)
                                        )
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "Capture visual frame",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        // Camera Switch Button (UI Concept)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            GlassCircleButton(
                                icon = Icons.Rounded.FlipCameraAndroid,
                                contentDescription = "Switch camera lens",
                                onClick = onCaptureClick,
                                size = 50.dp,
                                modifier = Modifier.testTag("vision_flip_button")
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Switch",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Ask AI Input Area
                GlassCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = extended.glassDark.copy(alpha = 0.92f),
                    borderBrush = extended.neonBorderBrush,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (uiState.visionQuestion.isEmpty()) {
                                Text(
                                    text = "Ask TOHID Vision about this frame...",
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 14.sp,
                                    color = TextMuted
                                )
                            }
                            BasicTextField(
                                value = uiState.visionQuestion,
                                onValueChange = onQuestionChange,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                                cursorBrush = SolidColor(NeonPink),
                                maxLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vision_ask_input")
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            onClick = onAskVisionClick,
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .testTag("vision_ask_send_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(listOf(NeonPurple, NeonPink))
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Ask AI about visual frame",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
