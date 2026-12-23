# Phone (`app:`)

Every `app:*` command talks to the phone through adb. Connect a phone with USB debugging on, or start an emulator. With more than one device connected, artisan asks which one to use.

```sh
artisan app          # numbered picker of every phone command
```

## See what each one does

| Run | What the phone does |
|---|---|
| `artisan app:dark on` | The phone switches to the dark theme: check every screen in dark mode in a second. |
| `artisan app:font 1.5` | Huge system font: see which texts overflow or get cut. |
| `artisan app:rotate land` | Locks landscape: does the layout still hold? |
| `artisan app:lang hi` | The app in another of its languages, without touching system settings. |
| `artisan app:demo on` | A clean status bar for store screenshots: 12:00, full battery and signal. |
| `artisan app:text "hello@example.com"` | Types into the focused field from your keyboard: no clipboard, no tapping. |
| `artisan app:grant android.permission.CAMERA` | Grants a permission the manifest asks for, over adb: no dialog to tap through. |
| `artisan app:shot home` | A screenshot, straight into the workspace assets folder (assets/home.png). |

Every one works on any connected phone or emulator; with several, artisan asks which.

## Build and run

```sh
artisan app:install          # gradlew installDebug, then launch      (Ctrl+g i)
artisan app:clean            # gradlew clean (asks first)
artisan app:clear            # wipe the app's data (asks), then launch it fresh
```

## Logcat

```sh
artisan app:logcat                              # pick: this app / crashes only / your tags
artisan app:logcat GlobalFirebaseEventNameTag   # one tag: every analytics event
```

Add your own tags to the picker with `logcat.tags` in [artisan.json](#/guide/configuration).

## Display

| Command | Values |
|---|---|
| `app:dark [on\|off\|toggle]` | Dark theme. `app:dark` alone shows the choices with the current one; Ctrl+g d toggles |
| `app:light` | Light theme |
| `app:font [scale]` | `0.85` small, `1.0` default, `1.15` large, `1.3` larger, `1.5` huge, `2.0` maximum, `reset` |
| `app:rotate [mode]` | `land` lock landscape, `port` lock portrait, `auto` auto-rotate on |
| `app:lang [code]` | One of the app's languages (from its `values-xx/`), or `reset`. Android 13+ |
| `app:demo [on\|off]` | Clean status bar for store screenshots: 12:00, full battery and signal |

## Capture

```sh
artisan app:shot                 # screenshot, named for you   (Ctrl+g s)
artisan app:shot gallery_dark       # your name
artisan app:record               # screen recording; Enter stops   (Ctrl+g r)
artisan app:record repro 20      # 20 seconds
```

Files go to the notes workspace's `assets/` folder (or the `:ai` workspace's). `artisan open:folder assets` shows them, and `artisan del:asset` deletes them.

## Input

```sh
artisan app:text "hello@example.com"     # type into the focused field (no clipboard)
artisan app:open https://example.com/p/1 # open a URL or deep link in the app
artisan app:open photocraft://settings
```

## Permissions

```sh
artisan app:grant                # pick one of the permissions the manifest asks for
artisan app:grant android.permission.CAMERA
artisan app:revoke               # the app restarts
artisan app:reset-perms          # revoke all of them: the first-run flow again
```

## Feature flags

```sh
artisan app:flag                     # every flag in config/features.kt: its key, default and the phone's override
artisan app:flag new_editor on       # on, on this phone; the app restarts
artisan app:flag new_editor off
artisan app:flag new_editor reset    # back to Remote Config, else the default
```

It writes the override in the app's own storage through `run-as`, so it works on a debug build only, and a release
build ignores it. See [Feature flags](#/architecture/flags).

## Mirror

```sh
artisan app:mirror               # show and control the phone on this computer (scrcpy)
```
