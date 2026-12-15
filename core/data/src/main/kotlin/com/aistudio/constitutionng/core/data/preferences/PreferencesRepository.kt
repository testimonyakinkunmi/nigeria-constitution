package com.aistudio.constitutionng.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aistudio.constitutionng.core.model.ReaderThemeMode
import com.aistudio.constitutionng.core.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPreferencesDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "constitution_user_prefs")

@Singleton
class PreferencesRepository @Inject constructor(
  @ApplicationContext private val context: Context,
) {
  private object Keys {
    val DISCLAIMER_ACCEPTED = booleanPreferencesKey("disclaimer_accepted")
    val FONT_SCALE = floatPreferencesKey("font_scale")
    val READER_THEME = stringPreferencesKey("reader_theme")
    val PERSONALIZED_ADS = booleanPreferencesKey("personalized_ads")
    val PRELOAD_ADS_METERED = booleanPreferencesKey("preload_ads_metered")
    val WEEKLY_REMINDER = booleanPreferencesKey("weekly_rights_reminder")
    val AD_FREE_UNTIL = longPreferencesKey("ad_free_until_ms")
    val GOLD_THEME_UNTIL = longPreferencesKey("gold_theme_until_ms")
    val LAUNCH_COUNT = intPreferencesKey("app_launch_count")
  }

  val preferences: Flow<UserPreferences> =
    context.userPreferencesDataStore.data.map { prefs ->
      val themeName = prefs[Keys.READER_THEME] ?: ReaderThemeMode.SYSTEM.name
      val theme = runCatching { ReaderThemeMode.valueOf(themeName) }.getOrDefault(ReaderThemeMode.SYSTEM)
      UserPreferences(
        disclaimerAccepted = prefs[Keys.DISCLAIMER_ACCEPTED] ?: false,
        fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.5f),
        readerThemeMode = theme,
        personalizedAdsEnabled = prefs[Keys.PERSONALIZED_ADS] ?: true,
        preloadAdsOnMetered = prefs[Keys.PRELOAD_ADS_METERED] ?: false,
        weeklyRightsReminderEnabled = prefs[Keys.WEEKLY_REMINDER] ?: false,
        adFreeUntilEpochMs = prefs[Keys.AD_FREE_UNTIL] ?: 0L,
        goldThemeUnlockedUntilEpochMs = prefs[Keys.GOLD_THEME_UNTIL] ?: 0L,
        appLaunchCount = prefs[Keys.LAUNCH_COUNT] ?: 0,
      )
    }

  suspend fun setDisclaimerAccepted(accepted: Boolean) {
    context.userPreferencesDataStore.edit { it[Keys.DISCLAIMER_ACCEPTED] = accepted }
  }

  suspend fun setFontScale(scale: Float) {
    context.userPreferencesDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.5f) }
  }

  suspend fun setReaderThemeMode(mode: ReaderThemeMode) {
    context.userPreferencesDataStore.edit { it[Keys.READER_THEME] = mode.name }
  }

  suspend fun setPersonalizedAdsEnabled(enabled: Boolean) {
    context.userPreferencesDataStore.edit { it[Keys.PERSONALIZED_ADS] = enabled }
  }

  suspend fun setPreloadAdsOnMetered(enabled: Boolean) {
    context.userPreferencesDataStore.edit { it[Keys.PRELOAD_ADS_METERED] = enabled }
  }

  suspend fun setWeeklyRightsReminderEnabled(enabled: Boolean) {
    context.userPreferencesDataStore.edit { it[Keys.WEEKLY_REMINDER] = enabled }
  }

  suspend fun grantAdFreeUntil(epochMs: Long) {
    context.userPreferencesDataStore.edit { prefs ->
      val current = prefs[Keys.AD_FREE_UNTIL] ?: 0L
      prefs[Keys.AD_FREE_UNTIL] = maxOf(current, epochMs)
    }
  }

  suspend fun grantGoldThemeUntil(epochMs: Long) {
    context.userPreferencesDataStore.edit { prefs ->
      val current = prefs[Keys.GOLD_THEME_UNTIL] ?: 0L
      prefs[Keys.GOLD_THEME_UNTIL] = maxOf(current, epochMs)
    }
  }

  suspend fun incrementLaunchCount(): Int {
    var updated = 1
    context.userPreferencesDataStore.edit { prefs ->
      updated = (prefs[Keys.LAUNCH_COUNT] ?: 0) + 1
      prefs[Keys.LAUNCH_COUNT] = updated
    }
    return updated
  }
}
