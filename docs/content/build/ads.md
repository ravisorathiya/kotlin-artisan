# 3. Ads

PhotoCraft earns from three slots. Each one is the same three moves: two keys, one placement line, one call. Step 3 of
[Build PhotoCraft](#/build/).

::: demo What you'll see
A test banner under the gallery grid, a test native at the bottom of the editor, and a test interstitial when you tap
Export, before the preview opens. Each one shows a shimmer while it loads and falls back to your More Apps card.
:::

```flow
AdsConstant --unit + show switch--> AdPlacements.kt --one line per slot--> "the screen" --one call--> "the ad"
```

::: steps
### Two keys per slot

```kotlin title="core/integration/firebase/.../remote/AdsConstant.kt"
var galleryBannerAd by remoteAdUnit(test = TestAdIds.adaptiveBanner, live = "")
var showGalleryBannerAd by remoteString("yes")
var editorNativeAd by remoteAdUnit(test = TestAdIds.native, live = "")
var showEditorNativeAd by remoteString("yes")
```

The interstitial already has its key (`interstitialAds`). Every key is a Remote Config key, so the console can change
it later.

### One line per slot

```kotlin title="core/integration/ads/.../AdPlacements.kt"
val gallery = Placement.banner("gallery", unit = { AdsConstant.galleryBannerAd }, show = { AdsConstant.showGalleryBannerAd })
val editor = Placement.native("editor", NativeSize.SMALL, unit = { AdsConstant.editorNativeAd }, show = { AdsConstant.showEditorNativeAd })
```

### One call per slot

Give each screen's layout a `FrameLayout` for its ad, then:

```kotlin title="GalleryActivity.kt"
Ads.banner(this, AdPlacements.gallery, binding.galleryAd)
```

```kotlin title="EditorActivity.kt"
Ads.native(this, AdPlacements.editor, binding.editorAd)
binding.editorExport.onClick { Ads.inter(this, "editor_export") { start<PreviewActivity>() } }
```

`Ads.inter` shows the interstitial when the pacing allows it, then opens the preview: always, once.

### Add the events

```sh
artisan make:ads
```

Run again, it leaves your code alone and adds the new slots' events to `event.md` (`gallery_banner_show`,
`editor_native_click`, ...).
:::

Run it and watch the event box: each ad logs `load`, `success` or `fail`, then `show`.

Next: [4. Events and Remote Config](#/build/firebase).

**Go deeper:** [Ads](#/integrations/ads) (every call, native sizes, More Apps, pacing, premium).
