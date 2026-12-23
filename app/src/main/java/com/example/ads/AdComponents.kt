package com.example.ads

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

/**
 * Convenience overload that observes [AdMobManager.status] and only inflates the banner
 * once UMP consent permits ads AND the MobileAds SDK has finished initializing.
 */
@Composable
fun AdaptiveBannerAdSlot(
    adMobManager: AdMobManager?,
    adLabel: String = "Ad",
    docked: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (adMobManager == null) return
    val status by adMobManager.status.collectAsStateWithLifecycle()
    AdaptiveBannerAdSlot(
        canShowAds = status.canRequestAds && status.sdkInitialized,
        adLabel = adLabel,
        docked = docked,
        bannerAdManager = adMobManager.bannerAdManager,
        modifier = modifier
    )
}

/**
 * Anchored Adaptive Banner Ad placed cleanly outside active tests with distinct visual framing
 * to prevent accidental clicks and satisfy AdMob policy. Collapses silently if offline / failed
 * or before UMP consent + MobileAds SDK initialization completes.
 */
@Composable
fun AdaptiveBannerAdSlot(
    canShowAds: Boolean,
    adLabel: String,
    docked: Boolean = false,
    bannerAdManager: BannerAdManager? = null,
    modifier: Modifier = Modifier
) {
    if (!canShowAds) return

    val context = LocalContext.current
    var isLoaded by remember { mutableStateOf(false) }
    var hasFailed by remember { mutableStateOf(false) }

    if (hasFailed) return

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val availableWidthDp = if (docked) {
            maxWidth.value.toInt().coerceAtLeast(320)
        } else {
            (maxWidth.value - 48f).toInt().coerceAtLeast(320)
        }

        val adView = remember(context, availableWidthDp, bannerAdManager) {
            if (bannerAdManager != null) {
                bannerAdManager.createAdaptiveBanner(
                    context = context,
                    widthDp = availableWidthDp,
                    onLoaded = {
                        isLoaded = true
                        hasFailed = false
                    },
                    onFailed = {
                        isLoaded = false
                        hasFailed = true
                    }
                )
            } else {
                runCatching {
                    AdView(context).apply {
                        adUnitId = AdConfig.bannerAdUnitId
                        setAdSize(
                            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                                context,
                                availableWidthDp
                            )
                        )
                        adListener = object : AdListener() {
                            override fun onAdLoaded() {
                                isLoaded = true
                                hasFailed = false
                            }

                            override fun onAdFailedToLoad(error: LoadAdError) {
                                isLoaded = false
                                hasFailed = true
                            }
                        }
                        loadAd(AdRequest.Builder().build())
                    }
                }.getOrNull()
            }
        }

        DisposableEffect(adView, bannerAdManager) {
            onDispose {
                if (bannerAdManager != null) {
                    bannerAdManager.destroyBanner(adView)
                } else {
                    runCatching { adView?.destroy() }
                }
            }
        }

        if (adView == null) return@BoxWithConstraints

        if (docked) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("adaptive_banner_ad_slot"),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isLoaded) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = if (isLoaded) 4.dp else 0.dp)
                    )
                    if (isLoaded) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("adaptive_banner_ad_slot"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isLoaded) {
                        Text(
                            text = adLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.Start)
                                .padding(start = 4.dp, bottom = 4.dp)
                        )
                    }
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
    }
}

/**
 * Policy-compliant Native Advanced Ad Card where all ad assets (badge, advertiser, headline,
 * body, and CTA button) are bound inside a single Google Mobile Ads [NativeAdView] so
 * impressions, AdChoices, and clicks are tracked accurately and safely.
 * Hidden completely when offline or no NativeAd is loaded.
 */
@Composable
fun NativeAdCardSlot(
    nativeAd: NativeAd?,
    adLabel: String,
    modifier: Modifier = Modifier
) {
    if (nativeAd == null) return

    val badgeContainerColor = MaterialTheme.colorScheme.tertiaryContainer.toArgb()
    val badgeTextColor = MaterialTheme.colorScheme.onTertiaryContainer.toArgb()
    val primaryTextColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val ctaContainerColor = MaterialTheme.colorScheme.primary.toArgb()
    val ctaTextColor = MaterialTheme.colorScheme.onPrimary.toArgb()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("native_ad_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        AndroidView(
            factory = { ctx ->
                val density = ctx.resources.displayMetrics.density
                fun dpToPx(dp: Int): Int = (dp * density).toInt()

                NativeAdView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )

                    val container = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dpToPx(14), dpToPx(14), dpToPx(14), dpToPx(14))
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                    }

                    val headerRow = LinearLayout(ctx).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                    }

                    val badgeView = TextView(ctx).apply {
                        text = adLabel
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(badgeTextColor)
                        setPadding(dpToPx(8), dpToPx(2), dpToPx(8), dpToPx(2))
                        background = GradientDrawable().apply {
                            setColor(badgeContainerColor)
                            cornerRadius = dpToPx(6).toFloat()
                        }
                    }
                    headerRow.addView(badgeView)

                    val advertiserTextView = TextView(ctx).apply {
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                        setTextColor(secondaryTextColor)
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                        setPadding(dpToPx(8), 0, 0, 0)
                    }
                    headerRow.addView(advertiserTextView)
                    container.addView(headerRow)

                    val headlineTextView = TextView(ctx).apply {
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(primaryTextColor)
                        maxLines = 2
                        ellipsize = TextUtils.TruncateAt.END
                        setPadding(0, dpToPx(8), 0, 0)
                    }
                    container.addView(headlineTextView)

                    val bodyTextView = TextView(ctx).apply {
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        setTextColor(secondaryTextColor)
                        maxLines = 2
                        ellipsize = TextUtils.TruncateAt.END
                        setPadding(0, dpToPx(4), 0, 0)
                    }
                    container.addView(bodyTextView)

                    val ctaButton = Button(ctx).apply {
                        isAllCaps = false
                        setTextColor(ctaTextColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        background = GradientDrawable().apply {
                            setColor(ctaContainerColor)
                            cornerRadius = dpToPx(10).toFloat()
                        }
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply {
                            topMargin = dpToPx(10)
                        }
                    }
                    container.addView(ctaButton)

                    addView(container)
                    this.advertiserView = advertiserTextView
                    this.headlineView = headlineTextView
                    this.bodyView = bodyTextView
                    this.callToActionView = ctaButton
                }
            },
            update = { nativeAdView ->
                runCatching {
                    (nativeAdView.advertiserView as? TextView)?.apply {
                        val adv = nativeAd.advertiser
                        text = adv.orEmpty()
                        visibility = if (adv.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
                    }
                    (nativeAdView.headlineView as? TextView)?.apply {
                        val hl = nativeAd.headline
                        text = hl.orEmpty()
                        visibility = if (hl.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
                    }
                    (nativeAdView.bodyView as? TextView)?.apply {
                        val b = nativeAd.body
                        text = b.orEmpty()
                        visibility = if (b.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
                    }
                    (nativeAdView.callToActionView as? Button)?.apply {
                        val cta = nativeAd.callToAction
                        text = cta.orEmpty()
                        visibility = if (cta.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
                    }
                    nativeAdView.setNativeAd(nativeAd)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
