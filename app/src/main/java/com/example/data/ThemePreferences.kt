package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppBrightnessMode
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.GlassFrostLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "hesabdar_theme_prefs")

data class ThemeConfig(
  val colorTheme: AppColorTheme = AppColorTheme.EMERALD_OCEAN,
  val brightnessMode: AppBrightnessMode = AppBrightnessMode.DARK,
  val frostLevel: GlassFrostLevel = GlassFrostLevel.BALANCED,
)

class ThemePreferences(private val context: Context) {
  private val keyColorTheme = stringPreferencesKey("color_theme")
  private val keyBrightness = stringPreferencesKey("brightness_mode")
  private val keyFrost = stringPreferencesKey("frost_level")

  val themeConfig: Flow<ThemeConfig> = context.applicationContext.themeDataStore.data
    .catch { error ->
      if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
      else throw error
    }
    .map { prefs ->
      val colorName = prefs[keyColorTheme]
      val brightnessName = prefs[keyBrightness]
      val frostName = prefs[keyFrost]
      ThemeConfig(
        colorTheme = AppColorTheme.entries.firstOrNull { it.name == colorName } ?: AppColorTheme.EMERALD_OCEAN,
        brightnessMode = AppBrightnessMode.entries.firstOrNull { it.name == brightnessName } ?: AppBrightnessMode.DARK,
        frostLevel = GlassFrostLevel.entries.firstOrNull { it.name == frostName } ?: GlassFrostLevel.BALANCED,
      )
    }

  suspend fun setColorTheme(theme: AppColorTheme) {
    context.applicationContext.themeDataStore.edit { it[keyColorTheme] = theme.name }
  }

  suspend fun setBrightnessMode(mode: AppBrightnessMode) {
    context.applicationContext.themeDataStore.edit { it[keyBrightness] = mode.name }
  }

  suspend fun setFrostLevel(level: GlassFrostLevel) {
    context.applicationContext.themeDataStore.edit { it[keyFrost] = level.name }
  }
}
