# Feature Flags

::: tip Ship it off, turn it on later.
A flag is one line in `config/features.kt`. The code checks `.isOn`. Remote Config turns it on for everyone, or for a
share of users, with no new release. Your phone can try it first.
:::

::: picture
You're building a new room, and the family still lives in the house. So the door stays shut while you work. When the room is ready
you open it, for a few guests first, then for everybody.
:::

A flag is that door. PhotoCraft's new editor is half done, and a crash fix has to go out today: ship both, with the editor's
door shut.

Laravel has Pennant for this. An artisan app has `FeaturesConfig`, in the config folder next to every other switch:

```kotlin title="config/.../config/features.kt"
object FeaturesConfig {
    val NEW_EDITOR by flag(false)
    val SHARE_SHEET by flag(true)
    val PAYWALL_V2 by flag(false, key = "paywall_two")
}
```

The value in the brackets is the default. The name is also the Remote Config key, in lowercase: `new_editor`. Give a `key` when
the console already has another name. Anywhere in the app, ask the flag:

```kotlin title="Anywhere in the app"
if (FeaturesConfig.NEW_EDITOR.isOn) openNewEditor() else openEditor()
binding.btnShare.isVisible = FeaturesConfig.SHARE_SHEET.isOn
```

A whole screen behind a flag needs no `if` at all: one word in [navigation/routes.kt](#/architecture/navigation).

```kotlin title="app/src/main/java/<pkg>/navigation/routes.kt"
Routes.FILTERS opens FiltersActivity::class onlyWhen FeaturesConfig.NEW_FILTERS
```

No library and no setup: the config module has `flag()`, and `Analytics.init` connects it to Remote Config.

## The command to remember

The door is shut for everybody. Open it on your own phone, and walk in first:

```live
app:flag new_editor on
```

Hear "can I see it already?" Your fingers type `app:flag`.

## Who decides

So who says if the flag is on? Four places can. The first one that answers wins:

| # | Source | Set with | Where it counts |
|---|---|---|---|
| 1 | A test | `Flags.fake(FeaturesConfig.NEW_EDITOR, true)`, then `Flags.reset()` | Tests |
| 2 | Your phone | `artisan app:flag new_editor on` | Debug builds only |
| 3 | Remote Config | The key `new_editor` = `true` in the Firebase console | Every user |
| 4 | The default | `flag(false)` in `features.kt` | When nobody else answers |

Remote Config takes `true` / `false`, `yes` / `no`, `1` / `0` or `on` / `off`. A condition in the console (a country,
an app version, a percentage of users) turns a flag on for some users only.

## Try it on your phone

The feature is in the release and nobody sees it. You'd like to, though. `app:flag` lists the flags, and turns one on for your
phone alone:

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

It works on your phone, so let the users have it. Every flag goes into `ai/src/main/java/ai/assets/remote_config.json` with its default, next to the ad keys, on every
build. Firebase console › Remote Config › Publish from a file, then change the value there. The `RemoteConfigAudit`
table in logcat shows each flag: `MISSING` (only the default), `OVERRIDE` (Firebase changed it) or `MATCH`, and what
the app reads now.

Two commands show where the flags stand:

```sh
artisan config:show features   # every flag, its default and its key
artisan about                  # the flags, in the artisan section
```

## Rules

- Read a flag when you use it, never keep it in a field at start-up: Remote Config answers after the splash.
- A flag guards a whole feature at its entry: the button, [the route](#/architecture/navigation), the screen. Not a hundred `if`s inside it.
- Test both values: `Flags.fake(flag, true)` and `Flags.fake(flag, false)`.
- When it's on for everyone and staying, delete the flag, its `if`s and its Remote Config key.
- Ads have their own master switch, `AdsConfig.ADS_ENABLED` ([The Config Folder](#/architecture/configuration)):
  a flag is for a feature, not for ads.

## From here

A flag is for features that come and go. A value that stays and that the console tunes is a
[Remote Config](#/integrations/remote-config) key. To know if the new feature was worth it, log
[an event](#/integrations/events) on both sides of the flag.
