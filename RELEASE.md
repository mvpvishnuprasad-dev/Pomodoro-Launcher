# Release & Integration Guide

## 1. Keystore Generation (Android App Signing)

Run this once in a terminal to generate your signing keystore:
```bash
keytool -genkey -v \
  -keystore pomodoro.jks \
  -alias pomodoro_key \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```
Move `pomodoro.jks` to the root of the project (next to `build.gradle.kts`).

## 2. keystore.properties

Create a file called `keystore.properties` in the root project directory:
```properties
storeFile=pomodoro.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=pomodoro_key
keyPassword=YOUR_KEY_PASSWORD
```
> **Never commit this file or the .jks file to Git.** Both are already in `.gitignore`.

## 3. Build Signed Release APK/AAB

```bash
# Signed APK
./gradlew assembleRelease

# Signed App Bundle (preferred for Play Store)
./gradlew bundleRelease
```
Output: `app/build/outputs/apk/release/app-release.apk`

---

## 4. AdMob Integration

The app currently uses a simulated 3–5 second dialog as an Ad placeholder. Follow these steps to replace it with real AdMob ads.

### Step 1 — Add Dependencies
In `app/build.gradle.kts`:
```kotlin
implementation("com.google.android.gms:play-services-ads:23.5.0")
```

### Step 2 — Add App ID to Manifest
In `AndroidManifest.xml` inside `<application>`:
```xml
<meta-data
    android:name="com.google.android.gms.ads.APPLICATION_ID"
    android:value="ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY"/>
```
Replace with your real AdMob App ID from the [AdMob console](https://admob.google.com).

### Step 3 — Initialize AdMob in Application Class
In `PomodoroApp.kt` (or your `Application` subclass):
```kotlin
override fun onCreate() {
    super.onCreate()
    MobileAds.initialize(this)
}
```

### Step 4 — Replace the Simulated Ad with a Real Interstitial
Create an `AdManager.kt` helper:
```kotlin
class AdManager(private val context: Context) {
    private var interstitialAd: InterstitialAd? = null

    fun loadAd(onLoaded: () -> Unit) {
        val request = AdRequest.Builder().build()
        InterstitialAd.load(context, "ca-app-pub-XXXXX/YYYYY", request,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    onLoaded()
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                }
            })
    }

    fun showAd(activity: Activity, onComplete: () -> Unit) {
        interstitialAd?.let {
            it.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() { onComplete() }
                override fun onAdFailedToShowFullScreenContent(e: AdError) { onComplete() }
            }
            it.show(activity)
        } ?: onComplete()
    }
}
```
Then in `FocusScreen.kt`, replace the `delay(3000)` simulation with `adManager.showAd(...)`.

### Ad Unit IDs
Use test IDs during development:
- Interstitial: `ca-app-pub-3940256099942544/1033173712`

Replace with real IDs before release.
