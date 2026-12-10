package com.shamelessabyss.ferrumforge.execution

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume

/** Raw local WAMR result. Output is UTF-8 decoded by [WamrExecutor]. */
internal data class WasiNativeRunResult(
    val stdout: ByteArray,
    val stderr: ByteArray,
    val exitCode: Int,
    val hasExitCode: Boolean,
    val error: String?,
    val outputTruncated: Boolean,
    val timedOut: Boolean,
    val cancelled: Boolean
)

/** JNI binding to the pinned, in-process WAMR interpreter. */
internal object WamrNative {
    init {
        System.loadLibrary("ferrum_wasi")
    }

    external fun run(
        runId: Long,
        wasm: ByteArray,
        timeoutMs: Long,
        maxOutputBytes: Int,
        maxMemoryPages: Int
    ): WasiNativeRunResult

    external fun cancel(runId: Long)
}

data class WasiExecutionResult(
    val stdout: String,
    val stderr: String,
    val exitCode: Int?,
    val error: String?,
    val outputTruncated: Boolean,
    val timedOut: Boolean,
    val cancelled: Boolean
) {
    val succeeded: Boolean get() = exitCode == 0 && error == null && !timedOut && !cancelled
}

/** Executes a compiled WASI module locally; it does not compile Rust source. */
object WamrExecutor {
    private val nextRunId = AtomicLong(1L)
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "ferrum-wasi-runner").apply { isDaemon = true }
    }

    suspend fun execute(
        wasm: ByteArray,
        timeoutMs: Long = 10_000,
        maxOutputBytes: Int = 64 * 1024,
        maxMemoryPages: Int = 512
    ): WasiExecutionResult = suspendCancellableCoroutine { continuation ->
        val runId = nextRunId.getAndIncrement()
        val nativeStartLock = Any()
        var nativeStarted = false
        val task = executor.submit {
            synchronized(nativeStartLock) {
                if (!continuation.isActive) return@submit
                nativeStarted = true
            }
            val result = runCatching {
                WamrNative.run(runId, wasm, timeoutMs, maxOutputBytes, maxMemoryPages)
            }.fold(
                onSuccess = { native ->
                    WasiExecutionResult(
                        stdout = native.stdout.toString(Charsets.UTF_8),
                        stderr = native.stderr.toString(Charsets.UTF_8),
                        exitCode = native.exitCode.takeIf { native.hasExitCode },
                        error = native.error,
                        outputTruncated = native.outputTruncated,
                        timedOut = native.timedOut,
                        cancelled = native.cancelled
                    )
                },
                onFailure = { failure ->
                    WasiExecutionResult(
                        stdout = "",
                        stderr = "",
                        exitCode = null,
                        error = failure.message ?: "The local WASI runner failed.",
                        outputTruncated = false,
                        timedOut = false,
                        cancelled = false
                    )
                }
            )
            if (continuation.isActive) continuation.resume(result)
        }
        continuation.invokeOnCancellation {
            synchronized(nativeStartLock) {
                if (nativeStarted) WamrNative.cancel(runId)
            }
            task.cancel(true)
        }
    }

    /** Dispatch helper for callers already on the main thread. */
    suspend fun executeOnIo(
        wasm: ByteArray,
        timeoutMs: Long = 10_000,
        maxOutputBytes: Int = 64 * 1024,
        maxMemoryPages: Int = 512
    ): WasiExecutionResult = withContext(Dispatchers.IO) {
        execute(wasm, timeoutMs, maxOutputBytes, maxMemoryPages)
    }
}
