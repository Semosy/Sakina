package com.sakina.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakina.app.R
import com.sakina.app.data.Prefs

private class Cand(val hue: Int, val sat: Float)

// A gentle walk around the colour wheel, plus two quiet greys. Nothing flashes or cycles by itself.
private val CANDIDATES = listOf(
    Cand(160, 0.38f),
    Cand(130, 0.34f),
    Cand(95, 0.32f),
    Cand(50, 0.42f),
    Cand(30, 0.45f),
    Cand(8, 0.42f),
    Cand(335, 0.36f),
    Cand(290, 0.32f),
    Cand(260, 0.36f),
    Cand(215, 0.40f),
    Cand(190, 0.40f),
    Cand(30, 0.07f),
    Cand(220, 0.07f)
)

private val TONES = floatArrayOf(0.6f, 1f, 1.4f)

/**
 * Full-screen colour finder. The whole app recolours live while the person looks at each colour.
 * They stop when one feels comfortable, pick how strong it should be, and the app keeps it.
 */
@Composable
fun ColorFinder(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val settings = LocalSettings.current
    val p = LocalPalette.current
    var index by remember { mutableIntStateOf(0) }
    var refining by remember { mutableStateOf(false) }
    var tone by remember { mutableIntStateOf(1) }
    var applied by remember { mutableStateOf(false) }

    val cand = CANDIDATES[index]
    val sat = if (refining) (cand.sat * TONES[tone]).coerceIn(0.04f, 0.75f) else cand.sat
    val target = remember(cand, sat) { customPalette(cand.hue.toFloat(), sat) }

    // The app eases from one colour to the next instead of jumping.
    var shown by remember { mutableStateOf(resolvePalette(settings.palette, settings.customHue, settings.customSat)) }
    LaunchedEffect(target) {
        val from = shown
        val still = CalmState.amp == 0f
        Animatable(0f).animateTo(1f, tween(if (still) 1 else 1200)) {
            shown = lerpPalette(from, target, value)
        }
    }
    SideEffect { ThemePreview.palette = shown }
    DisposableEffect(Unit) {
        InnerNav.back = { if (refining) refining = false else onClose() }
        onDispose {
            if (!applied) ThemePreview.palette = null
            InnerNav.back = null
        }
    }
    BackHandler(enabled = true) { if (refining) refining = false else onClose() }

    val clock = rememberClock()
    Column(
        Modifier
            .fillMaxSize()
            .background(shown.bg)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(R.string.cf_title),
            color = shown.text,
            fontSize = 22.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(if (refining) R.string.cf_refine else R.string.cf_desc),
            color = shown.muted,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center
        )
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BreathCircle(Modifier.size(180.dp), clock, 4000L, 6000L, shown.accent)
                Spacer(Modifier.height(20.dp))
                if (!refining) {
                    Text(
                        stringResource(R.string.cf_count, index + 1, CANDIDATES.size),
                        color = shown.muted,
                        fontSize = 14.sp
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(R.string.cf_soft, R.string.cf_mid, R.string.cf_rich).forEachIndexed { i, label ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(customPalette(cand.hue.toFloat(), (cand.sat * TONES[i]).coerceIn(0.04f, 0.75f)).accent)
                                )
                                Spacer(Modifier.size(6.dp))
                                Chip(stringResource(label), tone == i) { tone = i }
                            }
                        }
                    }
                }
            }
        }
        if (!refining) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                QuietButton(
                    stringResource(R.string.cf_prev),
                    { index = (index - 1 + CANDIDATES.size) % CANDIDATES.size },
                    Modifier.weight(1f)
                )
                QuietButton(
                    stringResource(R.string.cf_next),
                    { index = (index + 1) % CANDIDATES.size },
                    Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            QuietButton(stringResource(R.string.cf_ok), { refining = true }, Modifier.fillMaxWidth(), primary = true)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                QuietButton(stringResource(R.string.cf_more), { refining = false }, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            QuietButton(
                stringResource(R.string.cf_apply),
                {
                    Prefs.put(ctx, Prefs.CUSTOM_HUE, cand.hue)
                    Prefs.put(ctx, Prefs.CUSTOM_SAT, (sat * 100f).toInt())
                    Prefs.put(ctx, Prefs.PALETTE, CUSTOM_PALETTE)
                    applied = true
                    onClose()
                },
                Modifier.fillMaxWidth(),
                primary = true
            )
        }
    }
}
