package com.shamelessabyss.ferrumforge.ui

private val editorTextExtensions = setOf("rs", "toml", "md", "txt", "json", "yaml", "yml", "xml", "csv", "sh", "html", "css", "js", "ts")
private val searchWhitespace = Regex("\\s+")

internal fun isEditorTextFile(path: String): Boolean =
    path.substringAfterLast('/', path).substringAfterLast('.', "").lowercase() in editorTextExtensions

/** Preserve project listing order for ties; exact file names outrank long path matches. */
internal fun findEditorProjectFiles(paths: List<String>, query: String): List<String> {
    val available = paths.filter(::isEditorTextFile).distinct()
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty()) return available
    val terms = cleanQuery.split(searchWhitespace)
    return available.filter { path -> terms.all { path.contains(it, ignoreCase = true) } }
        .sortedBy { path ->
            val name = path.substringAfterLast('/')
            when {
                path.equals(cleanQuery, ignoreCase = true) -> 0
                name.equals(cleanQuery, ignoreCase = true) -> 1
                name.substringBeforeLast('.').equals(cleanQuery, ignoreCase = true) -> 2
                name.startsWith(cleanQuery, ignoreCase = true) -> 3
                else -> 4
            }
        }
}
