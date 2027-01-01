# 0.22.0: make:app, a whole app in one run

Version: 0.22.0
Workflow: v_0_17
Summary: `make:app`: a new Studio project becomes the whole app (5 core modules from ArtisanPlay, Splash / Language / Main / Settings, SDK 36/36/26); make:firebase and make:ads on the same templates
Status: `[x]` (published in 0.24.0, 2026-12-10) (2026-12-08). Asked 2026-12-08. Direction: [direction.md](../direction.md).

## Why

The user built a working, opinionated demo: `D:\add_ons\projects\me\ArtisanPlay` (read only, never edited). It has
5 core modules and an app wired on one `Bootstrap` chain. artisan should reproduce that setup in a new project in
one run, instead of the user copying it by hand.

## Decisions (the user, 2026-12-08)

- **One command, `make:app`.**
- **Upgrade the templates:** `make:firebase` and `make:ads` write the same ArtisanPlay modules as `make:app`
  (`templates/{common,analytics,ads,playstore,bootstrap}`).
- **Target: a new Android Studio project** ("Empty Views Activity"). Refuse when a core module or an Application
  class is already there.
- **Main screen: an empty shell**: a toolbar with Settings, a banner, the exit sheet.
- **No ad in Settings.** The ArtisanPlay settings native was only a demo.
- **Settings: two groups, then the version** (2026-12-08): language + theme; share, rate, privacy policy; the version
  as plain text at the bottom. Nothing else (no feedback, no privacy options, no premium, no developer rows).
- **SDK levels: compileSdk / targetSdk 36, minSdk 26** (2026-12-08), on the app and every core module.
- Out of scope: onboarding, category, preview, favourites, the Firebase demo screen, premium / billing (that's
  `make:billing`, next).

## Steps

1. Import the core modules: `ai/src/main/java/ai/scripts/import_core.py` copies ArtisanPlay's `core/*` into
   `src/main/resources/templates/<dir>/` (`{{APP}}` = app package, `{{R}}` = module namespace) and writes
   `files.txt`. Hand-trimmed after: `AdsConstant`, `AdPlacements`, `DebugConfig`.
2. App templates in `templates/app/` (screens, base classes, layouts, flags, strings in 12 languages, `app_styles.xml`
   with `{{THEME}}.Splash`).
3. `CoreTemplates.kt` (files.txt loader), `ModuleKind` COMMON / PLAYSTORE / BOOTSTRAP, `planAnalyticsModule(...,
   wire = false)`.
4. `AppSetup.kt`: `make:app`, `writeCoreModules`, `planAppScreens`, `setSdkLevels`, `ensureCommonModule`,
   `useCommon`.
5. make:firebase / make:ads: `:core:common` first when missing; views only (no `--ui`); new events and keys.
6. purge: `:core:common` goes with firebase when nothing uses it.
7. `:ai` skills `bootstrap.md` and `wire_ad.md` (from ArtisanPlay, made generic).
8. Docs: `modules/app.md` + SIDEBAR, `commands/generators.md`, `commands/index.md`, the ads pages on the new API,
   README, CHANGELOG 0.22.0.

## Done

- `./gradlew test installDist` passes. `AppSetupTest`: a Studio-shaped project becomes the app (5 includes, the app
  on `:core:bootstrap` only, SDK 36/36/26, manifest, no ad in Settings, no demo package, no `{{`, no `<?xml` after the
  marker), refusal on a second run, the app's own MainActivity is asked about, SDK levels in every form.
- A real build in the scratch folder: a Studio "Empty Views Activity"-shaped project (AGP 9.5.3), `artisan make:app`,
  then `:app:assembleDebug` OK, `checkLogging` OK, `lintDebug` with no errors. Found and fixed on the way:
  - `<?xml ?>` after the managed marker broke the resource merger (`managedXml` drops it now);
  - the latest Firebase BOM needs Kotlin 2.4, AGP 9.5.3 has 2.2: make:app's verify steps the BOM down (34.19.0);
  - lint: `WAKE_LOCK` for Analytics; `app_name` untranslated in the 11 new folders (now `translatable="false"`).
- make:app's verify checks every library against compileSdk 36 (`:app:checkDebugAarMetadata`); one that needs more
  steps down to the newest version that fits (`fitCompileSdk`). Today every latest version fits 36.
- Installed locally: `artisan version` = 0.22.0.
- Docs: `docs/content/generators/app.md` (the walking guide, real output from a clean run), the bootstrap README
  rewritten, the playstore README unwrapped, `wire_ad.md` examples moved off Settings, "bridge" renamed to Bootstrap
  in the ads README. event.md gets the screens' and Play Store events; `check:events` reads modules' `event("...")`
  and `AdPlacements.kt`. On a clean NotesApp: make:app OK, check:events agrees, lintDebug no errors, checkLogging OK.
- GDPR consent is ready (`Ads.consent`) but not called by the generated splash: the guide shows the wrap.

## Open

- **VERIFY ON DEVICE** (the user): Splash → Language (native + interstitial on Done) → Main (banner, exit sheet on
  back) → Settings (no ad) → Language from Settings (no ad) → back. With a real `google-services.json`.
- The ads generator guide (`docs/content/generators/ads.md`) still shows the 0.21 file listing in its sample output;
  regenerate it from a real run.
- `make_update.md` (0.24.0) overlaps `:core:playstore` now: ask the user whether make:update is still needed.
