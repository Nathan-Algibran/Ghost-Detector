package com.example.ghostdetector

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ghostdetector.theme.GhostDetectorTheme
import com.example.ghostdetector.ui.GhostDetectorApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            GhostDetectorTheme {
                GhostDetectorApp()
            }
        }
    }
}
