# Google Ads Monetization Module

A lifecycle-aware Android library (`:googleAds`) that wraps Google AdMob and the User Messaging Platform (UMP) behind a small API. The `:app` module is a sample that shows how to use it.

## Features
- **All AdMob formats**: Banner (adaptive and collapsible), Native, Interstitial, Rewarded, Rewarded Interstitial and App Open.
- **Lifecycle-aware**: tracks app foreground/background state and shows App Open ads automatically when the app returns to the foreground.
- **Runtime configuration**: ad unit IDs, kill switch, click-ad frequency, test devices and debug mode live in `LocalAdPrefHelper`, so values from Firebase Remote Config or your backend can be applied without a release.
- **Consent (GDPR / UMP)**: consent gathering, a privacy options ("revoke consent") entry point, and debug geography for testing.
- **Click-triggered ads**: a View click listener and a Compose `Modifier` that show an interstitial or rewarded ad every N clicks.
- **Jetpack Compose support**: a `BannerAd` composable and a `oneAdClickable` modifier.

## Project structure

| Module | Package | Purpose |
| :--- | :--- | :--- |
| `:googleAds` | `com.chirag.googleads` | The library |
| `:app` | `com.dachiware.monetization` | Sample app (`MyApp`, `MainActivity`) |

Key classes in the library:

| Class | Role |
| :--- | :--- |
| `base.ApplicationLifecycleManagerOpenAds` | Main entry point. Initializes preferences, lifecycle tracking and App Open ads |
| `base.ApplicationLifecycleManager` | Activity and app lifecycle tracking that other components listen to |
| `LifecycleAwareAdsManager` | API for showing ads, with an interstitial frequency cap |
| `manager.AdsShowingClass` | Simple API for showing ads, with no setup and no frequency cap; also preloads App Open ads |
| `localcache.LocalAdPrefHelper` | All runtime configuration |
| `consent.AdConsentUtil` | UMP consent, privacy options, App Open helper and Ad Inspector |
| `util.OnOneOffClickListener` / `util.oneAdClickable` | Show an ad every N clicks (View / Compose) |
| `util.GenericDialogHelper` | Themed alert dialog helper |

## Requirements

| | Version |
| :--- | :--- |
| `minSdk` | 24 |
| `compileSdk` | 36 |
| Java / JVM target | 11 |
| Android Gradle Plugin | 8.11.1 |
| Kotlin | 2.0.0 |
| `play-services-ads` | 24.8.0 |
| `user-messaging-platform` | 4.0.0 |

You also need an AdMob account, an AdMob App ID, and one ad unit ID for each format you use.

## Integration

### 1. Include the module
`settings.gradle.kts`:
```kotlin
include(":googleAds")
```

App `build.gradle.kts`:
```kotlin
dependencies {
    implementation(project(":googleAds"))
}
```

### 2. Set your AdMob App ID
The library manifest already declares the `APPLICATION_ID` meta-data and reads it from the string resource `admob_app_id`. By default that resource contains Google's **test** App ID. To use your own, override the string in your app module, which takes precedence when resources are merged:

```xml
<!-- app/src/main/res/values/strings.xml -->
<string name="admob_app_id" translatable="false">ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY</string>
```

You can also override the meta-data directly in your app manifest:
```xml
<meta-data
    android:name="com.google.android.gms.ads.APPLICATION_ID"
    android:value="ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY"
    tools:replace="android:value" />
```

> The app crashes at startup if the App ID is missing or malformed. Never ship the test App ID.

The library manifest already adds the `INTERNET`, `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, `AD_ID` and `ACCESS_ADSERVICES_AD_ID` permissions.

### 3. Add the required theme attributes
The library's dialogs read these attributes from your app theme. If an attribute is missing, `GenericDialogHelper` and the ad loading dialog crash when they inflate.

```xml
<style name="Theme.YourApp" parent="Theme.Material3.DayNight.NoActionBar">
    <!-- Generic dialog (GenericDialogHelper.createAlertDialog) -->
    <item name="revenueLibBackground">@drawable/chirag_revenue_lib_window_background</item>
    <item name="revenueLibIconClose">@drawable/chirag_revenue_lib_close</item>
    <item name="revenueLibIconLogo">@drawable/chirag_revenue_lib_app_logo</item>

    <!-- Ad loading dialog (shown by OnOneOffClickListener) -->
    <item name="customCardBackgroundColor">#FFFFFF</item>
    <item name="customTextColor">#000000</item>
    <item name="customProgressColor">#6200EE</item>
    <item name="customTrackColor">#DDDDDD</item>
</style>
```
The drawables above ship with the library. You can replace them with your own.

## Initialization

### 1. Application class
```kotlin
class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()

        // Initializes preferences, lifecycle tracking and automatic App Open ads.
        ApplicationLifecycleManagerOpenAds.getInstance().initialize(this)

        // Lets LifecycleAwareAdsManager track foreground state.
        LifecycleAwareAdsManager.getInstance().initialize()

        LocalAdPrefHelper.enableAdsLogging(BuildConfig.DEBUG)
    }
}
```
Register the class in your manifest with `android:name=".MyApp"`.

> If you don't want automatic App Open ads, call `ApplicationLifecycleManager.getInstance().initialize(this)` instead of `ApplicationLifecycleManagerOpenAds`. Both initialize the preference store. Every `LocalAdPrefHelper` setter called **before** initialization is silently ignored.

### 2. Apply your configuration
Set the configuration once on every launch, for example right after you fetch Firebase Remote Config. See [Configuration reference](#configuration-reference) for every option.

```kotlin
LocalAdPrefHelper.apply {
    // Kill switch
    setAdsEnabled(true)                          // Required in release builds (ads are OFF by default)
    setPlayConsoleAppVersionCode(0L)             // Hide all ads for this versionCode (e.g. build under Play review)

    // Ad unit IDs
    setBannerAdId("ca-app-pub-xxx/banner")
    setInterstitialAdId("ca-app-pub-xxx/interstitial")
    setNativeAdId("ca-app-pub-xxx/native")
    setRewardedAdId("ca-app-pub-xxx/rewarded")
    setRewardedInterstitialAdId("ca-app-pub-xxx/rewarded_interstitial")
    setAppOpenAdId("ca-app-pub-xxx/app_open")

    // Click-triggered ads (OnOneOffClickListener / oneAdClickable)
    setOnClickCounterAd(5)                       // Show an ad every 5 clicks
    setClickAdType(CLICK_TYPE.INTERSTITIAL.nameValue)  // Or CLICK_TYPE.REWARD / CLICK_TYPE.NOUN (no ad)

    // Native ads
    setIsMuteAd(true)                            // Native ad videos start muted

    // Debug and testing
    setIsDebugAds(false)                         // true = force Google test ad units
    setDebugAppVersion(BuildConfig.VERSION_CODE.toLong())  // Debug ads only apply to this versionCode
    setTestDeviceIdsList(listOf("YOUR_HASHED_DEVICE_ID"))  // Or setTestDeviceIds("id1,id2")
    enableAdsLogging(BuildConfig.DEBUG)
}
```

#### Optional: drive the configuration from Firebase Remote Config
[`firebase/remote_config_template.json`](firebase/remote_config_template.json) is a Remote Config template prefilled with Google's **test** ad unit IDs. Each parameter's description names the `LocalAdPrefHelper` setter it maps to.

All parameters are in a single group, `recordix_ads`. The group name and every key start with the project name followed by `_`, for example `recordix_google_banner_ad_id`. This lets several apps share one Firebase project without their keys clashing. Before you import the file, replace `recordix_` with your own project name, for example `myapp_`.

> ⚠️ **Publish from a file replaces the entire Remote Config template.** If you publish `remote_config_template.json` directly, every parameter that isn't in it is **deleted**. Always merge it with your current config first, as described below.

1. In the Firebase console, open **Remote Config**, then **⋮ → Download current config file**.
2. Merge the ads parameters into the downloaded file (requires Node.js):
   ```bash
   node firebase/merge_remote_config.js remote_config_downloaded.json remote_config_merged.json
   ```
   - Existing parameters, groups and conditions are kept.
   - Missing `recordix_` parameters are added to the `recordix_ads` group.
   - `recordix_` parameters that already exist keep their current values, so your real ad unit IDs are not replaced by test IDs. Add `--overwrite` to replace them with the template values.
3. In the console, use **⋮ → Publish from a file** with `remote_config_merged.json`, then review the changes and publish.
4. Replace the test ad unit IDs with your real ones in the console.

If you'd rather not use the script, add the parameters by hand in the console using the names and default values from the template.

5. Add Remote Config to your app (`com.google.firebase:firebase-config`) and apply the values after each fetch:

```kotlin
private const val RC_PREFIX = "recordix_"   // Must match the prefix used in the template

val rc = Firebase.remoteConfig
fun key(name: String) = RC_PREFIX + name

rc.fetchAndActivate().addOnCompleteListener {
    LocalAdPrefHelper.apply {
        setAdsEnabled(rc.getBoolean(key("is_ads_enabled")))
        setPlayConsoleAppVersionCode(rc.getLong(key("play_console_app_version_code")))

        setBannerAdId(rc.getString(key("google_banner_ad_id")))
        setInterstitialAdId(rc.getString(key("google_interstitial_ad_id")))
        setNativeAdId(rc.getString(key("google_native_ad_id")))
        setRewardedAdId(rc.getString(key("google_rewarded_ad_id")))
        setRewardedInterstitialAdId(rc.getString(key("google_rewarded_interstitial_ad_id")))
        setAppOpenAdId(rc.getString(key("google_app_open_ad_id")))

        setOnClickCounterAd(rc.getLong(key("ad_click_counter")))
        setClickAdType(rc.getString(key("ad_click_type")))
        setIsMuteAd(rc.getBoolean(key("is_mute_ad")))

        setIsDebugAds(rc.getBoolean(key("is_debug_ads")))
        setDebugAppVersion(rc.getLong(key("debug_app_version")))
        setTestDeviceIds(rc.getString(key("test_device_ids")))
    }
}
```
Apply the values **before** `AdConsentUtil.gatherConsent()` so that the test device IDs reach the SDK. Until the first fetch succeeds, every key returns `false`, `0` or `""`, so ads stay disabled. If you want different fallback values, set in-app defaults with `rc.setDefaultsAsync(...)`.

> This repository doesn't include Firebase. The sample app sets values directly in `MainActivity.setAdsLocalData()`.

### 3. Gather consent in your first activity
The Mobile Ads SDK is initialized only after the consent flow finishes and ads are allowed.

```kotlin
AdConsentUtil.gatherConsent(this) { canRequestAds ->
    if (canRequestAds) {
        AdsShowingClass.loadOpenAppAds(this)      // Optional: preload an App Open ad
    }
    proceedToHome()                               // Always continue, even when ads are not allowed
}
```

## Configuration reference

All configuration lives in `LocalAdPrefHelper` and is stored in SharedPreferences, so values persist across launches.

### Ad unit IDs

| Method | Description |
| :--- | :--- |
| `setBannerAdId(id)` | Banner ad unit (View API) |
| `setInterstitialAdId(id)` | Interstitial ad unit |
| `setNativeAdId(id)` | Native advanced ad unit |
| `setRewardedAdId(id)` | Rewarded ad unit |
| `setRewardedInterstitialAdId(id)` | Rewarded interstitial ad unit |
| `setAppOpenAdId(id)` | App Open ad unit |

**How the library picks an ad unit ID**
1. Google's **test** ad unit is used when the library is built as `debug`, or when debug ads are active (see [Debug and testing](#debug-and-testing)).
2. Otherwise the ID you set with the matching `setXxxAdId()` is used.
3. If you never set an ID, the View-based formats fall back to Google's test unit, and the Compose `BannerAd` uses an empty ID, so no ad loads. **Always set every ID you use in release.**

### Ad gating

Before every request the library checks **all** of the following. If any check fails, no ad is shown and the `onAdClosed` callback is called right away.

| Condition | Controlled by | Default |
| :--- | :--- | :--- |
| A validated internet connection is available | System | |
| Ads are enabled | `setAdsEnabled(Boolean)` | `true` in debug builds, **`false` in release builds** |
| The current `versionCode` differs from the "Play Console review" version | `setPlayConsoleAppVersionCode(Long)` | `0` (never matches) |
| UMP allows ad requests | User consent | |

`setPlayConsoleAppVersionCode(versionCode)` hides all ads for one specific build, for example the version under Play review. Set it from Remote Config and change it after approval.

### Frequency and click-triggered ads

| Method | Description | Default |
| :--- | :--- | :--- |
| `setOnClickCounterAd(n)` | Show an ad every *n* clicks through `OnOneOffClickListener` / `oneAdClickable` | `5` |
| `setClickAdType(type)` | Ad shown on the click that hits the counter: `CLICK_TYPE.INTERSTITIAL.nameValue`, `CLICK_TYPE.REWARD.nameValue` or `CLICK_TYPE.NOUN.nameValue` (none) | `interstitial` |

`LifecycleAwareAdsManager.showInterstitialAd` enforces a fixed 30-second minimum gap between interstitials. `AdsShowingClass` and the click helpers don't enforce it.

### Debug and testing

| Method | Description | Default |
| :--- | :--- | :--- |
| `setIsDebugAds(Boolean)` | Force Google test ad units in a release build | `false` |
| `setDebugAppVersion(Long)` | Debug ads are active only when this equals the current `versionCode`, so a forgotten flag never affects a later release | `0` |
| `setTestDeviceIds(String)` | Comma-separated hashed test device IDs (Logcat prints yours on the first ad request) | empty |
| `setTestDeviceIdsList(List<String>)` | Same as above, as a list | empty |
| `enableAdsLogging(Boolean)` | Enable the library's Logcat output | `false` |

Test device IDs are applied to both ad requests and UMP consent debugging. Debug builds also add the built-in `AdConsentUtil.TEST_DEVICE_HASHED_ID`. Set test devices **before** `AdConsentUtil.gatherConsent()`, because the SDK reads them once at initialization.

### Other

| Method | Description |
| :--- | :--- |
| `setIsMuteAd(Boolean)` | Whether native ad videos start muted (default `true`) |
| `init(context)` | Initializes the preference store. Called for you by both lifecycle managers |
| `ifPrefManagerCrash(context)` | Deprecated. Same as `init(context)` |
| `clearAdPreferences()` | Removes all ad unit IDs and the enabled flag |
| `isInternetAvailable(context)` / `isNetworkAvailable(context)` | Non-blocking connectivity helpers |

## Usage

You can show ads through either of two APIs. Both apply the same [ad gating](#ad-gating) and take the same callbacks:

| | `LifecycleAwareAdsManager` | `AdsShowingClass` |
| :--- | :--- | :--- |
| Access | `LifecycleAwareAdsManager.getInstance()` | `AdsShowingClass` (Kotlin `object`) |
| Setup | Call `initialize()` in `Application.onCreate()` | None |
| Interstitial frequency cap | Yes, fixed 30 s | No, an interstitial is requested on every call |
| App Open preload | No | `loadOpenAppAds(activity)` |
| Java | `LifecycleAwareAdsManager.adManagerShow.showXxxStatic(...)` | `AdsShowingClass.INSTANCE.showXxx(...)` |

The examples below use `LifecycleAwareAdsManager`. To use `AdsShowingClass`, change only the receiver (see [Using AdsShowingClass](#using-adsshowingclass)).

### Banner
```kotlin
val container = findViewById<ViewGroup>(R.id.adsContainer)
LifecycleAwareAdsManager.getInstance().showBannerAds(this, container)

// Collapsible banner (anchored at the bottom)
LifecycleAwareAdsManager.getInstance().showBannerAds(this, container, isNeedToUseCollapsible = true)
```

### Native
Uses the built-in `ad_unified` layout.
```kotlin
LifecycleAwareAdsManager.getInstance().showNativeAds(this, container)
```

### Interstitial
The ad is loaded on demand and shown as soon as it is ready.
```kotlin
LifecycleAwareAdsManager.getInstance().showInterstitialAd(this) {
    // Called after the ad closes, or right away if it is skipped or fails
    proceedToNextScreen()
}
```

### Rewarded
```kotlin
LifecycleAwareAdsManager.getInstance().showRewardAds(
    activity = this,
    onRewardEarned = { reward -> grantReward(reward.amount, reward.type) },
    onAdClosed = { continueFlow() }
)
```

### Rewarded interstitial
```kotlin
LifecycleAwareAdsManager.getInstance().showRewardInterstitialAds(
    activity = this,
    onRewardEarned = { amount, type -> grantReward(amount, type) },
    onAdClosed = { continueFlow() }
)
```
> AdMob policy requires an intro screen that tells the user about the reward and lets them opt out **before** a rewarded interstitial starts.

### Using AdsShowingClass
`AdsShowingClass` has the same methods as `LifecycleAwareAdsManager` and needs no initialization beyond the [Application setup](#1-application-class). Use it when you control ad frequency yourself, or from places where you don't want the global interstitial cap. The click helpers (`OnOneOffClickListener`, `oneAdClickable`) use it internally.

```kotlin
// Banner (pass isNeedToUseCollapsible = true for a collapsible banner)
AdsShowingClass.showBannerAds(this, container)

// Native
AdsShowingClass.showNativeAds(this, container)

// Interstitial (no frequency cap)
AdsShowingClass.showInterstitialAd(this) {
    proceedToNextScreen()
}

// Rewarded
AdsShowingClass.showRewardAds(
    activity = this,
    onRewardEarned = { reward -> grantReward(reward.amount, reward.type) },
    onAdClosed = { continueFlow() }
)

// Rewarded interstitial
AdsShowingClass.showRewardInterstitialAds(
    activity = this,
    onRewardEarned = { amount, type -> grantReward(amount, type) },
    onAdClosed = { continueFlow() }
)

// Preload an App Open ad (after consent)
AdsShowingClass.loadOpenAppAds(this)
```

From Java:
```java
AdsShowingClass.INSTANCE.showInterstitialAd(this, () -> {
    proceedToNextScreen();
    return Unit.INSTANCE;
});
```

### App Open
With `ApplicationLifecycleManagerOpenAds` initialized, an App Open ad shows automatically each time the app returns to the foreground, if one is loaded and less than 4 hours old.

To show one on a splash screen:
```kotlin
AdsShowingClass.loadOpenAppAds(this)   // Preload after consent
// ...later
AdConsentUtil.showAdIfAvailableAndThen(this) {
    startActivity(Intent(this, HomeActivity::class.java))
    finish()
}
```
`showAdIfAvailableAndThen` calls the callback only after `gatherConsent()` has finished in the current session.

### Click-triggered ads (View)
```kotlin
button.setOnClickListener(object : OnOneOffClickListener(this) {
    override fun onSingleClick(v: View) {
        openDetails()   // Runs after the ad, or right away when no ad is due
    }
})
```
The listener also debounces double taps (1 s) and shows a loading dialog while the ad loads. The host must be an `AppCompatActivity` for the dialog to appear.

### Jetpack Compose
```kotlin
// Adaptive banner
BannerAd(modifier = Modifier.fillMaxWidth())

// Click-triggered ad
Text("Open", modifier = Modifier.oneAdClickable { openDetails() })
```

## Consent and privacy (GDPR)

### Privacy options (revocation link)
Google requires a way for users to change or withdraw consent at any time, for example a "Privacy settings" item in your Settings screen.

```kotlin
privacyButton.isVisible = AdConsentUtil.isPrivacyOptionsRequired(this)

privacyButton.setOnClickListener {
    AdConsentUtil.showPrivacyOptionsForm(this)
}
```
Check `isPrivacyOptionsRequired` after `gatherConsent()` has finished, for example in `onResume`.

### Test the consent form outside the EEA
1. Register your device: `LocalAdPrefHelper.setTestDeviceIds("YOUR_HASHED_DEVICE_ID")`.
2. In `GoogleMobileAdsConsentManager.gatherConsent()`, uncomment the `.setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)` line.
3. To start the flow again from scratch, clear the app's data.

## Debugging
- `LocalAdPrefHelper.enableAdsLogging(true)` turns on Logcat output. Useful tags: `LifecycleAwareAds`, `InterstitialAdUtil`, `RewardedAdUtil`, `NativeAdUtil`, `AppOpenAdManager`, `AdUtil`.
- `AdConsentUtil.openGoogleAdsInspect(context)` opens the Google Ad Inspector, which shows ad unit, mediation and SDK status.
- Debug builds show toasts when an ad fails to load or show.
- `LifecycleAwareAdsDemoActivity` (in the library) has buttons for every format, the privacy settings button, the click listener and the generic dialog. The sample app opens it after the splash flow.

## Release checklist
- [ ] Replace `admob_app_id` with your real App ID.
- [ ] Call `setAdsEnabled(true)` (ads are off by default in release).
- [ ] Set every ad unit ID you use.
- [ ] Make sure `setIsDebugAds` is `false`, or that `setDebugAppVersion` doesn't match the release `versionCode`.
- [ ] Add a privacy settings entry point that uses `isPrivacyOptionsRequired` / `showPrivacyOptionsForm`.
- [ ] Turn off logging: `enableAdsLogging(false)`.
- [ ] Set up `app-ads.txt` for your developer website in the AdMob console.

## Known limitations
- Full-screen formats are loaded when you call `show*`, so the ad appears after a short network delay instead of instantly. The preload hooks in `LifecycleAwareAdsManager` are placeholders.
- A second `show*` call for the same full-screen format while one is still loading is ignored, and its `onAdClosed` callback is **not** called.
- Only one native ad is tracked at a time. Loading a second native ad destroys the first.
- Banner `AdView`s are not paused, resumed or destroyed with the activity lifecycle.
