package com.sakina.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakina.app.R
import com.sakina.app.audio.SoundEngine
import com.sakina.app.data.Prefs
import kotlin.math.roundToInt

@Composable
fun SakinaRoot() {
    val ctx = LocalContext.current
    val settings by remember { Prefs.flow(ctx) }.collectAsState(initial = Prefs.initial)
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    LaunchedEffect(settings.motionLevel, settings.soundLevel) {
        CalmState.motionLevel = settings.motionLevel
        SoundEngine.volumeLevel = settings.soundLevel
    }
    SakinaTheme(settings.palette) {
        val p = LocalPalette.current
        CompositionLocalProvider(LocalSettings provides settings) {
            BackHandler(enabled = CalmState.calmNow) { CalmState.calmNow = false }
            BackHandler(enabled = screen != Screen.Home && !CalmState.calmNow) { screen = Screen.Home }
            Column(
                Modifier
                    .fillMaxSize()
                    .background(p.bg)
                    .systemBarsPadding()
            ) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    Crossfade(targetState = screen, animationSpec = tween(1100), label = "nav") { s ->
                        when (s) {
                            Screen.Home -> HomeScreen { screen = it }
                            Screen.Breathing -> BreathingScreen()
                            Screen.Sounds -> SoundsScreen()
                            Screen.Body -> BodyScreen(onLog = { screen = Screen.Log })
                            Screen.Log -> LogScreen()
                            Screen.Settings -> SettingsScreen()
                        }
                    }
                    CalmOverlay()
                }
                IntensityPanel()
                ControlBar()
            }
        }
    }
}

@Composable
private fun CalmOverlay() {
    val desc = stringResource(R.string.calm_screen_desc)
    val p = LocalPalette.current
    AnimatedVisibility(
        visible = CalmState.calmNow,
        enter = fadeIn(tween(1500)),
        exit = fadeOut(tween(1500))
    ) {
        val clock = rememberClock(ignorePause = true, startMs = 4000L)
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { CalmState.calmNow = false }
                .semantics { contentDescription = desc },
            contentAlignment = Alignment.Center
        ) {
            BreathCircle(Modifier.size(180.dp), clock, 4000L, 8000L, p.accent)
        }
    }
}

@Composable
private fun IntensityPanel() {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    AnimatedVisibility(
        visible = CalmState.intensityOpen,
        enter = expandVertically(tween(900)) + fadeIn(tween(900)),
        exit = shrinkVertically(tween(900)) + fadeOut(tween(900))
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(p.surface)
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            LevelRow(
                stringResource(R.string.level_motion),
                CalmState.motionLevel
            ) {
                CalmState.motionLevel = it
                Prefs.put(ctx, Prefs.MOTION, it)
            }
            LevelRow(
                stringResource(R.string.level_sound),
                SoundEngine.volumeLevel
            ) {
                SoundEngine.volumeLevel = it
                Prefs.put(ctx, Prefs.SOUND, it)
            }
        }
    }
}

@Composable
private fun LevelRow(label: String, level: Int, onChange: (Int) -> Unit) {
    val p = LocalPalette.current
    val names = listOf(R.string.level_0, R.string.level_1, R.string.level_2)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = p.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(
            stringResource(names[level.coerceIn(0, 2)]),
            color = p.muted,
            fontSize = 14.sp,
            textAlign = TextAlign.End
        )
    }
    Slider(
        value = level.toFloat(),
        onValueChange = { onChange(it.roundToInt()) },
        valueRange = 0f..2f,
        steps = 1,
        colors = SliderDefaults.colors(
            thumbColor = p.accent,
            activeTrackColor = p.accent,
            inactiveTrackColor = p.outline,
            activeTickColor = p.bg,
            inactiveTickColor = p.muted
        ),
        modifier = Modifier.heightIn(min = 48.dp)
    )
}

@Composable
private fun ControlBar() {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(p.surface)
            .border(1.dp, p.outline)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val muted = SoundEngine.muted
        val paused = CalmState.paused
        BarButton(
            if (muted) IconKind.MUTED else IconKind.SPEAKER,
            stringResource(if (muted) R.string.bar_unmute else R.string.bar_mute),
            muted,
            Modifier.weight(1f)
        ) { SoundEngine.toggleMute() }
        BarButton(
            if (paused) IconKind.PLAY else IconKind.PAUSE,
            stringResource(if (paused) R.string.bar_resume else R.string.bar_pause),
            paused,
            Modifier.weight(1f)
        ) { CalmState.applyPaused(!paused) }
        BarButton(
            IconKind.CALM,
            stringResource(R.string.bar_calm),
            false,
            Modifier.weight(1f)
        ) { CalmState.calmNow = true }
        BarButton(
            IconKind.LEVELS,
            stringResource(R.string.bar_level),
            CalmState.intensityOpen,
            Modifier.weight(1f)
        ) { CalmState.intensityOpen = !CalmState.intensityOpen }
    }
}

@Composable
private fun BarButton(kind: IconKind, label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    val color = if (active) p.accent else p.text
    Column(
        modifier
            .calmClick(onClick = onClick)
            .heightIn(min = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        BarIcon(kind, color)
        Text(label, color = color, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}
