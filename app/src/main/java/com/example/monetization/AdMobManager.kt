package com.example.monetization

import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.auth.findActivity
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val AD_TAG = "AdMobManager"

class RewardedAdManager(private val appContext: Context) {

    private var rewardedAd: RewardedAd? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun preload() {
        if (rewardedAd != null || _isLoading.value) return
        _isLoading.value = true
        _statusMessage.value = null
        val request = AdRequest.Builder().build()
        RewardedAd.load(
            appContext,
            MonetizationConfig.REWARDED_AD_UNIT_ID,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    Log.d(AD_TAG, "Rewarded ad loaded.")
                    rewardedAd = ad
                    _isLoading.value = false
                    _isReady.value = true
                    _statusMessage.value = null
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(AD_TAG, "Rewarded ad failed to load: ${error.message}")
                    rewardedAd = null
                    _isLoading.value = false
                    _isReady.value = false
                    _statusMessage.value = "Reklam şu an yüklenemedi. İnternet bağlantını kontrol edip tekrar dene."
                }
            },
        )
    }

    fun show(
        context: Context,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit,
    ) {
        val activity = context.findActivity() ?: run {
            onUnavailable("Reklam ekranı başlatılamadı.")
            return
        }
        val ad = rewardedAd ?: run {
            preload()
            onUnavailable("Reklam hazırlanıyor, birkaç saniye sonra tekrar dene.")
            return
        }
        rewardedAd = null
        _isReady.value = false
        var earned = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preload()
                if (earned) {
                    onRewardEarned()
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(AD_TAG, "Rewarded ad failed to show: ${adError.message}")
                preload()
                onUnavailable("Reklam gösterilemedi. Lütfen tekrar dene.")
            }
        }

        ad.show(activity) { rewardItem ->
            Log.d(AD_TAG, "Reward earned: ${rewardItem.amount} ${rewardItem.type}")
            earned = true
        }
    }

    fun clear() {
        rewardedAd = null
        _isReady.value = false
    }
}

@Composable
fun AtlasBannerAd(
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        factory = { ctx ->
            AdView(ctx).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = MonetizationConfig.BANNER_AD_UNIT_ID
                loadAd(AdRequest.Builder().build())
            }
        },
    )
}
