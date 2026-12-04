package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.OnlineDot
import com.example.ui.components.TohidBackdrop
import com.example.ui.components.TohidScreenTopBar
import com.example.ui.model.TohidUiState
import com.example.ui.model.TohidUiViewModel
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.LocalTohidColors
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: TohidUiState,
    viewModel: TohidUiViewModel,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val extended = LocalTohidColors.current
    val languages = listOf("English & বাংলা", "English", "বাংলা")
    val voiceProfiles = listOf("Tohid Natural (Male)", "Tohid Deep Studio", "Tohid Crisp")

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
                    subtitle = "Companion preferences & UI theme",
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
                                        text = "Male AI Persona • ${uiState.aiMode.fullLabel}",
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

                    // 2. Voice Settings
                    item {
                        SettingsSectionCard(
                            icon = Icons.Rounded.GraphicEq,
                            title = "Voice Settings",
                            accent = NeonPink
                        ) {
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
                            Spacer(modifier = Modifier.height(14.dp))
                            SettingsSliderRow(
                                label = "Speaking Speed",
                                valueLabel = String.format(Locale.US, "%.1fx", uiState.voiceSpeed),
                                value = uiState.voiceSpeed,
                                valueRange = 0.7f..1.5f,
                                onValueChange = viewModel::updateVoiceSpeed
                            )
                            SettingsSliderRow(
                                label = "Voice Tone Depth",
                                valueLabel = String.format(Locale.US, "%.1f", uiState.voicePitch),
                                value = uiState.voicePitch,
                                valueRange = 0.7f..1.3f,
                                onValueChange = viewModel::updateVoicePitch
                            )
                            SettingsToggleRow(
                                title = "Hey TOHID Wake Word",
                                subtitle = "Hands-free voice trigger preview",
                                checked = uiState.wakeWordEnabled,
                                onCheckedChange = viewModel::setWakeWordEnabled,
                                testTag = "settings_wake_word_switch"
                            )
                        }
                    }

                    // 3. Appearance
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

                    // 4. AI Preferences
                    item {
                        SettingsSectionCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "AI Preferences",
                            accent = Color(0xFF38BDF8)
                        ) {
                            SettingsToggleRow(
                                title = "Context Memory",
                                subtitle = "Keep workspace context across tools",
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

                    // 5. Language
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

                    // 6. Privacy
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

                    // 7. About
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
                                        text = "UI Design Concept v1.0 • Futuristic Companion",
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
