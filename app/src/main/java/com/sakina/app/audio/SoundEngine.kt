package com.sakina.app.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.sakina.app.data.soundUri
import com.sakina.app.ui.CalmState

private class Slot(val player: ExoPlayer) {
    var mix = 0f
    var target = 0f
    var ms = 2500f
    var active = false
}

object SoundEngine {
    private const val TICK = 40L
    private const val FADE_MS = 2500f
    private const val LOOP_MS = 2000f

    private lateinit var app: Context
    private lateinit var slots: Array<Slot>
    private val handler = Handler(Looper.getMainLooper())
    private var cur = 0
    private var currentItem: MediaItem? = null
    private var focusRequest: AudioFocusRequest? = null
    private var ticking = false
    private var master = 0f
    private var masterTarget = 0f
    private var masterMs = FADE_MS
    private var duck = 1f
    private var paused = false
    private var pendingPause = false
    private var playersPaused = false
    private var pausedByFocus = false

    var playingId by mutableStateOf<String?>(null)
        private set
    var muted by mutableStateOf(false)
        private set
    var volumeLevel by mutableIntStateOf(1)

    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (playingId != null) CalmState.applyPaused(true)
        }
    }

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> stop()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> if (playingId != null && !CalmState.paused) {
                pausedByFocus = true
                CalmState.applyPaused(true)
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                duck = 0.3f
                masterMs = 800f
                updateTarget()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                duck = 1f
                masterMs = 1500f
                if (pausedByFocus) {
                    pausedByFocus = false
                    CalmState.applyPaused(false)
                } else {
                    updateTarget()
                }
            }
            else -> Unit
        }
    }

    fun init(ctx: Context) {
        app = ctx.applicationContext
        ContextCompat.registerReceiver(
            app,
            noisy,
            IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private fun ensure() {
        if (::slots.isInitialized) return
        val attrs = androidx.media3.common.AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        slots = Array(2) {
            val p = ExoPlayer.Builder(app).setWakeMode(C.WAKE_MODE_LOCAL).build()
            p.setAudioAttributes(attrs, false)
            p.repeatMode = Player.REPEAT_MODE_OFF
            p.volume = 0f
            Slot(p)
        }
    }

    fun toggle(id: String) {
        if (playingId == id) stop() else play(id)
    }

    fun play(id: String) {
        ensure()
        if (CalmState.paused) CalmState.applyPaused(false)
        requestFocus()
        val item = MediaItem.fromUri(soundUri(id))
        currentItem = item
        playingId = id
        ContextCompat.startForegroundService(app, Intent(app, SoundService::class.java))
        transitionTo(item, FADE_MS)
        updateTarget()
        ensureTick()
    }

    fun stop() {
        if (!::slots.isInitialized) return
        playingId = null
        currentItem = null
        transitionTo(null, FADE_MS)
        ensureTick()
    }

    fun hardStop() {
        handler.removeCallbacksAndMessages(null)
        ticking = false
        if (::slots.isInitialized) {
            slots.forEach {
                it.player.stop()
                it.player.clearMediaItems()
                it.active = false
                it.mix = 0f
            }
        }
        playingId = null
        currentItem = null
        master = 0f
        releaseFocus()
        app.stopService(Intent(app, SoundService::class.java))
    }

    fun toggleMute() {
        muted = !muted
        masterMs = 400f
        updateTarget()
        ensureTick()
    }

    fun onPausedChanged(value: Boolean) {
        paused = value
        masterMs = 1500f
        if (value) {
            pendingPause = true
        } else {
            pendingPause = false
            if (playersPaused && ::slots.isInitialized) {
                playersPaused = false
                slots.forEach { if (it.active) it.player.play() }
            }
        }
        updateTarget()
        ensureTick()
    }

    private fun updateTarget() {
        masterTarget = if (muted || paused) 0f else duck
    }

    private fun curve(): Float {
        val v = floatArrayOf(0.3f, 0.55f, 0.85f)[volumeLevel.coerceIn(0, 2)]
        return v * v
    }

    private fun transitionTo(item: MediaItem?, ms: Float) {
        val old = slots[cur]
        old.target = 0f
        old.ms = ms
        if (item != null) {
            val next = slots[1 - cur]
            next.player.setMediaItem(item)
            next.player.prepare()
            next.player.seekTo(0)
            next.player.playWhenReady = true
            next.mix = 0f
            next.target = 1f
            next.ms = ms
            next.active = true
            cur = 1 - cur
        }
    }

    private fun move(value: Float, target: Float, step: Float): Float =
        if (value < target) minOf(value + step, target) else maxOf(value - step, target)

    private fun ensureTick() {
        if (!::slots.isInitialized) return
        if (!ticking) {
            ticking = true
            handler.postDelayed(tick, TICK)
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            step()
            val busy = slots.any { it.active } || pendingPause || master != masterTarget
            if (busy) {
                handler.postDelayed(this, TICK)
            } else {
                ticking = false
                if (playingId == null) finishIdle()
            }
        }
    }

    private fun step() {
        master = move(master, masterTarget, TICK / masterMs)
        val gain = master * curve()
        slots.forEach { s ->
            if (!s.active) return@forEach
            s.mix = move(s.mix, s.target, TICK / s.ms)
            if (s.target == 0f && s.mix == 0f) {
                s.player.stop()
                s.player.clearMediaItems()
                s.active = false
            } else {
                s.player.volume = (s.mix * gain).coerceIn(0f, 1f)
            }
        }
        if (pendingPause && master <= 0.001f) {
            slots.forEach { if (it.active) it.player.pause() }
            playersPaused = true
            pendingPause = false
        }
        val item = currentItem
        val c = slots[cur]
        if (item != null && c.active && c.target == 1f && !playersPaused && !slots[1 - cur].active) {
            val duration = c.player.duration
            if (duration > 0 && duration - c.player.currentPosition <= (LOOP_MS + 200f).toLong()) {
                transitionTo(item, LOOP_MS)
            }
        }
    }

    private fun finishIdle() {
        releaseFocus()
        app.stopService(Intent(app, SoundService::class.java))
    }

    private fun requestFocus() {
        val am = app.getSystemService(AudioManager::class.java)
        val request = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener(focusListener, handler)
            .build()
            .also { focusRequest = it }
        am.requestAudioFocus(request)
    }

    private fun releaseFocus() {
        val request = focusRequest ?: return
        app.getSystemService(AudioManager::class.java).abandonAudioFocusRequest(request)
        focusRequest = null
    }
}
