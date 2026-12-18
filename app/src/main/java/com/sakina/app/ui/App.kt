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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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
    LaunchedEffect(settings.palette, settings.customHue, settings.customSat) {
        ThemePreview.palette = null
    }
    LaunchedEffect(settings.motionLevel, settings.soundLevel) {
        CalmState.motionLevel = settings.motionLevel
        SoundEngine.volumeLevel = settings.soundLevel
    }
    val lastTitle = remember { intArrayOf(R.string.card_breathing) }
    if (screen != Screen.Home) lastTitle[0] = titleOf(screen)
    SakinaTheme(settings.palette, settings.customHue, settings.customSat) {
        val p = LocalPalette.current
        CompositionLocalProvider(LocalSettings provides settings) {
            BackHandler(enabled = CalmState.calmNow) { CalmState.calmNow = false }
            BackHandler(enabled = screen != Screen.Home && !CalmState.calmNow) { screen = Screen.Home }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(p.bg)
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .systemBarsPadding()
                ) {
                    AnimatedVisibility(
                        visible = screen != Screen.Home,
                        enter = fadeIn(tween(600)) + expandVertically(tween(600)),
                        exit = fadeOut(tween(600)) + shrinkVertically(tween(600))
                    ) {
                        ScreenTopBar(
                            title = stringResource(lastTitle[0]),
                            backDesc = stringResource(R.string.nav_back)
                        ) {
                            val inner = InnerNav.back
                            if ((screen == Screen.Body || screen == Screen.Settings) && inner != null) inner() else screen = Screen.Home
                        }
                    }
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
                    }
                    IntensityPanel()
                    ControlBar()
                }
                CalmOverlay()
            }
        }
    }
}

private fun titleOf(s: Screen): Int = when (s) {
    Screen.Breathing -> R.string.card_breathing
    Screen.Sounds -> R.string.card_sounds
    Screen.Body -> R.string.card_body
    Screen.Log -> R.string.card_log
    Screen.Settings -> R.string.settings_desc
    Screen.Home -> R.string.app_name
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
        val shape = RoundedCornerShape(32.dp)
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { CalmState.calmNow = false }
                    .semantics { contentDescription = desc },
                contentAlignment = Alignment.Center
            ) {
                BreathCircle(Modifier.size(180.dp), clock, 4000L, 8000L, p.accent)
            }
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .systemBarsPadding()
                    .padding(bottom = 28.dp)
                    .calmClick(onClick = { CalmState.calmNow = false })
                    .heightIn(min = 60.dp)
                    .widthIn(min = 240.dp)
                    .clip(shape)
                    .background(p.accent.copy(alpha = 0.18f))
                    .border(1.dp, p.accent, shape)
                    .padding(horizontal = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                SakinaIcon(IconKind.BACK, p.text, 22.dp)
                Spacer(Modifier.size(10.dp))
                Text(
                    stringResource(R.string.calm_return),
                    color = p.text,
                    fontSize = 18.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                )
            }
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
        val shape = RoundedCornerShape(24.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .padding(top = 6.dp)
                .clip(shape)
                .background(p.surface)
                .border(1.dp, p.outline, shape)
                .padding(horizontal = 20.dp, vertical = 10.dp)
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
    val shape = RoundedCornerShape(32.dp)
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(lerp(p.surface, p.text, 0.07f), p.surface)))
                .border(1.dp, p.outline, shape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val muted = SoundEngine.muted
            val paused = CalmState.paused
            BarButton(
                if (muted) IconKind.MUTED else IconKind.SPEAKER,
                stringResource(if (muted) R.string.bar_unmute else R.string.bar_mute),
                muted,
                false,
                Modifier.weight(1f)
            ) { SoundEngine.toggleMute() }
            BarButton(
                if (paused) IconKind.PLAY else IconKind.PAUSE,
                stringResource(if (paused) R.string.bar_resume else R.string.bar_pause),
                paused,
                false,
                Modifier.weight(1f)
            ) { CalmState.applyPaused(!paused) }
            BarButton(
                IconKind.CALM,
                stringResource(R.string.bar_calm),
                false,
                true,
                Modifier.weight(1f)
            ) { CalmState.calmNow = true }
            BarButton(
                IconKind.LEVELS,
                stringResource(R.string.bar_level),
                CalmState.intensityOpen,
                false,
                Modifier.weight(1f)
            ) { CalmState.intensityOpen = !CalmState.intensityOpen }
        }
    }
}

@Composable
private fun BarButton(
    kind: IconKind,
    label: String,
    active: Boolean,
    primary: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    val labelColor = if (active || primary) p.accent else p.muted
    val iconColor = when {
        primary -> p.bg
        active -> p.accent
        else -> p.text
    }
    val pill = when {
        primary -> p.accent
        active -> p.accent.copy(alpha = 0.2f)
        else -> Color.Transparent
    }
    Column(
        modifier
            .calmClick(onClick = onClick)
            .heightIn(min = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .size(width = if (primary) 60.dp else 52.dp, height = 34.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(pill),
            contentAlignment = Alignment.Center
        ) {
            SakinaIcon(kind, iconColor, 24.dp)
        }
        Spacer(Modifier.height(3.dp))
        Text(label, color = labelColor, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}
