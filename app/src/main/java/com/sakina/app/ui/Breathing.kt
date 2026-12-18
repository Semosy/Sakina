@file:OptIn(ExperimentalLayoutApi::class)

package com.sakina.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakina.app.R

private val PATTERNS = listOf(4000L to 6000L, 5000L to 5000L)
private val MINUTES = listOf(0, 2, 5, 10)

@Composable
fun BreathingScreen() {
    var pattern by rememberSaveable { mutableIntStateOf(0) }
    var minutes by rememberSaveable { mutableIntStateOf(0) }
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        SectionTitle(stringResource(R.string.br_rhythm))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PATTERNS.forEachIndexed { i, (a, b) ->
                Chip("${a / 1000} · ${b / 1000}", pattern == i) { pattern = i }
            }
        }
        SectionTitle(stringResource(R.string.br_length))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MINUTES.forEach { m ->
                val label = if (m == 0) stringResource(R.string.br_open) else stringResource(R.string.br_minutes, m)
                Chip(label, minutes == m) { minutes = m }
            }
        }
        key(pattern, minutes) {
            BreathBody(PATTERNS[pattern].first, PATTERNS[pattern].second, minutes)
        }
    }
}

@Composable
private fun BreathBody(inhaleMs: Long, exhaleMs: Long, minutes: Int) {
    val p = LocalPalette.current
    val clock = rememberClock()
    val cycle = inhaleMs + exhaleMs
    val inhale by remember { derivedStateOf { clock.longValue % cycle < inhaleMs } }
    val done by remember { derivedStateOf { minutes > 0 && clock.longValue >= minutes * 60_000L } }
    val circleAlpha by animateFloatAsState(if (done) 0.25f else 1f, tween(2500), label = "circle")
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            BreathCircle(
                Modifier
                    .fillMaxWidth(0.82f)
                    .aspectRatio(1f)
                    .graphicsLayer { alpha = circleAlpha },
                clock, inhaleMs, exhaleMs, p.accent
            )
            Text(
                text = stringResource(if (inhale) R.string.br_inhale else R.string.br_exhale),
                color = p.text,
                fontSize = 26.sp,
                modifier = Modifier.graphicsLayer {
                    val t = clock.longValue % cycle
                    val x = if (t < inhaleMs) t.toFloat() / inhaleMs else (t - inhaleMs).toFloat() / exhaleMs
                    val env = minOf(1f, x / 0.2f, (1f - x) / 0.2f).coerceIn(0f, 1f)
                    alpha = if (done) 0f else env
                }
            )
            AnimatedVisibility(done, enter = fadeIn(tween(1500)), exit = fadeOut(tween(800))) {
                Text(
                    stringResource(R.string.br_done),
                    color = p.text,
                    fontSize = 22.sp,
                    lineHeight = 32.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
