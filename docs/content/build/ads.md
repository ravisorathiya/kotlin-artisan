# 3. Ads

PhotoCraft earns from three slots. Each one is the same three moves: two keys, one placement line, one call. Step 3 of
[Build PhotoCraft](#/build/).

::: demo What you'll see
A test banner under the gallery grid, a test native at the bottom of the editor, and now and then a test interstitial when
you tap Export, before the preview opens. Each one shows a shimmer while it loads and falls back to your More Apps card.
:::

```story in order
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

An ad needs a place to stand: an empty `FrameLayout`, the last thing in the screen's layout. It takes no room until an ad
is there:

```xml title="activity_gallery.xml, and editor_ad in activity_editor.xml"
<FrameLayout
    android:id="@+id/gallery_ad"
    android:layout_width="match_parent"
    android:layout_height="wrap_content" />
```

Then one line in `onCreate()` fills it:

```kotlin title="GalleryActivity.kt"
Ads.banner(this, AdPlacements.gallery, binding.galleryAd)
```

The editor does the same with its native. Its Export button gets the interstitial, around the call it already had:

```kotlin title="EditorActivity.kt" diff
+ Ads.native(this, AdPlacements.editor, binding.editorAd)
- binding.editorExport.onClick { openPreview() }
+ binding.editorExport.onClick { Ads.inter(this, "editor_export") { openPreview() } }
```

`Ads.inter` shows the interstitial when the pacing allows it, then opens the preview: always, once.

One screen leaves the app on purpose. When the user comes back from the "save as" screen, the app-open ad would greet them
in the middle of their work, so tell it to sit this one out:

```kotlin title="PreviewActivity.kt" {2}
private fun export() {
    Ads.noAppOpen()
    saveAs.launch("photocraft.png")
}
```

### Add the events

The ads are in. Their events aren't written down yet, and that's a job for the same command that made the module:

```sh
artisan make:ads
```

Run again, it leaves your code alone and adds the new slots' events to `event.md` (`gallery_banner_show`,
`editor_native_click`, ...).
:::

## Check it

Run it and watch the event box: each ad logs `load`, `success` or `fail`, then `show`. No ad where you expect one?

| You see | It's usually |
|---|---|
| `fail` in the event box | No internet, or no test ad this time. Your More Apps card takes the place |
| Nothing for that slot at all | The `Ads.` call is missing, or its `show...` switch is `"no"` |
| No interstitial on the first Export | The pacing skipped it, and the event box says `editor_inter_skip`. Export a few more times |

::: agent
You wired one ad by hand, so you know what good looks like. Hand over the next one:

```sh
artisan prompt preview "add a banner at the bottom"
```
:::

## What it affects

A slot reaches further than its screen. Its two keys are in [Remote Config](#/integrations/remote-config) now, so the console
can switch it off in an app that's already out. Its events are in [`event.md`](#/integrations/events). And it's one more unit
that needs a live id before [the release](#/recipes/release).

## From here

The ads count themselves. Nobody counts yet whether people *use* the app, and that's
[step 4, Events and Remote Config](#/build/firebase). Every ad call, the native sizes, pacing and Premium are on
[Ads](#/integrations/ads).
