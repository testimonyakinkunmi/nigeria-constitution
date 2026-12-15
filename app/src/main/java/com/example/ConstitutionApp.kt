package com.example

import android.app.Application
import com.aistudio.constitutionng.core.data.preferences.PreferencesRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Application entry point.
 * MobileAds and UMP consent are intentionally NOT initialized here so cold start stays < 2s offline.
 */
@HiltAndroidApp
class ConstitutionApp : Application() {

  @Inject lateinit var preferencesRepository: PreferencesRepository

  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onCreate() {
    super.onCreate()
    appScope.launch {
      preferencesRepository.incrementLaunchCount()
    }
  }
}
