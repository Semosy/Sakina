@file:OptIn(ExperimentalLayoutApi::class)

package com.sakina.app.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakina.app.R
import com.sakina.app.audio.SoundEngine
import com.sakina.app.data.CATALOG
import com.sakina.app.data.Db
import com.sakina.app.data.Entry
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

private val SOURCES = listOf(
    "light" to R.string.src_light,
    "sound" to R.string.src_sound,
    "touch" to R.string.src_touch,
    "fabric" to R.string.src_fabric,
    "smell" to R.string.src_smell,
    "taste" to R.string.src_taste,
    "crowd" to R.string.src_crowd,
    "heat" to R.string.src_heat
)

private val HELPED = listOf(
    "s:breathing" to R.string.helped_breathing,
    "s:grounding" to R.string.sess_grounding,
    "s:bodyscan" to R.string.sess_bodyscan,
    "s:pmr" to R.string.sess_pmr,
    "s:pressure" to R.string.sess_pressure,
    "s:safe" to R.string.sess_safe
)

private val PLACES = listOf(
    "home" to R.string.place_home,
    "work" to R.string.place_work,
    "transit" to R.string.place_transit,
    "public" to R.string.place_public,
    "other" to R.string.place_other
)

private fun labelOf(c: Context, key: String): String {
    if (key.startsWith("snd:")) {
        val id = key.removePrefix("snd:")
        val snd = CATALOG.firstOrNull { it.id == id } ?: return key
        return c.getString(R.string.helped_sound, c.getString(snd.name))
    }
    val res = (SOURCES + HELPED + PLACES).firstOrNull { it.first == key }?.second ?: return key
    return c.getString(res)
}

private fun split(value: String): List<String> = value.split(",").filter { it.isNotBlank() }

@Composable
fun LogScreen() {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val dao = remember { Db.get(ctx).dao() }
    val flow = remember { dao.all() }
    val entries by flow.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var sources by remember { mutableStateOf(setOf<String>()) }
    var intensity by remember { mutableStateOf<Float?>(null) }
    var helped by remember {
        mutableStateOf(
            buildSet<String> {
                CalmState.lastSession?.let { add(it) }
                SoundEngine.playingId?.let { add("snd:$it") }
            }
        )
    }
    var place by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }
    val helpedCounts = entries.flatMap { split(it.helped) }.groupingBy { it }.eachCount()
    val sourceCounts = entries.flatMap { split(it.sources) }.groupingBy { it }.eachCount()
    val topHelped = helpedCounts.maxByOrNull { it.value }?.takeIf { entries.size >= 5 && it.value >= 3 }
    val topSource = sourceCounts.maxByOrNull { it.value }?.takeIf { entries.size >= 5 && it.value >= 3 }
    val format = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    val playing = SoundEngine.playingId
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (topHelped != null) {
            item {
                Text(
                    stringResource(R.string.log_insight_helped, labelOf(ctx, topHelped.key)),
                    color = p.text,
                    fontSize = 16.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(p.surface)
                        .padding(16.dp)
                )
            }
        }
        if (topSource != null) {
            item {
                Text(
                    stringResource(R.string.log_insight_source, labelOf(ctx, topSource.key)),
                    color = p.text,
                    fontSize = 16.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(p.surface)
                        .padding(16.dp)
                )
            }
        }
        item { Text(stringResource(R.string.log_new), color = p.text, fontSize = 20.sp) }
        item { SectionTitle(stringResource(R.string.log_source)) }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SOURCES.forEach { (key, label) ->
                    Chip(stringResource(label), key in sources) {
                        sources = if (key in sources) sources - key else sources + key
                    }
                }
            }
        }
        item { SectionTitle(stringResource(R.string.log_intensity)) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Slider(
                    value = intensity ?: 0f,
                    onValueChange = { intensity = it.roundToInt().toFloat() },
                    valueRange = 0f..10f,
                    steps = 9,
                    colors = SliderDefaults.colors(
                        thumbColor = p.accent,
                        activeTrackColor = p.accent,
                        inactiveTrackColor = p.outline,
                        activeTickColor = p.bg,
                        inactiveTickColor = p.muted
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                )
                Text(
                    intensity?.roundToInt()?.toString() ?: stringResource(R.string.log_intensity_unset),
                    color = p.muted,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
        item { SectionTitle(stringResource(R.string.log_helped)) }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HELPED.forEach { (key, label) ->
                    Chip(stringResource(label), key in helped) {
                        helped = if (key in helped) helped - key else helped + key
                    }
                }
                val soundKey = helped.firstOrNull { it.startsWith("snd:") } ?: playing?.let { "snd:$it" }
                if (soundKey != null) {
                    Chip(labelOf(ctx, soundKey), soundKey in helped) {
                        helped = if (soundKey in helped) helped - soundKey else helped + soundKey
                    }
                }
            }
        }
        item { SectionTitle(stringResource(R.string.log_place)) }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PLACES.forEach { (key, label) ->
                    Chip(stringResource(label), place == key) { place = if (place == key) null else key }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                QuietButton(stringResource(R.string.log_save), {
                    val entry = Entry(
                        time = System.currentTimeMillis(),
                        sources = sources.joinToString(","),
                        intensity = intensity?.roundToInt() ?: -1,
                        helped = helped.joinToString(","),
                        place = place ?: ""
                    )
                    scope.launch {
                        dao.insert(entry)
                        sources = emptySet()
                        intensity = null
                        helped = emptySet()
                        place = null
                        CalmState.lastSession = null
                        saved = true
                        delay(2500)
                        saved = false
                    }
                })
                AnimatedVisibility(saved, enter = fadeIn(tween(900)), exit = fadeOut(tween(1200))) {
                    Text(stringResource(R.string.log_saved), color = p.accent, fontSize = 16.sp)
                }
            }
        }
        item { SectionTitle(stringResource(R.string.log_recent)) }
        if (entries.isEmpty()) {
            item { Text(stringResource(R.string.log_empty), color = p.muted, fontSize = 15.sp) }
        }
        items(entries.take(30), key = { it.id }) { e ->
            val shape = RoundedCornerShape(16.dp)
            val parts = split(e.sources) + split(e.helped) + split(e.place)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(p.surface)
                    .border(1.dp, p.outline, shape)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row {
                    Text(format.format(Date(e.time)), color = p.muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    if (e.intensity >= 0) Text(e.intensity.toString(), color = p.accent, fontSize = 15.sp)
                }
                if (parts.isNotEmpty()) {
                    Text(
                        parts.joinToString(" · ") { labelOf(ctx, it) },
                        color = p.text,
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    )
                }
                Text(
                    stringResource(R.string.log_remove),
                    color = p.muted,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .calmClick(onClick = { scope.launch { dao.delete(e.id) } })
                        .heightIn(min = 48.dp)
                        .padding(top = 12.dp)
                )
            }
        }
    }
}
