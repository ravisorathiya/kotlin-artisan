# 0.25.5: a make:app release no longer crashes on launch

Version: 0.25.5
Workflow: v_0_17
Summary: Kotlin keep rule in the Firebase module's `consumer-rules.pro` against AGP 9's `packageScope` crash (`IllegalAccessError ... kotlin.text`); `make:apk --release` warns
Status: `[x]` (2026-12-12)

## What the user asked (2026-12-12)

A new project made by hand (`D:\add_ons\PlayGround\BOYO`: Studio project → `make:app`), `make:apk --release`,
installed: crash on launch, `IllegalAccessError: Class kotlin.text.k extended by class y70 is inaccessible` from
`OGEventBoxLog.install` ← `Analytics.init` ← `Bootstrap.init` ← `App.onCreate`. ArtisanPlay crashed the same way.

## Cause

Android Studio's AGP 9.5 new-project template (not artisan) writes in the app's release block
`optimization { enable = true; packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**") }`. R8 optimizes only
those packages and moves a package-private part of `kotlin.text` to another package; code outside the scope (the
pre-minified event box, the app) can't reach it.

## Tried on a copy of BOYO, on the phone (2026-12-12)

| Rule in the Firebase module's consumer-rules.pro | Result |
|---|---|
| none (baseline) | crash on launch, same trace |
| `-keep,allowshrinking,allowoptimization,allowobfuscation class kotlin.** { }` | runs, 10.2 MB (same as before) |
| the same for `kotlin.text.**` only | runs |
| `kotlin.**` + `kotlinx.**` (chosen: other Kotlin / coroutines files are split the same way) | runs: splash app-open ad, event box |

## Decisions

- The rule goes in the Firebase module's `consumer-rules.pro` (artisan-managed, every make:app app has it,
  `make:firebase` refreshes it). The app's build file isn't touched: R8 stays on.
- `make:apk` / `make:aab --release` warn when the app build has `packageScope` and no rules file has the rule.
- Own version 0.25.5, published together with 0.25.3 / 0.25.4.

## Done

- `templates/analytics/consumer-rules.pro.stub`: the two rules, with the reason.
- `Build.kt`: `KOTLIN_KEEP_RULE`, `packageScopeRisk`, the warning. `BuildTest`: the risk check, the template has it.
- Skills `r8_keep.md`, `upgrade.md`; CHANGELOG; version.
- On the BOYO copy with the new artisan: the warning shows → `make:firebase --no-verify` "updated (you hadn't changed
  it)" → `make:apk --release`: no warning, installed, runs.

## Verify

- [ ] The user, on BOYO itself: `artisan make:firebase`, then `artisan make:apk --release --install`.
