# Remote Config

::: demo
The console turns the editor's native ad on and off with `showEditorNativeAd`, with no new version. Built in [step 4](#/build/firebase).
:::

::: picture
A game has a double-points weekend, and you didn't update anything. They changed one number, and everybody's game got it. No internet?
Then your game keeps the number it had.
:::

The app is on a million phones, and you want one value different. A new release takes days, and half the users won't update. So
declare the value once, in code, and turn it from the [Firebase](#/integrations/firebase) console from then on.

A key is one line in `AdsConstant`, or in an object of your own. The name of the property is the name of the key:

```kotlin
object AdsConstant {
    var editorNativeAd by remoteAdUnit(test = "ca-app-pub-3940256099942544/2247696110", live = "ca-app-pub-xxx/yyy")
    var showEditorNativeAd by remoteString("yes")
    var interGapSeconds by remoteLong(30L)
}
```

That's all the code there is. Reading it looks like reading any other property:

```kotlin
if (AdsConstant.showEditorNativeAd == "yes") loadNative(AdsConstant.editorNativeAd)
```

But the console's answer comes over the network, so what does the app read before it arrives? The value in your code. Here's
the whole order:

1. Until Remote Config answers, every property has its default (the value in the code).
2. `Analytics.init` fetches. Each registered key then takes its Firebase value, and an empty value keeps the
   default. Text that isn't a number becomes `invalidFallback`.
3. With **live updates** on (`FirebaseConfig.REMOTE_LIVE_UPDATES`), a change published in the console applies
   while the app is open.

To change a key, add one with the same name in the Firebase console. Until you do, the default stays in use.

A typo in the console gives no error: the app just keeps its default, and you wonder why nothing changed. So a debug
build prints every key side by side, most important first. Filter logcat by the tag
`RemoteConfigAudit`:

```text
REMOTE CONFIG: 9 keys, 1 local missing, 1 override, 2 missing, 5 match

STATUS        | KEY                | LOCAL         | FIREBASE  | APPLIED
--------------+--------------------+---------------+-----------+-----------
LOCAL MISSING | oldBannerAd        | <no property> | "ca-app…" | <not used>
OVERRIDE      | interGapSeconds    | "30"          | "45"      | "45"
MISSING       | showEditorNativeAd | "yes"         | -         | "yes"
MATCH         | editorNativeAd     | "ca-app…"     | "ca-app…" | "ca-app…"
```

`LOCAL` is the default in your code, `FIREBASE` is the console, and `APPLIED` is what the app uses. The status tells you
what to do:

| Status | Means | Do |
|---|---|---|
| `LOCAL MISSING` | A key in Firebase with no property | Add the property, or delete the key in the console |
| `OVERRIDE` | Firebase differs from the default | Expected: the Firebase value is in use |
| `MISSING` | A property not set in Firebase | Fine, the default is in use; add it in the console to control it remotely |
| `MATCH` | Firebase equals the default | Nothing |

Not every value is text. Pick the delegate for the type. Each one also decides what happens when somebody types something
wrong in the console:

| Delegate | Type | Empty Firebase value | Bad value |
|---|---|---|---|
| `remoteString(default, keepCurrentWhenEmpty = true, legacyKeys = [])` | `String` | Keeps the current value (`false`: becomes `""`) | n/a |
| `remoteAdUnit(default)` | `String` | Keeps the current id | n/a |
| `remoteInt(default, invalidFallback)` / `remoteLong` / `remoteDouble` | Number | Keeps the current value | `invalidFallback` |
| `remoteBoolean(default)` | `Boolean` (`true/false`, `yes/no`, `1/0`) | Keeps the current value | Keeps the current value |

## Keys every app has

::: details The keys
`AdsConstant` starts with the keys every app uses. Keep their names, because the Firebase console uses the same ones:

| Section | Keys |
|---|---|
| Splash | `splashAppOpenAd`, `showSplashAppOpenAd`, `onlineSplashAppOpen` |
| App open (on resume) | `googleAppOpen` |
| Interstitial | `interstitialAds`, `googleInterMaxInterAdsShow`, `googleInterGapBetweenTwoInter`, `googleInterCountDownTimer` |
| Language screen | `langBigNativeBanner`, `languageSmallNativeAd`, `showBigNativeLanguage`, `showLanguageNativeAd`, `showMoreAppLanguage`, `onlyShowMoreAppLanguage` |
| Exit dialog | `nativeExitDialogAds`, `showAdsExitDialog`, `showMoreAppNative`, `onlyShowMoreAppNative` |
| Main native banner (sample) | `mainNativeAd`, `showMainNativeAd`: copy per screen |
| More Apps for banners | `showMoreAppBanner`, `onlyShowMoreAppBanner` |
| More Apps for natives | `showMoreAppNativeBanner`, `onlyShowMoreAppNativeBanner` |
| More Apps feed, update, store | `moreAppUrl`, `moreAccountName` (legacy `moreAppAccountName`), `updateNow`, `playStoreLink` |
| Flags | `firstTime` |

**More Apps** (your own cross-promotion ad), per placement:

- `showMoreApp...` = `"yes"`: when the Google ad **fails**, a More Apps ad shows there instead (fallback).
- `onlyShowMoreApp...` = `"yes"`: the More Apps ad **always** shows there, never the Google one (forced).

```kotlin
when {
    AdsConstant.onlyShowMoreAppBanner == "yes" -> showMoreAppsBanner()
    AdsConstant.showGalleryBannerAd == "yes" -> loadBanner(AdsConstant.galleryBannerAd, onFailed = {
        if (AdsConstant.showMoreAppBanner == "yes") showMoreAppsBanner()
    })
}
```

`moreAppUrl` is `http://` by default. Android blocks plain HTTP unless the app's network security config allows that
host, so use `https://`, or allow the host in the config.

- **Renamed a key in the console?** Use `legacyKeys = listOf("oldName")`: the old key is read while the new one is empty.
- **Splash screen:** wait for the first fetch, at most `FirebaseConfig.AWAIT_REMOTE_FETCH_MILLIS`:
  ```kotlin
  lifecycleScope.launch { RemoteConfig.awaitFetch(); if (AdsConstant.showSplashAppOpenAd == "yes") showAppOpen() }
  ```
- **React to changes:** `RemoteConfig.onApplied { refreshAds() }` runs on the main thread after each fetch and live update.
- **Your own holder object:** `Analytics.init(this, AdsConstant, FeatureFlags)`. Every key must be unique across holders.
- **A one-off key without a property:** `RemoteConfig.string("welcome_text", "Hi")`, plus `bool`, `long`, `double`.
- **Events** (already in event.md): `remote_cfg_load_start`, `_load_success`, `_load_failed`, `_timeout`,
  `_live_applied`, `_live_failed`.
- The ids in `AdsConstant` are Google's **test ids**. Replace them, or set them in the console, before a release.
:::

## Publish the keys

Thirty keys are thirty chances to mistype one in the console. You don't have to type them. Every build writes them to
`ai/src/main/java/ai/assets/remote_config.json`, in the `:ai` workspace (`artisan make:ai`; it never ships in the
app): each `by remote...` key of `AdsConstant` with its default, in Firebase's template format. To write just the file,
without a full build:

```sh
./gradlew exportRemoteConfig
```

In the console: **Remote Config › ⋮ › Publish from a file**, and pick that file. Without the `:ai` workspace, nothing
is written.

::: warning Build with live ads on before you publish
Ad units and the More Apps feed follow `AppConfig.LIVE_ADS`: the live values when it's on (the test value
where a live one is empty), the test values when it's off. A file built in QA mode would put Google's test ids in
your production console.
:::

Local switches (the config files, like `AdsConfig.INTER_WAIT_LOADER`) are not in it: they never come from the console.

## What it affects

A key has two ends, your code and the console, and each one reaches different phones:

| You change | It also changes | Look at it with |
|---|---|---|
| A value in the console | Every version of the app that knows the key, also last year's. With live updates on, even an app that's open | `artisan app:logcat RemoteConfigAudit` |
| The default in your code | Only phones where the console has no value, or hasn't answered yet | `artisan list:keys` |
| The property's name | The key. The console's old value no longer arrives, unless the old name is in `legacyKeys` | `artisan list:keys` |
| `AppConfig.LIVE_ADS` | The ad units in the next `remote_config.json`: test ids or yours | `artisan config:show` |
| A key deleted in the console | The app goes back to the default in your code, at the next start at the latest | `artisan app:logcat RemoteConfigAudit` |

The audit prints in a debug build, when the app has its answer from the console.

## From here

Most keys here belong to [ads](#/integrations/ads): a unit and a switch per placement. A switch that is yours at build
time, not the console's, goes in [the config folder](#/architecture/configuration). A feature you want to turn on for
yourself first is a [feature flag](#/architecture/flags).
