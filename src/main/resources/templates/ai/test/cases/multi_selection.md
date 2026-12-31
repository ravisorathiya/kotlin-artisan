# Item Multi Selection

18 test cases. How to run them: [test_cases.md](../test_cases.md).

### TC-171 — Tapping an item toggles its selection

**Priority:** P1 | **Type:** Runtime

**Requirement:** Tapping an item toggles its selection.

**Preconditions:** A list with at least five items supports multi selection.

**Steps:**

1. Long-press an item to start selection mode.
2. Tap a second and a third item.
3. Tap the second item again.
4. Tap different parts of an item, including its check mark, image, and text.

**Expected:**

- Each tap selects an unselected item or unselects a selected item.
- Only the tapped item changes.
- The check mark or highlight and the selected count update immediately and match.
- Tapping an item does not open it while selection mode is on.

**Evidence:** Item states and count after each tap; screenshot only if they do not match.

### TC-172 — Long press toggles the item when selection mode is on

**Priority:** P1 | **Type:** Runtime

**Requirement:** Long press toggles the item when selection mode is on.

**Preconditions:** A list supports starting selection mode with a long press.

**Steps:**

1. Long-press an item while selection mode is off.
2. Long-press a different, unselected item.
3. Long-press an item that is already selected.
4. Hold an item for several seconds, then release.

**Expected:**

- The first long press starts selection mode and selects that item once.
- Later long presses only toggle the pressed item.
- Releasing after a long press does not toggle the item a second time.
- No item menu, preview, or other long-press action opens while selection mode is on.
- Previously selected items stay selected.

**Evidence:** Item states and count after each long press.

### TC-173 — Back clears the selection before leaving the screen

**Priority:** P1 | **Type:** Runtime

**Requirement:** Back clears the selection before leaving the screen.

**Preconditions:** Selection mode is on with one or more items selected.

**Steps:**

1. Press system Back once, then press it again.
2. Repeat using the Back gesture, including a swipe that is cancelled before release.
3. Repeat using the toolbar Back or Close icon.
4. Repeat with one item, several items, and all items selected.

**Expected:**

- The first Back or toolbar click clears the whole selection and stays on the same screen.
- The normal toolbar and title return, and no item remains highlighted.
- The list keeps its scroll position and any active search.
- The next Back follows normal navigation.
- A cancelled gesture does not change the selection.

**Evidence:** Observed Back sequence and selected count for each method.

### TC-174 — Item selection survives screen recreation

**Priority:** P1 | **Type:** Runtime

**Requirement:** Item selection survives screen recreation.

**Preconditions:** Several known items are selected, including one that is not currently visible.

**Steps:**

1. Change the theme from light to dark and back to light.
2. Rotate the device, if the app supports it.
3. Send the app to the background and return from Recents.
4. Open and close an ad, if the screen has one.
5. Repeat with a controlled process-death test, and with all items selected.
6. Unselect one item after each recreation.

**Expected:**

- The same items remain selected exactly once.
- The count, title, Select All icon, and action buttons match the restored selection.
- Selection mode stays on, and tapping continues to toggle items.
- No old highlight, duplicate toolbar, or crash appears.

**Evidence:** Selected item names and count before and after each step; screenshot only if they differ.

### TC-175 — Select All selects and unselects all visible results

**Priority:** P1 | **Type:** Runtime

**Requirement:** Select All selects and unselects all visible results.

**Preconditions:** A list longer than one screen supports Select All.

**Steps:**

1. Start selection mode and tap Select All.
2. Scroll through the complete list and check the items.
3. Tap Select All again.
4. Select a few items manually, then tap Select All.
5. Rapidly tap Select All several times.

**Expected:**

- The first tap selects every item in the current list or active results, including those not yet scrolled into view.
- The icon changes to its selected state, and the title shows the correct total.
- Tapping again unselects every item, updates the icon and title, and closes selection mode automatically.
- With some items already selected, Select All selects the remaining items.
- Headers, ads, and other non-item rows are not selected or counted.

**Evidence:** Total items versus selected count, plus icon and title state after each tap.

### TC-176 — Select All icon follows manual item selection

**Priority:** P1 | **Type:** Runtime

**Requirement:** Select All icon follows manual item selection.

**Preconditions:** A list with at least three items supports Select All.

**Steps:**

1. Tap Select All, then unselect one item.
2. Select that item again.
3. Close selection mode, then select every item one by one.
4. Repeat with a list containing only one item.

**Expected:**

- Unselecting one item immediately changes the icon to its unselected state, and the title shows one less item.
- Selecting the last remaining item changes the icon to its selected state.
- The other items keep their selection.
- In a one-item list, selecting the item also turns the Select All icon on.

**Evidence:** Icon state, title, and count after each change; screenshot only if they do not match.

### TC-177 — Actions affect only the selected items

**Priority:** P0 | **Type:** Runtime

**Requirement:** Actions affect only the selected items.

**Preconditions:** A list of disposable, uniquely named test items is available with actions such as delete, share, move, or favorite.

**Steps:**

1. Select items that are not next to each other and run each available action.
2. Repeat after sorting, searching, and scrolling.
3. Select items, unselect one, and run an action.
4. Rapidly double-tap the action button and its confirmation.

**Expected:**

- The action applies to every selected item and to no other item.
- The unselected item is not affected.
- Any confirmation message shows the correct item count.
- The action runs once, even after rapid taps.
- If the action fails for some items, the user is told and the list shows the real result.

**Evidence:** Item names before and after each action compared with the selection; Logcat if a mismatch occurs.

### TC-178 — Selection remains correct while scrolling

**Priority:** P1 | **Type:** Runtime

**Requirement:** Selection remains correct while scrolling.

**Preconditions:** The list is at least three screens long.

**Steps:**

1. Select the first item and two other items on different parts of the list.
2. Scroll quickly to the bottom and back several times.
3. Toggle an item in the middle of the list and scroll again.
4. Switch between list and grid view, if available.

**Expected:**

- Only the chosen items show a check mark or highlight.
- No other item appears selected after scrolling.
- The count does not change because of scrolling.
- Scrolling does not accidentally select or unselect an item.

**Evidence:** Selected item names and count before and after scrolling; screenshot only if an incorrect item is marked.

### TC-179 — Unselecting the last item closes selection mode automatically

**Priority:** P1 | **Type:** Runtime

**Requirement:** Unselecting the last item closes selection mode automatically.

**Preconditions:** Selection mode is available.

**Steps:**

1. Select one item, then tap it again.
2. Select several items and unselect them one by one.
3. Tap an item after selection mode closes.
4. Long-press an item to start selection mode again.

**Expected:**

- Selection mode closes automatically when no item is selected.
- The normal toolbar and title return, and "0 selected" does not remain on screen.
- Selection actions such as Delete and Share are no longer available.
- Tapping an item opens it normally.
- Selection mode can be started again with only the newly pressed item selected.

**Evidence:** Toolbar state and count when the last item is unselected.

### TC-180 — Selection resets correctly after an action

**Priority:** P1 | **Type:** Runtime

**Requirement:** Selection resets correctly after an action.

**Preconditions:** Several disposable test items are selected and actions with confirmation are available.

**Steps:**

1. Start Delete, then cancel the confirmation.
2. Start Delete again and confirm.
3. Repeat with other actions, such as Share or Move.
4. Delete all items using Select All.
5. Start a new selection after each completed action.

**Expected:**

- Cancelling the confirmation changes no data and keeps the selection.
- After a completed action, selection mode closes or stays open as documented for that action.
- After deletion, the list and item count update, and no deleted item remains selected.
- Deleting every item shows the empty state and hides the selection controls.
- A new selection does not contain items from the previous one.

**Evidence:** Selection and list state after each action; screenshot only if they are incorrect.

### TC-181 — Select All with search or filter selects only visible results

**Priority:** P1 | **Type:** Runtime

**Requirement:** Select All with search or filter selects only visible results.

**Preconditions:** The list supports search or filtering together with multi selection. Mark `NOT_APPLICABLE` if it does not.

**Steps:**

1. Enter a search that returns some of the items.
2. Tap Select All and note the count.
3. Run an action on disposable test items, or clear the search and inspect the list.
4. Select an item, then change the search so that the item is no longer displayed.
5. Change the sort order while items are selected, if possible.

**Expected:**

- Select All selects only the items in the current search or filter results, including results not yet scrolled into view.
- The count matches the number of results, not the complete list.
- Items hidden by the search are never selected by Select All or changed by its action.
- When the search changes, items no longer displayed are kept or removed from the selection as documented, and the count makes this clear.
- Sorting keeps the same items selected, not the same positions.

**Evidence:** Search text, result count, selected count, and affected item names.

### TC-182 — Selection updates when the list changes

**Priority:** P1 | **Type:** Runtime

**Requirement:** Selection updates when the list changes.

**Preconditions:** The list can change during selection, for example through a background scan, sync, or another app.

**Steps:**

1. Select several items.
2. Remove one selected item from outside the screen.
3. Add a new item from outside the screen.
4. Select all items, then add another item.
5. Remove every selected item from outside the screen.

**Expected:**

- A removed item is also removed from the selection and count.
- Other items remain selected correctly even if their positions change.
- A new item is not selected automatically, and the Select All icon changes to unselected.
- Selection mode closes automatically when no selected item remains.
- No crash or action on a missing item occurs.

**Evidence:** Selection and count before and after each change, with filtered Logcat.

### TC-183 — Selection actions match the number of selected items

**Priority:** P2 | **Type:** Runtime

**Requirement:** Selection actions match the number of selected items.

**Preconditions:** The list has single-item actions, such as Rename or Details, and multi-item actions, such as Delete or Share.

**Steps:**

1. Select one item and check the available actions.
2. Select a second item and check them again.
3. Unselect one item.
4. Select items of different types, if available.

**Expected:**

- Single-item actions are available only when exactly one item is selected.
- Multi-item actions work for one or more selected items.
- Actions not supported by every selected item are hidden, disabled, or explained.
- Available actions update immediately when the selection changes.

**Evidence:** Available actions for each selection; screenshot only if they are incorrect.

### TC-184 — Other screen controls behave correctly during selection

**Priority:** P2 | **Type:** Runtime

**Requirement:** Other screen controls behave correctly during selection.

**Preconditions:** Selection mode is on. Include the controls available on the screen, such as item menus, favorite icons, add button, tabs, drawer, and pull-to-refresh.

**Steps:**

1. Tap each available control while items are selected.
2. Swipe between tabs and pull to refresh, if supported.
3. Open and close the drawer, if it is available.
4. Open another screen and return, if possible.

**Expected:**

- Each control is hidden, disabled, or works as documented during selection.
- Item menus and favorite icons do not act on an item by mistake.
- Changing tabs clears or keeps the selection as documented and never mixes items from different tabs.
- Selection controls do not cover other controls, ads, or the last item.

**Evidence:** Control list with the observed behavior for each.

### TC-185 — Fast taps and large selections work smoothly

**Priority:** P2 | **Type:** Runtime

**Requirement:** Fast taps and large selections work smoothly.

**Preconditions:** A list of at least 1,000 items can be prepared. Record the item count and device used.

**Steps:**

1. Rapidly tap the same item, then tap several different items quickly.
2. Tap two items at the same time using two fingers.
3. Tap Select All, scroll quickly, and unselect all.
4. Run a safe action on the large selection.

**Expected:**

- The final item states always match the count.
- Selecting, unselecting, and scrolling have no noticeable delay.
- No crash, ANR, or screen freeze occurs.
- Long actions show progress and do not block the screen.

**Evidence:** Item count, device, final selected count, and filtered Logcat.

### TC-186 — Selection display follows theme, language, and font size

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Selection display follows theme, language, and font size.

**Preconditions:** Selection mode is available.

**Steps:**

1. Select items in light and dark themes.
2. Repeat with one, two, and many items selected.
3. Repeat in a language with long text and in an RTL language, if supported.
4. Repeat with the largest supported font size.

**Expected:**

- Selected and unselected items are easy to distinguish without relying only on color.
- The count uses correct translated wording, such as "1 item" and "2 items".
- The title does not overlap the Select All or action icons.
- Check marks and toolbar icons are positioned correctly in RTL.
- Selecting an item does not change its size or move other items unexpectedly.

**Evidence:** Notes for each setup; screenshot only if the display is incorrect.

### TC-187 — Multi selection is usable with a screen reader

**Priority:** P2 | **Type:** Runtime/accessibility

**Requirement:** Multi selection is usable with a screen reader.

**Preconditions:** TalkBack or an equivalent screen reader is available.

**Steps:**

1. Enable the screen reader and start selection mode.
2. Select and unselect several items.
3. Move focus through the Close icon, title, Select All, and action buttons.
4. Use Select All, then close selection mode.

**Expected:**

- Each item is announced with its name and its selected or unselected state.
- The start and end of selection mode and count changes are announced or easily discoverable.
- Select All announces its current state, and every icon has a localized label.
- Touch targets are at least 48 x 48 dp.
- Focus does not jump to the top of the list after each selection.

**Evidence:** Announced labels and states; accessibility scanner output if available.

### TC-188 — Multi selection controls show a correct ripple effect

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Multi selection controls show a correct ripple effect.

**Preconditions:** Selection mode is on. Include items, Select All, Close or Back icon, and action buttons that are available.

**Steps:**

1. Tap each available control and observe its touch feedback.
2. Press and hold each control, then drag the finger away and release.
3. Repeat on selected and unselected items in light and dark themes.

**Expected:**

- Every enabled control shows an immediate, visible ripple within its intended boundary.
- The ripple is visible on both selected and unselected items.
- Each tap performs its action once; dragging away before release does not perform it.
- Disabled actions and the title show no ripple unless they are clickable by design.
- Controls that are not part of the app's design are recorded as not applicable rather than failed.

**Evidence:** Control list with the result for each; one screenshot only if a visual check is needed.
