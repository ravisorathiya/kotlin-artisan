# Skill: Remote Config keys that don't break at run time

Use it whenever you add, read or change a key in `remote/AdsConstant.kt`, or when an ad or a switch acts differently
in the field than in testing. Anyone with console access can change these values at any time, without a new build.
Typos, wrong types and empty values reach every user at once. Code that reads a key must survive any value.

## 1. How values arrive

`AdsConstant` properties are declared with `remoteString` / `remoteAdUnit` / `remoteInt` / `remoteLong` /
`remoteDouble` / `remoteBoolean` (`remote/RemoteValue.kt`). The **property name is the Firebase key**. Each value
is the local default until the fetch, then the console's value. What each builder already guards:

| Builder | Empty in the console | Bad text in the console |
|---|---|---|
| `remoteString(default)` | keeps the current value | taken as it is |
| `remoteString(default, keepCurrentWhenEmpty = false)` | becomes `""` | taken as it is |
| `remoteAdUnit(test, live)` | keeps the current id; test builds ignore the console | taken as it is |
| `remoteInt` / `remoteLong` / `remoteDouble` | keeps the current value | becomes `invalidFallback` |
| `remoteBoolean` | keeps the current value | `true/yes/1/on`, `false/no/0/off`, anything else keeps the current one |

## 2. Reading a key safely

| Risk | Guard |
|---|---|
| A switch typed `Yes`, `YES`, `yes ` or `true` instead of `yes` | read it with **`.isOn`** (`import <app>.firebase.remote.isOn`): trims, ignores case, takes yes / true / 1 / on. Never `== "yes"` |
| A number that is 0, negative or huge (gap, count, timer) | `coerceIn(min, max)` where it's used: `AdsConstant.googleInterCountDownTimer.coerceIn(0L, 60_000L)` |
| An empty or broken URL / store link | check before use: `url.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: return`, and open links through `AppActions.openUrl` (it catches a missing browser) |
| An `http://` URL | release builds block cleartext unless the host is in `res/xml/network_remote_config.xml`. Use `https://`, or add the host there |
| JSON in a string key | parse in `runCatching { JSONObject(value) }.getOrNull() ?: <default>` |
| Reading before the fetch | the value is the local default. Code that must have the console's value waits: `RemoteConfig.awaitFetch()` |
| Two properties with the same name | the second one is a duplicate key: debug builds stop at start-up with the name, release builds log it and keep the first |
| Renaming a live key | never: old app versions still read the old key. Add the new name with `legacyKeys = listOf("<oldName>")` |
| A live id left empty | the test id is used in release (listed in the debug log). Fill in `live = "..."` or set it in the console |

## 3. Adding a key: the template

```kotlin
// <SCREEN>: <ScreenActivity>
var <screen><Thing>Ad by remoteAdUnit(test = TestAdIds.<format>, live = "")     // live id: ASK DEV
var show<Screen><Thing> by remoteString("yes")                                   // read with .isOn
var <screen><Thing>Seconds by remoteInt(defaultValue = 30, invalidFallback = 30) // coerceIn where used
```

| Placeholder | Meaning |
|---|---|
| `<screen><Thing>Ad` | camelCase, starts with the screen. It is the Firebase key: pick it once |
| `TestAdIds.<format>` | Google's test unit for the format (`banner`, `native`, `interstitial`, `appOpen`) |
| `show<Screen><Thing>` | a `"yes"` / `"no"` switch |

Then publish the key: every build writes `ai/src/main/java/ai/assets/remote_config.json` (Firebase console → Remote
Config → Publish from a file).

## Checklist

1. One line in `AdsConstant`, under its screen's section, with a safe default (the value users get offline).
2. Switches read with `.isOn`, numbers clamped where used, URLs and JSON checked.
3. Never rename a key that is live: `legacyKeys`.
4. Debug run: logcat tag `RemoteConfigAudit` shows each key as `MATCH` / `OVERRIDE` / `MISSING` / `LOCAL MISSING`.
5. Publish `remote_config.json` when keys were added.

## Gotchas

- `== "yes"` turns a placement off silently when someone types `Yes` in the console. Use `.isOn`.
- A default of `"no"` for an ad switch means no ad for users who start offline. Pick the default you want offline.
- `invalidFallback` is used for **bad** text, not for out-of-range numbers: `-5` is a valid Int. Clamp it.
- The console's value can change while the app runs (live updates). Read the property at the point of use, never
  copy it into a `val` at start-up.

## Connected

| | |
|---|---|
| Start from | `artisan prompt ads` (ids that are missing), `artisan prompt "..."` |
| Commands | `artisan list:keys` |
| Prove it | `artisan check:health ads` |
| Next to it | [firebase_module.md](firebase_module.md), [flags.md](flags.md) |
