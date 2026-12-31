# Settings - Rate, Privacy, Share, Feedback, Version

6 test cases. How to run them: [test_cases.md](../test_cases.md).

### TC-041 — Theme change keeps Settings open

**Priority:** P1 | **Type:** Runtime

**Requirement:** Changing theme from Settings must leave the user on Settings.

**Preconditions:** Settings contains a theme option.

**Steps:**

1. Open Settings.
2. Change light/dark/system theme options repeatedly.

**Expected:**

- Settings recreates in place with the new theme, retains scroll position where reasonable, and does not navigate Home or duplicate activities.

**Evidence:** Activity back-stack logs after each theme change.

### TC-042 — Version text is present and accurate

**Priority:** P2 | **Type:** Runtime

**Requirement:** Settings must display the installed app version.

**Preconditions:** The installed build's version name and version code are known.

**Steps:**

1. Compare Settings version text with system App Info/build configuration.

**Expected:**

- Version is visible, formatted correctly, localized where appropriate, and matches the installed `versionName` (and `versionCode` if design includes it).

**Evidence:** Side-by-side screenshots/build metadata.

### TC-043 — Required Settings options exist and work

**Priority:** P1 | **Type:** Runtime

**Requirement:** Settings must include Rate Us, Privacy Policy, and Share App.

**Preconditions:** Google Play Store and a browser are available, and the correct destinations are known.

**Steps:**

1. Locate and tap each option with compatible target apps available.

**Expected:**

- All three are visible, localized, accessible, and open the correct destination/content without crash.

**Evidence:** One Settings screenshot and the opened-intent log for each option.

### TC-044 — Share App text uses no more than two lines

**Priority:** P2 | **Type:** Visual

**Requirement:** Share App text must occupy at most two lines.

**Preconditions:** Share App is available, and the longest supported translations are known.

**Steps:**

1. Open system share targets/previews in all supported languages and at large font size.

**Expected:**

- App-related share message is meaningful and no longer than two rendered lines in the intended UI.
- It is not awkwardly clipped.

**Evidence:** Screenshots of boundary languages/font sizes.

### TC-045 — Disabled external handlers do not cause crashes

**Priority:** P1 | **Type:** Runtime

**Requirement:** Tapping Rate Us, Privacy Policy, Share App, or any action that opens another app must not crash when the usual target app is disabled/unavailable.

**Preconditions:** A device or emulator is available where the Play Store and browser can be disabled.

**Steps:**

1. Disable Play Store and browser where device permits.
2. Test each external action separately.
3. Also test no matching activity and multiple handlers.

**Expected:**

- App uses a valid fallback/chooser or shows a clear message.
- It never crashes or becomes stuck.

**Evidence:** Opened-intent result and Logcat for every external action.

### TC-046 — Theme/language change does not show review toast

**Priority:** P1 | **Type:** Runtime

**Requirement:** Changing device/app theme or app language must not trigger a review/rating toast.

**Preconditions:** App has a review/rating toast or prompt, and its approved trigger is known.

**Steps:**

1. On Settings and other relevant screens, change theme and language repeatedly.
2. Recreate and resume app.

**Expected:**

- No review/rating toast appears unless the user explicitly invokes Rate Us or the approved trigger occurs.

**Evidence:** Toast/review trigger code reference and event logs.
