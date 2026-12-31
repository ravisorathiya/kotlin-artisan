# Home and Common App Behavior

20 test cases. How to run them: [test_cases.md](../test_cases.md).

### TC-022 — App screens remain in required orientation

**Priority:** P1 | **Type:** Runtime

**Requirement:** No screen may rotate when device auto-rotate changes orientation, unless a specific screen is explicitly approved to rotate.

**Preconditions:** Auto-rotate is available, and any screens approved to rotate are listed.

**Steps:**

1. Enable auto-rotate.
2. Visit every screen/dialog.
3. Rotate portrait-landscape-portrait.

**Expected:**

- Each non-exempt screen stays in its required orientation without recreation glitches or state loss.

**Evidence:** Orientation setting for each screen from the manifest/source code and configuration logs; list approved exceptions.

### TC-023 — Status and navigation bars are correct

**Priority:** P1 | **Type:** Visual

**Requirement:** Status and navigation bars must render correctly on every screen in light and dark device themes.

**Preconditions:** Light and dark device themes are available. Use both gesture and three-button navigation where possible.

**Steps:**

1. Inspect every screen/dialog in both themes and in gesture/three-button navigation where possible.

**Expected:**

- Bars have readable icons, correct colors/insets, no overlap, and no unexpected visibility changes.

**Evidence:** Representative screenshots plus route checklist.

### TC-024 — Search Back behavior is step-by-step

> **Covered by:** TC-107 — Back handles keyboard, query, and Search screen in the correct order.

**Priority:** P1 | **Type:** Runtime

**Requirement:** With Search open and text entered, Back must unwind states step-by-step instead of closing the screen directly.

**Preconditions:** Search is available with data that returns results.

**Steps:**

1. Open Search.
2. Type a query with keyboard visible.
3. Press Back repeatedly.

**Expected:**

- First Back hides keyboard, next clears/closes search as designed, and only a later Back leaves the screen.
- Entered state is not skipped unexpectedly.

**Evidence:** Keyboard state, query, and current activity after each Back press.

### TC-025 — Shared content includes app name as Gmail subject

**Priority:** P2 | **Type:** Runtime

**Requirement:** Sharing the app or app-managed data to Gmail must populate the subject with the app name everywhere sharing is offered.

**Preconditions:** Gmail is installed with a signed-in test account, and the app has content that can be shared.

**Steps:**

1. Trigger Share App and every content-share action.
2. Choose Gmail.
3. Inspect compose fields for single and multiple items.

**Expected:**

- Subject contains the correct localized/product app name.
- Attachment/body is correct.
- No blank or internal package name appears.

**Evidence:** Gmail compose screenshots for each share entry point.

### TC-026 — Back buttons are visually consistent

**Priority:** P2 | **Type:** Visual

**Requirement:** Back buttons must use the same approved asset and dimensions throughout the app, except documented RTL mirroring.

**Preconditions:** The approved Back icon and its dimensions are known.

**Steps:**

1. Capture every toolbar/back button in light, dark, LTR, and RTL modes.

**Expected:**

- Size, touch target, padding, tint, alignment, and style are consistent and accessible.

**Evidence:** Comparison sheet with measured bounds.

### TC-027 — Long-press animation stays within bottom button

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Long-pressing any bottom button must not let its animation or text be clipped or extend into an ad.

**Preconditions:** A screen with bottom buttons is available. Use a test ad near the buttons, if the screen has one.

**Steps:**

1. Long-press every bottom action with an ad loaded and without an ad.
2. Inspect tooltip/text and ripple/alpha animation.

**Expected:**

- Feedback remains within the intended rounded/button boundary, text is readable, and the ad is neither covered nor clicked.

**Evidence:** Ripple/label code reference, ad-click logs, and one screenshot of the pressed state if a visual check is needed.

### TC-028 — Drawer is full-screen and has Close action

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** If a navigation drawer exists, it must open to the approved full-screen extent and provide a working Close button.

**Preconditions:** App has a navigation drawer. Mark `NOT_APPLICABLE` if it does not.

**Steps:**

1. Open the drawer on small/large screens.
2. Tap Close.
3. Reopen and use system Back.

**Expected:**

- Drawer fills the designed area, handles system insets, and both Close and Back dismiss it once without navigating away.

**Evidence:** One screenshot of the open drawer and UI hierarchy after Close and Back.

### TC-029 — Drawer does not remain open after navigation

**Priority:** P2 | **Type:** Runtime

**Requirement:** After opening a destination from the drawer, returning must not reveal a drawer that was left open.

**Preconditions:** App has a navigation drawer that opens other screens. Mark `NOT_APPLICABLE` if it does not.

**Steps:**

1. Open each drawer destination.
2. Press Back to return.
3. Repeat after process recreation if feasible.

**Expected:**

- Destination opens with drawer closed.
- Returning shows the previous screen normally, not an open/stale drawer.

**Evidence:** Drawer state in the UI hierarchy after returning from each destination.

### TC-030 — Closing popup restores immersive navigation state

**Priority:** P2 | **Type:** Runtime

**Requirement:** On Android 10 and lower, closing a popup/dialog must not leave the navigation bar visible when the host screen requires it hidden.

**Preconditions:** Devices or emulators with Android 8, 9, and 10 are available, and the app has screens with the navigation bar hidden.

**Steps:**

1. On Android 8, 9, and 10, open and close every popup/dialog on immersive screens using buttons, Back, and outside tap where allowed.

**Expected:**

- System navigation returns to the host screen's required visibility without layout jump.

**Evidence:** System-bar visibility from window state for each OS version and popup type.

### TC-031 — Search includes a Close button

> **Covered by:** TC-124 — Close icon clears the search text.

**Priority:** P1 | **Type:** Runtime

**Requirement:** Every expanded search UI must provide a visible, accessible Close/Clear control.

**Preconditions:** App has at least one searchable screen.

**Steps:**

1. Open Search on every searchable screen.
2. Inspect and tap the control with empty and non-empty queries.

**Expected:**

- Control is visible, has an adequate touch target/content description, and performs the documented clear/close behavior.

**Evidence:** Screenshots and accessibility inspector output.

### TC-032 — Long search text does not overlap Close icon

**Priority:** P2 | **Type:** Visual

**Requirement:** Long query text must not overlap the Search Close icon.

**Preconditions:** Search is open and accepts text input.

**Steps:**

1. Enter a query longer than the visible width, including RTL text and large font size.
2. Move the cursor to the end.

**Expected:**

- Text scrolls/clips within its field with reserved icon space.
- Icon remains visible and tappable.

**Evidence:** LTR/RTL screenshots at normal and large font sizes.

### TC-033 — Search keyboard action is Search

> **Covered by:** TC-111 — Search keyboard displays the Search IME action.

**Priority:** P2 | **Type:** Runtime

**Requirement:** The soft keyboard action for Search must display Search as specified.

**Preconditions:** Search is available, and Gboard is installed.

**Steps:**

1. Focus each Search field using at least Gboard and one OEM keyboard if available.

**Expected:**

- IME action displays Search.
- Pressing it performs the documented behavior without inserting a newline.

**Evidence:** IME action code reference and input-method state; screenshot only if the action key is incorrect.

### TC-034 — Search survives device theme change

> **Covered by:** TC-106 — Search query and results survive screen recreation.

**Priority:** P1 | **Type:** Runtime

**Requirement:** Search UI and results must remain correct when the device theme changes.

**Preconditions:** Search is available with data that returns results, and light/dark themes are supported.

**Steps:**

1. Enter a query with results.
2. Change light to dark and back while Search is active.

**Expected:**

- Query/results remain correct, colors stay readable, no duplication/crash occurs, and Search controls still work.

**Evidence:** Query and result count before and after the theme change; screenshot only if colors need a visual check.

### TC-035 — Empty search shows explanatory state

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** A query with no matching data must show a relevant empty-state message instead of a blank screen.

**Preconditions:** The searchable screen contains data, and a value that matches no item is known.

**Steps:**

1. Search for a guaranteed non-existent value on each searchable screen.

**Expected:**

- Localized no-results text/illustration appears.
- Existing list does not remain misleadingly visible.
- Clearing query restores data.

**Evidence:** One screenshot of the no-results state and item count after clearing.

### TC-036 — Back exits selection before screen

> **Covered by:** TC-173 — Back clears the selection before leaving the screen.

**Priority:** P1 | **Type:** Runtime

**Requirement:** When selection mode is active, the first Back must clear/close selection; the second Back must navigate away.

**Preconditions:** A list that supports multi selection contains several items.

**Steps:**

1. Select one and multiple items.
2. Press Back twice.
3. Repeat with gesture Back.

**Expected:**

- First Back returns to normal list with no selected items and stays on screen.
- Second Back follows normal navigation.

**Evidence:** Selected count and current activity after each Back press.

### TC-037 — Selection survives pause/resume and theme recreation

> **Covered by:** TC-174 — Item selection survives screen recreation.

**Priority:** P1 | **Type:** Runtime

**Requirement:** Selection state must remain accurate after pause/resume, ad return, and theme change.

**Preconditions:** A list that supports multi selection contains several uniquely named items.

**Steps:**

1. Select multiple known items.
2. Background/restore.
3. Open/close an ad.
4. Change theme.
5. Verify items/count after each action.

**Expected:**

- The same items remain selected exactly once, count and actions are correct, and no stale highlight or crash occurs.

**Evidence:** Before/after screenshots with item identifiers and state logs.

### TC-038 — Non-permission custom dialogs dismiss outside

**Priority:** P2 | **Type:** Runtime

**Requirement:** All custom dialogs other than permission dialogs must dismiss when tapping outside, unless an explicit design requirement says otherwise.

**Preconditions:** A list of all non-permission custom dialogs and any approved exceptions is available.

**Steps:**

1. Open every non-permission custom dialog.
2. Tap outside.
3. Repeat after reopening.

**Expected:**

- Dialog dismisses cleanly, host screen remains usable, and no action is executed accidentally.

**Evidence:** Dialog cancel setting in source code and UI hierarchy after an outside tap; document approved exceptions.

### TC-039 — Back closes Home directly while offline

**Priority:** P0 | **Type:** Runtime

**Requirement:** With data/internet off, Back on Home must close the app directly without an exit dialog.

**Preconditions:** Onboarding is complete and the device can be taken offline.

**Steps:**

1. Disable Wi-Fi/mobile data.
2. Open Home.
3. Press system Back once.

**Expected:**

- App task closes.
- No exit dialog, ad, crash, or reopen occurs.

**Evidence:** Activity/task logs and network state.

### TC-040 — No ads or ad placeholders while offline

**Priority:** P0 | **Type:** Runtime

**Requirement:** When offline, no ad or empty ad container may appear on any screen.

**Preconditions:** Onboarding is complete, and the screens that normally contain ads are known.

**Steps:**

1. Disable all connectivity before launch.
2. Visit every reachable screen.
3. Repeat after an online ad was previously cached, then go offline.

**Expected:**

- Ads are not shown and ad containers collapse without blank gaps, stale creatives, or layout jumps.

**Evidence:** Route screenshots and connectivity/ad logs.

### TC-206 — Copy action shows only one confirmation message

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** When the user copies a number, OTP, text, or any other content, only one confirmation must appear. The app's custom toast and the system copy message must never both appear for the same copy.

**Preconditions:** One device or emulator with Android 12L or lower and one with Android 13 or higher are available. List every copy action in the app, including copy buttons, long-press copy, and notification copy actions.

**Steps:**

1. On Android 13 or higher, use each copy action once and observe the messages.
2. Repeat on Android 12L or lower.
3. Tap a copy action quickly several times.
4. Paste the copied content into another app.

**Expected:**

- Android 13 or higher shows only the system copy message; the app does not show its own toast.
- Android 12L or lower shows only the app's own copied message, once, in the selected app language.
- Rapid taps do not queue repeated messages.
- The pasted content exactly matches the copied number, OTP, or text.

**Evidence:** Source check that the app's copied toast is limited to Android 12L (API 32) or lower for every copy action, plus one screenshot after copying on each version group.
