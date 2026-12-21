package com.shamelessabyss.ferrumforge.ui

internal const val SHELL_MAX_COMMAND = 512
private const val MAX_TRANSCRIPT_CHARS = 24 * 1024
private const val MAX_TRANSCRIPT_ROWS = 240
private const val MAX_VISIBLE_ROW_CHARS = 768

/** Splits only shell arguments, never evaluates escapes, expansions, pipes or substitutions. */
internal fun parseShellCommand(command: String): List<String>? {
    if (command.length > SHELL_MAX_COMMAND || command.any { it == '\u0000' || it == '\n' || it == '\r' }) return null
    val parts = mutableListOf<String>()
    val value = StringBuilder()
    var quote: Char? = null
    var started = false
    for (c in command) {
        if (quote != null) {
            if (c == quote) quote = null else value.append(c)
        } else when {
            c == '"' || c == '\'' -> { quote = c; started = true }
            c.isWhitespace() -> if (started) {
                parts.add(value.toString())
                value.clear()
                started = false
            }
            else -> { value.append(c); started = true }
        }
    }
    if (quote != null) return null
    if (started) parts.add(value.toString())
    return parts
}

internal fun resolveShellPath(base: String, input: String): String? {
    if (input.isBlank() || input.any { it.isISOControl() }) return null
    val slashed = input.replace('\\', '/')
    val normalized = when {
        slashed == "/workspace" -> "/"
        slashed.startsWith("/workspace/") -> slashed.removePrefix("/workspace")
        else -> slashed
    }
    val parts = if (normalized.startsWith('/')) mutableListOf() else base.split('/').filter(String::isNotEmpty).toMutableList()
    normalized.split('/').forEach { segment ->
        when (segment) {
            "", "." -> Unit
            ".." -> if (parts.isEmpty()) return null else parts.removeAt(parts.lastIndex)
            else -> parts += segment
        }
    }
    return parts.joinToString("/")
}

/** Keep the rendered buffer bounded as well as the number of command invocations. */
internal fun appendShellOutput(previous: List<String>, command: String, output: String): List<String> {
    val response = output.take(MAX_TRANSCRIPT_CHARS).split('\n').take(MAX_TRANSCRIPT_ROWS - 2)
    val rows = listOf("$ $command") + response.map { line ->
        if (line.length > MAX_VISIBLE_ROW_CHARS) line.take(MAX_VISIBLE_ROW_CHARS) + " [line clipped]" else line
    }
    val overflow = output.length > MAX_TRANSCRIPT_CHARS || output.count { it == '\n' } >= MAX_TRANSCRIPT_ROWS - 2
    val candidates = previous + rows + if (overflow) listOf("… Output clipped. Open the file in Forge for the full source.") else emptyList()
    var count = 0
    return candidates.asReversed().take(MAX_TRANSCRIPT_ROWS).takeWhile { row ->
        count += row.length + 1
        count <= MAX_TRANSCRIPT_CHARS
    }.asReversed()
}
