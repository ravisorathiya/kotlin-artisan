# 0.23.0: make:app v2: layered core, a theme from one colour, no language flash

Version: 0.23.0
Workflow: v_0_17
Summary: `make:app` v2: 8 core modules by layer (as ArtisanPlay), a theme from one colour (`?attr/app*`, 12 presets or a hex), the theme sheet, no language flash, the `:ai` workspace; make:ai asks only the version; DebugConfig → AppSwitches
Status: `[x]` (published in 0.24.0, 2026-12-10) (2026-12-09). Asked 2026-12-08. Direction: [direction.md](../direction.md). Follows
[make_app.md](make_app.md) (0.22.0).

## Why

The user reworked the ArtisanPlay demo (`D:\add_ons\projects\me\ArtisanPlay`, read only): core modules grouped by
layer, a `?attr/app*` colour scheme, a theme bottom sheet, the language applied in `BaseActivity.attachBaseContext`
(no flash), `PrefStore` through App Startup. make:app should produce that demo in one run, and do all the repetitive
setup of a new app. Separately, make:ai should stop offering make:firebase.

## Decisions (the user, 2026-12-08)

- **Match the demo:** everything except the wallpaper, onboarding, category, preview, favourites and Firebase demo
  screens. Settings keeps today's rows (language, theme; share, rate, privacy; the version), with the theme sheet.
- **Modules by layer, as the demo:** `:core:foundation:{common,prefs,theme}`, `:core:integration:{firebase,ads,playstore}`,
  `:core:platform:{base,bootstrap}`.
- **Colour:** make:app asks: 12 presets plus a custom `#RRGGBB` (`--color`). The palette is built from it.
- **SDK stays 36/36/26**, not the demo's 37/27.
- **make:app writes the `:ai` workspace too.** make:ai, make:firebase, make:ads stay separate commands for an
  existing project.
- **make:ai asks only for the version folder.**
- `DebugConfig` is `AppSwitches` (the demo's name); older projects are renamed by make:firebase / make:ads.
- Event Box 1.6.0 (shake to show / hide): `Analytics.setShake(...)` in the builder, on in make:app's `setAnalytics { }` (the user, 2026-12-09). The minimum is 1.6.0; nothing was removed upstream.

## Steps

1. `scripts/import_core.py` maps the 8 layered demo folders to `templates/<dir>`; owned files re-trimmed.
2. `ModuleKind` has a layered path and the old flat path (`legacyPath`): every lookup goes through `pathIn` /
   `existsIn`. New modules go to the layered paths.
3. `ThemePalette.kt`: 12 presets, HSL tones, on-colours by contrast (white at 3:1); Red = the demo's values.
4. make:app: colour pick, the theme module's `app_colors.xml` from it, `AppTheme` / `AppTheme.Splash`, Studio's
   themes replaced, the grouped include block, then the `:ai` workspace.
5. Purge removes the theme module with the ads when nothing else uses it. make:ads / make:firebase bring an older
   `:core:common` up to date (`refreshCoreCode`) and skip the Analytics wiring when `Bootstrap.init` starts it.
6. Docs: generators/app.md, modules/app.md, new modules/theme.md, commands, README, workspace/ai.md.

## Done

- `./gradlew test installDist`: every test passes (AppSetupTest on the 8 modules and the palette, RenameSwitchesTest,
  the Bootstrap wiring test).
- Scratch copies of a Studio "Empty Views Activity" project:
  - `make:app --color teal`: `:app:assembleDebug` OK, `lintDebug` no errors;
  - `make:app --color "#6750A4"`: build OK, lint without SetTextI18n (the version string has a placeholder now).
- A 0.22 flat-layout copy: make:firebase renames DebugConfig everywhere (artisan's files restamped, not counted as
  edited), leaves App.kt alone; make:ads adds `:core:foundation:theme`, updates `Contexts.kt` in `:core:common`;
  the app builds.
- `make:ai 1.0 alpha` on a plain project: no question, the hint line, no core module added.
- Language › Done from Settings (the user's call): back to Main, the rest closed; a new language runs
  `main.recreate()` under the language screen (not a new Main), and Main's banner has `cache = true` so the same ad
  comes back. `reopenBelow()` is gone. Tests + installDist pass.
- Shake: a fresh make:app (Teal) builds on Event Box 1.6.0 with `.setShake(...)`; the 0.22 copy gets the new Analytics.kt from make:firebase and builds.

## Open

- VERIFY ON DEVICE (the user): Splash → Language (first launch) → Main → Settings; Settings › Language → Done lands on Main in the new
  language, no flash, same banner, back from Main exits;
  Settings › Theme sheet → OK crossfades; light and dark in the picked colour; a shake hides the event box and a
  second shake brings it back.
