# 0.26.0: a config folder, one file per concern

Version: 0.26.0
Workflow: v_0_17
Summary: `:core:foundation:config`, like Laravel's `config/`: `app.kt`, `ads.kt`, `splash.kt`, `language.kt`, `anim.kt`... one object each (`AppConfig.LIVE_ADS`, `LanguageConfig.LOADER`), replacing `AppSwitches.kt`; new switches (language loader and first launch, splash minimum, list style); older apps migrate with their values. Docs: "The config folder", with a playable demo.
Status: `[x]` (2026-12-15)

## What the user asked (2026-12-15)

- artisan is like Laravel / Rails; Laravel has a `config/` directory. `AppSwitches` does too many things: one file per
  part (splash, lang, ads, ...), each with many switches, so features scale and each part has one job.
- Names like Laravel's files (`language.kt`, `splash.kt`, `ads.kt`), the look of AppSwitches, `const val MY_VAR_NAME`.
- Docs: every feature gets an animated explainer of how it works (like the Activity → ViewModel → state one).

## Decisions

- A new module `:core:foundation:config`, package `<app>.config`, the lowest module. Firebase and Bootstrap give it to
  their users as `api`; anim and ads depend on it directly.
- One object per file with a `Config` suffix (`Ads`, `Anim`, `RemoteConfig` exist already); short names, the file is
  the scope. The map from AppSwitches is `SWITCH_RENAMES` in `commands/ConfigModule.kt`.
- New switches: `LanguageConfig.LOADER` (enum `LangLoader { RADAR, NONE }`, replaces `LANG_RADAR_SHOW`),
  `LanguageConfig.SHOW_FIRST_LAUNCH`, `SplashConfig.MIN_MILLIS`, `AnimConfig.LIST_STYLE` (enum `ListStyle`).
- The files are the app's: written once, never a value changed. A re-run adds missing switches in a
  `➕ Added by artisan` region.
- Migration on `make:firebase` / `make:ads`: the older AppSwitches fixes run first (DebugConfig rename, missing keys,
  test ids, the wait loader), then the split; unknown switches go to `app.kt`; references rewritten (imports only for
  code use); AppSwitches.kt deleted. A module that now imports config and sees it through nothing gets the dependency.
- `purge` takes config out with the last module that uses it.

## Steps

1. Templates `templates/config/` (9 files + README), `ModuleKind.CONFIG`, dependencies, `CORE_ORDER`.
2. Every template reads its file; `Anim` reads `AnimConfig`; Bootstrap's anim lines go.
3. The new switches in LanguageActivity, SplashViewModel, ListMotion.
4. `debug_config.gradle` reads the folder; the release guard names the file.
5. Migration (`upgradeToConfig`), re-run (`refreshConfigFiles`), purge.
6. Tests, docs (the new page with the demo, every page that named AppSwitches), README, CHANGELOG.

## Done

- `ConfigModule.kt`; `ModuleKind.CONFIG`; the templates; `FirebaseUpdate` (`withConfigImports` for the patched
  Analytics.kt, `currentConfigNotes`), `Purge`, `AppSetup`, `Events`, `AdsModule`, `RemoteConfigJson`.
- Tests: `ConfigModuleTest` (split with values, references and imports, a project migration run twice, missing
  switches, every template reference exists); the Firebase, wiring, stub-style and workflow tests moved to config.
- Docs: `architecture/configuration.md` (the flip-a-switch demo, who reads it, every file, the name map) + SIDEBAR;
  structure (layer chips, table, folders), firebase, ads, animation, lifecycle, conventions, philosophy, release,
  update, first-app, generators; 11 core modules everywhere.
- Docs, 2026-12-15, the user's call: the animated explainers (lifecycle chain, config walk, conventions loop, layer
  stack, phone and skills walks, the Animation page's live demos and Motion Studio) were too busy and told too little.
  They are written steps, tables and code blocks now; `anim-demos.js` and the walk timer are gone, and their CSS. The
  philosophy page keeps its animations. Animations come back later, simpler (memory: animated-docs).

## Verify

- `./gradlew test installDist` passes (166 tests).
- Scratch: `make:app` on a Studio-style project: the 9 config files, no AppSwitches, `assembleDebug` builds,
  `checkReleaseSwitches` names `config/app.kt`, the manifest gets the test app id.
- Scratch migration: an app made by the installed 0.25 artisan, values changed (live ads, live id, radar off, splash
  4500, speed 1.5) → `make:firebase`: every value in its file, the app builds, the manifest has the live id, the guard
  flags only the event box; a second run changes nothing.
- Found on the way, not from this change: the newest Firebase (measurement 24.0.0) is built with Kotlin 2.4, and
  AGP's built-in Kotlin 2.2 can't read it. The scratch build needed `kotlin-gradle-plugin:2.4.21` on the buildscript
  classpath.
- Not yet: the user, on a device: `LOADER = NONE`, `SHOW_FIRST_LAUNCH = false`, `MIN_MILLIS = 2000`, `LIST_STYLE = POP`;
  the docs pages in a browser (headless screenshots checked: philosophy unchanged, conventions as steps).
