package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AccessibilityPreferences
import com.example.data.model.LourdesRegion
import com.example.data.model.MobilityProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
  name = "lourdes_accessibility_prefs",
)

class PreferencesRepository(private val context: Context) {
  private object Keys {
    val SELECTED_REGION = stringPreferencesKey("selected_region")
    val MOBILITY_PROFILE = stringPreferencesKey("mobility_profile")
    val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
    val LARGE_TEXT_SCALE = booleanPreferencesKey("large_text_scale")
    val LARGE_TOUCH_TARGETS = booleanPreferencesKey("large_touch_targets")
    val AUTO_SPEAK_SELECTION = booleanPreferencesKey("auto_speak_selection")
    val SHOW_OSM_TILES = booleanPreferencesKey("show_osm_tiles")
    val MAX_SLOPE_PERCENT = floatPreferencesKey("max_slope_percent")
    val DARK_THEME_OVERRIDE = stringPreferencesKey("dark_theme_override")
  }

  val preferences: Flow<AccessibilityPreferences> = context.dataStore.data.map { prefs ->
    val region = prefs[Keys.SELECTED_REGION]?.let {
      runCatching { LourdesRegion.valueOf(it) }.getOrNull()
    } ?: LourdesRegion.LOURDES_FRANCE

    val profile = prefs[Keys.MOBILITY_PROFILE]?.let {
      runCatching { MobilityProfile.valueOf(it) }.getOrNull()
    } ?: MobilityProfile.WHEELCHAIR

    val darkOverride = when (prefs[Keys.DARK_THEME_OVERRIDE]) {
      "DARK" -> true
      "LIGHT" -> false
      else -> null
    }

    AccessibilityPreferences(
      selectedRegion = region,
      mobilityProfile = profile,
      highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
      largeTextScale = prefs[Keys.LARGE_TEXT_SCALE] ?: false,
      largeTouchTargets = prefs[Keys.LARGE_TOUCH_TARGETS] ?: false,
      autoSpeakSelection = prefs[Keys.AUTO_SPEAK_SELECTION] ?: false,
      showOsmTiles = prefs[Keys.SHOW_OSM_TILES] ?: true,
      maxSlopePercent = prefs[Keys.MAX_SLOPE_PERCENT] ?: 6.0f,
      darkThemeOverride = darkOverride,
    )
  }

  suspend fun setSelectedRegion(region: LourdesRegion) {
    context.dataStore.edit { it[Keys.SELECTED_REGION] = region.name }
  }

  suspend fun setMobilityProfile(profile: MobilityProfile) {
    context.dataStore.edit { it[Keys.MOBILITY_PROFILE] = profile.name }
  }

  suspend fun setHighContrast(enabled: Boolean) {
    context.dataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
  }

  suspend fun setLargeTextScale(enabled: Boolean) {
    context.dataStore.edit { it[Keys.LARGE_TEXT_SCALE] = enabled }
  }

  suspend fun setLargeTouchTargets(enabled: Boolean) {
    context.dataStore.edit { it[Keys.LARGE_TOUCH_TARGETS] = enabled }
  }

  suspend fun setAutoSpeakSelection(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_SPEAK_SELECTION] = enabled }
  }

  suspend fun setShowOsmTiles(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SHOW_OSM_TILES] = enabled }
  }

  suspend fun setMaxSlopePercent(maxSlope: Float) {
    context.dataStore.edit { it[Keys.MAX_SLOPE_PERCENT] = maxSlope }
  }

  suspend fun setDarkThemeOverride(override: Boolean?) {
    context.dataStore.edit {
      it[Keys.DARK_THEME_OVERRIDE] = when (override) {
        true -> "DARK"
        false -> "LIGHT"
        null -> "SYSTEM"
      }
    }
  }
}
