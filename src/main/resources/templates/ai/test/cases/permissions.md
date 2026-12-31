# Permissions

7 test cases. How to run them: [test_cases.md](../test_cases.md).

### TC-016 — Full permission area is actionable

> **Covered by:** TC-205 — Tapping anywhere on the permission screen or layout requests permission. The action area is the full permission view.

**Priority:** P1 | **Type:** Runtime

**Requirement:** Tapping the full designated permission area must start the corresponding permission request, not only tapping its text/icon.

**Preconditions:** Required permission is not granted.

**Steps:**

1. Tap the center, edges, whitespace, text, and icon of the designed permission action area.

**Expected:**

- Every tap inside the documented action area opens the same correct system/custom permission flow.
- Taps outside do nothing.

**Evidence:** Clickable view bounds from the UI hierarchy and permission-request logs.

### TC-017 — Permission custom dialog ignores outside taps

**Priority:** P1 | **Type:** Runtime

**Requirement:** A custom permission dialog must not dismiss when the user taps outside it.

**Preconditions:** At least one required permission is not granted, and the app shows a custom permission dialog for it.

**Steps:**

1. Open each custom permission dialog.
2. Tap outside repeatedly.
3. Press Back separately.
4. Use its explicit buttons.

**Expected:**

- Outside taps do not dismiss it.
- Back and explicit actions follow documented behavior.
- No duplicate dialog appears.

**Evidence:** Dialog cancel setting in source code and UI hierarchy after an outside tap.

### TC-018 — Notification hint only on applicable Android versions

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** On Android versions that do not require runtime notification permission, notification-permission hint text must not appear.

**Preconditions:** One device or emulator with Android 12 or lower and one with Android 13 or higher are available, with notification permission not granted.

**Steps:**

1. Open Permission on Android 12 or lower and Android 13 or higher.

**Expected:**

- Android 12 or lower shows no runtime-notification hint/row/spacing.
- Android 13+ shows it only when applicable.

**Evidence:** Screenshots from both version groups.

### TC-019 — Permission explanations are present

**Priority:** P1 | **Type:** Visual

**Requirement:** Every requested permission must have accurate explanatory subtext on the permission screen and relevant custom dialog.

**Preconditions:** The list of permissions requested by the app and the reason for each is known.

**Steps:**

1. Inspect each permission row and open each related custom dialog.

**Expected:**

- Subtext explains why the app needs the permission, matches the actual permission, is localized, and is not clipped.

**Evidence:** Screenshot inventory.

### TC-020 — Privacy Policy is visible on permission screen

**Priority:** P1 | **Type:** Runtime

**Requirement:** The Permission screen must display accessible Privacy Policy text/link.

**Preconditions:** Permission screen is reachable, and the correct Privacy Policy link is known.

**Steps:**

1. Open Permission.
2. Locate and tap Privacy Policy with and without a compatible browser available.

**Expected:**

- Text is visible and localized.
- Tap opens the intended destination or a safe error/chooser.
- No crash occurs.

**Evidence:** Link code reference, opened-intent log, and one screenshot of the permission screen.

### TC-021 — Back follows permission flow

**Priority:** P1 | **Type:** Runtime

**Requirement:** Back from Permission must follow the documented onboarding/permission flow rather than unexpectedly closing the app.

**Preconditions:** The expected Permission-screen Back flow is documented, and permissions can be reset.

**Steps:**

1. Test Back with all permissions denied, partially granted, and fully granted.

**Expected:**

- Correct destination opens for each state, with no crash, loop, or unintended app exit.

**Evidence:** Activity logs showing the destination for each permission state.

### TC-205 — Tapping anywhere on the permission screen or layout requests permission

**Priority:** P1 | **Type:** Runtime

**Requirement:** On a permission screen, or a permission layout shown inside another screen, a tap anywhere on the full view must start the permission request, not only a tap on the button.

**Preconditions:** Required permission is not granted. List every permission screen and every permission layout shown inside another screen.

**Steps:**

1. Open each permission screen and tap its button, icon, text, empty space, and edges in separate attempts.
2. Repeat on each permission layout shown inside another screen.
3. Tap quickly several times.
4. Tap Privacy Policy, Back, and any other separate control.
5. Grant the permission and return to the screen.

**Expected:**

- Every tap on the full permission view starts the same correct permission request.
- Rapid taps open only one request.
- Privacy Policy, Back, and other separate controls perform only their own action.
- When permission is permanently denied, the tap follows the documented Settings flow.
- After permission is granted, the permission layout is removed and no longer receives taps.

**Evidence:** Root view click listener in source code, clickable bounds from the UI hierarchy, and permission-request logs.
