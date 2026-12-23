# Feature flags

::: tip Ship it off, turn it on later.
A flag is one line in `config/features.kt`. The code checks `.isOn`. Remote Config turns it on for everyone, or for a
share of users, with no new release. Your phone can try it first.
:::

Laravel has Pennant. An artisan app has `FeaturesConfig`, in the config folder next to every other switch:

```kotlin title="config/.../config/features.kt"
object FeaturesConfig {
    val NEW_EDITOR by flag(false)                          // Remote Config key: new_editor
    val SHARE_SHEET by flag(true)                          // on; Remote Config can turn it off
    val PAYWALL_V2 by flag(false, key = "paywall_two")     // a key of your own
}
```

```kotlin title="Anywhere in the app"
if (FeaturesConfig.NEW_EDITOR.isOn) openNewEditor() else openEditor()
binding.btnShare.isVisible = FeaturesConfig.SHARE_SHEET.isOn
```

A whole screen behind a flag needs no `if` at all: one word in [navigation/routes.kt](#/architecture/navigation).

```kotlin title="app/src/main/java/<pkg>/navigation/routes.kt"
Routes.FILTERS opens FiltersActivity::class onlyWhen FeaturesConfig.NEW_FILTERS
```

No library and no setup: the config module has `flag()`, and `Analytics.init` connects it to Remote Config.

## Who decides

The first one that answers wins:

| # | Source | Set with | Where it counts |
|---|---|---|---|
| 1 | A test | `Flags.fake(FeaturesConfig.NEW_EDITOR, true)`, then `Flags.reset()` | tests |
| 2 | Your phone | `artisan app:flag new_editor on` | debug builds only |
| 3 | Remote Config | the key `new_editor` = `true` in the Firebase console | every user |
| 4 | The default | `flag(false)` in `features.kt` | when nobody else answers |

Remote Config takes `true` / `false`, `yes` / `no`, `1` / `0` or `on` / `off`. A condition in the console (a country,
an app version, a percentage of users) turns a flag on for some users only.

## Try it on your phone

```sh
$ artisan app:flag
 Flag         Key           Default   Phone
 NEW_EDITOR   new_editor    off       -
 SHARE_SHEET  share_sheet   on        -

$ artisan app:flag new_editor on
 NEW_EDITOR = on on this phone (debug builds only). The app restarted.
```

artisan writes the override into the app's own storage with `run-as`, so there's no receiver in the app, and a release
build ignores the file even if it's there. `artisan app:flag new_editor reset` takes it back.

## Publish it

Every flag goes into `ai/src/main/java/ai/assets/remote_config.json` with its default, next to the ad keys, on every
build. Firebase console › Remote Config › Publish from a file, then change the value there. The `RemoteConfigAudit`
table in logcat shows each flag: `MISSING` (only the default), `OVERRIDE` (Firebase changed it) or `MATCH`, and what
the app reads now.

```sh
artisan config:show features   # every flag, its default and its key
artisan about                  # the flags, in the artisan section
```

## Rules

- Read a flag when you use it, never keep it in a field at start-up: Remote Config answers after the splash.
- A flag guards a whole feature at its entry: the button, the route, the screen. Not a hundred `if`s inside it.
- Test both values: `Flags.fake(flag, true)` and `Flags.fake(flag, false)`.
- When it's on for everyone and staying, delete the flag, its `if`s and its Remote Config key.
- Ads have their own master switch, `AdsConfig.ADS_ENABLED` ([The config folder](#/architecture/configuration)):
  a flag is for a feature, not for ads.
