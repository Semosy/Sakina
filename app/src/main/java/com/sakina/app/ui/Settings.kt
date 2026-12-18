@file:OptIn(ExperimentalLayoutApi::class)

package com.sakina.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import com.sakina.app.R
import com.sakina.app.data.Db
import com.sakina.app.data.Prefs
import com.sakina.app.work.Reminders
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun SettingsScreen() {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val settings = LocalSettings.current
    val scope = rememberCoroutineScope()
    var denied by remember { mutableStateOf(false) }
    var finder by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val currentLang = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')

    fun enableReminder() {
        Prefs.put(ctx, Prefs.REMINDER_ON, true)
        Reminders.schedule(ctx, settings.reminderMinutes)
        denied = false
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) enableReminder() else denied = true
    }

    fun setMinutes(value: Int) {
        val v = ((value % 1440) + 1440) % 1440
        Prefs.put(ctx, Prefs.REMINDER_MIN, v)
        if (settings.reminderOn) Reminders.schedule(ctx, v)
    }

    if (finder) {
        ColorFinder(onClose = { finder = false })
        return
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { SectionTitle(stringResource(R.string.set_palette)) }
        item {
            QuietButton(
                stringResource(R.string.cf_open),
                { finder = true },
                Modifier.fillMaxWidth(),
                primary = true
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(R.string.pal_night, R.string.pal_moss, R.string.pal_amber).forEachIndexed { i, label ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(PALETTES[i].accent)
                        )
                        Spacer(Modifier.size(8.dp))
                        Chip(stringResource(label), settings.palette == i) { Prefs.put(ctx, Prefs.PALETTE, i) }
                    }
                }
                if (settings.customHue >= 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(customPalette(settings.customHue.toFloat(), settings.customSat / 100f).accent)
                        )
                        Spacer(Modifier.size(8.dp))
                        Chip(stringResource(R.string.pal_custom), settings.palette == CUSTOM_PALETTE) {
                            Prefs.put(ctx, Prefs.PALETTE, CUSTOM_PALETTE)
                        }
                    }
                }
            }
        }
        item { SectionTitle(stringResource(R.string.set_language)) }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "" to R.string.lang_system,
                    "ar" to R.string.lang_ar,
                    "en" to R.string.lang_en
                ).forEach { (tag, label) ->
                    Chip(stringResource(label), currentLang == tag) {
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                    }
                }
            }
        }
        item { SectionTitle(stringResource(R.string.set_profile)) }
        item { Text(stringResource(R.string.prof_q1), color = p.text, fontSize = 16.sp) }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "light" to R.string.sense_light,
                    "sound" to R.string.sense_sound,
                    "touch" to R.string.sense_touch,
                    "smell" to R.string.sense_smell,
                    "crowd" to R.string.sense_crowd,
                    "motion" to R.string.sense_motion
                ).forEach { (key, label) ->
                    val on = key in settings.senses
                    Chip(stringResource(label), on) {
                        Prefs.put(ctx, Prefs.SENSES, if (on) settings.senses - key else settings.senses + key)
                    }
                }
            }
        }
        item { Text(stringResource(R.string.prof_q2), color = p.text, fontSize = 16.sp) }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("like" to R.string.prof_like, "avoid" to R.string.prof_avoid).forEach { (key, label) ->
                    val on = settings.pressure == key
                    Chip(stringResource(label), on) {
                        if (on) Prefs.remove(ctx, Prefs.PRESSURE) else Prefs.put(ctx, Prefs.PRESSURE, key)
                    }
                }
            }
        }
        item { Text(stringResource(R.string.prof_q3), color = p.text, fontSize = 16.sp) }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("silence" to R.string.prof_silence, "background" to R.string.prof_background).forEach { (key, label) ->
                    val on = settings.background == key
                    Chip(stringResource(label), on) {
                        if (on) Prefs.remove(ctx, Prefs.BACKGROUND) else Prefs.put(ctx, Prefs.BACKGROUND, key)
                    }
                }
            }
        }
        item { Text(stringResource(R.string.prof_note), color = p.muted, fontSize = 14.sp, lineHeight = 20.sp) }
        item { SectionTitle(stringResource(R.string.set_reminder)) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    String.format(Locale.getDefault(), "%02d:%02d", settings.reminderMinutes / 60, settings.reminderMinutes % 60),
                    color = p.text,
                    fontSize = 24.sp,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = settings.reminderOn,
                    onCheckedChange = { on ->
                        if (!on) {
                            Prefs.put(ctx, Prefs.REMINDER_ON, false)
                            Reminders.cancel(ctx)
                        } else if (Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            enableReminder()
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = p.bg,
                        checkedTrackColor = p.accent,
                        uncheckedThumbColor = p.muted,
                        uncheckedTrackColor = p.surface,
                        uncheckedBorderColor = p.outline
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuietButton("−1h", { setMinutes(settings.reminderMinutes - 60) })
                QuietButton("+1h", { setMinutes(settings.reminderMinutes + 60) })
                QuietButton("−5m", { setMinutes(settings.reminderMinutes - 5) })
                QuietButton("+5m", { setMinutes(settings.reminderMinutes + 5) })
            }
        }
        item { Text(stringResource(R.string.rem_note), color = p.muted, fontSize = 14.sp, lineHeight = 20.sp) }
        if (denied) {
            item { Text(stringResource(R.string.rem_denied), color = p.muted, fontSize = 14.sp, lineHeight = 20.sp) }
        }
        item { SectionTitle(stringResource(R.string.set_data)) }
        item {
            QuietButton(
                stringResource(if (confirmClear) R.string.clear_confirm else R.string.clear_log),
                {
                    if (confirmClear) {
                        scope.launch {
                            Db.get(ctx).dao().clear()
                            confirmClear = false
                        }
                    } else {
                        confirmClear = true
                        scope.launch {
                            delay(5000)
                            confirmClear = false
                        }
                    }
                }
            )
        }
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Text(
                stringResource(R.string.set_about),
                color = p.muted,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, p.outline, androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                    .padding(16.dp)
            )
        }
    }
}
