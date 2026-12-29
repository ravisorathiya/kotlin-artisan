# Skill: Update dependencies without breaking the app

Use it when the user asks to update libraries ("bump everything", "update Firebase", a Play Console or Android
Studio warning about an old SDK), or when a library's new version is needed for a fix. The goal: every library on its
latest **stable** version that this project can build with, one group at a time, so a break is easy to find and roll
back. Moving AGP, Gradle, Kotlin or the targetSdk is a different job: follow [upgrade.md](upgrade.md).

## 1. Where the versions live

| What | Where | Note |
|---|---|---|
| Most libraries | `gradle/libs.versions.toml`: `[versions]` + `[libraries]` with `version.ref` | Some projects have no catalog: then `"group:artifact:version"` in each module's build file |
| Firebase | the BOM in `core/integration/firebase/build.gradle(.kts)` (`platform(libs.firebase.bom)`) | Firebase libraries have **no version** of their own: move the BOM only |
| AdMob + UMP | `core/integration/ads/` build file (`play-services-ads`, `user-messaging-platform`) | AdMob's major versions raise minSdk and change APIs: read the release notes |
| AndroidX | the catalog (`core-ktx`, `appcompat`, `activity`, `lifecycle-*`, `material`) | `lifecycle-*` share one `version.ref`: they move together |
| Compose (if used) | the Compose BOM | same as Firebase: move the BOM only |
| Gradle plugins | `[plugins]` in the catalog, the root build file | `com.google.gms.google-services`, Crashlytics, Perf: low risk, one group |

Find the latest stable version on Google's Maven (`https://maven.google.com/web/index.html`) or Maven Central.
Never take `-alpha`, `-beta`, `-rc` or `-dev` unless the user asks for it. When artisan has `deps:outdated`, run it
first: it lists current vs latest for the whole project.

## 2. One group per step

Update in this order. After **each** group, build, then go on or roll back:

1. Gradle plugins for Google services (google-services, Crashlytics, Perf).
2. Firebase BOM.
3. AdMob + UMP.
4. AndroidX core / appcompat / activity / fragment / lifecycle / material.
5. Everything else (coroutines, OkHttp, Glide / Coil, Lottie, shimmer...), a few at a time.

After each group:

```sh
./gradlew :app:assembleDebug :app:lintDebug test
```

If it fails:

- `checkDebugAarMetadata` fails with "requires compileSdk N": the library needs a newer compileSdk. Either raise
  `compileSdk` (safe: it doesn't change behaviour; targetSdk does), or step that library back to the newest version
  that builds with this compileSdk. Ask the user which one when compileSdk is behind more than one level.
- A compile error in app code: read the library's release notes for the breaking change and fix the call sites. If
  it's more than a few lines, roll the group back and list it for the user.
- "Duplicate class": two libraries bring the same classes (often an old `-ktx` artifact). Remove the old one.

## 3. Rules

- **One `version.ref`, one move.** When several libraries share a version key, they move together. Never split
  them by giving one library its own literal version.
- Keep the project's style: catalog stays catalog, Kotlin DSL stays Kotlin DSL. Don't migrate the build to a
  catalog while updating.
- Don't touch AGP, the Gradle wrapper, Kotlin, KSP, the JDK, or `targetSdk` here ([upgrade.md](upgrade.md)).
- Write down what moved: a line per library (`firebase-bom 33.1.0 → 34.2.0`) in the task or the `:ai` overview, and
  what was stepped back and why.

## Checklist

1. Find where each version lives (catalog, BOMs, hard-coded strings).
2. List current → latest stable. Show the user the list before changing anything big (a major version, AdMob).
3. Update one group, then `assembleDebug lintDebug test`.
4. Fix or roll back. Step back the libraries that need a newer compileSdk, unless the user wants compileSdk raised.
5. Last, run the app on a phone (`artisan app:install`): splash, an ad, a screen that uses each updated library.
6. Write down what moved and what didn't.

## Gotchas

- Firebase BOM 34 dropped the `-ktx` artifacts (the KTX APIs are in the main modules now). An old
  `firebase-analytics-ktx` line breaks the build after the bump: use `firebase-analytics`.
- A Firebase library with its own version next to the BOM overrides the BOM and drifts. Remove the version.
- AdMob major versions have raised `minSdk` before. Check it against the app's `minSdk` before bumping.
- A green build isn't proof: libraries change behaviour at run time too (consent, ad loading, WorkManager). Test the
  flows that use the updated library.
- Gradle caches can hide a bad version. If a build acts strangely after a bump, run `./gradlew --refresh-dependencies`.

## Connected

| | |
|---|---|
| Start from | `artisan prompt "..."` |
| Commands | `artisan about` |
| Prove it | A build after each group, `artisan check:health` |
| Next to it | [upgrade.md](upgrade.md) |
