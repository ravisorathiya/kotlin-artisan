# Firebase Remote Config, Notifications, and Ads

12 test cases. How to run them: [test_cases.md](../test_cases.md).

### TC-047 — Remote Config contains no unapproved extra keys

**Priority:** P1 | **Type:** Static

**Status:** **Skipped - configuration specification required.**

**Reason:** This library does not include the authoritative allowed-key inventory or environment/project to compare against.

**Activation data needed:** Export/list of approved keys, expected types/defaults, and target Firebase project/environment.

**Requirement:** Only approved Remote Config keys may exist or be consumed by the app.

**Preconditions:** The approved Remote Config key list and access to the target Firebase project are available. Mark `BLOCKED` if they are not.

**Steps (planned test):**

1. Export console keys and scan code defaults/accesses.
2. Compare exact sets, types, and defaults.
3. Fail on any unapproved, misspelled, obsolete, or duplicate key.

**Expected:**

- Console keys and keys used in the app exactly match the approved list.
- Every key has the approved type and default value.
- No unapproved, misspelled, obsolete, or duplicate key exists in the console or code.
- Without an approved list, the test is recorded as `BLOCKED`, never as `PASS`.

**Evidence:** Comparison table of approved, console, and code keys with types and defaults, plus code references for any difference.

### TC-048 — Interstitial loads for both Back mechanisms

**Priority:** P1 | **Type:** Runtime

**Requirement:** Where configured, an interstitial ad must load/show for both toolbar Back and system/navigation Back.

**Preconditions:** Use test ads and set the relevant Remote Config trigger to an immediately testable value.

**Steps:**

1. Enter each configured screen.
2. Leave once using toolbar Back and once using system/gesture Back.

**Expected:**

- Both mechanisms apply the same eligible ad rule, show at most one ad, and navigate to the same destination after close/failure.

**Evidence:** Ad and navigation event logs for both Back paths.

### TC-049 — Interstitial frequency/count follows configuration

**Priority:** P1 | **Type:** Runtime

**Requirement:** Changing the interstitial count/frequency in Remote Config must produce the corresponding behavior.

**Preconditions:** A test Firebase configuration that can be changed is available, and test ads are enabled.

**Steps:**

1. Set count to 1, then 2, then a boundary/high value.
2. Fetch/activate config.
3. Perform the qualifying action sequence for each value.

**Expected:**

- Ad appears exactly on the configured qualifying count.
- Counter resets/persists according to specification and malformed values use safe defaults.

**Evidence:** Config screenshots plus numbered action/ad event logs.

### TC-050 — Screen-specific Remote Config key mapping

**Priority:** P1 | **Type:** Static/runtime

**Status:** **Skipped - mapping specification required.**

**Reason:** This library does not include the authoritative screen-to-key mapping, so correctness cannot be determined.

**Activation data needed:** Table of screen/entry point, exact key name, value type, default, and expected behavior.

**Requirement:** Every screen must use the correctly named Remote Config key assigned to it.

**Preconditions:** The approved screen-to-key table and a test Firebase configuration that can be changed are available. Mark `BLOCKED` if they are not.

**Steps (planned test):**

1. Give each screen key a unique test value.
2. Visit each screen and verify only its assigned behavior changes.
3. Scan code/logs for the accessed key.

**Expected:**

- Changing one screen's key changes only that screen's assigned behavior.
- Every screen reads the exact key name listed for it in the approved table.
- No screen uses another screen's key, and no listed key is unused.
- A missing or invalid value uses the approved default without a crash.
- Without an approved table, the test is recorded as `BLOCKED`, never as `PASS`.

**Evidence:** Table of screen, expected key, key actually read, test value, and observed behavior, with code or log references.

### TC-051 — Ad and screen backgrounds are distinguishable

**Priority:** P2 | **Type:** Visual

**Requirement:** Ad background must be visually distinct from the surrounding screen; Tap to Exit and ad-loading backgrounds must not be identical where design requires separation.

**Preconditions:** Test ads are enabled, the device is online, and the approved ad background colors are known.

**Steps:**

1. Inspect loading, loaded, failed, and exit states in light/dark themes.

**Expected:**

- Clear visual boundary exists, content remains readable, and background tokens match approved design without deceptive blending.

**Evidence:** Screenshots and sampled color/token values.

### TC-052 — Exit-dialog ad corners do not leak background bars

**Priority:** P2 | **Type:** Visual

**Requirement:** An ad inside the exit dialog must fit its rounded corners without showing bars from the dialog/background.

**Preconditions:** Device is online, and the exit dialog contains a test ad. Mark `NOT_APPLICABLE` if it does not.

**Steps:**

1. Open exit dialog with ad loading, loaded, and failed in light/dark themes and small/large screens.

**Expected:**

- Corners clip cleanly.
- No strips, bars, square edges, overlap, or transparent artifacts appear.

**Evidence:** Enlarged corner screenshots for all states.

### TC-053 — Remote Config key names respect length limit

**Priority:** P2 | **Type:** Static

**Requirement:** Remote Config key names must not exceed 35 characters.

**Preconditions:** Remote Config key export and app source code are available.

**Steps:**

1. Export all keys from console and scan all key constants/usages in the codebase.
2. Count characters exactly.

**Expected:**

- Every active key is 35 characters or fewer and code/console names match exactly.

**Evidence:** Machine-readable key list with length column and code-search results.

### TC-054 — Ad loading does not shift screen layout

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** Loading, displaying, refreshing, or failing an ad must not move surrounding screen content up or down.

**Preconditions:** Test ads are enabled, and network speed can be limited.

**Steps:**

1. Check the view positions on each ad-enabled screen before the request and after the ad loads or fails.
2. Repeat with slow network and cached ad.

**Expected:**

- Non-ad content keeps stable bounds.
- Reserved ad area changes only according to approved design.
- No cumulative layout shift occurs.

**Evidence:** View bounds before and after the ad loads or fails; screenshot only if content moves.

### TC-055 — Google/More ads render correctly in Arabic and Urdu

**Priority:** P2 | **Type:** Visual

**Requirement:** Google and More ad layouts must render correctly in Arabic and Urdu.

**Preconditions:** App supports Arabic and Urdu, and test Google and More ads can be loaded.

**Steps:**

1. Select Arabic and Urdu.
2. Load each supported Google/More ad format and inspect all states.

**Expected:**

- RTL alignment, text direction, asset placement, disclosure labels, CTA, and clipping are correct.
- Ad policy elements remain intact.

**Evidence:** Screenshots for each language, network, and format.

### TC-056 — Install buttons are consistent across ad sources

**Priority:** P2 | **Type:** Visual

**Requirement:** Install CTA buttons in Google and More ads must use the same approved presentation.

**Preconditions:** Test Google and More ads of comparable formats can be loaded.

**Steps:**

1. Load comparable ad formats from both sources in light/dark and LTR/RTL modes.

**Expected:**

- CTA size, typography, colors, radius, padding, alignment, and enabled/click behavior are consistent unless source policy mandates a difference.

**Evidence:** Side-by-side screenshots and measured bounds.

### TC-057 — Ad text remains correct after theme changes

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** All ad text must remain readable and correctly styled after theme changes.

**Preconditions:** Test ads can be loaded, and light/dark themes are supported.

**Steps:**

1. Load each ad type.
2. Change light/dark/system theme while visible and during loading.
3. Return to the screen.

**Expected:**

- Text has adequate contrast, correct theme colors, no clipping/stale view, and required attribution remains visible.

**Evidence:** Before/after screenshots and recreation logs.

### TC-203 — Interstitial is not requested when the next screen asks for permission in onCreate

**Priority:** P0 | **Type:** Runtime

**Requirement:** When the app opens a screen that requests a permission in `onCreate`, it must not request or show an interstitial ad for that navigation. The interstitial and the permission custom dialog must never appear at the same time.

**Preconditions:** Test interstitial ads are enabled and set to appear on every eligible navigation. List every screen that requests a permission or shows a permission custom dialog in `onCreate`. The required permission is not granted.

**Steps:**

1. Open each listed screen from every available entry point.
2. Check the ad logs and the screen while the permission dialog is visible.
3. Allow, deny, and cancel the permission request in separate attempts.
4. Grant the permission, then open the same screen again.

**Expected:**

- With the permission missing, no interstitial is requested or shown, and the screen opens directly.
- The system permission dialog or custom dialog appears once and is not covered by an ad.
- No delayed interstitial appears over the dialog or immediately after it closes.
- With the permission already granted, the interstitial follows its normal configured rule.

**Evidence:** Source check of the permission condition before the ad call, plus ad, activity, and dialog logs with timestamps.
