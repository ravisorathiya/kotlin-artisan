# Skill: Feature flags (config/features.kt, `.isOn`, Remote Config, `artisan app:flag`)

Use it when a feature should ship turned off, roll out to some users, or be switched off remotely without a release.
The app's flags are one line each in `config/.../config/features.kt`. No library: `flag()` and `Flags`
are in the config module (`Flags.kt`), and `Analytics.init` connects them to Remote Config.

## 1. Add one

```kotlin
// config/features.kt, inside object FeaturesConfig, above "artisan: add your flags above this line"
val NEW_EDITOR by flag(false)                         // Remote Config key: new_editor
val PAYWALL_V2 by flag(false, key = "paywall_two")    // only when the key must differ
```

- The name in capitals; `false` for a new feature (ship it off), `true` for one Remote Config may turn off.
- Nothing else to wire: the next build puts it in `ai/.../assets/remote_config.json` (exportRemoteConfig).

## 2. Read it

```kotlin
if (FeaturesConfig.NEW_EDITOR.isOn) open(Routes.NEW_EDITOR) else open(Routes.EDITOR)
binding.btnPaywall.isVisible = FeaturesConfig.PAYWALL_V2.isOn
```

A whole screen behind a flag: one word in `app/.../navigation/routes.kt`, no `if` at the buttons:
`Routes.FILTERS opens FiltersActivity::class onlyWhen FeaturesConfig.NEW_FILTERS` (the `navigation` skill).

- Read it where it's used, at that moment. Never copy it into a field, a companion or a `lazy` at start-up: Remote
  Config answers after the splash.
- Guard the feature's entry (the button, the route, the screen it opens), not every line inside the feature.
- A ViewModel reads it in `load()` or an action, and puts the result in its state.

## 3. Who decides (first answer wins)

1. A test: `Flags.fake(FeaturesConfig.NEW_EDITOR, true)`, `Flags.reset()` after.
2. The phone, debug builds only: `artisan app:flag new_editor on|off|reset` (restarts the app).
3. Remote Config: the key `new_editor` = true / false / yes / no / 1 / 0.
4. The default in `features.kt`.

## 4. Check it

- `artisan config:show features`: every flag, default and key. `artisan about` lists them too.
- `artisan app:flag`: the phone's overrides. Try both values on the phone (`app:flag x on`, then `off`).
- Logcat `RemoteConfigAudit`: each flag as `MISSING` / `OVERRIDE` / `MATCH`, and the value the app reads now.

## 5. Remove one

On for everyone and staying: delete its line in `features.kt`, every `.isOn` check (keep the "on" branch), and its
key in the Firebase console. The build fails on any check you missed.

## Not a flag

- Ads off for a build: `AdsConfig.ADS_ENABLED = false` (config/ads.kt). Premium: `setEnabled { }` in `Bootstrap.setAds`.
- A value that isn't on/off (a URL, a count, a colour): a `by remote...` property in AdsConstant, or a switch in
  the config file of its concern.
- A per-screen behaviour: a `ScreenConfig` setting (the screen-pipeline skill).

## Gotchas

- `FeaturesConfig.X.isOn` in a `const val` or an annotation won't compile: it's read at run time.
- The phone's override needs the debug build installed (`artisan app:install`); `run-as` refuses a release build.
- A flag read before `Analytics.init` (in an Application field) is always its default.

## Connected

| | |
|---|---|
| Start from | `artisan prompt "..."` |
| Commands | `artisan config:show features`, `artisan app:flag` |
| Prove it | `artisan app:flag <name> on`, then the same with `off`, on the phone |
| Next to it | [remote_keys.md](remote_keys.md), [navigation.md](navigation.md) |
