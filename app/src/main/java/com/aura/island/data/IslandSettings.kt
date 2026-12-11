package com.aura.island.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "aura_island_settings")

data class IslandSettings(
    val onboardingComplete: Boolean = false,
    val glassStyle: String = "Dark Glass",
    val springPreset: String = "iOS 27",
    val refraction: Float = 0.35f,
    val distortion: Float = 0.22f,
    val motionBlur: Boolean = true,
    val lowEndAuto: Boolean = true,
    val effects: Set<String> = emptySet(),
    val modules: Set<String> = setOf("Calls", "Media", "Navigation", "Timers"),
)

class IslandSettingsStore(private val context: Context) {
    val settings: Flow<IslandSettings> = context.settingsDataStore.data.map { preferences ->
        IslandSettings(
            onboardingComplete = preferences[Keys.onboarding] ?: false,
            glassStyle = preferences[Keys.style] ?: "Dark Glass",
            springPreset = preferences[Keys.spring] ?: "iOS 27",
            refraction = preferences[Keys.refraction] ?: 0.35f,
            distortion = preferences[Keys.distortion] ?: 0.22f,
            motionBlur = preferences[Keys.motionBlur] ?: true,
            lowEndAuto = preferences[Keys.lowEndAuto] ?: true,
            effects = preferences[Keys.effects]?.split('|')?.filter(String::isNotBlank)?.toSet().orEmpty(),
            modules = preferences[Keys.modules]?.split('|')?.filter(String::isNotBlank)?.toSet()
                ?: IslandSettings().modules,
        )
    }

    suspend fun completeOnboarding() {
        context.settingsDataStore.edit { it[Keys.onboarding] = true }
    }

    suspend fun setStyle(value: String) {
        context.settingsDataStore.edit { it[Keys.style] = value }
    }

    suspend fun setSpring(value: String) {
        context.settingsDataStore.edit { it[Keys.spring] = value }
    }

    suspend fun setRefraction(value: Float) {
        context.settingsDataStore.edit { it[Keys.refraction] = value.coerceIn(0f, 1f) }
    }

    suspend fun setDistortion(value: Float) {
        context.settingsDataStore.edit { it[Keys.distortion] = value.coerceIn(0f, 1f) }
    }

    suspend fun setMotionBlur(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.motionBlur] = enabled }
    }

    suspend fun setLowEndAuto(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.lowEndAuto] = enabled }
    }

    suspend fun toggleEffect(effect: String, enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            val current = preferences[Keys.effects]?.split('|')?.filter(String::isNotBlank)?.toMutableSet()
                ?: mutableSetOf()
            if (enabled) current.add(effect) else current.remove(effect)
            preferences[Keys.effects] = current.joinToString("|")
        }
    }

    suspend fun toggleModule(module: String, enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            val current = preferences[Keys.modules]?.split('|')?.filter(String::isNotBlank)?.toMutableSet()
                ?: IslandSettings().modules.toMutableSet()
            if (enabled) current.add(module) else current.remove(module)
            preferences[Keys.modules] = current.joinToString("|")
        }
    }

    suspend fun importSettings(json: String) {
        val parsed = org.json.JSONObject(json)
        context.settingsDataStore.edit { preferences ->
            if (parsed.has("glassStyle")) preferences[Keys.style] = parsed.getString("glassStyle")
            if (parsed.has("springPreset")) preferences[Keys.spring] = parsed.getString("springPreset")
            if (parsed.has("refraction")) preferences[Keys.refraction] = parsed.getDouble("refraction").toFloat()
                .coerceIn(0f, 1f)
            if (parsed.has("distortion")) preferences[Keys.distortion] = parsed.getDouble("distortion").toFloat()
                .coerceIn(0f, 1f)
        }
    }

    companion object {
        fun export(settings: IslandSettings): String = org.json.JSONObject()
            .put("glassStyle", settings.glassStyle)
            .put("springPreset", settings.springPreset)
            .put("refraction", settings.refraction)
            .put("distortion", settings.distortion)
            .put("motionBlur", settings.motionBlur)
            .put("effects", org.json.JSONArray(settings.effects.toList()))
            .put("modules", org.json.JSONArray(settings.modules.toList()))
            .toString(2)
    }

    private object Keys {
        val onboarding = booleanPreferencesKey("onboarding_complete")
        val style = stringPreferencesKey("glass_style")
        val spring = stringPreferencesKey("spring_preset")
        val refraction = floatPreferencesKey("refraction")
        val distortion = floatPreferencesKey("distortion")
        val motionBlur = booleanPreferencesKey("motion_blur")
        val lowEndAuto = booleanPreferencesKey("low_end_auto")
        val effects = stringPreferencesKey("effects")
        val modules = stringPreferencesKey("modules")
    }
}
