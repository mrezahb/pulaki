package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CurrencyUnit
import com.example.data.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "taraz_settings")

data class UserSettings(
  val themePreference: ThemePreference = ThemePreference.DARK,
  val currencyUnit: CurrencyUnit = CurrencyUnit.TOMAN,
  val usePersianDigits: Boolean = true,
  val sampleInitialized: Boolean = false,
)

class SettingsRepository(private val context: Context) {

  private object Keys {
    val THEME = stringPreferencesKey("theme_preference")
    val CURRENCY = stringPreferencesKey("currency_unit")
    val PERSIAN_DIGITS = booleanPreferencesKey("persian_digits")
    val SAMPLE_INITIALIZED = booleanPreferencesKey("sample_initialized")
  }

  val settingsFlow: Flow<UserSettings> =
    context.dataStore.data.map { prefs ->
      val theme =
        prefs[Keys.THEME]?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
          ?: ThemePreference.DARK
      val currency =
        prefs[Keys.CURRENCY]?.let { runCatching { CurrencyUnit.valueOf(it) }.getOrNull() }
          ?: CurrencyUnit.TOMAN
      UserSettings(
        themePreference = theme,
        currencyUnit = currency,
        usePersianDigits = prefs[Keys.PERSIAN_DIGITS] ?: true,
        sampleInitialized = prefs[Keys.SAMPLE_INITIALIZED] ?: false,
      )
    }

  suspend fun setTheme(theme: ThemePreference) {
    context.dataStore.edit { it[Keys.THEME] = theme.name }
  }

  suspend fun setCurrencyUnit(unit: CurrencyUnit) {
    context.dataStore.edit { it[Keys.CURRENCY] = unit.name }
  }

  suspend fun setUsePersianDigits(enabled: Boolean) {
    context.dataStore.edit { it[Keys.PERSIAN_DIGITS] = enabled }
  }

  suspend fun markSampleInitialized(initialized: Boolean = true) {
    context.dataStore.edit { it[Keys.SAMPLE_INITIALIZED] = initialized }
  }
}
