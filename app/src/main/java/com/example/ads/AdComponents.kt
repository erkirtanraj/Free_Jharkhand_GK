package com.example.ads

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.widgets.AppDesignTokens
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import kotlinx.coroutines.delay

/**
 * Provides the app-scoped [AdMobManager] to Compose ad slots without prop-drilling through every screen.
 */
val LocalAdMobManager = staticCompositionLocalOf<AdMobManager?> { null }

/**
 * Anchored Adaptive Banner Ad managed by [AdMobManager].
 *
 * AdMob policy safeguards:
 * - Delegates banner creation, sizing, unit ID selection, and policy gating to [AdMobManager].
 * - Collapses completely (renders nothing) during active tests, before the banner finishes loading,
 *   or when offline/failed—preventing empty frames or accidental taps.
 * - Distinct bordered surface with explicit "Ad" label separating sponsored media from learning controls.
 * - Properly pauses, resumes, and destroys the underlying [com.google.android.gms.ads.AdView] with lifecycle.
 */
@Composable
fun AdaptiveBannerAdSlot(
    canShowAds: Boolean = true,
    adLabel: String = "Ad",
    modifier: Modifier = Modifier,
    adMobManager: AdMobManager? = LocalAdMobManager.current
) {
    val managerStatus = adMobManager?.status?.collectAsStateWithLifecycle()?.value
    val isAllowedByPolicy = canShowAds &&
        (adMobManager?.canShowBanner() ?: true) &&
        (managerStatus?.canRequestAds != false)

    if (!isAllowedByPolicy) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLoaded by remember { mutableStateOf(false) }

    val adView = remember(context, adMobManager) {
        val displayMetrics = context.resources.displayMetrics
        val adWidthDp = (displayMetrics.widthPixels / displayMetrics.density)
            .toInt()
            .coerceAtLeast(320)
        val manager = adMobManager ?: AdMobManager(context.applicationContext)
        manager.createAndLoadBannerAdView(
            context = context,
            adWidthDp = adWidthDp,
            onAdLoaded = { isLoaded = true },
            onAdFailed = { isLoaded = false }
        )
    }

    LaunchedEffect(adView, lifecycleOwner, adMobManager) {
        if (adView == null) return@LaunchedEffect
        val manager = adMobManager ?: AdMobManager(context.applicationContext)
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(AdConfig.AD_RELOAD_INTERVAL_MS)
                manager.reloadBannerAdView(adView)
            }
        }
    }

    DisposableEffect(adView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { adView?.resume() }
                Lifecycle.Event.ON_PAUSE -> runCatching { adView?.pause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { adView?.destroy() }
        }
    }

    // Do not show an empty container while offline or before an ad actually loads
    if (adView == null || !isLoaded) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("adaptive_banner_ad_slot"),
        shape = AppDesignTokens.BlockShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(AppDesignTokens.BlockBorderWidth, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = adLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(start = 4.dp, bottom = 4.dp)
            )
            AndroidView(
                factory = {
                    FrameLayout(it).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                        (adView.parent as? ViewGroup)?.removeView(adView)
                        addView(adView)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Policy-compliant Native Ad Card clearly separated from educational cards with an explicit
 * "Ad" badge, distinct bordered surface, and generous spacing to avoid accidental taps.
 * Hidden completely when offline, during active tests, or when no NativeAd is loaded.
 */
@Composable
fun NativeAdCardSlot(
    nativeAd: NativeAd?,
    adLabel: String,
    modifier: Modifier = Modifier,
    adMobManager: AdMobManager? = LocalAdMobManager.current
) {
    val managerStatus = adMobManager?.status?.collectAsStateWithLifecycle()?.value
    if (nativeAd == null || managerStatus?.isActiveTestRunning == true) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("native_ad_card"),
        shape = AppDesignTokens.BlockShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(AppDesignTokens.BlockBorderWidth, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = adLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
                nativeAd.advertiser?.let { advertiser ->
                    Text(
                        text = advertiser,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            nativeAd.headline?.let { headline ->
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            nativeAd.body?.let { body ->
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bind NativeAdView via AndroidView so clicks/impressions are properly tracked by Google Mobile Ads SDK
            val ctaLabel = nativeAd.callToAction
            if (!ctaLabel.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                AndroidView(
                    factory = { ctx ->
                        NativeAdView(ctx).apply {
                            val btn = android.widget.Button(ctx).apply {
                                text = ctaLabel
                                isAllCaps = false
                            }
                            addView(btn)
                            callToActionView = btn
                            setNativeAd(nativeAd)
                        }
                    },
                    update = { adView ->
                        (adView.callToActionView as? android.widget.Button)?.text = ctaLabel
                        adView.setNativeAd(nativeAd)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
