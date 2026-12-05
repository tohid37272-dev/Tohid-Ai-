package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.TohidBackdrop
import com.example.ui.components.TohidScreenTopBar
import com.example.ui.components.TohidWordmarkLogo
import com.example.ui.model.toolWorkspacePresets
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.LocalTohidColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ToolWorkspaceScreen(
    toolId: String,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    val preset = toolWorkspacePresets[toolId] ?: toolWorkspacePresets.values.first()
    val extended = LocalTohidColors.current
    var draftInput by remember(toolId) { mutableStateOf("") }
    var selectedChip by remember(toolId) { mutableStateOf(preset.quickChips.first()) }
    var previewTriggered by remember(toolId) { mutableStateOf(false) }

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
                    title = preset.title,
                    subtitle = preset.subtitle,
                    onBackClick = onBackClick,
                    onMenuClick = onMenuClick
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Module Badge
                    GlassCard(
                        shape = RoundedCornerShape(22.dp),
                        borderBrush = extended.neonBorderBrush,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(listOf(ElectricViolet, NeonPink))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = preset.icon,
                                    contentDescription = preset.title,
                                    tint = Color.White,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${preset.subtitle} • UI Workspace",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    // Quick Preset Chips
                    LazyRow(
                        contentPadding = PaddingValues(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(preset.quickChips) { chip ->
                            val selected = selectedChip == chip
                            Surface(
                                onClick = {
                                    selectedChip = chip
                                    draftInput = chip
                                },
                                shape = RoundedCornerShape(50),
                                color = if (selected) NeonPurple.copy(alpha = 0.28f) else extended.glassSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) extended.neonBorderBrush else extended.subtleBorderBrush
                                )
                            ) {
                                Text(
                                    text = chip,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) TextPrimary else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // Workspace Input Card
                    GlassCard(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Workspace Input",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonPink
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = draftInput,
                                onValueChange = { draftInput = it },
                                placeholder = {
                                    Text(
                                        text = preset.inputHint,
                                        color = TextMuted,
                                        fontSize = 13.5.sp
                                    )
                                },
                                minLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonPink,
                                    unfocusedBorderColor = NeonPurple.copy(alpha = 0.4f),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tool_workspace_input")
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { previewTriggered = !previewTriggered },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("tool_workspace_action_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = preset.primaryActionLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Output Preview Card
                    GlassCard(
                        shape = RoundedCornerShape(22.dp),
                        containerColor = ObsidianVoid.copy(alpha = 0.8f),
                        borderBrush = Brush.linearGradient(
                            listOf(NeonCyan.copy(alpha = 0.55f), NeonPurple.copy(alpha = 0.55f))
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = preset.previewTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NeonCyan
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = NeonPurple.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = if (previewTriggered) "UI Refreshed" else "Design Preview",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            val isCodeTool = toolId in listOf(
                                "termux_power",
                                "website_builder",
                                "android_app_builder",
                                "python_support",
                                "script_executor"
                            )
                            Text(
                                text = preset.previewOutput,
                                fontFamily = if (isCodeTool) FontFamily.Monospace else HindSiliguriFontFamily,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AboutScreen(
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    val extended = LocalTohidColors.current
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
                    .widthIn(max = 580.dp)
            ) {
                TohidScreenTopBar(
                    title = "About TOHID AI",
                    subtitle = "Identity & Experience",
                    onBackClick = onBackClick,
                    onMenuClick = onMenuClick
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_tohid_avatar_1796309081534),
                        contentDescription = "TOHID AI Male Virtual Companion",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, extended.neonBorderBrush, CircleShape)
                    )

                    TohidWordmarkLogo(showTagline = true)

                    GlassCard(
                        shape = RoundedCornerShape(24.dp),
                        borderBrush = extended.neonBorderBrush,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Next-Generation Bilingual AI Companion",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "TOHID AI combines a warm, realistic male virtual companion with futuristic dark-amethyst glassmorphism, live audio waveform visuals, Camera Vision, smart notes, and developer tools built for both English and বাংলা.",
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    GlassCard(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AboutDetailRow("Application", "TOHID AI")
                            AboutDetailRow("Edition", "UI Prototype v1.0")
                            AboutDetailRow("Design System", "Material 3 • Neon Glass")
                            AboutDetailRow("Languages", "English & বাংলা")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted
        )
        Text(
            text = value,
            fontFamily = HindSiliguriFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = TextPrimary
        )
    }
}
