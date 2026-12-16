package com.example.mobilegame

import android.content.Context
import android.media.MediaPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

class MusicManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("music_prefs", Context.MODE_PRIVATE)
    private val tracks = listOf(
        R.raw.music_bg1, R.raw.music_bg2, R.raw.music_bg3, R.raw.music_bg4, R.raw.music_bg5
    )

    private var player: MediaPlayer? = null
    private var musicLockoutUntil: Long = 0L
    private var lastMilestoneStep: Int = 0
    private var savedPositionMs: Int = prefs.getInt("music_pos", 0)

    var currentTrackIndex by mutableIntStateOf(prefs.getInt("music_track", -1))
        private set

    val currentTrackNumber: Int
        get() = if (currentTrackIndex == -1) 0 else currentTrackIndex + 1

    fun stop() {
        runCatching {
            if (player?.isPlaying == true) player?.stop()
            player?.release()
        }
        player = null
    }

    fun pause() {
        runCatching {
            if (player?.isPlaying == true) player?.pause()
        }
    }

    fun resume(noSound: Boolean, startIfEmpty: Boolean = false) {
        if (noSound) return
        val currentPlayer = player
        if (currentPlayer != null) {
            runCatching {
                if (!currentPlayer.isPlaying) currentPlayer.start()
            }.onFailure {
                stop()
            }
        } else if (startIfEmpty) {
            playNextTrack(noSound = false)
        }
    }

    fun playNextTrack(noSound: Boolean) {
        if (noSound) return
        stop()
        currentTrackIndex = (currentTrackIndex + 1) % tracks.size
        try {
            player = MediaPlayer.create(context, tracks[currentTrackIndex])?.apply {
                isLooping = true
                start()
            }
            musicLockoutUntil = System.currentTimeMillis() + 5 * 60 * 1000
        } catch (e: Exception) {
            e.printStackTrace()
            player = null
        }
    }

    fun checkAndPlayForScore(currentScore: Int, noSound: Boolean) {
        if (noSound) return
        val currentStep = currentScore / 200
        if (currentStep > lastMilestoneStep) {
            lastMilestoneStep = currentStep
            val isCurrentlyPlaying = runCatching { player?.isPlaying == true }.getOrDefault(false)
            if (!isCurrentlyPlaying &&
                Random.nextFloat() <= 0.8f &&
                System.currentTimeMillis() > musicLockoutUntil
            ) {
                playNextTrack(noSound = false)
            }
        }
    }

    fun resetMilestones(initialScore: Int = 0) {
        lastMilestoneStep = initialScore / 200
    }
}