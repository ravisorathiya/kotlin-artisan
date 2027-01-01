# 0.25.7: make:network, More Apps on Retrofit (+ 0.25.8 build names)

Version: 0.25.7
Workflow: v_0_17
Summary: `:core:foundation:network` (Retrofit, OkHttp, Gson, coroutines, `safeCall` → `ApiResult`, consumer R8 rules); More Apps fetches through it; `make:network`; 0.25.8: `<Dev>_<App>_v_<versionName>_DD_MM_YYYY` build names
Status: `[x]` (2026-12-12)

## What the user asked (2026-12-12)

- "Add retrofit, coroutines, okhttp stuff for data fetching, seamless data fetching"; then, pointing at
  `ASASASS/.../ads/moreapps/MoreApps.kt`: More Apps must fetch with Retrofit, with the OkHttp dependencies and the
  ProGuard rules.
- 0.25.8: build files named `DevName_AppName_v_<versionName>_DD_MM_YYYY.apk/aab`. The developer name is dynamic
  ("asked in prompt").

## Decisions

- A shared foundation module (not inside ads): every module fetches through one client. make:app, make:ads (also
  on update) and `make:network` write it. Ads.init calls `Network.init(app) { log }` (Bootstrap is the app's file).
- R8 rules in the module's `consumer-rules.pro`, so apps get them without artisan's `app/proguard-rules.pro`.
- OkHttp: the newest stable whose AAR fits the app's compileSdk (5.5.x needs 37 → 5.4.0 on 36), read from the
  AAR metadata. Retrofit 3.
- Developer name: asked on the first build, kept in `release/developer.properties` (git-ignored); no terminal → `Dev`.
  App name = the project folder. Debug builds end in `_debug`.

## Tried on a copy of ASASASS (2026-12-12)

- `make:ads` (update): the network module created, `MoreApps.kt` and `Ads.kt` updated (unedited), the ads build
  file got the network line, catalog: retrofit 3.0.0, okhttp 5.4.0.
- First try picked OkHttp 5.5.1: `checkReleaseAarMetadata` failed (compileSdk 37). Fixed with the AAR check.
- Debug build side by side (`.dbg` suffix in the copy, uninstalled after): `more_apps_load` → `more_apps_success`
  in 1 s; Logcat tag `OkHttp`: `--> POST .../index.php`, `<-- 200 OK (158ms, 2442-byte body)`. Airplane mode:
  `more_apps_fail` at once, no request, no crash.
- `make:apk --release`: built (`Dev_ASA_v_1.0_12_12_2026.apk`, 10.4 MB), installed over the user's ASASASS (same
  key): launch → Main, no crash. ASASASS has no google-services.json, so events can't be seen in Analytics.

## Done

- `templates/network/` (Network, ApiResult, SafeCall, consumer-rules, README, manifest); `ModuleKind.NETWORK`,
  `CORE_ORDER`, deps, `NetworkModule.kt` (`make:network`, `okhttpVersion`, `newestFitting`, `aarMinCompileSdk`).
- `MoreApps.kt.stub` on Retrofit; `Ads.kt.stub` `Network.init`; ads build line; `upgradeAdsBuild` adds it.
- `purge network` (+ removed with ads/firebase when unused); skill `network.md`; docs `basics/network.md`, SIDEBAR,
  generators.md, index.md, README, structure.md, 10 core modules.
- Build names (`buildFileName`, `developerName`, `developer.properties` in the release `.gitignore`).
- Tests: AdsModuleTest (module, rules, More Apps, upgrade, OkHttp step-down), BuildTest (names, developer file).

## Verify

- [ ] The user: `artisan make:ads` on ASASASS, then `make:apk --release --install`; More Apps shows.
- [ ] A fresh `make:app` builds with the module.
