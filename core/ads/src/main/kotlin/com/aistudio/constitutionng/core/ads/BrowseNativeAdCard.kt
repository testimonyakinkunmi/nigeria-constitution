package com.aistudio.constitutionng.core.ads

import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

/**
 * Browse-list-only native ad slot. Never rendered on Home, Reader, or Search results.
 * Collapses with zero layout gap when offline, during grace sessions, or when ad-free is active.
 */
@Composable
fun BrowseNativeAdSlot(
  adController: AdController,
  personalizedAds: Boolean,
  preloadMetered: Boolean,
  modifier: Modifier = Modifier,
) {
  var loadedAd by remember { mutableStateOf<NativeAd?>(null) }
  var failed by remember { mutableStateOf(false) }

  LaunchedEffect(personalizedAds, preloadMetered) {
    if (!failed && loadedAd == null) {
      adController.loadNativeAdIfEligible(
        personalized = personalizedAds,
        preloadMetered = preloadMetered,
        onLoaded = { native -> loadedAd = native },
        onFailed = { failed = true },
      )
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      loadedAd?.destroy()
      loadedAd = null
    }
  }

  val ad = loadedAd ?: return

  AndroidView(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    factory = { ctx ->
      val view = LayoutInflater.from(ctx).inflate(R.layout.item_browse_native_ad, null) as NativeAdView
      val headline = view.findViewById<TextView>(R.id.ad_headline)
      val body = view.findViewById<TextView>(R.id.ad_body)
      val cta = view.findViewById<Button>(R.id.ad_call_to_action)

      view.headlineView = headline
      view.bodyView = body
      view.callToActionView = cta

      headline.text = ad.headline ?: ""
      body.text = ad.body ?: ""
      body.visibility = if (ad.body.isNullOrBlank()) View.GONE else View.VISIBLE
      cta.text = ad.callToAction ?: "Learn more"
      cta.visibility = if (ad.callToAction.isNullOrBlank()) View.GONE else View.VISIBLE

      view.setNativeAd(ad)
      view
    },
    onRelease = {
      ad.destroy()
    },
  )
}
