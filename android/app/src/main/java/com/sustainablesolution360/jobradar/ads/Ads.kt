package com.sustainablesolution360.jobradar.ads

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.sustainablesolution360.jobradar.BuildConfig
import com.sustainablesolution360.jobradar.ui.currentUser
import com.sustainablesolution360.jobradar.ui.theme.JR
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Google AdMob for JobRadar PK. Ads are shown only when the backend says so for this user
 * (admin switch on and the user hasn't paid) — see [adsAllowed]. Debug builds use Google's test ads.
 */
object Ads {
    private const val TAG = "JobRadarAds"

    // Google's official test units, used in debug builds so we never click our own live ads
    private const val TEST_BANNER = "ca-app-pub-3940256099942544/9214589741"
    private const val TEST_NATIVE = "ca-app-pub-3940256099942544/2247696110"
    private const val TEST_REWARDED = "ca-app-pub-3940256099942544/5224354917"

    val bannerUnit get() = if (BuildConfig.DEBUG) TEST_BANNER else BuildConfig.ADMOB_BANNER_ID
    val nativeUnit get() = if (BuildConfig.DEBUG) TEST_NATIVE else BuildConfig.ADMOB_NATIVE_ID
    val rewardedUnit get() = if (BuildConfig.DEBUG) TEST_REWARDED else BuildConfig.ADMOB_REWARDED_ID

    private val started = AtomicBoolean(false)
    private val _ready = MutableStateFlow(false)
    /** True once consent is settled and the Mobile Ads SDK is initialised. */
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    /** Ask for consent where the law requires it (EU/UK), then start the SDK. Safe to call on every launch. */
    fun start(activity: Activity) {
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        consent.requestConsentInfoUpdate(activity, ConsentRequestParameters.Builder().build(), {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { err ->
                if (err != null) Log.w(TAG, "Consent form: ${err.message}")
                if (consent.canRequestAds()) initSdk(activity)
            }
        }, { err -> Log.w(TAG, "Consent info: ${err.message}") })
        // Consent already given in an earlier session: start right away
        if (consent.canRequestAds()) initSdk(activity)
    }

    private fun initSdk(context: Context) {
        if (!started.compareAndSet(false, true)) return
        MobileAds.initialize(context.applicationContext) {
            _ready.value = true
            preloadRewarded(context.applicationContext)
        }
    }

    // ── Rewarded ─────────────────────────────────────────────────────────────
    private var rewarded: RewardedAd? = null
    private var rewardedLoading = false

    fun preloadRewarded(context: Context) {
        if (!_ready.value || rewarded != null || rewardedLoading) return
        rewardedLoading = true
        RewardedAd.load(context, rewardedUnit, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) { rewarded = ad; rewardedLoading = false }
            override fun onAdFailedToLoad(error: LoadAdError) { rewarded = null; rewardedLoading = false; Log.w(TAG, "Rewarded: ${error.message}") }
        })
    }

    /** Shows a rewarded ad. [onEarned] runs only if the user watched it to the end. Returns false if no ad is ready. */
    fun showRewarded(activity: Activity, onEarned: () -> Unit, onClosed: () -> Unit = {}): Boolean {
        val ad = rewarded ?: run { preloadRewarded(activity); return false }
        rewarded = null
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadRewarded(activity)
                if (earned) onEarned()
                onClosed()
            }
            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                preloadRewarded(activity); onClosed()
            }
        }
        ad.show(activity) { earned = true }
        return true
    }
}

/** True when this user should see ads right now (backend decides: admin switch + not a paying user). */
@Composable
fun adsAllowed(): Boolean {
    val ready by Ads.ready.collectAsState()
    return ready && currentUser()?.access?.showAds == true
}

/** Adaptive banner that fills the width. Renders nothing when ads are off for this user. */
@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    if (!adsAllowed()) return
    val width = LocalConfiguration.current.screenWidthDp
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            AdView(ctx).apply {
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, width))
                adUnitId = Ads.bannerUnit
                loadAd(AdRequest.Builder().build())
            }
        },
        onRelease = { it.destroy() },
    )
}

/** A native ad styled like a job card, with a clear "Ad" label. Renders nothing until an ad loads. */
@Composable
fun NativeAdCard(modifier: Modifier = Modifier) {
    if (!adsAllowed()) return
    val context = LocalContext.current
    var ad by remember { mutableStateOf<NativeAd?>(null) }
    LaunchedEffect(Unit) {
        AdLoader.Builder(context, Ads.nativeUnit)
            .forNativeAd { loaded -> ad?.destroy(); ad = loaded }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) { Log.w("JobRadarAds", "Native: ${error.message}") }
            })
            .withNativeAdOptions(NativeAdOptions.Builder().setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT).build())
            .build()
            .loadAd(AdRequest.Builder().build())
    }
    DisposableEffect(Unit) { onDispose { ad?.destroy() } }
    val loaded = ad ?: return

    val ink = MaterialTheme.colorScheme.onSurface.toArgb()
    val soft = JR.signals.inkSoft.toArgb()
    val primary = MaterialTheme.colorScheme.primary.toArgb()
    val onPrimary = MaterialTheme.colorScheme.onPrimary.toArgb()
    val tagBg = MaterialTheme.colorScheme.surfaceVariant.toArgb()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, JR.signals.line),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            factory = { ctx -> buildNativeView(ctx) },
            update = { view -> bindNativeView(view, loaded, ink, soft, primary, onPrimary, tagBg) },
        )
    }
}

private fun Context.dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

private fun buildNativeView(ctx: Context): NativeAdView {
    val root = NativeAdView(ctx)
    val column = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
    val top = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    val icon = ImageView(ctx).apply { layoutParams = LinearLayout.LayoutParams(ctx.dp(40), ctx.dp(40)).apply { marginEnd = ctx.dp(12) }; scaleType = ImageView.ScaleType.CENTER_CROP }
    val texts = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
    val label = TextView(ctx).apply { text = "Ad"; setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f); setTypeface(typeface, Typeface.BOLD); setPadding(ctx.dp(6), ctx.dp(1), ctx.dp(6), ctx.dp(1)) }
    val headline = TextView(ctx).apply { setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f); setTypeface(typeface, Typeface.BOLD); maxLines = 2; ellipsize = TextUtils.TruncateAt.END }
    val advertiser = TextView(ctx).apply { setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f); maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
    val labelRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    labelRow.addView(label)
    advertiser.setPadding(ctx.dp(6), 0, 0, 0)
    labelRow.addView(advertiser)
    texts.addView(headline); texts.addView(labelRow)
    top.addView(icon); top.addView(texts)
    val body = TextView(ctx).apply { setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f); maxLines = 2; ellipsize = TextUtils.TruncateAt.END; setPadding(0, ctx.dp(8), 0, ctx.dp(8)) }
    val cta = Button(ctx).apply { isAllCaps = false; setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f); minHeight = ctx.dp(40); minimumHeight = ctx.dp(40) }
    column.addView(top); column.addView(body); column.addView(cta, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    root.addView(column)
    root.iconView = icon; root.headlineView = headline; root.advertiserView = advertiser; root.bodyView = body; root.callToActionView = cta
    root.tag = label
    return root
}

private fun bindNativeView(view: NativeAdView, ad: NativeAd, ink: Int, soft: Int, primary: Int, onPrimary: Int, tagBg: Int) {
    val ctx = view.context
    (view.headlineView as TextView).apply { text = ad.headline; setTextColor(ink) }
    (view.advertiserView as TextView).apply { text = ad.advertiser ?: ad.store.orEmpty(); setTextColor(soft) }
    (view.bodyView as TextView).apply { text = ad.body.orEmpty(); setTextColor(ink); visibility = if (ad.body.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE }
    (view.iconView as ImageView).apply {
        val d = ad.icon?.drawable
        setImageDrawable(d); visibility = if (d == null) android.view.View.GONE else android.view.View.VISIBLE
    }
    (view.callToActionView as Button).apply {
        text = ad.callToAction ?: "Learn more"; setTextColor(onPrimary)
        background = GradientDrawable().apply { cornerRadius = ctx.dp(20).toFloat(); setColor(primary) }
        visibility = if (ad.callToAction.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
    }
    (view.tag as? TextView)?.apply {
        setTextColor(ink)
        background = GradientDrawable().apply { cornerRadius = ctx.dp(4).toFloat(); setColor(tagBg) }
    }
    view.setNativeAd(ad)
}
