# 0.25.6: release rules, an obfuscation dictionary, the Language back button

Version: 0.25.6
Workflow: v_0_17
Summary: `app/proguard-rules.pro` (from the user's production rules) + an obfuscation dictionary in `:ai` `release/` + `proguardFiles` wiring (make:app, make:apk --release); `@Keep` on `MoreApp`; Language's toolbar = Settings'
Status: `[x]` (2026-12-12)

## What the user asked (2026-12-12)

- Generated apps ship an `app/proguard-rules.pro` like the one in their production app
  (`D:\workspace\producation\PhoneCall_ZombiApp\...\app\proguard-rules.pro`, read only).
- `@Keep` on the More Apps data.
- The Language screen's back-button ripple and padding were too big: match Settings.

## Decisions (the user's answers)

- make:app writes the rules; `make:apk` / `make:aab --release` add them to an app that has none. An app with its own
  rules keeps them (`proguard-rules.pro.new` next to them, once).
- The obfuscation dictionary goes "in the ai package where it makes sense": `release/obfuscation-dictionary.txt`,
  committed (not in that folder's `.gitignore`). It's generated per app (seeded by the package); every name starts
  with a letter.
- `-repackageclasses "<package>"` + `-mergeinterfacesaggressively` kept after a device test; `-ignorewarnings` left
  out. That app's own keeps (`net.mreunionlabs`, `com.ogmediaapps.callerid`) and the absolute SDK path dropped.

## Tried on a copy of BOYO, on the phone (2026-12-12)

- `proguardFiles(...)` next to Studio's AGP 9 `optimization { }` block: R8's `-printconfiguration` contains the
  rules; the dictionary path resolves from `app/` (`../ai/...`).
- Mapping: 1,400 classes → `com.ravi.boyo.O0o...`; Kotlin's packages stay (0.25.5 rule).
- Fresh start → Language (native ad) → Done → Main → Settings → Language: no crash, 10.7 MB.
- Language with the new toolbar: back button `[0,88][112,200]` = Settings', same ripple (screenshots compared); title
  4dp after the arrow like Settings'; first launch: no arrow, title at 16dp.
- Note: the event-box bubble sits over the top-right buttons (Done, Settings) in test builds and takes taps there.

## Done

- `templates/app/proguard-rules.pro.stub`; `ReleaseRules.kt` (`obfuscationDictionary`, `releaseRulesText`,
  `isStudioRules`, `addProguardFiles` / `removeProguardFiles`, `r8Off`, `ensureReleaseRules`); called from
  `make:app` (`AppSetup.kt`) and `make:apk` / `make:aab --release` (`Build.kt`); `purge release` removes the line.
- `MoreApps.kt.stub`: `@Keep data class MoreApp`.
- `activity_language.xml`: a `MaterialToolbar` like Settings' (Done and the title inside); `LanguageActivity.kt.stub`:
  no arrow on first launch, `setNavigationOnClickListener` otherwise.
- Skills `r8_keep`, `release_build`; README; `docs/content/commands/tools.md`; CHANGELOG; version.
- `ReleaseRulesTest`. `./gradlew test installDist` passes.

## Verify

- [ ] The user: `make:apk --release` on BOYO (adds the rules + dictionary), install, use the app.
