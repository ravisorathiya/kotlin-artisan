# Search Screen

20 test cases. How to run them: [test_cases.md](../test_cases.md).

### TC-106 — Search query and results survive screen recreation

**Priority:** P1 | **Type:** Runtime

**Requirement:** Search query and results survive screen recreation.

**Preconditions:** Search is available and the app has data that can produce matching results.

**Steps:**

1. Open the Search screen.
2. Enter a query that returns multiple results.
3. Note the query, visible results, result count, and current scroll position.
4. Recreate the Search screen by changing the app theme, rotating the device, or triggering another supported configuration change.
5. Repeat the recreation once more if the app supports both portrait and landscape orientations.
6. With the query still active, change the theme from light to dark and back to light, checking the screen after each change.

**Expected:**

- The search field retains the exact query after recreation.
- The matching results remain visible and correspond to the retained query.
- The result count and underlying data do not unexpectedly change or reset.
- Results are not duplicated, lost, or replaced with the unfiltered list.
- The screen is redrawn using the new configuration/theme without restarting the user's search.
- After each theme change in both directions, text, icons, and results stay readable and the Search controls still work.
- Scroll position is retained where the app's design requires it; otherwise, the list returns to a predictable position without changing the query or result set.

**Evidence:** Query/result state before and after recreation; capture a screenshot only if the UI state is incorrect.

### TC-107 — Back handles keyboard, query, and Search screen in the correct order

**Priority:** P1 | **Type:** Runtime

**Requirement:** Back handles keyboard, query, and Search screen in the correct order.

**Preconditions:** Search is open, the query is non-empty, and the keyboard is visible.

**Steps:**

1. Open Search and enter a query that returns results.
2. Press Back once.
3. Verify the keyboard state, query text, and results.
4. Press Back again.
5. Verify the configured clear-search behavior.
6. Press Back again only if required to leave the Search screen.

**Expected:**

- First Back dismisses the keyboard without closing Search or clearing the query.
- The query and its results remain available after the keyboard is dismissed.
- The next Back follows the app's documented behavior for clearing the query or leaving Search; it must not skip required intermediate states.
- Search must not close while the keyboard/query state that should be handled first is still active.
- Back navigation does not unexpectedly navigate to the previous screen or exit the app.
- No duplicate Back handling or navigation occurs.

**Evidence:** Record the observed Back-state sequence in test notes; screenshot only if the sequence behaves incorrectly.

### TC-108 — Search icon is clickable and controls keyboard visibility

**Priority:** P2 | **Type:** Runtime

**Requirement:** Search icon is clickable and controls keyboard visibility.

**Preconditions:** The Search UI includes a Search icon or Search action.

**Steps:**

1. Open the screen containing the Search entry point.
2. Tap the Search icon.
3. Verify that the Search field receives focus and the keyboard opens when the design requires it.
4. Hide the keyboard.
5. Tap the Search icon again, if it remains available, and verify its documented behavior.
6. Repeat using the icon's full visible touch area, not only its center.

**Expected:**

- The Search icon is enabled, visible, accessible, and responds to taps.
- Tapping it opens or focuses the Search field according to the screen design.
- The keyboard opens when the Search field is activated, unless the design intentionally delays keyboard display.
- Repeated taps do not open duplicate Search screens, duplicate keyboards, or trigger unrelated actions.
- The icon's touch target is usable and does not overlap neighboring controls.

**Evidence:** Test notes; screenshot only if the icon, focus, or keyboard behavior is incorrect.

### TC-109 — Search applies a 300 ms debounce to query changes

**Priority:** P1 | **Type:** Runtime / Code Review

**Requirement:** Search applies a 300 ms debounce to query changes.

**Preconditions:** Search filters data or requests results as the user types. The expected debounce interval is 300 ms.

**Steps:**

1. Open Search and focus the query field.
2. Type a query continuously, entering multiple characters with less than 300 ms between keystrokes.
3. Observe search/filter execution using suitable logs, test instrumentation, or a controllable fake repository.
4. Pause typing for at least 300 ms.
5. Verify that the final query is processed.
6. Quickly replace the query with a different value before the debounce interval expires.

**Expected:**

- Query processing is debounced by 300 ms after the most recent text change.
- Intermediate keystrokes within the debounce window do not each trigger a separate search operation.
- The final query is processed after the user stops typing for the debounce interval.
- A newer query cancels or supersedes the pending older query.
- Results shown correspond to the latest query; stale results must not overwrite newer results.
- Clearing the query follows the app's defined behavior and does not leave stale filtered results visible.

**Evidence:** Debounce configuration/code reference plus focused execution log or test assertion showing the number and timing of search operations.

### TC-110 — Search cursor and text direction work correctly in RTL locales

**Priority:** P1 | **Type:** Runtime

**Requirement:** Search cursor and text direction work correctly in RTL locales.

**Preconditions:** Arabic and Urdu locales are supported by the app.

**Steps:**

1. Change the app/device language to Arabic.
2. Open Search and enter an Arabic query.
3. Move the cursor to the beginning, middle, and end of the query; edit and delete characters.
4. Repeat with an Urdu query.
5. If supported, enter a mixed query containing RTL text, English text, and numbers.
6. Repeat the basic cursor checks in an LTR locale for comparison.

**Expected:**

- Search field layout and text direction follow the active locale and the app's intended bidirectional-text behavior.
- Cursor placement follows the logical text position and does not jump to an unexpected side.
- Insertion, deletion, selection, and cursor movement affect the intended characters.
- Arabic and Urdu text are not visually reversed or incorrectly reordered.
- Mixed RTL/LTR text and numbers remain readable and editable.
- Search icons and clear controls remain correctly positioned and usable without covering the text or cursor.

**Evidence:** Capture a screenshot only if direction, cursor placement, or text rendering is incorrect; record the locale and test string.

### TC-111 — Search keyboard displays the Search IME action

**Priority:** P2 | **Type:** Runtime

**Requirement:** Search keyboard displays the Search IME action.

**Preconditions:** Search field is editable and the app expects users to submit or trigger search from the keyboard.

**Steps:**

1. Open Search and focus the search field.
2. Open the soft keyboard.
3. Inspect the keyboard action key.
4. Tap the Search action key.
5. Repeat with another available keyboard if practical.

**Expected:**

- The keyboard action is configured as Search and displays the keyboard's Search action/icon where supported.
- It does not display a newline/Enter action when the field is intended for single-line search.
- Tapping Search performs the documented search/submit behavior.
- The action does not insert a newline or unexpectedly close the Search screen.
- The query remains intact and the resulting UI follows the app's expected keyboard visibility behavior.

**Evidence:** Keyboard screenshot only if the action label/icon or behavior is incorrect; otherwise record the observed IME action and result.

### TC-112 — Rapid query changes never display stale search results

**Priority:** P1 | **Type:** Runtime / Code Review

**Requirement:** Rapid query changes never display stale search results.

**Preconditions:** Search can return different result sets for different queries.

**Steps:**

1. Open Search and enter a query that returns one identifiable result set.
2. Before its result update completes, quickly replace it with a different query that returns a different result set.
3. Repeat with a third query, including one that returns no results.
4. Observe the final query and displayed results.

**Expected:**

- The search field always displays the latest user-entered query.
- Results from an older query do not appear after a newer query has been applied.
- Earlier in-flight work is cancelled, ignored, or otherwise prevented from overwriting the latest result state.
- Loading and empty states correspond to the latest query only.
- No duplicate result rows, flicker to stale data, or crash occurs.

**Evidence:** Focused test assertion or filtered search logs; screenshot only if stale or incorrect results are displayed.

### TC-113 — Clearing Search restores the complete unfiltered content

**Priority:** P2 | **Type:** Runtime

**Requirement:** Clearing Search restores the complete unfiltered content.

**Preconditions:** The screen contains multiple items and Search supports clearing the query.

**Steps:**

1. Open Search and enter a query that filters the content.
2. Verify that the displayed items match the query.
3. Clear the complete query using the clear control or the documented Back behavior.
4. Wait for the search update to complete.
5. Compare the restored content with the initial unfiltered content.

**Expected:**

- Clearing the query removes the active filter.
- The complete unfiltered content is restored according to the screen's normal sorting and filtering rules.
- No stale filtered items or empty state remains.
- The query field, cursor, keyboard, and Search UI follow the documented clear behavior.
- Clearing the query does not delete, modify, or duplicate underlying data.

**Evidence:** Test notes comparing the initial and restored item count/state; screenshot only if the restored UI is incorrect.

### TC-114 — Search handles special characters and emoji safely

**Priority:** P1 | **Type:** Runtime

**Requirement:** Search handles special characters and emoji safely.

**Preconditions:** Search is available and the app has multiple items; if possible, one item name contains a special character.

**Steps:**

1. Open Search and enter each of these separately: `%`, `_`, `'`, `"`, `*`, `\`, `(`, `[`.
2. Enter an emoji, then a query combining normal text with an emoji.
3. If an item name contains a special character, search for that character.
4. Clear the query and enter a normal query.

**Expected:**

- No crash, ANR, or database/regex error occurs.
- Special characters are treated as literal text; `%`, `_`, and `*` do not act as wildcards that match every item.
- Items that contain the entered character are found; otherwise the no-results state appears.
- Emoji are displayed, edited, and deleted as whole characters.
- Normal search continues to work afterward.

**Evidence:** Tested strings with result counts and filtered Logcat; screenshot only if results or rendering are incorrect.

### TC-115 — Search ignores letter case and surrounding spaces

**Priority:** P1 | **Type:** Runtime

**Requirement:** Search ignores letter case and surrounding spaces.

**Preconditions:** At least one item has a known name containing letters.

**Steps:**

1. Search for the known item in lowercase, uppercase, and mixed case.
2. Repeat with leading spaces, trailing spaces, and both.
3. Enter a query containing only spaces.
4. If item names contain multiple words, search using the words with a single space between them.

**Expected:**

- Lowercase, uppercase, and mixed-case queries return the same results.
- Leading and trailing spaces do not change the results.
- A spaces-only query is treated as empty and does not show the no-results state.
- Spaces between words remain meaningful, and the text typed by the user is not unexpectedly rewritten.

**Evidence:** Query variants with their result counts; screenshot only if results differ.

### TC-116 — Tapping a search result opens the correct item

**Priority:** P0 | **Type:** Runtime

**Requirement:** Tapping a search result opens the correct item.

**Preconditions:** A query is available whose results appear at different positions than in the unfiltered list.

**Steps:**

1. Enter the query and note the first, middle, and last results.
2. Tap each noted result and verify the opened item, returning to Search each time.
3. Change the query and immediately tap a result after the list updates.
4. Rapidly double-tap a result.

**Expected:**

- The opened item always matches the tapped result, not the item at the same position in the unfiltered list.
- Item actions such as favorite, share, or delete, if available, also affect the tapped item only.
- A rapid double tap opens the destination once.
- No crash or index-out-of-bounds error occurs.

**Evidence:** Tapped item versus opened item in test notes; Logcat if a mismatch or crash occurs.

### TC-117 — Returning from a search result preserves the search state

**Priority:** P1 | **Type:** Runtime

**Requirement:** Returning from a search result preserves the search state.

**Preconditions:** A query returns enough results to scroll.

**Steps:**

1. Enter the query, scroll down, and note the query, results, and scroll position.
2. Open a result.
3. Return using system Back.
4. Repeat using the in-app Back icon, if available.

**Expected:**

- The query and its filtered results remain displayed after returning.
- Scroll position is retained unless the app's documented design specifies otherwise.
- The keyboard does not unexpectedly reopen and cover the results.
- Search is usable without re-entering the query.

**Evidence:** Before/after query, result count, and position; screenshot only if the state is incorrect.

### TC-118 — Search results update when underlying data changes

**Priority:** P1 | **Type:** Runtime

**Requirement:** Search results update when underlying data changes.

**Preconditions:** Items can be added, deleted, renamed, or marked as favorite in the app.

**Steps:**

1. Enter a query that returns multiple results.
2. Delete a matching item, if supported.
3. Rename a matching item so that it no longer matches, if supported.
4. Change an item's favorite or similar state, if supported.
5. Clear the query and inspect the complete list.

**Expected:**

- Results reflect each change without reopening Search.
- Deleted or no-longer-matching items are removed from the results.
- The active query stays applied; the list does not reset to unfiltered content.
- If the last matching item is removed, the no-results state appears.
- The same changes are shown in the complete list after clearing the query.

**Evidence:** Item state before and after each change; screenshot only if stale data is displayed.

### TC-119 — Search works in the selected app language

**Priority:** P1 | **Type:** Runtime

**Requirement:** Search works in the selected app language.

**Preconditions:** The app supports multiple languages and has localized item names.

**Steps:**

1. Select a non-English language and search for an item by its localized name.
2. Repeat with a non-Latin language, such as Hindi or Arabic, if supported.
3. Search using accented characters, if the language uses them.
4. Change the app language and search for the same item by its new localized name.

**Expected:**

- Items are found by the name displayed in the selected language.
- Results, the search hint, and the no-results message use the selected language.
- No results or labels from the previous language remain after the change.
- User-created names remain searchable exactly as entered.

**Evidence:** Locale, query, and result for each language; screenshot only if text or results are incorrect.

### TC-120 — Search results are not hidden by the keyboard, navigation bar, or ad

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Search results are not hidden by the keyboard, navigation bar, or ad.

**Preconditions:** A query returns more results than fit on the screen.

**Steps:**

1. Enter the query and keep the keyboard open.
2. Scroll to the last result.
3. Hide the keyboard and scroll to the last result again.
4. Repeat with an ad displayed, if the screen contains one, and with gesture and three-button navigation where available.

**Expected:**

- The last result can be scrolled fully into view and tapped in every state.
- The keyboard, navigation bar, and ad do not cover results or the no-results message.
- No unexplained blank gap remains after the keyboard closes.
- Scrolling the results does not cause accidental ad or item clicks.

**Evidence:** Test notes for each configuration; screenshot only if content is hidden.

### TC-121 — Search handles very long and pasted text safely

**Priority:** P2 | **Type:** Runtime

**Requirement:** Search handles very long and pasted text safely.

**Preconditions:** Text can be copied to the device clipboard.

**Steps:**

1. Type a query longer than the visible field width.
2. Paste text of at least 1,000 characters.
3. Paste text containing multiple lines and tabs.
4. Move the cursor through the text, then clear the query.

**Expected:**

- No crash, ANR, or noticeable freeze occurs.
- The field remains single-line and its height does not change.
- Any maximum length is applied consistently without corrupting text.
- Pasted line breaks do not break the layout or submit Search unexpectedly.
- The query can be cleared normally and the complete content returns.

**Evidence:** Input lengths and filtered Logcat; screenshot only if the layout is incorrect.

### TC-122 — Search remains smooth with a large data set

**Priority:** P2 | **Type:** Runtime / Code Review

**Requirement:** Search remains smooth with a large data set.

**Preconditions:** The app can be loaded with a large, realistic data set. Record the item count and device used.

**Steps:**

1. Open Search with the large data set loaded.
2. Type, edit, and delete a query at normal and fast typing speed.
3. Scroll quickly through a large result set.
4. Inspect where filtering or querying is executed.

**Expected:**

- Typed characters appear without noticeable delay.
- No ANR occurs and scrolling has no noticeable stutter.
- Filtering or database work does not block the main thread.
- Results remain correct and complete.

**Evidence:** Item count, device, code reference for the filtering thread, and frame/Logcat data if slowness is observed.

### TC-123 — Search is usable with a screen reader

**Priority:** P2 | **Type:** Runtime/accessibility

**Requirement:** Search is usable with a screen reader.

**Preconditions:** TalkBack or an equivalent screen reader is available.

**Steps:**

1. Enable the screen reader and open Search.
2. Move focus through the Back icon, search field, Search icon, Close icon, and results.
3. Enter a query and listen for the result update.
4. Enter a query with no results.
5. Activate the Close icon and open a result using the screen reader.

**Expected:**

- Every control has a meaningful, localized label; icons are not announced as "unlabeled".
- Focus order is logical and focus is not lost when results update.
- The result count or no-results state is announced or easily discoverable.
- Clear and open actions work using screen reader gestures.

**Evidence:** Announced labels and focus order in test notes; accessibility scanner output if available.

### TC-124 — Close icon clears the search text

**Priority:** P1 | **Type:** Runtime

**Requirement:** Close icon clears the search text.

**Preconditions:** Search is open and supports text input.

**Steps:**

1. Open Search with an empty query and check the Close icon state.
2. Type one character and check the Close icon again.
3. Enter a complete query and tap the Close icon once.
4. Verify the search field, results, cursor, and keyboard.
5. Type a new query immediately after clearing.
6. Enter text again, delete it using the keyboard, and check the Close icon.
7. Repeat in an RTL locale, if supported.
8. Repeat steps 1-6 on every screen in the app that has Search.

**Expected:**

- The Close icon is visible whenever the field contains text; with an empty field it is hidden or closes Search, as documented.
- One tap removes the entire query, not only the last character.
- Search stays open, the field keeps focus, and the hint text returns, unless the documented design differs.
- The active filter is removed and the complete content returns.
- A pending search for the cleared text does not restore old results.
- The icon has an adequate touch target (at least 48 x 48 dp) and a localized content description.
- The icon is at the end side of the field in both LTR and RTL and does not overlap the text.
- Every searchable screen provides the Close icon, and it behaves the same way on each one.

**Evidence:** Field and result state before and after clearing; screenshot only if the icon or cleared state is incorrect.

### TC-125 — Search screen buttons show a correct ripple effect

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Search screen buttons show a correct ripple effect.

**Preconditions:** Search is open. Include the Close icon, Search icon, Back icon, and any other clickable control available on the screen.

**Steps:**

1. List the clickable controls available on the Search screen.
2. Tap each control and observe its touch feedback.
3. Press and hold each control, then drag the finger away and release.
4. Repeat in light and dark themes.
5. Repeat in an RTL locale, if supported.

**Expected:**

- Every available clickable control shows an immediate ripple when touched.
- The ripple is centered on the icon, stays inside its intended circular or rounded boundary, and is not clipped or square by mistake.
- The ripple is visible in both light and dark themes.
- Each tap performs its action once; dragging away before release does not perform the action.
- The ripple does not remain stuck after release or navigation.
- Disabled controls and non-clickable areas do not show a ripple.
- A control that is not part of the app's design, such as a missing Back icon, is recorded as not applicable rather than failed.

**Evidence:** Control list with the result for each; source reference for the ripple configuration; one screenshot only if a visual check is needed.
