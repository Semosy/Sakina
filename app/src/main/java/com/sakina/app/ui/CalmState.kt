package com.sakina.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import com.sakina.app.audio.SoundEngine
import kotlinx.coroutines.delay

object CalmState {
    var paused by mutableStateOf(false)
    var calmNow by mutableStateOf(false)
    var intensityOpen by mutableStateOf(false)
    var motionLevel by mutableIntStateOf(1)
    var reducedMotion by mutableStateOf(false)
    var lastSession by mutableStateOf<String?>(null)

    val amp: Float
        get() = if (reducedMotion) 0f else floatArrayOf(0.45f, 0.7f, 1f)[motionLevel.coerceIn(0, 2)]

    fun applyPaused(value: Boolean) {
        paused = value
        SoundEngine.onPausedChanged(value)
    }
}

/** A screen with its own inner levels (e.g. a running session) registers how to step back one level. */
object InnerNav {
    var back by mutableStateOf<(() -> Unit)?>(null)
}

@Composable
fun rememberClock(ignorePause: Boolean = false, startMs: Long = 0L): LongState {
    val time = remember { mutableLongStateOf(startMs) }
    LaunchedEffect(ignorePause) {
        var last = 0L
        while (true) {
            if (!ignorePause && CalmState.paused) {
                last = 0L
                delay(120)
            } else {
                withFrameNanos { now ->
                    if (last != 0L) time.longValue += (now - last) / 1_000_000L
                    last = now
                }
            }
        }
    }
    return time
}
