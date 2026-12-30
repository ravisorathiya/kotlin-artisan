# Skill: Build a release for the Play Store

Use it when the user asks for a release build, an APK for testers, or an AAB to upload. The build itself is one
command. The work is in what comes before it: the version, the switches, the live ids, the signing key. Then a test
of the build that will actually ship.

## 1. Where things are

| What | Where |
|---|---|
| versionCode / versionName | `app/build.gradle(.kts)` → `defaultConfig` |
| Release switches | `config/.../config/app.kt` and `ads.kt`: `AppConfig.LIVE_ADS = true`, `AppConfig.EVENT_BOX = false`, `AdsConfig.APP_ID_LIVE` |
| Live ad units, links | `remote/AdsConstant.kt`: `live = "..."` per unit (or set in the Firebase console); `PRIVACY_POLICY`, `FEEDBACK_EMAIL` |
| Remote Config defaults to publish | `ai/src/main/java/ai/assets/remote_config.json`, written on every build |
| Signing key + passwords | `ai/src/main/java/ai/release/` (`signing.properties`, the `.jks`), git-ignored, written by `artisan make:apk` / `make:aab` |
| R8 rules, obfuscation names | `app/proguard-rules.pro` (the app's), `ai/src/main/java/ai/release/obfuscation-dictionary.txt` (committed) |
| The builds | `ai/src/main/java/ai/release/apk/` and `aab/`, named `<developer>_<App>_v_<versionName>_<DD_MM_YYYY>.*` (debug: `_debug`; the name is in `release/developer.properties`) |

## 2. Before the build

1. **Version**: `versionCode` + 1 (Play rejects a code it has seen), `versionName` as the user says.
2. **Switches**: `AppConfig.LIVE_ADS = true`, `AppConfig.EVENT_BOX = false`, `AdsConfig.APP_ID_LIVE` filled in. A release
   build warns about each one (`checkReleaseSwitches`), but it doesn't stop. Read the warning. Check first with
   `artisan config:show app` (and `artisan about`'s Release line): it flags each switch that isn't ready.
3. **Live ids**: every `remoteAdUnit(test = ..., live = "")` with an empty `live` uses the **test** id in release
   (listed in the debug log). Fill them in, or check they're set in the Firebase console. Ask the developer
   ("ASK DEV" in the comments); never invent an id.
4. **Logs**: `checkLogging` fails the release on `android.util.Log`, `println` and `printStackTrace` in app code
   ([logging.md](logging.md)).
5. **Remote Config**: publish `remote_config.json` in the console when keys were added (Remote Config → Publish
   from a file).

## 3. Build

```sh
artisan make:aab --release     # the AAB for Play, + a universal APK to try it
artisan make:apk --release     # an APK for testers
artisan make:apk --debug       # a debug APK, no signing needed
```

The first `--release` build asks you to create a key or point to an existing `.jks`. The key goes in
`ai/src/main/java/ai/release/`, and the app's build file reads it from there. At the end it prints the file's path
and the `adb install -r "<path>"` line, and offers to install it on the connected phone.

## 4. Test the build that ships

A debug build hides release-only bugs (R8, live ads, the `release` source set). Install the **release** APK (or the
universal APK next to the AAB) and check:

- start-up, splash, the app-open ad, each placement: live ads show, or nothing shows before AdMob approves the app;
- a screen that parses JSON or uses reflection. A crash only in release is R8: [r8_keep.md](r8_keep.md);
- the update dialog, the language and theme switch, Settings links.

## Checklist

1. versionCode + 1, versionName.
2. Config: live ads on, event box off (`app.kt`), live app id (`ads.kt`).
3. Live ad unit ids filled in (or in the console). Privacy policy and feedback email are real.
4. `artisan make:aab --release` (and `make:apk --release` for testers). It runs the tests first and stops when one fails: fix the code
   (`artisan prompt tests`). `--skip-tests` only when the developer says so.
5. Install the release build and test the list above.
6. Upload the `.aab` from `ai/.../release/aab/`. Publish `remote_config.json` if keys changed.
7. Note the version and what changed in the `:ai` workflow.

## Gotchas

- Losing the `.jks` or its password means no more updates under that key (Play App Signing can reset the upload key
  only through support). Back up `ai/.../release/` outside git: it is git-ignored on purpose.
- `AppConfig.LIVE_ADS = false` in a release ships Google's test ads. The build only warns.
- Never click your own live ads to test them: AdMob can disable the account. Test with the test ids, or add the phone
  as a test device.
- A release that crashes at start but debug doesn't: R8 removed or renamed something. Get the stack trace with
  `artisan app:logcat crash` and see [r8_keep.md](r8_keep.md).

## Connected

| | |
|---|---|
| Start from | `artisan prompt release` (the switches to turn) |
| Commands | `artisan config:show app`, `artisan make:aab --release`, `artisan make:apk --release` |
| Prove it | `artisan check:health release`, and the release build on a phone |
| Next to it | [r8_keep.md](r8_keep.md), [remote_keys.md](remote_keys.md) |
