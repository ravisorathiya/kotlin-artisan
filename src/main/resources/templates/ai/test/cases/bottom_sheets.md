# Bottom Sheet Dialogs

20 test cases. How to run them: [test_cases.md](../test_cases.md).

### TC-088 — Bottom sheet opens from its intended trigger

**Priority:** P1 | **Type:** Runtime

**Requirement:** Bottom sheet opens from its intended trigger.

**Preconditions:** App contains at least one bottom sheet.

**Steps:**

1. Open the screen containing the bottom-sheet trigger.
2. Tap the trigger.
3. Repeat from each entry point that uses the same or similar sheet.

**Expected:**

- The correct bottom sheet opens.
- Content and actions match the selected entry point.
- No unrelated sheet or stale content is shown.

**Evidence:** Screenshots and entry-point inventory.

### TC-089 — Bottom sheet does not open more than once

**Priority:** P1 | **Type:** Runtime

**Requirement:** Bottom sheet does not open more than once.

**Preconditions:** Bottom-sheet trigger is available.

**Steps:**

1. Tap the trigger repeatedly and rapidly.
2. Tap the trigger while the sheet is opening.
3. Dismiss and reopen the sheet.

**Expected:**

- Only one instance is displayed.
- Opening animation and content remain stable.
- No duplicate fragment, window, or overlay is created.

**Evidence:** UI hierarchy showing no more than one sheet.

### TC-090 — Bottom sheet drag behavior follows its configured state

**Priority:** P2 | **Type:** Runtime

**Requirement:** Bottom sheet drag behavior follows its configured state.

**Preconditions:** Bottom sheet supports dragging or multiple states.

**Steps:**

1. Drag the sheet upward.
2. Drag it downward.
3. Repeat with short and long gestures.

**Expected:**

- Sheet expands, collapses, or dismisses only according to its configured behavior.
- Content does not jump unexpectedly.
- Dragging does not trigger controls underneath the sheet.

**Evidence:** Sheet state from source code/logs after each gesture.

### TC-091 — Bottom sheet dismissal does not execute an action

**Priority:** P1 | **Type:** Runtime

**Requirement:** Bottom sheet dismissal does not execute an action.

**Preconditions:** Bottom sheet has selectable actions.

**Steps:**

1. Open the sheet.
2. Dismiss using Back, outside touch, or swipe where supported.
3. Reopen and inspect the underlying screen.

**Expected:**

- Dismissal alone does not execute a sheet action.
- Underlying screen remains in a valid state.
- No unintended data change or navigation occurs.

**Evidence:** State before and after dismissal, with relevant logs.

### TC-092 — Bottom sheet actions execute once

**Priority:** P1 | **Type:** Runtime

**Requirement:** Bottom sheet actions execute once.

**Preconditions:** Bottom sheet contains one or more actions.

**Steps:**

1. Tap each action once.
2. Repeat with rapid taps.
3. Reopen the sheet and test another action.

**Expected:**

- The intended action is executed once.
- Sheet dismissal and destination/state change are correct.
- Repeated taps do not create duplicate operations.

**Evidence:** Action result and relevant logs.

### TC-093 — Bottom sheet content is scrollable when required

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Bottom sheet content is scrollable when required.

**Preconditions:** Sheet content can exceed the available height.

**Steps:**

1. Open the sheet on a small-height device.
2. Scroll to the first and last content items.
3. Test with large font/display size.

**Expected:**

- All required content and actions remain reachable.
- Scrolling does not conflict with sheet dragging.
- No content is permanently hidden behind system bars or the sheet boundary.

**Evidence:** UI hierarchy bounds of the first and last items; screenshot only if content is hidden.

### TC-094 — Bottom sheet handles keyboard visibility

**Priority:** P1 | **Type:** Runtime

**Requirement:** Bottom sheet handles keyboard visibility.

**Preconditions:** Bottom sheet contains an editable input.

**Steps:**

1. Open the sheet and focus the input.
2. Show and hide the keyboard.
3. Enter text and submit or dismiss the sheet.

**Expected:**

- Input and relevant actions remain visible and reachable.
- Keyboard does not cover required controls.
- Text is retained or discarded according to the documented behavior.
- No layout jump or crash occurs.

**Evidence:** Input and action bounds with the keyboard open; screenshot only if a control is covered.

### TC-095 — Bottom sheet restores correctly after interruption

**Priority:** P1 | **Type:** Runtime

**Requirement:** Bottom sheet restores correctly after interruption.

**Preconditions:** Bottom sheet is open.

**Steps:**

1. Background the app and return.
2. Trigger a permitted system overlay.
3. Recreate the activity or rotate if the app supports that configuration.

**Expected:**

- Sheet is restored or dismissed according to the documented state policy.
- No orphaned dim layer, blank sheet, duplicate sheet, or invalid window remains.
- Underlying screen is usable.

**Evidence:** Lifecycle logs and UI hierarchy after each interruption.

### TC-096 — Bottom sheet follows active theme and locale

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Bottom sheet follows active theme and locale.

**Preconditions:** App supports theme and language changes.

**Steps:**

1. Open the sheet in light theme and inspect it.
2. Repeat in dark theme.
3. Repeat with a long-text locale and RTL locale where supported.

**Expected:**

- Sheet uses the active theme and correct layout direction.
- Text, icons, controls, and surfaces remain readable.
- No clipping, overlap, or unintended source-language strings appear.

**Evidence:** Screenshots for boundary cases.

### TC-148 — Back closes the bottom sheet before leaving the screen

**Priority:** P1 | **Type:** Runtime

**Requirement:** Back closes the bottom sheet before leaving the screen.

**Preconditions:** A bottom sheet is available. Include one with a text input, if the app has one.

**Steps:**

1. Open the sheet and press system Back once.
2. Press Back again.
3. Reopen the sheet, open the keyboard in its input, if available, and press Back repeatedly.
4. Repeat using the Back gesture, including a swipe that is cancelled before release.

**Expected:**

- Back closes only the sheet and keeps the user on the same screen.
- With the keyboard open, the first Back hides the keyboard and the next Back closes the sheet.
- The next Back after the sheet closes follows normal screen navigation.
- A cancelled gesture does not leave the sheet partly closed.
- A sheet that is intentionally non-dismissible follows its documented Back behavior.

**Evidence:** Observed Back sequence for button and gesture navigation.

### TC-149 — Bottom sheet shows and changes the correct item

**Priority:** P1 | **Type:** Runtime

**Requirement:** Bottom sheet shows and changes the correct item.

**Preconditions:** A list opens a bottom sheet for each item. Mark `NOT_APPLICABLE` if it does not.

**Steps:**

1. Open the sheet for the first, middle, and last items.
2. Close one item's sheet and immediately open another item's sheet.
3. Repeat after searching, sorting, or scrolling the list.
4. Perform an action such as rename, favorite, or delete on a known test item.

**Expected:**

- The title, details, and action states always belong to the tapped item.
- Details from the previously opened item never appear.
- The action changes only the selected item, and the list updates immediately.
- Deleting the item closes the sheet without a crash.

**Evidence:** Tapped item versus sheet content and changed item; Logcat if a failure occurs.

### TC-150 — Bottom sheet selection is shown, applied, and saved correctly

**Priority:** P1 | **Type:** Runtime

**Requirement:** Bottom sheet selection is shown, applied, and saved correctly.

**Preconditions:** A bottom sheet contains selectable options, such as sort, filter, theme, or quality.

**Steps:**

1. Open the sheet and note the current selection.
2. Select a different option and apply it using the documented method.
3. Reopen the sheet.
4. Change the selection, then dismiss the sheet without applying, if it has a separate Apply action.
5. Restart the app and reopen the sheet, if the setting is designed to be saved.

**Expected:**

- The current option is clearly marked when the sheet opens.
- The new option takes effect immediately and is marked when the sheet is reopened.
- Only one option is marked in a single-select list.
- Dismissing without applying keeps the previous option.
- Saved settings remain after an app restart.

**Evidence:** Selection before and after each step; screenshot only if the state is incorrect.

### TC-151 — Reopened bottom sheet starts in the correct state

**Priority:** P2 | **Type:** Runtime

**Requirement:** Reopened bottom sheet starts in the correct state.

**Preconditions:** Bottom sheet can be opened repeatedly.

**Steps:**

1. Open the sheet, scroll its content, expand it, and enter text, where supported.
2. Dismiss it without saving.
3. Reopen it from the same trigger.
4. Open and close it at least 10 times.

**Expected:**

- The sheet opens at its designed height and scroll position.
- Unsaved text and old error messages are cleared or retained as documented.
- Content remains complete, with no blank or duplicated items.
- Repeated use causes no crash, visible slowdown, or leftover dim layer.

**Evidence:** Reopened state and filtered Logcat; screenshot only if the state is incorrect.

### TC-152 — Bottom sheet blocks interaction with the screen behind it

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Bottom sheet blocks interaction with the screen behind it.

**Preconditions:** A modal bottom sheet is open over clickable or scrollable content. Mark `NOT_APPLICABLE` for non-modal sheets.

**Steps:**

1. Tap a control visible behind the sheet.
2. Scroll the sheet content to its top and bottom and continue swiping.
3. Tap an empty area inside the sheet.
4. Close the sheet and use the screen normally.

**Expected:**

- Tapping outside follows the dismissal policy and does not click the control behind the sheet.
- The screen behind does not scroll.
- Tapping an empty area inside the sheet does not dismiss it.
- The dim layer covers the background evenly and is removed completely after closing.
- Status and navigation bars return to their previous state.

**Evidence:** Test notes; screenshot only if the background or system bars are incorrect.

### TC-153 — Bottom sheet fits all screen sizes and navigation modes

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Bottom sheet fits all screen sizes and navigation modes.

**Preconditions:** At least one small and one large device or emulator is available.

**Steps:**

1. Open the sheet on each screen size.
2. Repeat with gesture and three-button navigation.
3. Repeat in landscape and split-screen mode, if supported.
4. Inspect the corners, drag handle, last item, and bottom buttons.

**Expected:**

- The sheet's bottom buttons and last item are not hidden behind the navigation bar.
- No unintended gap or mismatched color appears below the sheet.
- Rounded corners are clean, without square edges or background showing through.
- Important content is reachable in every supported configuration.
- On large screens, the sheet width follows the approved design.

**Evidence:** Notes for each configuration; screenshot only if the layout is incorrect.

### TC-154 — Bottom sheet handles loading, empty, and error states

**Priority:** P1 | **Type:** Runtime

**Requirement:** Bottom sheet handles loading, empty, and error states.

**Preconditions:** The sheet loads its content from storage or the network. Mark `NOT_APPLICABLE` if its content is fixed.

**Steps:**

1. Open the sheet with normal data.
2. Repeat with slow loading, no data, and a failed or offline request.
3. Dismiss the sheet while content is still loading.
4. Reopen it and retry after restoring normal conditions.

**Expected:**

- A loading, empty, or error state is shown instead of a blank sheet.
- The sheet does not jump unexpectedly when content arrives.
- Dismissing during loading does not cause a crash or reopen the sheet later.
- Retry loads the correct content without duplicates.
- Messages are localized and do not show technical details.

**Evidence:** State shown for each condition and filtered Logcat.

### TC-155 — Dialogs and screens opened from a bottom sheet work correctly

**Priority:** P1 | **Type:** Runtime

**Requirement:** Dialogs and screens opened from a bottom sheet work correctly.

**Preconditions:** A bottom sheet action opens a dialog, another sheet, a new screen, or an external app.

**Steps:**

1. Tap each such action and observe what happens to the sheet.
2. Cancel or go back from the opened destination.
3. Repeat and complete the action.
4. Rapidly tap two different actions.

**Expected:**

- The destination appears above the sheet or after it closes, as documented.
- Only one destination opens, and it is never hidden behind the sheet.
- Cancelling or returning leaves the user in the documented state.
- No duplicate dim layer, stuck sheet, or window leak remains.

**Evidence:** Destination and return state for each action; Logcat if a failure occurs.

### TC-156 — Bottom sheet ad does not block or disturb the sheet

**Priority:** P2 | **Type:** Runtime

**Requirement:** Bottom sheet ad does not block or disturb the sheet.

**Preconditions:** Bottom sheet contains an ad. Mark `NOT_APPLICABLE` if it does not.

**Steps:**

1. Open the sheet with the ad loaded, loading slowly, failed, and disabled by configuration.
2. Use the sheet actions while the ad is still loading.
3. Drag and scroll the sheet, starting the gesture on the ad.
4. Repeat while offline.

**Expected:**

- The sheet opens without waiting for the ad.
- Actions do not move when the ad loads or fails.
- Clear space between the ad and actions prevents accidental clicks.
- Dragging or scrolling does not open the ad.
- A failed, disabled, or offline ad leaves no blank area.

**Evidence:** Ad state and filtered Logcat; screenshot only if the layout is incorrect.

### TC-157 — Bottom sheet is usable with a screen reader

**Priority:** P2 | **Type:** Runtime/accessibility

**Requirement:** Bottom sheet is usable with a screen reader.

**Preconditions:** TalkBack or an equivalent screen reader is available.

**Steps:**

1. Enable the screen reader and open the sheet.
2. Move focus through all content and actions.
3. Select an option and dismiss the sheet without using a drag gesture.

**Expected:**

- Focus moves into the sheet, and its title or purpose is announced.
- Focus does not move to content behind a modal sheet.
- Controls have localized labels, selected states are announced, and touch targets are at least 48 x 48 dp.
- The sheet can be dismissed without dragging.
- After closing, focus returns to the trigger or another sensible place.

**Evidence:** Announced labels and focus order; accessibility scanner output if available.

### TC-158 — Bottom sheet controls show a correct ripple effect

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Bottom sheet controls show a correct ripple effect.

**Preconditions:** Bottom sheet is open. Include option rows, buttons, and the Close icon that are available.

**Steps:**

1. Tap each available control, reopening the sheet as needed.
2. Press and hold each control, then drag the finger away and release.
3. Tap the first and last rows near the sheet's rounded corners.
4. Repeat in light and dark themes.

**Expected:**

- Every enabled control shows an immediate, visible ripple within its intended boundary.
- Row ripples cover the full row and do not extend beyond the sheet's rounded corners.
- Each tap performs its action once; dragging away before release does not perform it.
- Titles, dividers, the drag handle, and disabled rows show no ripple unless they are clickable by design.
- Controls that are not part of the app's design are recorded as not applicable rather than failed.

**Evidence:** Control list with the result for each; one screenshot only if a visual check is needed.
