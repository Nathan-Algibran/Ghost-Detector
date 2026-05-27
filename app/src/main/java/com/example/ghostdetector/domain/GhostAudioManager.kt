package com.example.ghostdetector.domain

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.ghostdetector.R

/**
 * Manages all sound effects for the Ghost Detector app using SoundPool.
 * Handles jumpscare sounds and ambient drone loop.
 */
class GhostAudioManager(context: Context) {
    private val soundPool: SoundPool
    private val scareSound1: Int
    private val scareSound2: Int
    private val scareSound3: Int
    private val ambientId: Int
    private var ambientStreamId: Int = 0
    private val scareSounds: List<Int>

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build()

        scareSound1 = soundPool.load(context, R.raw.scare_1, 1)
        scareSound2 = soundPool.load(context, R.raw.scare_2, 1)
        scareSound3 = soundPool.load(context, R.raw.scare_3, 1)
        ambientId = soundPool.load(context, R.raw.ambient_drone, 1)
        scareSounds = listOf(scareSound1, scareSound2, scareSound3)
    }

    fun playJumpscare() {
        val sound = scareSounds.random()
        soundPool.play(sound, 1f, 1f, 1, 0, 1f)
    }

    fun startAmbient() {
        ambientStreamId = soundPool.play(ambientId, 0.3f, 0.3f, 0, -1, 1f)
    }

    fun stopAmbient() {
        if (ambientStreamId != 0) {
            soundPool.stop(ambientStreamId)
            ambientStreamId = 0
        }
    }

    fun release() {
        stopAmbient()
        soundPool.release()
    }
}
