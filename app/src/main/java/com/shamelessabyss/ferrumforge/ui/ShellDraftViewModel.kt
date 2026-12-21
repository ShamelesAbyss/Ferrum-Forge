package com.shamelessabyss.ferrumforge.ui

import androidx.lifecycle.ViewModel

/** Survives recreation of this Activity, but never restores data after a process restart. */
internal class ShellDraftViewModel : ViewModel() {
    internal val workspaces = ShellWorkspaceDrafts()
}
