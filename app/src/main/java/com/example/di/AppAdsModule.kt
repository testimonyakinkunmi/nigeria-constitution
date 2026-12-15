package com.example.di

import com.aistudio.constitutionng.core.ads.AdUnitConfig
import com.example.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppAdsModule {

  @Provides
  @Singleton
  fun provideAdUnitConfig(): AdUnitConfig =
    AdUnitConfig(
      interstitialUnitId = BuildConfig.ADMOB_INTERSTITIAL_ID,
      rewardedUnitId = BuildConfig.ADMOB_REWARDED_ID,
      rewardedInterstitialUnitId = BuildConfig.ADMOB_REWARDED_INTERSTITIAL_ID,
      nativeUnitId = BuildConfig.ADMOB_NATIVE_ID,
      isReleaseBuild = !BuildConfig.DEBUG,
    )
}
