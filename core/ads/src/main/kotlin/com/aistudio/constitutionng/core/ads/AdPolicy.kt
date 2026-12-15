package com.aistudio.constitutionng.core.ads

import java.util.Calendar
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

interface Clock {
  fun nowMs(): Long
}

class SystemClock @Inject constructor() : Clock {
  override fun nowMs(): Long = System.currentTimeMillis()
}

data class AdPolicyState(
  val launchCount: Int = 1,
  val cumulativeReadingSeconds: Long = 0L,
  val qualifyingTransitions: Int = 0,
  val lastFullScreenAdEpochMs: Long = 0L,
  val dailyDayKey: Int = 0,
  val dailyInterstitialCount: Int = 0,
  val dailyCombinedFullScreenCount: Int = 0,
  val adFreeUntilEpochMs: Long = 0L,
)

enum class FullScreenOpportunity {
  NONE,
  SHOW_INTERSTITIAL,
  OFFER_REWARDED_INTERSTITIAL_FALLBACK,
}

/**
 * Mediates all frequency caps, grace sessions, reading-time gates, and cooldowns for AdMob formats.
 */
@Singleton
class AdPolicy @Inject constructor(
  private val clock: Clock,
) {
  private var state = AdPolicyState(dailyDayKey = dayKey(clock.nowMs()))

  @Synchronized
  fun syncLaunchAndAdFree(launchCount: Int, adFreeUntilEpochMs: Long) {
    rolloverDayIfNeeded()
    state = state.copy(
      launchCount = launchCount,
      adFreeUntilEpochMs = adFreeUntilEpochMs,
    )
  }

  @Synchronized
  fun recordReadingSeconds(seconds: Long) {
    if (seconds > 0) {
      state = state.copy(cumulativeReadingSeconds = state.cumulativeReadingSeconds + seconds)
    }
  }

  @Synchronized
  fun isAdFreeActive(): Boolean = clock.nowMs() < state.adFreeUntilEpochMs

  @Synchronized
  fun canPreloadAutomaticAds(isConnected: Boolean, isUnmetered: Boolean, allowMeteredPreload: Boolean): Boolean {
    if (!isConnected) return false
    if (isAdFreeActive()) return false
    if (state.launchCount <= GRACE_SESSIONS) return false
    return isUnmetered || allowMeteredPreload
  }

  @Synchronized
  fun canShowChapterRewardedInterstitialOffer(isConnected: Boolean): Boolean {
    rolloverDayIfNeeded()
    if (!isConnected || isAdFreeActive()) return false
    val now = clock.nowMs()
    val cooldownOk = state.lastFullScreenAdEpochMs == 0L || (now - state.lastFullScreenAdEpochMs) >= MIN_COOLDOWN_MS
    return cooldownOk && state.dailyCombinedFullScreenCount < MAX_COMBINED_FULLSCREEN_PER_DAY
  }

  @Synchronized
  fun evaluateReaderExitTransition(
    isConnected: Boolean,
    interstitialReady: Boolean,
    rewardedInterstitialReady: Boolean,
  ): FullScreenOpportunity {
    rolloverDayIfNeeded()
    if (!isConnected) return FullScreenOpportunity.NONE
    if (isAdFreeActive()) return FullScreenOpportunity.NONE
    if (state.launchCount <= GRACE_SESSIONS) return FullScreenOpportunity.NONE
    if (state.cumulativeReadingSeconds < MIN_READING_SECONDS) return FullScreenOpportunity.NONE

    val nextTransition = state.qualifyingTransitions + 1
    state = state.copy(qualifyingTransitions = nextTransition)
    if (nextTransition % TRANSITION_MODULO != 0) return FullScreenOpportunity.NONE

    val now = clock.nowMs()
    val cooldownOk = state.lastFullScreenAdEpochMs == 0L || (now - state.lastFullScreenAdEpochMs) >= MIN_COOLDOWN_MS
    if (!cooldownOk) return FullScreenOpportunity.NONE
    if (state.dailyCombinedFullScreenCount >= MAX_COMBINED_FULLSCREEN_PER_DAY) return FullScreenOpportunity.NONE

    return when {
      interstitialReady && state.dailyInterstitialCount < MAX_INTERSTITIAL_PER_DAY ->
        FullScreenOpportunity.SHOW_INTERSTITIAL
      rewardedInterstitialReady ->
        FullScreenOpportunity.OFFER_REWARDED_INTERSTITIAL_FALLBACK
      else -> FullScreenOpportunity.NONE
    }
  }

  @Synchronized
  fun recordInterstitialShown() {
    rolloverDayIfNeeded()
    val now = clock.nowMs()
    state = state.copy(
      lastFullScreenAdEpochMs = now,
      dailyInterstitialCount = state.dailyInterstitialCount + 1,
      dailyCombinedFullScreenCount = state.dailyCombinedFullScreenCount + 1,
    )
  }

  @Synchronized
  fun recordRewardedInterstitialShown() {
    rolloverDayIfNeeded()
    val now = clock.nowMs()
    state = state.copy(
      lastFullScreenAdEpochMs = now,
      dailyCombinedFullScreenCount = state.dailyCombinedFullScreenCount + 1,
    )
  }

  @Synchronized
  fun currentState(): AdPolicyState = state

  private fun rolloverDayIfNeeded() {
    val today = dayKey(clock.nowMs())
    if (today != state.dailyDayKey) {
      state = state.copy(
        dailyDayKey = today,
        dailyInterstitialCount = 0,
        dailyCombinedFullScreenCount = 0,
      )
    }
  }

  private fun dayKey(epochMs: Long): Int {
    val cal = Calendar.getInstance(TimeZone.getDefault())
    cal.timeInMillis = epochMs
    return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
  }

  companion object {
    const val GRACE_SESSIONS = 2
    const val MIN_READING_SECONDS = 60L
    const val TRANSITION_MODULO = 3
    const val MIN_COOLDOWN_MS = 180_000L
    const val MAX_INTERSTITIAL_PER_DAY = 3
    const val MAX_COMBINED_FULLSCREEN_PER_DAY = 4
    const val REWARD_AD_FREE_24H_MS = 24 * 60 * 60 * 1000L
    const val REWARD_AD_FREE_1H_MS = 60 * 60 * 1000L
    const val REWARD_GOLD_THEME_24H_MS = 24 * 60 * 60 * 1000L
  }
}
