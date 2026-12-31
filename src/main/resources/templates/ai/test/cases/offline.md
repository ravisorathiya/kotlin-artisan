# Offline

16 test cases. How to run them: [test_cases.md](../test_cases.md).

> **Offline means no working internet access.** This includes Wi-Fi and mobile data turned off, airplane mode, and a connected network that has no internet.

### TC-065 — No Ad make Request

**Priority:** P0 | **Type:** Runtime

**Requirement:** If no Internet Connectivity then make sure don't make Request for any Ad

**Preconditions:** App is installed, onboarding is complete, and ad requests can be seen in Logcat or a network inspector.

**Steps:**

1. Turn off Wi-Fi and mobile data, then force-stop the app.
2. Launch app without any connectivity [No Data, No Wi-Fi].
3. Visit every screen that normally shows a banner, native, interstitial, or app-open ad.
4. Trigger the actions that normally show an interstitial ad.
5. Send the app to the background and return.

**Expected:**

- No ad request of any type is made while offline, including preload and retry requests.
- Actions that normally show an ad continue immediately without waiting.
- No ad-related crash or error message appears.

**Evidence:** Filtered ad logs showing zero requests, with the screens visited and the network state.

### TC-066 — No Ads Layout Show

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** If no Internet Connectivity then make sure any ads layout not show in any screens

**Preconditions:** App is installed and a list of screens that normally contain ads is known.

**Steps:**

1. Turn off Wi-Fi and mobile data, then force-stop the app.
2. Launch app without any connectivity [No Data, No Wi-Fi].
3. Open every screen, dialog, and bottom sheet that normally contains an ad.
4. Scroll through lists that normally contain ads between items.

**Expected:**

- No ad, ad container, loading placeholder, "Ad" label, or ad border is visible.
- Screen content uses the space normally, without a blank gap.
- Content does not jump when a screen opens.

**Evidence:** Screen list with the result for each; screenshot only if an ad layout or gap is visible.

### TC-067 — App launch time

**Priority:** P1 | **Type:** Runtime / Performance

**Requirement:** If no Internet Connectivity then make sure App Launch in Just 1 second

**Preconditions:** A release or release-like build is installed, onboarding is complete, and the device model is recorded.

**Steps:**

1. Turn off Wi-Fi and mobile data, then force-stop the app.
2. Launch app without any connectivity [No Data, No Wi-Fi].
3. Measure the time from tapping the app icon until Home is visible and usable.
4. Force-stop and repeat until three launches are measured.

**Expected:**

- Home is visible and usable within 1 second in every measured launch.
- Launch does not wait for ads, Remote Config, or any other network timeout.
- No blank screen, crash, or ANR occurs.

**Evidence:** Device model, build type, and time of each launch, with timing logs.

### TC-068 — No Animation

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** If no Internet Connectivity then make sure Don't Start or show Splash Animation/Loadedr

**Preconditions:** App is installed, onboarding is complete, and the Splash screen has an animation or loader when online.

**Steps:**

1. Turn off Wi-Fi and mobile data, then force-stop the app.
2. Launch app without any connectivity [No Data, No Wi-Fi].
3. Observe the Splash screen until Home opens.
4. Restore connectivity, force-stop the app, and launch it again.

**Expected:**

- While offline, the Splash animation and loader do not start or appear, even briefly.
- The app continues directly to the correct screen without a blank or frozen frame.
- While online, the normal Splash animation or loader works as designed.

**Evidence:** Offline and online launch result with a code reference; one screenshot only if a visual check is needed.

### TC-159 — Core features work completely offline

**Priority:** P0 | **Type:** Runtime

**Requirement:** Core features work completely offline.

**Preconditions:** A list of features that do not need internet is known. The app has completed onboarding.

**Steps:**

1. Turn off Wi-Fi and mobile data, then force-stop and launch the app.
2. Open every reachable screen.
3. Use each main local feature from start to finish.
4. Change settings such as theme and language.

**Expected:**

- Every feature that does not need internet works the same as it does online.
- No screen is blank, stuck loading, or blocked by a network request.
- Text, icons, and images included in the app are displayed correctly.
- No crash or ANR occurs.

**Evidence:** Feature checklist with the result for each and filtered Logcat; screenshot only if a screen is incorrect.

### TC-160 — First launch after installation works offline

**Priority:** P0 | **Type:** Runtime

**Requirement:** First launch after installation works offline.

**Preconditions:** App is freshly installed or its data is cleared, and the device has no connectivity.

**Steps:**

1. Launch the app for the first time while offline.
2. Complete language selection, onboarding, and permissions.
3. Use a main feature.
4. Close and relaunch the app while still offline.
5. Restore connectivity and relaunch.

**Expected:**

- The user can complete onboarding and reach Home without internet.
- No ad, blank ad space, or endless loader appears.
- Default configuration values are used without a crash.
- Relaunch does not repeat completed onboarding.
- The app works normally after connectivity returns.

**Evidence:** Screens reached and filtered Logcat; screenshot only if the flow is blocked.

### TC-161 — App handles connection loss while in use

**Priority:** P1 | **Type:** Runtime

**Requirement:** App handles connection loss while in use.

**Preconditions:** App is open with a working connection.

**Steps:**

1. Turn off all connectivity while on Home.
2. Repeat while a screen is loading, a dialog is open, and an ad is visible.
3. Continue using the app on each screen.
4. Navigate to other screens and return.

**Expected:**

- No crash, freeze, or unexpected navigation occurs.
- Entered data, selections, and scroll position are retained.
- Loading ends with content, a clear message, or a retry option instead of continuing forever.
- Ads are removed without leaving a blank area or causing accidental clicks.

**Evidence:** Screen state before and after connection loss and filtered Logcat.

### TC-162 — App recovers when the connection returns

**Priority:** P1 | **Type:** Runtime

**Requirement:** App recovers when the connection returns.

**Preconditions:** App was launched while offline and is still open.

**Steps:**

1. Restore Wi-Fi and wait for a working connection.
2. Repeat using mobile data.
3. Use an online feature that was unavailable while offline.
4. Navigate through screens that normally contain ads.
5. Repeat with the app in the background when the connection returns.

**Expected:**

- Online features work without restarting the app.
- Offline messages disappear or update correctly.
- Ads resume according to configuration without moving content the user is using.
- No duplicate requests, screens, or messages appear.
- The user's current screen and data are not reset.

**Evidence:** Network state, feature result, and request logs.

### TC-163 — Online-only actions show a clear offline message

**Priority:** P1 | **Type:** Runtime

**Requirement:** Online-only actions show a clear offline message.

**Preconditions:** App has actions that need internet, such as Rate, More Apps, Privacy Policy, or purchases.

**Steps:**

1. Turn off all connectivity.
2. Tap each online-only action once.
3. Rapidly tap one of the actions several times.
4. Restore connectivity and tap each action again.

**Expected:**

- A clear, localized offline message or the documented fallback appears.
- No blank web page, technical error, endless loader, or crash occurs.
- Repeated taps do not stack dialogs or messages.
- Actions that work without internet, such as sharing local content, are not blocked.
- Each action works normally after connectivity returns.

**Evidence:** Action list with offline and online results; screenshot only if a message is missing or incorrect.

### TC-164 — Offline message and Retry work correctly

**Priority:** P2 | **Type:** Runtime

**Requirement:** Offline message and Retry work correctly.

**Preconditions:** App has an offline screen, dialog, or banner. Mark `NOT_APPLICABLE` if it does not.

**Steps:**

1. Trigger the offline message while disconnected.
2. Tap Retry while still offline, once and then rapidly.
3. Press Back or close the message.
4. Trigger it again, restore connectivity, and tap Retry.
5. Repeat in light and dark themes and in another supported language.

**Expected:**

- The message appears only when a connection is needed and unavailable.
- Retry while offline shows brief feedback and keeps the message without stacking it.
- Retry while online loads the requested content once.
- Back or Close leaves the user on a usable screen.
- The message is readable and localized.

**Evidence:** Result for each Retry state; screenshot only if the message is incorrect.

### TC-165 — Connected network without internet is treated as offline

**Priority:** P1 | **Type:** Runtime

**Requirement:** Connected network without internet is treated as offline.

**Preconditions:** A Wi-Fi network without internet access is available, such as a router with its internet connection removed. Other connections are off.

**Steps:**

1. Connect to the Wi-Fi network and confirm that it has no internet access.
2. Launch the app and visit screens that normally contain ads.
3. Use an online-only action.
4. Press Back on Home.
5. Restore internet access on the same Wi-Fi network.

**Expected:**

- The app does not rely only on the Wi-Fi icon or connected status.
- Launch is not delayed by waiting for a long network timeout.
- Ads and blank ad spaces are not shown.
- Online-only actions show the offline message.
- Back on Home closes the app directly, the same as when fully offline.
- The app recovers when internet access returns.

**Evidence:** Network state from system tools, launch time, and filtered Logcat.

### TC-166 — Switching between networks does not disturb the app

**Priority:** P2 | **Type:** Runtime

**Requirement:** Switching between networks does not disturb the app.

**Preconditions:** Wi-Fi and mobile data are available.

**Steps:**

1. Switch from Wi-Fi to mobile data while using the app.
2. Switch back to Wi-Fi.
3. Turn airplane mode on and off several times quickly.
4. Repeat with a VPN or Data Saver enabled, if available.

**Expected:**

- No crash, restart, or unexpected navigation occurs.
- The final app state matches the final network state.
- Offline messages do not flicker, stack, or remain after reconnecting.
- Active online work continues, retries, or fails with a clear message.

**Evidence:** Network change sequence and filtered Logcat.

### TC-167 — Changes made offline are saved

**Priority:** P1 | **Type:** Runtime

**Requirement:** Changes made offline are saved.

**Preconditions:** App stores local data or settings.

**Steps:**

1. Turn off all connectivity.
2. Add, edit, and delete test data, and change a setting, where supported.
3. Force-stop and relaunch the app while still offline.
4. Restore connectivity and relaunch again.

**Expected:**

- All offline changes remain after both relaunches.
- Deleted items do not return, and new items are not duplicated.
- If the app syncs data, offline changes are synced once and conflicts follow the documented rule.

**Evidence:** Data and settings before and after each relaunch.

### TC-168 — Remote configuration uses safe values offline

**Priority:** P1 | **Type:** Runtime / Code Review

**Requirement:** Remote configuration uses safe values offline.

**Preconditions:** App uses remote configuration. Mark `NOT_APPLICABLE` if it does not.

**Steps:**

1. Launch a fresh installation while offline.
2. Launch online once so that the configuration is fetched.
3. Force-stop, turn off connectivity, and relaunch.
4. Restore connectivity and allow a new fetch.

**Expected:**

- A fresh offline installation uses the default values included in the app.
- Later offline launches use the last activated values.
- A failed fetch does not delay launch, crash the app, or replace valid values with empty ones.
- New values are applied after reconnecting, as documented.

**Evidence:** Default value code reference and active values recorded for each launch.

### TC-169 — Interrupted download or upload is handled safely

**Priority:** P1 | **Type:** Runtime

**Requirement:** Interrupted download or upload is handled safely.

**Preconditions:** App downloads or uploads content. Mark `NOT_APPLICABLE` if it does not.

**Steps:**

1. Start a download or upload and turn off connectivity partway through.
2. Observe the progress, message, and any notification.
3. Restore connectivity and resume or retry.
4. Repeat, but cancel while offline.

**Expected:**

- Progress stops or pauses with a clear message and does not show false completion.
- Resume or retry finishes with one complete, usable file.
- Incomplete files are not displayed as valid content.
- Cancelling removes the temporary file and progress notification.

**Evidence:** File size or checksum, final status, and filtered Logcat.

### TC-170 — App does not repeat failed network requests continuously offline

**Priority:** P2 | **Type:** Runtime / Code Review

**Requirement:** App does not repeat failed network requests continuously offline.

**Preconditions:** Network or application logs can be inspected.

**Steps:**

1. Turn off connectivity and keep the app open for at least 5 minutes.
2. Navigate between screens during this time.
3. Send the app to the background for another 5 minutes.
4. Restore connectivity and observe the requests.

**Expected:**

- Failed requests are not retried in a rapid or endless loop.
- Retries use a reasonable limit or increasing delay.
- The app does not keep the device awake or cause unusual CPU use while waiting.
- Reconnecting does not trigger a burst of duplicate requests.

**Evidence:** Request count and timing, CPU observation, and retry code reference.
