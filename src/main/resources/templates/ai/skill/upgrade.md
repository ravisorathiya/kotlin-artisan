# Skill: Upgrade the toolchain and the target SDK

Use it to move the build to a newer **Android Gradle Plugin, Gradle, Kotlin, KSP or JDK**, or to raise
`compileSdk` / `targetSdk` (Play's yearly deadline, an Android Studio warning, a library that needs it). These moves
change how the app is built or how it behaves on new Android versions, so they go one at a time with a device test.
Library updates are [dependency_update.md](dependency_update.md). Moving the project to a newer **artisan** is
`artisan project:update`, with its own installed skill (`artisan-project-update`).

## 1. Where it lives

| What | Where |
|---|---|
| Gradle | `gradle/wrapper/gradle-wrapper.properties` (`distributionUrl`) |
| AGP, Kotlin, KSP | `[versions]` / `[plugins]` in `gradle/libs.versions.toml`, or the root build file |
| JDK | `compileOptions` / `kotlin { jvmToolchain(N) }` or `kotlinOptions.jvmTarget` in each module; Android Studio's Gradle JDK |
| compileSdk / targetSdk / minSdk | each module's `android { }` (or a shared value in the catalog or root) |

## 2. The toolchain, in this order

1. **Read the compatibility table first.** Each AGP version names the minimum Gradle and JDK
   (developer.android.com/build/releases/gradle-plugin). A KSP version must match the Kotlin version it was built for.
2. **Gradle wrapper**: `./gradlew wrapper --gradle-version <x>`, then build. Fix deprecations it prints.
3. **AGP**: change the plugin version, then build. Read that AGP version's migration notes. Use Android Studio's
   AGP Upgrade Assistant when the user has Studio open.
4. **Kotlin + KSP** together, then build.
5. **JDK** last, only when AGP needs it.

After each step: `./gradlew clean :app:assembleDebug :app:assembleRelease :app:lintDebug test`. The release build
matters here: R8 changes come with AGP.

Common breaks:

| Message | Fix |
|---|---|
| `namespace not specified` | `android { namespace = "<package>" }` in that module; remove `package=` from its manifest |
| `BuildConfig` missing | `buildFeatures { buildConfig = true }` in the module that uses it |
| kapt is slow or unsupported | move the processor to KSP (Room, Moshi, Glide) when it has a KSP version |
| A minified build crashes after the AGP bump | R8 got stricter: [r8_keep.md](r8_keep.md) |
| AGP 9: Kotlin built in | the `org.jetbrains.kotlin.android` plugin goes away from Android modules; follow AGP 9's migration notes before moving |

## 3. The target SDK, one level at a time

`compileSdk` only lets the code use newer APIs. **`targetSdk` changes behaviour** on phones running that Android
version. Raise it one level at a time and test each on a phone with that Android version (or an emulator).

| targetSdk | What changes for an app like this one | Check |
|---|---|---|
| 33 | `POST_NOTIFICATIONS` is a runtime permission; `READ_MEDIA_*` replace `READ_EXTERNAL_STORAGE`; `onBackPressed` deprecated | push opt-in ([permission.md](permission.md)), media pickers |
| 34 | Every foreground service declares a `foregroundServiceType` (+ its permission); `registerReceiver` needs `RECEIVER_EXPORTED` / `NOT_EXPORTED`; exact alarms denied by default; partial photo access | services, receivers, alarms, photo pickers |
| 35 | **Edge-to-edge is forced**: content goes under the status and navigation bars | every screen and dialog: insets on toolbars, bottom ads, FABs, lists |
| 36 | On large screens (600dp+) orientation and resizability locks are ignored; predictive back is on: `onBackPressed` / `KEYCODE_BACK` aren't called | layouts in landscape and on a tablet; back handling through `OnBackPressedDispatcher` |

Play requires a targetSdk within a year of the newest Android release (the deadline is usually 31 August). The Play
Console's "Target API level" page shows the current one.

## Checklist

1. Write down the current versions (wrapper, AGP, Kotlin, KSP, JDK, compileSdk, targetSdk).
2. Check the compatibility table, and plan the steps.
3. One step, then build debug and release, lint and tests. Fix or roll back.
4. targetSdk: one level, then the table above on a phone with that Android version.
5. On a phone: splash, ads (banner, native, interstitial, app open), push permission, language change, dark mode,
   rotation, back on every screen (`artisan app:install`, `app:dark`, `app:rotate`, `app:lang`).
6. Write down what moved and what you tested.

## Gotchas

- Raising targetSdk two levels at once mixes two sets of behaviour changes, so a bug can't be traced back. Go one
  level at a time.
- Edge-to-edge (35) hides bottom banners and buttons behind the navigation bar. Each screen needs its insets, not
  just the main one.
- An AGP bump can turn on R8 full mode or stricter rules: a release build that used to work crashes on start. Always
  install the release build after an AGP move.
- A new AGP 9 project writes `optimization { enable = true; packageScope = setOf("androidx.**", "kotlin.**",
  "kotlinx.**") }` in the release block. Without the Kotlin keep rule the release crashes on launch
  (`IllegalAccessError ... kotlin.text`): see [r8_keep.md](r8_keep.md).
- Don't mix this with library updates. When something breaks, you won't know which move did it.

## Connected

| | |
|---|---|
| Start from | `artisan prompt "..."` |
| Commands | `artisan about`, `artisan doctor` |
| Prove it | A build after each step, `artisan doctor` |
| Next to it | [dependency_update.md](dependency_update.md), [r8_keep.md](r8_keep.md) |
