# 0.25.4: make:apk and make:aab build into the :ai release folder

Version: 0.25.4
Workflow: v_0_17
Summary: `make:apk` / `make:aab --release|--debug` (replace `build:release`): builds, key and passwords in the `:ai` `release/` folder (git-ignored), then `adb install`
Status: `[x]` (2026-12-12)

## What the user asked (2026-12-12)

`artisan make:apk --release/--debug` and `make:aab`, with the final build in the `:ai` workspace so it can be
installed with `adb install "<path>"`. In `ai/release/` (apk, aab), with the jks and a config file for the key
passwords, everything in one place so nothing has to be looked up anywhere else.

## Decisions

- 2026-12-12: the key and `signing.properties` go in `release/`, **git-ignored** (`release/.gitignore`: `*.jks`,
  `*.keystore`, `signing.properties`, `apk/`, `aab/`). The `:ai` README's "never store secrets" rule names this one
  exception.
- `build:release` is replaced (removed).
- After the build: the full path, `adb install -r "<path>"`, and "Install on <device>?" (Enter = yes, `--install`
  doesn't ask). For an AAB, bundletool makes a universal APK next to it (downloaded once to artisan's state folder).
- No key yet: pick **create** (keytool, PKCS12, RSA 2048, 10 000 days, one password) or **use an existing** one
  (copied in, the original stays).
- The app build file reads `signing.properties` only when it's there, so CI or another checkout builds unsigned as
  before. A build file with its own signing is left alone. Marked `// artisan:signing`.
- `purge release` removes the signing lines and keeps the folder; `purge ai` is blocked while a key is inside.

## Done

- `commands/Build.kt`: `make:apk`, `make:aab`, `releaseFolder`, `buildFileName`, `readSigning` / `signingText`,
  `addSigningConfig` / `removeSigningConfig` / `hasOtherSigning`, keytool, bundletool, the install offer.
  `Main.kt` registers it; `Misc.kt` lost `build:release`; `App.kt` `launch` is internal.
- `Purge.kt`: the `release` kind, the key guard in `ai`.
- README (Commands, "Build and install"), `docs/content/commands/{index,tools}.md`, `docs/content/recipes/release.md`,
  `templates/ai/README.md` (secrets rule), skills `release_build.md` / `artisan.md`, CHANGELOG, version.
- `BuildTest`: kts / groovy / no buildTypes / CRLF, a second run, an existing signing config, the remove round trip,
  the properties with special characters, names, the gitignore. `./gradlew test installDist` passes.
- Tried in a scratch folder: with no workspace it says to run `make:ai`; with a key in `release/`, `.gitignore` and
  the signing block are written as above.

## Tried on a copy of ArtisanPlay (2026-12-12)

- `make:apk --debug`: `release/apk/ArtisanPlay-1.0-1-debug.apk` (16.1 MB) and the adb line.
- `make:apk --release` with a test key in `release/`: **found a bug**. In a Kotlin build script `java.util.Properties`
  doesn't resolve (`java` is the `java { }` extension). Fixed: `import java.util.Properties // artisan:signing` at
  the top, `Properties()` in the block (`BuildTest`). Then: built, `apksigner` shows the test key's certificate, and
  `git check-ignore` confirms the key, `signing.properties` and `apk/` are ignored.
- `make:aab --release`: downloaded bundletool, `.aab` (10.2 MB) + `-universal.apk` signed with the same key.
- `purge release`: the build file is back byte for byte (git diff empty); the key stays.
- `make:apk --release --install` on the phone: installed and launched. ArtisanPlay's release then crashed at start:
  `IllegalAccessError: kotlin.text.k extended by v70`, from ArtisanPlay's own AGP 9 `optimization { packageScope =
  androidx/kotlin/kotlinx }` block (not from artisan; artisan's templates don't write it). Reported to the user.
- **Second bug**: `make:apk --debug` right after a debug build said "no .apk turned up". Gradle was up to date, so
  the APK it kept was older than the build start. Fixed: no time check, the newest output is taken.
- Debug over the test-key release: "signed with another key", asked before uninstalling; no answer → cancelled,
  nothing uninstalled.
- Not tried: the interactive "create a key" / "use an existing key" prompts (they need a real terminal).

## Verify

- [ ] At a terminal: the first `make:apk --release` creates a key (and once more, adds an existing one).
