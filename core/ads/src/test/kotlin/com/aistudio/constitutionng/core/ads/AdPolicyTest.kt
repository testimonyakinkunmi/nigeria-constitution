package com.aistudio.constitutionng.core.ads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdPolicyTest {

  private class FakeClock(var now: Long) : Clock {
    override fun nowMs(): Long = now
  }

  @Test
  fun `grace sessions 1 and 2 and offline block all full-screen ads`() {
    val clock = FakeClock(1_700_000_000_000L)
    val policy = AdPolicy(clock)
    policy.syncLaunchAndAdFree(launchCount = 2, adFreeUntilEpochMs = 0L)
    policy.recordReadingSeconds(120L)

    assertEquals(
      FullScreenOpportunity.NONE,
      policy.evaluateReaderExitTransition(isConnected = true, interstitialReady = true, rewardedInterstitialReady = true),
    )

    policy.syncLaunchAndAdFree(launchCount = 3, adFreeUntilEpochMs = 0L)
    assertEquals(
      FullScreenOpportunity.NONE,
      policy.evaluateReaderExitTransition(isConnected = false, interstitialReady = true, rewardedInterstitialReady = true),
    )
  }

  @Test
  fun `interstitial enforces 60s gate every 3rd transition 180s cooldown and 3 per day cap`() {
    val clock = FakeClock(1_700_000_000_000L)
    val policy = AdPolicy(clock)
    policy.syncLaunchAndAdFree(launchCount = 3, adFreeUntilEpochMs = 0L)

    // Less than 60s reading -> none
    policy.recordReadingSeconds(45L)
    assertEquals(
      FullScreenOpportunity.NONE,
      policy.evaluateReaderExitTransition(isConnected = true, interstitialReady = true, rewardedInterstitialReady = true),
    )

    // Reach 60s reading: transitions 1 and 2 -> NONE, transition 3 -> SHOW_INTERSTITIAL
    policy.recordReadingSeconds(20L)
    assertEquals(
      FullScreenOpportunity.NONE,
      policy.evaluateReaderExitTransition(isConnected = true, interstitialReady = true, rewardedInterstitialReady = true),
    )
    assertEquals(
      FullScreenOpportunity.NONE,
      policy.evaluateReaderExitTransition(isConnected = true, interstitialReady = true, rewardedInterstitialReady = true),
    )
    assertEquals(
      FullScreenOpportunity.SHOW_INTERSTITIAL,
      policy.evaluateReaderExitTransition(isConnected = true, interstitialReady = true, rewardedInterstitialReady = true),
    )
    policy.recordInterstitialShown()

    // Advance 3 transitions within 60s (< 180s cooldown) -> blocked
    clock.now += 60_000L
    repeat(3) {
      val result = policy.evaluateReaderExitTransition(isConnected = true, interstitialReady = true, rewardedInterstitialReady = true)
      assertEquals(FullScreenOpportunity.NONE, result)
    }

    // Advance past 180s -> allowed 2nd & 3rd time, 4th falls back to rewarded interstitial offer if ready
    repeat(2) {
      clock.now += 200_000L
      repeat(2) {
        assertEquals(FullScreenOpportunity.NONE, policy.evaluateReaderExitTransition(true, true, true))
      }
      assertEquals(FullScreenOpportunity.SHOW_INTERSTITIAL, policy.evaluateReaderExitTransition(true, true, true))
      policy.recordInterstitialShown()
    }

    // Now 3 interstitials shown today; 4th combined full-screen slot can offer rewarded interstitial fallback
    clock.now += 200_000L
    repeat(2) {
      assertEquals(FullScreenOpportunity.NONE, policy.evaluateReaderExitTransition(true, true, true))
    }
    assertEquals(
      FullScreenOpportunity.OFFER_REWARDED_INTERSTITIAL_FALLBACK,
      policy.evaluateReaderExitTransition(true, interstitialReady = true, rewardedInterstitialReady = true),
    )
    policy.recordRewardedInterstitialShown()

    // 5th full-screen today -> blocked by 4/day combined cap
    clock.now += 200_000L
    repeat(3) {
      assertEquals(
        FullScreenOpportunity.NONE,
        policy.evaluateReaderExitTransition(true, true, true),
      )
    }
  }

  @Test
  fun `metered preload is blocked by default and ad-free window disables ads`() {
    val clock = FakeClock(1_700_000_000_000L)
    val policy = AdPolicy(clock)
    policy.syncLaunchAndAdFree(launchCount = 4, adFreeUntilEpochMs = 0L)

    assertFalse(policy.canPreloadAutomaticAds(isConnected = true, isUnmetered = false, allowMeteredPreload = false))
    assertTrue(policy.canPreloadAutomaticAds(isConnected = true, isUnmetered = true, allowMeteredPreload = false))

    policy.syncLaunchAndAdFree(launchCount = 4, adFreeUntilEpochMs = clock.now + 3_600_000L)
    assertTrue(policy.isAdFreeActive())
    assertFalse(policy.canPreloadAutomaticAds(isConnected = true, isUnmetered = true, allowMeteredPreload = true))
  }

  @Test
  fun `ad unit config detects google test ids`() {
    val testConfig = AdUnitConfig(
      interstitialUnitId = AdUnitConfig.TEST_INTERSTITIAL,
      rewardedUnitId = AdUnitConfig.TEST_REWARDED,
      rewardedInterstitialUnitId = AdUnitConfig.TEST_REWARDED_INTERSTITIAL,
      nativeUnitId = AdUnitConfig.TEST_NATIVE,
      isReleaseBuild = false,
    )
    assertTrue(testConfig.containsGoogleTestIds())

    val prodConfig = AdUnitConfig(
      interstitialUnitId = "ca-app-pub-1234567890123456/1111111111",
      rewardedUnitId = "ca-app-pub-1234567890123456/2222222222",
      rewardedInterstitialUnitId = "ca-app-pub-1234567890123456/3333333333",
      nativeUnitId = "ca-app-pub-1234567890123456/4444444444",
      isReleaseBuild = true,
    )
    assertFalse(prodConfig.containsGoogleTestIds())
  }
}
