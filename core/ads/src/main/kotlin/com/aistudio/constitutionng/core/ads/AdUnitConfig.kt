package com.aistudio.constitutionng.core.ads

data class AdUnitConfig(
  val interstitialUnitId: String,
  val rewardedUnitId: String,
  val rewardedInterstitialUnitId: String,
  val nativeUnitId: String,
  val isReleaseBuild: Boolean,
) {
  fun containsGoogleTestIds(): Boolean {
    val testPrefix = "ca-app-pub-3940256099942544"
    return listOf(
      interstitialUnitId,
      rewardedUnitId,
      rewardedInterstitialUnitId,
      nativeUnitId,
    ).any { it.startsWith(testPrefix) }
  }

  companion object {
    const val TEST_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED = "ca-app-pub-3940256099942544/5224354917"
    const val TEST_REWARDED_INTERSTITIAL = "ca-app-pub-3940256099942544/7358091029"
    const val TEST_NATIVE = "ca-app-pub-3940256099942544/2247696110"
  }
}
