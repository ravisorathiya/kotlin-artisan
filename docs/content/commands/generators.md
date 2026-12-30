# Generators (`make:`)

You've set up Firebase before. You'll do it again in the next app: copy the files from the last one, rename the package, find out
at the first crash what you forgot. A generator does that job, the whole of it: the module, its wiring, its texts in every
language, its events.

It writes in your project's own style (Kotlin or Groovy DSL, version catalog or not) and tells you what to do next. Don't
know which one you need? Ask for the list:

```sh
artisan make
```

There's no generator for a single string or a single event. That's one line of code, so you write it yourself, and `check:strings`
and `check:events` tell you if something is missing.

## make:app

The start of a new app. Run it once, in a fresh Studio project:

```sh
artisan make:app                    # a new Studio project becomes the whole app: asks for the colour
artisan make:app --color teal       # a preset: Red, Pink, Purple, Indigo, Blue, Sky, Teal, Green, Lime, Amber, Orange, Brown
artisan make:app --color "#6750A4"  # your own
artisan make:app --multi            # multi-module: :app is the launcher, Main in :feature:main, :domain and :data
artisan make:app --single           # one app module, no question
```

It needs a new Android Studio project ("Empty Views Activity"). When it's done, and has built the app to be sure, you have:

- **The modules.** `:config` and 12 core modules in 3 layers: [the structure](#/architecture/structure).
- **Four connected screens.** Splash, Language, Main and Settings, and the force-update dialog.
- **A theme from your colour**, the brand the same in light and dark: [Theme](#/basics/theme).
- **One line that starts it all.** `App.kt` says `Bootstrap.inject(this)`. The steps are in `boot/`, one file per concern:
  [the lifecycle](#/architecture/lifecycle).
- **The `:ai` workspace**, so an agent knows the project from the first day.
- **Tests that pass.** The last thing you see is the new app's own tests, all green, before you wrote a line: [test](#/commands/checks#test).

It also makes a few choices for you. They're easy to change, and good to know about:

| Choice | Why, or how to change it |
|---|---|
| No screen rotates | `ScreenConfig(orientation = Orientation.SENSOR)` opts a screen out |
| No ad on Settings | People go there to fix something, not to look around |
| Backup is off | A reinstall starts clean, with no old prefs. See `backup_rules.xml` and `data_extraction_rules.xml` |
| Plain HTTP only to the More Apps and remote servers | `network_remote_config.xml` |
| compileSdk and targetSdk 37, minSdk 28 | In the app's build file |
| Kotlin 2.5.0, when the project's is older | The newest Firebase libraries need it. A newer one is kept |

`--no-verify` skips the build at the end, and the tests with it. `--no-test` skips only the tests.

After the colour it asks **Multi-module?** Enter means no, and everything above lands in `:app`. Say yes when the app will grow
features that shouldn't know each other. Then `:app` is only the launcher, Main moves to `:feature:main`, and `:domain` and
`:data` hold what the features share. [Modules and Features](#/architecture/modules) shows how they talk.

Already have an app? `make:app` refuses it, so it can't overwrite your work. Use `make:firebase` and `make:ads` there. To see it done
step by step, follow [Your first app](#/guide/first-app).

## make:feature

A new part of the app, with its first screen and a route to it:

```sh
artisan make:feature editor                 # :feature:editor, wired in
artisan make:feature "photo editor"         # :feature:photo-editor, PhotoEditorActivity, Routes.PHOTO_EDITOR
artisan make:feature                        # asks the name
artisan make:feature editor --layers        # feature/editor/: :presentation, :domain and :data side by side
artisan make:feature editor --context       # EditorViewModel gets the Application (BaseAndroidViewModel)
artisan make:feature editor --needs id      # its route line says: needs "id"
```

You get a screen that opens: `EditorActivity`, `EditorViewModel`, `EditorState`, `EditorAction`, `EditorEvent` and
`activity_editor.xml`, with a toolbar and a back button. There's no factory to write. The ViewModel gets its
`SavedStateHandle` and its dependencies through `screenViewModel { handle -> EditorViewModel(handle) }`.

Any name form works: `photo editor`, `PhotoEditor`, `photo-editor`, `photo_editor`. A trailing Activity / Screen /
Feature is dropped; up to 20 characters.

Where does it go? That depends on the app you have:

- **In a multi-module app**, it's a module of its own, `:feature:editor`, already in the Gradle files and in
  [`navigation/routes.kt`](#/architecture/navigation). Its title is in every language folder and its events in `event.md`. Any
  module opens it with `open(Routes.EDITOR)`. With `--needs id`, that becomes `open(Routes.EDITOR, "id" to photo.id)`.
- **With `--layers`**, it's three modules side by side: `:feature:editor:presentation` has the screens, `:feature:editor:domain`
  has `EditorRepository` and `EditorItem`, and `:feature:editor:data` has `EditorRepositoryImpl`, bound in
  `EditorServiceProvider`. Pick it when the feature has data only it uses. Shared code goes in `:domain` and `:data`.
- **In a single-module app**, the same files go in `app/.../feature/editor/`, with a route.

`artisan purge feature editor` takes it out again.

## make:screen

One more screen in a module you already have:

```sh
artisan make:screen preview                       # asks which module, when there are several
artisan make:screen preview --module :feature:editor
artisan make:screen                               # asks the name
artisan make:screen gallery --context             # BaseAndroidViewModel
artisan make:screen gallery --route               # also Routes.GALLERY, to open it from other modules
artisan make:screen gallery --route --needs album  # ...and its route line needs "album"
```

The same five classes and layout as `make:feature`, without a new module. It picks the package from where it lands: in `:app` it's
`feature.preview`, in `:feature:editor` it's `feature.editor.preview`. The manifest entry, the title and the events come with it.

From the same module, `start<PreviewActivity>()` opens it. To open it from another one, add `--route`.

## make:pipe

Something every screen should be able to do, like blocking screenshots:

```sh
artisan make:pipe back press          # asks what it does, the kind of setting and when it runs
artisan make:pipe pip --kind on-off --when onLeave
artisan make:pipe back press --kind one-of --values DEFAULT,CONFIRM_EXIT,BLOCK
artisan make:pipe privacy --kind several --values NO_SCREENSHOTS,HIDE_OVERLAYS
artisan make:pipe idle lock millis --kind value --type Long --when onResume,onTouch
artisan make:pipe full screen video --kind none
```

You could write that in `BaseActivity`, and so could the next ten people. A [pipe](#/architecture/pipeline) keeps it out of there.
The command writes three things: a setting in `ScreenConfig`, the pipe in `core/platform/pipeline/.../pipeline/pipes/`, and its
line in the timetable, `pipeline/pipeline.kt`. The branches are written too, so you only fill in what each one does.

After that, a screen turns it on with one line: `super.screenConfig.copy(pip = true)`. What that line looks like depends on the
kind you pick:

| Kind | The setting | A screen sets it |
|---|---|---|
| `on-off` | `val pip: Boolean = false` | `copy(pip = true)` |
| `one-of` | `val backPress: BackPress = BackPress.DEFAULT` and the enum | `copy(backPress = BackPress.BLOCK)` |
| `several` | `val privacy: Set<Privacy> = emptySet()` and the enum | `copy(privacy = setOf(Privacy.NO_SCREENSHOTS))` |
| `value` | `val idleLockMillis: Long? = null` (null = off) | `copy(idleLockMillis = 60_000)` |
| `none` | None: no line in the timetable | `copy(pipes = pipeline { FullScreenVideoPipe runs onCreate })` |

`--when` says at which moment it runs: `beforeCreate`, `onCreate` (default), `onContent`, `onResume`, `onLeave` or `onTouch`,
comma separated for more than one. An app from before the pipeline module gets that first.

`artisan list:pipes` shows every pipe and the screens that set it. `artisan purge pipe back press` takes one out again.

## make:guard

A question to ask before a screen opens, like "did they pay?":

```sh
artisan make:guard premium                        # asks who may pass
artisan make:guard premium --on export_hd,batch   # ...and puts it in front of those routes
artisan make:guard signed in --doc "screens for signed-in users"
```

Without a guard, that check sits at every button, and one button forgets it. A guard is Laravel's middleware for screens: it's
asked on the tap, before the screen opens. The file it writes has one question and one answer:

```kotlin title="app/.../navigation/guards/PremiumGuard.kt" {5}
object PremiumGuard : Guard {
    override fun check(route: String) =
        if (allowed) letThrough() else sendTo(Routes.MAIN)

    private val allowed: Boolean get() = true
}
```

It lets everyone through until you change `allowed`, for example to `Premium.active`.

With `--on`, the routes you name get `behind PremiumGuard` in [`navigation/routes.kt`](#/architecture/navigation). Without it, you
write that yourself: `behind(PremiumGuard) { ... }` for a group. `artisan route:list` shows what stands in front of each
route, and `artisan purge guard premium` takes the guard out everywhere.

## make:firebase and make:ads

For an app you already have, one piece at a time. Run either again later, and it brings the module up to date:

```sh
artisan make:firebase          # :core:integration:firebase: Analytics, Crashlytics, Performance, Remote Config, Messaging, Timber, event box
artisan make:ads               # :core:integration:ads: banner, native, interstitial, app open, splash, More Apps
```

Each writes one module and wires it into every other. How to use them is on their own pages: [Firebase](#/integrations/firebase)
and [Ads](#/integrations/ads). These flags change how they're written:

| Flag | Effect |
|---|---|
| `--path :core:x` | Another module path |
| `--no-verify` | Skip the build check after writing |
| `--build` | (`make:firebase`) also assemble the module |

**On a project that already has the module**, the same command updates it. Files you didn't touch are replaced. A file you
changed is kept, with the new version next to it as `.new`. `AdPlacements.kt` and your values in `AdsConstant` are never changed;
only missing keys are added. [Keep a Project Up to Date](#/recipes/update) walks through one.

**It guards your release.** `make:firebase` adds one line to the app's build file, which applies `debug_config.gradle`. From then
on a release build warns when test ads or the event box are still on (`checkReleaseSwitches`), and fails on `android.util.Log`,
`printStackTrace()` or `println()` in app code (`checkLogging`). The AdMob app id comes from `config/ads.kt` the same way.

**It writes your Remote Config keys to a file.** Before every build, `exportRemoteConfig` puts each `AdsConstant` key and its
default in the `:ai` workspace, ready to upload: [Publish the keys](#/integrations/remote-config#publish-the-keys).

**It adds the Gradle plugins when it can.** With `google-services.json` in the app, you get google-services, Crashlytics and
Performance at their latest versions. Without that file the build would fail with them, so it adds none and tells you which to
add later.

## make:network

Calls to your server, with the errors handled:

```sh
artisan make:network
```

It writes `:core:foundation:network`, with Retrofit, OkHttp and Gson inside. Your code sees one function, `safeCall { }`. It
tries again when that helps, notices when there's no internet, and gives you an `ApiResult` instead of an exception.

There's one OkHttp client for the app and a Retrofit per base URL, and the R8 rules for release builds are included. `make:app` and
`make:ads` write this module too, since More Apps fetches its list through it. Run it again to update it. How to call your
first API: [Network](#/basics/network).

## make:database

A place on the phone for what the user makes:

```sh
artisan make:database                                  # asks: the name, the tables, each table's columns
artisan make:database --name photos --tables photo,album --columns "photo=title,sizeBytes:long,note:string?;album=name"
```

With no flags, it's a short conversation:

```text
Database name? [photo_craft.db] ›
Tables? (comma separated, e.g. photo, album) › photos, albums
Columns for photo? (name or name:type, types string/int/long/bool/float/double/date) › title, path, sizeBytes:long, favourite:bool
Columns for album? › name, cover:string?
```

From those answers it writes `:core:foundation:database`: an entity and a DAO per table (`all()` as a Flow, `byId`, `save`,
`delete`, `clear`), `AppDatabase`, `Converters` and `Migrations`, plus `config/database.kt`. A plural becomes singular (photos →
`Photo`), and every table gets `id` and `createdAt`.

There's one database for the whole app. `DatabaseServiceProvider` makes it and binds every DAO, so a repository just takes one as
a constructor parameter. That's also why it needs the multi-module app, with `:domain` and `:data`.

Need another table later? Run it again. The new table comes with its migration, so your users keep their data, and the
tables you have are left alone. `artisan purge database` takes it all out. Queries, migrations and tests:
[Database](#/basics/database).

## make:lang

Every language at once, and again each time you add a string:

```sh
artisan make:lang                     # the 12 languages: values/ + ar bn de es fr hi ja pt ru ur zh
artisan make:lang de pt-BR            # just these
artisan make:lang --module :core:ui   # one module (default: every module with values/strings.xml)
```

Each language gets every string of `values/strings.xml`, in English, marked for translation. Placeholders, plurals and arrays are
copied as written, so the app builds in every language at once. A language that's already there gets only what it's missing, so
it's safe to run again.

It also writes the locale config, so users can pick the app's language in Android 13+ Settings.

::: tip Your own set
`"languages": ["ar", "de", "pt-BR"]` in `artisan.json` replaces the default list.
:::

From adding the languages to translating and checking: [Languages](#/basics/languages).

## bump

A new version before you upload:

```sh
artisan bump patch       # 1.7 -> 1.7.1, versionCode +1
artisan bump minor       # 1.7 -> 1.8,   versionCode +1
artisan bump major       # 1.7 -> 2.0,   versionCode +1
artisan bump code        # versionCode +1 only
```

With a notes or `:ai` workspace, it also starts the folder for the next version's work, so new bugs land in the right place.

## make:bundle

A feature you shipped here and want in another app:

```sh
artisan make:bundle onboarding --since v1.7
```

It collects what changed since a tag or commit into `plan/onboarding/`, with an `apply_bundle.ps1` that applies it again in another copy of the project.

## Notes and plans

Not code this time, but the notes around it. Each command writes a Markdown file, or a line in one:

```sh
artisan make:plan dark-theme       # plans/dark-theme.md (plan/ in the :ai workspace)
artisan make:version 1.9 beta      # workflow/v_1_9_beta/ with overview.md + phase_1.md
artisan make:phase "Login fixes"   # the next phase_<n>.md + its overview row
artisan make:bug --shot            # a bug line in the latest phase, with a screenshot
```

How they fit together: [Notes Workspace](#/workspace/notes).

## From here

These write code into a project. To try the result, use the [phone commands](#/commands/phone). To take something out again,
there's [`purge`](#/commands/tools#remove-what-artisan-made).
