# Ads: the full guide

`artisan make:ads` gives an app one module for every ad format: banner, native (four sizes), interstitial, app open,
and the splash ad. Each slot falls back to your own **More Apps** ad when the Google ad fails. Every ad unit and
switch is a Remote Config key, so the Firebase console decides what shows without a new release.

This guide follows the same app as the [Firebase guide](#/generators/firebase): **NotesDemo**, package
`com.demo.notes`, now with a `SplashActivity`, a `MainActivity` (a banner), a `SettingsActivity` (a native ad), an
editor (an interstitial when it closes), and an exit dialog (a medium native). Every output below is real.

::: tip What you'll have at the end
- A splash ad, an app-open ad when the user comes back, banners, natives, and paced interstitials.
- Every slot declared once, in `AdPlacements.kt`, and shown with one call: `Ads.banner(this, AdPlacements.main, binding.flBanner)`.
- A shimmer while each slot loads; the slot hides itself when nothing shows.
- Every slot on or off from the console, with More Apps as the fallback, and a premium switch for the whole app.
- Events for every load, show, fail and click, added to event.md for you.
- Test ads in QA builds, live ads in the release, from one switch.
:::

## 1. Before you start

The [Firebase module](#/generators/firebase): the ads read their keys from its `AdsConstant`, log events through it,
and take the app id from its `DebugConfig`. If it's missing, `make:ads` offers to create it first.

## 2. Run it

```sh
artisan make:ads
```

It asks which UI you use, with your current setup pre-selected (`--ui views|compose|both` skips the question):

```text
Ad UI for this project (detected: views; 1 = recommended)
  1  views     XML views only (AdView / NativeAdView in a FrameLayout)
  2  both      XML views + Compose wrappers
  3  compose   Compose wrappers (+ the views they use)
```

```text
Fetching the latest versions (ads SDK, lifecycle)...
== make:ads: :core:ads ==
File                                                              What
core/ads/build.gradle.kts                                         created
core/ads/README.md                                                created
core/ads/src/main/AndroidManifest.xml                             created
core/ads/.gitignore                                               created
core/ads/src/main/java/com/demo/notes/ads/Ads.kt                  created
core/ads/src/main/java/com/demo/notes/ads/Placement.kt            created
core/ads/src/main/java/com/demo/notes/ads/moreapps/MoreApps.kt    created
core/ads/src/main/java/com/demo/notes/ads/moreapps/MoreAppsViews.kt   created
core/ads/src/main/java/com/demo/notes/ads/banner/BannerAds.kt     created
core/ads/src/main/java/com/demo/notes/ads/nativead/NativeAds.kt   created
core/ads/src/main/java/com/demo/notes/ads/inter/Interstitial.kt   created
core/ads/src/main/java/com/demo/notes/ads/appopen/AppOpenAds.kt   created
core/ads/src/main/java/com/demo/notes/ads/appopen/SplashAd.kt     created
core/ads/src/main/res/values/ads_colors.xml                       created
core/ads/src/main/res/values/ads_strings.xml                      created
  (19 more under core/ads/src/main/res: drawables, layouts, shimmers)
core/ads/src/main/java/com/demo/notes/ads/AdPlacements.kt         created
settings.gradle.kts                                               changed
app/build.gradle.kts                                              changed
app/src/main/AndroidManifest.xml                                  changed
gradle/libs.versions.toml                                         changed
Code in com.demo.notes.ads: Ads.kt (every call), AdPlacements.kt (your placements), banner/ nativead/ inter/ appopen/ moreapps/; layouts in res/layout (ads_*)
  implementation(project(":core:ads")) added to :app
Still to do (once):
  1. In Application.onCreate(), after Analytics.init(this):  Ads.init(this, noAppOpenOn = listOf(SplashActivity::class.java))   (import com.demo.notes.ads.Ads)
  2. Splash: Ads.splash(this) { goNext() }.  Each slot: a line in AdPlacements.kt, then Ads.banner(this, AdPlacements.main, binding.flBanner) / Ads.native(...) / Ads.inter(this, "from") { }
  3. Before a release: your ids in DebugConfig.ADMOB_APP_ID_LIVE and each live = "" in AdsConstant, then DebugConfig.ENABLE_EVENT_BOX = false and ENABLE_LIVE_AD = true.
  How to use it all: core/ads/README.md
```

Then it checks the app still builds (`--no-verify` skips it). A library that needs a newer compileSdk than the app
has steps down to the newest version that fits.

## 3. What changed in your project

**`settings.gradle.kts`**: `include(":core:ads")`. **`app/build.gradle.kts`**: `implementation(project(":core:ads"))`.

**`gradle/libs.versions.toml`**: the latest Google Mobile Ads SDK (the next-gen one), lifecycle, and the shimmer:

```toml
ads-mobile-sdk = { module = "com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk", version = "1.7.0" }
androidx-lifecycle-process = { module = "androidx.lifecycle:lifecycle-process", version = "2.11.1" }
facebook-shimmer = { module = "com.facebook.shimmer:shimmer", version = "0.5.0" }
```

**`AndroidManifest.xml`**: the AdMob app id, from `DebugConfig` through Gradle. Never put a literal id here:

```xml
<!-- AdMob app id: DebugConfig.ADMOB_APP_ID_TEST / _LIVE (debug_config.gradle) -->
<meta-data
    android:name="com.google.android.gms.ads.APPLICATION_ID"
    android:value="${admobAppId}" />
```

**`AdsConstant.kt`** (in the Firebase module) already has the keys every app uses, with Google's test ids:

| Placement | Ad unit | Switch |
|---|---|---|
| Splash | `splashAppOpenAd` | `showSplashAppOpenAd`, `onlineSplashAppOpen` |
| App open on resume | `googleAppOpen` | (on with `Ads.init`) |
| Interstitial | `interstitialAds` | pacing: `googleInterMaxInterAdsShow`, `googleInterGapBetweenTwoInter`, `googleInterCountDownTimer`; `interWaitLoader` |
| Language screen | `langBigNativeBanner`, `languageSmallNativeAd` | `showBigNativeLanguage`, `showLanguageNativeAd` |
| Exit dialog | `nativeExitDialogAds` | `showAdsExitDialog` |
| Banner (sample) | `mainBannerAd` | `showMainBannerAd` |
| More Apps | the feed: `moreAppUrl`, `moreAccountName` | one pair per kind: Banner, NativeBanner (natives), Native (exit dialog), Language (step "More Apps keys") |

An older `AdsConstant` gets the keys it lacks, at its end, in a `// region ➕ Added by make:ads` block.

## 4. The module you got

```text
core/ads/src/main/java/com/demo/notes/ads/
├── Ads.kt                    every call: init, banner, native, inter, interThenFinish, splash, noAppOpen, enabled
├── AdPlacements.kt           YOUR slots, one line each (artisan never changes it)
├── Placement.kt              Placement.banner(...), Placement.native(...), MoreAppsKeys
├── banner/ nativead/         the banner and native pipelines; NativeSize
├── inter/Interstitial.kt     pacing, the wait loader
├── appopen/                  the app-open ad on resume, the splash ad
├── moreapps/                 the More Apps feed and its views
└── compose/AdsCompose.kt     BannerAd(placement), NativeAd(placement)   (with --ui compose or both)
core/ads/src/main/res/        ads_native_<size>, ..._shimmer, ads_more_<size>, ads_colors, ads_strings
```

`AdPlacements.kt` starts with the slots your `AdsConstant` has keys for:

```kotlin
object AdPlacements {
    // 📏 a banner: the Banner More Apps pair by default
    val main = Placement.banner("main", unit = { AdsConstant.mainBannerAd }, show = { AdsConstant.showMainBannerAd })

    // 🌍 the language screen: natives with its own More Apps pair
    val lang = Placement.native(
        "lang", NativeSize.SMALL, unit = { AdsConstant.languageSmallNativeAd }, show = { AdsConstant.showLanguageNativeAd },
        moreApps = MoreAppsKeys.language,
    )
    val langBig = Placement.native(
        "lang_big", NativeSize.BIG, unit = { AdsConstant.langBigNativeBanner }, show = { AdsConstant.showBigNativeLanguage },
        moreApps = MoreAppsKeys.language,
    )

    // 🚪 the exit dialog: a medium native with the Native More Apps pair
    val exit = Placement.native(
        "exit", NativeSize.MEDIUM, unit = { AdsConstant.nativeExitDialogAds }, show = { AdsConstant.showAdsExitDialog },
        moreApps = MoreAppsKeys.native,
    )
}
```

A screen never loads an ad itself: it makes one call, and the module handles the request, the shimmer, the fallback,
the events, the click and hiding the slot.

::: steps
### Start the SDK

In `App.kt`, **after** `Analytics...init(this)` (Remote Config holds the ad keys):

```kotlin
import com.demo.notes.ads.Ads

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Analytics.setIcon(R.mipmap.ic_launcher).init(this)
        Ads.init(this, noAppOpenOn = listOf(SplashActivity::class.java))   // no app-open ad over the splash
        Ads.onPaid = { value -> /* optional: send paid impressions to your revenue SDK */ }
    }
}
```

That one line starts the SDK, the app-open ad on resume, and, once Remote Config answers, the More Apps feed and the
interstitial preload. `appOpenOnResume = false` turns the app-open ad off.

### The splash ad

```kotlin
class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        Ads.splash(this) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }
}
```

- The block **always runs, once**: after the ad closes, or right away when there's no ad within 8 s
  (`Ads.splash(this, timeoutMillis = 5_000L) { ... }` to change it).
- `showSplashAppOpenAd = "no"` in the console: no splash ad, straight on.
- `onlineSplashAppOpen = "yes"`: it waits for Remote Config first (inside the same timeout), so the console's unit and
  switch apply on the very first launch.

### A banner

`activity_main.xml`: a container where the banner goes, usually at the bottom:

```xml
<FrameLayout
    android:id="@+id/flBanner"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    app:layout_constraintBottom_toBottomOf="parent" />
```

`MainActivity`: the `main` slot is already in `AdPlacements.kt`:

```kotlin
import com.demo.notes.ads.AdPlacements
import com.demo.notes.ads.Ads

override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // ...
    Ads.banner(this, AdPlacements.main, binding.flBanner)
}
```

- The container shows a shimmer while the banner loads; the adaptive banner then fills its width.
- When nothing shows, the container is hidden, so the layout doesn't keep an empty gap.
- `onResult = { source -> }` (optional) tells you `GOOGLE`, `MORE_APPS` or `NONE`.
- In a Fragment, pass `viewLifecycleOwner`: `Ads.banner(viewLifecycleOwner, AdPlacements.main, binding.flBanner)`.

### A second banner on another screen

Each slot gets its own keys, so the console controls it separately. Two lines in `AdsConstant`, next to the sample
ones:

```kotlin
var editorBannerAd by remoteAdUnit(
    test = "ca-app-pub-3940256099942544/9214589741",
    live = ""                                  // your unit, before the release
)
var showEditorBannerAd by remoteString("yes")
```

One line in `AdPlacements.kt`:

```kotlin
val editor = Placement.banner("editor", unit = { AdsConstant.editorBannerAd }, show = { AdsConstant.showEditorBannerAd })
```

And the call in the editor:

```kotlin
Ads.banner(this, AdPlacements.editor, binding.flBanner)
```

Run `artisan make:ads` again: it adds the `editor_banner_*` and `editor_more_*` events to event.md, and changes
nothing else you own.

### A native ad

`SettingsActivity` shows a native ad under the list:

```xml
<FrameLayout
    android:id="@+id/flNative"
    android:layout_width="match_parent"
    android:layout_height="wrap_content" />
```

Its keys in `AdsConstant` (`settingNativeAd`, `showSettingNativeAd`, like the banner above), its line, its call:

```kotlin
val setting = Placement.native("setting", NativeSize.SMALL, unit = { AdsConstant.settingNativeAd }, show = { AdsConstant.showSettingNativeAd })
```

```kotlin
Ads.native(this, AdPlacements.setting, binding.flNative)
```

The size picks the layout. One call for every native:

| `NativeSize` | View | For |
|---|---|---|
| `SMALL` | icon, title, text and button in one row | a native banner in a screen |
| `MEDIUM` | the head row, a 120dp media view, a button | a dialog, a list item |
| `BIG` | the same with a 180dp media view | the end of a list, a big card |
| `FULL` | fills the container, the media takes the space left | a full-screen native: give the container `match_parent` height |

The shimmer and the More Apps card follow the same size. The ad is destroyed with the screen.

### Its look

The layouts are in `core/ads/src/main/res`. Restyle every ad of the app in your own resources, no code:

```xml
<!-- app/src/main/res/values/colors.xml -->
<color name="ads_background">#F5F7FA</color>
<color name="ads_accent">@color/brand</color>

<!-- app/src/main/res/values/strings.xml (and each language) -->
<string name="ads_install">Get it</string>
```

The colors: `ads_background`, `ads_title`, `ads_body`, `ads_accent`, `ads_accent_text`, `ads_shimmer`. The texts:
`ads_badge`, `ads_install`, `ads_loading`. To change a whole layout, copy it (`ads_native_medium.xml`) into the app's
`res/layout` with the same name and edit it; keep the ids (`ads_headline`, `ads_body`, `ads_icon`, `ads_cta`,
`ads_media`).

### More Apps keys

Each kind of slot has its own pair, so the console controls them separately. `showMoreApp...` = More Apps when the
Google ad fails; `onlyShowMoreApp...` = always More Apps:

| Pair | In `Placement` | Used by |
|---|---|---|
| `showMoreAppBanner` / `onlyShowMoreAppBanner` | `MoreAppsKeys.banner` | every banner (the default) |
| `showMoreAppNativeBanner` / `onlyShowMoreAppNativeBanner` | `MoreAppsKeys.nativeBanner` | every native (the default) |
| `showMoreAppNative` / `onlyShowMoreAppNative` | `MoreAppsKeys.native` | the exit dialog |
| `showMoreAppLanguage` / `onlyShowMoreAppLanguage` | `MoreAppsKeys.language` | the language screen |

The sample `lang` and `exit` lines already pass theirs (`moreApps = MoreAppsKeys.language`). A screen on its own
pair: two keys in `AdsConstant`, then
`moreApps = MoreAppsKeys({ AdsConstant.showMoreAppSetting }, { AdsConstant.onlyShowMoreAppSetting })`.

### An interstitial between screens

Show it when leaving the editor, then go on:

```kotlin
binding.btnSave.setOnClickListener {
    save()
    Ads.inter(this, "editor_save") { finish() }
}

// the back press: the ad first, then close
onBackPressedDispatcher.addCallback(this) {
    Ads.interThenFinish(this@NoteEditorActivity, "editor_back")
}
```

- The block **always runs, once**: after the ad closes, or right away when no ad shows. Put the navigation **inside**
  it, never after the call, or the screen closes under the ad. `interThenFinish` does exactly that for a back press.
- Whether an ad shows comes from the console:

| Key | Default | Effect |
|---|---|---|
| `googleInterMaxInterAdsShow` | `1` | at most this many per app session |
| `googleInterGapBetweenTwoInter` | `2` | after the first ad, this many calls are skipped before the next one |
| `googleInterCountDownTimer` | `3000` | no ad for this long (ms) after one closes |
| `interWaitLoader` | `false` | `true` = a short "Loading ad" screen before the ad |
| `interWaitMillis` | `1000` | how long that screen shows (ms, 5000 at most) |

- `force = true` ignores the gap and the cooldown (never the session maximum): for one place that must show it.
- Each skip logs `inter_skip` with a `reason` (`premium`, `max`, `gap`, `cooldown`, `not_ready`, `showing`, `finishing`).

### A native in the exit dialog

The `exit` slot is in `AdPlacements.kt` already: a `MEDIUM` native on the Native More Apps pair.

```kotlin
private fun showExitDialog() {
    val view = layoutInflater.inflate(R.layout.dialog_exit, null)
    MaterialAlertDialogBuilder(this)
        .setView(view)
        .setPositiveButton("Exit") { _, _ -> finishAffinity() }
        .setNegativeButton("Stay", null)
        .show()
    Ads.native(this, AdPlacements.exit, view.findViewById(R.id.flNative))
}
```

### The app-open ad: leaving the app on purpose

The app-open ad shows when the user comes back to the app. It's skipped:

- on the `noAppOpenOn` screens;
- while another full-screen ad is on screen;
- right after an ad or More Apps click.

When **you** send the user out (share, camera, a browser, the Play Store), skip the next one:

```kotlin
binding.btnShare.setOnClickListener {
    Ads.noAppOpen()                          // the next 15 s
    startActivity(Intent.createChooser(shareIntent, "Share note"))
}
```

### Premium: no ads

```kotlin
Ads.enabled = { !Premium.active }            // in App.onCreate(), after Ads.init
```

It's read before every ad. While it's `false`: slots hide, `Ads.inter` runs its block right away (`inter_skip`,
`reason = premium`), the splash goes straight on, and no app-open ad shows. Buying premium takes effect on the next
ad, no restart.

### Compose

With `--ui compose` or `both`, the same slots as composables:

```kotlin
Column {
    NotesList(notes, Modifier.weight(1f))
    BannerAd(AdPlacements.main)
}

NativeAd(AdPlacements.setting, Modifier.fillMaxWidth())
```

### Watch it work

Run a debug build: every ad is a Google **test** ad, labeled "Test Ad". The events show in the event box and in
logcat:

```sh
artisan app:logcat GlobalFirebaseEventNameTag
```

The events, in order, for one launch → banner → save:

```text
ads_init  ·  splash_ad_load  ·  splash_ad_show  ·  main_banner_load  ·  main_banner_show  ·  inter_show
```

`make:ads` adds every slot's events to event.md (section AdPlacements): `<slot>_banner_load / _show / _fail /
_click`, `<slot>_nat_...` for natives, `<slot>_more_show / _more_click` for More Apps. Re-run it after you add a slot.
`artisan check:events` compares. For a test log of your own: `Ads.events = { name, params -> }`.

### Control it from the console

Change a key in Firebase → Remote Config, publish, and the app follows (live, while it's open). Every banner and
native slot follows one rule:

| `onlyShowMoreApp...` | `show...` | Google ad | Result |
|---|---|---|---|
| `"yes"` (and the feed has apps) | any | not loaded | **More Apps** (forced) |
| `"no"` | `"yes"` | loads | **Google ad** |
| `"no"` | `"yes"` | fails, `showMoreApp...` = `"yes"` | **More Apps** (fallback) |
| `"no"` | `"yes"` | fails, `showMoreApp...` = `"no"` | hidden |
| `"no"` | `"no"` | not loaded | hidden |

**More Apps** is your own cross-promotion: the feed at `POST <moreAppUrl>index.php` with
`account_name = moreAccountName` lists your other apps. This app is left out, and each slot takes the next app in
turn. A click opens its Play Store link. `moreAppUrl` over `http://` needs a network security config entry;
`https://` doesn't.

### Go live

1. Your AdMob app id in `DebugConfig.ADMOB_APP_ID_LIVE`.
2. Every `live = ""` in `AdsConstant` filled in, or set in the console.
3. `ENABLE_EVENT_BOX = false`, `ENABLE_LIVE_AD = true`.

Until then, a QA build uses Google's test ids and **the console can't change them**, so testers never see a live ad.
Every value is in [Ship a release](#/recipes/release). Never click your own live ads.
:::

## Update a module from 0.21

Run `artisan make:ads` in the project. On NotesDemo's 0.21 module:

```text
:core:ads is already here: bringing it up to this artisan (AdPlacements.kt and AdsConstant stay yours).
== make:ads: update :core:ads ==
File                                                              What
core/ads/src/main/java/com/demo/notes/ads/Ads.kt                  updated (you hadn't changed it)
core/ads/src/main/java/com/demo/notes/ads/Placement.kt            added
core/ads/src/main/java/com/demo/notes/ads/banner/BannerAds.kt     updated (you hadn't changed it)
  (the other module files: updated the same way)
core/ads/src/main/res/layout/ads_native_small.xml                 added
  (the other 20 resources: added)
core/ads/src/main/java/com/demo/notes/ads/AdPlacements.kt         created: your placements, one line each (never changed again)
core/firebase/src/main/java/com/demo/notes/firebase/remote/AdsConstant.kt   the ad keys it lacked, added at the end
core/ads/build.gradle.kts                                         the shimmer library added
```

- A file you changed is kept, with the new version next to it (`Interstitial.kt.new`): merge, then delete the `.new`.
- A layout, color or string you changed stays as it is.
- Your calls keep working: the old ones are marked deprecated, and Android Studio offers the replacement
  (`BannerAds.show(...)` → `Ads.banner(...)`, `Interstitial.show(this, "x") { finish() }` → `Ads.interThenFinish(this, "x")`).
  The full table is in the [Ads module](#/modules/ads) page.

## How it works

- **Keys live in the Firebase module.** `AdsConstant` is read like normal properties, and Remote Config updates them
  live. `remoteAdUnit(test, live)` returns the test id while `ENABLE_LIVE_AD = false`, whatever the console says.
- **A placement is read when it shows.** `unit`, `show` and the More Apps keys are functions, so a console change
  applies on the next show.
- **One rule per slot** (`Ads.decide`): premium → forced More Apps → the Google ad → More Apps on failure → hidden.
- **Bound to the screen.** Each ad is destroyed with its Activity (or the Fragment's view), and nothing touches a
  view after its screen is gone.
- **Full-screen ads don't stack.** The interstitial, its wait loader, the app-open ad and the splash ad share one flag
  (`Ads.isFullScreenShowing`), so one never shows over another.
- **The interstitial is preloaded** after Remote Config answers, and again after each one closes, so `Ads.inter` is
  usually instant.
- **Every step logs an event** named after the slot, through the Firebase module, and errors go through `logging`, so
  Crashlytics sees them in release.

Full reference: [Ads module](#/modules/ads).

## Takeaways

- A slot is two keys in `AdsConstant` (unit + switch), one line in `AdPlacements.kt`, one call in the screen.
- The block after `Ads.inter` / `Ads.splash` always runs once: navigate inside it. Back press: `Ads.interThenFinish`.
- Call `Ads.noAppOpen()` before you send the user out of the app.
- Short slot names (`main`, `editor`, `exit`), 16 characters at most: they prefix every event.
- Restyle in your own `res/values` (`ads_*`), not in code.
- Test ids until the release; the console takes over only with `ENABLE_LIVE_AD = true`.

## Remove it

```sh
artisan purge ads --dry-run
artisan purge ads
```

It stops while your code still calls the module (`Ads.banner(...)`), and lists each `file:line`.
