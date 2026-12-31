# Exit Dialog

17 test cases. How to run them: [test_cases.md](../test_cases.md).

### TC-082 — Exit dialog appears only from configured exit action

**Priority:** P1 | **Type:** Runtime

**Requirement:** Exit dialog appears only from configured exit action.

**Preconditions:** App has an exit confirmation dialog by design.

**Steps:**

1. Open the Home screen.
2. Trigger the documented exit action.
3. Navigate between screens and use Back on screens that should navigate normally.

**Expected:**

- Exit dialog appears only at the configured exit entry point.
- Back navigation on secondary screens does not show an unintended exit dialog.
- No duplicate dialog is displayed.

**Evidence:** Activity logs and UI hierarchy after each Back press.

### TC-083 — Cancel keeps the user on the same screen

**Priority:** P1 | **Type:** Runtime

**Requirement:** Cancel keeps the user on the same screen.

**Preconditions:** Exit dialog is open.

**Steps:**

1. Tap Cancel.
2. Repeat using the dialog's close control if available.

**Expected:**

- Dialog closes.
- User remains on the same screen.
- Screen state and entered data are retained.
- No exit operation is triggered.

**Evidence:** Current activity and screen state before and after Cancel.

### TC-084 — Confirm exit performs the documented action once

**Priority:** P1 | **Type:** Runtime

**Requirement:** Confirm exit performs the documented action once.

**Preconditions:** Exit dialog is open.

**Steps:**

1. Tap the confirmation action once.
2. Repeat with rapid taps.

**Expected:**

- The configured exit behavior occurs once.
- No duplicate navigation, repeated action, or crash occurs.
- The app does not claim to have exited while remaining in an unintended intermediate state.

**Evidence:** Task/activity logs.

### TC-085 — Exit dialog handles system Back and outside touch correctly

**Priority:** P2 | **Type:** Runtime

**Requirement:** Exit dialog handles system Back and outside touch correctly.

**Preconditions:** Exit dialog is open.

**Steps:**

1. Press system Back.
2. Reopen the dialog.
3. Tap outside the dialog.

**Expected:**

- Each dismissal method follows the documented dialog policy.
- Dismissal does not trigger the positive/exit action.
- The underlying screen remains usable.

**Evidence:** Dialog state in the UI hierarchy after each interaction.

### TC-086 — Repeated exit triggers do not stack dialogs

**Priority:** P1 | **Type:** Runtime

**Requirement:** Repeated exit triggers do not stack dialogs.

**Preconditions:** Exit dialog is available.

**Steps:**

1. Trigger the exit dialog.
2. Rapidly repeat the exit action or tap the triggering control.
3. Dismiss the dialog and trigger it again.

**Expected:**

- At most one exit dialog is visible at a time.
- No duplicate dialog fragments/windows or stale overlay remains.
- The dialog can be opened normally again after dismissal.

**Evidence:** UI hierarchy showing no more than one dialog.

### TC-087 — Exit dialog respects theme, font scale, and insets

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Exit dialog respects theme, font scale, and insets.

**Preconditions:** Exit dialog is available.

**Steps:**

1. Inspect in light and dark themes.
2. Repeat at default and largest supported font/display sizes.
3. Test gesture and three-button navigation where available.

**Expected:**

- Text and actions remain readable and reachable.
- Dialog respects system insets.
- Buttons do not overlap, clip, or move outside the dialog.
- Colors and surfaces follow the active theme.

**Evidence:** Boundary screenshots.

### TC-137 — Exit dialog survives screen recreation and interruption

**Priority:** P1 | **Type:** Runtime

**Requirement:** Exit dialog survives screen recreation and interruption.

**Preconditions:** Exit dialog is open.

**Steps:**

1. Change the theme from light to dark and back to light.
2. Rotate the device, if the app supports it.
3. Press Home, then return to the app from Recents.
4. Lock and unlock the device.
5. Repeat with a controlled process-death test.
6. Use Cancel, reopen the dialog, and use the exit action.

**Expected:**

- The dialog is restored once or dismissed, according to the documented design.
- No crash, window leak, duplicate dialog, or leftover dim layer occurs.
- A restored dialog uses the current theme, and all of its buttons still work.
- The app never exits without the user confirming.

**Evidence:** Dialog state after each interruption and filtered Logcat; screenshot only if the state is incorrect.

### TC-138 — App closes completely after exit and relaunches cleanly

**Priority:** P1 | **Type:** Runtime

**Requirement:** App closes completely after exit and relaunches cleanly.

**Preconditions:** Exit dialog is available and the app is online.

**Steps:**

1. Navigate through several screens, return to Home, and confirm exit.
2. Observe the screen shown after exit.
3. Relaunch the app from the launcher.
4. Exit again and relaunch from Recents, if the app is still listed.
5. Repeat the exit and relaunch quickly several times.

**Expected:**

- All app screens close; no earlier app screen or blank screen appears after exit.
- Relaunch follows the normal returning-user route and does not repeat onboarding.
- The exit dialog is not already open after relaunch.
- Saved settings and data are retained.
- No crash or ANR occurs during exit or relaunch.

**Evidence:** Activity/task state after exit and filtered Logcat.

### TC-139 — Back closes open Home states before showing the exit dialog

**Priority:** P1 | **Type:** Runtime

**Requirement:** Back closes open Home states before showing the exit dialog.

**Preconditions:** Home contains at least one closable state, such as a drawer, search, selection mode, bottom sheet, popup menu, or non-default tab.

**Steps:**

1. Open each available state on Home and press Back once.
2. Press Back again until Home is in its normal state.
3. Press Back once more.
4. Open the keyboard on Home, if possible, and press Back.

**Expected:**

- Back closes the open state first without showing the exit dialog.
- A non-default tab follows the documented Back behavior.
- The exit dialog appears only when Home has nothing left to close.
- One Back press performs only one action.

**Evidence:** Observed Back sequence for each available state.

### TC-140 — Exit dialog opens correctly with gesture and button Back

**Priority:** P1 | **Type:** Runtime

**Requirement:** Exit dialog opens correctly with gesture and button Back.

**Preconditions:** Online Home screen is in its normal state, and gesture and three-button navigation can be selected.

**Steps:**

1. Trigger Back using three-button navigation.
2. Trigger Back using a swipe from the left edge and then the right edge.
3. Start a Back swipe and cancel it before release.
4. On Android versions with predictive Back, swipe slowly and observe the preview.
5. With the dialog open, repeat the Back gesture.

**Expected:**

- Button and gesture Back both open the same exit dialog.
- A cancelled swipe does not open the dialog or exit the app.
- The app does not skip the dialog and close directly while online.
- Predictive Back does not show a misleading or broken preview.
- Back on the open dialog follows its documented dismissal behavior.

**Evidence:** Result for each navigation mode and Android version.

### TC-141 — Exit behavior follows network changes

**Priority:** P1 | **Type:** Runtime

**Requirement:** Exit behavior follows network changes.

**Preconditions:** The app shows an exit dialog online and closes directly from Home while offline, as defined in TC-039.

**Steps:**

1. Press Back on Home while online and cancel the dialog.
2. Turn off all connectivity and press Back on Home.
3. Relaunch the app offline, restore connectivity, wait for the online state, and press Back on Home.
4. Open the exit dialog online, then turn off connectivity while it is open.
5. Use Cancel, reconnect, reopen the dialog, turn off connectivity again, and confirm exit.

**Expected:**

- The dialog appears while online, and the app closes directly while offline.
- The behavior updates after a network change without needing an app restart.
- Losing connectivity while the dialog is open does not crash, freeze, or close it unexpectedly.
- Both buttons keep working without a network connection.

**Evidence:** Network state and Back result for each step.

### TC-142 — Exit dialog ad does not block or disturb the dialog

**Priority:** P1 | **Type:** Runtime

**Requirement:** Exit dialog ad does not block or disturb the dialog.

**Preconditions:** Exit dialog contains an ad. Mark `NOT_APPLICABLE` if it does not.

**Steps:**

1. Open the dialog with the ad already loaded.
2. Repeat with a slow network, a failed ad, and the ad disabled by configuration.
3. Tap Cancel and Exit while the ad is still loading.
4. Open and close the dialog several times.
5. Tap the ad and return to the app.

**Expected:**

- The dialog opens immediately and does not wait for the ad.
- Buttons do not move when the ad loads or fails, preventing accidental ad clicks.
- There is clear space between the ad and the dialog buttons.
- A failed or disabled ad leaves no blank area.
- Returning from the ad does not crash the app, exit it, or duplicate the dialog.
- Repeated opening does not cause unnecessary duplicate ad requests.

**Evidence:** Ad state, ad request count, and filtered Logcat; screenshot only if the layout is incorrect.

### TC-143 — Exit dialog text and buttons are localized

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Exit dialog text and buttons are localized.

**Preconditions:** The app supports multiple languages.

**Steps:**

1. Open the exit dialog in the default language.
2. Change the app language and reopen it.
3. Repeat in a language with long text and in an RTL language, if supported.

**Expected:**

- Title, message, and buttons use the selected app language.
- Long text wraps without clipping or overlapping the buttons.
- Layout and button order follow RTL direction where required.
- The app name is correct, and the exit and cancel actions are clearly distinguishable.

**Evidence:** Locale and result for each language; screenshot only if text or layout is incorrect.

### TC-144 — Exit dialog blocks interaction with the screen behind it

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Exit dialog blocks interaction with the screen behind it.

**Preconditions:** Exit dialog is open over a screen containing clickable or scrollable content.

**Steps:**

1. Tap and scroll the visible area behind the dialog.
2. Tap an empty area inside the dialog.
3. Inspect the dim layer, status bar, and navigation bar.
4. Close the dialog and use the screen normally.

**Expected:**

- Controls behind the dialog are not clicked and content does not scroll.
- Tapping an empty area inside the dialog does not dismiss it or trigger an action.
- The background is dimmed evenly according to the design.
- The dim layer is removed completely after closing, and system bars return to their previous state.

**Evidence:** Test notes; screenshot only if the background or system bars are incorrect.

### TC-145 — Additional exit dialog actions work correctly

**Priority:** P2 | **Type:** Runtime

**Requirement:** Additional exit dialog actions work correctly.

**Preconditions:** Exit dialog contains extra actions, such as Rate, Share, Feedback, or More Apps. Mark `NOT_APPLICABLE` if it does not.

**Steps:**

1. Tap each extra action once and verify its destination.
2. Return to the app after each action.
3. Rapidly double-tap each action.
4. Repeat with the required external app unavailable, if possible.

**Expected:**

- Each action opens the correct destination once.
- Using an extra action does not unexpectedly exit the app.
- Returning shows the documented state without a duplicate or broken dialog.
- An unavailable external app shows a suitable message or fallback without a crash.

**Evidence:** Destination and return state for each action; Logcat if a failure occurs.

### TC-146 — Exit dialog is usable with a screen reader

**Priority:** P2 | **Type:** Runtime/accessibility

**Requirement:** Exit dialog is usable with a screen reader.

**Preconditions:** TalkBack or an equivalent screen reader is available.

**Steps:**

1. Enable the screen reader and open the exit dialog.
2. Move focus through every element in the dialog.
3. Activate Cancel, reopen the dialog, and activate Exit.

**Expected:**

- Focus moves into the dialog, and its title or message is announced.
- Focus does not move to content behind the dialog.
- Buttons and icons have clear localized labels and adequate touch targets (at least 48 x 48 dp).
- After Cancel, focus returns to a sensible place on the screen.

**Evidence:** Announced labels and focus order; accessibility scanner output if available.

### TC-147 — Exit dialog buttons show a correct ripple effect

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Exit dialog buttons show a correct ripple effect.

**Preconditions:** Exit dialog is open. Include Cancel, Exit, the Close icon, and extra actions that are available.

**Steps:**

1. Tap each available control and observe its touch feedback, reopening the dialog as needed.
2. Press and hold each control, then drag the finger away and release.
3. Repeat in light and dark themes.

**Expected:**

- Every control shows an immediate, visible ripple within its rounded boundary.
- Each tap performs its action once; dragging away before release does not perform it.
- Non-clickable text and empty dialog areas show no ripple.
- Controls that are not part of the app's design are recorded as not applicable rather than failed.

**Evidence:** Control list with the result for each; one screenshot only if a visual check is needed.
