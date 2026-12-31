# Feedback

20 test cases. How to run them: [test_cases.md](../test_cases.md).

### TC-097 — Feedback entry point opens the correct screen

**Priority:** P1 | **Type:** Runtime

**Requirement:** Feedback entry point opens the correct screen.

**Preconditions:** Feedback feature is implemented.

**Steps:**

1. Open each Feedback entry point in the app.
2. Tap the action.
3. Repeat after returning from the feedback screen.

**Expected:**

- Correct feedback UI or configured external destination opens.
- No duplicate screen or unexpected navigation occurs.
- Entry point is accessible and responsive.

**Evidence:** Activity logs for each entry point.

### TC-098 — Feedback required-field validation is correct

**Priority:** P1 | **Type:** Runtime

**Requirement:** Feedback required-field validation is correct.

**Preconditions:** Feedback form has required fields.

**Steps:**

1. Submit with all fields empty.
2. Submit with each required field missing individually.
3. Enter valid required values and submit.

**Expected:**

- Missing required values are identified with clear, localized messages.
- Invalid submission is not sent.
- Valid input can proceed.
- Validation does not erase unrelated user input.

**Evidence:** Validation screenshots and submission/network logs.

### TC-099 — Feedback handles whitespace-only input

**Priority:** P1 | **Type:** Runtime

**Requirement:** Feedback handles whitespace-only input.

**Preconditions:** Feedback form accepts text.

**Steps:**

1. Enter spaces, tabs, or line breaks only.
2. Submit.
3. Repeat with valid text surrounded by whitespace.

**Expected:**

- Whitespace-only content is treated according to required-field rules and is not accepted as meaningful feedback.
- Valid content is normalized or preserved according to product rules.
- No empty or malformed request is sent.

**Evidence:** Input values and request logs.

### TC-100 — Feedback enforces text length safely

**Priority:** P1 | **Type:** Runtime

**Requirement:** Feedback enforces text length safely.

**Preconditions:** Feedback field has a defined maximum length.

**Steps:**

1. Enter text below the maximum.
2. Enter text at the maximum.
3. Paste text beyond the maximum.
4. Test Unicode and emoji content.

**Expected:**

- Input follows the documented length limit.
- No crash, UI freeze, or uncontrolled memory growth occurs.
- User receives clear length feedback if the design requires it.
- Unicode is not corrupted.

**Evidence:** Boundary input results and screenshots.

### TC-101 — Feedback prevents duplicate submission

**Priority:** P0 | **Type:** Runtime

**Requirement:** Feedback prevents duplicate submission.

**Preconditions:** Feedback can be submitted to a backend or external handler.

**Steps:**

1. Enter valid feedback.
2. Tap Submit repeatedly while the request is pending.
3. Repeat with slow network.

**Expected:**

- Only one submission is accepted for one user action.
- Submit control shows the intended loading/disabled state.
- Duplicate requests are prevented or safely deduplicated.
- UI returns to a usable state after completion.

**Evidence:** Request logs and response IDs.

### TC-102 — Feedback handles offline and network failure

**Priority:** P1 | **Type:** Runtime

**Requirement:** Feedback handles offline and network failure.

**Preconditions:** Feedback requires network access.

**Steps:**

1. Submit while offline.
2. Submit with a connection that is interrupted during the request.
3. Restore connectivity and retry.

**Expected:**

- A clear error or retry state is shown.
- App does not crash or remain indefinitely loading.
- Feedback text is retained when retry is supported.
- Retry does not create unintended duplicate submissions.

**Evidence:** Connectivity state, request logs, screenshots.

### TC-103 — Feedback handles server rejection and unexpected responses

**Priority:** P1 | **Type:** Runtime/integration

**Requirement:** Feedback handles server rejection and unexpected responses.

**Preconditions:** Test backend or controlled response is available.

**Steps:**

1. Simulate a validation rejection.
2. Simulate server error and malformed/unexpected response.
3. Repeat with a successful response.

**Expected:**

- Each response is handled without crash.
- Success is shown only after a confirmed successful result.
- Failure is communicated accurately.
- Raw server details, stack traces, or sensitive information are not exposed to the user.

**Evidence:** Response fixtures/logs and UI screenshots.

### TC-104 — Feedback input remains usable with keyboard and accessibility services

**Priority:** P2 | **Type:** Runtime/accessibility

**Requirement:** Feedback input remains usable with keyboard and accessibility services.

**Preconditions:** Feedback contains editable controls.

**Steps:**

1. Navigate fields using touch and accessibility focus.
2. Show the keyboard and use IME navigation actions.
3. Test large font/display size and screen reader labels.

**Expected:**

- Fields have meaningful labels and focus order.
- Keyboard does not cover required controls.
- Validation errors are discoverable.
- Controls have adequate touch targets and accessible names.

**Evidence:** Accessibility inspection and screenshots.

### TC-105 — Feedback does not leak sensitive input into logs

**Priority:** P1 | **Type:** Static/runtime security

**Requirement:** Feedback does not leak sensitive input into logs.

**Preconditions:** Feedback input can contain user-provided text.

**Steps:**

1. Enter unique test text that should not be logged.
2. Submit or trigger a validation/network failure.
3. Inspect app Logcat and relevant diagnostic output.

**Expected:**

- Full user feedback content and other sensitive user-entered values are not unnecessarily written to logs.
- Diagnostics contain only the minimum information needed for troubleshooting.
- No credentials, tokens, or private data are exposed.

**Evidence:** Sanitized Logcat capture and code references.

### TC-126 — Feedback requires at least one option and six characters

**Priority:** P1 | **Type:** Runtime

**Requirement:** Feedback requires at least one option and six characters.

**Preconditions:** Feedback screen contains selectable options and a feedback text box.

**Steps:**

1. Submit with no option selected and an empty feedback box.
2. Select one option, leave the feedback box empty, and submit.
3. Enter six or more characters with no option selected, and submit.
4. Select one option, enter exactly 5 characters, and submit.
5. Add one more character to make exactly 6, and submit.
6. Repeat with 6 characters made up partly of leading or trailing spaces.
7. Make the form valid, then deselect the option or delete text to fewer than 6 characters.

**Expected:**

- Submission is accepted only when at least one option is selected and the feedback has at least 6 characters.
- 5 characters are rejected and 6 characters are accepted.
- Leading and trailing spaces do not count toward the 6-character minimum; for example, "abc" followed by three spaces is rejected.
- A clear, localized message identifies what is missing: the option, the text, or both; if the design disables Submit instead, its state updates immediately as the form changes.
- The message disappears after the problem is corrected.
- A rejected submission sends nothing and keeps the selected option and entered text.

**Evidence:** Result for each option/text-length combination; screenshot only if validation or its message is incorrect.

### TC-127 — Feedback option and text survive screen recreation

**Priority:** P1 | **Type:** Runtime

**Requirement:** Feedback option and text survive screen recreation.

**Preconditions:** Feedback screen is open and supports options and text input.

**Steps:**

1. Select one or more options and enter feedback text containing multiple lines.
2. Place the cursor in the middle of the text.
3. Change the theme from light to dark and back to light.
4. Rotate the device, if the app supports it.
5. Send the app to the background and return.
6. Repeat with a controlled process-death test, then submit the feedback.

**Expected:**

- The same options remain selected, and no other option becomes selected.
- The complete text, including line breaks, is retained without duplication.
- The cursor stays at a sensible position and the text remains editable.
- The Submit state and validation match the restored content.
- No crash, duplicate screen, or automatic submission occurs.

**Evidence:** Selected options and text before and after each recreation; screenshot only if the state is incorrect.

### TC-128 — Long multi-line feedback scrolls inside the feedback box

**Priority:** P1 | **Type:** Runtime

**Requirement:** Long multi-line feedback scrolls inside the feedback box.

**Preconditions:** Feedback box accepts multiple lines and has a fixed or maximum height.

**Steps:**

1. Enter 10 lines of text in the feedback box.
2. Swipe up and down inside the box.
3. Repeat with 20 and 30 lines.
4. Scroll inside the box to the first and last lines, and continue swiping after reaching each end.
5. Swipe outside the box, if the screen itself is scrollable.
6. Place the cursor on the first, middle, and last lines and type.
7. Repeat with the keyboard open and closed.

**Expected:**

- Swiping inside the box scrolls only its text; the screen behind it does not move while the box can still scroll.
- The box keeps its designed height and does not push the options or Submit button off the screen.
- The first and last lines are fully reachable and not cut off.
- The line being typed stays visible above the keyboard.
- Swiping outside the box scrolls the screen normally, if it is scrollable.
- Scrolling does not unexpectedly select text, move the cursor, or tap another control.

**Evidence:** Results for 10, 20, and 30 lines; one screenshot only if a visual check is needed.

### TC-129 — Feedback options select and deselect correctly

**Priority:** P1 | **Type:** Runtime

**Requirement:** Feedback options select and deselect correctly.

**Preconditions:** Feedback screen contains selectable options.

**Steps:**

1. Open Feedback and check the initial selection.
2. Tap each option once.
3. Tap a selected option again.
4. Select several options one after another.
5. Tap options rapidly, then open the keyboard and select another option.

**Expected:**

- The initial selection matches the documented design.
- Single-select or multi-select behavior follows the documented design.
- Only the tapped option changes, and its selected state is clearly visible in light and dark themes.
- The full visible area of each option is tappable.
- Selecting an option does not clear or change the feedback text.

**Evidence:** Selection result for each option; screenshot only if the state is incorrect.

### TC-130 — Successful feedback submission is confirmed and resets the form

**Priority:** P1 | **Type:** Runtime

**Requirement:** Successful feedback submission is confirmed and resets the form.

**Preconditions:** Valid feedback can be submitted successfully.

**Steps:**

1. Select an option, enter valid feedback, and submit.
2. Observe the confirmation and the next screen.
3. Press Back.
4. Open Feedback again.

**Expected:**

- A localized success message is shown once, only after the submission succeeds.
- The app follows the documented navigation after success.
- Back does not return to the already submitted form.
- Reopening Feedback shows a clean form without the previous options or text.

**Evidence:** Submission result and reopened form state; screenshot only if incorrect.

### TC-131 — Submitted feedback matches what the user entered

**Priority:** P1 | **Type:** Runtime/integration

**Requirement:** Submitted feedback matches what the user entered.

**Preconditions:** The received feedback can be inspected in a test backend or in the opened email draft.

**Steps:**

1. Select one or more options.
2. Enter feedback containing multiple lines, emoji, symbols such as `&`, `%`, `#`, `<`, `>`, quotes, and non-English text.
3. Submit and inspect the received feedback.

**Expected:**

- The received options match the selected options exactly.
- The complete text is received with its line breaks, emoji, and symbols intact and nothing cut off.
- App details included by design, such as app version, Android version, and device model, are correct.
- Only documented information is included.

**Evidence:** Entered versus received content with personal data removed.

### TC-132 — Back from Feedback handles the keyboard and unsent text correctly

**Priority:** P2 | **Type:** Runtime

**Requirement:** Back from Feedback handles the keyboard and unsent text correctly.

**Preconditions:** Feedback screen is open.

**Steps:**

1. Enter text with the keyboard visible and press system Back once.
2. Press system Back again.
3. Reopen Feedback, enter text, and tap the in-app Back icon, if available.
4. If a discard dialog appears, test both of its actions.
5. Repeat with an empty form.

**Expected:**

- First Back hides the keyboard and keeps the options and text.
- Next Back leaves the screen or shows a discard dialog, as documented.
- Cancelling the discard dialog keeps all input; confirming it leaves the screen once.
- An empty form closes without an unnecessary discard dialog.
- Leaving the screen never submits the feedback.

**Evidence:** Observed Back sequence; screenshot only if incorrect.

### TC-133 — Feedback by email handles email app availability

**Priority:** P1 | **Type:** Runtime

**Requirement:** Feedback by email handles email app availability.

**Preconditions:** Feedback is sent through an external email app. Mark `NOT_APPLICABLE` if it is not.

**Steps:**

1. Submit valid feedback with one email app available.
2. Return to the app without sending the email.
3. Repeat with multiple email apps available.
4. Repeat with no email app available or with all of them disabled.

**Expected:**

- Only suitable email apps are offered.
- Recipient, subject, and body are filled in correctly.
- Returning without sending does not crash the app or show a false "sent" message.
- With no email app, a clear localized message is shown, no crash occurs, and the entered text is retained.

**Evidence:** Email draft fields and result for each setup; Logcat if a crash occurs.

### TC-134 — Feedback attachments can be added and removed safely

**Priority:** P2 | **Type:** Runtime

**Requirement:** Feedback attachments can be added and removed safely.

**Preconditions:** Feedback supports image or file attachments. Mark `NOT_APPLICABLE` if it does not.

**Steps:**

1. Add one attachment, then add up to the maximum allowed number.
2. Try to exceed the maximum number and size.
3. Try an unsupported or damaged file, if it can be selected.
4. Cancel the file picker without choosing anything.
5. Remove an attachment, recreate the screen, and submit.

**Expected:**

- The correct preview or file name is shown for each attachment.
- Limits are enforced with a clear localized message.
- Unsupported or damaged files and picker cancellation do not cause a crash or lose the form content.
- Removing one attachment removes only that one.
- Remaining attachments survive screen recreation and exactly those are submitted.
- Only necessary permissions are requested.

**Evidence:** Attachment count before and after each action; Logcat if a failure occurs.

### TC-135 — Feedback screen follows theme, language, and font size

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Feedback screen follows theme, language, and font size.

**Preconditions:** Feedback screen is available.

**Steps:**

1. Inspect the screen in light and dark themes.
2. Repeat in a language with long text and in an RTL language, if supported.
3. Repeat with the largest supported font and display size.
4. Check the options, hint, entered text, character counter if available, messages, and Submit button in each setup.

**Expected:**

- All text is localized and readable, with no clipping or overlap.
- Hint text is distinguishable from entered text.
- Options, text, cursor, and icons are aligned correctly in RTL.
- Any character counter shows the correct count.
- All options and the Submit button remain reachable.

**Evidence:** Notes for each setup; screenshot only if the layout is incorrect.

### TC-136 — Feedback buttons show a correct ripple effect

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Feedback buttons show a correct ripple effect.

**Preconditions:** Feedback screen is open. Include the options, Submit button, Back icon, and attachment controls that are available.

**Steps:**

1. Tap each available clickable control and observe its touch feedback.
2. Press and hold each control, then drag the finger away and release.
3. Repeat in light and dark themes.
4. Check the Submit button while it is disabled, if the design has a disabled state.

**Expected:**

- Every enabled control shows an immediate, visible ripple within its rounded boundary.
- Each tap performs its action once; dragging away before release does not perform it.
- A disabled Submit button shows no ripple and performs no action.
- The ripple does not remain stuck after release or navigation.
- Controls that are not part of the app's design are recorded as not applicable rather than failed.

**Evidence:** Control list with the result for each; one screenshot only if a visual check is needed.
