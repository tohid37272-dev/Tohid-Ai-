package com.example.termux

import androidx.compose.runtime.Immutable

enum class TermuxAgentPhase(
    val stepNumber: Int,
    val title: String,
    val titleBn: String
) {
    IDLE(0, "Ready", "প্রস্তুত"),
    ANALYZING_INSTRUCTION(2, "Analyzing with Gemini", "Gemini দিয়ে বিশ্লেষণ চলছে..."),
    AWAITING_APPROVAL(6, "Awaiting User Approval", "অনুমোদনের অপেক্ষায়"),
    EXECUTING_IN_TERMUX(7, "Executing in Termux", "Termux-এ চলছে..."),
    ANALYZING_ERROR(9, "Analyzing Error", "ত্রুটি বিশ্লেষণ ও সমাধান তৈরি হচ্ছে..."),
    VERIFYING_RESULT(11, "Verifying Output", "ফলাফল যাচাই চলছে..."),
    COMPLETED(12, "Task Verified", "কাজ সম্পন্ন ও যাচাইকৃত"),
    FAILED(12, "Needs Attention", "কাজ অসম্পূর্ণ বা ত্রুটিপূর্ণ")
}

enum class TermuxStepStatus {
    PENDING_APPROVAL,
    APPROVED_RUNNING,
    SUCCEEDED,
    FAILED,
    REJECTED
}

@Immutable
data class TermuxEnvironmentStatus(
    val isTermuxInstalled: Boolean = false,
    val termuxVersionName: String? = null,
    val hasRunCommandPermission: Boolean = false,
    val lastDetectedExternalAppsBlocked: Boolean = false,
    val defaultWorkdir: String = TermuxConstants.DEFAULT_WORKDIR
) {
    val isReadyForExecution: Boolean
        get() = isTermuxInstalled && hasRunCommandPermission
}

@Immutable
data class TermuxCommandRequest(
    val executionId: String,
    val command: String,
    val workdir: String = TermuxConstants.DEFAULT_WORKDIR,
    val runInBackground: Boolean = true,
    val timeoutMs: Long = 90_000L
)

@Immutable
data class TermuxCommandResult(
    val executionId: String,
    val command: String,
    val workdir: String,
    val dispatchedToTermux: Boolean,
    val executedInBackground: Boolean,
    val exitCode: Int? = null,
    val stdout: String = "",
    val stderr: String = "",
    val termuxErrorCode: Int? = null,
    val termuxErrorMessage: String? = null,
    val timedOut: Boolean = false,
    val durationMs: Long = 0L
) {
    val isConfirmedSuccess: Boolean
        get() = dispatchedToTermux &&
            executedInBackground &&
            !timedOut &&
            termuxErrorMessage.isNullOrBlank() &&
            exitCode == 0

    val isConfirmedFailure: Boolean
        get() = !dispatchedToTermux ||
            timedOut ||
            !termuxErrorMessage.isNullOrBlank() ||
            (exitCode != null && exitCode != 0)
}

@Immutable
data class TermuxPlanStep(
    val id: String,
    val stepNumber: Int,
    val title: String,
    val explanation: String,
    val command: String,
    val workdir: String = TermuxConstants.DEFAULT_WORKDIR,
    val riskLevel: String = "Standard",
    val isVerificationStep: Boolean = false,
    val isFixStep: Boolean = false,
    val status: TermuxStepStatus = TermuxStepStatus.PENDING_APPROVAL,
    val lastResult: TermuxCommandResult? = null
)

@Immutable
data class TermuxExecutionPlan(
    val taskPrompt: String,
    val goalSummary: String,
    val analysis: String,
    val steps: List<TermuxPlanStep>,
    val verificationCommand: String = ""
)

@Immutable
data class TermuxLogEntry(
    val id: String,
    val timestampLabel: String,
    val title: String,
    val command: String? = null,
    val exitCode: Int? = null,
    val stdout: String = "",
    val stderr: String = "",
    val note: String = "",
    val isError: Boolean = false
)

@Immutable
data class TermuxAgentState(
    val environment: TermuxEnvironmentStatus = TermuxEnvironmentStatus(),
    val instructionInput: String = "",
    val workingDirectory: String = TermuxConstants.DEFAULT_WORKDIR,
    val runInBackgroundCapture: Boolean = true,
    val phase: TermuxAgentPhase = TermuxAgentPhase.IDLE,
    val activePlan: TermuxExecutionPlan? = null,
    val currentStepIndex: Int = 0,
    val editablePendingCommand: String = "",
    val logs: List<TermuxLogEntry> = emptyList(),
    val errorDiagnosis: String? = null,
    val finalHonestReport: String? = null,
    val agentBannerError: String? = null,
    val autoAnalyzeErrors: Boolean = true
)

data class TermuxCapabilityPreset(
    val id: String,
    val label: String,
    val promptTemplate: String
)

val termuxCapabilityPresets: List<TermuxCapabilityPreset> = listOf(
    TermuxCapabilityPreset(
        id = "files",
        label = "Files & Folders",
        promptTemplate = "Create a workspace folder ~/tohid_projects/notes_app, create README.md inside it, and list the directory contents."
    ),
    TermuxCapabilityPreset(
        id = "python",
        label = "Python Script",
        promptTemplate = "Check Python 3 availability in Termux, write a Python script that outputs system info and JSON status, and execute it."
    ),
    TermuxCapabilityPreset(
        id = "packages",
        label = "Packages",
        promptTemplate = "Update Termux package index and verify installed versions of git, python, curl, and nodejs."
    ),
    TermuxCapabilityPreset(
        id = "website",
        label = "Website Dev",
        promptTemplate = "Create a responsive HTML/CSS/JS portfolio website in ~/tohid_projects/portfolio and verify all generated files."
    ),
    TermuxCapabilityPreset(
        id = "android",
        label = "Android / Gradle",
        promptTemplate = "Check Java and Gradle availability in Termux, inspect an Android project directory, and run ./gradlew assembleDebug."
    ),
    TermuxCapabilityPreset(
        id = "debug",
        label = "Debug & Fix",
        promptTemplate = "Inspect ~/tohid_projects for recent build or script errors, diagnose the failing command, and propose a verified fix."
    )
)

object TermuxConstants {
    const val TERMUX_PACKAGE = "com.termux"
    const val TERMUX_RUN_COMMAND_SERVICE = "com.termux.app.RunCommandService"
    const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"
    const val PERMISSION_RUN_COMMAND = "com.termux.permission.RUN_COMMAND"

    const val EXTRA_COMMAND_PATH = "com.termux.RUN_COMMAND_PATH"
    const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
    const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
    const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"
    const val EXTRA_SESSION_ACTION = "com.termux.RUN_COMMAND_SESSION_ACTION"
    const val EXTRA_PENDING_INTENT = "com.termux.RUN_COMMAND_PENDING_INTENT"

    const val ACTION_TERMUX_COMMAND_RESULT = "com.example.termux.ACTION_COMMAND_RESULT"
    const val EXTRA_EXECUTION_ID = "execution_id"
    const val EXTRA_RESULT_BUNDLE = "result"

    const val TERMUX_BASH_PATH = "/data/data/com.termux/files/usr/bin/bash"
    const val DEFAULT_WORKDIR = "/data/data/com.termux/files/home"
    const val SETUP_EXTERNAL_APPS_CMD =
        "mkdir -p ~/.termux && grep -q 'allow-external-apps' ~/.termux/termux.properties 2>/dev/null || echo 'allow-external-apps = true' >> ~/.termux/termux.properties && termux-reload-settings"
}
