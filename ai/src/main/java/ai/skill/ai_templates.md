# Skill: the `:ai` templates for Android projects

Use it when changing what `artisan make:ai` writes into an Android project. That is **not** this folder: this
folder is kotlin-artisan's own workspace.

## Shape

- Templates: `src/main/resources/templates/ai/` (`README.md`, `skill/*.md`, `scripts/*`). Code: `commands/Ai.kt`
  (`scaffoldAi`, `AI_TEMPLATE_FILES`, `refreshAiTemplates`).
- A skill a generator needs (`make:ads` → `skill/ads.md`) is added to an existing workspace by that generator through
  `refreshAiTemplates`. An edited skill is never overwritten: the new one goes next to it as `.new`.

## Checklist

1. A new skill: the file + a row in `templates/ai/skill/README.md` + a mention in `templates/ai/README.md`
   (`DocsSyncTest` checks both).
2. Add it to `AI_TEMPLATE_FILES` so `make:ai` and `make:ai --refresh-skills` ship it.
3. README "AI agent workspace" table and `docs/content/workspace/ai.md` when the folder layout changes.
4. CHANGELOG: say what existing projects get on `make:ai` again.

## The project-update skill

`templates/upgrade/skill.md` + one `<version>.md` per release. It is not in `templates/ai/skill/`: its text depends on the
project's version, so only `install:skills` and `project:update` write it (`commands/ProjectUpdate.kt`).

## The core module templates (make:app, make:firebase, make:ads)

`src/main/resources/templates/{common,prefs,anim,theme,analytics,ads,playstore,base,bootstrap,app}` come from the
user's ArtisanPlay demo (`D:\add_ons\projects\me\ArtisanPlay`, read only). **The demo is the source of truth**: its
layouts, logic and fixes go in as they are. Each folder has a `files.txt` (`src|test|res|root <path>`, one line per
file) that `CoreTemplates.kt` reads; stubs sit flat by base name. Placeholders: `{{APP}}` (app package) and `{{R}}`
(module namespace).

- To refresh: `python ai/src/main/java/ai/scripts/import_core.py D:/add_ons/projects/me/ArtisanPlay [module ...]`.
  It skips `.new` files and layouts nothing uses. Then:
  - put back the owned files trimmed for a generic app (`AppSwitches`, `AdsConstant`, `AdPlacements`, `AppPrefs`:
    see `plan/delivered/make_app_v3.md`), and anything artisan has that the demo doesn't yet (Analytics' `setShake`);
  - check `git diff`, and diff a generated `core/` against the demo (the plan has the script idea).
- The app's screens (`templates/app/`) are merged by hand from the demo's `feature/{splash,language,main,settings,update}`
  (no onboarding, no premium, no demos, no ad in Settings). Keep the events scannable by `check:events`: literal
  `firebaseEvent("...")` calls, each name under 30 characters.
- Run `AppSetupTest`, then `make:app` on a Studio project in the scratch folder and `:app:assembleDebug lintDebug`.
