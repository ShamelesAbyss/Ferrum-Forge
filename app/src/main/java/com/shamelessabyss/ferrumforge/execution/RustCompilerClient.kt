package com.shamelessabyss.ferrumforge.execution

import com.shamelessabyss.ferrumforge.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.nio.charset.StandardCharsets

private const val MAX_SOURCE_BYTES = 1024 * 1024
private const val MAX_REQUEST_BYTES = 2 * 1024 * 1024
private const val MAX_MODULE_BYTES = 16 * 1024 * 1024
private const val MAX_ERROR_RESPONSE_BYTES = 300 * 1024
private const val CONNECT_TIMEOUT_MS = 10_000
private const val READ_TIMEOUT_MS = 135_000

/** A real WASI module returned by the configured rustc service. */
data class RustWasmArtifact(
    val module: ByteArray,
    val target: String
)

/** Structured rustc/API diagnostics returned by the self-hosted service. */
class RustCompilerApiException(
    val statusCode: Int,
    val errorCode: String,
    message: String,
    val diagnostics: String?,
    val exitCode: Int?,
    val timedOut: Boolean
) : IOException(message)

/** Sends one explicitly approved source snapshot to the learner's configured rustc service. */
object RustCompilerClient {
    fun isAllowedEndpoint(endpoint: String, allowLocalHttp: Boolean = BuildConfig.DEBUG): Boolean {
        val parsed = runCatching { URI(endpoint.trim()) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase() ?: return false
        val host = parsed.host?.lowercase() ?: return false
        if (parsed.rawUserInfo != null || parsed.rawQuery != null || parsed.rawFragment != null) return false
        if (parsed.rawPath.isNotEmpty() && parsed.rawPath != "/") return false
        if (parsed.port != -1 && parsed.port !in 1..65535) return false
        if (scheme == "https") return true
        val isLoopback = host == "localhost" || host == "127.0.0.1" || host == "[::1]" || host == "::1"
        return allowLocalHttp && scheme == "http" && isLoopback
    }

    fun isAllowedBearerToken(token: String): Boolean =
        token.length >= 32 && token.all { it.isLetterOrDigit() || it in "-_/+=" }

    suspend fun compile(
        endpoint: String,
        bearerToken: String,
        source: String,
        edition: String = "2021"
    ): RustWasmArtifact = withContext(Dispatchers.IO) {
        require(isAllowedEndpoint(endpoint)) {
            "Use an HTTPS server URL (or localhost HTTP in a debug build), without credentials, query, or path."
        }
        require(isAllowedBearerToken(bearerToken)) { "The bearer token must be at least 32 safe characters." }
        val sourceBytes = source.toByteArray(StandardCharsets.UTF_8)
        require(sourceBytes.isNotEmpty()) { "The Rust source file is empty." }
        require(sourceBytes.size <= MAX_SOURCE_BYTES) { "The source exceeds the 1 MiB compiler limit." }

        val requestBytes = JSONObject()
            .put("source", source)
            .put("edition", edition)
            .toString()
            .toByteArray(StandardCharsets.UTF_8)
        require(requestBytes.size <= MAX_REQUEST_BYTES) { "The encoded request exceeds the 2 MiB limit." }

        val base = endpoint.trim().trimEnd('/')
        val connection = (URL("$base/v1/compile").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            useCaches = false
            instanceFollowRedirects = false
            setFixedLengthStreamingMode(requestBytes.size)
            setRequestProperty("Accept", "application/wasm, application/json")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Authorization", "Bearer $bearerToken")
        }
        val activeJob = currentCoroutineContext()[Job]
        val cancellationHandle = activeJob?.invokeOnCompletion { cause ->
            if (cause is CancellationException) connection.disconnect()
        }
        try {
            currentCoroutineContext()[Job]?.ensureActiveCompat()
            connection.outputStream.use { it.write(requestBytes) }
            val status = connection.responseCode
            if (status !in 200..299) {
                val errorBody = connection.errorStream?.use { it.readBounded(MAX_ERROR_RESPONSE_BYTES) } ?: ByteArray(0)
                throw parseError(status, errorBody)
            }
            val mediaType = connection.getHeaderField("Content-Type")
                ?.substringBefore(';')
                ?.trim()
                ?.lowercase()
            if (mediaType != "application/wasm") {
                throw IOException("Compiler returned an unexpected content type.")
            }
            val declaredSize = connection.getHeaderFieldLong("Content-Length", -1L)
            if (declaredSize > MAX_MODULE_BYTES) throw IOException("The returned WASI module exceeds 16 MiB.")
            val module = connection.inputStream.use { it.readBounded(MAX_MODULE_BYTES) }
            if (!module.startsWithWasmMagic()) throw IOException("Compiler response is not a valid WebAssembly module.")
            val target = connection.getHeaderField("x-ferrum-target") ?: "wasm32-wasip1"
            if (target != "wasm32-wasip1") throw IOException("Compiler returned unsupported target '$target'.")
            RustWasmArtifact(module, target)
        } finally {
            cancellationHandle?.dispose()
            connection.disconnect()
        }
    }

    private fun parseError(status: Int, body: ByteArray): RustCompilerApiException {
        val payload = runCatching { JSONObject(String(body, StandardCharsets.UTF_8)) }.getOrNull()
        return RustCompilerApiException(
            statusCode = status,
            errorCode = payload?.optString("code")?.takeIf(String::isNotBlank) ?: "http_error",
            message = payload?.optString("message")?.takeIf(String::isNotBlank)
                ?: "Compiler request failed with HTTP $status.",
            diagnostics = payload?.optString("diagnostics")?.takeIf(String::isNotBlank),
            exitCode = if (payload?.has("exit_code") == true && !payload.isNull("exit_code")) payload.optInt("exit_code") else null,
            timedOut = payload?.optBoolean("timed_out", false) ?: false
        )
    }

    private fun InputStream.readBounded(maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream(minOf(maxBytes, 16 * 1024))
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            total += count
            if (total > maxBytes) throw IOException("Compiler response exceeds the configured size limit.")
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun ByteArray.startsWithWasmMagic(): Boolean =
        size >= 8 && this[0] == 0.toByte() && this[1] == 0x61.toByte() &&
            this[2] == 0x73.toByte() && this[3] == 0x6d.toByte() &&
            this[4] == 1.toByte() && this[5] == 0.toByte() &&
            this[6] == 0.toByte() && this[7] == 0.toByte()

    private fun Job.ensureActiveCompat() {
        if (!isActive) throw CancellationException("Compiler request cancelled.")
    }
}
