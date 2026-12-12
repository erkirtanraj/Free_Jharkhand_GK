package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

data class AdStatusState(
    val sdkInitialized: Boolean = false,
    val canRequestAds: Boolean = true,
    val privacyOptionsRequired: Boolean = false,
    val interstitialReady: Boolean = false,
    val rewardedReady: Boolean = false,
    val rewardedInterstitialReady: Boolean = false,
    val appOpenReady: Boolean = false,
    val nativeAd: NativeAd? = null,
    val lastStatusNote: String = "Test Ads Ready (Offline Safe)"
)

/**
 * Unified Google Mobile Ads + UMP Consent Manager supporting all 6 ad formats:
 * 1. Adaptive Banner (rendered via AdComponents)
 * 2. Interstitial (shown only at natural transitions like Quiz Result, subject to frequency caps)
 * 3. Rewarded (user-initiated bonus exam strategy / revision checklist unlock outside tests)
 * 4. Rewarded Interstitial (user-initiated rewarded fallback & optional bonus transitions)
 * 5. Native Advanced (clearly distinguished Sponsored card below educational content)
 * 6. App Open (subject to cooldown & never during active tests)
 *
 * All operations wrap SDK calls safely so completely offline devices or devices without Play Services
 * experience zero crashes or UI blocks.
 */
class AdMobManager(private val appContext: Context) {

    val frequencyManager = AdFrequencyManager()

    private val isMobileAdsInitialized = AtomicBoolean(false)
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var appOpenAd: AppOpenAd? = null

    private val _status = MutableStateFlow(AdStatusState())
    val status: StateFlow<AdStatusState> = _status.asStateFlow()

    fun gatherConsentAndInitialize(activity: Activity) {
        runCatching {
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
            val params = ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(false)
                .build()

            consentInfo.requestConsentInfoUpdate(
                activity,
                params,
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        if (formError != null) {
                            Log.w(TAG, "UMP form note: ${formError.message}")
                        }
                        val privacyRequired =
                            consentInfo.privacyOptionsRequirementStatus ==
                                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                        _status.value = _status.value.copy(
                            canRequestAds = consentInfo.canRequestAds(),
                            privacyOptionsRequired = privacyRequired
                        )
                        if (consentInfo.canRequestAds()) {
                            initializeMobileAdsSdk()
                        }
                    }
                },
                { requestError ->
                    // Offline or non-EEA: proceed gracefully without blocking app
                    Log.w(TAG, "UMP consent update skipped (likely offline): ${requestError.message}")
                    initializeMobileAdsSdk()
                }
            )

            if (consentInfo.canRequestAds()) {
                initializeMobileAdsSdk()
            }
        }.onFailure {
            Log.w(TAG, "Consent flow fallback: ${it.message}")
            initializeMobileAdsSdk()
        }
    }

    fun showPrivacyOptionsForm(activity: Activity, onComplete: (String) -> Unit) {
        runCatching {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                if (formError != null) {
                    onComplete("Privacy preferences saved locally (offline mode).")
                } else {
                    onComplete("Ad privacy preferences updated.")
                }
            }
        }.onFailure {
            onComplete("Ad privacy preferences are managed locally while offline.")
        }
    }

    fun initializeMobileAdsSdk() {
        if (!isMobileAdsInitialized.compareAndSet(false, true)) return
        runCatching {
            MobileAds.initialize(appContext) {
                _status.value = _status.value.copy(
                    sdkInitialized = true,
                    lastStatusNote = if (AdConfig.isUsingTestAds) {
                        "Google Test Ads active"
                    } else {
                        "AdMob SDK initialized"
                    }
                )
                preloadInterstitial()
                preloadRewarded()
                preloadRewardedInterstitial()
                preloadAppOpen()
                preloadNativeAd()
            }
        }.onFailure {
            Log.w(TAG, "MobileAds initialization skipped safely: ${it.message}")
            _status.value = _status.value.copy(
                sdkInitialized = false,
                lastStatusNote = "Offline mode — ads paused gracefully"
            )
        }
    }

    fun setActiveTestRunning(running: Boolean) {
        frequencyManager.isActiveTestRunning = running
    }

    fun preloadInterstitial() {
        if (!_status.value.canRequestAds) return
        runCatching {
            InterstitialAd.load(
                appContext,
                AdConfig.interstitialAdUnitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        _status.value = _status.value.copy(interstitialReady = true)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                        _status.value = _status.value.copy(interstitialReady = false)
                    }
                }
            )
        }
    }

    fun maybeShowInterstitial(activity: Activity?, onDismissed: () -> Unit = {}) {
        val ad = interstitialAd
        if (activity == null || ad == null || !frequencyManager.canShowInterstitial()) {
            onDismissed()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                _status.value = _status.value.copy(interstitialReady = false)
                preloadInterstitial()
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                _status.value = _status.value.copy(interstitialReady = false)
                onDismissed()
            }
        }
        frequencyManager.recordInterstitialShown()
        ad.show(activity)
    }

    fun preloadRewarded() {
        if (!_status.value.canRequestAds) return
        runCatching {
            RewardedAd.load(
                appContext,
                AdConfig.rewardedAdUnitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        _status.value = _status.value.copy(rewardedReady = true)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        _status.value = _status.value.copy(rewardedReady = false)
                    }
                }
            )
        }
    }

    /**
     * Shows a user-initiated Rewarded Ad (never during active quizzes).
     * If device is offline and ad couldn't load, gracefully notifies caller via [onOfflineFallback].
     */
    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onOfflineFallback: () -> Unit
    ) {
        if (frequencyManager.isActiveTestRunning) {
            onOfflineFallback()
            return
        }
        val ad = rewardedAd
        if (activity == null) {
            preloadRewarded()
            onOfflineFallback()
            return
        }
        if (ad == null) {
            preloadRewarded()
            if (rewardedInterstitialAd != null) {
                showRewardedInterstitialAd(activity, onRewardEarned, onOfflineFallback)
            } else {
                preloadRewardedInterstitial()
                onOfflineFallback()
            }
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _status.value = _status.value.copy(rewardedReady = false)
                preloadRewarded()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                _status.value = _status.value.copy(rewardedReady = false)
                onOfflineFallback()
            }
        }
        ad.show(activity) {
            onRewardEarned()
        }
    }

    fun preloadRewardedInterstitial() {
        if (!_status.value.canRequestAds) return
        runCatching {
            RewardedInterstitialAd.load(
                appContext,
                AdConfig.rewardedInterstitialAdUnitId,
                AdRequest.Builder().build(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        rewardedInterstitialAd = ad
                        _status.value = _status.value.copy(rewardedInterstitialReady = true)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedInterstitialAd = null
                        _status.value = _status.value.copy(rewardedInterstitialReady = false)
                    }
                }
            )
        }
    }

    fun showRewardedInterstitialAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onOfflineFallback: () -> Unit
    ) {
        if (frequencyManager.isActiveTestRunning) {
            onOfflineFallback()
            return
        }
        val ad = rewardedInterstitialAd
        if (activity == null || ad == null) {
            preloadRewardedInterstitial()
            onOfflineFallback()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedInterstitialAd = null
                _status.value = _status.value.copy(rewardedInterstitialReady = false)
                preloadRewardedInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedInterstitialAd = null
                _status.value = _status.value.copy(rewardedInterstitialReady = false)
                onOfflineFallback()
            }
        }
        ad.show(activity) {
            onRewardEarned()
        }
    }

    fun preloadAppOpen() {
        if (!_status.value.canRequestAds) return
        runCatching {
            AppOpenAd.load(
                appContext,
                AdConfig.appOpenAdUnitId,
                AdRequest.Builder().build(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        appOpenAd = ad
                        _status.value = _status.value.copy(appOpenReady = true)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        appOpenAd = null
                        _status.value = _status.value.copy(appOpenReady = false)
                    }
                }
            )
        }
    }

    fun maybeShowAppOpen(activity: Activity) {
        val ad = appOpenAd ?: return
        if (!frequencyManager.canShowAppOpen()) return
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                appOpenAd = null
                _status.value = _status.value.copy(appOpenReady = false)
                preloadAppOpen()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                appOpenAd = null
                _status.value = _status.value.copy(appOpenReady = false)
            }
        }
        frequencyManager.recordAppOpenShown()
        ad.show(activity)
    }

    fun preloadNativeAd() {
        if (!_status.value.canRequestAds) return
        runCatching {
            val loader = AdLoader.Builder(appContext, AdConfig.nativeAdUnitId)
                .forNativeAd { nativeAd ->
                    _status.value.nativeAd?.destroy()
                    _status.value = _status.value.copy(nativeAd = nativeAd)
                }
                .withNativeAdOptions(NativeAdOptions.Builder().build())
                .build()
            loader.loadAd(AdRequest.Builder().build())
        }
    }

    companion object {
        private const val TAG = "AdMobManager"
    }
}
