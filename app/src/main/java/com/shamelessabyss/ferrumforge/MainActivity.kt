package com.shamelessabyss.ferrumforge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.shamelessabyss.ferrumforge.ui.FerrumForgeApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FerrumForgeApp(applicationContext)
        }
    }
}
