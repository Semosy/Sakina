package com.sakina.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

private val Context.store by preferencesDataStore("sakina")

data class AppSettings(
    val palette: Int = 0,
    val motion: Int? = null,
    val sound: Int? = null,
    val senses: Set<String> = emptySet(),
    val pressure: String = "",
    val background: String = "",
    val reminderOn: Boolean = false,
    val reminderMinutes: Int = 1200,
    val pmrRelax: Boolean? = null,
    val customHue: Int = -1,
    val customSat: Int = 40
) {
    val motionLevel: Int get() = motion ?: if ("motion" in senses) 0 else 1
    val soundLevel: Int get() = sound ?: if ("sound" in senses || background == "silence") 0 else 1
    val relaxOnly: Boolean get() = pmrRelax ?: (pressure == "avoid")
}

object Prefs {
    val PALETTE = intPreferencesKey("palette")
    val MOTION = intPreferencesKey("motion")
    val SOUND = intPreferencesKey("sound")
    val SENSES = stringSetPreferencesKey("senses")
    val PRESSURE = stringPreferencesKey("pressure")
    val BACKGROUND = stringPreferencesKey("background")
    val REMINDER_ON = booleanPreferencesKey("reminder_on")
    val REMINDER_MIN = intPreferencesKey("reminder_min")
    val PMR_RELAX = booleanPreferencesKey("pmr_relax")
    val CUSTOM_HUE = intPreferencesKey("c_hue")
    val CUSTOM_SAT = intPreferencesKey("c_sat")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    var initial: AppSettings = AppSettings()
        private set

    fun load(ctx: Context) {
        initial = runBlocking { ctx.store.data.first().toSettings() }
    }

    fun flow(ctx: Context): Flow<AppSettings> = ctx.store.data.map { it.toSettings() }

    fun <T> put(ctx: Context, key: Preferences.Key<T>, value: T) {
        val app = ctx.applicationContext
        scope.launch { app.store.edit { it[key] = value } }
    }

    fun <T> remove(ctx: Context, key: Preferences.Key<T>) {
        val app = ctx.applicationContext
        scope.launch { app.store.edit { it.remove(key) } }
    }

    private fun Preferences.toSettings() = AppSettings(
        palette = this[PALETTE] ?: 0,
        motion = this[MOTION],
        sound = this[SOUND],
        senses = this[SENSES] ?: emptySet(),
        pressure = this[PRESSURE] ?: "",
        background = this[BACKGROUND] ?: "",
        reminderOn = this[REMINDER_ON] ?: false,
        reminderMinutes = this[REMINDER_MIN] ?: 1200,
        pmrRelax = this[PMR_RELAX],
        customHue = this[CUSTOM_HUE] ?: -1,
        customSat = this[CUSTOM_SAT] ?: 40
    )
}
