# Ads

::: demo
A banner under the gallery, a native in the editor, an interstitial before the preview: two keys, one line and one call each. Built in [step 3](#/build/ads).
:::

::: picture
A video has a spot for an ad. The creator picks where it goes. Somebody else picks the ad. And when there's no ad today, the video
just plays on.
:::

That's all a screen should know about ads. The spot is a **placement**. What's in it is work: a shimmer while it loads, a
fallback when it fails, a switch in the console, an event for each step, a clean-up when the screen closes.
`:core:integration:ads` does that work once, for every screen. It covers banner, native, interstitial, app open and splash ads, plus
**More Apps**: your own apps, shown where a Google ad didn't come. It uses Google Mobile Ads (the next-gen SDK) and stands
on the [Firebase module](#/integrations/firebase), so every ad unit is a key the console can change, and every ad logs an
event.

`make:app` writes it. In an app you already have, `artisan make:ads` creates it, once the Firebase module is there.

## The command to remember

The spots, and the work behind them, are one command:

```live
make:ads
```

After that, a new ad is a line in `AdPlacements.kt` and one call in the screen.

## How it connects

```story in order
You name the place | One line: its unit and its switch. | AdPlacements.kt
A screen makes one call | That's all it knows about ads. | Ads.native(this, AdPlacements.main, binding.mainNative)
A shimmer holds the space | So nothing jumps when the ad lands. | shimmer
The ad arrives, in your colours | Light and dark. | setColors { }
No ad today? | Your own apps show there instead. If there are none, the space closes. | More Apps
```

## What you write

Each part of an ad has one place, and you only touch four:

| Where | What | Once |
|---|---|---|
| `Application.onCreate()` | `Ads.setAppId(...).setColors(...).setTexts(...).init(this)` (or `Bootstrap`, with `make:app`) | Per app |
| `AdsConstant` | A unit and a switch for each slot | Per slot |
| `AdPlacements.kt` | One line per slot: its name, unit, switch | Per slot |
| The screen | One call: `Ads.banner(this, AdPlacements.main, binding.flBanner)` | Per slot |

Everything else is in the module. To see how much that is, here's a native ad the way most apps write it, in every screen
that shows one:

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

And here it is with a placement:

```kotlin
Ads.native(this, AdPlacements.editor, binding.flNative)
```

The shimmer, the fallback, the events and the clean-up are still there. They're in the module, in the folder with their
name:

```tree
com.demo.photocraft.ads
├── Ads.kt                 Every call: set...() then init, banner, native, inter, interThenFinish, splash, consent, noAppOpen
├── AdPlacements.kt        YOUR placements, one line each (artisan never changes it)
├── Placement.kt           Placement.banner(...) / Placement.native(...), MoreAppsKeys
├── banner/ nativead/      The banner and native pipelines (NativeSize lives in nativead/)
├── inter/Interstitial.kt  Pacing (max / gap / cooldown), the wait loader
├── appopen/               The app-open ad on resume, the splash ad
├── moreapps/              The More Apps feed (moreAppUrl + moreAccountName) and its views
├── exit/ExitAdDialog.kt   The exit sheet: ExitAdDialog.attach(this) on the main screen
├── gdpr/                  GDPR consent (UMP): asked before the first ad where it applies
└── actions/AppActions.kt  Share, rate, privacy policy, feedback, privacy options
```

The layouts are in `res/layout`: `native_<size>`, `shimmer_native_<size>`, `more_apps_<size>`, `more_apps_banner`,
`banner_shimmer`, `banner_shimmer_rect`, `inter_loader`, `exit_sheet`. Colours and texts come from the app:
`setColors(AdColors(...))`, `setTexts(AdTexts(...))`.

## Set up (once)

`artisan make:app` writes all of this for you, through [Bootstrap](#/architecture/lifecycle). In an app of your own, it goes
in the Application, and the order matters: Firebase first, because Remote Config holds the ad keys.

```kotlin
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Analytics.setIcon(R.mipmap.ic_launcher).init(this)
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

The app id, the colours and the texts are required. The rest is there when you need it.

You'll build a hundred times before you ship, and clicking your own live ads can get an account closed. So `AdsConstant.APP_ID` is `AdsConfig.APP_ID`: the test id in a QA build, `AdsConfig.APP_ID_LIVE` when `LIVE_ADS = true`. The manifest gets the same id through `${admobAppId}`. Each ad unit has a `test =` and a `live =` id.

## Placements: `AdPlacements.kt`

Where does the app show ads? Open one file and you can see all of them. `make:ads` writes it once, with the slots your
`AdsConstant` has keys for, and never changes it after that:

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

Say the editor should show a native ad too. That's four small steps, from the key to the screen:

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

The placement knows everything about the ad, so a screen has very little left to say. These are all the calls there are:

| Call | Does |
|---|---|
| `Ads.banner(this, AdPlacements.main, container)` | The banner: adaptive, as wide as the slot |
| `Ads.native(this, AdPlacements.exit, container)` | The native, in its size's layout |
| `Ads.inter(this, "editor_export") { next() }` | The interstitial if the pacing allows it, then `next()` (always, once) |
| `Ads.interThenFinish(this, "preview_back")` | Back: the interstitial, then `finish()` once it closes |
| `Ads.splash(this) { goNext() }` | The splash ad, then `goNext()` (always, once) |
| `Ads.noAppOpen()` | Skip the next app-open ad: before share, camera, a browser |
| `Ads.interReady` | An interstitial is loaded |

- `this` is the Activity, or a Fragment's `viewLifecycleOwner`: the ad is destroyed with it.
- The container is a `FrameLayout`. It shows a shimmer while the ad loads and hides when nothing shows.
- `onResult = { source -> }` (banner, native) tells you `GOOGLE`, `MORE_APPS` or `NONE`.

::: agent
The next ad is the same three steps, on another screen:

```sh
artisan prompt editor "add a native ad at the bottom"
```
:::

## Every placement follows one rule

Premium user, More Apps forced, switch off, Google ad failed: which one wins? It's the same order for every placement, so you
only learn it once.

::: details The rule, and the More Apps keys, as tables
| `Ads.enabled` | `onlyShowMoreApp...` | `show...` | Google ad | Result |
|---|---|---|---|---|
| `false` | Any | Any | Not loaded | Hidden (premium) |
| `true` | `"yes"` (and the feed has apps) | Any | Not loaded | **More Apps** (forced) |
| `true` | `"no"` | `"yes"` | Loads | **Google ad** |
| `true` | `"no"` | `"yes"` | Fails, `showMoreApp...` = `"yes"` | **More Apps** (fallback) |
| `true` | `"no"` | `"yes"` | Fails, `showMoreApp...` = `"no"` | Hidden |
| `true` | `"no"` | `"no"` | Not loaded | Hidden |

**More Apps keys.** Each kind of placement has its own pair, so the console controls them separately.
`showMoreApp...` = More Apps when the Google ad fails; `onlyShowMoreApp...` = always More Apps:

| Pair | In `Placement` | Used by |
|---|---|---|
| `showMoreAppBanner` / `onlyShowMoreAppBanner` | `MoreAppsKeys.banner` | Every banner (the default) |
| `showMoreAppNativeBanner` / `onlyShowMoreAppNativeBanner` | `MoreAppsKeys.nativeBanner` | Every native (the default) |
| `showMoreAppNative` / `onlyShowMoreAppNative` | `MoreAppsKeys.native` | The exit dialog: `moreApps = MoreAppsKeys.native` |
| `showMoreAppLanguage` / `onlyShowMoreAppLanguage` | `MoreAppsKeys.language` | The language screen: `moreApps = MoreAppsKeys.language` |

One screen on its own pair: `moreApps = MoreAppsKeys({ AdsConstant.showMoreAppHome }, { AdsConstant.onlyShowMoreAppHome })`.

An `AdsConstant` from 0.21 or older has one shared `showMoreAppNBanner` pair. `artisan make:ads` adds the new pairs,
and they read the old key from the console until you set theirs (`legacyKeys`).
:::

## Native sizes

A native in a list and a native on an exit sheet need different room. You pick the size in the placement, and the shimmer
always matches it.

::: details The four sizes
| `NativeSize` | Layout | View |
|---|---|---|
| `SMALL` | `native_small` | Icon, title, text and button in one row: a native banner |
| `MEDIUM` | `native_medium` | The head row, a 120dp media view, a button |
| `BIG` | `native_big` | The head row, a 180dp media view, a button |
| `FULL` | `native_full` | Fills the container, the media takes the space left: give the container `match_parent` height |

Each size has a shimmer (`shimmer_native_<size>`) and a More Apps twin (`more_apps_<size>`).
:::

## The look

An ad that looks like it came from another app makes yours look cheap. So the cards wear your colours and speak your
languages, and you can go as far as replacing a layout:

- **Colors:** `setColors(AdColors(background, title, body, accent, accentText, shimmer, ...))`, plain colour ints,
  and `setDarkColors(...)` for night mode. With `make:app`, `setColors { }` reads them from the theme (`themeColor(ThemeR.attr.appPrimary)`, ...): see [Theme](#/basics/theme). The card is `appAdCard`, a step off the background.
- **Texts:** `setTexts(AdTexts(badge, install, loading, tapToExit, noAppFound))`: string ids from the app, so the
  app's languages apply. `make:app` adds them (`ads_install`, ...) to `strings.xml` in 12 languages. The tag,
  `ads_badge`, always reads "Ad" (`translatable="false"`), whatever the language.
- **The layouts:** a rounded icon (`Ads.IconShape`), the "Ad" tag beside the title, the text, and a button with 16dp
  corners (`ads_button`, natives and More Apps cards alike): in one 60dp row for SMALL, over the media for MEDIUM,
  BIG and FULL. The right 20dp stay free, clear of Google's "i" (AdChoices) in the corner. In the exit sheet the media is shortened to
  `ads_exit_media_height` (110dp), so the sheet stays compact.
- **A missing picture:** an ad without an icon or image, or with one that can't be loaded, hides that view. No empty space is left.
- **Arabic, Urdu and other right-to-left languages:** the natives, their shimmers and the More Apps views mirror with the app: the icon on the right, the
  button on the left. Google's "i" stays at the top right in every language. `ads_direction` (`values/` and `values-ldrtl/`) decides it, from the language of
  the screen. In a native layout of your own keep three things: the `NativeAdView` stays `ltr`, the first view in it has
  `android:layoutDirection="@integer/ads_direction"`, and the right 20dp are free (`paddingRight`, not `paddingEnd`).
- **A whole layout:** copy it from this module's `res/layout` into the app with the same name and change it. The
  app's copy wins. make:app does this already for `native_*`, `shimmer_native_*` and `more_apps_*`, with
  `values/ads_overrides.xml` for the shapes: restyle those files in `app/src/main/res`. Keep the ids:
  `ads_headline`, `ads_body`, `ads_icon`, `ads_cta`, `ads_media`, `ads_badge` (Google), `ads_more_name`,
  `ads_more_text`, `ads_more_icon`, `ads_more_image`, `ads_more_install`, `ads_more_badge` (More Apps),
  `ads_shimmer_media` (the shimmer's media block).

## Interstitial

An interstitial sits between a tap and what the user wanted, so the next step must happen whatever the ad does. That's why
you hand it over in the braces: it always runs, once, whether an ad showed or not.

```kotlin
Ads.inter(this, "editor_export") { start<PreviewActivity>() }
Ads.interThenFinish(this, "preview_back")
```

The second one is for the back button: the ad, then `finish()`. Show one on every tap and people leave, so the console sets the
pace:

| Key | Effect |
|---|---|
| `interstitialAds` | The ad unit |
| `googleInterMaxInterAdsShow` | At most this many per session |
| `googleInterGapBetweenTwoInter` | This many calls skipped between two ads |
| `googleInterCountDownTimer` | No ad for this long (ms) after one closes (`force = true` ignores it, and the gap) |

The short "Loading ad" screen before the ad is a local switch, not a key: `AdsConfig.INTER_WAIT_LOADER` (`false` by
default) and `AdsConfig.INTER_WAIT_MILLIS` (1000 by default, 5000 at most).

The ad is preloaded after Remote Config answers, and again after each one.

## App open and splash

These two aren't tied to a tap. They cover the app as it opens, so most of the work is knowing when to stay away:

- **App open:** shows when the app comes back to the front. It's skipped:
  - On the `noAppOpenOn` activities;
  - While another full-screen ad shows;
  - Right after an ad or More Apps click, or `Ads.noAppOpen()`.
  - It loads for the first time when `Ads.loadAppOpen()` runs (MainActivity's `onCreate`), never during the splash,
    so it doesn't compete with the splash ad.
- **Splash:** `Ads.splash(this) { goNext() }`. `onAd = { showing -> }` tells when the ad covers the splash and
  when it's gone, so a progress bar can hold while it's up.
  - It shows `splashAppOpenAd` if `showSplashAppOpenAd` = `"yes"`, waiting at most 8 s.
  - With `onlineSplashAppOpen` = `"yes"`, it first waits for Remote Config, so the console's unit and switch apply.

## Premium

Someone paid to see no ads. You don't have to find every call: put `.setEnabled { !Premium.active }` in the setup. It's read before every ad: when it's `false`, slots hide, interstitials skip
(`<screen>_inter_skip` with `reason = premium`, and `next()` still runs), the splash goes straight on, and no app-open ad shows.

## More Apps

When Google has no ad to show, the space can still work for you. More Apps fills it with your other apps, from a list on your
own server:

- **The feed:** `POST <moreAppUrl>index.php` with `account_name = moreAccountName`.
  - It runs after Remote Config answers, and again if the URL or account changes in the console.
  - This app is left out of the list, and each placement takes the next app in turn.
- **On click:** it opens `app_link` and skips the next app-open ad.
- **Plain HTTP:** `moreAppUrl` over `http://` needs a network security config entry in the app. `https://` doesn't.

## Events

An ad you can't measure is a guess. The module logs every step of every ad, and `make:ads` writes the rows to `event.md` for you.

::: details Every event name
Every ad event reads `<where>_<ad>_<what>`:

| Ad | Where | What happened |
|---|---|---|
| `banner`, `native` | The placement (`main`, `lang`, `exit`) | `load` → `success` or `fail`, then `show`, `click` |
| `inter`, `appopen` | The screen (`language`, `main`, `splash`) | `load` → `success` or `fail`, `show` → `dismiss`, `click`, `skip` (inter) |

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

A new version of the module shouldn't cost you the layouts you restyled. Updating is the same command as installing, and it
keeps what's yours.

::: details What an update changes, and notes for older versions
Run `artisan make:ads` again in a project that has it:

- The files artisan wrote are replaced, unless you changed them: then the new version goes next to yours (`.new`);
- The layouts, colors and strings you changed stay as they are;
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
| `BannerAds.show(this, "main", fl, AdsConstant.mainBannerAd, AdsConstant.showMainBannerAd)` | A line in `AdPlacements.kt`, then `Ads.banner(this, AdPlacements.main, fl)` |
| `NativeAds.show(this, "exit", fl, unit, show, big = true)` | `Ads.native(this, AdPlacements.exit, fl)` |
| `Interstitial.show(this, "x") { next() }` | `Ads.inter(this, "x") { next() }` |
| `Interstitial.show(this, "back") { finish() }` | `Ads.interThenFinish(this, "back")` |
| `SplashAd.show(this) { goNext() }` | `Ads.splash(this) { goNext() }` |
| `Ads.init(this, excluded = list)` | `Ads.init(this, noAppOpenOn = list)` |
| `Ads.suppressAppOpen()` | `Ads.noAppOpen()` |
| `NativeAds.Style`, `MoreAppsViews.accent` | The colors `ads_*` in the app's `res/values` |
:::

## Rules

- Ads code lives here. A screen makes one call per placement and doesn't copy load or fallback code.
- Test ids until release. Never click your own live ads.
- A new format goes in its own folder here (e.g. `rewarded/`), following the same rule and events, with its call in
  `Ads.kt`.

## What it affects

Some changes here stay in one slot. Others reach every ad in the app, or an app that's already out:

| You change | It also changes | Look at it with |
|---|---|---|
| `AppConfig.LIVE_ADS` | Every ad unit and the app id. With `false`, the console can't change a unit | `artisan config:show` |
| `AdsConfig.ADS_ENABLED` to `false` | Everything in this module: no ads, no consent form, no More Apps, and the splash goes straight on | `artisan config:show ads` |
| A placement's `name` | All its events. Firebase counts from zero under the new name, and the old rows stay in `event.md` | `artisan check:events` |
| A placement's `size` | Its shimmer and its More Apps card too | `artisan list:placements` |
| The name of a key in `AdsConstant` | The console's old value no longer arrives, until you add the new key there or the old name to `legacyKeys` | `artisan list:keys` |
| A `show...` key in the console | That slot for your users, in the version they already have | `artisan list:placements` |
| `googleInter...`, the pacing | Every interstitial: they share one count | `artisan app:logcat GlobalFirebaseEventNameTag` |
| `native_small.xml` in your app | Every `SMALL` native, not only the one you looked at | `artisan list:placements` |
| `primary` in [the theme](#/basics/theme#what-it-affects) | The button on every ad, in both modes | `artisan app:dark on` |

An ad is missing, and none of this explains it? [Ask the phone](#/recipes/troubleshooting#an-ad-doesnt-show).

## From here

The units and switches are [Remote Config](#/integrations/remote-config) keys, the cards wear your
[theme](#/basics/theme), and the live ids go in when you [ship a release](#/recipes/release).

## Remove it

```sh
artisan purge ads
```

It removes the module, its include and dependency lines, the catalog entries nothing else uses (the shimmer
included) and its events in event.md, the placements' too. Calls you added (`Ads.banner(...)`) stop it, with each
`file:line` listed. See [purge](#/commands/tools).
