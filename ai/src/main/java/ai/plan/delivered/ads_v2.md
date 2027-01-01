# 0.21.0: ads module v2, one call per placement

Version: 0.21.0
Workflow: v_0_17
Summary: `make:ads` v2: one call per placement (`AdPlacements.kt`), XML native layouts + shimmer, premium switch, wait loader (shipped in 0.21.0)
Status: `[x]` published in v0.21.0 (2026-12-02). Asked 2026-12-02. Direction: [direction.md](../direction.md).

## Why

The user's PhoneCall_ZombiApp (`D:\workspace\producation\PhoneCall_ZombiApp\...`, read only, never edited) is the
reference. Its ads code is copied per screen:

- 7 activities repeat the same banner / native-banner pipeline: the show switch, the More Apps fallback, the shimmer,
  the events (spelled by hand in each copy);
- about 12 activities repeat the same `when(AdResult)` block;
- there are two app-open classes (`SplashOpenAds`, `AppOpenManager`) with three `isShowingAd` flags;
- `"yes"` / `"no"` switches are compared by hand;
- on back, the interstitial fires and then `finish()` runs right away, so the ad shows over a finishing activity;
- native ads in activities are never destroyed, and `CoroutineScope(Dispatchers.IO).launch` wraps async SDK calls;
- every placement maps its unit + switch + More Apps keys by hand, in each screen.

The app uses the next-gen SDK (`com.google.android.libraries.ads.mobile.sdk`), XML native layouts (60dp, 130dp,
big with media) with a shimmer each, and `AdsConstant` keys in `:core:firebase`, like make:firebase writes.

## Decisions (the user)

- **Placements: one line each in `AdPlacements.kt`**, plain code the app owns. The user adds the AdsConstant keys
  and the line by hand.
- **Native UI: XML layouts + shimmer in the module.** Restyle by copying a layout with the same name into the app.
- **Built in:** a premium switch (`Ads.enabled`), and the interstitial wait loader, **off by default** (a boolean
  remote key, `false`). New switches are booleans, not "yes"/"no". No consent (UMP) work for now; the app-open +
  splash pair stays as it is.
- **More Apps keys: one pair per kind of placement** (2026-12-02), like the user's PhoneCall app:
  `showMoreAppBanner` (banners), `showMoreAppNativeBanner` (every native), `showMoreAppNative` (the exit dialog,
  passed by it: there it is a MEDIUM native), `showMoreAppLanguage` (the language screen, passed by it), each with
  its `onlyShowMoreApp...`. The shared `showMoreAppNBanner` pair is gone; the new pairs read it through `legacyKeys`.
- **Native size is an enum:** `NativeSize.SMALL / MEDIUM / BIG / FULL`, one call for every native (FULL fills its
  container: a full-screen native). v2's `Placement.native(name, size, ...)` takes the same enum.

## The API (the whole surface)

```kotlin
// Application
Ads.init(this, noAppOpenOn = listOf(SplashActivity::class.java, LanguageActivity::class.java))
Ads.enabled = { !Premium.active }

// AdPlacements.kt
object AdPlacements {
    val main  = Placement.banner("main", unit = { AdsConstant.mainBannerAd }, show = { AdsConstant.showMainBannerAd })
    val block = Placement.native("block", Size.SMALL, unit = { AdsConstant.blockNativeBanner }, show = { AdsConstant.showBlockNativeBanner })
}

// Screens (Activity or Fragment)
Ads.banner(this, AdPlacements.main, binding.flAd)
Ads.native(this, AdPlacements.block, binding.flAd)
Ads.inter(this, "detail_open")
Ads.inter(this, "lang_next") { goNext() }
Ads.interThenFinish(this, "detail_back")
Ads.splash(this) { goNext() }
Ads.noAppOpen(); startActivity(shareIntent)
Ads.events = { e -> }
```

## Steps

1. Templates in `src/main/resources/templates/ads/`:
   - `Placement.kt` and `AdPlacements.kt` (samples for the keys AdsConstant has);
   - `Ads.kt` becomes the facade, and `BannerAds` / `NativeAds` / `Interstitial` become `internal`;
   - lifecycle-bound: banners pause and resume, natives are destroyed with the owner, no global scope;
   - the wait loader;
   - layouts `ads_native_small/medium/big`, each with a `_shimmer` and a More Apps twin, plus `ads_banner_shimmer`.
     They replace the code-built views. Add the shimmer dependency.
2. Keep `BannerAds.show`, `NativeAds.show`, `Interstitial.show` and `SplashAd.show` for one version as
   `@Deprecated(ReplaceWith(...))` wrappers.
3. Re-running `make:ads` on an existing module:
   - refreshes the files artisan owns (like `refreshFirebaseModule`);
   - never touches `AdPlacements.kt`;
   - adds `interWaitLoader` / `interWaitMillis` to AdsConstant once;
   - adds the event.md rows for placements that have none.
4. `purge ads` also removes the layouts and the shimmer dependency.
5. Docs: `modules/ads.md` as a wiring guide ([direction.md](../direction.md)), with a before/after of the per-screen
   pipeline. Also `recipes/ads.md`, `skill/ads.md` and the README section.
6. Tests: the template shape, AdPlacements parsing for the event rows, a re-run that keeps the placements file.
7. CHANGELOG 0.22.0, version. Try it on a throwaway project in the scratch folder: follow the page's "Wire it"
   literally, then `assembleDebug`. Install locally and tell the user what to try.

## Done

- [x] Published in v0.21.0 (the user kept the version at 0.21.0):
  - the four More Apps pairs in `AdsConstant.kt.stub` and `ADS_KEYS` (with `legacyKeys` on the split ones); banner
    and native defaults follow them; the `Ads.decide` comment matches the code;
  - `NativeSize` with `NativeAds.show(..., size)` and Compose `NativeAd(..., size)`; `big = ...` is a deprecated
    overload; the More Apps card follows the size;
  - verified: tests; purge + `make:ads` on a NotesDemo copy adds the Banner / NativeBanner pairs with `legacyKeys`.
    Not verified: an Android compile of the module (the copy has no Gradle wrapper).
  - the rest of v2:
    - `Placement.kt` (`Placement.banner/native`, `MoreAppsKeys`) and the app's `AdPlacements.kt` (samples for the
      keys AdsConstant has);
    - the `Ads` facade: `banner`, `native`, `inter`, `interThenFinish`, `splash`, `noAppOpen`, `enabled`, `events`;
      `init(..., noAppOpenOn = ...)`;
    - lifecycle-bound: the call takes a `LifecycleOwner`; a destroyed owner drops the ad (no global scope);
    - the wait loader (`interWaitLoader` false, `interWaitMillis` 1000, capped at 5 s);
    - 21 XML resources (`ads_native_<size>`, `_shimmer`, `ads_more_<size>`, `ads_more_banner`, `ads_banner_shimmer`,
      `ads_wait_loader`, colors, strings, drawables), marked `<!-- artisan:managed -->`; the shimmer dependency;
    - deprecated wrappers for the old calls, `ReplaceWith` to the new ones;
    - re-run: `refreshAdsModule` updates unedited files (including those from older templates, `OLD_ADS_TEMPLATES`),
      leaves `.new` next to edited code, keeps edited res, never touches `AdPlacements.kt`, adds keys, the shimmer
      and the placement events;
    - purge: the shimmer dependency and the placement events;
    - fixed `--ui views` (a space) being ignored;
    - docs: the module README / `modules/ads.md` (before/after, migration table), `generators/ads.md`, `skill/ads.md`,
      README, CHANGELOG 0.21.0.
  - verified: tests; on a NotesDemo copy with a 0.21 module, `make:ads` updated every file and a second run said
    "already current"; `:app:assembleDebug` built with every v2 call, a Fragment with `viewLifecycleOwner` and the
    deprecated calls; purge + `make:ads --ui both` and views-only both built.
  - Not done: banner pause/resume with the lifecycle (the next-gen SDK's banner API for it is unsure; it stops at
    destroy). Not verified: on a device (the four cases in `skill/ads.md`).
