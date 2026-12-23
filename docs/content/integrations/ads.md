# Ads

::: demo
A banner under the gallery, a native in the editor, an interstitial before the preview: two keys, one line and one call each. Built in [step 3](#/build/ads).
:::

Banner, native, interstitial, app open and splash ads, plus the **More Apps** fallback (your own cross-promotion). It
uses Google Mobile Ads (the next-gen SDK) and runs on the Firebase module (`:core:integration:firebase`):
- every ad unit and switch is a key in `AdsConstant` there, so the console can change them;
- every ad logs an event (Firebase, and your `Ads.events` hook);
- errors go through `logging`.

make:app writes it as `:core:integration:ads`. In an app you already have, `artisan make:ads` creates it (the
[Firebase module](#/integrations/firebase) comes first). Code: package `com.demo.photocraft.ads`.

## How it connects

```flow
boot/AdsBoot.kt --setAds(AdsBoot.ads): setColors { } setTexts() setEnabled { }--> Bootstrap.init --> Ads.init(app) // Bootstrap adds: app id, firebaseEvent, logging, Remote Config waits
AdsConstant (firebase) --unit + show switch per slot--> AdPlacements.kt // one line per slot
"the screen" --Ads.native(this, AdPlacements.main, binding.mainNative)--> "shimmer" --> "Google ad" --> "More Apps" --> "hidden"
theme --?attr/appAdCard, appPrimary...--> setColors { } // runs in light and dark
```

## What you write

| Where | What | Once |
|---|---|---|
| `Application.onCreate()` | `Ads.setAppId(...).setColors(...).setTexts(...).init(this)` (or `Bootstrap`, with `make:app`) | per app |
| `AdsConstant` | a unit and a switch for each slot | per slot |
| `AdPlacements.kt` | one line per slot: its name, unit, switch | per slot |
| the screen | one call: `Ads.banner(this, AdPlacements.main, binding.flBanner)` | per slot |

Everything else is in the module: the Google ad, the More Apps fallback or forced, the shimmer while it loads, the
events, the paid hook, the app-open skip after a click, and the ad destroyed with its screen.

**Before:** each screen copied the pipeline.

```kotlin
if (AdsConstant.onlyShowMoreAppNativeBanner == "yes" && moreApps.isNotEmpty()) showMoreAppsCard(binding.flNative)
else if (AdsConstant.showEditorNativeAd == "yes") {
    binding.shimmer.visibility = View.VISIBLE
    firebaseEvent("editor_nat_load")
    NativeAdLoader.load(request, object : NativeAdLoaderCallback {
        override fun onNativeAdLoaded(ad: NativeAd) { /* inflate, fill, register, hide shimmer, event */ }
        override fun onAdFailedToLoad(error: LoadAdError) { /* event, More Apps if showMoreApp... = "yes", else hide */ }
    })
} else binding.flNative.visibility = View.GONE
```

**After:** one line.

```kotlin
Ads.native(this, AdPlacements.editor, binding.flNative)
```

```tree
com.demo.photocraft.ads
├── Ads.kt                 every call: set...() then init, banner, native, inter, interThenFinish, splash, consent, noAppOpen
├── AdPlacements.kt        YOUR placements, one line each (artisan never changes it)
├── Placement.kt           Placement.banner(...) / Placement.native(...), MoreAppsKeys
├── banner/ nativead/      the banner and native pipelines (NativeSize lives in nativead/)
├── inter/Interstitial.kt  pacing (max / gap / cooldown), the wait loader
├── appopen/               the app-open ad on resume, the splash ad
├── moreapps/              the More Apps feed (moreAppUrl + moreAccountName) and its views
├── exit/ExitAdDialog.kt   the exit sheet: ExitAdDialog.attach(this) on the main screen
├── gdpr/                  GDPR consent (UMP): asked before the first ad where it applies
└── actions/AppActions.kt  share, rate, privacy policy, feedback, privacy options
```

The layouts are in `res/layout`: `native_<size>`, `shimmer_native_<size>`, `more_apps_<size>`, `more_apps_banner`,
`banner_shimmer`, `banner_shimmer_rect`, `inter_loader`, `exit_sheet`. Colours and texts come from the app:
`setColors(AdColors(...))`, `setTexts(AdTexts(...))`.

## Set up (once)

```kotlin
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Analytics.setIcon(R.mipmap.ic_launcher).init(this)   // the Firebase module first: Remote Config holds the ad keys
        Ads.setAppId(AdsConstant.APP_ID)                     // required: test or live, from config/ads.kt
            .setColors(AdColors(/* background, title, body, accent, ... */))   // required; setDarkColors(...) for night
            .setTexts(AdTexts(badge = R.string.ads_badge, install = R.string.ads_install, /* ... */))   // required: your strings
            .setNoAppOpenOn(SplashActivity::class.java)       // no app-open ad over the splash
            .setEnabled { !Premium.active }                   // optional: false = no ads at all
            .setOnPaid { value -> /* send to your revenue SDK */ }
            .init(this)
    }
}
```

`artisan make:app` writes all of it for you, through `:core:platform:bootstrap`:
`Bootstrap.setAnalytics { }.setAds { setColors(...).setTexts(...) }.setPlayStore { }.init(this)`.

`AdsConstant.APP_ID` is `AdsConfig.APP_ID`: the test id in a QA build, `AdsConfig.APP_ID_LIVE` when `LIVE_ADS = true`. The manifest gets the same id through `${admobAppId}`. Each ad unit has a `test =` and a `live =` id.

## Placements: `AdPlacements.kt`

Every slot of the app, one line each. `make:ads` writes it once, with the slots your `AdsConstant` has keys for:

```kotlin
object AdPlacements {
    val gallery = Placement.banner("gallery", unit = { AdsConstant.galleryBannerAd }, show = { AdsConstant.showGalleryBannerAd })
    val lang = Placement.native(
        "lang", NativeSize.SMALL, unit = { AdsConstant.languageSmallNativeAd }, show = { AdsConstant.showLanguageNativeAd },
        moreApps = MoreAppsKeys.language,
    )
    val exit = Placement.native(
        "exit", NativeSize.MEDIUM, unit = { AdsConstant.nativeExitDialogAds }, show = { AdsConstant.showAdsExitDialog },
        moreApps = MoreAppsKeys.native,
    )
}
```

**Add a slot** (a native in the editor):

1. Its keys in `AdsConstant`:
   ```kotlin
   var editorNativeAd by remoteAdUnit(test = TestAdIds.native, live = "")
   var showEditorNativeAd by remoteString("yes")
   ```
2. Its line in `AdPlacements.kt`:
   ```kotlin
   val editor = Placement.native("editor", NativeSize.SMALL, unit = { AdsConstant.editorNativeAd }, show = { AdsConstant.showEditorNativeAd })
   ```
3. A `FrameLayout` in the screen's layout, and the call:
   ```kotlin
   Ads.native(this, AdPlacements.editor, binding.flNative)
   ```
4. `artisan make:ads` again: it adds the slot's events to event.md.

- The name is short and snake_case, 14 characters at most: every event starts with it (`editor_native_show`).
- `unit` and `show` are read when the ad shows, so a Remote Config change applies on the next show.
- `show` defaults to `"yes"` (always on).

## The calls

| Call | Does |
|---|---|
| `Ads.banner(this, AdPlacements.main, container)` | the banner: adaptive, as wide as the slot |
| `Ads.native(this, AdPlacements.exit, container)` | the native, in its size's layout |
| `Ads.inter(this, "editor_export") { next() }` | the interstitial if the pacing allows it, then `next()` (always, once) |
| `Ads.interThenFinish(this, "preview_back")` | back: the interstitial, then `finish()` once it closes |
| `Ads.splash(this) { goNext() }` | the splash ad, then `goNext()` (always, once) |
| `Ads.noAppOpen()` | skip the next app-open ad: before share, camera, a browser |
| `Ads.interReady` | an interstitial is loaded |

- `this` is the Activity, or a Fragment's `viewLifecycleOwner`: the ad is destroyed with it.
- The container is a `FrameLayout`. It shows a shimmer while the ad loads and hides when nothing shows.
- `onResult = { source -> }` (banner, native) tells you `GOOGLE`, `MORE_APPS` or `NONE`.

## Every placement follows one rule

::: details The rule, and the More Apps keys, as tables
| `Ads.enabled` | `onlyShowMoreApp...` | `show...` | Google ad | Result |
|---|---|---|---|---|
| `false` | any | any | not loaded | hidden (premium) |
| `true` | `"yes"` (and the feed has apps) | any | not loaded | **More Apps** (forced) |
| `true` | `"no"` | `"yes"` | loads | **Google ad** |
| `true` | `"no"` | `"yes"` | fails, `showMoreApp...` = `"yes"` | **More Apps** (fallback) |
| `true` | `"no"` | `"yes"` | fails, `showMoreApp...` = `"no"` | hidden |
| `true` | `"no"` | `"no"` | not loaded | hidden |

**More Apps keys.** Each kind of placement has its own pair, so the console controls them separately.
`showMoreApp...` = More Apps when the Google ad fails; `onlyShowMoreApp...` = always More Apps:

| Pair | In `Placement` | Used by |
|---|---|---|
| `showMoreAppBanner` / `onlyShowMoreAppBanner` | `MoreAppsKeys.banner` | every banner (the default) |
| `showMoreAppNativeBanner` / `onlyShowMoreAppNativeBanner` | `MoreAppsKeys.nativeBanner` | every native (the default) |
| `showMoreAppNative` / `onlyShowMoreAppNative` | `MoreAppsKeys.native` | the exit dialog: `moreApps = MoreAppsKeys.native` |
| `showMoreAppLanguage` / `onlyShowMoreAppLanguage` | `MoreAppsKeys.language` | the language screen: `moreApps = MoreAppsKeys.language` |

One screen on its own pair: `moreApps = MoreAppsKeys({ AdsConstant.showMoreAppHome }, { AdsConstant.onlyShowMoreAppHome })`.

An `AdsConstant` from 0.21 or older has one shared `showMoreAppNBanner` pair. `artisan make:ads` adds the new pairs,
and they read the old key from the console until you set theirs (`legacyKeys`).
:::

## Native sizes

::: details The four sizes
| `NativeSize` | Layout | View |
|---|---|---|
| `SMALL` | `native_small` | icon, title, text and button in one row: a native banner |
| `MEDIUM` | `native_medium` | the head row, a 120dp media view, a button |
| `BIG` | `native_big` | the head row, a 180dp media view, a button |
| `FULL` | `native_full` | fills the container, the media takes the space left: give the container `match_parent` height |

Each size has a shimmer (`shimmer_native_<size>`) and a More Apps twin (`more_apps_<size>`).
:::

## The look

- **Colors:** `setColors(AdColors(background, title, body, accent, accentText, shimmer, ...))`, plain colour ints,
  and `setDarkColors(...)` for night mode. With `make:app`, `setColors { }` reads them from the theme (`themeColor(ThemeR.attr.appPrimary)`, ...): see [Theme](#/basics/theme). The card is `appAdCard`, a step off the background.
- **Texts:** `setTexts(AdTexts(badge, install, loading, tapToExit, noAppFound))`: string ids from the app, so the
  app's languages apply. `make:app` adds them (`ads_install`, ...) to `strings.xml` in 12 languages. The tag,
  `ads_badge`, always reads "Ad" (`translatable="false"`), whatever the language.
- **The layouts:** a rounded icon (`Ads.IconShape`), the "Ad" tag beside the title, the text, and a button with 16dp
  corners (`ads_button`, natives and More Apps cards alike): in one 60dp row for SMALL, over the media for MEDIUM,
  BIG and FULL. In SMALL the button sits 20dp in from the edge, clear of Google's "i" (AdChoices) in the corner. In the exit sheet the media is shortened to
  `ads_exit_media_height` (110dp), so the sheet stays compact.
- **A whole layout:** copy it from this module's `res/layout` into the app with the same name and change it. The
  app's copy wins. make:app does this already for `native_*`, `shimmer_native_*` and `more_apps_*`, with
  `values/ads_overrides.xml` for the shapes: restyle those files in `app/src/main/res`. Keep the ids:
  `ads_headline`, `ads_body`, `ads_icon`, `ads_cta`, `ads_media`, `ads_badge` (Google), `ads_more_name`,
  `ads_more_text`, `ads_more_icon`, `ads_more_image`, `ads_more_install`, `ads_more_badge` (More Apps),
  `ads_shimmer_media` (the shimmer's media block).

## Interstitial

```kotlin
Ads.inter(this, "editor_export") { start<PreviewActivity>() }   // next step: always runs, once
Ads.interThenFinish(this, "preview_back")                            // in onBackPressed / the back callback
```

| Key | Effect |
|---|---|
| `interstitialAds` | the ad unit |
| `googleInterMaxInterAdsShow` | at most this many per session |
| `googleInterGapBetweenTwoInter` | this many calls skipped between two ads |
| `googleInterCountDownTimer` | no ad for this long (ms) after one closes (`force = true` ignores it, and the gap) |

The short "Loading ad" screen before the ad is a local switch, not a key: `AdsConfig.INTER_WAIT_LOADER` (`false` by
default) and `AdsConfig.INTER_WAIT_MILLIS` (1000 by default, 5000 at most).

The ad is preloaded after Remote Config answers, and again after each one.

## App open and splash

- **App open:** shows when the app comes back to the front. It's skipped:
  - on the `noAppOpenOn` activities;
  - while another full-screen ad shows;
  - right after an ad or More Apps click, or `Ads.noAppOpen()`.
  - It loads for the first time when `Ads.loadAppOpen()` runs (MainActivity's `onCreate`), never during the splash,
    so it doesn't compete with the splash ad.
- **Splash:** `Ads.splash(this) { goNext() }`. `onAd = { showing -> }` tells when the ad covers the splash and
  when it's gone, so a progress bar can hold while it's up.
  - It shows `splashAppOpenAd` if `showSplashAppOpenAd` = `"yes"`, waiting at most 8 s.
  - With `onlineSplashAppOpen` = `"yes"`, it first waits for Remote Config, so the console's unit and switch apply.

## Premium

`.setEnabled { !Premium.active }` in the setup. It's read before every ad: when it's `false`, slots hide, interstitials skip
(`<screen>_inter_skip` with `reason = premium`, and `next()` still runs), the splash goes straight on, and no app-open ad shows.

## More Apps

- **The feed:** `POST <moreAppUrl>index.php` with `account_name = moreAccountName`.
  - It runs after Remote Config answers, and again if the URL or account changes in the console.
  - This app is left out of the list, and each placement takes the next app in turn.
- **On click:** it opens `app_link` and skips the next app-open ad.
- **Plain HTTP:** `moreAppUrl` over `http://` needs a network security config entry in the app. `https://` doesn't.

## Events

::: details Every event name
Every ad event reads `<where>_<ad>_<what>`:

| Ad | Where | What happened |
|---|---|---|
| `banner`, `native` | the placement (`main`, `lang`, `exit`) | `load` → `success` or `fail`, then `show`, `click` |
| `inter`, `appopen` | the screen (`language`, `main`, `splash`) | `load` → `success` or `fail`, `show` → `dismiss`, `click`, `skip` (inter) |

Examples: `lang_native_success`, `main_native_show`, `language_inter_dismiss`, `main_appopen_load`,
`splash_appopen_show`.

- **The screen name** comes from `BaseActivity`. By default it's the class name, snake_case, without
  `Activity` (`LanguageActivity` → `language`). A screen can set its own:
  `override val screenConfig get() = super.screenConfig.copy(screenName = "editor")`. Any other Activity can
  implement `AdScreen`. At most 13 characters, so every name stays under 30.
- **Loads:** an interstitial or app-open load (also the reload after a show) carries the screen it started on.
  Its `success` / `fail` carry the same screen, even when they arrive later.
- **`fail`** is one event. Its `stage` (load / show) and `error` say what went wrong.
- **Bundles:** banners and natives carry `size`. Inter events carry `from` (the place you passed to
  `Ads.inter`), and `skip` carries `reason`.
- **Preload:** `<placement>_native_preload`. Its result is `_success` / `_fail` with `source = preload`.
  `_native_show` then carries `source = preload` and `wait` (cached: it was ready / joined: still loading).
- **The splash ad** is the splash screen's app-open: `splash_appopen_load / _success / _fail / _show /
  _dismiss / _timeout`, and `splash_offline`.
- `_show` fires once per ad. A cached ad (or More Apps card) that comes back after a recreate logs nothing again.
- `admob_init` (was `ads_init`) when the SDK is ready. Unchanged: `<placement>_more_show / _more_click`, `more_apps_*`, `exit_dlg_*`, `gdpr_*`.
- `artisan make:ads` writes every row to event.md: one section per placement group, one per screen
  (`LanguageActivity ads`), and the module's own. On an older event.md it first removes the old names
  (`_nat_*`, `_ok`, `inter_*`, `appopen_*`, `splash_ad_*`, `ads_init`). `check:events` knows them all.
- `Ads.events = { name, params -> }` gets each one after Firebase: for your own analytics or a test log.
:::

## Updating the module

::: details What an update changes, and notes for older versions
Run `artisan make:ads` again in a project that has it:

- the files artisan wrote are replaced, unless you changed them: then the new version goes next to yours (`.new`);
- the layouts, colors and strings you changed stay as they are;
- `AdPlacements.kt` and `AdsConstant` stay yours: `AdsConstant` only gets the keys it lacks;
- event.md gets the rows of new placements.

**From 0.24.0 (0.24.1):**

- Ad events are `<where>_<ad>_<what>`: placements for banners and natives (`lang_native_show`), the screen for
  interstitials and app open (`language_inter_show`, `main_appopen_load`). event.md gets the new rows and loses
  `_nat_*`, `inter_*`, `splash_ad_*` and `ads_init` (now `admob_init`). Rename them in your Firebase reports.
- The wait loader is `AdsConfig.INTER_WAIT_LOADER` / `INTER_WAIT_MILLIS`, no longer a Remote Config key: `make:ads`
  and `make:firebase` move your values.
- `AdsConfig.TEST_IDS` picks Google's test units; `AdsConstant` reads them from `TestAdIds`.

**From 0.21–0.23 (0.24):** the layouts lost their `ads_` prefix: `ads_native_small` is `native_small`,
`ads_native_small_shimmer` is `shimmer_native_small`, `ads_more_*` is `more_apps_*`, and `ads_exit_sheet`,
`ads_inter_wait_loader` and `ads_banner_*shimmer` are `exit_sheet`, `inter_loader` and `banner_shimmer(_rect)`. An
old layout you didn't change is removed. One you restyled stays, with a note saying where to move your changes. An
override in the app with an old name gets a note too: rename it so it still wins.

Other fixes from the reference app: no app-open ad after the screen was only turned off or locked; no splash ad while
a force update is on; banners stay left-to-right in RTL languages; on Android 8.0 the exit sheet's navigation bar
gets a dark scrim.

**From 0.21:** the old calls still compile, marked deprecated (Android Studio offers the replacement):

| Old | New |
|---|---|
| `BannerAds.show(this, "main", fl, AdsConstant.mainBannerAd, AdsConstant.showMainBannerAd)` | a line in `AdPlacements.kt`, then `Ads.banner(this, AdPlacements.main, fl)` |
| `NativeAds.show(this, "exit", fl, unit, show, big = true)` | `Ads.native(this, AdPlacements.exit, fl)` |
| `Interstitial.show(this, "x") { next() }` | `Ads.inter(this, "x") { next() }` |
| `Interstitial.show(this, "back") { finish() }` | `Ads.interThenFinish(this, "back")` |
| `SplashAd.show(this) { goNext() }` | `Ads.splash(this) { goNext() }` |
| `Ads.init(this, excluded = list)` | `Ads.init(this, noAppOpenOn = list)` |
| `Ads.suppressAppOpen()` | `Ads.noAppOpen()` |
| `NativeAds.Style`, `MoreAppsViews.accent` | the colors `ads_*` in the app's `res/values` |
:::

## Rules

- Ads code lives here. A screen makes one call per placement and doesn't copy load or fallback code.
- Test ids until release. Never click your own live ads.
- A new format goes in its own folder here (e.g. `rewarded/`), following the same rule and events, with its call in
  `Ads.kt`.

## Remove it

```sh
artisan purge ads
```

It removes the module, its include and dependency lines, the catalog entries nothing else uses (the shimmer
included) and its events in event.md, the placements' too. Calls you added (`Ads.banner(...)`) stop it, with each
`file:line` listed. See [purge](#/commands/tools).
