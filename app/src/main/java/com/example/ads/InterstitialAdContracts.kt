package com.example.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * Optional lifecycle callbacks allowing the host app to pause/resume audio, videos,
 * or active countdown timers while an interstitial ad occupies the screen.
 */
interface AdMediaLifecycleCallbacks {
    fun onPauseForAd() {}
    fun onResumeAfterAd() {}
}

/**
 * Full-screen display callbacks abstracted from the Google Mobile Ads SDK for clean unit testing.
 */
interface InterstitialFullScreenCallbacks {
    fun onAdShowedFullScreenContent() {}
    fun onAdImpression() {}
    fun onAdClicked() {}
    fun onAdDismissedFullScreenContent() {}
    fun onAdFailedToShowFullScreenContent(errorCode: Int, errorMessage: String) {}
}

/**
 * Single-slot cached interstitial handle. Guarantees references can be disposed cleanly
 * without retaining dismissed or expired SDK objects.
 */
interface InterstitialAdHandle {
    fun show(activity: Activity, callbacks: InterstitialFullScreenCallbacks)
    fun dispose()
}

/**
 * Load callbacks invoked by [InterstitialAdProvider].
 */
interface InterstitialLoadCallbacks {
    fun onLoaded(ad: InterstitialAdHandle)
    fun onFailedToLoad(errorCode: Int, errorMessage: String)
}

/**
 * Abstraction for loading Google AdMob Interstitial ads.
 * Production uses [GoogleMobileAdsInterstitialProvider]; tests inject a deterministic mock.
 */
interface InterstitialAdProvider {
    fun loadAd(
        appContext: Context,
        adUnitId: String,
        callbacks: InterstitialLoadCallbacks
    )
}

/**
 * Official Google Mobile Ads SDK implementation of [InterstitialAdProvider].
 * Holds ZERO references to any Activity or Context.
 */
object GoogleMobileAdsInterstitialProvider : InterstitialAdProvider {

    override fun loadAd(
        appContext: Context,
        adUnitId: String,
        callbacks: InterstitialLoadCallbacks
    ) {
        val safeContext = appContext.applicationContext ?: appContext
        runCatching {
            InterstitialAd.load(
                safeContext,
                adUnitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        callbacks.onLoaded(GoogleInterstitialAdHandle(ad))
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        callbacks.onFailedToLoad(error.code, error.message)
                    }
                }
            )
        }.onFailure { throwable ->
            callbacks.onFailedToLoad(
                errorCode = -1,
                errorMessage = throwable.message ?: "interstitial_load_exception"
            )
        }
    }

    private class GoogleInterstitialAdHandle(
        private var ad: InterstitialAd?
    ) : InterstitialAdHandle {

        override fun show(activity: Activity, callbacks: InterstitialFullScreenCallbacks) {
            val instance = ad ?: run {
                callbacks.onAdFailedToShowFullScreenContent(-1, "ad_already_disposed")
                return
            }
            instance.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    callbacks.onAdShowedFullScreenContent()
                }

                override fun onAdImpression() {
                    callbacks.onAdImpression()
                }

                override fun onAdClicked() {
                    callbacks.onAdClicked()
                }

                override fun onAdDismissedFullScreenContent() {
                    dispose()
                    callbacks.onAdDismissedFullScreenContent()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    dispose()
                    callbacks.onAdFailedToShowFullScreenContent(adError.code, adError.message)
                }
            }
            runCatching {
                instance.show(activity)
            }.onFailure { throwable ->
                dispose()
                callbacks.onAdFailedToShowFullScreenContent(
                    -1,
                    throwable.message ?: "interstitial_show_exception"
                )
            }
        }

        override fun dispose() {
            ad?.fullScreenContentCallback = null
            ad = null
        }
    }
}
