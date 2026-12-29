# Skill: Analytics events (firebaseEvent ↔ event.md ↔ event sheet)

Every Firebase Analytics event the app sends is listed in `event/event.md`, one table per screen. Product, QA and
managers read the generated `event/event_sheet.xlsx`. Use this skill whenever you add, rename, move or remove a
`firebaseEvent(...)` call, or wire analytics into an app that has none.

## 1. Wiring (once per app)

`artisan make:firebase` creates the **`:core:integration:firebase` module** and wires it into every Android module, so
`firebaseEvent(...)` works anywhere. It works out the dependencies itself:

- **Every version is the latest stable one**, fetched when the command runs: the Firebase BOM, Timber, coroutines,
  Event Box, and the google-services / Crashlytics plugins. The project's own version is used only when offline.
  A catalog entry that's behind is moved up (never down).
- **The build is checked.** The latest Firebase may be built with a newer Kotlin than the project uses. If the module
  doesn't compile, the BOM steps down to the newest that does, and artisan says so. `--no-verify` skips the check.
- **Plugins:** in the app's own style (catalog alias or `id`). The library plugin is added where it's missing. With
  `google-services.json`, the google-services and Crashlytics plugins are added to the app.
- **Copied from the app:** compileSdk, minSdk, compileOptions and the Kotlin JVM target.

The module is the app's **central place for Firebase**, under package `<app>.firebase` with one folder per feature (`events/`, `remote/`, `crash/`, `messaging/`, `log/`). One BOM covers Analytics, Crashlytics, Messaging and Remote
Config. Timber and coroutines are `api`, so every module gets them. Import what you use, e.g.
`import <app>.firebase.events.firebaseEvent` and `import <app>.firebase.remote.AdsConstant`:

| File | What's in it |
|---|---|
| `config/*.kt` (`:config`) | the switches: `app.kt` (event box), `events.kt` (bypass rules), `logging.kt` (log tags), `firebase.kt` (Crashlytics, Remote Config) |
| `events/FirebaseEvents.kt` | `firebaseEvent(...)` (top-level and `Context.`), for any thread. The event box part runs on Main through a coroutine. Debug builds warn about bad names |
| `Analytics.kt` | `Analytics.init(app)`: Firebase, a Timber `DebugTree` for debug builds, Crashlytics collection, the [Event Box](https://github.com/JpOriginDev/event-box). Optional builder before `init` (wired into the Application by `make:firebase`): `setIcon(R.mipmap.ic_launcher)`, `setBubbleIconScaleType`, `setBubbleBackgroundColor`, `setBubbleBorderColor`, `setBubbleBorderWidthDp`, `setBubbleCornerRadiusDp` (-1 = round), `setDeltaTime(buttonVisible, shown)` (the clock, off by default), `setStartState(expanded, pinned)`, `setRemoteHolders(...)`. Needs Event Box 1.5.0+ (`setAvailability`, `setBubbleStyle`). Switches stay in `:config` |
| `crash/`, `remote/`, `messaging/` | `Crash.log/record/setKey`, `RemoteConfig.fetch/bool/string/long`, `Messaging.token/subscribe` |
| `log/Logging.kt` | `logging(...)` through Timber; caught errors become Crashlytics non-fatals in release |
| `README.md` | how to use all of it |

A new module that should use it: `implementation(project(":core:integration:firebase"))`.
`artisan event:box` moves Event Box to its latest version.

- Then:
  - google-services in the app (plugin + `google-services.json`), if it isn't there;
  - put `Analytics.init(this)` in `Application.onCreate()`.
- If the app already has its own `firebaseEvent` (top-level or an extension), keep it. The top of event.md says where it lives.
- **Every project needs this setup.** `artisan make:ai` offers `make:firebase` when the app has no `firebaseEvent` yet.
- **Bypass** (`config/events.kt`, fully customisable, snake_case like the names): events kept out of
  the box so it shows what you're testing. They still go to Firebase and logcat.

  | Constant | Default | Effect |
  |---|---|---|
  | `EventsConfig.BOX_BYPASS` | `true` | `false` shows every event in the box |
  | `EventsConfig.BYPASS_SUFFIXES` | lifecycle: `_on_create`, `_on_resume`, `_on_pause`, `_on_destroy`, `_on_backpress`, ... | Name endings to hide (any case; `_onCreate` matches too) |
  | `EventsConfig.BYPASS_PREFIXES` | none | Name starts to hide, e.g. `appopen_` |
  | `EventsConfig.BYPASS_NAMES` | none | Exact names to hide |
  | `EventsConfig.ALWAYS_SHOW` | none | Exact names always shown, even when a rule hides them |
- Already using `OGEventBoxLog` elsewhere (an SDK that shares the box)? Keep one setup: the app's own `firebaseEvent` logs to it.
- **`AppConfig.EVENT_BOX` must be `false` in any release build.** If you turned it on, note it in the task.

## 2. Naming

`<prefix>_<thing>_<action>`. Rules:

- snake_case: lowercase letters, digits and `_`, starting with a letter;
- **under 30 characters** (Firebase allows 40);
- one prefix per screen.

| Kind | Actions | Example |
|---|---|---|
| Lifecycle (every Activity) | `_on_create`, `_on_resume`, `_on_pause`, `_on_destroy` (+ `_on_start`, `_on_stop`, `_on_backpress` when useful) | `home_on_create` |
| Taps | `_click`, `_long_click`, `_swipe`, `_toggle_on` / `_toggle_off` | `home_search_click` |
| Dialogs | `_dlg_show`, `_dlg_dismiss`, `_dlg_ok_click`, `_dlg_cancel_click` | `setting_theme_dlg_show` |
| Permissions | `_ask`, `_grant`, `_deny_1st`, `_deny_2nd`, `_back` + `_setting_show/close/dismiss` | `home_contact_grant` (see permission.md) |
| Ads | `<placement or screen>_<ad>_<load / success / fail / show / dismiss / click>`, ad = `banner`, `native`, `inter`, `appopen` | `language_inter_show` |

- **Too long?** Shorten the words, never the action: `act`, `frag`, `dlg`, `perm`, `noti`, `btn`, `stg`, `lang`.
- **Prefix:** first check that screen's section in event.md and reuse its prefix. Otherwise use the class name without `Activity`/`Fragment` (`SettingsActivity` → `setting_`).
- **If event.md already uses another style** (an older app with PascalCase names), follow it.
- **Never rename a shipped event just for style.** Firebase treats the new name as a new event, so the old history doesn't carry over.

## 3. Keeping it in sync (same change as the code)

| You… | Then |
|---|---|
| Add an event | Call `firebaseEvent("<name>")` and add its row under the screen's `##` heading; `artisan check:events` checks the name and that both agree |
| Remove / comment out a call | Delete its row (commented-out calls are not listed) |
| Rename / split / move | Update or move the row. Splitting `x_toggle` into `x_toggle_on` / `x_toggle_off` means replacing the old row |
| Change the trigger or the Bundle | Update **When**: every Bundle key and its values; say when personal data is **not** logged |
| Add permissions to a screen | The five events per key and the three Settings events (skill/permission.md, section 7) |

**The sheet is generated.** `event/event_sheet.xlsx` is kept simple: two columns, **Event Name** and
**Description**. Each screen is a bold row above its events. The Description is the **When** text of event.md, so
write When for the person reading the sheet:

- Plain words a non-technical reader understands: "User allowed contacts access", not `READ_CONTACTS granted in phoneLauncher`.
- No method names or permission constants. Those go in **Fired from**, which the sheet leaves out.
- Name the Bundle keys and their values, and say when personal data is **not** logged.

It is rebuilt from event.md by `check:events`, `event:sheet` and the pre-commit hook
(`artisan hooks install`). The hook also stages it with event.md. **Never edit the sheet by hand**: edit event.md.
A hand-made sheet with another name is left alone.

## 4. Row format

```markdown
## SettingsActivity

`app/src/main/java/com/example/app/SettingsActivity.kt`

| Event name               | Fired from         | When                                  |
|--------------------------|--------------------|---------------------------------------|
| `setting_on_create`      | `onCreate()`       | Settings screen opened                |
| `setting_theme_dlg_show` | `btnTheme` click   | Theme picker appeared                 |
```

- **Event name** in backticks.
- **Fired from:** the method, view or callback.
- **When:** in user terms, so a non-technical reader understands it.
- Keep the padding the section already uses. One row per event per screen. `logging()` calls are not listed.

## 5. Before finishing

1. `artisan check:events`: it compares code and event.md both ways and lists names that break the rules. It also refreshes the sheet.
2. Grep the files you changed for `firebaseEvent(`. Calls can span lines or pick the name with `if/else`, so search for the names too.
3. VERIFY ON DEVICE: `artisan app:logcat GlobalFirebaseEventNameTag` or the event box, on the paths you changed.
4. Report older mismatches you saw on a screen you touched. Don't silently fix shipped names.

## Connected

| | |
|---|---|
| Start from | `artisan prompt events` (rows and names to fix) |
| Commands | `artisan app:logcat GlobalFirebaseEventNameTag` |
| Prove it | `artisan check:events` |
| Next to it | [firebase_module.md](firebase_module.md), [logging.md](logging.md) |
