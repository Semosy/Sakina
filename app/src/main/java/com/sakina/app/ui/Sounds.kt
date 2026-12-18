package com.sakina.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakina.app.R
import com.sakina.app.audio.SoundEngine
import com.sakina.app.data.CATALOG
import com.sakina.app.data.Snd
import com.sakina.app.data.SoundTag

@Composable
fun SoundsScreen() {
    val p = LocalPalette.current
    val steady = CATALOG.filter { it.tag == SoundTag.STEADY && !it.binaural }
    val varying = CATALOG.filter { it.tag == SoundTag.VARYING }
    val peaks = CATALOG.filter { it.tag == SoundTag.PEAKS }
    val binaural = CATALOG.filter { it.binaural }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(stringResource(R.string.sounds_hint), color = p.muted, fontSize = 15.sp, lineHeight = 22.sp)
        }
        item { SectionTitle(stringResource(R.string.sec_steady)) }
        items(steady, key = { it.id }) { SoundRow(it) }
        item { SectionTitle(stringResource(R.string.sec_varying)) }
        items(varying, key = { it.id }) { SoundRow(it) }
        item { SectionTitle(stringResource(R.string.sec_peaks)) }
        items(peaks, key = { it.id }) { SoundRow(it) }
        item { SectionTitle(stringResource(R.string.sec_binaural)) }
        item {
            Text(stringResource(R.string.binaural_note), color = p.muted, fontSize = 14.sp, lineHeight = 20.sp)
        }
        items(binaural, key = { it.id }) { SoundRow(it) }
    }
}

@Composable
private fun SoundRow(s: Snd) {
    val p = LocalPalette.current
    val playing = SoundEngine.playingId == s.id
    val shape = RoundedCornerShape(16.dp)
    val tag = when {
        s.binaural -> R.string.tag_binaural
        s.tag == SoundTag.STEADY -> R.string.tag_steady
        s.tag == SoundTag.VARYING -> R.string.tag_varying
        else -> R.string.tag_peaks
    }
    Row(
        Modifier
            .fillMaxWidth()
            .calmClick(onClick = { SoundEngine.toggle(s.id) })
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(if (playing) p.accent.copy(alpha = 0.16f) else p.surface)
            .border(1.dp, if (playing) p.accent else p.outline, shape)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(s.name), color = p.text, fontSize = 18.sp)
            Text(stringResource(tag), color = p.muted, fontSize = 13.sp)
        }
        if (playing) {
            Text(stringResource(R.string.now_playing), color = p.accent, fontSize = 14.sp)
        }
    }
}
