# Click Animation and Long-Press Labels

15 test cases. How to run them: [test_cases.md](../test_cases.md).

### TC-058 — Clickable controls have bounded feedback

> **Covered by:** TC-190 through TC-202, which test ripple, click, and long-press label behavior in detail.

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** Every clickable control must show the approved alpha/ripple animation within its rounded boundary; long press must show the intended label/tooltip where applicable.

**Preconditions:** App is installed, and all of its screens are reachable.

**Steps:**

1. Build an inventory of clickable controls.
2. Tap and long-press each in light/dark and LTR/RTL modes.

**Expected:**

- Feedback is immediate, smooth, bounded, and not clipped.
- Control activates once.
- Applicable long-press label is correct, localized, and readable.

**Evidence:** Completed control inventory and click/ripple code references; screenshot only if a visual check is needed. List exceptions approved by design/accessibility rules.

### TC-190 — Ripple stays within the item boundary

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** Ripple stays within the item boundary.

**Preconditions:** A list of clickable controls with different shapes is available, such as rounded buttons, cards, circular icons, chips, and list rows.

**Steps:**

1. Press and hold the center of each control until the ripple is fully visible.
2. Repeat near each edge and corner of the control.
3. Repeat on the first and last items of a rounded list or card.

**Expected:**

- The ripple covers the item's intended touch area and stops exactly at its boundary.
- The ripple follows the item's shape, including rounded corners and circles.
- No square ripple appears on a rounded or circular item.
- The ripple does not extend into the item's outer margin or shadow.

**Evidence:** Control list with the result for each shape; screenshot only if the ripple crosses the boundary.

### TC-191 — Ripple color is visible in light and dark themes and on primary color items

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** Ripple color is visible in light and dark themes and on primary color items.

**Preconditions:** The app supports light and dark themes and has items with normal, primary color, and image or gradient backgrounds.

**Steps:**

1. In the light theme, press and hold items on normal backgrounds.
2. Press and hold items with a primary color background, such as main buttons and selected tabs.
3. Press and hold items with an image or gradient background.
4. Repeat every check in the dark theme.
5. Change the theme while the app is open and check again.

**Expected:**

- The ripple is clearly visible on every background in both themes.
- On primary color items, the ripple uses a contrasting color and does not blend into the background.
- The ripple is not too strong, and text and icons remain readable while it is displayed.
- Ripple color updates after a theme change without restarting the app.

**Evidence:** Result for each background and theme, with a ripple color reference; screenshot only if the color is incorrect.

### TC-192 — Ripple is not cut off and does not overlap other views

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** Ripple is not cut off and does not overlap other views.

**Preconditions:** Screens with closely placed items are available, such as lists, grids, toolbars, and bottom navigation.

**Steps:**

1. Press and hold items that are next to other items, dividers, and screen edges.
2. Repeat on toolbar icons and bottom navigation items.
3. Repeat on partly scrolled items at the top and bottom of a list.
4. Repeat with the largest font size and in an RTL language, if supported.

**Expected:**

- The complete ripple is visible and is not cut by a parent view, divider, or neighboring item.
- The ripple does not draw over neighboring items, text, ads, or system bars.
- The ripple appears behind the item's text and icon or over them as designed, without hiding them.
- The item's size and position do not change while the ripple is displayed.

**Evidence:** Screen and item list with the result for each; screenshot only if the ripple is cut off or overlaps.

### TC-193 — Only clickable items show click feedback

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Only clickable items show click feedback.

**Preconditions:** A list of clickable and non-clickable views on each screen is available.

**Steps:**

1. Tap every clickable item.
2. Tap titles, descriptions, dividers, empty areas, and decorative images that are not clickable.
3. Tap disabled buttons and items.

**Expected:**

- Every enabled clickable item shows its approved ripple or click animation.
- Non-clickable views show no ripple and perform no action.
- Disabled items look disabled, show no ripple, and perform no action.

**Evidence:** Screen list with missing or incorrect feedback recorded.

### TC-194 — Ripple starts immediately and ends cleanly

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Ripple starts immediately and ends cleanly.

**Preconditions:** Clickable items are available, including items in a scrollable list.

**Steps:**

1. Tap an item briefly, then press and hold it.
2. Press an item, drag the finger outside it, and release.
3. Touch a list item and start scrolling.
4. Tap an item that opens another screen, then return.
5. Tap an item that opens a dialog, then close the dialog.

**Expected:**

- Feedback starts without noticeable delay and is visible even on a brief tap.
- Dragging outside before release ends the ripple and does not perform the action.
- Scrolling does not leave a ripple on list items or click them.
- No ripple or pressed color remains after release or after returning to the screen.

**Evidence:** Result for each interaction; one screenshot only if a visual check is needed.

### TC-195 — Rapid taps perform the action only once

**Priority:** P1 | **Type:** Runtime

**Requirement:** Rapid taps perform the action only once.

**Preconditions:** Items that open screens, open dialogs, or perform actions are available.

**Steps:**

1. Rapidly double-tap each type of item.
2. Tap two different items at almost the same time.
3. Tap an item repeatedly while its destination is opening.
4. Rapidly tap items designed for repeated use, such as calculator keys or plus and minus buttons, if available.

**Expected:**

- Only one screen, dialog, or action is started for one intended click.
- Two items tapped together do not open two screens.
- Items designed for repeated use register every tap.
- No crash or stuck ripple occurs.

**Evidence:** Opened screens or action count for each item, with filtered Logcat.

### TC-196 — Complete item area is clickable and shows the ripple

**Priority:** P2 | **Type:** Runtime

**Requirement:** Complete item area is clickable and shows the ripple.

**Preconditions:** Clickable rows, cards, and icons are available.

**Steps:**

1. Tap the text, icon, empty space, and edges of each row or card.
2. Tap slightly around small icons, such as Close and More.
3. Repeat in an RTL language, if supported.

**Expected:**

- Every part of a clickable row or card performs the same action, except separate buttons inside it.
- The ripple covers the complete row or card, not only its text or icon.
- Small icons have a touch area of at least 48 x 48 dp.
- Touch areas of neighboring controls do not overlap.

**Evidence:** Control list with touch area result; layout bounds or accessibility scanner output if a size is unclear.

### TC-197 — Buttons inside an item show their own ripple

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Buttons inside an item show their own ripple.

**Preconditions:** A clickable item contains a separate button, such as Favorite, More, or a switch. Mark `NOT_APPLICABLE` if it does not.

**Steps:**

1. Tap the button inside the item.
2. Tap the item outside the button.
3. Tap near the edge between the button and the item.

**Expected:**

- Tapping the inner button shows a ripple only on that button and performs only its action.
- Tapping the item shows the item's ripple and performs only the item's action.
- Both ripples and both actions never occur from one tap.

**Evidence:** Result for each item type and tap position.

### TC-198 — Click feedback is consistent across the app

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Click feedback is consistent across the app.

**Preconditions:** A list of common controls is available, such as Back icons, toolbar icons, main buttons, list rows, and dialog buttons.

**Steps:**

1. Compare the click feedback of the same type of control on different screens.
2. Compare dialogs, bottom sheets, and the drawer with normal screens.
3. Repeat in light and dark themes.

**Expected:**

- Controls of the same type use the same ripple shape, color, and strength.
- Scale or alpha animations, if used, have the same speed and size for the same type of control.
- A control does not show two different click effects at the same time unless designed that way.

**Evidence:** Control comparison list; screenshot only if there is a visible difference.

### TC-199 — Long press shows the correct label

**Priority:** P2 | **Type:** Runtime

**Requirement:** Long press shows the correct label.

**Preconditions:** Icon-only controls with long-press labels are available. Mark controls without a designed label as not applicable.

**Steps:**

1. Long-press each icon-only control, such as Search, Share, Delete, and More.
2. Long-press controls whose icon changes, such as Favorite, in both states.
3. Release and wait for the label to disappear.
4. Long-press several icons one after another.

**Expected:**

- Each label clearly and correctly describes its control.
- A control with two states shows the label for its current state.
- Only one label is visible at a time.
- The label disappears automatically and does not remain after leaving the screen.

**Evidence:** Control list with displayed labels; screenshot only if a label is incorrect.

### TC-200 — Long press for a label does not perform the click action

**Priority:** P1 | **Type:** Runtime

**Requirement:** Long press for a label does not perform the click action.

**Preconditions:** A control with a long-press label is available, including a control such as Delete or Share, if present.

**Steps:**

1. Long-press the control until its label appears, then release.
2. Long-press the control, drag the finger away, and release.
3. Tap the same control normally.

**Expected:**

- The label appears without performing the control's click action.
- No screen opens and no data changes after the long press.
- A normal tap performs the action once without showing the label.
- The ripple ends normally after release.

**Evidence:** Action result for long press and normal tap.

### TC-201 — Long-press label follows theme, language, and screen edges

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Long-press label follows theme, language, and screen edges.

**Preconditions:** Controls with long-press labels are available near the center and edges of the screen.

**Steps:**

1. Long-press controls near the top, bottom, left, and right edges.
2. Repeat in light and dark themes.
3. Repeat in another language, an RTL language, and the largest font size, if supported.

**Expected:**

- The complete label is visible inside the screen and is not hidden by system bars.
- The label appears close to its control and is not completely covered by the finger.
- Label text uses the selected app language and is not cut off.
- Text and background are clearly readable in both themes.

**Evidence:** Result for each position and setup; screenshot only if the label is incorrect.

### TC-202 — Click animations work with reduced system animations

**Priority:** P2 | **Type:** Runtime/accessibility

**Requirement:** Click animations work with reduced system animations.

**Preconditions:** Device settings allow animations to be removed or the animation scale to be turned off.

**Steps:**

1. Remove animations in the device settings.
2. Tap and long-press controls with ripple, scale, alpha, or thumbnail animations.
3. Restore the animation setting and repeat.

**Expected:**

- Every action works even when animations are removed.
- No control remains enlarged, transparent, or in its pressed state.
- Actions do not wait for an animation that never finishes.
- Normal animations return after the setting is restored.

**Evidence:** Animation setting and result for each control type.

### TC-204 — Privacy Policy and Terms & Conditions text show a correct ripple on onboarding

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** On the onboarding screen, tapping the Privacy Policy or Terms & Conditions text must show a proper ripple effect.

**Preconditions:** Onboarding screen is reachable and shows the Privacy Policy and Terms & Conditions text.

**Steps:**

1. Press and hold the Privacy Policy text, then release.
2. Repeat with the Terms & Conditions text.
3. Press each text, drag the finger away, and release.
4. Repeat in light and dark themes and in one RTL language.

**Expected:**

- Each text shows an immediate, visible ripple within its own boundary.
- The ripple does not cover the other link or the surrounding text, and is not cut off.
- Each tap opens the correct page once; dragging away before release opens nothing.
- No highlight remains after release or after returning to onboarding.

**Evidence:** Ripple background in source code, one screenshot of each text while pressed, and the opened-intent log.
