package com.example.ghostdetector

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ghostdetector.theme.GhostDetectorTheme
import com.example.ghostdetector.ui.GhostDetectorApp

import coil.Coil
import coil.ImageLoader
import coil.decode.ImageDecoderDecoder
import android.os.Build

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Coil globally with GIF Decoder
        val imageLoader = ImageLoader.Builder(this)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(coil.decode.GifDecoder.Factory())
                }
            }
            .build()
        Coil.setImageLoader(imageLoader)

        enableEdgeToEdge()
        setContent {
            GhostDetectorTheme {
                GhostDetectorApp()
            }
        }
    }
}
