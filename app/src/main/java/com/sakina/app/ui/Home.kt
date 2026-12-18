package com.sakina.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sakina.app.R

enum class Screen { Home, Breathing, Sounds, Body, Log, Settings }

@Composable
fun HomeScreen(go: (Screen) -> Unit) {
    val p = LocalPalette.current
    val settings = LocalSettings.current
    val clock = rememberClock()
    val order = remember(settings.senses) {
        val list = mutableListOf(Screen.Breathing, Screen.Sounds, Screen.Body, Screen.Log)
        if ("sound" in settings.senses) {
            list.remove(Screen.Sounds)
            list.add(Screen.Sounds)
        }
        if ("touch" in settings.senses) {
            list.remove(Screen.Body)
            list.add(Screen.Body)
        }
        list.toList()
    }
    val circleDesc = stringResource(R.string.home_circle_desc)
    val settingsDesc = stringResource(R.string.settings_desc)
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.CenterEnd) {
            Box(
                Modifier
                    .size(48.dp)
                    .calmClick(onClick = { go(Screen.Settings) })
                    .semantics { contentDescription = settingsDesc },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Settings, contentDescription = null, tint = p.muted.copy(alpha = 0.4f))
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            BreathCircle(
                Modifier
                    .fillMaxWidth(0.72f)
                    .aspectRatio(1f)
                    .calmClick(onClick = { go(Screen.Breathing) })
                    .semantics { contentDescription = circleDesc },
                clock, 4000L, 6000L, p.accent
            )
        }
        order.chunked(2).forEach { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { s ->
                    val (title, desc) = cardText(s)
                    CalmCard(
                        stringResource(title),
                        stringResource(desc),
                        { go(s) },
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 96.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

private fun cardText(s: Screen): Pair<Int, Int> = when (s) {
    Screen.Breathing -> R.string.card_breathing to R.string.card_breathing_d
    Screen.Sounds -> R.string.card_sounds to R.string.card_sounds_d
    Screen.Body -> R.string.card_body to R.string.card_body_d
    else -> R.string.card_log to R.string.card_log_d
}
