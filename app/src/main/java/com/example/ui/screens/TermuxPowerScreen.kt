package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.termux.TermuxAgentPhase
import com.example.termux.TermuxAgentState
import com.example.termux.TermuxConstants
import com.example.termux.TermuxLogEntry
import com.example.termux.TermuxPlanStep
import com.example.termux.TermuxStepStatus
import com.example.termux.termuxCapabilityPresets
import com.example.ui.components.GlassCard
import com.example.ui.components.TohidBackdrop
import com.example.ui.components.TohidScreenTopBar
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
fun TermuxPowerScreen(
    agentState: TermuxAgentState,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
    onRefreshEnvironment: () -> Unit,
    onRequestTermuxPermission: () -> Unit,
    onOpenTermuxApp: () -> Unit,
    onInstallTermux: () -> Unit,
    onInstructionChange: (String) -> Unit,
    onWorkdirChange: (String) -> Unit,
    onToggleBackgroundCapture: (Boolean) -> Unit,
    onToggleAutoAnalyzeErrors: (Boolean) -> Unit,
    onAnalyzeAndPlan: () -> Unit,
    onPendingCommandChange: (String) -> Unit,
    onApproveAndExecuteCurrentStep: () -> Unit,
    onRejectCurrentStep: () -> Unit,
    onResetWorkflow: () -> Unit
) {
    val extended = LocalTohidColors.current
    val context = LocalContext.current
    val env = agentState.environment
    val plan = agentState.activePlan
    val pendingStep = plan?.steps?.getOrNull(agentState.currentStepIndex)
        ?.takeIf { it.status == TermuxStepStatus.PENDING_APPROVAL }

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
                    .widthIn(max = 640.dp)
            ) {
                TohidScreenTopBar(
                    title = "Termux Power",
                    subtitle = "Autonomous Termux AI Agent",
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
                    // 1. Real Termux Environment & Permission Card
                    GlassCard(
                        shape = RoundedCornerShape(22.dp),
                        borderBrush = extended.neonBorderBrush,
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Terminal,
                                        contentDescription = "Termux integration status",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Real Termux Integration",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                }
                                OutlinedButton(
                                    onClick = onRefreshEnvironment,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, extended.subtleBorderBrush),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("termux_refresh_env_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Refresh Termux status",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Refresh", fontSize = 12.sp, color = TextSecondary)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EnvStatusPill(
                                    label = if (env.isTermuxInstalled) {
                                        "Termux Installed${env.termuxVersionName?.let { " ($it)" } ?: ""}"
                                    } else {
                                        "Termux Not Found"
                                    },
                                    isReady = env.isTermuxInstalled,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("termux_install_status")
                                )
                                EnvStatusPill(
                                    label = if (env.hasRunCommandPermission) {
                                        "RUN_COMMAND Granted"
                                    } else {
                                        "Permission Needed"
                                    },
                                    isReady = env.hasRunCommandPermission,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("termux_permission_status")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!env.isTermuxInstalled) {
                                    Button(
                                        onClick = onInstallTermux,
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonPink),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("termux_install_button")
                                    ) {
                                        Text("Get Termux (F-Droid)", color = Color.White, fontSize = 13.sp)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = onOpenTermuxApp,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("termux_open_app_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = "Open Termux app",
                                            tint = NeonCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Open Termux", color = NeonCyan, fontSize = 13.sp)
                                    }
                                }

                                if (!env.hasRunCommandPermission) {
                                    Button(
                                        onClick = onRequestTermuxPermission,
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("termux_grant_permission_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Security,
                                            contentDescription = "Grant RUN_COMMAND permission",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Grant Permission", color = Color.White, fontSize = 13.sp)
                                    }
                                }
                            }

                            // Setup helper for allow-external-apps
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianVoid.copy(alpha = 0.72f),
                                border = BorderStroke(
                                    1.dp,
                                    if (env.lastDetectedExternalAppsBlocked) {
                                        Brush.linearGradient(
                                            listOf(Color(0xFFFB7185), NeonPink)
                                        )
                                    } else {
                                        extended.subtleBorderBrush
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (env.lastDetectedExternalAppsBlocked) {
                                            "Termux Security Action Required: Enable allow-external-apps = true inside Termux:"
                                        } else {
                                            "One-time Termux Setup (run inside Termux app if external apps are blocked):"
                                        },
                                        fontFamily = HindSiliguriFontFamily,
                                        fontSize = 12.sp,
                                        color = if (env.lastDetectedExternalAppsBlocked) {
                                            Color(0xFFFCA5A5)
                                        } else {
                                            TextSecondary
                                        }
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = TermuxConstants.SETUP_EXTERNAL_APPS_CMD,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = NeonCyan,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        OutlinedButton(
                                            onClick = {
                                                copyToClipboard(
                                                    context = context,
                                                    label = "Termux external apps command",
                                                    text = TermuxConstants.SETUP_EXTERNAL_APPS_CMD
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy Termux setup command",
                                                tint = TextPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Copy", fontSize = 11.sp, color = TextPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Natural Language Instruction + Capability Presets
                    GlassCard(
                        shape = RoundedCornerShape(22.dp),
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
                                    text = "Autonomous Task Instruction",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NeonPink
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = NeonPurple.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = agentState.phase.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(termuxCapabilityPresets, key = { it.id }) { preset ->
                                    Surface(
                                        onClick = { onInstructionChange(preset.promptTemplate) },
                                        shape = RoundedCornerShape(50),
                                        color = extended.glassSurface,
                                        border = BorderStroke(1.dp, extended.subtleBorderBrush)
                                    ) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = agentState.instructionInput,
                                onValueChange = onInstructionChange,
                                placeholder = {
                                    Text(
                                        text = "Tell TOHID AI what to build, run, install, or debug in real Termux...",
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
                                    .testTag("termux_instruction_input")
                            )

                            OutlinedTextField(
                                value = agentState.workingDirectory,
                                onValueChange = onWorkdirChange,
                                label = { Text("Termux Working Directory", color = TextSecondary, fontSize = 12.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = NeonPurple.copy(alpha = 0.35f),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("termux_workdir_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Capture Real Output (Background Mode)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (agentState.runInBackgroundCapture) {
                                            "Runs via RUN_COMMAND and returns stdout/stderr/exitCode to AI"
                                        } else {
                                            "Opens directly inside visible Termux terminal UI"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                Switch(
                                    checked = agentState.runInBackgroundCapture,
                                    onCheckedChange = onToggleBackgroundCapture,
                                    colors = SwitchDefaults.colors(checkedTrackColor = ElectricViolet)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto-Diagnose Errors with Gemini",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Automatically propose approved follow-up fix commands on failure",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                Switch(
                                    checked = agentState.autoAnalyzeErrors,
                                    onCheckedChange = onToggleAutoAnalyzeErrors,
                                    colors = SwitchDefaults.colors(checkedTrackColor = NeonPink)
                                )
                            }

                            val isBusy = agentState.phase == TermuxAgentPhase.ANALYZING_INSTRUCTION ||
                                agentState.phase == TermuxAgentPhase.EXECUTING_IN_TERMUX ||
                                agentState.phase == TermuxAgentPhase.ANALYZING_ERROR ||
                                agentState.phase == TermuxAgentPhase.VERIFYING_RESULT

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onAnalyzeAndPlan,
                                    enabled = !isBusy && agentState.instructionInput.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("termux_plan_button")
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(agentState.phase.title, color = Color.White, fontSize = 13.sp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = "Analyze and create Termux plan",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Analyze & Plan", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (plan != null || agentState.logs.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = onResetWorkflow,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, extended.subtleBorderBrush),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("termux_reset_button")
                                    ) {
                                        Text("Reset", color = TextSecondary)
                                    }
                                }
                            }

                            if (!agentState.agentBannerError.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF4C0519).copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, Color(0xFFFB7185))
                                ) {
                                    Text(
                                        text = agentState.agentBannerError,
                                        fontFamily = HindSiliguriFontFamily,
                                        fontSize = 12.5.sp,
                                        color = Color(0xFFFECDD3),
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 3. Pending User Approval Card (MANDATORY GATE BEFORE EXECUTION)
                    if (pendingStep != null && agentState.phase == TermuxAgentPhase.AWAITING_APPROVAL) {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            containerColor = ObsidianVoid.copy(alpha = 0.9f),
                            borderBrush = Brush.linearGradient(listOf(NeonPink, NeonCyan)),
                            borderWidth = 1.5.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("termux_approval_card")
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
                                        text = if (pendingStep.isFixStep) {
                                            "Approve Fix Command (Step ${pendingStep.stepNumber})"
                                        } else {
                                            "Approval Required (Step ${pendingStep.stepNumber}/${plan.steps.size})"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = NeonPink,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = NeonCyan.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = pendingStep.riskLevel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyan,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = pendingStep.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                if (pendingStep.explanation.isNotBlank()) {
                                    Text(
                                        text = pendingStep.explanation,
                                        fontFamily = HindSiliguriFontFamily,
                                        fontSize = 13.sp,
                                        color = TextSecondary
                                    )
                                }

                                OutlinedTextField(
                                    value = agentState.editablePendingCommand,
                                    onValueChange = onPendingCommandChange,
                                    label = { Text("Exact Termux Bash Command (Editable)", color = NeonCyan, fontSize = 12.sp) },
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        color = TextPrimary
                                    ),
                                    minLines = 2,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = NeonPurple.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("termux_pending_command_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = onApproveAndExecuteCurrentStep,
                                        colors = ButtonDefaults.buttonColors(containerColor = OnlineEmerald),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("termux_approve_run_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Approve and execute in Termux",
                                            tint = ObsidianVoid,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Approve & Run",
                                            color = ObsidianVoid,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onRejectCurrentStep,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("termux_reject_step_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Reject or skip command",
                                            tint = Color(0xFFFCA5A5),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Skip", color = Color(0xFFFCA5A5))
                                    }
                                }
                            }
                        }
                    }

                    // 4. Gemini Analysis & Execution Plan Card
                    if (plan != null) {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("termux_plan_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Execution Plan",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NeonCyan
                                )
                                Text(
                                    text = plan.goalSummary,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = plan.analysis,
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 13.sp,
                                    color = TextSecondary
                                )
                                plan.steps.forEachIndexed { idx, step ->
                                    PlanStepRow(
                                        step = step,
                                        isActive = idx == agentState.currentStepIndex
                                    )
                                }
                            }
                        }
                    }

                    // 5. Real Error Diagnosis Card
                    if (!agentState.errorDiagnosis.isNullOrBlank()) {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            containerColor = Color(0xFF3B0764).copy(alpha = 0.65f),
                            borderBrush = Brush.linearGradient(listOf(Color(0xFFFB7185), NeonPink)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("termux_error_diagnosis_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = "Error analysis",
                                        tint = Color(0xFFFCA5A5),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Gemini Error Diagnosis",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFFFCA5A5)
                                    )
                                }
                                Text(
                                    text = agentState.errorDiagnosis,
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 13.sp,
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    // 6. Honest Verification Report Card
                    if (!agentState.finalHonestReport.isNullOrBlank()) {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            borderBrush = Brush.linearGradient(listOf(OnlineEmerald, NeonCyan)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("termux_final_report_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "Honest verification report",
                                        tint = OnlineEmerald,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Verified Execution Report",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = OnlineEmerald
                                    )
                                }
                                Text(
                                    text = agentState.finalHonestReport,
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    // 7. Actual Termux Output Console (Non-Simulated)
                    GlassCard(
                        shape = RoundedCornerShape(22.dp),
                        containerColor = ObsidianVoid.copy(alpha = 0.86f),
                        borderBrush = Brush.linearGradient(
                            listOf(NeonCyan.copy(alpha = 0.55f), NeonPurple.copy(alpha = 0.55f))
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("termux_output_log_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Real Termux Execution Output",
                                style = MaterialTheme.typography.titleSmall,
                                color = NeonCyan
                            )
                            if (agentState.logs.isEmpty()) {
                                Text(
                                    text = "No commands executed yet. Enter a task above and approve commands before they run in Termux.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            } else {
                                agentState.logs.forEach { entry ->
                                    TermuxLogEntryCard(entry = entry)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnvStatusPill(
    label: String,
    isReady: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isReady) OnlineEmerald.copy(alpha = 0.14f) else Color(0xFF4C0519).copy(alpha = 0.65f),
        border = BorderStroke(
            1.dp,
            if (isReady) OnlineEmerald.copy(alpha = 0.5f) else Color(0xFFFB7185).copy(alpha = 0.6f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = label,
                tint = if (isReady) OnlineEmerald else Color(0xFFFCA5A5),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 11.5.sp,
                color = if (isReady) OnlineEmerald else Color(0xFFFECDD3),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PlanStepRow(
    step: TermuxPlanStep,
    isActive: Boolean
) {
    val badgeColor = when (step.status) {
        TermuxStepStatus.SUCCEEDED -> OnlineEmerald
        TermuxStepStatus.FAILED -> Color(0xFFFB7185)
        TermuxStepStatus.APPROVED_RUNNING -> NeonCyan
        TermuxStepStatus.REJECTED -> TextMuted
        TermuxStepStatus.PENDING_APPROVAL -> if (isActive) NeonPink else TextSecondary
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianVoid.copy(alpha = if (isActive) 0.85f else 0.55f),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = if (isActive) 0.7f else 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${step.stepNumber}. ${step.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = step.status.name.replace('_', ' '),
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$ ${step.command}",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.5.sp,
                color = NeonCyan
            )
        }
    }
}

@Composable
private fun TermuxLogEntryCard(entry: TermuxLogEntry) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0A0416),
        border = BorderStroke(
            1.dp,
            if (entry.isError) Color(0xFFFB7185).copy(alpha = 0.6f) else NeonPurple.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (entry.isError) Color(0xFFFCA5A5) else OnlineEmerald
                )
                Text(
                    text = entry.timestampLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            if (!entry.command.isNullOrBlank()) {
                Text(
                    text = "$ ${entry.command}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    color = NeonCyan
                )
            }
            if (entry.exitCode != null) {
                Text(
                    text = "exitCode=${entry.exitCode}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = if (entry.exitCode == 0) OnlineEmerald else Color(0xFFFCA5A5)
                )
            }
            if (entry.note.isNotBlank()) {
                Text(
                    text = entry.note,
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
            if (entry.stdout.isNotBlank()) {
                Text(
                    text = entry.stdout,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    color = TextPrimary
                )
            }
            if (entry.stderr.isNotBlank()) {
                Text(
                    text = "STDERR:\n${entry.stderr}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    color = Color(0xFFFCA5A5)
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "Copied setup command", Toast.LENGTH_SHORT).show()
}
