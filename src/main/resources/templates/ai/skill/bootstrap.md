# Skill: Install and use the core modules

The one skill for the core modules, by layer: foundation (`:core:foundation:common`, `:core:foundation:prefs`,
`:core:foundation:theme`, `:core:foundation:anim`), integration (`:core:integration:firebase`, `:core:integration:ads`,
`:core:integration:playstore`), platform (`:core:platform:base`, `:core:platform:bootstrap`). A module uses only its own
layer or the ones below. Use it whenever app code (a screen, ViewModel, adapter, dialog, the `Application`) needs something the core
modules already do: an event, a log, a remote flag, an ad, share / rate, closing other screens, an in-app update or
review, or a small helper (toast, click, dp, visibility, clipboard), and when the modules go into a new app (§7).
Placing an ad in a screen step by step is in [wire_ad.md](wire_ad.md).

The code wins over this file. If a signature here disagrees with the code, follow the code and fix this file in the
same change. `<app>` is the app's package (`com.example.app`), `<pkg>` the same as a path (`com/example/app`).

---

## 0. The rule

1. **Look here before writing a helper or calling an SDK.** If a core call exists, use it. Don't call Firebase,
   the Google Mobile Ads SDK, Play Core or `Toast.makeText` / `Log` straight from a screen.
2. **The app depends on `:core:platform:bootstrap` only.** It re-exports every core module (`api`), so every import below
   already resolves in `:app`. Never add `implementation(project(":core:integration:ads"))` etc. to the app.
3. **No setup in screens.** Everything is set up once, at start: `App.kt` calls `Bootstrap.inject(this)`, and `boot/AppBoot.kt` runs the `Bootstrap` chain. Screens only call.
4. **Nothing exists for it?** Generic and stateless → add it to `:core:foundation:common` (§5). About ads / analytics / Play →
   the module that owns it, with its README. Not sure → `ASK DEV`.

| Module | Kotlin package | What you call it for |
|---|---|---|
| `:core:foundation:common`    | `<app>.common`    | stateless helpers: clicks, toasts, dp, visibility, extras, formats, `themeColor` |
| `:core:foundation:prefs`     | `<app>.prefs`     | saved settings: `AppPrefs` (shared), `PrefStore` (one line per pref)      |
| `:core:foundation:theme`     | `<app>.theme`     | the `?attr/app*` colours, `AppTheme` (mode, colour, crossfaded switch); see [theme.md](theme.md) |
| `:core:foundation:anim`      | `<app>.anim`      | every animation: enter/exit, attention, loops, press, counters, lists, screen transitions, the spotlight guide, radar / pulse widgets |
| `:core:integration:firebase`  | `<app>.firebase`  | events, logs, Crashlytics, Remote Config values, push                     |
| `:core:integration:ads`       | `<app>.ads`       | every ad, GDPR, `AppActions` (share / rate / links), `ActivityStack`      |
| `:core:integration:playstore` | `<app>.playstore` | in-app update, in-app review                                              |
| `:core:platform:base`        | `<app>.base`      | `BaseActivity` (saved language, app-open switch, bar icons), `BaseViewModel`, `AppLocale` |
| `:core:platform:bootstrap` | `<app>.bootstrap` | the one init chain (called from `boot/AppBoot.kt`), nothing else                              |

---

## 1. The start: `App.kt` is one line, `boot/` does the work (already there)

`App.kt` is `Bootstrap.inject(this)` and never changes. Everything the app sets up at start is in
`app/.../boot/`, one file per concern, and `AppBoot.kt` runs them in order:

| File | What | Change it for |
|---|---|---|
| `AppBoot.kt` | `fun Bootstrap.inject(app)`: the language, the container, the chain, the update dialog | a new start step (a new SDK, a new concern: a new `XBoot.kt`, one line here) |
| `AnalyticsBoot.kt` | the event box look and its shake | the testers' bubble |
| `AdsBoot.kt` | the ads' colours, texts, `setEnabled { }`, events | a premium flag, the ads' look |
| `PlayStoreBoot.kt` | the update Snackbar texts | Play texts |
| `UpdateBoot.kt` | the force-update dialog on every screen | how the dialog shows |
| `Providers.kt` | every module's ServiceProvider | artisan adds a line per module; yours the same way |

The screens are in `app/.../navigation/routes.kt` (`Routes.X opens XActivity::class`): see the `navigation` skill.

```kotlin
// boot/AppBoot.kt
fun Bootstrap.inject(app: Application) {
    AppLanguage.adoptSystemPick()
    Container.boot(Providers.all(app))                                   // multi-module apps
    Bootstrap
        .setTheme(ThemeR.style.AppTheme, mode = AppPrefs.theme)          // first: every module reads AppTheme
        .setRoutes(appRoutes)                                            // navigation/routes.kt
        .setAnalytics(AnalyticsBoot.eventBox(app))
        .setAds(AdsBoot.ads)                                             // setColors / setTexts / setEnabled { true }
        .setPlayStore(PlayStoreBoot.playStore)
        .init(app)
    UpdateBoot.start(app)
}
```

Never put setup code back into `App.kt`, and never in a screen. Older apps (before `boot/`) keep the whole chain
in `App.kt`; artisan writes their routes and container line there.

- Core modules have **no strings of their own** (colours: only the theme module's palette): the app passes its ids (`AdTexts`, `PlayTexts`,
  `AdColors`) and translates them in `values-xx`. `init` throws when a required `setTexts` / `setColors` is missing.
- A block left out of the chain is off: no `.setAds { }` = every `Ads.*` call does nothing.
- Bootstrap wires the glue (app id, Firebase events, logging, Remote Config wait). Never call `Ads.setAppId`,
  `Ads.setLogger`, `Analytics.init` yourself.

---

## 2. `:core:integration:firebase`

```kotlin
// 📊 events: snake_case, ≤ 40 chars; add a row to ai/.../event/event.md
firebaseEvent("settings_share_click")
firebaseEvent("main_category_click", bundleOf("category" to category.key))

// 🪵 logs (never android.util.Log / println: release builds fail checkLogging)
logDebug("loaded ${list.size} items")
logError("save failed", e)
logging("Detail.apply", e)                     // a caught exception you recover from: logcat + Crashlytics non-fatal

// 🧭 a multi-step flow (splash → ad → main), one tag to filter
val flow = logFlow("Checkout")
flow.step("cart loaded"); flow.fail("payment", e); flow.end("paid")

// 💥 Crashlytics
Crash.log("opened detail"); Crash.setKey("premium", true); Crash.record(e, where = "Detail.apply")

// 🎛 Remote Config: one line per key in remote/AdsConstant.kt, then read the property
val show = AdsConstant.showMainNativeAd         // a delegate (remoteString / remoteInt / remoteBoolean / remoteAdUnit …)
lifecycleScope.launch { RemoteConfig.awaitFetch() }   // wait for the first fetch when a screen needs fresh values
RemoteConfig.onApplied { /* values changed live */ }

// 👤 user
Analytics.setUserId(id); Analytics.setUserProperty("plan", "pro")

// 🔔 push (suspend)
lifecycleScope.launch { val token = Messaging.token(); Messaging.subscribe("news") }
```

Switches for debug / release (event box, live ads, log volume, splash wait) are one-liners in
`config/.../config/*.kt` (one file per concern). Deeper: [firebase_module.md](firebase_module.md), [logging.md](logging.md),
[analytics_events.md](analytics_events.md).

---

## 3. `:core:integration:ads`

Every slot is one line in `core/integration/ads/.../AdPlacements.kt` (`Placement.banner(...)` / `Placement.native(...)`, unit and
switch from `AdsConstant`). Screens pass the placement and a container from the binding.

```kotlin
// 📏 banner / 🧾 native: in onCreate; owner = the Activity or a Fragment's viewLifecycleOwner
Ads.banner(this, AdPlacements.home, binding.homeBanner)
Ads.native(this, AdPlacements.detailNative, binding.detailNative, cache = true)   // cache: same ad after rotation

// ⏩ preload a native for the next screen, then show it there
Ads.preload(AdPlacements.language)                                  // on the screen before
Ads.nativePreloaded(this, AdPlacements.language, binding.langNative, cache = true)

// 🎬 interstitial before an action / on back (pacing decides if one shows; the block always runs)
Ads.inter(this, "main_open_detail") { start<DetailActivity> { putExtra(EXTRA_ID, id) } }
Ads.interThenFinish(this, "detail_back")                          // back: inter, then finish()

// 🚀 splash, 🛡 consent, 🚪 exit sheet
Ads.splash(this) { /* next screen */ }
Ads.consent(this) { canRequestAds -> }                              // the GDPR form, before ads
ExitAdDialog.attach(this)                                           // home screen onCreate: back opens the exit sheet

// 🙈 app-open ad
Ads.noAppOpen()                                                     // skip it once (leaving to another app)
// or per screen: override val screenConfig get() = super.screenConfig.copy(showAppOpenAd = false)

// 🔗 leave the app (they already skip the next app-open ad and toast when no app can open it)
AppActions.shareApp(this, getString(R.string.share_app_message, appName, AppActions.storeLink(this)))
AppActions.rateApp(this); AppActions.openPrivacyPolicy(this); AppActions.openUrl(this, url)
AppActions.sendFeedback(this, AdsConstant.FEEDBACK_EMAIL)
AppActions.privacyOptions(this)                                     // show the row only if AppActions.isPrivacyOptionsRequired
binding.version.text = AppActions.versionName(this)

// 🗂 other open screens
ActivityStack.finishAllExcept(MainActivity::class.java)             // back to Main, close the rest
ActivityStack.isOpen(MainActivity::class.java)
ActivityStack.recreateAllExcept(SettingsActivity::class.java)       // after a theme / language change
ActivityStack.isInBackground
```

Deeper: [wire_ad.md](wire_ad.md) (recipes A–J), [ads.md](ads.md) (pacing, More Apps, gotchas).

---

## 4. `:core:integration:playstore`

```kotlin
InAppUpdate.check(this)                       // home screen onCreate ONLY (registers an activity result)
InAppUpdate.check(this, immediate = true)     // full-screen update
InAppUpdate.onDownloaded = { activity, complete -> /* own UI instead of the "Restart" Snackbar */ }

InAppReview.request(this)                     // after a happy moment, never from a button
InAppReview.request(this) { next() }          // onDone runs whether the card showed or not
// a "Rate" button is AppActions.rateApp (the store page): Play may show no card at all
```

Texts come from `PlayTexts` in the chain (§1). More: `core/integration/playstore/README.md`.

---

## 5. `:core:foundation:common`

Import and call, nothing to set up. Rules and full list: `core/foundation/common/README.md`.

| You want                         | Write                                                           | Import from          |
|----------------------------------|-----------------------------------------------------------------|----------------------|
| a click (ignores double taps)    | `binding.save.onClick { ... }` (`debounceMs = 600`)             | `common.ui`          |
| show / hide                      | `view.isVisible = cond` (GONE), `view.isInvisible = cond`       | `androidx.core.view` |
| edge-to-edge                     | nothing: BaseActivity, from `ScreenConfig.insets`               | `base`               |
| dp → px                          | `16.dp`, `1.5f.dp`                                              | `common.ui`          |
| keyboard                         | `view.showKeyboard()`, `view.hideKeyboard()`                    | `common.ui`          |
| a toast                          | `toast(R.string.saved)`, `toast("Saved", long = true)`          | `common.context`     |
| copy                             | `copyToClipboard(text, label = "token")`                        | `common.context`     |
| open a screen                    | `start<SettingsActivity>()`, `start<X> { putExtra(K, v) }`      | `common.context`     |
| dark mode now                    | `isDarkMode`                                                    | `common.context`     |
| a Parcelable extra               | `intent.parcelable<Item>(KEY)`, `bundle.parcelable<Item>(KEY)`  | `common.context`     |
| online?                          | `isOnline { logging("X.isOnline", it) }`                        | `common.net`         |
| mask a phone number for logs     | `maskNumber(phone)`                                             | `common.text`        |
| sizes, times, dates              | `bytes.toReadableSize()`, `millis.toClock()`, `millis.toDate()` | `common.text`        |
| a callback that runs once        | `val done = once<Boolean> { ... }`                              | `common.func`        |

**Adding a helper:** only when a second place needs it, and it is generic. Put it in the topic file (one file per
topic, box header, one KDoc line), keep it pure (no `object` with a `var`, no top-level `var`, no cached `Context`,
no project dependency, no logging: take `onError: (Exception) -> Unit = {}`), add a unit test if it's plain Kotlin,
and add a row to the README table and to §5 here. Check core-ktx first (`isVisible`, `bundleOf`, `toUri`,
`doOnLayout`, `edit { }` already exist).

---

## 5b. `:core:foundation:anim`

Import and call; `Anim` starts from `AnimConfig` (`config/anim.kt`) on its own. Off (a switch or the system's
"remove animations") → every call lands on its end state at once. Full list, rules and "add an animation":
`core/foundation/anim/README.md`.

| You want                                   | Write                                                                     | Import from       |
|

---

## 6. I want to … → call

| I want to …                                        | Call                                                              |
|----------------------------------------------------|-------------------------------------------------------------------|
| count a tap / screen / result                      | `firebaseEvent("x_y")` + row in `event.md`                        |
| log a caught error                                 | `logging("Where.what", e)`                                        |
| make something switchable from the console         | a line in `AdsConstant` + read the property                       |
| show an ad in a screen                             | `Ads.banner` / `Ads.native` with an `AdPlacements` slot           |
| show an inter before opening something             | `Ads.inter(this, "from") { open }`                                |
| close a screen with an inter                       | `Ads.interThenFinish(this, "x_back")`                             |
| share the app / rate / open a link / mail          | `AppActions.*`                                                    |
| go back to Main and close the rest                 | `ActivityStack.finishAllExcept(MainActivity::class.java)`         |
| ask for an update / a review                       | `InAppUpdate.check` (home onCreate) / `InAppReview.request`       |
| toast, click, dp, show/hide, open a screen, copy   | `:core:foundation:common` (§5)                                               |
| animate a view, a list, a screen change            | `:core:foundation:anim` (§5b)                                     |
| show a first-run tour of a screen                  | `guide("x_v1") { step(...) }.showOnce()` (§5b)                    |
| anything else (rewarded ad, Compose ad, billing …) | no API: **stop, `ASK DEV`**                                       |

---

## 7. Install in a new app

1. **Copy** `core/foundation/common`, `core/foundation/anim`, `core/integration/firebase`, `core/integration/ads`, `core/integration/playstore`, `core/platform/bootstrap` (without `build/`), and
   in `settings.gradle.kts`:
   ```kotlin
   repositories { google(); mavenCentral(); maven("https://jitpack.io") }   // jitpack: event-box (:core:integration:firebase)
   include(":core:foundation:common"); include(":core:foundation:anim"); include(":core:integration:firebase"); include(":core:integration:ads"); include(":core:integration:playstore"); include(":core:platform:bootstrap")
   ```
2. **Catalog:** copy the aliases each `core/*/build.gradle.kts` uses from `gradle/libs.versions.toml` (Firebase BOM,
   `timber`, coroutines, `event-box`, `ads-mobile-sdk` — the next-gen SDK, never `play-services-ads` — `ump`,
   `facebook-shimmer`, `play-app-update`, `play-review`, `androidx-core-ktx`, `androidx-activity-ktx`, `material`,
   `androidx-recyclerview`, `androidx-lifecycle-runtime-ktx`)
   and the `google-services` / `firebase-crashlytics` plugins.
3. **`app/build.gradle.kts`:** plugins `google.services` + `firebase.crashlytics`, `viewBinding = true`,
   `implementation(project(":core:platform:bootstrap"))` (no other core module), and as the **last line**
   `apply(from = rootProject.file("core/integration/firebase/debug_config.gradle"))` (fills `${admobAppId}`).
4. **`google-services.json`** in `app/`, `package_name` = `applicationId`. Missing → `ASK DEV`.
5. **Manifest:** `android:name=".App"` and
   `<meta-data android:name="com.google.android.gms.ads.APPLICATION_ID" android:value="${admobAppId}" />`.
   The modules already declare `INTERNET` / `ACCESS_NETWORK_STATE`.
6. **`boot/`:** the start in §1 (`App.kt` = `Bootstrap.inject(this)`), with the app's `AdColors`, `AdTexts`, `PlayTexts` and their strings in
   `strings.xml` + `values-xx`.
7. **Config:** `config/app.kt` + `config/ads.kt` (`AppConfig.EVENT_BOX`, `AppConfig.LIVE_ADS`; live AdMob id `""` → `ASK DEV`; each
   `const val` on one line, gradle reads them as text) and `remote/AdsConstant.kt` (keep the keys, empty the
   `live =` ids). Console template: `ai/src/main/java/ai/assets/remote_config_template.json`.
8. **Slots and screens:** the new app's slots in `AdPlacements.kt` ([wire_ad.md](wire_ad.md)); splash
   `Ads.splash`, home `ExitAdDialog.attach` + `InAppUpdate.check`; ask where `Ads.consent` goes (usually splash).
9. **Another package name:** change every `core/*/build.gradle.kts` `namespace`, the `package` / `import` lines and
   folders under `core/`, and the `"<app>.firebase"` string in `core/integration/firebase/debug_config.gradle`
   (miss it and the app silently gets the **test** AdMob id). Then searching the old package in `core/` and `ai/`
   must find nothing.
10. **A new core module:** `include` it, `api(project(":core:<x>"))` in `core/platform/bootstrap/build.gradle.kts`, a
    `setX { }` step + one line in `Bootstrap.init`, a README, and a row in §0 here.

**Verify:** `./gradlew :app:assembleDebug`, `./gradlew checkLogging` (`Logging guard: OK`), and
`checkReleaseSwitches` (warns on a debug setup: report it). On device (`VERIFY ON DEVICE`): the event box bubble,
logcat `RemoteConfigAudit` lists the keys, a test ad loads with the "Ad" badge, the splash moves on in time.

---

## Checklist

- [ ] Found the call in §2–§6 (or the module README) before writing any helper or SDK call
- [ ] Only `:core:platform:bootstrap` in the app's dependencies; imports from the packages in §0
- [ ] New event → row in `ai/.../event/event.md`; new remote key → one line in `AdsConstant`
- [ ] New ad slot → one line in `AdPlacements` (see [wire_ad.md](wire_ad.md))
- [ ] New user-facing text of a core module → the app's `strings.xml` (+ `values-xx`) passed via `XTexts`, never a
      `res/` in the core module
- [ ] New generic helper → `:core:foundation:common` with its rules, README row and §5 row
- [ ] Install: every step of §7, `debug_config.gradle` last in the app build file, live ids marked `ASK DEV`
- [ ] `./gradlew :app:assembleDebug` passes
- [ ] Motion → `:core:foundation:anim` calls (§5b), never `view.animate()` in a screen; a new tour key → its
      `guide_<key>_*` rows in `event.md`

## Gotchas

- **`InAppUpdate.check` after `onCreate` does nothing** (it logs and returns): it registers an activity result.
- **`Ads.inter`'s block always runs**, ad or not. Put the navigation inside it, not after it.
- **`setEvents` in `setAds` is an extra listener.** Don't call `firebaseEvent` in it: ad events would count twice.
- **`AppActions` already calls `Ads.noAppOpen()`**; don't add another before it.
- **`onClick` drops a second tap within 600 ms.** For rows that must react to fast repeated taps, pass
  `debounceMs = 0`.
- **`isOnline` returns `true` when the check fails** (never blocks a feature by mistake). Pass `onError` to log it.
- **`.dp` uses the system density** (`Resources.getSystem()`), right for layout sizes in code; not for a
  `Configuration`-overridden context.
- **`debug_config.gradle` must be the app build file's last line**, or `${admobAppId}` doesn't resolve and the
  manifest merge fails. **No JitPack repo** → `event-box` doesn't resolve and `:core:integration:firebase` fails to sync.
- **Core modules are Kotlin-only.** A string, colour or layout a module shows comes from the app through its
  `setTexts` / `setColors`; don't add `res/values` to a core module. Two exceptions carry their own defaults so
  they wire in one step: `:core:foundation:theme` (the scheme) and `:core:foundation:anim` (`anim_*` colours,
  the guide's texts in the app's languages, `res/anim` transitions). The app overrides one by redefining its name.
- **`animateItems()` once per list**, after `adapter` is set (calling it again returns the same controller). After
  a reload call `replay()`, not `animateItems()` again.
- **`pressScale` / `pressBounce` take the view's `OnTouchListener`.** A view with its own touch listener can't
  have both; clicks and long clicks are untouched.

## Connected

| | |
|---|---|
| Start from | `artisan prompt "..."` |
| Commands | `artisan about`, `artisan list:bindings` |
| Prove it | `artisan check:health` |
| Next to it | [app_map.md](app_map.md), [firebase_module.md](firebase_module.md), [container.md](container.md) |
