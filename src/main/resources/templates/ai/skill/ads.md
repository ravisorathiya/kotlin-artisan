# Skill: Ads (`:core:integration:ads`): placements, More Apps fallback, interstitial pacing, app open, splash

All ads live in one Android library module, `core/integration/ads/`, created by `artisan make:ads` (its `README.md` has the API).
It sits on the Firebase module:
- ad units and switches are keys in `AdsConstant`;
- every ad logs an event through it;
- errors go through `logging`.

Use this skill for any task that adds, moves, removes or debugs an ad.

**First check what this project has:**
- `core/integration/ads/` with `AdPlacements.kt`: use it (this skill).
- `core/integration/ads/` without `AdPlacements.kt` (made by an older artisan): run `artisan make:ads` once; it brings the module up to
  date and writes `AdPlacements.kt`. The old calls keep compiling.
- No ads module, but `core/integration/firebase/`: run `artisan make:ads`.
- An older app with ad code copied per Activity (`googleBannerAd()`, `loadMoreAppBannerAd()` in every screen): don't add
  a second copy. Use the module for new placements, and migrate old ones only when the task says so (`ASK DEV`).

## 1. One rule for every placement

| `Ads.enabled` | `onlyShowMoreApp...` | `show...` | Google ad | Shows |
|---|---|---|---|---|
| `false` | any | any | not loaded | hidden (premium) |
| `true` | `"yes"` (feed has apps) | any | not loaded | More Apps (forced) |
| `true` | `"no"` | `"yes"` | loads | Google |
| `true` | `"no"` | `"yes"` | fails, `showMoreApp...` = `"yes"` | More Apps (fallback) |
| otherwise | | | | hidden (the container collapses) |

The rule lives in `Ads.decide` and every format uses it. Never re-implement it in a screen.

## 2. Adding a placement (banner or native)

1. **Keys, in `AdsConstant`** (the Firebase module), under the screen's section:
   ```kotlin
   // HOME: HomeActivity
   var homeNativeAd by remoteAdUnit(test = "/21775744923/example/native", live = "")   // live id: ASK DEV
   var showHomeNativeAd by remoteString("yes")
   ```
2. **One line in `AdPlacements.kt`** (the app's file in `core/integration/ads`):
   ```kotlin
   val home = Placement.native("home", NativeSize.SMALL, unit = { AdsConstant.homeNativeAd }, show = { AdsConstant.showHomeNativeAd })
   ```
   - Banner: `Placement.banner("home_bottom", unit = { ... }, show = { ... })`.
   - Size: `SMALL` (a native banner), `MEDIUM` (dialogs), `BIG`, `FULL` (fills a `match_parent` container).
   - More Apps keys: banners default to `MoreAppsKeys.banner`, natives to `MoreAppsKeys.nativeBanner`. The exit dialog
     passes `moreApps = MoreAppsKeys.native`, the language screen `MoreAppsKeys.language`. A screen on its own pair:
     two keys in `AdsConstant`, then `moreApps = MoreAppsKeys({ AdsConstant.showMoreAppHome }, { AdsConstant.onlyShowMoreAppHome })`.
   - The name is short snake_case, 16 characters at most: every event starts with it.
3. **A `FrameLayout` in the layout** (`match_parent` height for `FULL`). No shimmer of your own: the module shows one.
4. **One call in the screen:**
   ```kotlin
   Ads.native(this, AdPlacements.home, binding.flNative)          // a Fragment: viewLifecycleOwner instead of this
   Ads.banner(this, AdPlacements.homeBottom, binding.flBanner)
   ```
   Compose: `NativeAd(AdPlacements.home)` / `BannerAd(AdPlacements.homeBottom)`.
5. **`artisan make:ads`** again: it adds the placement's events to event.md (`home_native_load / _success / _fail / _show / _click`,
   `home_more_show / _more_click`) and changes nothing the app owns. Without the CLI, add those rows by hand.
6. **Tell the developer the console keys to add:** the same names, with their defaults.

## 3. Interstitial

```kotlin
Ads.inter(this, "home_to_detail") { startActivity(detailIntent) }
Ads.interThenFinish(this, "detail_back")                 // back press: finish() after the ad closes
```

- **Put the next step inside the callback.** It always runs exactly once: after the ad closes, or right away when no ad
  shows. Never start the next screen or `finish()` outside it.
- **Pacing comes from `AdsConstant`:**
  - `googleInterMaxInterAdsShow`: at most this many per session;
  - `googleInterGapBetweenTwoInter`: calls skipped between two ads;
  - `googleInterCountDownTimer`: ms after one closes;
  - `AdsConfig.INTER_WAIT_LOADER` (`false` by default) / `INTER_WAIT_MILLIS`: a short "Loading ad" screen before the ad (local switches, not Remote Config).

  `force = true` ignores the gap and the cooldown (never the session limit). Use it only where the developer asked.
- **`from` names the place** (bundle param of `<screen>_inter_show` / `_skip`). Keep it stable across releases.

## 4. App open, splash, premium

- **The app-open ad** shows when the app comes back to the front. To keep it off a screen:
  - add the screen to `Ads.init(this, noAppOpenOn = listOf(...))`: the splash, payment and call screens;
  - or call `Ads.noAppOpen()` before leaving the app on purpose (share sheet, camera, file picker, a browser).

  Ad clicks and More Apps clicks already skip it.
- **Splash:** `Ads.splash(this) { goNext() }`, the only way the splash continues. With `onlineSplashAppOpen` = `"yes"`
  it waits for Remote Config first (inside the timeout).
- **Premium:** `setEnabled { !Premium.active }` once, in `Bootstrap.setAds { }`. Never check premium in a screen.
- **No ads in this build:** `AdsConfig.ADS_ENABLED = false` (config/ads.kt) turns the whole module off: no SDK, no
  requests, no consent form, the splash goes on. Use it while working on something where ads get in the way; never
  add `if`s around ad calls for that. Set it back to `true` before a release (`artisan config:show ads` warns).

## 5. Look and More Apps

- **Restyle in the app's resources**, never in code or per screen: the colors `ads_background`, `ads_title`,
  `ads_body`, `ads_accent`, `ads_accent_text`, `ads_shimmer` and the strings `ads_badge`, `ads_install`, `ads_loading`
  (same names in the app win). A whole layout: copy `native_<size>.xml` (or `more_apps_<size>.xml`, `shimmer_native_<size>.xml`) into the app's
  `res/layout` with the same name, keeping the ids.
- **Right-to-left languages:** natives, shimmers and More Apps mirror by `android:layoutDirection="@integer/ads_direction"`. In a native layout it goes on the
  first view inside the `NativeAdView`, never on the `NativeAdView` itself: that one stays `ltr`, so Google's "i" stays at the top right. Keep the right 20dp free
  with `paddingRight` (not `paddingEnd`): Google doesn't allow anything under the "i". Look at it once in Arabic.
- **The feed:** `moreAppUrl` + `moreAccountName` (keys in `AdsConstant`). It loads after Remote Config answers and
  reloads when either key changes. Its events: `more_apps_load`, `more_apps_success` (with `count`), `more_apps_fail`.
- **Plain `http://` URL:** the app needs a network security config entry for that host. Suggest `https://`.

## 6. Checklist (any ad change)

1. Keys are in `AdsConstant`, the placement is one line in `AdPlacements.kt`, and the screen makes one `Ads.` call. No
   ad SDK calls in screens.
2. The placement's events are in event.md (`artisan make:ads` adds them; `artisan check:events` compares).
3. Each ad unit has `test =` (Google's test id) and `live =` (the real one, from the developer: `ASK DEV`).
   `AppConfig.LIVE_ADS` picks one; QA builds use `test` and ignore the console.
4. Build: `gradlew :core:integration:ads:compileDebugKotlin`, then the app.
5. **VERIFY ON DEVICE** with the event box or `artisan app:logcat GlobalFirebaseEventNameTag`. Check four cases:
   - Google shown;
   - Google failing to More Apps (turn off the network after the feed loads);
   - forced More Apps (`onlyShowMoreApp... = "yes"` in the console);
   - hidden (`show... = "no"`).

## 7. Gotchas

- **`AdsConstant.APP_ID`** is `AdsConfig.APP_ID`: the test app id until `AppConfig.LIVE_ADS` is on and
  `AdsConfig.APP_ID_LIVE` is set. The manifest gets the same id through `${admobAppId}`. The SDK won't serve real ads with a
  wrong pairing of app id and units.
- **Classic and next-gen SDKs clash.** Other SDKs can pull in `com.google.android.gms:play-services-ads`, the classic
  SDK, which conflicts with the next-gen one. If a build reports duplicate ad classes, exclude it in the app:
  `configurations.all { exclude(group = "com.google.android.gms", module = "play-services-ads") }`, and
  `play-services-ads-lite` too.
- **Files artisan owns** carry `// artisan:managed` (`<!-- artisan:managed -->` in res). Change them and a later
  `make:ads` leaves a `.new` next to them; prefer the resources (colors, strings, a copied layout) over editing them.
- **The old calls** (`BannerAds.show`, `NativeAds.show`, `Interstitial.show`, `SplashAd.show`) are deprecated: use the
  `Ads.` calls in new code.
- **Never click your own live ads** while testing.

## Connected

| | |
|---|---|
| Start from | `artisan prompt ads` (what to fix), `artisan prompt <screen> "..."` |
| Commands | `artisan make:ads`, `artisan list:placements`, `artisan list:keys` |
| Prove it | `artisan check:health ads`, `artisan check:events` |
| Next to it | [wire_ad.md](wire_ad.md), [remote_keys.md](remote_keys.md), [analytics_events.md](analytics_events.md) |
