package com.shamelessabyss.ferrumforge.ui

private const val MAX_SHELL_WORKSPACES = 8

/** UI-thread-only pending text. No SavedStateHandle, serialization, transcript, or storage I/O. */
internal class ShellWorkspaceDrafts {
    private data class Draft(var input: String = "", var beforeHistory: String = "")

    // Null is the standalone workspace, distinct from every project folder.
    private val sessions = linkedMapOf<String?, Draft>()

    fun input(workspace: String?): String = sessions[workspace]?.input.orEmpty()
    fun beforeHistory(workspace: String?): String = sessions[workspace]?.beforeHistory.orEmpty()

    fun setInput(workspace: String?, value: String): String {
        val bounded = value.take(SHELL_MAX_COMMAND)
        if (bounded.isNotEmpty() || workspace in sessions) writable(workspace).input = bounded
        return bounded
    }

    fun setBeforeHistory(workspace: String?, value: String) {
        val bounded = value.take(SHELL_MAX_COMMAND)
        if (bounded.isNotEmpty() || workspace in sessions) writable(workspace).beforeHistory = bounded
    }

    private fun writable(workspace: String?): Draft {
        val session = sessions.remove(workspace) ?: Draft()
        sessions[workspace] = session
        if (sessions.size > MAX_SHELL_WORKSPACES) sessions.remove(sessions.keys.first())
        return session
    }
}
