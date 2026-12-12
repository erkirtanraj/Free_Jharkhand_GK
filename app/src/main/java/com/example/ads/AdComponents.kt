package com.example.ads

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.widgets.AppDesignTokens
import com.google.android.gms.ads.nativead.AdChoicesView
import com.google.android.gms.ads.nativead.MediaView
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
 * Key mobile reliability guarantees:
 * - Uses [BoxWithConstraints] to measure the exact slot width in dp so the requested AdSize
 *   never exceeds the container width (preventing GMA "Not enough space to show ad" drops).
 * - Attaches the [com.google.android.gms.ads.AdView] to the Android View hierarchy immediately
 *   so GMA WebView creatives render reliably while keeping zero visible chrome before load.
 * - Reloads every 30 seconds while resumed, with fast retry if an initial request fails.
 * - Properly pauses, resumes, and destroys the underlying [com.google.android.gms.ads.AdView].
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
        adMobManager != null &&
        managerStatus?.canRequestAds == true &&
        managerStatus.sdkInitialized &&
        adMobManager.canShowBanner()

    if (!isAllowedByPolicy) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLoaded by remember { mutableStateOf(false) }
    var failedCount by remember { mutableStateOf(0) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
    ) {
        // Reserve 16dp for Surface border/inner horizontal padding so AdView NEVER overflows container
        val availableWidthDp = (maxWidth.value.toInt() - 16).coerceAtLeast(280)

        val adView = remember(context, adMobManager, availableWidthDp) {
            adMobManager.createAndLoadBannerAdView(
                context = context,
                adWidthDp = availableWidthDp,
                onAdLoaded = {
                    isLoaded = true
                    failedCount = 0
                },
                onAdFailed = {
                    failedCount += 1
                }
            )
        }

        // Fast retry (8s) on load failure while consent & policy allow banners
        LaunchedEffect(adView, failedCount) {
            if (adView == null || isLoaded || failedCount == 0) return@LaunchedEffect
            delay(8_000L)
            if (!isLoaded) {
                adMobManager.reloadBannerAdView(adView)
            }
        }

        // Periodic 30-second refresh loop while foregrounded & resumed
        LaunchedEffect(adView, lifecycleOwner, adMobManager) {
            if (adView == null) return@LaunchedEffect
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(AdConfig.AD_RELOAD_INTERVAL_MS)
                    adMobManager.reloadBannerAdView(adView)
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

        if (adView == null) return@BoxWithConstraints

        // Keep AdView attached to Window at all times; show styled frame once loaded
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (isLoaded) 8.dp else 0.dp)
                .testTag("adaptive_banner_ad_slot"),
            shape = AppDesignTokens.BlockShape,
            color = if (isLoaded) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0f)
            },
            border = if (isLoaded) {
                BorderStroke(AppDesignTokens.BlockBorderWidth, MaterialTheme.colorScheme.outlineVariant)
            } else {
                null
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        vertical = if (isLoaded) 6.dp else 0.dp,
                        horizontal = if (isLoaded) 8.dp else 0.dp
                    ),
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
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            )
                            (adView.parent as? ViewGroup)?.removeView(adView)
                            addView(
                                adView,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.WRAP_CONTENT,
                                    FrameLayout.LayoutParams.WRAP_CONTENT,
                                    Gravity.CENTER_HORIZONTAL
                                )
                            )
                        }
                    },
                    update = { container ->
                        if (adView.parent !== container) {
                            (adView.parent as? ViewGroup)?.removeView(adView)
                            container.removeAllViews()
                            container.addView(
                                adView,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.WRAP_CONTENT,
                                    FrameLayout.LayoutParams.WRAP_CONTENT,
                                    Gravity.CENTER_HORIZONTAL
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                )
            }
        }
    }
}

/**
 * Policy-compliant Native Advanced Ad Card rendered completely inside [NativeAdView] so
 * headline, body, icon, advertiser, and call-to-action assets are properly registered with
 * Google Mobile Ads SDK for rendering, click handling, and impression tracking.
 */
@Composable
fun NativeAdCardSlot(
    nativeAd: NativeAd?,
    adLabel: String,
    modifier: Modifier = Modifier,
    adMobManager: AdMobManager? = LocalAdMobManager.current
) {
    val managerStatus = adMobManager?.status?.collectAsStateWithLifecycle()?.value
    if (nativeAd == null || managerStatus?.canRequestAds != true || managerStatus.isActiveTestRunning) return

    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary.toArgb()
    val badgeBgColor = MaterialTheme.colorScheme.tertiaryContainer.toArgb()
    val badgeTextColor = MaterialTheme.colorScheme.onTertiaryContainer.toArgb()
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("native_ad_card"),
        shape = AppDesignTokens.BlockShape,
        color = surfaceColor,
        border = BorderStroke(AppDesignTokens.BlockBorderWidth, borderColor)
    ) {
        AndroidView(
            factory = { ctx ->
                val density = ctx.resources.displayMetrics.density
                fun dp(v: Int): Int = (v * density).toInt()

                NativeAdView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )

                    val rootColumn = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(14), dp(14), dp(14), dp(14))
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.WRAP_CONTENT
                        )
                    }

                    // Top row: Ad badge + Advertiser + AdChoicesView
                    val topRow = LinearLayout(ctx).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                    }
                    val adBadge = TextView(ctx).apply {
                        text = adLabel
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                        setTypeface(typeface, Typeface.BOLD)
                        setTextColor(badgeTextColor)
                        setPadding(dp(8), dp(2), dp(8), dp(2))
                        background = GradientDrawable().apply {
                            setColor(badgeBgColor)
                            cornerRadius = dp(6).toFloat()
                        }
                    }
                    val advertiserTv = TextView(ctx).apply {
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                        setTextColor(onSurfaceVariantColor)
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                        setPadding(dp(8), 0, dp(8), 0)
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                        )
                    }
                    val adChoices = AdChoicesView(ctx).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                    }
                    topRow.addView(adBadge)
                    topRow.addView(advertiserTv)
                    topRow.addView(adChoices)
                    rootColumn.addView(topRow)

                    // Middle row: Icon + Headline & Body
                    val contentRow = LinearLayout(ctx).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(0, dp(10), 0, dp(8))
                    }
                    val iconIv = ImageView(ctx).apply {
                        layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply {
                            marginEnd = dp(12)
                        }
                        scaleType = ImageView.ScaleType.CENTER_CROP
                    }
                    val textColumn = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                        )
                    }
                    val headlineTv = TextView(ctx).apply {
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                        setTypeface(typeface, Typeface.BOLD)
                        setTextColor(onSurfaceColor)
                        maxLines = 2
                        ellipsize = TextUtils.TruncateAt.END
                    }
                    val bodyTv = TextView(ctx).apply {
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        setTextColor(onSurfaceVariantColor)
                        maxLines = 2
                        ellipsize = TextUtils.TruncateAt.END
                        setPadding(0, dp(3), 0, 0)
                    }
                    textColumn.addView(headlineTv)
                    textColumn.addView(bodyTv)
                    contentRow.addView(iconIv)
                    contentRow.addView(textColumn)
                    rootColumn.addView(contentRow)

                    // Native MediaView (renders image/video creatives cleanly when provided)
                    val nativeMediaView = MediaView(ctx).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            dp(160)
                        ).apply {
                            topMargin = dp(4)
                            bottomMargin = dp(8)
                        }
                        visibility = android.view.View.GONE
                    }
                    rootColumn.addView(nativeMediaView)

                    // Call-to-action button
                    val ctaBtn = Button(ctx).apply {
                        isAllCaps = false
                        setTextColor(onPrimaryColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                        setTypeface(typeface, Typeface.BOLD)
                        minHeight = dp(48)
                        background = GradientDrawable().apply {
                            setColor(primaryColor)
                            cornerRadius = dp(12).toFloat()
                        }
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply {
                            topMargin = dp(4)
                        }
                    }
                    rootColumn.addView(ctaBtn)

                    addView(rootColumn)
                    this.advertiserView = advertiserTv
                    this.adChoicesView = adChoices
                    this.iconView = iconIv
                    this.headlineView = headlineTv
                    this.bodyView = bodyTv
                    this.mediaView = nativeMediaView
                    this.callToActionView = ctaBtn
                }
            },
            update = { adView ->
                val headlineTv = adView.headlineView as? TextView
                val bodyTv = adView.bodyView as? TextView
                val advertiserTv = adView.advertiserView as? TextView
                val iconIv = adView.iconView as? ImageView
                val nativeMediaView = adView.mediaView
                val ctaBtn = adView.callToActionView as? Button

                headlineTv?.text = nativeAd.headline.orEmpty()
                bodyTv?.text = nativeAd.body.orEmpty()
                bodyTv?.visibility = if (nativeAd.body.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE

                advertiserTv?.text = nativeAd.advertiser.orEmpty()
                advertiserTv?.visibility = if (nativeAd.advertiser.isNullOrBlank()) android.view.View.INVISIBLE else android.view.View.VISIBLE

                val iconDrawable = nativeAd.icon?.drawable
                if (iconDrawable != null) {
                    iconIv?.setImageDrawable(iconDrawable)
                    iconIv?.visibility = android.view.View.VISIBLE
                } else {
                    iconIv?.visibility = android.view.View.GONE
                }

                val mediaContent = nativeAd.mediaContent
                if (mediaContent != null && nativeMediaView != null) {
                    nativeMediaView.mediaContent = mediaContent
                    nativeMediaView.visibility = android.view.View.VISIBLE
                } else {
                    nativeMediaView?.visibility = android.view.View.GONE
                }

                val cta = nativeAd.callToAction
                if (!cta.isNullOrBlank()) {
                    ctaBtn?.text = cta
                    ctaBtn?.visibility = android.view.View.VISIBLE
                } else {
                    ctaBtn?.visibility = android.view.View.GONE
                }

                adView.setNativeAd(nativeAd)
            },
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
        )
    }
}
