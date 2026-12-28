package com.chirag.googleads

import android.os.Build
import android.os.Bundle
import com.chirag.googleads.util.Logger
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.NestedScrollView
import com.chirag.googleads.consent.AdConsentUtil
import com.chirag.googleads.util.GenericDialogHelper
import com.chirag.googleads.util.GenericDialogHelper.createAlertDialog
import com.chirag.googleads.util.OnOneOffClickListener
import com.google.android.gms.ads.rewarded.RewardItem

/**
 * Demo Activity for LifecycleAwareAdsManager
 * 
 * This activity demonstrates how to use the lifecycle-aware ads manager
 * and shows the benefits of lifecycle-aware ad management.
 */
class LifecycleAwareAdsDemoActivity : AppCompatActivity() {
    
    private val TAG = "AdsDemoActivity"
    
    private lateinit var statusTextView: TextView
    private lateinit var eventLogTextView: TextView
    private lateinit var logScrollView: NestedScrollView
    private lateinit var adsContainer: ViewGroup
    private lateinit var adsManager: LifecycleAwareAdsManager
    private lateinit var privacySettingsButton: Button
    
    private val eventLog = StringBuilder()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lifecycle_aware_ads_demo)
        initializeViews()
        Logger.i(TAG, "🚀 LifecycleAwareAdsDemoActivity created")
        addEventLog("Activity Created")
        

        initializeAdsManager()
    }
    
    private fun initializeViews() {
        statusTextView = findViewById(R.id.statusTextView)
        eventLogTextView = findViewById(R.id.eventLogTextView)
        logScrollView = findViewById(R.id.logScrollView)
        adsContainer = findViewById(R.id.adsContainer)
        
        // Setup demo buttons
        setupDemoButtons()
        
        updateStatus("Initializing...")
    }
    
    private fun setupDemoButtons() {
        val buttonContainer = findViewById<LinearLayout>(R.id.buttonContainer)
        
        // Privacy Settings Button (Revocation Link requirement)
        privacySettingsButton = Button(this).apply {
            text = "Privacy Settings"
            visibility = View.GONE // Hidden by default
            setOnClickListener {
                AdConsentUtil.showPrivacyOptionsForm(this@LifecycleAwareAdsDemoActivity)
            }
        }
        buttonContainer.addView(privacySettingsButton)

        // Ad Inspector Button (AdMob debugger, opens only on registered test devices)
        val adInspectorButton = Button(this).apply {
            text = "Open Ad Inspector (Debug)"
            setOnClickListener {
                addEventLog("Opening Ad Inspector")
                AdConsentUtil.openGoogleAdsInspect(this@LifecycleAwareAdsDemoActivity)
            }
        }
        buttonContainer.addView(adInspectorButton)

        // Banner Ad Button
        val bannerButton = Button(this).apply {
            text = "Show Banner Ad"
            setOnClickListener { showBannerAd() }
        }
        buttonContainer.addView(bannerButton)

        val collapSingBanner = Button(this).apply {
            text = "Show collapsible Banner Ad"
            setOnClickListener { showBannerAd(true) }
        }
        buttonContainer.addView(collapSingBanner)
        
        // Native Ad Button
        val nativeButton = Button(this).apply {
            text = "Show Native Ad"
            setOnClickListener { showNativeAd() }
        }
        buttonContainer.addView(nativeButton)
        
        // Interstitial Ad Button
        val interstitialButton = Button(this).apply {
            text = "Show Interstitial Ad"
            setOnClickListener { showInterstitialAd() }
        }
        buttonContainer.addView(interstitialButton)
        
        // Rewarded Ad Button
        val rewardedButton = Button(this).apply {
            text = "Show Rewarded Ad"
            setOnClickListener { showRewardedAd() }
        }
        buttonContainer.addView(rewardedButton)

        val customClickButton = Button(this).apply {
            text = "Custom Click Button"
            setOnClickListener(object : OnOneOffClickListener(this@LifecycleAwareAdsDemoActivity) {
                override fun onSingleClick(v: View) {
//                    TODO("Not yet implemented")
                }
            })
        }
        buttonContainer.addView(customClickButton)

        // Generic Dialog Button
        val dialogButton = Button(this).apply {
            text = "Open Generic Dialog"
            setOnClickListener {
                createAlertDialog(
                    title = "testing diaolog",
                    subtitle = "Here is message for the Suggestion apps",
                    message = "Please review our app",
                    positiveRes =R.string.session_lib_ok,
                    positiveClick = {

                    },
                    negativeRes = R.string.session_lib_cancel,
                    negativeClick = {

                    },
                    cancelable = false,
                    showClose = false,
                    onCancel = {

                    },
                    imageRes = R.drawable.chirag_revenue_lib_close
                ).show()
            }
        }
        buttonContainer.addView(dialogButton)

        // Clear Log Button
        val clearButton = Button(this).apply {
            text = "Clear Log"
            setOnClickListener { clearEventLog() }
        }

        buttonContainer.addView(clearButton)


    }
    
    private fun initializeAdsManager() {
        adsManager = LifecycleAwareAdsManager.getInstance()
        
        if (!adsManager.isInitialized()) {
            adsManager.initialize()
            addEventLog("Ads Manager initialized")
        }
        
        updateStatus("Ads Manager Ready")
        addEventLog("Ads Manager ready for use")
    }
    
    // Demo ad methods
    
    private fun showBannerAd(isNeedToUseCollapsible: Boolean = false) {
        addEventLog("Requesting Banner Ad")
        updateStatus("Loading Banner Ad...")
        
        adsManager.showBannerAds(this, adsContainer,isNeedToUseCollapsible)
        addEventLog("Banner Ad request sent")
        updateStatus("Banner Ad displayed")
    }
    
    private fun showNativeAd() {
        addEventLog("Requesting Native Ad")
        updateStatus("Loading Native Ad...")
        
        adsManager.showNativeAds(this, adsContainer)
        addEventLog("Native Ad request sent")
        updateStatus("Native Ad displayed")
    }
    
    private fun showInterstitialAd() {
        addEventLog("Requesting Interstitial Ad")
        updateStatus("Loading Interstitial Ad...")
        
        adsManager.showInterstitialAd(this) {
            addEventLog("Interstitial Ad closed")
            updateStatus("Interstitial Ad completed")
        }
        addEventLog("Interstitial Ad request sent")
    }
    
    private fun showRewardedAd() {
        addEventLog("Requesting Rewarded Ad")
        updateStatus("Loading Rewarded Ad...")
        
        adsManager.showRewardAds(
            activity = this,
            onRewardEarned = { reward ->
                addEventLog("Reward earned: ${reward.amount} ${reward.type}")
                updateStatus("Reward earned!")
            },
            onAdClosed = {
                addEventLog("Rewarded Ad closed")
                updateStatus("Rewarded Ad completed")
            }
        )
        addEventLog("Rewarded Ad request sent")
    }
    
    // Lifecycle methods
    
    override fun onStart() {
        super.onStart()
        Logger.i(TAG, "▶️ LifecycleAwareAdsDemoActivity started")
        addEventLog("Activity Started")
    }
    
    override fun onResume() {
        super.onResume()
        Logger.i(TAG, "▶️ LifecycleAwareAdsDemoActivity resumed")
        addEventLog("Activity Resumed")
        updateStatus("Active")
        
        // Check if privacy options button should be shown
        if (AdConsentUtil.isPrivacyOptionsRequired(this)) {
            privacySettingsButton.visibility = View.VISIBLE
        } else {
            privacySettingsButton.visibility = View.GONE
        }
        
        // Check ads manager status
        checkAdsManagerStatus()
    }
    
    override fun onPause() {
        super.onPause()
        Logger.i(TAG, "⏸️ LifecycleAwareAdsDemoActivity paused")
        addEventLog("Activity Paused")
        updateStatus("Paused")
    }
    
    override fun onStop() {
        super.onStop()
        Logger.i(TAG, "⏸️ LifecycleAwareAdsDemoActivity stopped")
        addEventLog("Activity Stopped")
        updateStatus("Stopped")
    }
    
    override fun onDestroy() {
        super.onDestroy()
        Logger.i(TAG, "🗑️ LifecycleAwareAdsDemoActivity destroyed")
        addEventLog("Activity Destroyed")
        updateStatus("Destroyed")
    }
    
    // Helper methods
    
    private fun checkAdsManagerStatus() {
        val status = StringBuilder()
        status.append("Ads Manager Status:\n")
        status.append("• Initialized: ${adsManager.isInitialized()}\n")
        status.append("• App in Foreground: ${adsManager.isAppInForeground()}\n")
        status.append("• Time since last ad: ${adsManager.getTimeSinceLastAd() / 1000}s\n")
        
        addEventLog("Status Check: ${status.toString().trim()}")
    }
    
    private fun updateStatus(status: String) {
        statusTextView.text = "Status: $status"
    }
    

    private fun addEventLog(event: String) {
        val timestamp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            java.time.LocalTime.now().toString().substring(0, 8)
        } else {
            ""
        }
        val logEntry = "$timestamp - $event\n"
        eventLog.insert(0, logEntry)
        
        // Keep only last 30 events
        if (eventLog.length > 3000) {
            eventLog.setLength(3000)
        }
        
        eventLogTextView.text = eventLog.toString()
        
        // Auto-scroll to top since new items are inserted at the beginning
        logScrollView.post {
            logScrollView.fullScroll(View.FOCUS_UP)
        }
    }
    
    private fun clearEventLog() {
        eventLog.setLength(0)
        eventLogTextView.text = ""
        addEventLog("Event log cleared")
    }
    
    // Public methods for external access
    
    fun getAdsManager(): LifecycleAwareAdsManager = adsManager
    
    fun getEventLog(): String = eventLog.toString()
}
