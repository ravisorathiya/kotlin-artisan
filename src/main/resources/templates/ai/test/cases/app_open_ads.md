# App-Open Ad Suppression

6 test cases. How to run them: [test_cases.md](../test_cases.md).

### TC-059 — App-open ad is suppressed over dialogs

**Priority:** P0 | **Type:** Runtime

**Requirement:** An app-open ad must never appear while any dialog is visible or as a result of opening/closing that dialog.

**Preconditions:** App-open test ads are enabled and eligible to show, and the device is online.

**Steps:**

1. For every dialog, background/resume the app while it is open.
2. Close it.
3. Repeat during ad eligibility windows.

**Expected:**

- No app-open ad appears above, below, or immediately after the dialog.
- Dialog state remains correct.

**Evidence:** Dialog inventory and app-open eligibility logs.

### TC-060 — Returning from another app does not show app-open ad

**Priority:** P0 | **Type:** Runtime

**Requirement:** When this app intentionally opens another app, returning must not trigger an app-open ad.

**Preconditions:** App-open test ads are enabled and eligible to show, and the external apps are available.

**Steps:**

1. From ads Install, Privacy Policy, Share App, Rate Us, and system Settings/permission flows, open the external destination and return by Back/Recents.

**Expected:**

- User returns directly to the originating screen/state with no app-open ad, duplicate navigation, or lost selection.

**Evidence:** Foreground-reason/ad-suppression logs for every entry point.

### TC-061 — Lock/unlock does not show app-open ad

**Priority:** P1 | **Type:** Runtime

**Requirement:** Locking and unlocking the device while the app is foregrounded must not trigger an app-open ad.

**Preconditions:** App-open test ads are enabled and eligible to show, and a screen lock is set.

**Steps:**

1. On Home and several secondary screens, lock for short and longer intervals.
2. Unlock with/without biometric authentication.

**Expected:**

- Original screen resumes directly.
- No app-open ad or unexpected navigation occurs.

**Evidence:** Lifecycle and ad logs for each lock/unlock.

### TC-062 — Settings pause/resume does not show app-open ad

**Priority:** P1 | **Type:** Runtime

**Requirement:** App-open ads must be suppressed when Settings or Settings > Language is paused and resumed.

**Preconditions:** App-open test ads are enabled and eligible to show, and the device is online.

**Steps:**

1. On both screens, press Home and return, open Recents and return, open a system overlay and return, and briefly switch apps.

**Expected:**

- Same screen/state resumes without an app-open ad or duplicate activity.

**Evidence:** Lifecycle and ad-suppression logs for each pause/resume route.

### TC-063 — App-open ad never overlays an interstitial

**Priority:** P0 | **Type:** Runtime

**Requirement:** An app-open ad must not appear while an interstitial is open or when the interstitial pauses/resumes the app, including during theme change.

**Preconditions:** App-open and interstitial test ads are both enabled and loaded.

**Steps:**

1. Trigger an interstitial.
2. While visible, background/resume if permitted and change device theme.
3. Close the interstitial.

**Expected:**

- Only the interstitial is displayed.
- App-open ad remains suppressed during its full lifecycle and does not appear immediately on close.

**Evidence:** Ad lifecycle events with timestamps.

### TC-064 — App-open ads are suppressed on playback screens

**Priority:** P0 | **Type:** Runtime

**Requirement:** App-open ads must not appear on video, audio/recording, or any other media playback screen.

**Preconditions:** App has video, audio, or recording playback, and app-open test ads are eligible to show. Mark `NOT_APPLICABLE` if it does not.

**Steps:**

1. Start playback on every player type.
2. Pause/resume app, lock/unlock, use Picture-in-Picture if supported, and return from another app.

**Expected:**

- Playback screen resumes according to product rules without an app-open ad.
- Playback position/state is preserved and no overlapping audio occurs.

**Evidence:** Player and ad lifecycle logs for every player type.
