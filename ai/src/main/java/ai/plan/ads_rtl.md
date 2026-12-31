# Ad layouts follow right-to-left languages

Version: 0.31.0
Workflow: v_0_17
Summary: Native ads, shimmers and More Apps mirror in Arabic and Urdu; Google's "i" stays top right with its corner free; `project:update` edits the app's copies
Status: `[x]` (2026-12-31)

## Decisions (the user, 2026-12-31)

- RTL is supported in the ad layouts. The "i" stays at the top right.
- The direction is a resource (`@integer/ads_direction`, `values-ldrtl/`), not `locale`: that one reads the process's language, not the app's own choice, on Android 12 and lower.
- `NativeAdView` stays `ltr` (it holds the "i"), its child mirrors. The space for the "i" is a physical `paddingRight`.
- A Google banner isn't mirrored: Google draws what is inside.
- An app's own copies are edited as text by `followDirection` (`AdsDirection.kt`), only when their shape is known.

## Steps

- [x] The 13 layouts in `templates/ads` and in `templates/app`, `ads_direction.xml`
- [x] `make:ads` / `project:update` edit an existing app
- [x] Found on the way, and fixed: a crash in every `make:app` app when a More Apps card showed (wrong root in 4 layouts, `ads_more_image` missing in MEDIUM). In since 0.24.0
- [x] Tests, docs, CHANGELOG, upgrade notes
- [x] The user: "sometimes the image or icon is missing, hide it": `MoreApps.loadImage` hides the view with no url or a failed load; a Google icon with only an address is loaded
- [ ] The user looks at an ad in Arabic in their own app

## Done

Published as 0.31.0 on 2026-12-31.

**Verified** in the scratch app (an existing `make:app` app, updated with `make:ads`): a Robolectric test on 12 layouts in English, Arabic and Urdu (icon side, button side, nothing in the
20dp corner), and Google's test ads on a phone with Android 16 in English and Arabic: all four sizes, the shimmers, the More Apps cards and banner.

**Not verified on a phone:** Urdu, Android 12 and lower, the exit sheet, a More Apps card with its images.

**Learned:** without `android:supportsRtl="true"` nothing mirrors. Android Studio's template has it; `make:app` adds it now and the ads update tells when it is missing.
