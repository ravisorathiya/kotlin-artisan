# Checks and lists

What's out of sync, missing or left to do: in one table each.

## The app at a glance

Like Laravel's `about`, `config:show` and `route:list`. They read the code each time, so they're never out of date.

```sh
artisan about                  # name, version, AGP, SDKs, core modules, features, routes, providers, release state
artisan config:show            # every switch in the config folder, with its value
artisan config:show ads        # one file: ads, ads.kt or AdsConfig
artisan route:list             # every route, the Activity it opens and its module
```

```
$ artisan config:show app
 config/app.kt  AppConfig
 Switch      Value   Note
 EVENT_BOX   true    release: set false
 LIVE_ADS    false   release: set true
 1 files, 2 switches, 2 not ready for a release.
```

`config:show` flags what a Play Store build needs, with the rules the release build's `checkReleaseSwitches` uses:
`AppConfig.EVENT_BOX = false`, `AppConfig.LIVE_ADS = true`, your id in `AdsConfig.APP_ID_LIVE`, and
`FirebaseConfig.REMOTE_AUDIT_IN_RELEASE = false`. A switch that follows another one says so (`TIMBER = AppConfig.EVENT_BOX`).
`about` sums it up in its Release section, next to whether the signing key is there yet.

```
$ artisan route:list
 Route      Value      Screen              Module            Needs   Only when     Behind
 MAIN       main       MainActivity        :feature:main     -       -             -
 EDITOR     editor     EditorActivity      :feature:editor   "id"    -             -
 FILTERS    filters    FiltersActivity     :feature:editor   -       NEW_FILTERS   -
 EXPORT_HD  export_hd  ExportHdActivity    :feature:export   -       -             PremiumGuard
 SETTINGS   settings   SettingsActivity    :app              -       -             -
 5 routes. Open one with open(Routes.MAIN).
```

It reads [`navigation/routes.kt`](#/architecture/navigation): the last three columns show up once a route has a rule.
A name in `Routes.kt` with no line there shows "no route line" (open() logs and stays put); a line whose name isn't in
`Routes.kt` shows "not in Routes.kt".

## Translations

```sh
artisan check:strings          # one row per module, one column per language
artisan check:strings hi       # one language
artisan check:strings -v       # the keys themselves
```

It counts both missing strings and extra ones (a key left in `values-xx/` after you removed it from `values/`).

## Analytics events

```sh
artisan check:events
```

It compares `firebaseEvent(...)` calls in the code with `event.md`, both ways, and lists names that break the rules (snake_case, under 30 characters). See [Firebase › Events](#/integrations/firebase#events).

## Before a commit

```sh
artisan check:staged           # what the pre-commit hook checks: staged firebaseEvent / string changes
artisan hooks install          # run it on every commit
```

## Code

```sh
artisan list:todo              # TODO / FIXME / HACK, per module
artisan list:todo :app -v      # one module, with the lines
artisan stats                  # Kotlin and Java lines per module, biggest files, notes totals
```

Skip modules with `ignoreModules`, and count more file types with `extraSources`, in [artisan.json](#/guide/configuration).

## Notes and workspace

```sh
artisan status                 # version, phase table and every open item
artisan list:plans             # every plan with its status
artisan list:pipes             # every screen pipe: when it runs, its ScreenConfig setting, the screens that set it
artisan plan:set dark_mode installed   # a plan's stage, and the plan tables with it
artisan plan:sync              # just the plan tables, from the plan files
artisan list:verify            # every VERIFY ON DEVICE item as a checklist
artisan list:verify -md        # as markdown, for a PR
artisan check:links            # links in the notes to a missing file
artisan check:assets           # asset files nothing links to, and links to missing assets
artisan del:asset              # delete asset files (pick one, or all)
```

## Tools

```sh
artisan doctor                 # Java, SDK, adb, phone, git, notes
```
