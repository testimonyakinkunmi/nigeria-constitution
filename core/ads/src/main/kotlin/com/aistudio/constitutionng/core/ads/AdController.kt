package com.aistudio.constitutionng.core.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import com.aistudio.constitutionng.core.data.preferences.PreferencesRepository
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

enum class RewardPerk {
  AD_FREE_24H,
  AD_FREE_1H,
  GOLD_THEME_24H,
  SUPPORT_PROJECT,
}

@Singleton
class AdController @Inject constructor(
  @ApplicationContext private val context: Context,
  private val adUnitConfig: AdUnitConfig,
  val adPolicy: AdPolicy,
  private val preferencesRepository: PreferencesRepository,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  @Volatile private var sdkInitialized = false
  @Volatile private var interstitialAd: InterstitialAd? = null
  @Volatile private var rewardedAd: RewardedAd? = null
  @Volatile private var rewardedInterstitialAd: RewardedInterstitialAd? = null
  @Volatile private var loadingInterstitial = false
  @Volatile private var loadingRewarded = false
  @Volatile private var loadingRewardedInterstitial = false

  private val _isConnected = MutableStateFlow(false)
  val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

  fun refreshNetworkStatus(): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val net = cm?.activeNetwork
    val caps = if (net != null) cm.getNetworkCapabilities(net) else null
    val connected =
      caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    _isConnected.value = connected
    return connected
  }

  fun isUnmeteredNetwork(): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val net = cm?.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(net) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
  }

  /**
   * Never call during Application.onCreate(). Deferred until after first frame and consent.
   */
  fun initializePostFrameAndConsent(activity: Activity) {
    val connected = refreshNetworkStatus()
    if (!connected) return

    scope.launch {
      val prefs = preferencesRepository.preferences.first()
      adPolicy.syncLaunchAndAdFree(prefs.appLaunchCount, prefs.adFreeUntilEpochMs)

      val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
      val params =
        ConsentRequestParameters.Builder()
          .setTagForUnderAgeOfConsent(false)
          .build()

      consentInfo.requestConsentInfoUpdate(
        activity,
        params,
        {
          UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
            if (consentInfo.canRequestAds()) {
              ensureMobileAdsInitialized(prefs.personalizedAdsEnabled, prefs.preloadAdsOnMetered)
            }
          }
        },
        {
          // Offline / timeout / UMP unavailable: fail silently; retry later if online
        },
      )
    }
  }

  private fun ensureMobileAdsInitialized(personalized: Boolean, preloadMetered: Boolean) {
    if (!refreshNetworkStatus()) return
    if (!sdkInitialized) {
      val requestConfig =
        RequestConfiguration.Builder()
          .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE)
          .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG)
          .build()
      MobileAds.setRequestConfiguration(requestConfig)
      MobileAds.initialize(context) {
        sdkInitialized = true
        maybePreloadAutomaticFormats(personalized, preloadMetered)
      }
    } else {
      maybePreloadAutomaticFormats(personalized, preloadMetered)
    }
  }

  private fun maybePreloadAutomaticFormats(personalized: Boolean, preloadMetered: Boolean) {
    val connected = refreshNetworkStatus()
    if (!adPolicy.canPreloadAutomaticAds(connected, isUnmeteredNetwork(), preloadMetered)) return

    if (interstitialAd == null && !loadingInterstitial) {
      loadingInterstitial = true
      InterstitialAd.load(
        context,
        adUnitConfig.interstitialUnitId,
        buildAdRequest(personalized),
        object : InterstitialAdLoadCallback() {
          override fun onAdLoaded(ad: InterstitialAd) {
            interstitialAd = ad
            loadingInterstitial = false
          }

          override fun onAdFailedToLoad(error: LoadAdError) {
            interstitialAd = null
            loadingInterstitial = false
          }
        },
      )
    }

    if (rewardedInterstitialAd == null && !loadingRewardedInterstitial) {
      loadingRewardedInterstitial = true
      RewardedInterstitialAd.load(
        context,
        adUnitConfig.rewardedInterstitialUnitId,
        buildAdRequest(personalized),
        object : RewardedInterstitialAdLoadCallback() {
          override fun onAdLoaded(ad: RewardedInterstitialAd) {
            rewardedInterstitialAd = ad
            loadingRewardedInterstitial = false
          }

          override fun onAdFailedToLoad(error: LoadAdError) {
            rewardedInterstitialAd = null
            loadingRewardedInterstitial = false
          }
        },
      )
    }
  }

  fun onReaderExitTransition(
    activity: Activity,
    onOfferRewardedInterstitialFallback: () -> Unit,
    onCompleted: () -> Unit,
  ) {
    val connected = refreshNetworkStatus()
    val opportunity =
      adPolicy.evaluateReaderExitTransition(
        isConnected = connected,
        interstitialReady = interstitialAd != null,
        rewardedInterstitialReady = rewardedInterstitialAd != null,
      )

    when (opportunity) {
      FullScreenOpportunity.NONE -> onCompleted()
      FullScreenOpportunity.SHOW_INTERSTITIAL -> {
        val ad = interstitialAd ?: run {
          onCompleted()
          return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
          override fun onAdDismissedFullScreenContent() {
            interstitialAd = null
            onCompleted()
            scope.launch {
              val prefs = preferencesRepository.preferences.first()
              maybePreloadAutomaticFormats(prefs.personalizedAdsEnabled, prefs.preloadAdsOnMetered)
            }
          }

          override fun onAdFailedToShowFullScreenContent(error: AdError) {
            interstitialAd = null
            onCompleted()
          }
        }
        adPolicy.recordInterstitialShown()
        ad.show(activity)
      }
      FullScreenOpportunity.OFFER_REWARDED_INTERSTITIAL_FALLBACK -> {
        onOfferRewardedInterstitialFallback()
      }
    }
  }

  fun showRewardedInterstitialOptIn(
    activity: Activity,
    onRewardGranted: () -> Unit,
    onClosed: () -> Unit,
  ) {
    val ad = rewardedInterstitialAd ?: run {
      onClosed()
      return
    }
    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
      override fun onAdDismissedFullScreenContent() {
        rewardedInterstitialAd = null
        onClosed()
      }

      override fun onAdFailedToShowFullScreenContent(error: AdError) {
        rewardedInterstitialAd = null
        onClosed()
      }
    }
    adPolicy.recordRewardedInterstitialShown()
    ad.show(activity) {
      scope.launch {
        val until = System.currentTimeMillis() + AdPolicy.REWARD_AD_FREE_1H_MS
        preferencesRepository.grantAdFreeUntil(until)
        val prefs = preferencesRepository.preferences.first()
        adPolicy.syncLaunchAndAdFree(prefs.appLaunchCount, prefs.adFreeUntilEpochMs)
        onRewardGranted()
      }
    }
  }

  fun isRewardedInterstitialReady(): Boolean = rewardedInterstitialAd != null

  /**
   * User-initiated rewarded ad: allowed on metered network since user explicitly tapped.
   */
  fun launchUserRewardedAd(
    activity: Activity,
    perk: RewardPerk,
    onRewardGranted: () -> Unit,
    onUnavailable: (String) -> Unit,
  ) {
    if (!refreshNetworkStatus()) {
      onUnavailable("Connect to the internet to watch a short rewarded ad.")
      return
    }
    scope.launch {
      val prefs = preferencesRepository.preferences.first()
      if (!sdkInitialized) {
        MobileAds.initialize(context) { sdkInitialized = true }
      }
      val existing = rewardedAd
      if (existing != null) {
        showLoadedRewarded(activity, existing, perk, onRewardGranted, onUnavailable)
      } else if (!loadingRewarded) {
        loadingRewarded = true
        RewardedAd.load(
          context,
          adUnitConfig.rewardedUnitId,
          buildAdRequest(prefs.personalizedAdsEnabled),
          object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
              loadingRewarded = false
              rewardedAd = ad
              showLoadedRewarded(activity, ad, perk, onRewardGranted, onUnavailable)
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
              loadingRewarded = false
              rewardedAd = null
              onUnavailable("No ad available right now. Please try again shortly.")
            }
          },
        )
      }
    }
  }

  private fun showLoadedRewarded(
    activity: Activity,
    ad: RewardedAd,
    perk: RewardPerk,
    onRewardGranted: () -> Unit,
    onUnavailable: (String) -> Unit,
  ) {
    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
      override fun onAdDismissedFullScreenContent() {
        rewardedAd = null
      }

      override fun onAdFailedToShowFullScreenContent(error: AdError) {
        rewardedAd = null
        onUnavailable("Could not display ad right now.")
      }
    }
    ad.show(activity) {
      scope.launch {
        val now = System.currentTimeMillis()
        when (perk) {
          RewardPerk.AD_FREE_24H ->
            preferencesRepository.grantAdFreeUntil(now + AdPolicy.REWARD_AD_FREE_24H_MS)
          RewardPerk.AD_FREE_1H ->
            preferencesRepository.grantAdFreeUntil(now + AdPolicy.REWARD_AD_FREE_1H_MS)
          RewardPerk.GOLD_THEME_24H ->
            preferencesRepository.grantGoldThemeUntil(now + AdPolicy.REWARD_GOLD_THEME_24H_MS)
          RewardPerk.SUPPORT_PROJECT -> Unit
        }
        val prefs = preferencesRepository.preferences.first()
        adPolicy.syncLaunchAndAdFree(prefs.appLaunchCount, prefs.adFreeUntilEpochMs)
        onRewardGranted()
      }
    }
  }

  fun loadNativeAdIfEligible(
    personalized: Boolean,
    preloadMetered: Boolean,
    onLoaded: (NativeAd) -> Unit,
    onFailed: () -> Unit,
  ) {
    val connected = refreshNetworkStatus()
    if (!adPolicy.canPreloadAutomaticAds(connected, isUnmeteredNetwork(), preloadMetered)) {
      onFailed()
      return
    }
    val loader =
      AdLoader.Builder(context, adUnitConfig.nativeUnitId)
        .forNativeAd { nativeAd -> onLoaded(nativeAd) }
        .withAdListener(
          object : com.google.android.gms.ads.AdListener() {
            override fun onAdFailedToLoad(error: LoadAdError) {
              onFailed()
            }
          }
        )
        .withNativeAdOptions(NativeAdOptions.Builder().build())
        .build()

    loader.loadAd(buildAdRequest(personalized))
  }

  fun buildAdRequest(personalized: Boolean): AdRequest {
    val builder = AdRequest.Builder()
    if (!personalized) {
      val extras = Bundle().apply { putString("npa", "1") }
      builder.addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
    }
    return builder.build()
  }
}
