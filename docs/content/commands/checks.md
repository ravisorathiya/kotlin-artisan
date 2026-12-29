# Checks and Lists

Is the app ready? Usually you find out by opening ten files. These commands open them for you, and answer in one table each.

## The app at a glance

Like Laravel's `about`, `config:show` and `route:list`. They read the code each time, so they're never out of date.

```sh
artisan about                  # name, version, AGP, SDKs, core modules, features, routes, providers, release state
artisan config:show            # every switch in the config folder, with its value
artisan config:show ads        # one file: ads, ads.kt or AdsConfig
artisan route:list             # every route, the Activity it opens and its module
```

Before a release, this is the one to look at. It says what still has to change:

```sh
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

And this one is the map of the app, one row for each screen:

```sh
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

## The whole app on one page

Tables are good for one question. For all of them at once, there's a page: [See Your Whole App](#/recipes/dashboard).

```sh
artisan app:dashboard            # reads the code, writes the page, opens it
artisan app:dashboard --watch    # keeps the open page up to date while you code
artisan app:dashboard --no-open  # only writes it (scripts, agents)
```

It starts with `app:` but needs no phone.

## What to fix

What would go wrong if you shipped today? This runs every check and puts the worst first:

```sh
$ artisan check:health
 Level   Area       What                                                   Fix
 fix     Release    AppConfig.LIVE_ADS isn't ready for a release           set true
 fix     Ads        7 ad units with no live id: splashAppOpenAd, ...       fill in live = "", or set them in the console
 look    Languages  hi misses 3 texts                                      artisan check:strings hi
 note    Code       2 TODO comments                                        artisan list:todo
 2 to fix, 1 to look at.
```

To watch each fix typed into your own code, open the [dashboard](#/recipes/dashboard) and click the **?** next to an issue.

- **fix**: broken, or not ready for a release.
- **look**: worth a look, like a placement no screen shows, a feature that depends on another feature, or a file over 1,000 lines.
- **note**: good to know.

It only reports. It never stops a build.

Name an area to see only that. To give the fixes to your AI agent, with the lines of your code, use `prompt` with the same names:

```sh
artisan check:health ads           # release, ads, container, routes, modules, events, languages or code
artisan prompt all                 # everything to fix, for your agent
artisan prompt ads                 # one area, or one issue by its id
```

The notes stay out of a prompt unless you name their area or their id. `check:events` and `check:strings` end with their own prompt when they find something. [You and Your Agent](#/workspace/agent).

## What the app is made of

Five lists, each read from the code when you ask:

```sh
artisan list:screens        # every Activity: module, route, layout, ViewModel, events, ads, the screens it opens
artisan list:modules        # what each module uses, what uses it, its size
artisan list:bindings       # what the container binds, and the provider that does it
artisan list:placements     # every line of AdPlacements.kt, and where it's shown
artisan list:keys           # every Remote Config key: default, test and live value
```

They point at what doesn't fit: modules that depend on each other in a circle, a provider missing from `Providers.kt`, a placement shown
nowhere, a live ad id nobody filled in.

## Translations

A string you added last week is still English in eleven languages. Which one was it?

```sh
artisan check:strings          # one row per module, one column per language
artisan check:strings hi       # one language
artisan check:strings -v       # the keys themselves
```

It counts both missing strings and extra ones (a key left in `values-xx/` after you removed it from `values/`).

## Analytics events

Does the list of events still match the code?

```sh
artisan check:events
artisan event:sheet            # rebuild event/event_sheet.xlsx from event.md
artisan event:box              # the Event Box library to its latest version
```

`check:events` compares `firebaseEvent(...)` calls in the code with `event.md`, both ways, and lists names that break the rules (snake_case, under 30 characters). See [Events](#/integrations/events).

## Before a commit

Both checks can run on just the files you're about to commit:

```sh
artisan check:staged           # what the pre-commit hook checks: staged firebaseEvent / string changes
artisan hooks install          # run it on every commit
```

## Code

What did you mean to come back to, and how big has this become?

```sh
artisan list:todo              # TODO / FIXME / HACK, per module
artisan list:todo :app -v      # one module, with the lines
artisan stats                  # Kotlin and Java lines per module, biggest files, notes totals
```

Skip modules with `ignoreModules`, and count more file types with `extraSources`, in [artisan.json](#/guide/configuration).

## Notes and workspace

These read your [notes](#/workspace/notes) instead of the code:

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

And when a command itself doesn't work, check the computer:

```sh
artisan doctor                 # Java, SDK, adb, phone, git, notes
```
