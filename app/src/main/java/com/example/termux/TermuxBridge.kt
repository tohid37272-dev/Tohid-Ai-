package com.example.termux

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.withTimeoutOrNull

interface TermuxCommander {
    fun inspectEnvironment(): TermuxEnvironmentStatus
    fun openTermuxApp(): Boolean
    fun openTermuxInstallPage(): Boolean
    suspend fun executeCommand(request: TermuxCommandRequest): TermuxCommandResult
}

class AndroidTermuxCommander(
    private val context: Context
) : TermuxCommander {

    override fun inspectEnvironment(): TermuxEnvironmentStatus {
        val pm = context.packageManager
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    TermuxConstants.TERMUX_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(TermuxConstants.TERMUX_PACKAGE, 0)
            }
        }.getOrNull()

        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            TermuxConstants.PERMISSION_RUN_COMMAND
        ) == PackageManager.PERMISSION_GRANTED

        return TermuxEnvironmentStatus(
            isTermuxInstalled = pkgInfo != null,
            termuxVersionName = pkgInfo?.versionName,
            hasRunCommandPermission = hasPermission
        )
    }

    override fun openTermuxApp(): Boolean {
        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(TermuxConstants.TERMUX_PACKAGE)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: return false
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    override fun openTermuxInstallPage(): Boolean {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://f-droid.org/packages/com.termux/")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    override suspend fun executeCommand(request: TermuxCommandRequest): TermuxCommandResult {
        val startedAt = System.currentTimeMillis()
        val env = inspectEnvironment()

        if (!env.isTermuxInstalled) {
            return TermuxCommandResult(
                executionId = request.executionId,
                command = request.command,
                workdir = request.workdir,
                dispatchedToTermux = false,
                executedInBackground = request.runInBackground,
                termuxErrorMessage = "Termux অ্যাপ (com.termux) এই ফোনে ইনস্টল করা নেই। F-Droid বা GitHub থেকে Termux ইনস্টল করুন।",
                durationMs = System.currentTimeMillis() - startedAt
            )
        }

        if (!env.hasRunCommandPermission) {
            return TermuxCommandResult(
                executionId = request.executionId,
                command = request.command,
                workdir = request.workdir,
                dispatchedToTermux = false,
                executedInBackground = request.runInBackground,
                termuxErrorMessage = "Termux RUN_COMMAND অনুমতি (com.termux.permission.RUN_COMMAND) এখনো দেওয়া হয়নি। উপরে 'Grant Permission' বোতামে চাপ দিন।",
                durationMs = System.currentTimeMillis() - startedAt
            )
        }

        val cleanCommand = request.command.trim()
        if (cleanCommand.isEmpty()) {
            return TermuxCommandResult(
                executionId = request.executionId,
                command = cleanCommand,
                workdir = request.workdir,
                dispatchedToTermux = false,
                executedInBackground = request.runInBackground,
                termuxErrorMessage = "খালি কমান্ড চালানো যাবে না।",
                durationMs = System.currentTimeMillis() - startedAt
            )
        }

        val workdir = request.workdir.trim().ifBlank { TermuxConstants.DEFAULT_WORKDIR }
        val deferred = if (request.runInBackground) {
            TermuxExecutionBus.registerExecution(request.executionId)
        } else {
            null
        }

        val serviceIntent = buildRunCommandIntent(
            context = context,
            executionId = request.executionId,
            command = cleanCommand,
            workdir = workdir,
            runInBackground = request.runInBackground
        )

        val dispatchFailure = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
            null
        } catch (se: SecurityException) {
            "Termux RUN_COMMAND নিরাপত্তা ত্রুটি: ${se.message ?: "অনুমতি প্রত্যাখ্যাত হয়েছে"}। Termux অ্যাপের ~/.termux/termux.properties ফাইলে 'allow-external-apps = true' চালু করুন।"
        } catch (t: Throwable) {
            "Termux RunCommandService চালু করা যায়নি: ${t.message ?: t::class.java.simpleName}"
        }

        if (dispatchFailure != null) {
            TermuxExecutionBus.cancelExecution(request.executionId)
            return TermuxCommandResult(
                executionId = request.executionId,
                command = cleanCommand,
                workdir = workdir,
                dispatchedToTermux = false,
                executedInBackground = request.runInBackground,
                termuxErrorMessage = dispatchFailure,
                durationMs = System.currentTimeMillis() - startedAt
            )
        }

        if (!request.runInBackground || deferred == null) {
            openTermuxApp()
            return TermuxCommandResult(
                executionId = request.executionId,
                command = cleanCommand,
                workdir = workdir,
                dispatchedToTermux = true,
                executedInBackground = false,
                stdout = "",
                stderr = "",
                termuxErrorMessage = null,
                durationMs = System.currentTimeMillis() - startedAt
            )
        }

        val callback = withTimeoutOrNull(request.timeoutMs) {
            deferred.await()
        }

        if (callback == null) {
            TermuxExecutionBus.cancelExecution(request.executionId)
            return TermuxCommandResult(
                executionId = request.executionId,
                command = cleanCommand,
                workdir = workdir,
                dispatchedToTermux = true,
                executedInBackground = true,
                timedOut = true,
                termuxErrorMessage = "Termux থেকে আউটপুট আসতে সময়সীমা (${request.timeoutMs / 1000}s) পার হয়েছে। Termux-এ 'allow-external-apps = true' সেট করা আছে কি না এবং Termux ব্যাকগ্রাউন্ডে চলতে পারছে কি না যাচাই করুন।",
                durationMs = System.currentTimeMillis() - startedAt
            )
        }

        return TermuxCommandResult(
            executionId = request.executionId,
            command = cleanCommand,
            workdir = workdir,
            dispatchedToTermux = true,
            executedInBackground = true,
            exitCode = callback.exitCode,
            stdout = callback.stdout,
            stderr = callback.stderr,
            termuxErrorCode = callback.errCode,
            termuxErrorMessage = callback.errMsg,
            timedOut = false,
            durationMs = System.currentTimeMillis() - startedAt
        )
    }

    companion object {
        fun buildRunCommandIntent(
            context: Context,
            executionId: String,
            command: String,
            workdir: String,
            runInBackground: Boolean
        ): Intent {
            val callbackIntent = Intent(context, TermuxResultReceiver::class.java).apply {
                action = TermuxConstants.ACTION_TERMUX_COMMAND_RESULT
                putExtra(TermuxConstants.EXTRA_EXECUTION_ID, executionId)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                executionId.hashCode(),
                callbackIntent,
                flags
            )

            return Intent().apply {
                setClassName(
                    TermuxConstants.TERMUX_PACKAGE,
                    TermuxConstants.TERMUX_RUN_COMMAND_SERVICE
                )
                component = ComponentName(
                    TermuxConstants.TERMUX_PACKAGE,
                    TermuxConstants.TERMUX_RUN_COMMAND_SERVICE
                )
                action = TermuxConstants.ACTION_RUN_COMMAND
                putExtra(TermuxConstants.EXTRA_COMMAND_PATH, TermuxConstants.TERMUX_BASH_PATH)
                putExtra(TermuxConstants.EXTRA_ARGUMENTS, arrayOf("-lc", command))
                putExtra(TermuxConstants.EXTRA_WORKDIR, workdir)
                putExtra(TermuxConstants.EXTRA_BACKGROUND, runInBackground)
                if (!runInBackground) {
                    putExtra(TermuxConstants.EXTRA_SESSION_ACTION, "0")
                }
                putExtra(TermuxConstants.EXTRA_PENDING_INTENT, pendingIntent)
            }
        }
    }
}
