package com.shamelessabyss.ferrumforge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import com.shamelessabyss.ferrumforge.ui.ShellDraftViewModel
import com.shamelessabyss.ferrumforge.ui.FerrumForgeApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val shellDrafts = ViewModelProvider(this)[ShellDraftViewModel::class.java].workspaces
        setContent {
            FerrumForgeApp(applicationContext, shellDrafts)
        }
    }
}
