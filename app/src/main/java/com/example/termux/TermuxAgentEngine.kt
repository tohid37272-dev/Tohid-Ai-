package com.example.termux

import com.example.data.remote.GeminiClient
import com.example.data.remote.GeminiException
import com.example.data.remote.GeminiStreamEvent
import com.example.data.remote.GeminiTurn
import kotlinx.coroutines.flow.collect
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class TermuxErrorFixProposal(
    val diagnosis: String,
    val fixSteps: List<TermuxPlanStep>
)

class TermuxAgentEngine(
    private val geminiClient: GeminiClient
) {
    suspend fun createExecutionPlan(
        apiKey: String,
        modelId: String,
        instruction: String,
        workdir: String,
        preferredLanguage: String
    ): Result<TermuxExecutionPlan> {
        val cleanInstruction = instruction.trim()
        if (cleanInstruction.isEmpty()) {
            return Result.failure(GeminiException.EmptyMessage())
        }
        val cleanWorkdir = workdir.trim().ifBlank { TermuxConstants.DEFAULT_WORKDIR }

        val systemPrompt = """
            You are TOHID AI's autonomous Termux Android Engineering Planner.
            Your job is to convert the user's natural language request into a safe, real, executable Termux bash plan.
            
            Environment facts:
            - Target environment: Real Termux app on Android (aarch64/arm64 Linux userland, bash, home dir: ${TermuxConstants.DEFAULT_WORKDIR}).
            - Default working directory: $cleanWorkdir
            - Commands are executed via `bash -lc "<command>"` ONLY AFTER explicit user approval.
            - NEVER simulate or assume success. Include clear shell verification commands.
            - Use non-interactive flags (`-y` for `pkg install`, `mkdir -p`, `cat <<'EOF' > ...`).
            - Keep each step focused, clean, and safe to inspect before approval.
            - Preferred explanation language: $preferredLanguage (clear Bengali and/or English).
            
            Respond ONLY with valid JSON matching this schema (no extra commentary outside JSON):
            {
              "goalSummary": "Short clear summary of what will be done",
              "analysis": "Technical analysis of requirements, packages, files, and Android/Termux notes",
              "steps": [
                {
                  "title": "Short step title",
                  "explanation": "Why this step is needed",
                  "command": "Exact bash command to execute in Termux",
                  "workdir": "$cleanWorkdir",
                  "riskLevel": "Safe | File Write | Package Install | Build | System"
                }
              ],
              "verificationCommand": "Exact shell command to verify the final artifact/output"
            }
        """.trimIndent()

        val prompt = """
            User instruction:
            $cleanInstruction
            
            Target working directory: $cleanWorkdir
            Create the ordered Termux execution plan and verification command as JSON.
        """.trimIndent()

        val rawResult = collectGeminiText(
            apiKey = apiKey,
            modelId = modelId,
            systemInstruction = systemPrompt,
            userPrompt = prompt
        )
        return rawResult.mapCatching { rawText ->
            parseExecutionPlanJson(
                rawText = rawText,
                taskPrompt = cleanInstruction,
                defaultWorkdir = cleanWorkdir
            )
        }
    }

    suspend fun analyzeErrorAndProposeFix(
        apiKey: String,
        modelId: String,
        taskPrompt: String,
        failedStep: TermuxPlanStep,
        result: TermuxCommandResult,
        preferredLanguage: String
    ): Result<TermuxErrorFixProposal> {
        val systemPrompt = """
            You are TOHID AI's Termux Debugging & Auto-Fix Engineer.
            Analyze the REAL error output from Termux and propose concrete follow-up bash command(s) to fix it.
            Remember: Commands will ONLY run after the user explicitly approves them.
            Never fabricate output or pretend an error didn't happen.
            Explanation language preference: $preferredLanguage.
            
            Respond ONLY with valid JSON:
            {
              "diagnosis": "Clear explanation of the root cause from exit code / stderr / stdout",
              "fixSteps": [
                {
                  "title": "Fix step title",
                  "explanation": "How this fixes the error",
                  "command": "Exact Termux bash command to run",
                  "workdir": "${failedStep.workdir}",
                  "riskLevel": "Safe | File Write | Package Install | Build"
                }
              ]
            }
        """.trimIndent()

        val prompt = """
            Original goal: $taskPrompt
            Failed step: ${failedStep.title}
            Executed command: ${result.command}
            Working directory: ${result.workdir}
            Dispatched to Termux: ${result.dispatchedToTermux}
            Timed out: ${result.timedOut}
            Exit code: ${result.exitCode}
            Termux error message: ${result.termuxErrorMessage.orEmpty()}
            STDOUT:
            ${result.stdout.take(2500)}
            STDERR:
            ${result.stderr.take(2500)}
            
            Diagnose the real failure and provide follow-up fix steps as JSON.
        """.trimIndent()

        val rawResult = collectGeminiText(
            apiKey = apiKey,
            modelId = modelId,
            systemInstruction = systemPrompt,
            userPrompt = prompt
        )
        return rawResult.mapCatching { rawText ->
            parseFixProposalJson(rawText, failedStep.workdir)
        }
    }

    suspend fun generateVerificationReport(
        apiKey: String,
        modelId: String,
        plan: TermuxExecutionPlan,
        stepHistory: List<TermuxPlanStep>,
        preferredLanguage: String
    ): String {
        val deterministicFallback = buildHonestFallbackReport(plan, stepHistory)
        if (apiKey.isBlank()) return deterministicFallback

        val summaryLines = buildString {
            stepHistory.forEachIndexed { idx, step ->
                val res = step.lastResult
                appendLine("Step ${idx + 1}: ${step.title} [${step.status}]")
                appendLine("Command: ${step.command}")
                if (res != null) {
                    appendLine("Dispatched=${res.dispatchedToTermux}, Background=${res.executedInBackground}, ExitCode=${res.exitCode}, TimedOut=${res.timedOut}")
                    if (!res.termuxErrorMessage.isNullOrBlank()) {
                        appendLine("TermuxErr: ${res.termuxErrorMessage}")
                    }
                    if (res.stdout.isNotBlank()) {
                        appendLine("STDOUT: ${res.stdout.take(900)}")
                    }
                    if (res.stderr.isNotBlank()) {
                        appendLine("STDERR: ${res.stderr.take(900)}")
                    }
                } else {
                    appendLine("Not executed.")
                }
                appendLine("---")
            }
        }

        val systemPrompt = """
            You are TOHID AI's Honest Verification Reporter.
            Write a concise, strictly factual final report based ONLY on the actual Termux execution results below.
            CRITICAL RULES:
            - NEVER claim a file, website, package, or APK succeeded unless ExitCode=0 was actually observed in background output.
            - If a step was run in foreground (not captured), rejected, failed, or timed out, state that clearly and honestly.
            - Language preference: $preferredLanguage.
        """.trimIndent()

        val prompt = """
            Task: ${plan.goalSummary}
            Actual execution trace:
            $summaryLines
            
            Summarize what was actually executed, verified, or failed.
        """.trimIndent()

        return collectGeminiText(
            apiKey = apiKey,
            modelId = modelId,
            systemInstruction = systemPrompt,
            userPrompt = prompt
        ).getOrElse { deterministicFallback }
    }

    fun buildHonestFallbackReport(
        plan: TermuxExecutionPlan,
        stepHistory: List<TermuxPlanStep>
    ): String {
        val succeeded = stepHistory.count { it.status == TermuxStepStatus.SUCCEEDED }
        val failed = stepHistory.count { it.status == TermuxStepStatus.FAILED }
        val rejected = stepHistory.count { it.status == TermuxStepStatus.REJECTED }
        val foregroundOnly = stepHistory.count {
            val r = it.lastResult
            r != null && r.dispatchedToTermux && !r.executedInBackground
        }
        return buildString {
            appendLine("Goal: ${plan.goalSummary}")
            appendLine("Verified Succeeded (exit 0): $succeeded")
            if (foregroundOnly > 0) {
                appendLine("Dispatched to Termux Foreground (output not captured): $foregroundOnly")
            }
            if (failed > 0) {
                appendLine("Failed Steps: $failed")
            }
            if (rejected > 0) {
                appendLine("Rejected / Skipped by User: $rejected")
            }
            if (failed == 0 && rejected == 0 && succeeded == stepHistory.size && succeeded > 0) {
                append("সব অনুমোদিত ধাপ বাস্তবে Termux-এ exit code 0 সহ সম্পন্ন হয়েছে।")
            } else if (failed > 0) {
                append("কিছু ধাপে বাস্তব ত্রুটি পাওয়া গেছে—নিচের লগে আসল আউটপুট দেখুন।")
            } else if (foregroundOnly > 0 && succeeded == 0) {
                append("কমান্ডগুলো Termux অ্যাপের ফোরগ্রাউন্ড সেশনে পাঠানো হয়েছে; Termux স্ক্রিনে আউটপুট যাচাই করুন।")
            } else {
                append("কোনো কমান্ড ব্যাকগ্রাউন্ডে exit code 0 সহ যাচাই হয়নি।")
            }
        }
    }

    private suspend fun collectGeminiText(
        apiKey: String,
        modelId: String,
        systemInstruction: String,
        userPrompt: String
    ): Result<String> {
        return try {
            val sb = StringBuilder()
            var completed = ""
            geminiClient.streamChatResponse(
                apiKey = apiKey,
                modelId = modelId,
                history = listOf(GeminiTurn(role = "user", text = userPrompt)),
                systemInstruction = systemInstruction
            ).collect { event ->
                when (event) {
                    is GeminiStreamEvent.Delta -> sb.append(event.text)
                    is GeminiStreamEvent.Completed -> completed = event.fullText
                }
            }
            val finalText = completed.ifBlank { sb.toString() }.trim()
            if (finalText.isEmpty()) {
                Result.failure(GeminiException.MalformedResponse())
            } else {
                Result.success(finalText)
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure((t as? GeminiException) ?: GeminiException.MalformedResponse(t))
        }
    }

    internal fun parseExecutionPlanJson(
        rawText: String,
        taskPrompt: String,
        defaultWorkdir: String
    ): TermuxExecutionPlan {
        val jsonStr = extractJsonObject(rawText)
        val obj = JSONObject(jsonStr)

        val goalSummary = obj.optString("goalSummary").trim().ifBlank { taskPrompt }
        val analysis = obj.optString("analysis").trim().ifBlank {
            "Task analyzed for real Termux execution in $defaultWorkdir."
        }
        val verificationCommand = obj.optString("verificationCommand").trim()
        val stepsArray = obj.optJSONArray("steps") ?: JSONArray()

        val parsedSteps = mutableListOf<TermuxPlanStep>()
        for (i in 0 until stepsArray.length()) {
            val stepObj = stepsArray.optJSONObject(i) ?: continue
            val command = stepObj.optString("command").trim()
            if (command.isEmpty()) continue
            parsedSteps += TermuxPlanStep(
                id = "step_${UUID.randomUUID()}",
                stepNumber = parsedSteps.size + 1,
                title = stepObj.optString("title").trim().ifBlank { "Step ${parsedSteps.size + 1}" },
                explanation = stepObj.optString("explanation").trim(),
                command = command,
                workdir = stepObj.optString("workdir").trim().ifBlank { defaultWorkdir },
                riskLevel = stepObj.optString("riskLevel").trim().ifBlank { "Standard" },
                status = TermuxStepStatus.PENDING_APPROVAL
            )
        }

        if (verificationCommand.isNotBlank() &&
            parsedSteps.none { it.command == verificationCommand }
        ) {
            parsedSteps += TermuxPlanStep(
                id = "verify_${UUID.randomUUID()}",
                stepNumber = parsedSteps.size + 1,
                title = "Verify Result",
                explanation = "Verify files, packages, or build output in Termux",
                command = verificationCommand,
                workdir = defaultWorkdir,
                riskLevel = "Safe",
                isVerificationStep = true,
                status = TermuxStepStatus.PENDING_APPROVAL
            )
        }

        if (parsedSteps.isEmpty()) {
            throw IllegalArgumentException("Gemini returned a plan without executable commands.")
        }

        return TermuxExecutionPlan(
            taskPrompt = taskPrompt,
            goalSummary = goalSummary,
            analysis = analysis,
            steps = parsedSteps,
            verificationCommand = verificationCommand
        )
    }

    internal fun parseFixProposalJson(
        rawText: String,
        defaultWorkdir: String
    ): TermuxErrorFixProposal {
        val jsonStr = extractJsonObject(rawText)
        val obj = JSONObject(jsonStr)
        val diagnosis = obj.optString("diagnosis").trim().ifBlank {
            "Command returned a non-zero exit code or Termux error."
        }
        val fixArray = obj.optJSONArray("fixSteps") ?: JSONArray()
        val steps = mutableListOf<TermuxPlanStep>()
        for (i in 0 until fixArray.length()) {
            val stepObj = fixArray.optJSONObject(i) ?: continue
            val command = stepObj.optString("command").trim()
            if (command.isEmpty()) continue
            steps += TermuxPlanStep(
                id = "fix_${UUID.randomUUID()}",
                stepNumber = steps.size + 1,
                title = stepObj.optString("title").trim().ifBlank { "Proposed Fix ${steps.size + 1}" },
                explanation = stepObj.optString("explanation").trim(),
                command = command,
                workdir = stepObj.optString("workdir").trim().ifBlank { defaultWorkdir },
                riskLevel = stepObj.optString("riskLevel").trim().ifBlank { "Standard" },
                isFixStep = true,
                status = TermuxStepStatus.PENDING_APPROVAL
            )
        }
        return TermuxErrorFixProposal(diagnosis = diagnosis, fixSteps = steps)
    }

    internal fun extractJsonObject(rawText: String): String {
        val trimmed = rawText.trim()
        val fenceRegex = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
        val fenced = fenceRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim()
        val candidate = fenced ?: trimmed
        val firstBrace = candidate.indexOf('{')
        val lastBrace = candidate.lastIndexOf('}')
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return candidate.substring(firstBrace, lastBrace + 1)
        }
        return candidate
    }
}
