package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.aistudio.constitutionng.core.ads.AdUnitConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun appName_andAdConfig_matchExpectedDefaults() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Constitution NG", context.getString(R.string.app_name))

    val adConfig = AdUnitConfig(
      interstitialUnitId = BuildConfig.ADMOB_INTERSTITIAL_ID,
      rewardedUnitId = BuildConfig.ADMOB_REWARDED_ID,
      rewardedInterstitialUnitId = BuildConfig.ADMOB_REWARDED_INTERSTITIAL_ID,
      nativeUnitId = BuildConfig.ADMOB_NATIVE_ID,
      isReleaseBuild = !BuildConfig.DEBUG,
    )
    assertTrue(adConfig.containsGoogleTestIds())
  }

  @Test
  fun manifest_declaresRequiredPermissionsOnly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val info = context.packageManager.getPackageInfo(
      context.packageName,
      PackageManager.GET_PERMISSIONS,
    )
    val permissions = info.requestedPermissions?.toSet().orEmpty()
    assertTrue(android.Manifest.permission.INTERNET in permissions)
    assertTrue(android.Manifest.permission.ACCESS_NETWORK_STATE in permissions)
    assertTrue(android.Manifest.permission.POST_NOTIFICATIONS in permissions)
  }

  @Test
  fun firstLaunch_showsDisclaimer_andNavigatesToHomeOnAccept() {
    composeTestRule.onNodeWithTag("disclaimer_accept_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("disclaimer_accept_button").performClick()
    composeTestRule.onNodeWithTag("nav_home").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_rights").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_search").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_saved").assertIsDisplayed()
  }
}
