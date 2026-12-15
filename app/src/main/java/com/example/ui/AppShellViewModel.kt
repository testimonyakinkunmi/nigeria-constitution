package com.example.ui

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.constitutionng.core.ads.AdController
import com.aistudio.constitutionng.core.ads.RewardPerk
import com.aistudio.constitutionng.core.data.preferences.PreferencesRepository
import com.aistudio.constitutionng.core.data.reminder.LocalReminderScheduler
import com.aistudio.constitutionng.core.model.ReaderThemeMode
import com.aistudio.constitutionng.core.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppShellViewModel @Inject constructor(
  private val preferencesRepository: PreferencesRepository,
  private val reminderScheduler: LocalReminderScheduler,
  val adController: AdController,
) : ViewModel() {

  val preferences: StateFlow<UserPreferences> =
    preferencesRepository.preferences.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = UserPreferences(),
    )

  val isConnected: StateFlow<Boolean> = adController.isConnected

  private val _statusMessage = MutableStateFlow<String?>(null)
  val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

  fun refreshNetworkStatus() {
    adController.refreshNetworkStatus()
  }

  fun acceptDisclaimer() {
    viewModelScope.launch {
      preferencesRepository.setDisclaimerAccepted(true)
    }
  }

  fun setThemeMode(mode: ReaderThemeMode) {
    viewModelScope.launch {
      preferencesRepository.setReaderThemeMode(mode)
    }
  }

  fun setFontScale(scale: Float) {
    viewModelScope.launch {
      preferencesRepository.setFontScale(scale)
    }
  }

  fun setPersonalizedAdsEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setPersonalizedAdsEnabled(enabled)
    }
  }

  fun setPreloadAdsOnMetered(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setPreloadAdsOnMetered(enabled)
    }
  }

  fun setWeeklyRightsReminder(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setWeeklyRightsReminderEnabled(enabled)
      reminderScheduler.setWeeklyRightsReminder(enabled)
      _statusMessage.value =
        if (enabled) {
          "Weekly offline 'Know Your Right' study reminder enabled."
        } else {
          "Weekly study reminder turned off."
        }
    }
  }

  fun triggerRewardedPerk(activity: Activity, perk: RewardPerk) {
    adController.launchUserRewardedAd(
      activity = activity,
      perk = perk,
      onRewardGranted = {
        _statusMessage.value =
          when (perk) {
            RewardPerk.AD_FREE_24H -> "Ad-free reading unlocked for 24 hours."
            RewardPerk.AD_FREE_1H -> "Ad-free reading unlocked for 1 hour."
            RewardPerk.GOLD_THEME_24H -> {
              viewModelScope.launch {
                preferencesRepository.setReaderThemeMode(ReaderThemeMode.GOLD)
              }
              "Gold Reader theme unlocked and activated for 24 hours."
            }
            RewardPerk.SUPPORT_PROJECT -> "Thank you for supporting Constitution NG!"
          }
      },
      onUnavailable = { message ->
        _statusMessage.value = message
      },
    )
  }

  fun clearStatusMessage() {
    _statusMessage.value = null
  }
}
