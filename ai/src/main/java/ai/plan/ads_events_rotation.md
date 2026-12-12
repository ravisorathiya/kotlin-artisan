# 0.24.1: no rotation (nosensor), clean ad events, Main native, splash bar, remote_config.json, Performance

Version: 0.24.1
Workflow: v_0_17
Summary: make:app polish: nosensor + `ScreenConfig` switches, ad events `<where>_<ad>_<what>` once each, `admob_init`, `TEST_AD_IDS`, Main SMALL native, app-open loads from Main, splash bar in the ViewModel, no backup, network config, wait loader in AppSwitches, `remote_config.json` export, firebase-perf
Status: `[x]` published (2026-12-11), tag v0.24.1. The device test below is still the user's.

## What the user asked (2026-12-11)

- Rotation off on every screen (manifest), with a `ScreenConfig` switch (off by default). Any other small,
  per-screen switches with sensible defaults are a bonus.
- An `admob_init` event, and load / load-ok / show / dismiss / fail events for every format, never duplicated. The
  language screen logged its show twice.
- Main: a native banner, not the adaptive banner.
- Ad buttons: 16dp corners (language native and More Apps).
- The app-open ad loads from MainActivity, not the splash.
- `network_remote_config.xml` from ArtisanPlay, plus `android:networkSecurityConfig`.
- The splash: a continuous linear bar in place of the spinner. The loader state lives in the ViewModel. It stops
  when the ad shows, and it must not stay stuck after the ad closes.
- A reinstall must not restore the old prefs (backup off).

## Decisions

- `admob_init` is only a rename of `ads_init`. `make:ads` renames the old row in event.md (`renameEventRow`).
- Event names (user, 2026-12-11: "_ok is too weird"): `<where>_<ad>_<what>`, stages `load → success | fail`,
  `show → dismiss`, `click`, `skip`. Banner / native use the **placement** (`lang_native_success`); inter / app-open
  use the **screen** (`language_inter_dismiss`, `main_appopen_load`), loads too. The splash ad is `splash_appopen_*`.
  `fail` is one event with `stage` = load / show. Names stay under 30, so screens and placements stop at 13 (14 for
  a banner / native placement). Preload: `_native_preload`, its result `_success` / `_fail` with `source = preload`.
- The screen name: `ScreenConfig.screenName`, else the class name in snake_case without `Activity`. `BaseActivity`
  implements `AdScreen`. Artisan finds screens with `parseAdScreens` (`class X : BaseActivity()`), writes a
  `<Class> ads` section per screen (`documentScreenEvents`), and `check:events` / purge know them. `make:ads` drops
  the old names first (`dropOldAdEvents`).
- `AppSwitches.TEST_AD_IDS` (user, 2026-12-11): `NEXT_GEN` (`/21775744923/example/…`, the default) or `ADMOB`
  (`ca-app-pub-3940256099942544/…`), served by `TestAdIds`. `make:firebase` adds the switch to an older AppSwitches.
- A cached ad or More Apps card that comes back (a recreate) logs nothing: `_show` is once per ad.
- Main: `Placement.native("main", NativeSize.SMALL)` with `mainNativeAd` / `showMainNativeAd`. The banner example
  stays as a comment in `AdPlacements.kt`.
- The ad tag `ads_badge` is "Ad" and not translatable (it was translated, e.g. Hindi). In the SMALL native, `ads_cta` gets
  `marginEnd` 20dp so it clears the AdChoices "i" (from the user's screenshot).
- Orientation: `nosensor` (the user's pick over `portrait`), in the manifest and in `BaseActivity`.
- `ScreenConfig`: `allowRotation`, `keepScreenOn`, `blockScreenshots` and `hideStatusBar`, all false by default.
- App open: `Ads.loadAppOpen()` arms `AppOpenLoader`. Nothing loads before Main. `appopen_load` carries
  `from = main / reload`.
- Splash: `SplashViewModel` ticks the bar: it creeps to 95%, holds during AD_SHOWING, and FINISHING takes about
  300 ms to 100%, then `SplashEvent.Go`. The Activity collects with `repeatOnLifecycle(STARTED)`. `Ads.splash` gets
  `onAd`. The ad step starts once per ViewModel.
- Backup: `allowBackup="false"`, with `backup_rules.xml` and `data_extraction_rules.xml` excluding every domain
  (device-to-device transfer ignores `allowBackup`). Studio's comment-only files are replaced; edited ones are asked first.
- These go beyond ArtisanPlay on purpose: a later `import_core.py` run must keep them.
- Wait loader (user, 2026-12-11): `interWaitLoader` / `interWaitMillis` are not Remote Config keys any more but
  `AppSwitches.INTER_WAIT_LOADER` / `INTER_WAIT_MILLIS`. `moveInterWaitSwitches` moves them in older projects
  (make:firebase update, make:ads), keeping their values.
- Performance Monitoring (user, 2026-12-11): `firebase-perf` in the Firebase module as `api` (the user's pick: app and
  feature modules can write their own traces), the `com.google.firebase.firebase-perf` plugin in the app and
  `apply false` in the root, version fetched from Google Maven (2.0.2 offline). Only with google-services.json, like
  google-services and crashlytics (`addFirebasePlugins`, shared with the update path). An older module gets both
  from make:firebase (`addPerfMonitoring`). Purge knows the library.
- `remote_config.json` (user, 2026-12-11): `ai/src/main/java/ai/assets/remote_config.json` (the `:ai` workspace, user 2026-12-11: not the app module's
  assets, so it never ships), every
  `AdsConstant` key in Firebase's template format, to publish from a file. `exportRemoteConfig` in
  `debug_config.gradle` rewrites it before every build (only when it changed); make:firebase writes the first copy
  (`RemoteConfigJson.kt`, same rules). Ad units follow `ENABLE_LIVE_AD` (user's pick), an empty live id → test.

## Verified

- `./gradlew test`: every test passes. New checks: 4 × nosensor, `networkSecurityConfig`, backup attributes and
  files, Main native and `loadAppOpen`, splash ViewModel wiring, `_ok` / `_dismiss` in the event lists, and the
  helpers (`setApplicationAttr`, `isStudioBackupRules`, `renameEventRow`).
- A fresh Studio-style "Empty Views Activity" project (AGP 9.5.3) in the scratch folder: `artisan make:app --color
  Blue`, then `:app:assembleDebug: OK`. The Firebase BOM was stepped down to 34.19.0 by hand, as make:app's verify
  does (that verify did not run because the wrapper jar was missing in that copy). In the generated project:
  - 4 × `screenOrientation="nosensor"` (was portrait; the user asked for nosensor 2026-12-11);
  - `networkSecurityConfig`, `allowBackup="false"` and both rules files with excludes;
  - `Ads.native(... AdPlacements.main` and `Ads.loadAppOpen()` in Main;
  - 16dp buttons;
  - the new rows in event.md (`admob_init`, `language_inter_show`, `main_appopen_load`, `lang_native_success`,
    `splash_appopen_dismiss`, `splash_appopen_timeout`, `settings_inter_skip`), none of the old ad names;
  - `TEST_AD_IDS` and its enum in AppSwitches, 7 × `TestAdIds.` in AdsConstant;
  - `check:events`: "event.md and the code agree".
- Installed locally: `artisan version` prints 0.24.1.
- Wait loader + remote_config.json: `RemoteConfigJsonTest` (the template exports its 28 keys in order, test / live,
  commented and unreadable keys, the move with carried values). The Groovy `exportRemoteConfig` ran in a scratch
  Gradle project on the filled stubs: 28 keys, NEXT_GEN test ids; with `ENABLE_LIVE_AD = true`, `TEST_AD_IDS = ADMOB`
  and one live id: that id, the ADMOB test ids elsewhere.
- Performance: `AnalyticsModuleTest` checks the catalog project (`api(libs.firebase.perf)`, the BOM-managed entry,
  the plugin alias at the fetched latest, `apply false`), the Groovy id project offline (`version '2.0.2'`), and an
  older module getting both, once. `PurgeTest` still brings the project back.
- Docs, before the publish (user, 2026-12-11): every 0.24.1 item has its place in the docs site, in the same
  Laravel-style voice: release recipe (Ads rows, a "Publish Remote Config" step, checklist), update recipe ("From
  0.24.0", the real update table), ads (the look, "From 0.24.0", `admob_init`), firebase (intro, Performance, Publish
  the keys with a warning), generators, workspace, structure, README. Stale `REMOTE_CONFIG_TIMEOUT_MILLIS` →
  `AWAIT_REMOTE_FETCH_MILLIS`. The make:firebase update table no longer calls AppSwitches / AdsConstant changes
  "builder added".
- The json moved to the `:ai` assets (user, 2026-12-11): `AnalyticsModuleTest` checks both scaffold orders
  (Firebase then make:ai, as make:app does; :ai then make:firebase) write only
  `ai/src/main/java/ai/assets/remote_config.json`. The Groovy task in the scratch project writes there, and writes
  nothing without an `:ai` workspace. Installed locally again.
- Not checked: Compose / Groovy-DSL projects (make:app writes only into a fresh Studio project), and nothing has
  run on a device.

## Open

- The user: build an app, check `remote_config.json`, publish it in the console once (Publish from a file).
- Device test by the user: no screen rotates. The splash bar holds during the ad and finishes after it. One
  `lang_native_show` after a language change. `main_appopen_load` comes after Main. `language_inter_show →
  language_inter_dismiss`. `TEST_AD_IDS = ADMOB` serves ads too. A reinstall starts at the language
  screen.
