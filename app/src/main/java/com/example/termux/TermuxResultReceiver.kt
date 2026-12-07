package com.example.termux

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.ConcurrentHashMap

data class RawTermuxCallbackResult(
    val stdout: String,
    val stderr: String,
    val exitCode: Int?,
    val errCode: Int?,
    val errMsg: String?
)

object TermuxExecutionBus {
    private val pendingExecutions = ConcurrentHashMap<String, CompletableDeferred<RawTermuxCallbackResult>>()

    fun registerExecution(executionId: String): CompletableDeferred<RawTermuxCallbackResult> {
        val deferred = CompletableDeferred<RawTermuxCallbackResult>()
        pendingExecutions[executionId] = deferred
        return deferred
    }

    fun completeExecution(executionId: String, result: RawTermuxCallbackResult) {
        pendingExecutions.remove(executionId)?.complete(result)
    }

    fun cancelExecution(executionId: String) {
        pendingExecutions.remove(executionId)?.cancel()
    }
}

class TermuxResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent == null) return
        val executionId = intent.getStringExtra(TermuxConstants.EXTRA_EXECUTION_ID).orEmpty()
        if (executionId.isBlank()) return

        val resultBundle: Bundle? = intent.getBundleExtra(TermuxConstants.EXTRA_RESULT_BUNDLE)
        val stdout = resultBundle?.getString("stdout").orEmpty()
        val stderr = resultBundle?.getString("stderr").orEmpty()
        val exitCode = if (resultBundle != null && resultBundle.containsKey("exitCode")) {
            resultBundle.getInt("exitCode")
        } else {
            null
        }
        val errCode = if (resultBundle != null && resultBundle.containsKey("err")) {
            resultBundle.getInt("err")
        } else {
            null
        }
        val errMsg = resultBundle?.getString("errmsg")?.takeIf { it.isNotBlank() }

        TermuxExecutionBus.completeExecution(
            executionId = executionId,
            result = RawTermuxCallbackResult(
                stdout = stdout,
                stderr = stderr,
                exitCode = exitCode,
                errCode = errCode,
                errMsg = errMsg
            )
        )
    }
}
