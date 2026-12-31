# Skill: Wire ad X into screen Y

Use this when the developer says **"wire &lt;ad&gt; in &lt;screen&gt;"** (or "add a banner to
the detail screen", "show an inter
before Detail opens", "native in the exit sheet", ...). It is the step-by-step recipe; the rules
behind it are in
[ads.md](ads.md) (artisan's skill for `:core:integration:ads`). This file is the project's own: artisan never
rewrites it.

Everything here matches the code in `core/integration/ads/` and `core/integration/firebase/`. If the code disagrees with
this file, the code
wins: fix this file in the same change.

---

## 0. Read the request

Pull three things out of it. Ask (`ASK DEV`) only for what you can't settle from the code or the
defaults below.

| Part              | Examples                                                                                                                                                   | Default when not said                                                                                           |
|-------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------|
| **X: the ad**     | banner, native small / medium / big / full, interstitial, preloaded native, exit sheet, "no app open here", a share / rate / privacy / link / feedback row | native without a size: `SMALL` in a list screen, `MEDIUM` in a dialog, `BIG` when the screen has room for media |
| **Y: the screen** | `DetailActivity`, `HomeFragment`, "the detail screen", a dialog / bottom sheet                                                                           | find it: `grep -rn "class .*Activity\|class .*Fragment" app/src/main/java`                                      |
| **Where / when**  | bottom, top, under the list, on the Save tap, on back                                                                                                      | banner / native: the bottom of the screen. Interstitial: the tap the developer named, else ask                  |

Then open the screen's Kotlin file **and** its layout (`ActivityXBinding` →
`res/layout/activity_x.xml`).

## 1. Pick the recipe

| X                                                                                                        | Recipe                                          | Needs new Remote Config keys?   |
|----------------------------------------------------------------------------------------------------------|-------------------------------------------------|---------------------------------|
| Banner                                                                                                   | [A](#a-banner)                                  | yes: unit + switch              |
| Native (any size)                                                                                        | [B](#b-native)                                  | yes: unit + switch              |
| Interstitial before an action (open a screen, save, share...)                                            | [C](#c-interstitial-before-an-action)           | no (shared unit and pacing)     |
| Interstitial on back                                                                                     | [D](#d-interstitial-on-back)                    | no                              |
| Native preloaded on screen Y-1, shown on screen Y                                                        | [E](#e-preloaded-native)                        | yes, as B                       |
| Exit sheet (back on the home screen)                                                                     | [F](#f-exit-sheet)                              | no (`showAdsExitDialog` exists) |
| No app-open ad on screen Y / before leaving the app                                                      | [G](#g-keep-the-app-open-ad-off)                | no                              |
| An ad inside a Fragment, dialog or bottom sheet                                                          | A / B with [H](#h-fragment-dialog-bottom-sheet) | as A / B                        |
| Share app, rate, store page, privacy policy, a link, feedback mail, version text (settings rows)         | [I](#i-settings-actions-appactions)             | no                              |
| Close / find / restart open screens (back to Main after a flow, "is X open?", the app in the background) | [J](#j-open-screens-activitystack)              | no                              |

Anything else (an ad in a RecyclerView row, a rewarded ad, a Compose screen): the module has no API
for it. **Stop
and `ASK DEV`**, don't hand-roll SDK code in a screen.

## 2. Names

Pick them once and use them everywhere. `<screen>` is the screen in lowerCamel without the suffix
(`DetailActivity` → `detail`, `PhotoDetailFragment` → `photoDetail`).

| Thing                         | Pattern                                                         | Example (`DetailActivity`, bottom native)  |
|-------------------------------|-----------------------------------------------------------------|----------------------------------------------|
| Unit key (`AdsConstant`)      | `<screen>BannerAd` / `<screen>NativeAd`                         | `detailNativeAd`                           |
| Switch key (`AdsConstant`)    | `show<Screen>BannerAd` / `show<Screen>NativeAd`                 | `showDetailNativeAd`                       |
| Placement (`AdPlacements`)    | `val <screen>` (add `Banner` / `Native` if the screen has both) | `val detail`                               |
| Placement name (event prefix) | snake_case, **≤ 14 chars**, unique                              | `"detail"` → `detail_native_show`        |
| Container id (layout)         | `<screen>_banner` / `<screen>_native`                           | `detail_native` → `binding.detailNative` |
| Interstitial `from`           | `<screen>_<action>`, snake_case, stable forever                 | `detail_save`, `detail_back`               |

**Test unit ids** (the `test =` side; the `live =` side is the developer's: `ASK DEV`, leave `""`):

| Format | `test =`                                 |
|--------|------------------------------------------|
| Banner | `ca-app-pub-3940256099942544/9214589741` |
| Native | `/21775744923/example/native`            |

---

## A. Banner

1. **Keys**, `core/integration/firebase/src/main/java/<pkg>/firebase/remote/AdsConstant.kt`:
    - unit, at the end of the `💰 Ad Units` region:
      ```kotlin
      var detailBannerAd by remoteAdUnit(
          test = "ca-app-pub-3940256099942544/9214589741",
          live = ""
      )   // 📌 DetailActivity bottom banner
      ```
    - switch, in the `🚦 Placement Switches` region:
      ```kotlin
      var showDetailBannerAd by remoteString("yes")
      ```
2. **Placement**, one line in `core/integration/ads/src/main/java/<pkg>/ads/AdPlacements.kt`:
   ```kotlin
   val detail = Placement.banner("detail", unit = { AdsConstant.detailBannerAd }, show = { AdsConstant.showDetailBannerAd })
   ```
   It uses the shared banner More Apps pair (`MoreAppsKeys.banner`). Its own pair only if asked:
   see [ads.md §2](ads.md). **Size** (`<app>.ads.banner.BannerSize`): leave it out
   for the large anchored adaptive banner, or
   pass the kind the user asked for as `size = ...` (the shimmer and the cache follow it):
   ```kotlin
   val detail = Placement.banner("detail", unit = { ... }, show = { ... }, size = BannerSize.Collapsible())
   ```
   | `size =` | Loads | Use for |
      |---|---|---|
   | `BannerSize.LargeAnchored` (default) | large anchored adaptive, slot-wide | the usual bottom banner |
   | `BannerSize.Anchored` | anchored adaptive, current orientation | a slimmer bottom banner |
   | `BannerSize.Inline(maxHeightDp = null)` | inline adaptive, capped by `maxHeightDp` | inside scrolling content |
   | `BannerSize.Collapsible(Position.BOTTOM / TOP)` | anchored adaptive that opens big, then collapses | a slot at the screen's bottom / top edge |
   | `BannerSize.Banner` / `LargeBanner` / `MediumRectangle` | 320x50 / 320x100 / 300x250, centred | fixed slots, MREC in content |
   | `BannerSize.FullBanner` / `Leaderboard` | 468x60 / 728x90, centred | tablets |
   A collapsible banner goes in a container at the screen's bottom (or top for `Position.TOP`). An
   MREC / inline
   container is a `FrameLayout`, `match_parent` wide: fixed sizes are centred in it.
3. **Container** in the layout, where the banner goes (usually the last child of the root vertical
   layout):
   ```xml
   <!-- AdPlacements.detail: the bottom banner -->
   <FrameLayout
       android:id="@+id/detail_banner"
       android:layout_width="match_parent"
       android:layout_height="wrap_content" />
   ```
   No shimmer, no `visibility` games: the module shows a shimmer and hides the container when
   nothing shows.
4. **One call**, in `onCreate` after `setContentView` (`MainActivity` does the same):
   ```kotlin
   Ads.banner(this, AdPlacements.detail, binding.detailBanner)
   Ads.banner(this, AdPlacements.detail, binding.detailBanner, cache = true)   // keep it across rotation: see "Cache"
   ```
5. Events, template, build, report: [§3](#3-finish-every-recipe).

## B. Native

Same as A, with:

- **Keys**: `test = "/21775744923/example/native"`, names `<screen>NativeAd` /
  `show<Screen>NativeAd`.
- **Placement**, with the size:
  ```kotlin
  val detail = Placement.native("detail", NativeSize.MEDIUM, unit = { AdsConstant.detailNativeAd }, show = { AdsConstant.showDetailNativeAd })
  ```
  (`import <app>.ads.nativead.NativeSize` is already at the top of
  AdPlacements.kt.)

  | Size | Looks like (app's layouts in `app/src/main/res/layout/native_*.xml`) | Container height |
    |---|---|---|
  | `SMALL` | a native banner strip, no media | `wrap_content` |
  | `MEDIUM` | 130dp: icon, title, body, CTA; no media | `wrap_content` |
  | `BIG` | MEDIUM + a 160dp media view | `wrap_content` |
  | `FULL` | fills the container | `match_parent` (or a fixed height) |

  Restyling one of these layouts? Keep `android:layoutDirection="@integer/ads_direction"` and the 20dp `paddingRight` for Google's "i": [ads.md](ads.md) says where they go.

- **Call**: `Ads.native(this, AdPlacements.detail, binding.detailNative)` (add `cache = true` to
  keep it across
  configuration changes: see [Cache](#cache-true--false)).
- More Apps pair: natives default to `MoreAppsKeys.nativeBanner`. Keep it unless asked.
- **In a RecyclerView** (a native row every N items): don't call `Ads.native` from
  `onBindViewHolder`. Use the app's
  own slot holder: one container per slot, filled once and moved between ViewHolders, with a stable id per slot so
  `cache = true` survives rotation. No such holder in the app yet: `ASK DEV` before writing one.

## C. Interstitial before an action

No keys, no placement: one shared unit (`interstitialAds`) and pacing (`googleInter*` in
AdsConstant).

Wrap the **next step** in the callback. It runs exactly once: after the ad closes, or at once when
no ad shows.

```kotlin
binding.btnOpenDetail.setOnClickListener {
    firebaseEvent("main_detail_click")                     // the screen's own click event, if it has one
    Ads.inter(this, "main_open_detail") { startActivity(Intent(this, DetailActivity::class.java)) }
}
```

- Never put `startActivity` / `finish()` / the save **after** `Ads.inter(...)`: it would run under
  the ad.
- `force = true` skips the gap and cooldown (not the session max). Only when the developer asks.
- From a Fragment: `Ads.inter(requireActivity(), "...") { ... }`.
- `LanguageActivity.done()` is the live example
  (`Ads.inter(this, "lang_done") { finishWith(selected) }`).

## D. Interstitial on back

```kotlin
onBackPressedDispatcher.addCallback(this) {
    Ads.interThenFinish(
        this@DetailActivity,
        "detail_back"
    )
}
```

Call it from back and from the toolbar arrow. If the screen
already has a back callback, put the call inside it instead of
adding a second one, keeping the existing event. **Not on the home screen**: that one has the exit
sheet ([F](#f-exit-sheet)).

## E. Preloaded native

For a native that must show the moment screen Y opens (the language screen does this from the
splash).

1. Keys + placement as [B](#b-native).
2. On the screen **before** Y, as early as possible:
   ```kotlin
   Ads.preload { AdPlacements.detail }                      // import <app>.ads.preload.preload
   ```
3. On Y, instead of `Ads.native`:
   ```kotlin
   Ads.nativePreloaded(this, AdPlacements.detail, binding.detailNative)   // import ...ads.preload.nativePreloaded
   ```
   It uses the preloaded ad, or loads one if the preload failed or expired.

Live example: `SplashActivity.preloadLanguageAd()` → `LanguageActivity`
(`LanguageConfig.PRELOAD_AD`).

## F. Exit sheet

Already wired on `MainActivity` (`ExitAdDialog.attach(this)`). On another home screen: one line in
`onCreate`, and
remove any other back callback there.

```kotlin
ExitAdDialog.attach(this)                                     // back → sheet with AdPlacements.exit → finishAffinity()
ExitAdDialog.attach(this) { moveTaskToBack(true) }            // or a custom exit
```

Look: colours `exitCard`, `exitButton`, `exitButtonText` (and `background` for the sheet) in
`AdColors`, passed to
`Ads.setColors(...)` / `setDarkColors(...)` in `boot/AdsBoot.kt`, the button text `AdTexts.tapToExit`
(`setTexts`); shape/style in `res/values/ads_exit.xml`.

## G. Keep the app-open ad off

- **Never on screen Y**: add it to the list in `boot/AdsBoot.kt`:
  `.setNoAppOpenOn(SplashActivity::class.java, ..., YActivity::class.java)` in the `Ads` chain.
- **Not after leaving the app on purpose** (share sheet, camera, picker, browser, Play Store):
    - share / rate / store page / privacy / a link / feedback mail: `AppActions` does it for you,
      see [I](#i-settings-actions-appactions);
    - anything else (camera, picker, your own intent):
      ```kotlin
      Ads.noAppOpen(); startActivity(cameraIntent)
      ```

**Porting code from an older app's `Tracker`** (its own list of open screens and app-open switch):
don't copy it, map
each call. Its app-open half is already `Ads`; its activity stack is `ActivityStack`
(`core/integration/ads/.../ads/app/ActivityStack.kt`, fed by `Ads.init`).

| `Tracker`                                         | Here                                                                               |
|---------------------------------------------------|------------------------------------------------------------------------------------|
| `Tracker.preventAppOpenAd()`                      | `Ads.noAppOpen()` (clears itself after 15 s; pass millis for longer)               |
| `Tracker.allowOpenAdToShow()`                     | `Ads.noAppOpen(0)`                                                                 |
| `BaseActivity.screenConfig.showAppOpenAd = false` | the screen in `.setNoAppOpenOn(...)` (`boot/AdsBoot.kt`)                                    |
| `Tracker.isAdSafeActivity`                        | nothing to call: `AppOpenAds` checks the resumed screen and full-screen ads itself |
| `Tracker.get(X::class.java)` / `getFirst()`       | `ActivityStack.get(X::class.java)` / `ActivityStack.first` (`top` = newest)        |
| `Tracker.finish(A, B)`                            | `ActivityStack.finish(A::class.java, B::class.java)`                               |
| `Tracker.finishRest(Main)`                        | `ActivityStack.finishAllExcept(MainActivity::class.java)`                          |
| `Tracker.recreate(X)`                             | `ActivityStack.recreateAllExcept(X::class.java)`                                   |
| `activity.isBackgroundDueToExternalActivity()`    | `ActivityStack.isInBackground && !activity.isFinishing`                            |

## H. Fragment, dialog, bottom sheet

| Host                                            | `owner` (first argument) | Where to call                             |
|-------------------------------------------------|--------------------------|-------------------------------------------|
| Activity                                        | `this`                   | `onCreate`, after `setContentView`        |
| Fragment                                        | `viewLifecycleOwner`     | `onViewCreated`                           |
| Dialog / BottomSheetDialog shown by an Activity | the Activity             | right after the dialog's `setContentView` |

```kotlin
override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    Ads.native(viewLifecycleOwner, AdPlacements.detail, binding.detailNative)
}
```

The ad is destroyed with the owner. Never pass a Fragment's `this` (its lifecycle outlives the
view).

### Cache (`true` / `false`)

`Ads.banner`, `Ads.native` and `Ads.nativePreloaded` take `cache: Boolean = false`.

| `cache`           | On a configuration change (rotation, dark mode, language, resize)                                | Ad destroyed               |
|-------------------|--------------------------------------------------------------------------------------------------|----------------------------|
| `false` (default) | a new request: shimmer, then a new ad                                                            | with the screen (`owner`)  |
| `true`            | the same ad (or More Apps card) is drawn again at once, no request; `_show` has `source` = cache | when the Activity finishes |

```kotlin
Ads.native(this, AdPlacements.detail, binding.detailNative, cache = true)
Ads.nativePreloaded(this, AdPlacements.language, binding.langNative, cache = true)
```

- Use `true` on screens that rotate or change theme / language while open (an ad reload there costs
  a request and
  shows a shimmer again). Keep `false` when every visit should get a fresh ad. Only set it when the
  developer asks or
  the screen clearly needs it; default `false`.
- Kept in the Activity's ViewModelStore (`core/integration/ads/.../ads/cache/AdCache.kt`), one entry per
  placement + container id.
  A Fragment's slots live in its Activity's store, so they come back when the Fragment's view is
  recreated too.
- The switch still wins: `show... = "no"` or premium hides the slot and drops the cached ad.
- A banner kept across a rotation keeps the width it loaded at.

## I. Settings actions (`AppActions`)

For rows that leave the app: share, rate, store page, privacy policy, any link, feedback mail; plus
the version text.
`core/integration/ads/src/main/java/<pkg>/ads/actions/AppActions.kt`,
`import <app>.ads.actions.AppActions`.
No keys, no placement, no layout change.

Every call:

- skips the next app-open ad (`Ads.noAppOpen()`), so coming back shows none;
- never crashes: no app to handle it → a toast (`AdTexts.noAppFound`) and `false`;
- returns `true` when something opened.

| Call                                              | Does                                                           | Link from                                |
|---------------------------------------------------|----------------------------------------------------------------|------------------------------------------|
| `AppActions.shareApp(this)`                       | share sheet: "app name + store link"                           | `AdsConstant.playStoreLink` + package    |
| `AppActions.shareApp(this, text)`                 | share sheet with your (translated) text                        |                                          |
| `AppActions.rateApp(this)`                        | this app's store page: Play Store app, else the browser        | `market://`, then `playStoreLink`        |
| `AppActions.openStorePage(this, "com.other.app")` | another app's store page, same fallback                        | same                                     |
| `AppActions.openPrivacyPolicy(this)`              | the privacy policy in a browser                                | `AdsConstant.PRIVACY_POLICY`             |
| `AppActions.openUrl(this, url)`                   | any link (terms, website, a Remote Config URL)                 | the argument                             |
| `AppActions.sendFeedback(this, "support@…")`      | mail app; subject "<app> feedback", body with version + device | the argument (`ASK DEV` for the address) |
| `AppActions.versionName(this)`                    | `"1.0.3"` (or `"—"`), for a version row                        |                                          |
| `AppActions.storeLink(this)`                      | the store URL as text, e.g. inside a share message             | `playStoreLink` + package                |

Live example, `SettingsActivity` (the screen's own click event first, then one call):

```kotlin
binding.settingsRowRate.root.onClick {
    firebaseEvent("settings_rate_click")
    AppActions.rateApp(this)
}
binding.settingsRowPrivacy.root.onClick {
    firebaseEvent("settings_privacy_click")
    AppActions.openPrivacyPolicy(this)
}
binding.settingsRowShare.root.onClick {
    firebaseEvent("settings_share_click")
    AppActions.shareApp(this, getString(R.string.share_app_message, getString(R.string.app_name), AppActions.storeLink(this)))
}
binding.settingsVersion.text = getString(R.string.settings_app_version) + " " + AppActions.versionName(this)
```

- **Never an ad in Settings**: no slot, no interstitial before a Settings action. On another screen, an
  interstitial before an action puts the action in the callback ([C](#c-interstitial-before-an-action)):
  `Ads.inter(this, "main_share") { AppActions.shareApp(this) }`.
- **Fragment**: pass `requireActivity()`.
- **Toast text**: `AdTexts.noAppFound` in the `Ads.setTexts(...)` chain in `boot/AdsBoot.kt` (here
  `R.string.ads_no_app_found`).
  The module has no default.
- **New link from the console**: a `remoteString` key in `AdsConstant` (e.g.
  `var termsUrl by remoteString("https://…")`),
  then `AppActions.openUrl(this, AdsConstant.termsUrl)`; add it to the template
  ([§3](#3-finish-every-recipe)).
- **Events**: `AppActions` sends none. Fire the screen's own `<screen>_<thing>_click` before the
  call and add its row to
  that screen's section in event.md.

---

## J. Open screens (`ActivityStack`)

For flows that act on screens other than the current one: go back to Main and close everything above
it, check
whether a screen is open, restart the other screens, know whether the user left the app.
`core/integration/ads/src/main/java/<pkg>/ads/app/ActivityStack.kt`,
`import <app>.ads.app.ActivityStack`. No keys, no layout.

It is fed by `Ads.init` (already at start, `boot/AppBoot.kt`), so it knows every screen opened after app start. Weak
references: it
never keeps a closed screen alive. Main thread only. Every call catches and logs its own errors.

| Call                                                            | Does                                                                |
|-----------------------------------------------------------------|---------------------------------------------------------------------|
| `ActivityStack.top` / `first` / `all`                           | the newest / oldest / every open screen (oldest first)              |
| `ActivityStack.get(DetailActivity::class.java)`                 | that screen if open (the newest one if several), else null          |
| `ActivityStack.isOpen(MainActivity::class.java)`                | whether it is open                                                  |
| `ActivityStack.finish(A::class.java, B::class.java)`            | closes every open screen of those types                             |
| `ActivityStack.finishAllExcept(MainActivity::class.java)`       | closes every screen but those types (the caller too, if not listed) |
| `ActivityStack.recreateAllExcept(SettingsActivity::class.java)` | restarts every screen but those types                               |
| `ActivityStack.isInBackground`                                  | no screen of the app is started (share sheet, browser, home screen) |

Examples:

```kotlin
// end of a flow: back to Main, close the flow's screens (after the interstitial, like any next step)
Ads.inter(this, "result_done") {
    if (ActivityStack.isOpen(MainActivity::class.java)) {
        ActivityStack.finishAllExcept(MainActivity::class.java)
    } else {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}

// close a screen that is still under this one
ActivityStack.finish(DetailActivity::class.java)

// a setting every open screen must redraw for (one AppCompat doesn't restart them for)
ActivityStack.recreateAllExcept(SettingsActivity::class.java)
```

- **`finishAllExcept(Main)` when Main isn't open closes the whole app**: check `isOpen` first, as
  above. Live example:
  `LanguageActivity` (first-run Done / back → Main, the rest closed).
- **Theme and language need no `recreate`**: `AppCompatDelegate.setDefaultNightMode` and
  `AppLanguage.apply` already
  restart every screen. Use `recreateAllExcept` only for your own setting.
- **Inside an interstitial flow**, call it in the `Ads.inter { }` callback, never before: closing
  screens under a
  showing ad is what [C](#c-interstitial-before-an-action) forbids.
- **From a Fragment**: the calls need no context; pass the Activity types as usual.
- Porting from an older app's `Tracker`: see the table in [G](#g-keep-the-app-open-ad-off).

## 3. Finish every recipe

1. **Remote Config template**: add the new keys to
   `ai/src/main/java/ai/assets/remote_config_template.json`, the same
   shape as `mainNativeAd` / `showMainNativeAd` (value = the test id / `"yes"`,
   `"valueType": "STRING"`).
2. **event.md** (`ai/src/main/java/ai/event/event.md`, `## AdPlacements` section): run
   `artisan make:ads`; it adds the
   new placement's rows and touches nothing the app owns. Without the CLI, add them by hand:
    - banner: `<name>_banner_load / _success / _fail / _show / _click`, `<name>_more_show / _more_click`;
    - native: `<name>_native_load / _success / _fail / _show / _click`, `<name>_native_preload` (bundle `size`),
      `<name>_more_show / _more_click`.

   Copy the wording of the `main_*` / `exit_*` rows. An interstitial adds no placement rows: a new screen gets its
   `<screen>_inter_*` / `<screen>_appopen_*` rows from `artisan make:ads` (the screen name comes from
   `BaseActivity`), and `from` tells the place. A
   new click event on the screen goes in that screen's section. Then `artisan check:events`.
3. **Build**: `./gradlew :app:assembleDebug -q` (from the project root). Fix every error before
   reporting.
4. **Report to the developer**, short:
    - what was wired where (file:line);
    - the Remote Config keys to add in the Firebase console, with defaults (`detailNativeAd` =
      test id,
      `showDetailNativeAd` = `"yes"`);
    - `live = ""` still empty: they must give the live unit id (`ASK DEV`);
    - **VERIFY ON DEVICE**: Google ad shows · switch `"no"` hides it · More Apps when the Google ad
      fails (event box or `artisan app:logcat GlobalFirebaseEventNameTag`). Compiling is not
      device-tested: say so.

## 4. Don't

- Don't call the Google SDK, `BannerAds` / `NativeAds` / `Interstitial` directly from a screen: only
  `Ads.` calls.
- Don't check premium, the switch or the network in the screen: `Ads.decide` does it for every
  placement.
- Don't edit files marked `artisan:managed` (`Ads.kt`, `Placement.kt`, `ads.md`, ...) to wire an ad:
  they don't
  need it, and a later `make:ads` would conflict. `AdPlacements.kt` and `AdsConstant.kt` are yours.
- Don't hand-write share / store / browser / mail intents in a screen: use `AppActions`
  ([I](#i-settings-actions-appactions));
  a bare `startActivity` skips neither the app-open ad nor the "no app" crash.
- Don't keep your own list of open Activities or call `finishAffinity()` to go back to Main: use
  `ActivityStack`
  ([J](#j-open-screens-activitystack)).
- Don't reuse another screen's unit or switch to save a key, unless asked.
- Don't rename a shipped placement name, key or `from`: Firebase sees a new event / key.
- Don't put a real (`live`) id in `test =`, and never click live ads while testing.

## Connected

| | |
|---|---|
| Start from | `artisan prompt <screen> "add a native ad"` |
| Commands | `artisan list:placements`, `artisan list:keys`, `artisan make:ads` |
| Prove it | `artisan check:health ads`, `artisan check:events` |
| Next to it | [ads.md](ads.md), [analytics_events.md](analytics_events.md) |
