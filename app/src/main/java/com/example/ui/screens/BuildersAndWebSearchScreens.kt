package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GlassCard
import com.example.ui.components.TohidBackdrop
import com.example.ui.components.TohidScreenTopBar
import com.example.ui.model.AndroidAppBuilderState
import com.example.ui.model.AndroidProjectTemplate
import com.example.ui.model.WebSearchState
import com.example.ui.model.WebsiteBuilderState
import com.example.ui.model.WebsiteStack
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
fun WebsiteBuilderScreen(
    state: WebsiteBuilderState,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
    onProjectNameChange: (String) -> Unit,
    onTargetDirectoryChange: (String) -> Unit,
    onSelectStack: (WebsiteStack) -> Unit,
    onPromptChange: (String) -> Unit,
    onGenerateBlueprint: () -> Unit,
    onCreateAndRunInTermux: () -> Unit,
    onSaveToNotes: () -> Unit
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
                    .widthIn(max = 620.dp)
            ) {
                TohidScreenTopBar(
                    title = "Website Builder",
                    subtitle = "AI Project Creation + Termux Workflow",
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
                    GlassCard(
                        shape = RoundedCornerShape(22.dp),
                        borderBrush = extended.neonBorderBrush,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Web,
                                    contentDescription = "Website Builder",
                                    tint = NeonPink,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Website Project Studio",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }

                            OutlinedTextField(
                                value = state.projectName,
                                onValueChange = onProjectNameChange,
                                label = { Text("Project Name", color = TextSecondary, fontSize = 12.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonPink,
                                    unfocusedBorderColor = NeonPurple.copy(alpha = 0.4f),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("website_project_name_input")
                            )

                            OutlinedTextField(
                                value = state.targetDirectory,
                                onValueChange = onTargetDirectoryChange,
                                label = { Text("Termux Project Directory", color = TextSecondary, fontSize = 12.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = NeonPurple.copy(alpha = 0.4f),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(WebsiteStack.entries) { stack ->
                                    val selected = stack == state.selectedStack
                                    Surface(
                                        onClick = { onSelectStack(stack) },
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) NeonPurple.copy(alpha = 0.3f) else extended.glassSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) extended.neonBorderBrush else extended.subtleBorderBrush
                                        )
                                    ) {
                                        Text(
                                            text = stack.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) TextPrimary else TextSecondary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = state.selectedStack.runtimeHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )

                            OutlinedTextField(
                                value = state.prompt,
                                onValueChange = onPromptChange,
                                label = { Text("Website Features & Design Prompt", color = TextSecondary, fontSize = 12.sp) },
                                minLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonPink,
                                    unfocusedBorderColor = NeonPurple.copy(alpha = 0.4f),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("website_prompt_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onGenerateBlueprint,
                                    enabled = !state.isGenerating,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("website_generate_blueprint_button")
                                ) {
                                    if (state.isGenerating) {
                                        CircularProgressIndicator(
                                            color = NeonPink,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = "Generate Website Code",
                                            tint = NeonPink,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Generate Code", color = TextPrimary, fontSize = 13.sp)
                                    }
                                }

                                Button(
                                    onClick = onCreateAndRunInTermux,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("website_launch_termux_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Terminal,
                                        contentDescription = "Create Website in Termux",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Build via Termux", color = Color.White, fontSize = 13.sp)
                                }
                            }

                            if (!state.errorMessage.isNullOrBlank()) {
                                Text(
                                    text = state.errorMessage,
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 12.5.sp,
                                    color = Color(0xFFFCA5A5)
                                )
                            }
                        }
                    }

                    if (state.generatedBlueprint.isNotBlank()) {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            containerColor = ObsidianVoid.copy(alpha = 0.85f),
                            borderBrush = Brush.linearGradient(
                                listOf(NeonCyan.copy(alpha = 0.6f), NeonPurple.copy(alpha = 0.6f))
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Generated Website Blueprint",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = NeonCyan
                                    )
                                    OutlinedButton(
                                        onClick = onSaveToNotes,
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, OnlineEmerald.copy(alpha = 0.6f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BookmarkAdd,
                                            contentDescription = "Save to Notes",
                                            tint = OnlineEmerald,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Save Note", fontSize = 11.sp, color = OnlineEmerald)
                                    }
                                }
                                Text(
                                    text = state.generatedBlueprint,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = TextPrimary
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
fun AndroidAppBuilderScreen(
    state: AndroidAppBuilderState,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
    onAppNameChange: (String) -> Unit,
    onPackageNameChange: (String) -> Unit,
    onTargetDirectoryChange: (String) -> Unit,
    onSelectTemplate: (AndroidProjectTemplate) -> Unit,
    onPromptChange: (String) -> Unit,
    onGenerateSpec: () -> Unit,
    onBuildApkInTermux: () -> Unit,
    onSaveToNotes: () -> Unit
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
                    .widthIn(max = 620.dp)
            ) {
                TohidScreenTopBar(
                    title = "Android App Builder",
                    subtitle = "Kotlin Compose + Termux Gradle APK",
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
                    GlassCard(
                        shape = RoundedCornerShape(22.dp),
                        borderBrush = extended.neonBorderBrush,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Android,
                                    contentDescription = "Android App Builder",
                                    tint = OnlineEmerald,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Android Project & APK Workflow",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.appName,
                                    onValueChange = onAppNameChange,
                                    label = { Text("App Name", color = TextSecondary, fontSize = 12.sp) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonPink,
                                        unfocusedBorderColor = NeonPurple.copy(alpha = 0.4f),
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("android_builder_app_name")
                                )
                                OutlinedTextField(
                                    value = state.packageName,
                                    onValueChange = onPackageNameChange,
                                    label = { Text("Package Name", color = TextSecondary, fontSize = 12.sp) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = NeonPurple.copy(alpha = 0.4f),
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("android_builder_package_name")
                                )
                            }

                            OutlinedTextField(
                                value = state.targetDirectory,
                                onValueChange = onTargetDirectoryChange,
                                label = { Text("Termux Project Directory", color = TextSecondary, fontSize = 12.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = NeonPurple.copy(alpha = 0.4f),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(AndroidProjectTemplate.entries) { template ->
                                    val selected = template == state.selectedTemplate
                                    Surface(
                                        onClick = { onSelectTemplate(template) },
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) NeonPurple.copy(alpha = 0.3f) else extended.glassSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) extended.neonBorderBrush else extended.subtleBorderBrush
                                        )
                                    ) {
                                        Text(
                                            text = template.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) TextPrimary else TextSecondary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = state.selectedTemplate.summary,
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )

                            OutlinedTextField(
                                value = state.prompt,
                                onValueChange = onPromptChange,
                                label = { Text("App Screens & Features", color = TextSecondary, fontSize = 12.sp) },
                                minLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonPink,
                                    unfocusedBorderColor = NeonPurple.copy(alpha = 0.4f),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("android_builder_prompt_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onGenerateSpec,
                                    enabled = !state.isGenerating,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("android_builder_generate_spec_button")
                                ) {
                                    if (state.isGenerating) {
                                        CircularProgressIndicator(
                                            color = NeonPink,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = "Generate Android Spec",
                                            tint = NeonPink,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Generate Spec", color = TextPrimary, fontSize = 13.sp)
                                    }
                                }

                                Button(
                                    onClick = onBuildApkInTermux,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("android_builder_termux_apk_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Terminal,
                                        contentDescription = "Build APK in Termux",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Build APK (Termux)", color = Color.White, fontSize = 13.sp)
                                }
                            }

                            if (!state.errorMessage.isNullOrBlank()) {
                                Text(
                                    text = state.errorMessage,
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 12.5.sp,
                                    color = Color(0xFFFCA5A5)
                                )
                            }
                        }
                    }

                    if (state.generatedSpec.isNotBlank()) {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            containerColor = ObsidianVoid.copy(alpha = 0.85f),
                            borderBrush = Brush.linearGradient(
                                listOf(OnlineEmerald.copy(alpha = 0.6f), NeonCyan.copy(alpha = 0.6f))
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Generated Kotlin & Gradle Spec",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = OnlineEmerald
                                    )
                                    OutlinedButton(
                                        onClick = onSaveToNotes,
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, OnlineEmerald.copy(alpha = 0.6f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BookmarkAdd,
                                            contentDescription = "Save Android spec to Notes",
                                            tint = OnlineEmerald,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Save Note", fontSize = 11.sp, color = OnlineEmerald)
                                    }
                                }
                                Text(
                                    text = state.generatedSpec,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = TextPrimary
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
fun WebSearchScreen(
    state: WebSearchState,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
    onQueryChange: (String) -> Unit,
    onRunGeminiResearch: () -> Unit,
    onOpenBrowserSearch: () -> Unit,
    onSendToTermux: () -> Unit
) {
    val extended = LocalTohidColors.current
    val quickTopics = listOf(
        "Termux RUN_COMMAND API setup",
        "Jetpack Compose Material 3 guide",
        "Android Gradle assembleDebug Termux",
        "ElevenLabs voice API Bengali"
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
                    .widthIn(max = 620.dp)
            ) {
                TohidScreenTopBar(
                    title = "Web Search",
                    subtitle = "Gemini Research & Live Browser",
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
                    GlassCard(
                        shape = RoundedCornerShape(22.dp),
                        borderBrush = extended.neonBorderBrush,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = "Web Search",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Research & Live Search",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(quickTopics) { topic ->
                                    Surface(
                                        onClick = { onQueryChange(topic) },
                                        shape = RoundedCornerShape(50),
                                        color = extended.glassSurface,
                                        border = BorderStroke(1.dp, extended.subtleBorderBrush)
                                    ) {
                                        Text(
                                            text = topic,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = state.query,
                                onValueChange = onQueryChange,
                                placeholder = {
                                    Text(
                                        text = "Search documentation, packages, errors, or guides...",
                                        color = TextMuted,
                                        fontSize = 13.5.sp
                                    )
                                },
                                minLines = 2,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = NeonPurple.copy(alpha = 0.4f),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("web_search_query_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onRunGeminiResearch,
                                    enabled = !state.isSearching && state.query.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("web_search_research_button")
                                ) {
                                    if (state.isSearching) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = "Research with Gemini",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("AI Research", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }

                                OutlinedButton(
                                    onClick = onOpenBrowserSearch,
                                    enabled = state.query.isNotBlank(),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("web_search_browser_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open live search in browser",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Browser", color = NeonCyan, fontSize = 13.sp)
                                }
                            }

                            if (!state.errorMessage.isNullOrBlank()) {
                                Text(
                                    text = state.errorMessage,
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 12.5.sp,
                                    color = Color(0xFFFCA5A5)
                                )
                            }
                        }
                    }

                    if (state.synthesisOutput.isNotBlank()) {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            containerColor = ObsidianVoid.copy(alpha = 0.85f),
                            borderBrush = Brush.linearGradient(
                                listOf(NeonCyan.copy(alpha = 0.55f), NeonPurple.copy(alpha = 0.55f))
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Research Synthesis",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = NeonCyan
                                    )
                                    OutlinedButton(
                                        onClick = onSendToTermux,
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, NeonPink.copy(alpha = 0.6f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Terminal,
                                            contentDescription = "Execute via Termux Power",
                                            tint = NeonPink,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Use in Termux", fontSize = 11.sp, color = NeonPink)
                                    }
                                }
                                Text(
                                    text = state.synthesisOutput,
                                    fontFamily = HindSiliguriFontFamily,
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
}
