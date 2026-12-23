# Production Singleton `InterstitialAdManager`

## Overview
`com.example.ads.InterstitialAdManager` is an app-level singleton managing Google AdMob Interstitial ads (`play-services-ads:23.6.0`) for **Free Jharkhand GK** (`com.freejharkhand.gk`).

### Key Guarantees
- **Single-slot in-memory cache:** Holds at most one `InterstitialAdHandle`, its `adLoadedTimestamp`, one `isLoading` lock, one `clickCount`, `lastAdDismissedTime`, `lastLoadFailureTime`, and `firstSessionTimestamp`.
- **Zero memory leaks:** Stores no `Activity`, `Context`, `View`, or screen references. Active `Activity` and `applicationContext` are passed only at load/show time.
- **No launch preloading:** Neither `JharkhandGkApplication.onCreate()` nor `AdMobManager.initializeMobileAdsSdk()` preloads an interstitial ad.
- **N-1 Smart Lookahead Prefetch:** With the default `CLICK_THRESHOLD = 4`, clicks 1 and 2 perform no ad load, click 3 triggers `loadAd()`, and click 4 attempts display if all dual gates pass.
- **Non-blocking navigation (Path A / Path B):**
  - *Path A (ad ready & gates pass):* Resets `clickCount`, removes cache reference, pauses optional audio/timer callbacks, shows the ad, resumes callbacks on dismiss or show failure, and runs `onNavigate()` **exactly once**.
  - *Path B (ad missing/expired/gated):* Calls `onNavigate()` immediately with no spinner or delay, and triggers prefetch only if eligible.
- **No post-dismiss immediate preload:** After dismissal, `lastAdDismissedTime` updates and the manager waits for the next eligible N-1 navigation click.

## Files
- `app/src/main/java/com/example/ads/InterstitialConfig.kt` — `InterstitialConfig` (validated parameters + defaults), `InterstitialRemoteConfigProvider`, `LocalInterstitialRemoteConfigAdapter`, `InterstitialLogger`.
- `app/src/main/java/com/example/ads/InterstitialAdContracts.kt` — `AdMediaLifecycleCallbacks`, `InterstitialFullScreenCallbacks`, `InterstitialAdHandle`, `InterstitialAdProvider`, `GoogleMobileAdsInterstitialProvider`.
- `app/src/main/java/com/example/ads/InterstitialAdManager.kt` — App-level singleton (`InterstitialAdManager.getInstance()`).
- `app/src/main/java/com/example/ads/AdMobManager.kt` — Shares fullscreen lock, UMP consent gate, app-active gate, and screen-eligibility gate with the singleton.
- `app/src/main/java/com/example/JharkhandGkApplication.kt` — Persists `first_session_timestamp_ms` and initializes the singleton without preloading.
- `app/src/main/java/com/example/MainActivity.kt` — Routes bottom nav, screen-to-screen navigation, top-bar back buttons, quiz completion, and system back gestures through `handleInterstitialNavigationClick(...)`.

## Configuration Parameters
> Note: `interstitial_click_threshold` is an application-level frequency-control setting, not an official Google-mandated minimum.

| Key | Default | Validation Rule |
| --- | --- | --- |
| `interstitial_click_threshold` | `4` | Must be `>= 3` (else falls back to `4`) |
| `interstitial_cooldown_ms` | `60000` | Must be `> 0` |
| `interstitial_ad_expiry_ms` | `3600000` | Must be `> 0` |
| `interstitial_retry_backoff_ms` | `20000` | Must be `> 0` |
| `interstitial_new_user_grace_period_ms` | `120000` | Must be `>= 0` |
| `interstitial_enable_new_user_grace` | `true` | Boolean |
| `interstitial_enabled` | `true` | Boolean |

### Remote Config Adapter (Drop-in for Firebase Remote Config)
Firebase Remote Config is not currently enabled in `app/build.gradle.kts` (all Firebase dependencies are commented out to keep APK size minimal). When ready to connect Firebase Remote Config, implement `InterstitialRemoteConfigProvider` and pass it into `InterstitialAdManager.getInstance().initialize(configProvider = ...)`. Call `refreshConfigFromProvider()` after fetch/activate completes—never before every click.

## Test vs. Production AdMob IDs
Centralized in `app/src/main/java/com/example/ads/AdConfig.kt`:
- **Debug (`BuildConfig.DEBUG == true`):** `ca-app-pub-3940256099942544/1033173712` (Google Test Interstitial)
- **Release (`BuildConfig.DEBUG == false`):** `ca-app-pub-1497999769346566/3309033383` (Production Interstitial)

## Diagnostics
Filter Logcat with tag `InterstitialAdManager` (debug logging enabled only in `BuildConfig.DEBUG` by default; no personal data is logged).
