package com.sakina.app.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakina.app.R
import com.sakina.app.data.Prefs

enum class SessionDef(val key: String, @StringRes val title: Int, @StringRes val desc: Int) {
    GROUNDING("grounding", R.string.sess_grounding, R.string.sess_grounding_d),
    BODYSCAN("bodyscan", R.string.sess_bodyscan, R.string.sess_bodyscan_d),
    PMR("pmr", R.string.sess_pmr, R.string.sess_pmr_d),
    PRESSURE("pressure", R.string.sess_pressure, R.string.sess_pressure_d),
    SAFE("safe", R.string.sess_safe, R.string.sess_safe_d),
    TREE("tree", R.string.sess_tree, R.string.sess_tree_d)
}

data class Step(val text: String, val ms: Long, val tap: Boolean = false)

fun buildSteps(c: Context, def: SessionDef, relaxOnly: Boolean, place: String?): List<Step> {
    fun s(id: Int, ms: Long, tap: Boolean = false, vararg args: Any) = Step(c.getString(id, *args), ms, tap)
    return when (def) {
        SessionDef.GROUNDING -> listOf(
            s(R.string.g_intro, 6000),
            s(R.string.g_5, 0, true),
            s(R.string.g_4, 0, true),
            s(R.string.g_3, 0, true),
            s(R.string.g_2, 0, true),
            s(R.string.g_1, 0, true),
            s(R.string.g_end, 8000)
        )
        SessionDef.BODYSCAN -> listOf(
            s(R.string.bs_intro, 15000),
            s(R.string.bs_feet, 40000),
            s(R.string.bs_legs, 40000),
            s(R.string.bs_belly, 40000),
            s(R.string.bs_chest, 40000),
            s(R.string.bs_arms, 40000),
            s(R.string.bs_shoulders, 40000),
            s(R.string.bs_face, 40000),
            s(R.string.bs_end, 15000)
        )
        SessionDef.PMR -> {
            val groups = listOf(
                R.string.pmr_hands, R.string.pmr_arms, R.string.pmr_shoulders, R.string.pmr_face,
                R.string.pmr_neck, R.string.pmr_belly, R.string.pmr_thighs, R.string.pmr_feet
            )
            val steps = mutableListOf<Step>()
            if (relaxOnly) {
                steps += s(R.string.pmr_intro_relax, 12000)
                groups.forEach { steps += s(R.string.pmr_relax, 25000, false, c.getString(it)) }
                steps += s(R.string.pmr_end, 10000)
            } else {
                steps += s(R.string.pmr_intro, 15000)
                groups.forEach {
                    val name = c.getString(it)
                    steps += s(R.string.pmr_tense, 5000, false, name)
                    steps += s(R.string.pmr_release, 25000, false, name)
                }
                steps += s(R.string.pmr_end, 10000)
            }
            steps
        }
        SessionDef.PRESSURE -> listOf(
            s(R.string.dp_intro, 8000),
            s(R.string.dp_wall, 40000),
            s(R.string.dp_hands, 30000),
            s(R.string.dp_hug, 35000),
            s(R.string.dp_thighs, 30000),
            s(R.string.dp_shoulders, 30000),
            s(R.string.dp_end, 8000)
        )
        SessionDef.TREE -> emptyList()
        SessionDef.SAFE -> {
            val body = when (place) {
                "room" -> listOf(R.string.sp_r1, R.string.sp_r2, R.string.sp_r3)
                "abstract" -> listOf(R.string.sp_a1, R.string.sp_a2, R.string.sp_a3)
                else -> listOf(R.string.sp_n1, R.string.sp_n2, R.string.sp_n3)
            }
            buildList {
                add(s(R.string.sp_intro, 12000))
                body.forEach { add(s(it, 50000)) }
                add(s(R.string.sp_end, 15000))
            }
        }
    }
}

@Composable
fun BodyScreen(onLog: () -> Unit) {
    val ctx = LocalContext.current
    val settings = LocalSettings.current
    val p = LocalPalette.current
    var def by rememberSaveable { mutableStateOf<SessionDef?>(null) }
    var place by rememberSaveable { mutableStateOf<String?>(null) }
    var running by rememberSaveable { mutableStateOf(false) }
    val hasInner = def != null
    DisposableEffect(hasInner) {
        if (hasInner) {
            InnerNav.back = {
                def = null
                place = null
                running = false
            }
        }
        onDispose { if (hasInner) InnerNav.back = null }
    }
    BackHandler(enabled = def != null) {
        def = null
        place = null
        running = false
    }
    val current = def
    if (current == SessionDef.TREE) {
        TreeActivity(onClose = {
            def = null
            place = null
            running = false
        })
        return
    }
    if (current != null && running) {
        val steps = remember(current, place, settings.relaxOnly) {
            buildSteps(ctx, current, settings.relaxOnly, place)
        }
        SessionRunner(
            steps = steps,
            onClose = {
                def = null
                place = null
                running = false
            },
            onLog = {
                CalmState.lastSession = "s:${current.key}"
                onLog()
            }
        )
        return
    }
    if (current == SessionDef.SAFE) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.place_title), color = p.text, fontSize = 22.sp)
            Spacer(Modifier.height(4.dp))
            listOf(
                "nature" to R.string.place_nature,
                "room" to R.string.place_room,
                "abstract" to R.string.place_abstract
            ).forEach { (key, label) ->
                CalmCard(stringResource(label), "", {
                    place = key
                    running = true
                }, Modifier.fillMaxWidth())
            }
        }
        return
    }
    val list = if (settings.pressure == "avoid") {
        listOf(SessionDef.GROUNDING, SessionDef.BODYSCAN, SessionDef.PMR, SessionDef.SAFE, SessionDef.TREE, SessionDef.PRESSURE)
    } else {
        SessionDef.entries.toList()
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(list, key = { it.key }) { d ->
            CalmCard(stringResource(d.title), stringResource(d.desc), {
                def = d
                running = d != SessionDef.SAFE
            }, Modifier.fillMaxWidth())
        }
        item {
            Chip(stringResource(R.string.relax_only), settings.relaxOnly) {
                Prefs.put(ctx, Prefs.PMR_RELAX, !settings.relaxOnly)
            }
        }
    }
}

@Composable
private fun SessionRunner(steps: List<Step>, onClose: () -> Unit, onLog: () -> Unit) {
    val p = LocalPalette.current
    val clock = rememberClock()
    var index by remember { mutableIntStateOf(0) }
    val startAt = remember { mutableLongStateOf(0L) }
    val finished = index >= steps.size
    val shownIndex = index.coerceAtMost(steps.lastIndex)
    val step = steps[shownIndex]
    LaunchedEffect(steps) {
        snapshotFlow { clock.longValue }.collect { now ->
            val s = steps.getOrNull(index)
            if (s != null && !s.tap && now - startAt.longValue >= s.ms) {
                index += 1
                startAt.longValue = now
            }
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(R.string.sess_step, shownIndex + 1, steps.size),
            color = p.muted,
            fontSize = 14.sp
        )
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    step.text,
                    color = p.text,
                    fontSize = 26.sp,
                    lineHeight = 38.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        val elapsed = (clock.longValue - startAt.longValue).toFloat()
                        val fadeIn = (elapsed / 1200f).coerceIn(0f, 1f)
                        val fadeOut = if (step.tap || finished) 1f else ((step.ms - elapsed) / 1200f).coerceIn(0f, 1f)
                        alpha = if (finished) 1f else minOf(fadeIn, fadeOut)
                    }
                )
                Spacer(Modifier.height(32.dp))
                BreathCircle(Modifier.size(96.dp), clock, 4000L, 6000L, p.accent)
            }
        }
        if (finished) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuietButton(stringResource(R.string.sess_log), onLog, primary = true)
                QuietButton(stringResource(R.string.sess_done), onClose)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuietButton(
                    stringResource(if (step.tap) R.string.sess_next else R.string.sess_skip),
                    {
                        index += 1
                        startAt.longValue = clock.longValue
                    },
                    primary = step.tap
                )
                QuietButton(stringResource(R.string.sess_done), onClose)
            }
        }
    }
}
