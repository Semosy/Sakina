package com.sakina.app.data

import com.sakina.app.R

enum class SoundTag { STEADY, VARYING, PEAKS }

data class Snd(val id: String, val tag: SoundTag, val binaural: Boolean, val name: Int)

val CATALOG = listOf(
    Snd("animals_birds", SoundTag.VARYING, false, R.string.s_animals_birds),
    Snd("animals_cat_purring", SoundTag.STEADY, false, R.string.s_animals_cat_purring),
    Snd("animals_crickets", SoundTag.VARYING, false, R.string.s_animals_crickets),
    Snd("animals_frog", SoundTag.VARYING, false, R.string.s_animals_frog),
    Snd("animals_owl", SoundTag.VARYING, false, R.string.s_animals_owl),
    Snd("animals_whale", SoundTag.PEAKS, false, R.string.s_animals_whale),
    Snd("binaural_binaural_alpha", SoundTag.STEADY, true, R.string.s_binaural_binaural_alpha),
    Snd("binaural_binaural_beta", SoundTag.STEADY, true, R.string.s_binaural_binaural_beta),
    Snd("binaural_binaural_theta", SoundTag.STEADY, true, R.string.s_binaural_binaural_theta),
    Snd("nature_campfire", SoundTag.PEAKS, false, R.string.s_nature_campfire),
    Snd("nature_droplets", SoundTag.VARYING, false, R.string.s_nature_droplets),
    Snd("nature_jungle", SoundTag.STEADY, false, R.string.s_nature_jungle),
    Snd("nature_river", SoundTag.STEADY, false, R.string.s_nature_river),
    Snd("nature_waterfall", SoundTag.STEADY, false, R.string.s_nature_waterfall),
    Snd("nature_waves", SoundTag.VARYING, false, R.string.s_nature_waves),
    Snd("nature_wind", SoundTag.VARYING, false, R.string.s_nature_wind),
    Snd("nature_wind_in_trees", SoundTag.VARYING, false, R.string.s_nature_wind_in_trees),
    Snd("noise_brown_noise", SoundTag.STEADY, false, R.string.s_noise_brown_noise),
    Snd("places_cafe", SoundTag.VARYING, false, R.string.s_places_cafe),
    Snd("places_church", SoundTag.VARYING, false, R.string.s_places_church),
    Snd("places_library", SoundTag.STEADY, false, R.string.s_places_library),
    Snd("places_night_village", SoundTag.VARYING, false, R.string.s_places_night_village),
    Snd("places_temple", SoundTag.VARYING, false, R.string.s_places_temple),
    Snd("places_underwater", SoundTag.VARYING, false, R.string.s_places_underwater),
    Snd("rain_heavy_rain", SoundTag.STEADY, false, R.string.s_rain_heavy_rain),
    Snd("rain_light_rain", SoundTag.PEAKS, false, R.string.s_rain_light_rain),
    Snd("rain_rain_on_leaves", SoundTag.PEAKS, false, R.string.s_rain_rain_on_leaves),
    Snd("rain_rain_on_tent", SoundTag.PEAKS, false, R.string.s_rain_rain_on_tent),
    Snd("rain_rain_on_window", SoundTag.STEADY, false, R.string.s_rain_rain_on_window),
    Snd("rain_thunder", SoundTag.PEAKS, false, R.string.s_rain_thunder),
    Snd("things_ceiling_fan", SoundTag.STEADY, false, R.string.s_things_ceiling_fan),
    Snd("things_clock", SoundTag.STEADY, false, R.string.s_things_clock),
    Snd("things_singing_bowl", SoundTag.PEAKS, false, R.string.s_things_singing_bowl),
    Snd("things_wind_chimes", SoundTag.VARYING, false, R.string.s_things_wind_chimes),
    Snd("transport_inside_a_train", SoundTag.VARYING, false, R.string.s_transport_inside_a_train),
    Snd("transport_sailboat", SoundTag.PEAKS, false, R.string.s_transport_sailboat)
)

fun soundUri(id: String) = "asset:///sounds/$id.ogg"
