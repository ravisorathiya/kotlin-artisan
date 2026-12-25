# 3. Ads

PhotoCraft earns from three slots. Each one is the same three moves: two keys, one placement line, one call. Step 3 of
[Build PhotoCraft](#/build/).

::: demo What you'll see
A test banner under the gallery grid, a test native at the bottom of the editor, and a test interstitial when you tap
Export, before the preview opens. Each one shows a shimmer while it loads and falls back to your More Apps card.
:::

```story
A unit and its switch | The console can change both. | AdsConstant
A name for the place | One line per slot. | AdPlacements.kt
One call in the screen | And the ad is there. | Ads.native(...)
```

::: steps
### Two keys per slot

Each ad needs a unit, and a switch so you can turn it off later. Both are one line:

```kotlin title="core/integration/firebase/.../remote/AdsConstant.kt"
var galleryBannerAd by remoteAdUnit(test = TestAdIds.adaptiveBanner, live = "")
var showGalleryBannerAd by remoteString("yes")
var editorNativeAd by remoteAdUnit(test = TestAdIds.native, live = "")
var showEditorNativeAd by remoteString("yes")
```

The interstitial already has its key (`interstitialAds`). Every key is a Remote Config key, so the console can change
it later.

### One line per slot

A placement joins the two and gives the place a name. From here on, nobody else needs to know the keys:

```kotlin title="core/integration/ads/.../AdPlacements.kt"
val gallery = Placement.banner("gallery", unit = { AdsConstant.galleryBannerAd }, show = { AdsConstant.showGalleryBannerAd })
val editor = Placement.native("editor", NativeSize.SMALL, unit = { AdsConstant.editorNativeAd }, show = { AdsConstant.showEditorNativeAd })
```

### One call per slot

Give each screen's layout a `FrameLayout` for its ad, then:

```kotlin title="GalleryActivity.kt"
Ads.banner(this, AdPlacements.gallery, binding.galleryAd)
```

The editor does the same with its native. Its Export button gets the interstitial:

```kotlin title="EditorActivity.kt"
Ads.native(this, AdPlacements.editor, binding.editorAd)
binding.editorExport.onClick { Ads.inter(this, "editor_export") { start<PreviewActivity>() } }
```

`Ads.inter` shows the interstitial when the pacing allows it, then opens the preview: always, once.

### Add the events

The ads are in. Their events aren't written down yet, and that's a job for the same command that made the module:

```sh
artisan make:ads
```

Run again, it leaves your code alone and adds the new slots' events to `event.md` (`gallery_banner_show`,
`editor_native_click`, ...).
:::

Run it and watch the event box: each ad logs `load`, `success` or `fail`, then `show`.

Next: [4. Events and Remote Config](#/build/firebase).

**Go deeper:** [Ads](#/integrations/ads) (every call, native sizes, More Apps, pacing, premium).
